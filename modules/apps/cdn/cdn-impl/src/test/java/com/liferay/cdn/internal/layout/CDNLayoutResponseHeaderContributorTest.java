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
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilderTestUtil;
import com.liferay.cdn.provider.CDNProvider;
import com.liferay.cdn.provider.CDNProviderRegistry;
import com.liferay.dynamic.data.mapping.constants.DDMPortletKeys;
import com.liferay.item.selector.criteria.InfoListItemSelectorReturnType;
import com.liferay.layout.page.template.model.LayoutPageTemplateStructure;
import com.liferay.layout.page.template.model.LayoutPageTemplateStructureRel;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureLocalService;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureRelLocalService;
import com.liferay.layout.util.constants.LayoutDataItemTypeConstants;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.json.JSONFactoryImpl;
import com.liferay.portal.kernel.cookies.constants.CookiesConstants;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.PortletPreferences;
import com.liferay.portal.kernel.portlet.PortletIdCodec;
import com.liferay.portal.kernel.service.PortletPreferenceValueLocalService;
import com.liferay.portal.kernel.service.PortletPreferencesLocalService;
import com.liferay.portal.kernel.servlet.HttpMethods;
import com.liferay.portal.kernel.servlet.MetaInfoCacheServletResponse;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortletKeys;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.segments.constants.SegmentsWebKeys;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;

import java.util.Collections;

import org.junit.Assert;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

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
			_cdnLayoutResponseHeaderContributor, "_assetListEntryLocalService",
			_assetListEntryLocalService);
		ReflectionTestUtil.setFieldValue(
			_cdnLayoutResponseHeaderContributor,
			"_assetListEntrySegmentsEntryRelLocalService",
			_assetListEntrySegmentsEntryRelLocalService);
		ReflectionTestUtil.setFieldValue(
			_cdnLayoutResponseHeaderContributor, "_cdnProviderRegistry",
			_cdnProviderRegistry);
		ReflectionTestUtil.setFieldValue(
			_cdnLayoutResponseHeaderContributor, "_configurationProvider",
			_configurationProvider);
		ReflectionTestUtil.setFieldValue(
			_cdnLayoutResponseHeaderContributor,
			"_layoutPageTemplateStructureLocalService",
			_layoutPageTemplateStructureLocalService);
		ReflectionTestUtil.setFieldValue(
			_cdnLayoutResponseHeaderContributor,
			"_layoutPageTemplateStructureRelLocalService",
			_layoutPageTemplateStructureRelLocalService);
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

		long assetListEntryId = RandomTestUtil.randomLong();

		_mockAssetPublisher(assetListEntryId);

		_setAssetListEntrySegmentsEntryRelsCount(assetListEntryId, 1);

		Assert.assertNotNull(
			_getCDNCacheControlHeaderValue(new MockHttpServletResponse()));

		_setAssetListEntrySegmentsEntryRelsCount(assetListEntryId, 2);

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

		_setAssetListEntrySegmentsEntryRelsCount(assetListEntryId, 1);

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

		_setAssetListEntrySegmentsEntryRelsCount(assetListEntryId, 2);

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

	private void _mockAssetPublisher(long assetListEntryId) {
		PortletPreferences portletPreferences = Mockito.mock(
			PortletPreferences.class);

		Mockito.when(
			portletPreferences.getPortletId()
		).thenReturn(
			PortletIdCodec.encode(
				AssetPublisherPortletKeys.ASSET_PUBLISHER,
				RandomTestUtil.randomString())
		);

		Mockito.when(
			_portletPreferencesLocalService.getPortletPreferences(
				PortletKeys.PREFS_OWNER_ID_DEFAULT,
				PortletKeys.PREFS_OWNER_TYPE_LAYOUT, _PLID)
		).thenReturn(
			Collections.singletonList(portletPreferences)
		);

		jakarta.portlet.PortletPreferences jxPortletPreferences = Mockito.mock(
			jakarta.portlet.PortletPreferences.class);

		String assetListEntryExternalReferenceCode =
			RandomTestUtil.randomString();

		Mockito.when(
			jxPortletPreferences.getValue(
				"assetListEntryExternalReferenceCode", null)
		).thenReturn(
			assetListEntryExternalReferenceCode
		);

		Mockito.when(
			_portletPreferenceValueLocalService.getPreferences(
				portletPreferences)
		).thenReturn(
			jxPortletPreferences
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

	private void _setAssetListEntrySegmentsEntryRelsCount(
		long assetListEntryId, int assetListEntrySegmentsEntryRelsCount) {

		Mockito.when(
			_assetListEntrySegmentsEntryRelLocalService.
				getAssetListEntrySegmentsEntryRelsCount(assetListEntryId)
		).thenReturn(
			assetListEntrySegmentsEntryRelsCount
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

	private final AssetListEntryLocalService _assetListEntryLocalService =
		Mockito.mock(AssetListEntryLocalService.class);
	private final AssetListEntrySegmentsEntryRelLocalService
		_assetListEntrySegmentsEntryRelLocalService = Mockito.mock(
			AssetListEntrySegmentsEntryRelLocalService.class);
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
	private final Layout _layout = Mockito.mock(Layout.class);
	private final LayoutPageTemplateStructureLocalService
		_layoutPageTemplateStructureLocalService = Mockito.mock(
			LayoutPageTemplateStructureLocalService.class);
	private final LayoutPageTemplateStructureRelLocalService
		_layoutPageTemplateStructureRelLocalService = Mockito.mock(
			LayoutPageTemplateStructureRelLocalService.class);
	private final MockHttpServletRequest _mockHttpServletRequest =
		new MockHttpServletRequest(
			HttpMethods.GET, RandomTestUtil.randomString());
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