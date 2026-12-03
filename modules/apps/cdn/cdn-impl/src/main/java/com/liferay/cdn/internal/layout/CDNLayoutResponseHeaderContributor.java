/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.layout;

import com.liferay.asset.list.model.AssetListEntry;
import com.liferay.asset.list.service.AssetListEntryLocalService;
import com.liferay.asset.list.service.AssetListEntrySegmentsEntryRelLocalService;
import com.liferay.asset.publisher.constants.AssetPublisherPortletKeys;
import com.liferay.cdn.configuration.CDNConfiguration;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.provider.CDNProvider;
import com.liferay.cdn.provider.CDNProviderRegistry;
import com.liferay.dynamic.data.mapping.constants.DDMPortletKeys;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.info.search.InfoSearchClassMapperRegistry;
import com.liferay.item.selector.criteria.InfoListItemSelectorReturnType;
import com.liferay.layout.page.template.model.LayoutPageTemplateStructure;
import com.liferay.layout.page.template.model.LayoutPageTemplateStructureRel;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureLocalService;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureRelLocalService;
import com.liferay.layout.util.constants.LayoutDataItemTypeConstants;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.change.tracking.CTCollectionThreadLocal;
import com.liferay.portal.kernel.cookies.constants.CookiesConstants;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.layout.LayoutResponseHeaderContributor;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.PortletPreferences;
import com.liferay.portal.kernel.portlet.PortletIdCodec;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.PortletPreferenceValueLocalService;
import com.liferay.portal.kernel.service.PortletPreferencesLocalService;
import com.liferay.portal.kernel.servlet.HttpHeaders;
import com.liferay.portal.kernel.servlet.HttpMethods;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortletKeys;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.segments.constants.SegmentsWebKeys;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;

import java.util.HashSet;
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

		if ((cdnConfiguration.cacheControlMaxAge() > 0) &&
			_isShareable(
				httpServletRequest, httpServletResponse, layout,
				themeDisplay)) {

			httpServletResponse.setHeader(
				cdnProvider.getCDNCacheControlHeaderName(),
				_getCDNCacheControlHeaderValue(cdnConfiguration));
		}

		if (!cdnConfiguration.emitCacheTags()) {
			return;
		}

		CDNCacheTagBuilder cdnCacheTagBuilder = new CDNCacheTagBuilder(
			_infoItemServiceRegistry, _infoSearchClassMapperRegistry,
			cdnConfiguration.namespace());

		cdnCacheTagBuilder.add(Company.class.getName(), layout.getCompanyId());
		cdnCacheTagBuilder.add(Group.class.getName(), layout.getGroupId());
		cdnCacheTagBuilder.add(Layout.class.getName(), layout.getPlid());

		if (layout.getMasterLayoutPlid() > 0) {
			cdnCacheTagBuilder.add(
				Layout.class.getName(), layout.getMasterLayoutPlid());
		}

		httpServletResponse.setHeader(
			cdnProvider.getCacheTagHeaderName(),
			StringUtil.merge(
				cdnCacheTagBuilder.build(),
				cdnProvider.getCacheTagHeaderSeparator()));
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
		Layout layout, PortletPreferences portletPreferences) {

		jakarta.portlet.PortletPreferences jxPortletPreferences =
			_portletPreferenceValueLocalService.getPreferences(
				portletPreferences);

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

		return _hasSegmentsVariations(assetListEntry.getAssetListEntryId());
	}

	private boolean _hasSegmentsVariations(long assetListEntryId) {
		int assetListEntrySegmentsEntryRelsCount =
			_assetListEntrySegmentsEntryRelLocalService.
				getAssetListEntrySegmentsEntryRelsCount(assetListEntryId);

		if (assetListEntrySegmentsEntryRelsCount > 1) {
			return true;
		}

		return false;
	}

	private boolean _isShareable(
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
			!_isShareable(layout, layout.getPlid())) {

			return false;
		}

		if ((layout.getMasterLayoutPlid() > 0) &&
			!_isShareable(layout, layout.getMasterLayoutPlid())) {

			return false;
		}

		return true;
	}

	private boolean _isShareable(Layout layout, long plid) {
		for (PortletPreferences portletPreferences :
				_portletPreferencesLocalService.getPortletPreferences(
					PortletKeys.PREFS_OWNER_ID_DEFAULT,
					PortletKeys.PREFS_OWNER_TYPE_LAYOUT, plid)) {

			String portletName = PortletIdCodec.decodePortletName(
				portletPreferences.getPortletId());

			if (portletName.equals(DDMPortletKeys.DYNAMIC_DATA_MAPPING_FORM) ||
				(portletName.equals(
					AssetPublisherPortletKeys.ASSET_PUBLISHER) &&
				 _hasSegmentsVariations(layout, portletPreferences))) {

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

			JSONObject itemsJSONObject = dataJSONObject.getJSONObject("items");

			if (itemsJSONObject == null) {
				continue;
			}

			Set<String> deletedItemIds = _getDeletedItemIds(dataJSONObject);

			for (String itemId : itemsJSONObject.keySet()) {
				if (deletedItemIds.contains(itemId)) {
					continue;
				}

				JSONObject itemJSONObject = itemsJSONObject.getJSONObject(
					itemId);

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

				JSONObject collectionJSONObject =
					configJSONObject.getJSONObject("collection");

				if ((collectionJSONObject != null) &&
					Objects.equals(
						collectionJSONObject.getString("type"),
						InfoListItemSelectorReturnType.class.getName()) &&
					_hasSegmentsVariations(
						collectionJSONObject.getLong("classPK"))) {

					return false;
				}
			}
		}

		return true;
	}

	private static final Set<String> _ignoredCookieNames = SetUtil.fromArray(
		CookiesConstants.NAME_COOKIE_SUPPORT,
		CookiesConstants.NAME_GUEST_LANGUAGE_ID,
		CookiesConstants.NAME_JSESSIONID);

	@Reference
	private AssetListEntryLocalService _assetListEntryLocalService;

	@Reference
	private AssetListEntrySegmentsEntryRelLocalService
		_assetListEntrySegmentsEntryRelLocalService;

	@Reference
	private CDNProviderRegistry _cdnProviderRegistry;

	@Reference
	private ConfigurationProvider _configurationProvider;

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private InfoItemServiceRegistry _infoItemServiceRegistry;

	@Reference
	private InfoSearchClassMapperRegistry _infoSearchClassMapperRegistry;

	@Reference
	private LayoutPageTemplateStructureLocalService
		_layoutPageTemplateStructureLocalService;

	@Reference
	private LayoutPageTemplateStructureRelLocalService
		_layoutPageTemplateStructureRelLocalService;

	@Reference
	private PortletPreferenceValueLocalService
		_portletPreferenceValueLocalService;

	@Reference
	private PortletPreferencesLocalService _portletPreferencesLocalService;

	@Reference
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

}