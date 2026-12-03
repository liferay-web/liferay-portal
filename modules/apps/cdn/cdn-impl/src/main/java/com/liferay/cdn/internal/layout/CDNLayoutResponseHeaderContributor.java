/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.layout;

import com.liferay.asset.kernel.AssetRendererFactoryRegistryUtil;
import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.asset.kernel.service.AssetEntryLocalService;
import com.liferay.asset.list.model.AssetListEntry;
import com.liferay.asset.list.model.AssetListEntrySegmentsEntryRel;
import com.liferay.asset.list.service.AssetListEntryLocalService;
import com.liferay.asset.list.service.AssetListEntrySegmentsEntryRelLocalService;
import com.liferay.asset.publisher.constants.AssetPublisherPortletKeys;
import com.liferay.asset.publisher.util.AssetPublisherHelper;
import com.liferay.cdn.configuration.CDNConfiguration;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.provider.CDNProvider;
import com.liferay.cdn.provider.CDNProviderRegistry;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.dynamic.data.mapping.constants.DDMPortletKeys;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.info.search.InfoSearchClassMapperRegistry;
import com.liferay.item.selector.criteria.InfoListItemSelectorReturnType;
import com.liferay.layout.display.page.LayoutDisplayPageObjectProvider;
import com.liferay.layout.display.page.constants.LayoutDisplayPageWebKeys;
import com.liferay.layout.model.LayoutClassedModelUsage;
import com.liferay.layout.page.template.model.LayoutPageTemplateStructure;
import com.liferay.layout.page.template.model.LayoutPageTemplateStructureRel;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureLocalService;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureRelLocalService;
import com.liferay.layout.service.LayoutClassedModelUsageLocalService;
import com.liferay.layout.util.constants.LayoutDataItemTypeConstants;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.change.tracking.CTCollectionThreadLocal;
import com.liferay.portal.kernel.cookies.constants.CookiesConstants;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.layout.LayoutResponseHeaderContributor;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.PortletPreferences;
import com.liferay.portal.kernel.portlet.PortletIdCodec;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.PortletPreferenceValueLocalService;
import com.liferay.portal.kernel.service.PortletPreferencesLocalService;
import com.liferay.portal.kernel.servlet.HttpHeaders;
import com.liferay.portal.kernel.servlet.HttpMethods;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortletKeys;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.kernel.util.UnicodePropertiesBuilder;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.segments.constants.SegmentsWebKeys;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;

import java.nio.charset.StandardCharsets;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(service = LayoutResponseHeaderContributor.class)
public class CDNLayoutResponseHeaderContributor
	implements LayoutResponseHeaderContributor {

	@Override
	public void contribute(
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse, Layout layout)
		throws Exception {

		if (!Objects.equals(httpServletRequest.getMethod(), HttpMethods.GET) ||
			layout.isDraftLayout() || layout.isPrivateLayout() ||
			!CTCollectionThreadLocal.isProductionMode()) {

			return;
		}

		ThemeDisplay themeDisplay =
			(ThemeDisplay)httpServletRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		if (themeDisplay.isSignedIn()) {
			return;
		}

		CDNProvider cdnProvider = _cdnProviderRegistry.fetchCDNProvider(
			layout.getCompanyId());

		if (cdnProvider == null) {
			return;
		}

		CDNConfiguration cdnConfiguration =
			_configurationProvider.getCompanyConfiguration(
				CDNConfiguration.class, layout.getCompanyId());

		Map<Long, Set<Long>> classNameIdsMap = new HashMap<>();
		Map<String, Set<Long>> classPKsMap = new HashMap<>();
		boolean shareable = false;

		if ((cdnConfiguration.cacheControlMaxAge() > 0) &&
			_isShareable(
				classNameIdsMap, classPKsMap, httpServletRequest,
				httpServletResponse, layout, themeDisplay)) {

			httpServletResponse.setHeader(
				cdnProvider.getCDNCacheControlHeaderName(),
				_getCDNCacheControlHeaderValue(cdnConfiguration));

			shareable = true;
		}

		if (!cdnConfiguration.emitCacheTags()) {
			return;
		}

		CDNCacheTagBuilder cdnCacheTagBuilder = null;

		if (shareable) {
			cdnCacheTagBuilder = _getContentCDNCacheTagBuilder(
				cdnConfiguration, cdnProvider, classNameIdsMap, classPKsMap,
				httpServletRequest, layout);
		}
		else {
			cdnCacheTagBuilder = _getCDNCacheTagBuilder(
				cdnConfiguration, layout);
		}

		httpServletResponse.setHeader(
			cdnProvider.getCacheTagHeaderName(),
			StringUtil.merge(
				cdnCacheTagBuilder.build(),
				cdnProvider.getCacheTagHeaderSeparator()));
	}

	private void _addCollections(
		long[] classNameIds, Map<Long, Set<Long>> classNameIdsMap,
		Set<Long> groupIds) {

		for (long groupId : groupIds) {
			Set<Long> groupClassNameIds = classNameIdsMap.computeIfAbsent(
				groupId, key -> new HashSet<>());

			for (long classNameId : classNameIds) {
				groupClassNameIds.add(classNameId);
			}
		}
	}

	private void _addFragmentEntryLinkItems(
		Map<String, Set<Long>> classPKsMap, Layout layout, long plid) {

		for (FragmentEntryLink fragmentEntryLink :
				_fragmentEntryLinkLocalService.getFragmentEntryLinksByPlid(
					layout.getGroupId(), plid)) {

			if (fragmentEntryLink.isDeleted()) {
				continue;
			}

			_addMappedItems(
				classPKsMap, fragmentEntryLink.getEditableValuesJSONObject());
		}
	}

	private void _addItem(
		String className, long classPK, Map<String, Set<Long>> classPKsMap) {

		if ((className == null) || (classPK <= 0)) {
			return;
		}

		Set<Long> classPKs = classPKsMap.computeIfAbsent(
			className, key -> new HashSet<>());

		classPKs.add(classPK);
	}

	private void _addLayoutClassedModelUsageItems(
		Map<String, Set<Long>> classPKsMap, long plid) {

		for (LayoutClassedModelUsage layoutClassedModelUsage :
				_layoutClassedModelUsageLocalService.
					getLayoutClassedModelUsagesByPlid(plid)) {

			_addItem(
				layoutClassedModelUsage.getClassName(),
				layoutClassedModelUsage.getClassPK(), classPKsMap);
		}
	}

	private void _addMappedItems(
		Map<String, Set<Long>> classPKsMap, JSONObject jsonObject) {

		long classNameId = jsonObject.getLong("classNameId");

		if (classNameId > 0) {
			_addItem(
				_portal.fetchClassName(classNameId),
				jsonObject.getLong("classPK"), classPKsMap);
		}
		else {
			_addItem(
				jsonObject.getString("className", null),
				jsonObject.getLong("classPK"), classPKsMap);
		}

		for (String key : jsonObject.keySet()) {
			Object value = jsonObject.get(key);

			if (value instanceof JSONArray) {
				JSONArray jsonArray = (JSONArray)value;

				for (int i = 0; i < jsonArray.length(); i++) {
					JSONObject elementJSONObject = jsonArray.getJSONObject(i);

					if (elementJSONObject == null) {
						continue;
					}

					_addMappedItems(classPKsMap, elementJSONObject);
				}
			}
			else if (value instanceof JSONObject) {
				_addMappedItems(classPKsMap, (JSONObject)value);
			}
		}
	}

	private void _addRequestItems(
		Map<String, Set<Long>> classPKsMap,
		HttpServletRequest httpServletRequest) {

		LayoutDisplayPageObjectProvider<?> layoutDisplayPageObjectProvider =
			(LayoutDisplayPageObjectProvider<?>)httpServletRequest.getAttribute(
				LayoutDisplayPageWebKeys.LAYOUT_DISPLAY_PAGE_OBJECT_PROVIDER);

		if (layoutDisplayPageObjectProvider != null) {
			_addItem(
				_portal.fetchClassName(
					layoutDisplayPageObjectProvider.getClassNameId()),
				layoutDisplayPageObjectProvider.getClassPK(), classPKsMap);
		}

		Set<Long> linkedAssetEntryIds =
			(Set<Long>)httpServletRequest.getAttribute(
				WebKeys.LINKED_ASSET_ENTRY_IDS);

		if (linkedAssetEntryIds == null) {
			return;
		}

		for (long linkedAssetEntryId : linkedAssetEntryIds) {
			AssetEntry assetEntry = _assetEntryLocalService.fetchEntry(
				linkedAssetEntryId);

			if (assetEntry == null) {
				continue;
			}

			_addItem(
				assetEntry.getClassName(), assetEntry.getClassPK(),
				classPKsMap);
		}
	}

	private String _getCDNCacheControlHeaderValue(
		CDNConfiguration cdnConfiguration) {

		StringBundler sb = new StringBundler(6);

		sb.append("max-age=");
		sb.append(cdnConfiguration.cacheControlMaxAge());

		if (cdnConfiguration.cacheControlStaleWhileRevalidate() > 0) {
			sb.append(", stale-while-revalidate=");
			sb.append(cdnConfiguration.cacheControlStaleWhileRevalidate());
		}

		if (cdnConfiguration.cacheControlStaleIfError() > 0) {
			sb.append(", stale-if-error=");
			sb.append(cdnConfiguration.cacheControlStaleIfError());
		}

		return sb.toString();
	}

	private CDNCacheTagBuilder _getCDNCacheTagBuilder(
		CDNConfiguration cdnConfiguration, Layout layout) {

		CDNCacheTagBuilder cdnCacheTagBuilder = new CDNCacheTagBuilder(_infoItemServiceRegistry, _infoSearchClassMapperRegistry, cdnConfiguration.namespace());

		cdnCacheTagBuilder.add(Company.class.getName(), layout.getCompanyId());
		cdnCacheTagBuilder.add(Group.class.getName(), layout.getGroupId());
		cdnCacheTagBuilder.add(Layout.class.getName(), layout.getPlid());

		if (layout.getMasterLayoutPlid() > 0) {
			cdnCacheTagBuilder.add(
				Layout.class.getName(), layout.getMasterLayoutPlid());
		}

		return cdnCacheTagBuilder;
	}

	private CDNCacheTagBuilder _getContentCDNCacheTagBuilder(
		CDNConfiguration cdnConfiguration, CDNProvider cdnProvider,
		Map<Long, Set<Long>> classNameIdsMap,
		Map<String, Set<Long>> classPKsMap,
		HttpServletRequest httpServletRequest, Layout layout) {

		_addRequestItems(classPKsMap, httpServletRequest);
		_addFragmentEntryLinkItems(classPKsMap, layout, layout.getPlid());
		_addLayoutClassedModelUsageItems(classPKsMap, layout.getPlid());

		if (layout.getMasterLayoutPlid() > 0) {
			_addFragmentEntryLinkItems(
				classPKsMap, layout, layout.getMasterLayoutPlid());
			_addLayoutClassedModelUsageItems(
				classPKsMap, layout.getMasterLayoutPlid());
		}

		CDNCacheTagBuilder cdnCacheTagBuilder = _getCDNCacheTagBuilder(
			cdnConfiguration, layout);

		for (Map.Entry<Long, Set<Long>> entry : classNameIdsMap.entrySet()) {
			for (long classNameId : entry.getValue()) {
				cdnCacheTagBuilder.addCollection(classNameId, entry.getKey());
			}
		}

		for (Map.Entry<String, Set<Long>> entry : classPKsMap.entrySet()) {
			for (long classPK : entry.getValue()) {
				cdnCacheTagBuilder.add(entry.getKey(), classPK);
			}
		}

		String cacheTags = StringUtil.merge(
			cdnCacheTagBuilder.build(),
			cdnProvider.getCacheTagHeaderSeparator());

		byte[] bytes = cacheTags.getBytes(StandardCharsets.UTF_8);

		if (bytes.length <= cdnProvider.getCacheTagHeaderMaxBytes()) {
			return cdnCacheTagBuilder;
		}

		cdnCacheTagBuilder = _getCDNCacheTagBuilder(cdnConfiguration, layout);

		for (long groupId :
				_getOverflowGroupIds(
					cdnCacheTagBuilder, classNameIdsMap, classPKsMap, layout)) {

			cdnCacheTagBuilder.addOverflow(groupId);
		}

		return cdnCacheTagBuilder;
	}

	private Set<String> _getDeletedItemIds(JSONObject dataJSONObject) {
		Set<String> deletedItemIds = new HashSet<>();

		JSONArray deletedItemsJSONArray = dataJSONObject.getJSONArray(
			"deletedItems");

		if (deletedItemsJSONArray == null) {
			return deletedItemIds;
		}

		for (int i = 0; i < deletedItemsJSONArray.length(); i++) {
			JSONObject deletedItemJSONObject =
				deletedItemsJSONArray.getJSONObject(i);

			deletedItemIds.add(deletedItemJSONObject.getString("itemId"));
			deletedItemIds.addAll(
				JSONUtil.toStringSet(
					deletedItemJSONObject.getJSONArray("childrenItemIds")));
		}

		return deletedItemIds;
	}

	private Set<Long> _getOverflowGroupIds(
		CDNCacheTagBuilder cdnCacheTagBuilder,
		Map<Long, Set<Long>> classNameIdsMap,
		Map<String, Set<Long>> classPKsMap, Layout layout) {

		Set<Long> groupIds = new HashSet<>(classNameIdsMap.keySet());

		groupIds.add(layout.getGroupId());

		for (Map.Entry<String, Set<Long>> entry : classPKsMap.entrySet()) {
			String className = entry.getKey();

			if (!cdnCacheTagBuilder.hasPrefix(className)) {
				continue;
			}

			if (StringUtil.startsWith(
					className,
					ObjectDefinitionConstants.
						CLASS_NAME_PREFIX_CUSTOM_OBJECT_DEFINITION)) {

				groupIds.add(0L);
			}
			else if (className.equals(FileEntry.class.getName())) {
				className = DLFileEntry.class.getName();
			}

			for (long classPK : entry.getValue()) {
				AssetEntry assetEntry = _assetEntryLocalService.fetchEntry(
					className, classPK);

				if (assetEntry == null) {
					continue;
				}

				groupIds.add(assetEntry.getGroupId());
			}
		}

		return groupIds;
	}

	private boolean _hasCookies(HttpServletResponse httpServletResponse) {
		if (httpServletResponse instanceof HttpServletResponseWrapper) {
			HttpServletResponseWrapper httpServletResponseWrapper =
				(HttpServletResponseWrapper)httpServletResponse;

			return _hasCookies(
				(HttpServletResponse)httpServletResponseWrapper.getResponse());
		}

		for (String setCookieHeaderValue :
				httpServletResponse.getHeaders(HttpHeaders.SET_COOKIE)) {

			String cookieName = StringUtil.extractFirst(
				setCookieHeaderValue, CharPool.EQUAL);

			if (!_ignoredCookieNames.contains(StringUtil.trim(cookieName))) {
				return true;
			}
		}

		return false;
	}

	private boolean _hasSegmentsExperiences(
		HttpServletRequest httpServletRequest, Layout layout) {

		Object segmentsExperienceIds = httpServletRequest.getAttribute(
			SegmentsWebKeys.SEGMENTS_EXPERIENCE_IDS);

		if (segmentsExperienceIds == null) {
			return false;
		}

		int segmentsExperiencesCount =
			_segmentsExperienceLocalService.getSegmentsExperiencesCount(
				layout.getGroupId(), layout.getPlid(), true);

		if (segmentsExperiencesCount > 1) {
			return true;
		}

		return false;
	}

	private boolean _hasSegmentsVariations(
		jakarta.portlet.PortletPreferences jxPortletPreferences,
		Layout layout) {

		String assetListEntryExternalReferenceCode =
			jxPortletPreferences.getValue(
				"assetListEntryExternalReferenceCode", null);

		if (Validator.isNull(assetListEntryExternalReferenceCode)) {
			return false;
		}

		long groupId = layout.getGroupId();

		String assetListEntryGroupExternalReferenceCode =
			jxPortletPreferences.getValue(
				"assetListEntryGroupExternalReferenceCode", null);

		if (Validator.isNotNull(assetListEntryGroupExternalReferenceCode)) {
			Group group = _groupLocalService.fetchGroupByExternalReferenceCode(
				assetListEntryGroupExternalReferenceCode,
				layout.getCompanyId());

			if (group == null) {
				return false;
			}

			groupId = group.getGroupId();
		}

		AssetListEntry assetListEntry =
			_assetListEntryLocalService.
				fetchAssetListEntryByExternalReferenceCode(
					assetListEntryExternalReferenceCode, groupId);

		if (assetListEntry == null) {
			return false;
		}

		int assetListEntrySegmentsEntryRelsCount =
			_assetListEntrySegmentsEntryRelLocalService.
				getAssetListEntrySegmentsEntryRelsCount(
					assetListEntry.getAssetListEntryId());

		if (assetListEntrySegmentsEntryRelsCount > 1) {
			return true;
		}

		return false;
	}

	private boolean _isShareable(
		Map<Long, Set<Long>> classNameIdsMap,
		Map<String, Set<Long>> classPKsMap,
		HttpServletRequest httpServletRequest,
		HttpServletResponse httpServletResponse, Layout layout,
		ThemeDisplay themeDisplay) {

		if ((httpServletResponse.getStatus() != HttpServletResponse.SC_OK) ||
			themeDisplay.isAddSessionIdToURL() ||
			_hasCookies(httpServletResponse)) {

			return false;
		}

		String languageId = themeDisplay.getI18nLanguageId();

		if (Validator.isNull(languageId)) {
			languageId = LocaleUtil.toLanguageId(
				themeDisplay.getSiteDefaultLocale());
		}

		if (!Objects.equals(themeDisplay.getLanguageId(), languageId) ||
			_hasSegmentsExperiences(httpServletRequest, layout) ||
			!_isShareable(
				classNameIdsMap, classPKsMap, layout, layout.getPlid())) {

			return false;
		}

		if ((layout.getMasterLayoutPlid() > 0) &&
			!_isShareable(
				classNameIdsMap, classPKsMap, layout,
				layout.getMasterLayoutPlid())) {

			return false;
		}

		return true;
	}

	private boolean _isShareable(
		Map<Long, Set<Long>> classNameIdsMap,
		Map<String, Set<Long>> classPKsMap, Layout layout, long plid) {

		for (PortletPreferences portletPreferences :
				_portletPreferencesLocalService.getPortletPreferences(
					PortletKeys.PREFS_OWNER_ID_DEFAULT,
					PortletKeys.PREFS_OWNER_TYPE_LAYOUT, plid)) {

			String portletName = PortletIdCodec.decodePortletName(
				portletPreferences.getPortletId());

			if (portletName.equals(DDMPortletKeys.DYNAMIC_DATA_MAPPING_FORM) ||
				(portletName.equals(
					AssetPublisherPortletKeys.ASSET_PUBLISHER) &&
				 !_isShareableAssetPublisher(
					 classNameIdsMap, layout, portletPreferences))) {

				return false;
			}
		}

		LayoutPageTemplateStructure layoutPageTemplateStructure =
			_layoutPageTemplateStructureLocalService.
				fetchLayoutPageTemplateStructure(layout.getGroupId(), plid);

		if (layoutPageTemplateStructure == null) {
			return true;
		}

		for (LayoutPageTemplateStructureRel layoutPageTemplateStructureRel :
				_layoutPageTemplateStructureRelLocalService.
					getLayoutPageTemplateStructureRels(
						layoutPageTemplateStructure.
							getLayoutPageTemplateStructureId())) {

			JSONObject dataJSONObject =
				layoutPageTemplateStructureRel.getDataJSONObject();

			if (dataJSONObject == null) {
				continue;
			}

			if (!_isShareableLayoutStructure(
					classNameIdsMap, dataJSONObject, layout)) {

				return false;
			}

			_addMappedItems(classPKsMap, dataJSONObject);
		}

		return true;
	}

	private boolean _isShareableAssetPublisher(
		Map<Long, Set<Long>> classNameIdsMap, Layout layout,
		PortletPreferences portletPreferences) {

		jakarta.portlet.PortletPreferences jxPortletPreferences =
			_portletPreferenceValueLocalService.getPreferences(
				portletPreferences);

		if (_hasSegmentsVariations(jxPortletPreferences, layout)) {
			return false;
		}

		_addCollections(
			ArrayUtil.append(
				_assetPublisherHelper.getClassNameIds(
					jxPortletPreferences,
					AssetRendererFactoryRegistryUtil.getClassNameIds(
						layout.getCompanyId(), true)),
				_portal.getClassNameId(AssetEntry.class)),
			classNameIdsMap,
			SetUtil.fromArray(
				_assetPublisherHelper.getGroupIds(
					jxPortletPreferences, layout.getGroupId(), layout)));

		return true;
	}

	private boolean _isShareableCollection(
		Map<Long, Set<Long>> classNameIdsMap, JSONObject collectionJSONObject,
		Layout layout) {

		Set<Long> groupIds = SetUtil.fromArray(
			new long[] {layout.getGroupId()});

		if (Objects.equals(
				collectionJSONObject.getString("type"),
				InfoListItemSelectorReturnType.class.getName())) {

			AssetListEntry assetListEntry =
				_assetListEntryLocalService.fetchAssetListEntry(
					collectionJSONObject.getLong("classPK"));

			if (assetListEntry != null) {
				List<AssetListEntrySegmentsEntryRel>
					assetListEntrySegmentsEntryRels =
						_assetListEntrySegmentsEntryRelLocalService.
							getAssetListEntrySegmentsEntryRels(
								assetListEntry.getAssetListEntryId(),
								QueryUtil.ALL_POS, QueryUtil.ALL_POS);

				if (assetListEntrySegmentsEntryRels.size() > 1) {
					return false;
				}

				groupIds = SetUtil.fromArray(
					new long[] {assetListEntry.getGroupId()});

				for (AssetListEntrySegmentsEntryRel
						assetListEntrySegmentsEntryRel :
							assetListEntrySegmentsEntryRels) {

					UnicodeProperties unicodeProperties =
						UnicodePropertiesBuilder.fastLoad(
							assetListEntrySegmentsEntryRel.getTypeSettings()
						).build();

					for (long groupId :
							GetterUtil.getLongValues(
								StringUtil.split(
									unicodeProperties.getProperty(
										"groupIds")))) {

						groupIds.add(groupId);
					}
				}
			}
		}

		String itemType = collectionJSONObject.getString("itemType");

		if (Validator.isNull(itemType)) {
			return true;
		}

		long[] classNameIds = {_portal.getClassNameId(itemType)};

		if (itemType.equals(AssetEntry.class.getName())) {
			classNameIds = ArrayUtil.append(
				classNameIds,
				AssetRendererFactoryRegistryUtil.getClassNameIds(
					layout.getCompanyId(), true));
		}
		else if (StringUtil.startsWith(
					itemType,
					ObjectDefinitionConstants.
						CLASS_NAME_PREFIX_CUSTOM_OBJECT_DEFINITION)) {

			groupIds.add(0L);
		}

		_addCollections(classNameIds, classNameIdsMap, groupIds);

		return true;
	}

	private boolean _isShareableLayoutStructure(
		Map<Long, Set<Long>> classNameIdsMap, JSONObject dataJSONObject,
		Layout layout) {

		JSONObject itemsJSONObject = dataJSONObject.getJSONObject("items");

		if (itemsJSONObject == null) {
			return true;
		}

		Set<String> deletedItemIds = _getDeletedItemIds(dataJSONObject);

		for (String itemId : itemsJSONObject.keySet()) {
			if (deletedItemIds.contains(itemId)) {
				continue;
			}

			JSONObject itemJSONObject = itemsJSONObject.getJSONObject(itemId);

			if (itemJSONObject == null) {
				continue;
			}

			String type = itemJSONObject.getString("type");

			if (type.equals(LayoutDataItemTypeConstants.TYPE_FORM)) {
				return false;
			}

			if (!type.equals(LayoutDataItemTypeConstants.TYPE_COLLECTION)) {
				continue;
			}

			JSONObject configJSONObject = itemJSONObject.getJSONObject(
				"config");

			if (configJSONObject == null) {
				continue;
			}

			JSONObject collectionJSONObject = configJSONObject.getJSONObject(
				"collection");

			if ((collectionJSONObject != null) &&
				!_isShareableCollection(
					classNameIdsMap, collectionJSONObject, layout)) {

				return false;
			}
		}

		return true;
	}

	private static final Set<String> _ignoredCookieNames = SetUtil.fromArray(
		CookiesConstants.NAME_COOKIE_SUPPORT,
		CookiesConstants.NAME_GUEST_LANGUAGE_ID,
		CookiesConstants.NAME_JSESSIONID);

	@Reference
	private AssetEntryLocalService _assetEntryLocalService;

	@Reference
	private AssetListEntryLocalService _assetListEntryLocalService;

	@Reference
	private AssetListEntrySegmentsEntryRelLocalService
		_assetListEntrySegmentsEntryRelLocalService;

	@Reference
	private AssetPublisherHelper _assetPublisherHelper;

	@Reference
	private CDNProviderRegistry _cdnProviderRegistry;

	@Reference
	private ConfigurationProvider _configurationProvider;

	@Reference
	private FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private InfoItemServiceRegistry _infoItemServiceRegistry;

	@Reference
	private InfoSearchClassMapperRegistry _infoSearchClassMapperRegistry;

	@Reference
	private LayoutClassedModelUsageLocalService
		_layoutClassedModelUsageLocalService;

	@Reference
	private LayoutPageTemplateStructureLocalService
		_layoutPageTemplateStructureLocalService;

	@Reference
	private LayoutPageTemplateStructureRelLocalService
		_layoutPageTemplateStructureRelLocalService;

	@Reference
	private Portal _portal;

	@Reference
	private PortletPreferenceValueLocalService
		_portletPreferenceValueLocalService;

	@Reference
	private PortletPreferencesLocalService _portletPreferencesLocalService;

	@Reference
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

}