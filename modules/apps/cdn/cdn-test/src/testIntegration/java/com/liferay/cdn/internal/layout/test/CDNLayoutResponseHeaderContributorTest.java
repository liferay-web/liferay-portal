/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.layout.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.asset.list.constants.AssetListEntryTypeConstants;
import com.liferay.asset.list.model.AssetListEntry;
import com.liferay.asset.list.service.AssetListEntryLocalService;
import com.liferay.asset.list.service.AssetListEntrySegmentsEntryRelLocalService;
import com.liferay.asset.publisher.constants.AssetPublisherPortletKeys;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.dynamic.data.mapping.constants.DDMPortletKeys;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.item.selector.criteria.InfoListItemSelectorReturnType;
import com.liferay.journal.constants.JournalContentPortletKeys;
import com.liferay.journal.constants.JournalFolderConstants;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.layout.provider.LayoutStructureProvider;
import com.liferay.layout.service.LayoutClassedModelUsageLocalService;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.io.StreamUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.test.util.CompanyConfigurationTemporarySwapper;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.Base64;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.UnicodePropertiesBuilder;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.segments.model.SegmentsEntry;
import com.liferay.segments.model.SegmentsExperience;
import com.liferay.segments.service.SegmentsExperienceLocalService;
import com.liferay.segments.test.util.SegmentsTestUtil;

import java.io.InputStream;

import java.net.HttpURLConnection;
import java.net.URL;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Gianmarco Brunialti Masera
 */
@RunWith(Arquillian.class)
public class CDNLayoutResponseHeaderContributorTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		UserTestUtil.setUser(TestPropsValues.getUser());
	}

	@FeatureFlag("LPD-107638")
	@Test
	@TestInfo("LPD-115489")
	public void testContribute() throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentPublishedLayout(
			_group, RandomTestUtil.randomString(),
			WorkflowConstants.STATUS_APPROVED);

		long companyId = TestPropsValues.getCompanyId();

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					_getCompanyConfigurationTemporarySwapper(companyId);
			CompanyConfigurationTemporarySwapper
				basicAuthCompanyConfigurationTemporarySwapper =
					new CompanyConfigurationTemporarySwapper(
						companyId,
						"com.liferay.portal.security.auto.login.basic.auth." +
							"header",
						HashMapDictionaryBuilder.<String, Object>put(
							"enabled", true
						).build())) {

			Assert.assertEquals(
				SetUtil.fromArray(
					"lfr-c" + companyId, "lfr-s" + _group.getGroupId(),
					"lfr-p" + layout.getPlid()),
				_getCacheTags(layout, false));
			Assert.assertNull(_getCacheTags(layout, true));

			Map<String, List<String>> headerFields = _getHeaderFields(
				null, layout, false);

			Assert.assertEquals(
				Collections.singletonList(_CDN_CACHE_CONTROL_HEADER_VALUE),
				headerFields.get("CDN-Cache-Control"));

			String cookie = _getCookie(headerFields);

			headerFields = _getHeaderFields(cookie, layout, false);

			Assert.assertEquals(
				Collections.singletonList(_CDN_CACHE_CONTROL_HEADER_VALUE),
				headerFields.get("CDN-Cache-Control"));
			Assert.assertNull(headerFields.get("Set-Cookie"));

			headerFields = _getHeaderFields(cookie, layout, true);

			Assert.assertNull(headerFields.get("CDN-Cache-Control"));
		}
	}

	@FeatureFlag("LPD-107638")
	@Test
	@TestInfo("LPD-115752")
	public void testContributeContentCacheTags() throws Exception {
		long dlFileEntryClassNameId = PortalUtil.getClassNameId(
			DLFileEntry.class);

		AssetListEntry assetListEntry =
			_assetListEntryLocalService.addAssetListEntry(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				RandomTestUtil.randomString(),
				AssetListEntryTypeConstants.TYPE_DYNAMIC,
				"anyAssetType=" + dlFileEntryClassNameId,
				ServiceContextTestUtil.getServiceContext(
					_group, TestPropsValues.getUserId()));

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		Layout draftLayout = layout.fetchDraftLayout();

		ContentLayoutTestUtil.addCollectionDisplayToLayout(
			JSONUtil.put(
				"classNameId", PortalUtil.getClassNameId(AssetListEntry.class)
			).put(
				"classPK", assetListEntry.getAssetListEntryId()
			).put(
				"itemType", assetListEntry.getAssetEntryType()
			).put(
				"type", InfoListItemSelectorReturnType.class.getName()
			),
			draftLayout, _layoutStructureProvider, null, null, 0,
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				draftLayout.getPlid()));

		ContentLayoutTestUtil.publishLayout(draftLayout, layout);

		Layout portletLayout = LayoutTestUtil.addTypePortletLayout(_group);

		LayoutTestUtil.addPortletToLayout(
			portletLayout, AssetPublisherPortletKeys.ASSET_PUBLISHER,
			HashMapBuilder.put(
				"anyAssetType",
				new String[] {String.valueOf(dlFileEntryClassNameId)}
			).build());

		long companyId = TestPropsValues.getCompanyId();

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					_getCompanyConfigurationTemporarySwapper(companyId)) {

			String dlFileEntryCollectionCacheTag = StringBundler.concat(
				"lfr-l", _group.getGroupId(), "-", dlFileEntryClassNameId);

			Assert.assertEquals(
				SetUtil.fromArray(
					"lfr-c" + companyId, dlFileEntryCollectionCacheTag,
					"lfr-p" + layout.getPlid(), "lfr-s" + _group.getGroupId()),
				_getCacheTags(layout, false));
			Assert.assertEquals(
				SetUtil.fromArray(
					"lfr-c" + companyId, dlFileEntryCollectionCacheTag,
					StringBundler.concat(
						"lfr-l", _group.getGroupId(), "-",
						PortalUtil.getClassNameId(AssetEntry.class)),
					"lfr-p" + portletLayout.getPlid(),
					"lfr-s" + _group.getGroupId()),
				_getCacheTags(portletLayout, false));
		}
	}

	@FeatureFlag("LPD-107638")
	@Test
	@TestInfo("LPD-115752")
	public void testContributeContentCacheTagsWithOtherScopes()
		throws Exception {

		_otherGroup = GroupTestUtil.addGroup();

		long dlFileEntryClassNameId = PortalUtil.getClassNameId(
			DLFileEntry.class);

		AssetListEntry assetListEntry =
			_assetListEntryLocalService.addAssetListEntry(
				null, TestPropsValues.getUserId(), _otherGroup.getGroupId(),
				RandomTestUtil.randomString(),
				AssetListEntryTypeConstants.TYPE_DYNAMIC,
				UnicodePropertiesBuilder.create(
					true
				).put(
					"anyAssetType", String.valueOf(dlFileEntryClassNameId)
				).put(
					"groupIds",
					StringBundler.concat(
						_otherGroup.getGroupId(), StringPool.COMMA,
						_group.getGroupId())
				).buildString(),
				ServiceContextTestUtil.getServiceContext(
					_otherGroup, TestPropsValues.getUserId()));

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		Layout draftLayout = layout.fetchDraftLayout();

		ContentLayoutTestUtil.addCollectionDisplayToLayout(
			JSONUtil.put(
				"classNameId", PortalUtil.getClassNameId(AssetListEntry.class)
			).put(
				"classPK", assetListEntry.getAssetListEntryId()
			).put(
				"itemType", assetListEntry.getAssetEntryType()
			).put(
				"type", InfoListItemSelectorReturnType.class.getName()
			),
			draftLayout, _layoutStructureProvider, null, null, 0,
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				draftLayout.getPlid()));

		ContentLayoutTestUtil.publishLayout(draftLayout, layout);

		long classPK = RandomTestUtil.randomLong();

		_layoutClassedModelUsageLocalService.addLayoutClassedModelUsage(
			_group.getGroupId(), null,
			PortalUtil.getClassNameId(JournalArticle.class), classPK,
			RandomTestUtil.randomString(),
			PortalUtil.getClassNameId(FragmentEntryLink.class),
			layout.getPlid(),
			ServiceContextTestUtil.getServiceContext(
				_group, TestPropsValues.getUserId()));

		long companyId = TestPropsValues.getCompanyId();

		Set<String> cacheTags = SetUtil.fromArray(
			"lfr-c" + companyId, "lfr-p" + layout.getPlid(),
			"lfr-s" + _group.getGroupId());

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					_getCompanyConfigurationTemporarySwapper(0, companyId)) {

			Assert.assertEquals(cacheTags, _getCacheTags(layout, false));
		}

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					_getCompanyConfigurationTemporarySwapper(companyId)) {

			cacheTags.add(
				StringBundler.concat(
					"lfr-l", _group.getGroupId(), "-", dlFileEntryClassNameId));
			cacheTags.add(
				StringBundler.concat(
					"lfr-l", _otherGroup.getGroupId(), "-",
					dlFileEntryClassNameId));
			cacheTags.add("lfr-wc" + classPK);

			Assert.assertEquals(cacheTags, _getCacheTags(layout, false));
		}
	}

	@FeatureFlag("LPD-107638")
	@Test
	@TestInfo("LPD-115753")
	public void testContributeJournalArticleCacheTags() throws Exception {
		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		Layout portletLayout = LayoutTestUtil.addTypePortletLayout(_group);

		LayoutTestUtil.addPortletToLayout(
			portletLayout, JournalContentPortletKeys.JOURNAL_CONTENT,
			HashMapBuilder.put(
				"articleId", new String[] {journalArticle.getArticleId()}
			).put(
				"groupId",
				new String[] {String.valueOf(journalArticle.getGroupId())}
			).build());

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		Layout draftLayout = layout.fetchDraftLayout();

		ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
			JSONUtil.put(
				RandomTestUtil.randomString(),
				JSONUtil.put(
					RandomTestUtil.randomString(),
					JSONUtil.put(
						"classNameId",
						PortalUtil.getClassNameId(JournalArticle.class)
					).put(
						"classPK", journalArticle.getResourcePrimKey()
					).put(
						"fieldId", "JournalArticle_title"
					))
			).toString(),
			draftLayout,
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				draftLayout.getPlid()));

		ContentLayoutTestUtil.publishLayout(draftLayout, layout);

		long companyId = TestPropsValues.getCompanyId();

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					_getCompanyConfigurationTemporarySwapper(companyId)) {

			String journalArticleCacheTag =
				"lfr-wc" + journalArticle.getResourcePrimKey();

			Assert.assertEquals(
				SetUtil.fromArray(
					"lfr-c" + companyId, "lfr-p" + layout.getPlid(),
					"lfr-s" + _group.getGroupId(), journalArticleCacheTag),
				_getCacheTags(layout, false));
			Assert.assertEquals(
				SetUtil.fromArray(
					"lfr-c" + companyId, "lfr-p" + portletLayout.getPlid(),
					"lfr-s" + _group.getGroupId(), journalArticleCacheTag),
				_getCacheTags(portletLayout, false));
		}
	}

	@FeatureFlag("LPD-107638")
	@Test
	@TestInfo("LPD-118071")
	public void testContributeWhenCDNIsDisabled() throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentPublishedLayout(
			_group, RandomTestUtil.randomString(),
			WorkflowConstants.STATUS_APPROVED);

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					new CompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId(),
						"com.liferay.cdn.configuration.CDNConfiguration",
						HashMapDictionaryBuilder.<String, Object>put(
							"cacheControlMaxAge", _CACHE_CONTROL_MAX_AGE
						).put(
							"emitCacheTags", true
						).put(
							"enabled", false
						).put(
							"providerKey", "custom"
						).build())) {

			Map<String, List<String>> headerFields = _getHeaderFields(
				null, layout, false);

			Assert.assertNull(headerFields.get("Cache-Tag"));
			Assert.assertNull(headerFields.get("CDN-Cache-Control"));
		}
	}

	@FeatureFlag(enable = false, value = "LPD-107638")
	@Test
	@TestInfo("LPD-115489")
	public void testContributeWithFeatureFlagDisabled() throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentPublishedLayout(
			_group, RandomTestUtil.randomString(),
			WorkflowConstants.STATUS_APPROVED);

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					_getCompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId())) {

			Assert.assertNull(_getCacheTags(layout, false));

			Map<String, List<String>> headerFields = _getHeaderFields(
				null, layout, false);

			Assert.assertNull(headerFields.get("CDN-Cache-Control"));
		}
	}

	@FeatureFlag("LPD-107638")
	@Test
	@TestInfo("LPD-118085")
	public void testContributeWithForms() throws Exception {
		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		Layout formLayout = LayoutTestUtil.addTypePortletLayout(_group);

		LayoutTestUtil.addPortletToLayout(
			formLayout, DDMPortletKeys.DYNAMIC_DATA_MAPPING_FORM,
			HashMapBuilder.put(
				RandomTestUtil.randomString(),
				new String[] {RandomTestUtil.randomString()}
			).build());

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					_getCompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId())) {

			Map<String, List<String>> headerFields = _getHeaderFields(
				null, layout, false);

			Assert.assertNotNull(headerFields.get("CDN-Cache-Control"));

			headerFields = _getHeaderFields(null, formLayout, false);

			Assert.assertNotNull(headerFields.get("Cache-Tag"));
			Assert.assertNull(headerFields.get("CDN-Cache-Control"));
		}
	}

	@FeatureFlag("LPD-107638")
	@Test
	@TestInfo("LPD-118071")
	public void testContributeWithSegmentsExperiences() throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentPublishedLayout(
			_group, RandomTestUtil.randomString(),
			WorkflowConstants.STATUS_APPROVED);

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					_getCompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId())) {

			Map<String, List<String>> headerFields = _getHeaderFields(
				null, layout, false);

			Assert.assertNotNull(headerFields.get("CDN-Cache-Control"));

			SegmentsExperience segmentsExperience =
				SegmentsTestUtil.addSegmentsExperience(
					_group.getGroupId(), layout.getPlid());

			headerFields = _getHeaderFields(null, layout, false);

			Assert.assertNotNull(headerFields.get("Cache-Tag"));
			Assert.assertNull(headerFields.get("CDN-Cache-Control"));

			_segmentsExperienceLocalService.deleteSegmentsExperience(
				segmentsExperience);

			headerFields = _getHeaderFields(null, layout, false);

			Assert.assertNotNull(headerFields.get("CDN-Cache-Control"));
		}
	}

	@FeatureFlag("LPD-107638")
	@Test
	@TestInfo("LPD-118085")
	public void testContributeWithSegmentsVariations() throws Exception {
		AssetListEntry assetListEntry =
			_assetListEntryLocalService.addAssetListEntry(
				RandomTestUtil.randomString(), TestPropsValues.getUserId(),
				_group.getGroupId(), RandomTestUtil.randomString(),
				AssetListEntryTypeConstants.TYPE_MANUAL,
				ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		LayoutTestUtil.addPortletToLayout(
			layout, AssetPublisherPortletKeys.ASSET_PUBLISHER,
			HashMapBuilder.put(
				"assetListEntryExternalReferenceCode",
				new String[] {assetListEntry.getExternalReferenceCode()}
			).put(
				"selectionStyle", new String[] {"asset-list"}
			).build());

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					_getCompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId())) {

			Map<String, List<String>> headerFields = _getHeaderFields(
				null, layout, false);

			Assert.assertNotNull(headerFields.get("CDN-Cache-Control"));
		}

		SegmentsEntry segmentsEntry = SegmentsTestUtil.addSegmentsEntry(
			_group.getGroupId());

		_assetListEntrySegmentsEntryRelLocalService.
			addAssetListEntrySegmentsEntryRel(
				TestPropsValues.getUserId(), _group.getGroupId(),
				assetListEntry.getAssetListEntryId(),
				segmentsEntry.getSegmentsEntryId(), StringPool.BLANK,
				ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					_getCompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId())) {

			Map<String, List<String>> headerFields = _getHeaderFields(
				null, layout, false);

			Assert.assertNotNull(headerFields.get("Cache-Tag"));
			Assert.assertNull(headerFields.get("CDN-Cache-Control"));
		}
	}

	private Set<String> _getCacheTags(Layout layout, boolean signedIn)
		throws Exception {

		Map<String, List<String>> headerFields = _getHeaderFields(
			null, layout, signedIn);

		List<String> cacheTagHeaderValues = headerFields.get("Cache-Tag");

		if (cacheTagHeaderValues == null) {
			return null;
		}

		return SetUtil.fromArray(StringUtil.split(cacheTagHeaderValues.get(0)));
	}

	private CompanyConfigurationTemporarySwapper
			_getCompanyConfigurationTemporarySwapper(
				int cacheControlMaxAge, long companyId)
		throws Exception {

		return new CompanyConfigurationTemporarySwapper(
			companyId, "com.liferay.cdn.configuration.CDNConfiguration",
			HashMapDictionaryBuilder.<String, Object>put(
				"cacheControlMaxAge", cacheControlMaxAge
			).put(
				"cacheControlStaleIfError", _CACHE_CONTROL_STALE_IF_ERROR
			).put(
				"cacheControlStaleWhileRevalidate",
				_CACHE_CONTROL_STALE_WHILE_REVALIDATE
			).put(
				"emitCacheTags", true
			).put(
				"enabled", true
			).put(
				"providerKey", "custom"
			).build());
	}

	private CompanyConfigurationTemporarySwapper
			_getCompanyConfigurationTemporarySwapper(long companyId)
		throws Exception {

		return _getCompanyConfigurationTemporarySwapper(
			_CACHE_CONTROL_MAX_AGE, companyId);
	}

	private String _getCookie(Map<String, List<String>> headerFields) {
		return StringUtil.merge(
			TransformUtil.transform(
				headerFields.get("Set-Cookie"),
				setCookieHeaderValue -> StringUtil.extractFirst(
					setCookieHeaderValue, StringPool.SEMICOLON)),
			"; ");
	}

	private Map<String, List<String>> _getHeaderFields(
			String cookie, Layout layout, boolean signedIn)
		throws Exception {

		URL url = new URL(
			StringBundler.concat(
				"http://localhost:", PortalUtil.getPortalServerPort(false),
				"/web", _group.getFriendlyURL(), layout.getFriendlyURL()));

		HttpURLConnection httpURLConnection =
			(HttpURLConnection)url.openConnection();

		if (cookie != null) {
			httpURLConnection.setRequestProperty("Cookie", cookie);
		}

		if (signedIn) {
			httpURLConnection.setRequestProperty(
				"Authorization",
				"Basic " + Base64.encode("test@liferay.com:test".getBytes()));
		}

		try (InputStream inputStream = httpURLConnection.getInputStream()) {
			Assert.assertEquals(
				HttpURLConnection.HTTP_OK, httpURLConnection.getResponseCode());

			StreamUtil.toByteArray(inputStream);

			return httpURLConnection.getHeaderFields();
		}
		finally {
			httpURLConnection.disconnect();
		}
	}

	private static final int _CACHE_CONTROL_MAX_AGE =
		RandomTestUtil.randomInt();

	private static final int _CACHE_CONTROL_STALE_IF_ERROR =
		RandomTestUtil.randomInt();

	private static final int _CACHE_CONTROL_STALE_WHILE_REVALIDATE =
		RandomTestUtil.randomInt();

	private static final String _CDN_CACHE_CONTROL_HEADER_VALUE =
		StringBundler.concat(
			"max-age=", _CACHE_CONTROL_MAX_AGE, ", stale-while-revalidate=",
			_CACHE_CONTROL_STALE_WHILE_REVALIDATE, ", stale-if-error=",
			_CACHE_CONTROL_STALE_IF_ERROR);

	@Inject
	private AssetListEntryLocalService _assetListEntryLocalService;

	@Inject
	private AssetListEntrySegmentsEntryRelLocalService
		_assetListEntrySegmentsEntryRelLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private LayoutClassedModelUsageLocalService
		_layoutClassedModelUsageLocalService;

	@Inject
	private LayoutStructureProvider _layoutStructureProvider;

	@DeleteAfterTestRun
	private Group _otherGroup;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

}