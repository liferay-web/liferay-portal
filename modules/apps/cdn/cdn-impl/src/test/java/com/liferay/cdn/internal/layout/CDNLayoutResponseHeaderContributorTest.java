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
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilderTestUtil;
import com.liferay.cdn.provider.CDNProvider;
import com.liferay.cdn.provider.CDNProviderRegistry;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.dynamic.data.mapping.constants.DDMPortletKeys;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.item.selector.criteria.InfoListItemSelectorReturnType;
import com.liferay.journal.model.JournalArticle;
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
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.json.JSONFactoryImpl;
import com.liferay.portal.kernel.cookies.constants.CookiesConstants;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.PortletPreferences;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.PortletIdCodec;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.service.PortletPreferenceValueLocalService;
import com.liferay.portal.kernel.service.PortletPreferencesLocalService;
import com.liferay.portal.kernel.servlet.HttpMethods;
import com.liferay.portal.kernel.servlet.MetaInfoCacheServletResponse;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortletKeys;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.segments.constants.SegmentsWebKeys;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import org.junit.Assert;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Gianmarco Brunialti Masera
 */
public class CDNLayoutResponseHeaderContributorTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@BeforeClass
	public static void setUpClass() {
		JSONFactoryUtil jsonFactoryUtil = new JSONFactoryUtil();

		jsonFactoryUtil.setJSONFactory(new JSONFactoryImpl());
	}

	@Before
	public void setUp() throws Exception {
		Mockito.when(
			_cdnConfiguration.namespace()
		).thenReturn(
			_NAMESPACE
		);

		Mockito.when(
			_cdnConfiguration.emitCacheTags()
		).thenReturn(
			true
		);

		Mockito.when(
			_cdnProvider.getCacheTagHeaderMaxBytes()
		).thenReturn(
			Integer.MAX_VALUE
		);

		Mockito.when(
			_cdnProvider.getCacheTagHeaderName()
		).thenReturn(
			_CACHE_TAG_HEADER_NAME
		);

		Mockito.when(
			_cdnProvider.getCacheTagHeaderSeparator()
		).thenReturn(
			" "
		);

		Mockito.when(
			_cdnProvider.getCDNCacheControlHeaderName()
		).thenReturn(
			_CDN_CACHE_CONTROL_HEADER_NAME
		);

		Mockito.when(
			_cdnProviderRegistry.fetchCDNProvider(_COMPANY_ID)
		).thenReturn(
			_cdnProvider
		);

		Mockito.when(
			_configurationProvider.getCompanyConfiguration(
				CDNConfiguration.class, _COMPANY_ID)
		).thenReturn(
			_cdnConfiguration
		);

		Mockito.when(
			_layout.getCompanyId()
		).thenReturn(
			_COMPANY_ID
		);

		Mockito.when(
			_layout.getGroupId()
		).thenReturn(
			_GROUP_ID
		);

		Mockito.when(
			_layout.getPlid()
		).thenReturn(
			_PLID
		);

		ReflectionTestUtil.setFieldValue(
			_cdnLayoutResponseHeaderContributor, "_infoItemServiceRegistry",
			CDNCacheTagBuilderTestUtil.mockInfoItemServiceRegistry());
		ReflectionTestUtil.setFieldValue(
			_cdnLayoutResponseHeaderContributor,
			"_infoSearchClassMapperRegistry",
			CDNCacheTagBuilderTestUtil.mockInfoSearchClassMapperRegistry());
		ReflectionTestUtil.setFieldValue(
			_cdnLayoutResponseHeaderContributor, "_assetEntryLocalService",
			_assetEntryLocalService);
		ReflectionTestUtil.setFieldValue(
			_cdnLayoutResponseHeaderContributor, "_assetListEntryLocalService",
			_assetListEntryLocalService);
		ReflectionTestUtil.setFieldValue(
			_cdnLayoutResponseHeaderContributor,
			"_assetListEntrySegmentsEntryRelLocalService",
			_assetListEntrySegmentsEntryRelLocalService);
		ReflectionTestUtil.setFieldValue(
			_cdnLayoutResponseHeaderContributor, "_assetPublisherHelper",
			_assetPublisherHelper);
		ReflectionTestUtil.setFieldValue(
			_cdnLayoutResponseHeaderContributor, "_cdnProviderRegistry",
			_cdnProviderRegistry);
		ReflectionTestUtil.setFieldValue(
			_cdnLayoutResponseHeaderContributor, "_configurationProvider",
			_configurationProvider);
		ReflectionTestUtil.setFieldValue(
			_cdnLayoutResponseHeaderContributor,
			"_fragmentEntryLinkLocalService", _fragmentEntryLinkLocalService);
		ReflectionTestUtil.setFieldValue(
			_cdnLayoutResponseHeaderContributor,
			"_layoutClassedModelUsageLocalService",
			_layoutClassedModelUsageLocalService);
		ReflectionTestUtil.setFieldValue(
			_cdnLayoutResponseHeaderContributor,
			"_layoutPageTemplateStructureLocalService",
			_layoutPageTemplateStructureLocalService);
		ReflectionTestUtil.setFieldValue(
			_cdnLayoutResponseHeaderContributor,
			"_layoutPageTemplateStructureRelLocalService",
			_layoutPageTemplateStructureRelLocalService);
		ReflectionTestUtil.setFieldValue(
			_cdnLayoutResponseHeaderContributor, "_portal", _portal);
		ReflectionTestUtil.setFieldValue(
			_cdnLayoutResponseHeaderContributor,
			"_portletPreferencesLocalService", _portletPreferencesLocalService);
		ReflectionTestUtil.setFieldValue(
			_cdnLayoutResponseHeaderContributor,
			"_portletPreferenceValueLocalService",
			_portletPreferenceValueLocalService);
		ReflectionTestUtil.setFieldValue(
			_cdnLayoutResponseHeaderContributor,
			"_segmentsExperienceLocalService", _segmentsExperienceLocalService);

		_mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, _themeDisplay);

		_themeDisplay.setLanguageId("en_US");
		_themeDisplay.setSiteDefaultLocale(LocaleUtil.US);
	}

	@Test
	@TestInfo("LPD-115489")
	public void testContribute() throws Exception {
		String cacheTags = StringBundler.concat(
			_NAMESPACE, "company", _COMPANY_ID, " ", _NAMESPACE, "group",
			_GROUP_ID, " ", _NAMESPACE, "layout", _PLID);

		Assert.assertEquals(cacheTags, _contribute(HttpMethods.GET, false));

		long masterLayoutPlid = RandomTestUtil.randomLong();

		Mockito.when(
			_layout.getMasterLayoutPlid()
		).thenReturn(
			masterLayoutPlid
		);

		Assert.assertEquals(
			StringBundler.concat(
				cacheTags, " ", _NAMESPACE, "layout", masterLayoutPlid),
			_contribute(HttpMethods.GET, false));

		Assert.assertNull(_contribute(HttpMethods.GET, true));
		Assert.assertNull(_contribute(HttpMethods.POST, false));

		Mockito.when(
			_cdnConfiguration.emitCacheTags()
		).thenReturn(
			false
		);

		Assert.assertNull(_contribute(HttpMethods.GET, false));

		Mockito.when(
			_cdnProviderRegistry.fetchCDNProvider(_COMPANY_ID)
		).thenReturn(
			null
		);

		Assert.assertNull(_contribute(HttpMethods.GET, false));
	}

	@Test
	@TestInfo("LPD-118071")
	public void testContributeCDNCacheControlHeader() throws Exception {
		int cacheControlMaxAge = RandomTestUtil.randomInt();

		Mockito.when(
			_cdnConfiguration.cacheControlMaxAge()
		).thenReturn(
			cacheControlMaxAge
		);

		String cdnCacheControlHeaderValue = "max-age=" + cacheControlMaxAge;

		Assert.assertEquals(
			cdnCacheControlHeaderValue,
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

		_themeDisplay.setI18nLanguageId("es_ES");
		_themeDisplay.setLanguageId("es_ES");

		Assert.assertEquals(
			cdnCacheControlHeaderValue,
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

		_themeDisplay.setI18nLanguageId("en_US");

		Assert.assertNull(
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

		_themeDisplay.setI18nLanguageId(null);

		Assert.assertNull(
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

		_themeDisplay.setLanguageId("en_US");
		_themeDisplay.setSignedIn(true);

		Assert.assertNull(
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

		_themeDisplay.setSignedIn(false);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		mockHttpServletResponse.setStatus(HttpServletResponse.SC_NOT_FOUND);

		Assert.assertNull(
			_getCDNCacheControlHeaderValue(mockHttpServletResponse));

		mockHttpServletResponse = new MockHttpServletResponse();

		mockHttpServletResponse.setStatus(
			HttpServletResponse.SC_MOVED_TEMPORARILY);

		Assert.assertNull(
			_getCDNCacheControlHeaderValue(mockHttpServletResponse));

		mockHttpServletResponse = new MockHttpServletResponse();

		mockHttpServletResponse.addCookie(
			new Cookie(
				RandomTestUtil.randomString(), RandomTestUtil.randomString()));

		Assert.assertNull(
			_getCDNCacheControlHeaderValue(mockHttpServletResponse));
		Assert.assertNull(
			_getCDNCacheControlHeaderValue(
				new MetaInfoCacheServletResponse(mockHttpServletResponse)));

		mockHttpServletResponse = new MockHttpServletResponse();

		mockHttpServletResponse.addCookie(
			new Cookie(
				CookiesConstants.NAME_JSESSIONID,
				RandomTestUtil.randomString()));

		MetaInfoCacheServletResponse metaInfoCacheServletResponse =
			new MetaInfoCacheServletResponse(mockHttpServletResponse);

		metaInfoCacheServletResponse.addCookie(
			new Cookie(
				CookiesConstants.NAME_COOKIE_SUPPORT,
				RandomTestUtil.randomString()));
		metaInfoCacheServletResponse.addCookie(
			new Cookie(
				CookiesConstants.NAME_GUEST_LANGUAGE_ID,
				RandomTestUtil.randomString()));

		Assert.assertEquals(
			cdnCacheControlHeaderValue,
			_getCDNCacheControlHeaderValue(metaInfoCacheServletResponse));

		mockHttpServletResponse = new MockHttpServletResponse();

		mockHttpServletResponse.addCookie(
			new Cookie(
				CookiesConstants.NAME_JSESSIONID,
				RandomTestUtil.randomString()));
		mockHttpServletResponse.addCookie(
			new Cookie(
				RandomTestUtil.randomString(), RandomTestUtil.randomString()));

		Assert.assertNull(
			_getCDNCacheControlHeaderValue(
				new MetaInfoCacheServletResponse(mockHttpServletResponse)));

		_themeDisplay.setAddSessionIdToURL(true);

		Assert.assertNull(
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

		_themeDisplay.setAddSessionIdToURL(false);

		Mockito.when(
			_cdnConfiguration.emitCacheTags()
		).thenReturn(
			false
		);

		mockHttpServletResponse = new MockHttpServletResponse();

		Assert.assertEquals(
			cdnCacheControlHeaderValue,
			_getCDNCacheControlHeaderValue(mockHttpServletResponse));
		Assert.assertNull(
			mockHttpServletResponse.getHeader(_CACHE_TAG_HEADER_NAME));

		Mockito.when(
			_cdnConfiguration.cacheControlMaxAge()
		).thenReturn(
			0
		);

		Assert.assertNull(
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

		Mockito.when(
			_cdnConfiguration.cacheControlMaxAge()
		).thenReturn(
			cacheControlMaxAge
		);

		Mockito.when(
			_cdnProviderRegistry.fetchCDNProvider(_COMPANY_ID)
		).thenReturn(
			null
		);

		Assert.assertNull(
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));
	}

	@Test
	@TestInfo("LPD-118085")
	public void testContributeCDNCacheControlHeaderWithForms()
		throws Exception {

		Mockito.when(
			_cdnConfiguration.cacheControlMaxAge()
		).thenReturn(
			RandomTestUtil.randomInt()
		);

		PortletPreferences portletPreferences = Mockito.mock(
			PortletPreferences.class);

		Mockito.when(
			portletPreferences.getPortletId()
		).thenReturn(
			PortletIdCodec.encode(
				DDMPortletKeys.DYNAMIC_DATA_MAPPING_FORM,
				RandomTestUtil.randomString())
		);

		Mockito.when(
			_portletPreferencesLocalService.getPortletPreferences(
				PortletKeys.PREFS_OWNER_ID_DEFAULT,
				PortletKeys.PREFS_OWNER_TYPE_LAYOUT, _PLID)
		).thenReturn(
			Collections.singletonList(portletPreferences)
		);

		Assert.assertNull(
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

		Mockito.when(
			portletPreferences.getPortletId()
		).thenReturn(
			RandomTestUtil.randomString()
		);

		Assert.assertNotNull(
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

		long masterLayoutPlid = RandomTestUtil.randomLong();

		Mockito.when(
			_layout.getMasterLayoutPlid()
		).thenReturn(
			masterLayoutPlid
		);

		String itemId = RandomTestUtil.randomString();

		JSONObject dataJSONObject = JSONUtil.put(
			"items",
			JSONUtil.put(
				itemId,
				JSONUtil.put("type", LayoutDataItemTypeConstants.TYPE_FORM)));

		_mockLayoutStructure(dataJSONObject, masterLayoutPlid);

		Assert.assertNull(
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

		dataJSONObject.put(
			"deletedItems", JSONUtil.put(JSONUtil.put("itemId", itemId)));

		Assert.assertNotNull(
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));
	}

	@Test
	@TestInfo("LPD-118085")
	public void testContributeCDNCacheControlHeaderWithSegmentsExperiences()
		throws Exception {

		Mockito.when(
			_cdnConfiguration.cacheControlMaxAge()
		).thenReturn(
			RandomTestUtil.randomInt()
		);

		Assert.assertNotNull(
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

		Mockito.verifyNoInteractions(_segmentsExperienceLocalService);

		_mockHttpServletRequest.setAttribute(
			SegmentsWebKeys.SEGMENTS_EXPERIENCE_IDS,
			new long[] {RandomTestUtil.randomLong()});

		_setSegmentsExperiencesCount(1);

		Assert.assertNotNull(
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

		_setSegmentsExperiencesCount(2);

		Assert.assertNull(
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));
	}

	@Test
	@TestInfo("LPD-118085")
	public void testContributeCDNCacheControlHeaderWithSegmentsVariations()
		throws Exception {

		Mockito.when(
			_cdnConfiguration.cacheControlMaxAge()
		).thenReturn(
			RandomTestUtil.randomInt()
		);

		Assert.assertNotNull(
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

		long assetListEntryId = _mockAssetListEntry(_GROUP_ID);

		try (MockedStatic<AssetRendererFactoryRegistryUtil>
				assetRendererFactoryRegistryUtilMockedStatic =
					Mockito.mockStatic(
						AssetRendererFactoryRegistryUtil.class)) {

			_mockAssetPublisher(assetListEntryId);

			_mockAssetListEntrySegmentsEntryRels(
				assetListEntryId, StringPool.BLANK);

			Assert.assertNotNull(
				_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

			_mockAssetListEntrySegmentsEntryRels(
				assetListEntryId, StringPool.BLANK, StringPool.BLANK);

			Assert.assertNull(
				_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

			Mockito.when(
				_portletPreferencesLocalService.getPortletPreferences(
					PortletKeys.PREFS_OWNER_ID_DEFAULT,
					PortletKeys.PREFS_OWNER_TYPE_LAYOUT, _PLID)
			).thenReturn(
				Collections.emptyList()
			);

			Assert.assertNotNull(
				_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

			String itemId = RandomTestUtil.randomString();

			JSONObject dataJSONObject = JSONUtil.put(
				"items",
				JSONUtil.put(
					itemId,
					JSONUtil.put(
						"config",
						JSONUtil.put(
							"collection",
							JSONUtil.put(
								"classPK", assetListEntryId
							).put(
								"type",
								InfoListItemSelectorReturnType.class.getName()
							))
					).put(
						"type", LayoutDataItemTypeConstants.TYPE_COLLECTION
					)));

			_mockLayoutStructure(dataJSONObject, _PLID);

			Assert.assertNull(
				_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

			_mockAssetListEntrySegmentsEntryRels(
				assetListEntryId, StringPool.BLANK);

			Assert.assertNotNull(
				_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

			long masterLayoutPlid = RandomTestUtil.randomLong();

			Mockito.when(
				_layout.getMasterLayoutPlid()
			).thenReturn(
				masterLayoutPlid
			);

			Mockito.when(
				_layoutPageTemplateStructureLocalService.
					fetchLayoutPageTemplateStructure(_GROUP_ID, _PLID)
			).thenReturn(
				null
			);

			_mockLayoutStructure(dataJSONObject, masterLayoutPlid);

			_mockAssetListEntrySegmentsEntryRels(
				assetListEntryId, StringPool.BLANK, StringPool.BLANK);

			Assert.assertNull(
				_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

			dataJSONObject.put(
				"deletedItems",
				JSONUtil.put(
					JSONUtil.put(
						"childrenItemIds", JSONUtil.put(itemId)
					).put(
						"itemId", RandomTestUtil.randomString()
					)));

			Assert.assertNotNull(
				_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));
		}
	}

	@Test
	@TestInfo("LPD-118085")
	public void testContributeCDNCacheControlHeaderWithStaleDirectives()
		throws Exception {

		int cacheControlMaxAge = RandomTestUtil.randomInt();

		Mockito.when(
			_cdnConfiguration.cacheControlMaxAge()
		).thenReturn(
			cacheControlMaxAge
		);

		int cacheControlStaleIfError = RandomTestUtil.randomInt();

		Mockito.when(
			_cdnConfiguration.cacheControlStaleIfError()
		).thenReturn(
			cacheControlStaleIfError
		);

		int cacheControlStaleWhileRevalidate = RandomTestUtil.randomInt();

		Mockito.when(
			_cdnConfiguration.cacheControlStaleWhileRevalidate()
		).thenReturn(
			cacheControlStaleWhileRevalidate
		);

		Assert.assertEquals(
			StringBundler.concat(
				"max-age=", cacheControlMaxAge, ", stale-while-revalidate=",
				cacheControlStaleWhileRevalidate, ", stale-if-error=",
				cacheControlStaleIfError),
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

		Mockito.when(
			_cdnConfiguration.cacheControlStaleWhileRevalidate()
		).thenReturn(
			0
		);

		Assert.assertEquals(
			StringBundler.concat(
				"max-age=", cacheControlMaxAge, ", stale-if-error=",
				cacheControlStaleIfError),
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

		Mockito.when(
			_cdnConfiguration.cacheControlStaleIfError()
		).thenReturn(
			0
		);

		Mockito.when(
			_cdnConfiguration.cacheControlStaleWhileRevalidate()
		).thenReturn(
			cacheControlStaleWhileRevalidate
		);

		Assert.assertEquals(
			StringBundler.concat(
				"max-age=", cacheControlMaxAge, ", stale-while-revalidate=",
				cacheControlStaleWhileRevalidate),
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

		Mockito.when(
			_cdnConfiguration.cacheControlMaxAge()
		).thenReturn(
			0
		);

		Assert.assertNull(
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));
	}

	@Test
	@TestInfo("LPD-115752")
	public void testContributeContentCacheTags() throws Exception {
		_mockCacheControlMaxAge();

		long layoutClassNameId = RandomTestUtil.randomLong();

		Mockito.when(
			_portal.fetchClassName(layoutClassNameId)
		).thenReturn(
			Layout.class.getName()
		);

		long displayPagePlid = RandomTestUtil.randomLong();

		_mockHttpServletRequest.setAttribute(
			LayoutDisplayPageWebKeys.LAYOUT_DISPLAY_PAGE_OBJECT_PROVIDER,
			_mockLayoutDisplayPageObjectProvider(
				layoutClassNameId, displayPagePlid));

		long linkedGroupId = RandomTestUtil.randomLong();

		_mockHttpServletRequest.setAttribute(
			WebKeys.LINKED_ASSET_ENTRY_IDS,
			SetUtil.fromArray(
				_mockAssetEntry(Group.class.getName(), linkedGroupId),
				_mockAssetEntry(
					User.class.getName(), RandomTestUtil.randomLong()),
				RandomTestUtil.randomLong()));

		FragmentEntryLink deletedFragmentEntryLink = _mockFragmentEntryLink(
			JSONUtil.put(
				"classNameId", layoutClassNameId
			).put(
				"classPK", RandomTestUtil.randomLong()
			));

		Mockito.when(
			deletedFragmentEntryLink.isDeleted()
		).thenReturn(
			true
		);

		long mappedGroupId = RandomTestUtil.randomLong();
		long mappedPlid = RandomTestUtil.randomLong();

		_mockFragmentEntryLinks(
			_PLID, deletedFragmentEntryLink,
			_mockFragmentEntryLink(
				JSONUtil.put(
					RandomTestUtil.randomString(),
					JSONUtil.put(
						RandomTestUtil.randomString(),
						JSONUtil.put(
							"classNameId", layoutClassNameId
						).put(
							"classPK", String.valueOf(mappedPlid)
						))
				).put(
					RandomTestUtil.randomString(),
					JSONUtil.putAll(
						JSONUtil.put(
							"className", Group.class.getName()
						).put(
							"classPK", mappedGroupId
						),
						JSONUtil.put(
							"className", User.class.getName()
						).put(
							"classPK", RandomTestUtil.randomLong()
						))
				)));

		long assetEntryClassNameId = RandomTestUtil.randomLong();

		Mockito.when(
			_portal.getClassNameId(AssetEntry.class)
		).thenReturn(
			assetEntryClassNameId
		);

		Mockito.when(
			_portal.getClassNameId(AssetEntry.class.getName())
		).thenReturn(
			assetEntryClassNameId
		);

		String itemType = RandomTestUtil.randomString();
		long itemTypeClassNameId = RandomTestUtil.randomLong();

		Mockito.when(
			_portal.getClassNameId(itemType)
		).thenReturn(
			itemTypeClassNameId
		);

		long backgroundImagePlid = RandomTestUtil.randomLong();

		_mockLayoutStructure(
			JSONUtil.put(
				"items",
				JSONUtil.put(
					RandomTestUtil.randomString(),
					_getCollectionJSONObject(
						RandomTestUtil.randomLong(), AssetEntry.class.getName())
				).put(
					RandomTestUtil.randomString(),
					_getCollectionJSONObject(
						RandomTestUtil.randomLong(), itemType)
				).put(
					RandomTestUtil.randomString(),
					JSONUtil.put(
						"config",
						JSONUtil.put(
							"styles",
							JSONUtil.put(
								"backgroundImage",
								JSONUtil.put(
									"className", Layout.class.getName()
								).put(
									"classPK", backgroundImagePlid
								)))
					).put(
						"type", LayoutDataItemTypeConstants.TYPE_CONTAINER
					)
				)),
			_PLID);

		long assetPublisherClassNameId = RandomTestUtil.randomLong();
		long assetPublisherGroupId = RandomTestUtil.randomLong();

		_mockAssetPublisher(
			new long[] {assetPublisherClassNameId},
			new long[] {_GROUP_ID, assetPublisherGroupId});

		long masterLayoutPlid = RandomTestUtil.randomLong();

		Mockito.when(
			_layout.getMasterLayoutPlid()
		).thenReturn(
			masterLayoutPlid
		);

		long masterLayoutMappedPlid = RandomTestUtil.randomLong();

		_mockFragmentEntryLinks(
			masterLayoutPlid,
			_mockFragmentEntryLink(
				JSONUtil.put(
					"className", Layout.class.getName()
				).put(
					"classPK", masterLayoutMappedPlid
				)));

		long layoutClassedModelUsageGroupId = RandomTestUtil.randomLong();

		_mockLayoutClassedModelUsages(
			_PLID,
			_mockLayoutClassedModelUsage(
				Group.class.getName(), layoutClassedModelUsageGroupId),
			_mockLayoutClassedModelUsage(
				User.class.getName(), RandomTestUtil.randomLong()));

		long masterLayoutLayoutClassedModelUsagePlid =
			RandomTestUtil.randomLong();

		_mockLayoutClassedModelUsages(
			masterLayoutPlid,
			_mockLayoutClassedModelUsage(
				Layout.class.getName(),
				masterLayoutLayoutClassedModelUsagePlid));

		long assetRendererFactoryClassNameId = RandomTestUtil.randomLong();

		try (MockedStatic<AssetRendererFactoryRegistryUtil>
				assetRendererFactoryRegistryUtilMockedStatic =
					Mockito.mockStatic(
						AssetRendererFactoryRegistryUtil.class)) {

			assetRendererFactoryRegistryUtilMockedStatic.when(
				() -> AssetRendererFactoryRegistryUtil.getClassNameIds(
					_COMPANY_ID, true)
			).thenReturn(
				new long[] {assetRendererFactoryClassNameId}
			);

			Assert.assertEquals(
				SetUtil.fromArray(
					_getCacheTag("company", _COMPANY_ID),
					_getCacheTag(
						"collection", _GROUP_ID, assetEntryClassNameId),
					_getCacheTag(
						"collection", _GROUP_ID, assetPublisherClassNameId),
					_getCacheTag(
						"collection", _GROUP_ID,
						assetRendererFactoryClassNameId),
					_getCacheTag("collection", _GROUP_ID, itemTypeClassNameId),
					_getCacheTag(
						"collection", assetPublisherGroupId,
						assetEntryClassNameId),
					_getCacheTag(
						"collection", assetPublisherGroupId,
						assetPublisherClassNameId),
					_getCacheTag("layout", _PLID),
					_getCacheTag("layout", backgroundImagePlid),
					_getCacheTag("layout", displayPagePlid),
					_getCacheTag("layout", mappedPlid),
					_getCacheTag(
						"layout", masterLayoutLayoutClassedModelUsagePlid),
					_getCacheTag("layout", masterLayoutMappedPlid),
					_getCacheTag("layout", masterLayoutPlid),
					_getCacheTag("group", _GROUP_ID),
					_getCacheTag("group", layoutClassedModelUsageGroupId),
					_getCacheTag("group", linkedGroupId),
					_getCacheTag("group", mappedGroupId)),
				_getCacheTags());
		}
	}

	@Test
	@TestInfo("LPD-115752")
	public void testContributeContentCacheTagsAboveCacheTagHeaderMaxBytes()
		throws Exception {

		_mockCacheControlMaxAge();

		Set<String> cacheTags = SetUtil.fromArray(
			_getCacheTag("company", _COMPANY_ID), _getCacheTag("layout", _PLID),
			_getCacheTag("group", _GROUP_ID));

		Assert.assertEquals(cacheTags, _getCacheTags());

		long fileEntryGroupId = RandomTestUtil.randomLong();
		long fileEntryId = RandomTestUtil.randomLong();

		AssetEntry assetEntry = Mockito.mock(AssetEntry.class);

		Mockito.when(
			assetEntry.getGroupId()
		).thenReturn(
			fileEntryGroupId
		);

		Mockito.when(
			_assetEntryLocalService.fetchEntry(
				DLFileEntry.class.getName(), fileEntryId)
		).thenReturn(
			assetEntry
		);

		String objectDefinitionClassName =
			ObjectDefinitionConstants.
				CLASS_NAME_PREFIX_CUSTOM_OBJECT_DEFINITION +
					RandomTestUtil.randomString();
		long objectEntryId = RandomTestUtil.randomLong();

		_mockLayoutClassedModelUsages(
			_PLID,
			_mockLayoutClassedModelUsage(
				FileEntry.class.getName(), fileEntryId),
			_mockLayoutClassedModelUsage(
				objectDefinitionClassName, objectEntryId),
			_mockLayoutClassedModelUsage(
				User.class.getName(), RandomTestUtil.randomLong()));

		String itemType = RandomTestUtil.randomString();
		long itemTypeClassNameId = RandomTestUtil.randomLong();

		Mockito.when(
			_portal.getClassNameId(itemType)
		).thenReturn(
			itemTypeClassNameId
		);

		long assetListEntryGroupId = RandomTestUtil.randomLong();

		_mockLayoutStructure(
			JSONUtil.put(
				"items",
				JSONUtil.put(
					RandomTestUtil.randomString(),
					_getCollectionJSONObject(
						_mockAssetListEntry(assetListEntryGroupId), itemType))),
			_PLID);

		Set<String> contentCacheTags = SetUtil.fromArray(
			_getCacheTag("file-entry", fileEntryId),
			_getCacheTag(
				"collection", assetListEntryGroupId, itemTypeClassNameId),
			_getCacheTag("object-entry", objectEntryId));

		contentCacheTags.addAll(cacheTags);

		Mockito.when(
			_cdnProvider.getCacheTagHeaderMaxBytes()
		).thenReturn(
			_getCacheTagHeaderValueLength(contentCacheTags)
		);

		Assert.assertEquals(contentCacheTags, _getCacheTags());

		Mockito.verify(
			_assetEntryLocalService, Mockito.never()
		).fetchEntry(
			Mockito.anyString(), Mockito.anyLong()
		);

		Mockito.when(
			_cdnProvider.getCacheTagHeaderMaxBytes()
		).thenReturn(
			_getCacheTagHeaderValueLength(contentCacheTags) - 1
		);

		cacheTags.add(_getCacheTag("overflow", 0));
		cacheTags.add(_getCacheTag("overflow", _GROUP_ID));
		cacheTags.add(_getCacheTag("overflow", assetListEntryGroupId));
		cacheTags.add(_getCacheTag("overflow", fileEntryGroupId));

		Assert.assertEquals(cacheTags, _getCacheTags());
	}

	@Test
	@TestInfo("LPD-115752")
	public void testContributeContentCacheTagsWithAssetListEntry()
		throws Exception {

		_mockCacheControlMaxAge();

		long assetEntryClassNameId = RandomTestUtil.randomLong();

		Mockito.when(
			_portal.getClassNameId(AssetEntry.class.getName())
		).thenReturn(
			assetEntryClassNameId
		);

		String itemType = RandomTestUtil.randomString();
		long itemTypeClassNameId = RandomTestUtil.randomLong();

		Mockito.when(
			_portal.getClassNameId(itemType)
		).thenReturn(
			itemTypeClassNameId
		);

		long assetListEntryGroupId = RandomTestUtil.randomLong();
		long scopeGroupId1 = RandomTestUtil.randomLong();
		long scopeGroupId2 = RandomTestUtil.randomLong();

		long assetListEntryId = _mockAssetListEntry(
			assetListEntryGroupId,
			StringBundler.concat(
				"groupIds=", scopeGroupId1, ",", scopeGroupId2));

		_mockLayoutStructure(
			JSONUtil.put(
				"items",
				JSONUtil.put(
					RandomTestUtil.randomString(),
					_getCollectionJSONObject(assetListEntryId, itemType)
				).put(
					RandomTestUtil.randomString(),
					_getCollectionJSONObject(
						RandomTestUtil.randomLong(), AssetEntry.class.getName())
				)),
			_PLID);

		long assetRendererFactoryClassNameId = RandomTestUtil.randomLong();

		try (MockedStatic<AssetRendererFactoryRegistryUtil>
				assetRendererFactoryRegistryUtilMockedStatic =
					Mockito.mockStatic(
						AssetRendererFactoryRegistryUtil.class)) {

			assetRendererFactoryRegistryUtilMockedStatic.when(
				() -> AssetRendererFactoryRegistryUtil.getClassNameIds(
					_COMPANY_ID, true)
			).thenReturn(
				new long[] {assetRendererFactoryClassNameId}
			);

			Assert.assertEquals(
				SetUtil.fromArray(
					_getCacheTag("company", _COMPANY_ID),
					_getCacheTag(
						"collection", _GROUP_ID, assetEntryClassNameId),
					_getCacheTag(
						"collection", _GROUP_ID,
						assetRendererFactoryClassNameId),
					_getCacheTag(
						"collection", assetListEntryGroupId,
						itemTypeClassNameId),
					_getCacheTag(
						"collection", scopeGroupId1, itemTypeClassNameId),
					_getCacheTag(
						"collection", scopeGroupId2, itemTypeClassNameId),
					_getCacheTag("layout", _PLID),
					_getCacheTag("group", _GROUP_ID)),
				_getCacheTags());

			_mockAssetListEntrySegmentsEntryRels(
				assetListEntryId, StringPool.BLANK,
				"groupIds=" + RandomTestUtil.randomLong());

			Assert.assertEquals(
				SetUtil.fromArray(
					_getCacheTag("company", _COMPANY_ID),
					_getCacheTag("layout", _PLID),
					_getCacheTag("group", _GROUP_ID)),
				_getCacheTags());
		}
	}

	@Test
	@TestInfo("LPD-115752")
	public void testContributeContentCacheTagsWithoutCDNCacheControlHeader()
		throws Exception {

		long linkedGroupId = RandomTestUtil.randomLong();

		_mockHttpServletRequest.setAttribute(
			WebKeys.LINKED_ASSET_ENTRY_IDS,
			SetUtil.fromArray(
				_mockAssetEntry(Group.class.getName(), linkedGroupId)));

		long layoutClassedModelUsageGroupId = RandomTestUtil.randomLong();

		_mockLayoutClassedModelUsages(
			_PLID,
			_mockLayoutClassedModelUsage(
				Group.class.getName(), layoutClassedModelUsageGroupId));

		long mappedGroupId = RandomTestUtil.randomLong();

		_mockFragmentEntryLinks(
			_PLID,
			_mockFragmentEntryLink(
				JSONUtil.put(
					"className", Group.class.getName()
				).put(
					"classPK", mappedGroupId
				)));

		Set<String> cacheTags = SetUtil.fromArray(
			_getCacheTag("company", _COMPANY_ID), _getCacheTag("layout", _PLID),
			_getCacheTag("group", _GROUP_ID));

		Assert.assertEquals(cacheTags, _getCacheTags());

		_mockCacheControlMaxAge();

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		mockHttpServletResponse.addCookie(
			new Cookie(
				RandomTestUtil.randomString(), RandomTestUtil.randomString()));

		Assert.assertEquals(cacheTags, _getCacheTags(mockHttpServletResponse));

		Mockito.verifyNoInteractions(
			_assetEntryLocalService, _fragmentEntryLinkLocalService,
			_layoutClassedModelUsageLocalService,
			_layoutPageTemplateStructureLocalService,
			_portletPreferencesLocalService);

		cacheTags.add(_getCacheTag("group", layoutClassedModelUsageGroupId));
		cacheTags.add(_getCacheTag("group", linkedGroupId));
		cacheTags.add(_getCacheTag("group", mappedGroupId));

		Assert.assertEquals(cacheTags, _getCacheTags());
	}

	@Test
	@TestInfo("LPD-115753")
	public void testContributeJournalArticleCacheTags() throws Exception {
		_mockCacheControlMaxAge();

		long journalArticleClassNameId = RandomTestUtil.randomLong();

		Mockito.when(
			_portal.fetchClassName(journalArticleClassNameId)
		).thenReturn(
			JournalArticle.class.getName()
		);

		long displayPageResourcePrimKey = RandomTestUtil.randomLong();

		_mockHttpServletRequest.setAttribute(
			LayoutDisplayPageWebKeys.LAYOUT_DISPLAY_PAGE_OBJECT_PROVIDER,
			_mockLayoutDisplayPageObjectProvider(
				journalArticleClassNameId, displayPageResourcePrimKey));

		long linkedResourcePrimKey = RandomTestUtil.randomLong();

		_mockHttpServletRequest.setAttribute(
			WebKeys.LINKED_ASSET_ENTRY_IDS,
			SetUtil.fromArray(
				_mockAssetEntry(
					JournalArticle.class.getName(), linkedResourcePrimKey)));

		long mappedResourcePrimKey = RandomTestUtil.randomLong();

		_mockFragmentEntryLinks(
			_PLID,
			_mockFragmentEntryLink(
				JSONUtil.put(
					RandomTestUtil.randomString(),
					JSONUtil.put(
						"classNameId", journalArticleClassNameId
					).put(
						"classPK", mappedResourcePrimKey
					))));

		Assert.assertEquals(
			SetUtil.fromArray(
				_getCacheTag("company", _COMPANY_ID),
				_getCacheTag("layout", _PLID), _getCacheTag("group", _GROUP_ID),
				_getCacheTag("journal-article", displayPageResourcePrimKey),
				_getCacheTag("journal-article", linkedResourcePrimKey),
				_getCacheTag("journal-article", mappedResourcePrimKey)),
			_getCacheTags());
	}

	@Test
	@TestInfo("LPD-115489")
	public void testContributeWithPrivateOrDraftLayout() throws Exception {
		Mockito.when(
			_layout.isPrivateLayout()
		).thenReturn(
			true
		);

		Assert.assertNull(_contribute(HttpMethods.GET, false));

		Mockito.when(
			_layout.isDraftLayout()
		).thenReturn(
			true
		);

		Mockito.when(
			_layout.isPrivateLayout()
		).thenReturn(
			false
		);

		Assert.assertNull(_contribute(HttpMethods.GET, false));
	}

	private String _contribute(String method, boolean signedIn)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest(method, RandomTestUtil.randomString());

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setSignedIn(signedIn);

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_cdnLayoutResponseHeaderContributor.contribute(
			mockHttpServletRequest, mockHttpServletResponse, _layout);

		return mockHttpServletResponse.getHeader(_CACHE_TAG_HEADER_NAME);
	}

	private String _getCDNCacheControlHeaderValue(
			HttpServletResponse httpServletResponse)
		throws Exception {

		_cdnLayoutResponseHeaderContributor.contribute(
			_mockHttpServletRequest, httpServletResponse, _layout);

		return httpServletResponse.getHeader(_CDN_CACHE_CONTROL_HEADER_NAME);
	}

	private String _getCacheTag(String prefix, long... ids) {
		return _NAMESPACE + prefix + StringUtil.merge(ids, "-");
	}

	private int _getCacheTagHeaderValueLength(Set<String> cacheTags) {
		String cacheTagHeaderValue = StringUtil.merge(cacheTags, " ");

		return cacheTagHeaderValue.length();
	}

	private Set<String> _getCacheTags() throws Exception {
		return _getCacheTags(new MockHttpServletResponse());
	}

	private Set<String> _getCacheTags(
			MockHttpServletResponse mockHttpServletResponse)
		throws Exception {

		_cdnLayoutResponseHeaderContributor.contribute(
			_mockHttpServletRequest, mockHttpServletResponse, _layout);

		return SetUtil.fromArray(
			StringUtil.split(
				mockHttpServletResponse.getHeader(_CACHE_TAG_HEADER_NAME),
				CharPool.SPACE));
	}

	private JSONObject _getCollectionJSONObject(
		long assetListEntryId, String itemType) {

		return JSONUtil.put(
			"config",
			JSONUtil.put(
				"collection",
				JSONUtil.put(
					"classPK", String.valueOf(assetListEntryId)
				).put(
					"itemType", itemType
				).put(
					"type", InfoListItemSelectorReturnType.class.getName()
				))
		).put(
			"type", LayoutDataItemTypeConstants.TYPE_COLLECTION
		);
	}

	private long _mockAssetEntry(String className, long classPK) {
		AssetEntry assetEntry = Mockito.mock(AssetEntry.class);

		Mockito.when(
			assetEntry.getClassName()
		).thenReturn(
			className
		);

		Mockito.when(
			assetEntry.getClassPK()
		).thenReturn(
			classPK
		);

		long assetEntryId = RandomTestUtil.randomLong();

		Mockito.when(
			_assetEntryLocalService.fetchEntry(assetEntryId)
		).thenReturn(
			assetEntry
		);

		return assetEntryId;
	}

	private long _mockAssetListEntry(long groupId, String... typeSettings) {
		AssetListEntry assetListEntry = Mockito.mock(AssetListEntry.class);

		long assetListEntryId = RandomTestUtil.randomLong();

		Mockito.when(
			assetListEntry.getAssetListEntryId()
		).thenReturn(
			assetListEntryId
		);

		Mockito.when(
			assetListEntry.getGroupId()
		).thenReturn(
			groupId
		);

		Mockito.when(
			_assetListEntryLocalService.fetchAssetListEntry(assetListEntryId)
		).thenReturn(
			assetListEntry
		);

		_mockAssetListEntrySegmentsEntryRels(assetListEntryId, typeSettings);

		return assetListEntryId;
	}

	private void _mockAssetListEntrySegmentsEntryRels(
		long assetListEntryId, String... typeSettings) {

		List<AssetListEntrySegmentsEntryRel> assetListEntrySegmentsEntryRels =
			TransformUtil.transformToList(
				typeSettings,
				curTypeSettings -> {
					AssetListEntrySegmentsEntryRel
						assetListEntrySegmentsEntryRel = Mockito.mock(
							AssetListEntrySegmentsEntryRel.class);

					Mockito.when(
						assetListEntrySegmentsEntryRel.getTypeSettings()
					).thenReturn(
						curTypeSettings
					);

					return assetListEntrySegmentsEntryRel;
				});

		Mockito.when(
			_assetListEntrySegmentsEntryRelLocalService.
				getAssetListEntrySegmentsEntryRels(
					assetListEntryId, QueryUtil.ALL_POS, QueryUtil.ALL_POS)
		).thenReturn(
			assetListEntrySegmentsEntryRels
		);

		Mockito.when(
			_assetListEntrySegmentsEntryRelLocalService.
				getAssetListEntrySegmentsEntryRelsCount(assetListEntryId)
		).thenReturn(
			typeSettings.length
		);
	}

	private void _mockAssetPublisher(long assetListEntryId) {
		jakarta.portlet.PortletPreferences jxPortletPreferences =
			_mockAssetPublisher(new long[0], new long[0]);

		String assetListEntryExternalReferenceCode =
			RandomTestUtil.randomString();

		Mockito.when(
			jxPortletPreferences.getValue(
				"assetListEntryExternalReferenceCode", null)
		).thenReturn(
			assetListEntryExternalReferenceCode
		);

		AssetListEntry assetListEntry = Mockito.mock(AssetListEntry.class);

		Mockito.when(
			assetListEntry.getAssetListEntryId()
		).thenReturn(
			assetListEntryId
		);

		Mockito.when(
			_assetListEntryLocalService.
				fetchAssetListEntryByExternalReferenceCode(
					assetListEntryExternalReferenceCode, _GROUP_ID)
		).thenReturn(
			assetListEntry
		);
	}

	private jakarta.portlet.PortletPreferences _mockAssetPublisher(
		long[] classNameIds, long[] groupIds) {

		PortletPreferences assetPublisherPortletPreferences = Mockito.mock(
			PortletPreferences.class);

		Mockito.when(
			assetPublisherPortletPreferences.getPortletId()
		).thenReturn(
			PortletIdCodec.encode(
				AssetPublisherPortletKeys.ASSET_PUBLISHER,
				RandomTestUtil.randomString())
		);

		PortletPreferences portletPreferences = Mockito.mock(
			PortletPreferences.class);

		Mockito.when(
			portletPreferences.getPortletId()
		).thenReturn(
			RandomTestUtil.randomString()
		);

		Mockito.when(
			_portletPreferencesLocalService.getPortletPreferences(
				PortletKeys.PREFS_OWNER_ID_DEFAULT,
				PortletKeys.PREFS_OWNER_TYPE_LAYOUT, _PLID)
		).thenReturn(
			Arrays.asList(assetPublisherPortletPreferences, portletPreferences)
		);

		jakarta.portlet.PortletPreferences jxPortletPreferences = Mockito.mock(
			jakarta.portlet.PortletPreferences.class);

		Mockito.when(
			_portletPreferenceValueLocalService.getPreferences(
				assetPublisherPortletPreferences)
		).thenReturn(
			jxPortletPreferences
		);

		Mockito.when(
			_assetPublisherHelper.getClassNameIds(
				Mockito.eq(jxPortletPreferences), Mockito.any())
		).thenReturn(
			classNameIds
		);

		Mockito.when(
			_assetPublisherHelper.getGroupIds(
				jxPortletPreferences, _GROUP_ID, _layout)
		).thenReturn(
			groupIds
		);

		return jxPortletPreferences;
	}

	private void _mockCacheControlMaxAge() {
		Mockito.when(
			_cdnConfiguration.cacheControlMaxAge()
		).thenReturn(
			RandomTestUtil.randomInt()
		);
	}

	private FragmentEntryLink _mockFragmentEntryLink(
		JSONObject editableValuesJSONObject) {

		FragmentEntryLink fragmentEntryLink = Mockito.mock(
			FragmentEntryLink.class);

		Mockito.when(
			fragmentEntryLink.getEditableValuesJSONObject()
		).thenReturn(
			editableValuesJSONObject
		);

		return fragmentEntryLink;
	}

	private void _mockFragmentEntryLinks(
		long plid, FragmentEntryLink... fragmentEntryLinks) {

		Mockito.when(
			_fragmentEntryLinkLocalService.getFragmentEntryLinksByPlid(
				_GROUP_ID, plid)
		).thenReturn(
			Arrays.asList(fragmentEntryLinks)
		);
	}

	private LayoutClassedModelUsage _mockLayoutClassedModelUsage(
		String className, long classPK) {

		LayoutClassedModelUsage layoutClassedModelUsage = Mockito.mock(
			LayoutClassedModelUsage.class);

		Mockito.when(
			layoutClassedModelUsage.getClassName()
		).thenReturn(
			className
		);

		Mockito.when(
			layoutClassedModelUsage.getClassPK()
		).thenReturn(
			classPK
		);

		return layoutClassedModelUsage;
	}

	private void _mockLayoutClassedModelUsages(
		long plid, LayoutClassedModelUsage... layoutClassedModelUsages) {

		Mockito.when(
			_layoutClassedModelUsageLocalService.
				getLayoutClassedModelUsagesByPlid(plid)
		).thenReturn(
			Arrays.asList(layoutClassedModelUsages)
		);
	}

	private LayoutDisplayPageObjectProvider<?>
		_mockLayoutDisplayPageObjectProvider(long classNameId, long classPK) {

		LayoutDisplayPageObjectProvider<?> layoutDisplayPageObjectProvider =
			Mockito.mock(LayoutDisplayPageObjectProvider.class);

		Mockito.when(
			layoutDisplayPageObjectProvider.getClassNameId()
		).thenReturn(
			classNameId
		);

		Mockito.when(
			layoutDisplayPageObjectProvider.getClassPK()
		).thenReturn(
			classPK
		);

		return layoutDisplayPageObjectProvider;
	}

	private void _mockLayoutStructure(JSONObject dataJSONObject, long plid) {
		LayoutPageTemplateStructure layoutPageTemplateStructure = Mockito.mock(
			LayoutPageTemplateStructure.class);

		long layoutPageTemplateStructureId = RandomTestUtil.randomLong();

		Mockito.when(
			layoutPageTemplateStructure.getLayoutPageTemplateStructureId()
		).thenReturn(
			layoutPageTemplateStructureId
		);

		Mockito.when(
			_layoutPageTemplateStructureLocalService.
				fetchLayoutPageTemplateStructure(_GROUP_ID, plid)
		).thenReturn(
			layoutPageTemplateStructure
		);

		LayoutPageTemplateStructureRel layoutPageTemplateStructureRel =
			Mockito.mock(LayoutPageTemplateStructureRel.class);

		Mockito.when(
			layoutPageTemplateStructureRel.getDataJSONObject()
		).thenReturn(
			dataJSONObject
		);

		Mockito.when(
			_layoutPageTemplateStructureRelLocalService.
				getLayoutPageTemplateStructureRels(
					layoutPageTemplateStructureId)
		).thenReturn(
			Collections.singletonList(layoutPageTemplateStructureRel)
		);
	}

	private void _setSegmentsExperiencesCount(int segmentsExperiencesCount) {
		Mockito.when(
			_segmentsExperienceLocalService.getSegmentsExperiencesCount(
				_GROUP_ID, _PLID, true)
		).thenReturn(
			segmentsExperiencesCount
		);
	}

	private static final String _CACHE_TAG_HEADER_NAME =
		RandomTestUtil.randomString();

	private static final String _NAMESPACE =
		RandomTestUtil.randomString();

	private static final String _CDN_CACHE_CONTROL_HEADER_NAME =
		RandomTestUtil.randomString();

	private static final long _COMPANY_ID = RandomTestUtil.randomLong();

	private static final long _GROUP_ID = RandomTestUtil.randomLong();

	private static final String _NAMESPACE = RandomTestUtil.randomString();

	private static final long _PLID = RandomTestUtil.randomLong();

	private final AssetEntryLocalService _assetEntryLocalService = Mockito.mock(
		AssetEntryLocalService.class);
	private final AssetListEntryLocalService _assetListEntryLocalService =
		Mockito.mock(AssetListEntryLocalService.class);
	private final AssetListEntrySegmentsEntryRelLocalService
		_assetListEntrySegmentsEntryRelLocalService = Mockito.mock(
			AssetListEntrySegmentsEntryRelLocalService.class);
	private final AssetPublisherHelper _assetPublisherHelper = Mockito.mock(
		AssetPublisherHelper.class);
	private final CDNConfiguration _cdnConfiguration = Mockito.mock(
		CDNConfiguration.class);
	private final CDNLayoutResponseHeaderContributor
		_cdnLayoutResponseHeaderContributor =
			new CDNLayoutResponseHeaderContributor();
	private final CDNProvider _cdnProvider = Mockito.mock(CDNProvider.class);
	private final CDNProviderRegistry _cdnProviderRegistry = Mockito.mock(
		CDNProviderRegistry.class);
	private final ConfigurationProvider _configurationProvider = Mockito.mock(
		ConfigurationProvider.class);
	private final FragmentEntryLinkLocalService _fragmentEntryLinkLocalService =
		Mockito.mock(FragmentEntryLinkLocalService.class);
	private final Layout _layout = Mockito.mock(Layout.class);
	private final LayoutClassedModelUsageLocalService
		_layoutClassedModelUsageLocalService = Mockito.mock(
			LayoutClassedModelUsageLocalService.class);
	private final LayoutPageTemplateStructureLocalService
		_layoutPageTemplateStructureLocalService = Mockito.mock(
			LayoutPageTemplateStructureLocalService.class);
	private final LayoutPageTemplateStructureRelLocalService
		_layoutPageTemplateStructureRelLocalService = Mockito.mock(
			LayoutPageTemplateStructureRelLocalService.class);
	private final MockHttpServletRequest _mockHttpServletRequest =
		new MockHttpServletRequest(
			HttpMethods.GET, RandomTestUtil.randomString());
	private final Portal _portal = Mockito.mock(Portal.class);
	private final PortletPreferenceValueLocalService
		_portletPreferenceValueLocalService = Mockito.mock(
			PortletPreferenceValueLocalService.class);
	private final PortletPreferencesLocalService
		_portletPreferencesLocalService = Mockito.mock(
			PortletPreferencesLocalService.class);
	private final SegmentsExperienceLocalService
		_segmentsExperienceLocalService = Mockito.mock(
			SegmentsExperienceLocalService.class);
	private final ThemeDisplay _themeDisplay = new ThemeDisplay();

}