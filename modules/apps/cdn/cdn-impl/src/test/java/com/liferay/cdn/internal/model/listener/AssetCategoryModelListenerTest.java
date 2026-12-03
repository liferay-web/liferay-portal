/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.asset.entry.rel.model.AssetEntryAssetCategoryRel;
import com.liferay.asset.entry.rel.service.AssetEntryAssetCategoryRelLocalService;
import com.liferay.asset.kernel.model.AssetCategory;
import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.asset.kernel.model.AssetVocabulary;
import com.liferay.asset.kernel.model.AssetVocabularyConstants;
import com.liferay.asset.kernel.service.AssetEntryLocalService;
import com.liferay.asset.kernel.service.AssetVocabularyLocalService;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilderTestUtil;
import com.liferay.cdn.provider.CDNProvider;
import com.liferay.cdn.provider.CDNProviderRegistry;
import com.liferay.cdn.purge.CDNPurgeManager;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.UnicodePropertiesBuilder;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.site.navigation.menu.item.layout.constants.SiteNavigationMenuItemTypeConstants;
import com.liferay.site.navigation.model.SiteNavigationMenuItem;
import com.liferay.site.navigation.service.SiteNavigationMenuItemLocalService;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Gianmarco Brunialti Masera
 */
public class AssetCategoryModelListenerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws PortalException {
		AssetEntry assetEntry = Mockito.mock(AssetEntry.class);

		Mockito.when(
			assetEntry.getClassName()
		).thenReturn(
			Layout.class.getName()
		);

		Mockito.when(
			assetEntry.getClassNameId()
		).thenReturn(
			_CLASS_NAME_ID
		);

		Mockito.when(
			assetEntry.getClassPK()
		).thenReturn(
			_PLID
		);

		Mockito.when(
			assetEntry.getGroupId()
		).thenReturn(
			_GROUP_ID
		);

		Mockito.when(
			assetEntry.isVisible()
		).thenReturn(
			true
		);

		AssetEntryLocalService assetEntryLocalService = Mockito.mock(
			AssetEntryLocalService.class);

		Mockito.when(
			assetEntryLocalService.fetchEntry(_ASSET_ENTRY_ID)
		).thenReturn(
			assetEntry
		);

		ReflectionTestUtil.setFieldValue(
			_assetCategoryModelListener, "_assetEntryLocalService",
			assetEntryLocalService);

		AssetEntryAssetCategoryRel assetEntryAssetCategoryRel = Mockito.mock(
			AssetEntryAssetCategoryRel.class);

		Mockito.when(
			assetEntryAssetCategoryRel.getAssetEntryId()
		).thenReturn(
			_ASSET_ENTRY_ID
		);

		Mockito.when(
			_assetEntryAssetCategoryRelLocalService.
				getAssetEntryAssetCategoryRelsByAssetCategoryId(_CATEGORY_ID)
		).thenReturn(
			Collections.singletonList(assetEntryAssetCategoryRel)
		);

		Mockito.when(
			_assetEntryAssetCategoryRelLocalService.
				getAssetEntryAssetCategoryRelsCountByAssetCategoryId(
					_CATEGORY_ID)
		).thenReturn(
			1
		);

		ReflectionTestUtil.setFieldValue(
			_assetCategoryModelListener,
			"_assetEntryAssetCategoryRelLocalService",
			_assetEntryAssetCategoryRelLocalService);

		AssetVocabularyLocalService assetVocabularyLocalService = Mockito.mock(
			AssetVocabularyLocalService.class);

		AssetVocabulary internalAssetVocabulary = _mockAssetVocabulary(
			AssetVocabularyConstants.VISIBILITY_TYPE_INTERNAL);

		Mockito.when(
			assetVocabularyLocalService.fetchAssetVocabulary(
				_VOCABULARY_ID_INTERNAL)
		).thenReturn(
			internalAssetVocabulary
		);

		AssetVocabulary publicAssetVocabulary = _mockAssetVocabulary(
			AssetVocabularyConstants.VISIBILITY_TYPE_PUBLIC);

		Mockito.when(
			assetVocabularyLocalService.fetchAssetVocabulary(
				_VOCABULARY_ID_PUBLIC)
		).thenReturn(
			publicAssetVocabulary
		);

		ReflectionTestUtil.setFieldValue(
			_assetCategoryModelListener, "_assetVocabularyLocalService",
			assetVocabularyLocalService);

		CDNProvider cdnProvider = Mockito.mock(CDNProvider.class);

		Mockito.when(
			cdnProvider.getMaxCacheTagsPerRequest()
		).thenReturn(
			1
		);

		CDNProviderRegistry cdnProviderRegistry = Mockito.mock(
			CDNProviderRegistry.class);

		Mockito.when(
			cdnProviderRegistry.fetchCDNProvider(_COMPANY_ID)
		).thenReturn(
			cdnProvider
		);

		ReflectionTestUtil.setFieldValue(
			_assetCategoryModelListener, "_cdnProviderRegistry",
			cdnProviderRegistry);

		Group group = Mockito.mock(Group.class);

		Mockito.when(
			group.getGroupId()
		).thenReturn(
			_GROUP_ID
		);

		GroupLocalService groupLocalService = Mockito.mock(
			GroupLocalService.class);

		Mockito.when(
			groupLocalService.getGroup(_GROUP_ID)
		).thenReturn(
			group
		);

		ReflectionTestUtil.setFieldValue(
			_assetCategoryModelListener, "_groupLocalService",
			groupLocalService);

		ReflectionTestUtil.setFieldValue(
			_assetCategoryModelListener, "_siteNavigationMenuItemLocalService",
			_siteNavigationMenuItemLocalService);

		_assetCategoryModelListener.cdnPurgeManager = _cdnPurgeManager;
	}

	@Test
	@TestInfo("LPD-118087")
	public void testContribute() throws PortalException {
		AssetCategory assetCategory = _mockAssetCategory(
			RandomTestUtil.randomString(), 0, RandomTestUtil.randomString(),
			_VOCABULARY_ID_PUBLIC);

		String overflowCacheTag = _NAMESPACE + "overflow" + _GROUP_ID;
		String pageCacheTag = _NAMESPACE + "layout" + _PLID;

		Assert.assertEquals(
			SetUtil.fromArray(overflowCacheTag, pageCacheTag),
			_contribute(assetCategory, assetCategory));

		String collectionCacheTag = StringBundler.concat(
			_NAMESPACE, "collection", _GROUP_ID, "-", _CLASS_NAME_ID);

		Assert.assertEquals(
			SetUtil.fromArray(
				collectionCacheTag, overflowCacheTag, pageCacheTag),
			_contribute(assetCategory, null));

		AssetCategory internalAssetCategory = _mockAssetCategory(
			RandomTestUtil.randomString(), 0, RandomTestUtil.randomString(),
			_VOCABULARY_ID_INTERNAL);

		Assert.assertEquals(
			Collections.emptySet(),
			_contribute(internalAssetCategory, internalAssetCategory));
		Assert.assertEquals(
			Collections.emptySet(), _contribute(internalAssetCategory, null));
		Assert.assertEquals(
			SetUtil.fromArray(overflowCacheTag, pageCacheTag),
			_contribute(assetCategory, internalAssetCategory));

		long siteNavigationMenuItemGroupId = RandomTestUtil.randomLong();

		List<SiteNavigationMenuItem> siteNavigationMenuItems = Arrays.asList(
			_mockSiteNavigationMenuItem(
				_COMPANY_ID, _EXTERNAL_REFERENCE_CODE_INTERNAL,
				RandomTestUtil.randomLong()),
			_mockSiteNavigationMenuItem(
				_COMPANY_ID, _EXTERNAL_REFERENCE_CODE_PUBLIC,
				siteNavigationMenuItemGroupId),
			_mockSiteNavigationMenuItem(
				RandomTestUtil.randomLong(), _EXTERNAL_REFERENCE_CODE_PUBLIC,
				RandomTestUtil.randomLong()));

		Mockito.when(
			_siteNavigationMenuItemLocalService.getSiteNavigationMenuItems(
				SiteNavigationMenuItemTypeConstants.ASSET_VOCABULARY)
		).thenReturn(
			siteNavigationMenuItems
		);

		String siteCacheTag =
			_NAMESPACE + "group" + siteNavigationMenuItemGroupId;

		Assert.assertEquals(
			SetUtil.fromArray(overflowCacheTag, pageCacheTag, siteCacheTag),
			_contribute(assetCategory, assetCategory));

		Assert.assertEquals(
			Collections.emptySet(),
			_contribute(internalAssetCategory, internalAssetCategory));

		Mockito.when(
			_assetEntryAssetCategoryRelLocalService.
				getAssetEntryAssetCategoryRelsCountByAssetCategoryId(
					_CATEGORY_ID)
		).thenReturn(
			2
		);

		Assert.assertEquals(
			SetUtil.fromArray(
				_NAMESPACE + "group" + _GROUP_ID, siteCacheTag),
			_contribute(assetCategory, null));
	}

	@Test
	@TestInfo("LPD-118087")
	public void testOnAfterCreate() {
		_assetCategoryModelListener.onAfterCreate(
			_mockAssetCategory(
				RandomTestUtil.randomString(), 0, RandomTestUtil.randomString(),
				_VOCABULARY_ID_PUBLIC));

		Mockito.verifyNoInteractions(_cdnPurgeManager);
	}

	@Test
	@TestInfo("LPD-118087")
	public void testOnAfterRemove() {
		_assetCategoryModelListener.onAfterRemove(
			_mockAssetCategory(
				RandomTestUtil.randomString(), 0, RandomTestUtil.randomString(),
				_VOCABULARY_ID_PUBLIC));

		Mockito.verifyNoInteractions(_cdnPurgeManager);
	}

	@Test
	@TestInfo("LPD-118087")
	public void testOnAfterUpdate() {
		String name = RandomTestUtil.randomString();
		long parentCategoryId = RandomTestUtil.randomLong();
		String title = RandomTestUtil.randomString();

		AssetCategory assetCategory = _mockAssetCategory(
			name, parentCategoryId, title, _VOCABULARY_ID_PUBLIC);

		_assetCategoryModelListener.onAfterUpdate(
			_mockAssetCategory(
				name, parentCategoryId, title, _VOCABULARY_ID_PUBLIC),
			assetCategory);

		Mockito.verifyNoInteractions(_cdnPurgeManager);

		for (AssetCategory originalAssetCategory :
				new AssetCategory[] {
					_mockAssetCategory(
						RandomTestUtil.randomString(), parentCategoryId, title,
						_VOCABULARY_ID_PUBLIC),
					_mockAssetCategory(
						name, RandomTestUtil.randomLong(), title,
						_VOCABULARY_ID_PUBLIC),
					_mockAssetCategory(
						name, parentCategoryId, RandomTestUtil.randomString(),
						_VOCABULARY_ID_PUBLIC),
					_mockAssetCategory(
						name, parentCategoryId, title, _VOCABULARY_ID_INTERNAL)
				}) {

			_assetCategoryModelListener.onAfterUpdate(
				originalAssetCategory, assetCategory);

			Mockito.verify(
				_cdnPurgeManager
			).purge(
				originalAssetCategory, assetCategory
			);
		}
	}

	private Set<String> _contribute(
			AssetCategory originalAssetCategory, AssetCategory assetCategory)
		throws PortalException {

		CDNCacheTagBuilder cdnCacheTagBuilder =
			CDNCacheTagBuilderTestUtil.create(_NAMESPACE);

		_assetCategoryModelListener.contribute(
			cdnCacheTagBuilder, originalAssetCategory, assetCategory);

		return cdnCacheTagBuilder.build();
	}

	private AssetCategory _mockAssetCategory(
		String name, long parentCategoryId, String title, long vocabularyId) {

		AssetCategory assetCategory = Mockito.mock(AssetCategory.class);

		Mockito.when(
			assetCategory.getCategoryId()
		).thenReturn(
			_CATEGORY_ID
		);

		Mockito.when(
			assetCategory.getCompanyId()
		).thenReturn(
			_COMPANY_ID
		);

		Mockito.when(
			assetCategory.getGroupId()
		).thenReturn(
			_GROUP_ID
		);

		Mockito.when(
			assetCategory.getName()
		).thenReturn(
			name
		);

		Mockito.when(
			assetCategory.getParentCategoryId()
		).thenReturn(
			parentCategoryId
		);

		Mockito.when(
			assetCategory.getTitle()
		).thenReturn(
			title
		);

		Mockito.when(
			assetCategory.getVocabularyId()
		).thenReturn(
			vocabularyId
		);

		return assetCategory;
	}

	private AssetVocabulary _mockAssetVocabulary(int visibilityType) {
		AssetVocabulary assetVocabulary = Mockito.mock(AssetVocabulary.class);

		String externalReferenceCode = _EXTERNAL_REFERENCE_CODE_PUBLIC;

		if (visibilityType ==
				AssetVocabularyConstants.VISIBILITY_TYPE_INTERNAL) {

			externalReferenceCode = _EXTERNAL_REFERENCE_CODE_INTERNAL;
		}

		Mockito.when(
			assetVocabulary.getExternalReferenceCode()
		).thenReturn(
			externalReferenceCode
		);

		Mockito.when(
			assetVocabulary.getVisibilityType()
		).thenReturn(
			visibilityType
		);

		return assetVocabulary;
	}

	private SiteNavigationMenuItem _mockSiteNavigationMenuItem(
		long companyId, String externalReferenceCode, long groupId) {

		SiteNavigationMenuItem siteNavigationMenuItem = Mockito.mock(
			SiteNavigationMenuItem.class);

		Mockito.when(
			siteNavigationMenuItem.getCompanyId()
		).thenReturn(
			companyId
		);

		Mockito.when(
			siteNavigationMenuItem.getGroupId()
		).thenReturn(
			groupId
		);

		Mockito.when(
			siteNavigationMenuItem.getTypeSettings()
		).thenReturn(
			UnicodePropertiesBuilder.create(
				true
			).put(
				"externalReferenceCode", externalReferenceCode
			).buildString()
		);

		return siteNavigationMenuItem;
	}

	private static final long _ASSET_ENTRY_ID = RandomTestUtil.randomLong();

	private static final String _NAMESPACE =
		RandomTestUtil.randomString();

	private static final long _CATEGORY_ID = RandomTestUtil.randomLong();

	private static final long _CLASS_NAME_ID = RandomTestUtil.randomLong();

	private static final long _COMPANY_ID = RandomTestUtil.randomLong();

	private static final String _EXTERNAL_REFERENCE_CODE_INTERNAL =
		RandomTestUtil.randomString();

	private static final String _EXTERNAL_REFERENCE_CODE_PUBLIC =
		RandomTestUtil.randomString();

	private static final long _GROUP_ID = RandomTestUtil.randomLong();

	private static final long _PLID = RandomTestUtil.randomLong();

	private static final long _VOCABULARY_ID_INTERNAL =
		RandomTestUtil.randomLong();

	private static final long _VOCABULARY_ID_PUBLIC =
		RandomTestUtil.randomLong();

	private final AssetCategoryModelListener _assetCategoryModelListener =
		new AssetCategoryModelListener();
	private final AssetEntryAssetCategoryRelLocalService
		_assetEntryAssetCategoryRelLocalService = Mockito.mock(
			AssetEntryAssetCategoryRelLocalService.class);
	private final CDNPurgeManager _cdnPurgeManager = Mockito.mock(
		CDNPurgeManager.class);
	private final SiteNavigationMenuItemLocalService
		_siteNavigationMenuItemLocalService = Mockito.mock(
			SiteNavigationMenuItemLocalService.class);

}