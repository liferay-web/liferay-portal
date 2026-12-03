/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.asset.kernel.model.AssetTag;
import com.liferay.asset.kernel.service.AssetEntryLocalService;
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
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Collections;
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
public class AssetTagModelListenerTest {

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

		Mockito.when(
			_assetEntryLocalService.getAssetTagAssetEntries(_TAG_ID)
		).thenReturn(
			Collections.singletonList(assetEntry)
		);

		Mockito.when(
			_assetEntryLocalService.getAssetTagAssetEntriesCount(_TAG_ID)
		).thenReturn(
			1
		);

		ReflectionTestUtil.setFieldValue(
			_assetTagModelListener, "_assetEntryLocalService",
			_assetEntryLocalService);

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
			_assetTagModelListener, "_cdnProviderRegistry",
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
			_assetTagModelListener, "_groupLocalService", groupLocalService);

		_assetTagModelListener.cdnPurgeManager = _cdnPurgeManager;
	}

	@Test
	@TestInfo("LPD-118087")
	public void testContribute() throws PortalException {
		AssetTag assetTag = _mockAssetTag(RandomTestUtil.randomString());

		String overflowCacheTag = _NAMESPACE + "overflow" + _GROUP_ID;
		String pageCacheTag = _NAMESPACE + "layout" + _PLID;

		Assert.assertEquals(
			SetUtil.fromArray(overflowCacheTag, pageCacheTag),
			_contribute(assetTag, assetTag));
		Assert.assertEquals(
			SetUtil.fromArray(
				StringBundler.concat(
					_NAMESPACE, "collection", _GROUP_ID, "-",
					_CLASS_NAME_ID),
				overflowCacheTag, pageCacheTag),
			_contribute(assetTag, null));

		Mockito.when(
			_assetEntryLocalService.getAssetTagAssetEntriesCount(_TAG_ID)
		).thenReturn(
			2
		);

		Assert.assertEquals(
			Collections.singleton(_NAMESPACE + "group" + _GROUP_ID),
			_contribute(assetTag, null));
	}

	@Test
	@TestInfo("LPD-118087")
	public void testOnAfterCreate() {
		_assetTagModelListener.onAfterCreate(
			_mockAssetTag(RandomTestUtil.randomString()));

		Mockito.verifyNoInteractions(_cdnPurgeManager);
	}

	@Test
	@TestInfo("LPD-118087")
	public void testOnAfterRemove() {
		_assetTagModelListener.onAfterRemove(
			_mockAssetTag(RandomTestUtil.randomString()));

		Mockito.verifyNoInteractions(_cdnPurgeManager);
	}

	@Test
	@TestInfo("LPD-118087")
	public void testOnAfterUpdate() {
		String name = RandomTestUtil.randomString();

		AssetTag assetTag = _mockAssetTag(name);

		_assetTagModelListener.onAfterUpdate(_mockAssetTag(name), assetTag);

		Mockito.verifyNoInteractions(_cdnPurgeManager);

		AssetTag originalAssetTag = _mockAssetTag(
			RandomTestUtil.randomString());

		_assetTagModelListener.onAfterUpdate(originalAssetTag, assetTag);

		Mockito.verify(
			_cdnPurgeManager
		).purge(
			originalAssetTag, assetTag
		);
	}

	@Test
	@TestInfo("LPD-118087")
	public void testOnBeforeRemove() {
		AssetTag assetTag = _mockAssetTag(RandomTestUtil.randomString());

		_assetTagModelListener.onBeforeRemove(assetTag);

		Mockito.verify(
			_cdnPurgeManager
		).purge(
			assetTag, null
		);
	}

	private Set<String> _contribute(
			AssetTag originalAssetTag, AssetTag assetTag)
		throws PortalException {

		CDNCacheTagBuilder cdnCacheTagBuilder =
			CDNCacheTagBuilderTestUtil.create(_NAMESPACE);

		_assetTagModelListener.contribute(
			cdnCacheTagBuilder, originalAssetTag, assetTag);

		return cdnCacheTagBuilder.build();
	}

	private AssetTag _mockAssetTag(String name) {
		AssetTag assetTag = Mockito.mock(AssetTag.class);

		Mockito.when(
			assetTag.getCompanyId()
		).thenReturn(
			_COMPANY_ID
		);

		Mockito.when(
			assetTag.getGroupId()
		).thenReturn(
			_GROUP_ID
		);

		Mockito.when(
			assetTag.getName()
		).thenReturn(
			name
		);

		Mockito.when(
			assetTag.getTagId()
		).thenReturn(
			_TAG_ID
		);

		return assetTag;
	}

	private static final String _NAMESPACE =
		RandomTestUtil.randomString();

	private static final long _CLASS_NAME_ID = RandomTestUtil.randomLong();

	private static final long _COMPANY_ID = RandomTestUtil.randomLong();

	private static final long _GROUP_ID = RandomTestUtil.randomLong();

	private static final long _PLID = RandomTestUtil.randomLong();

	private static final long _TAG_ID = RandomTestUtil.randomLong();

	private final AssetEntryLocalService _assetEntryLocalService = Mockito.mock(
		AssetEntryLocalService.class);
	private final AssetTagModelListener _assetTagModelListener =
		new AssetTagModelListener();
	private final CDNPurgeManager _cdnPurgeManager = Mockito.mock(
		CDNPurgeManager.class);

}