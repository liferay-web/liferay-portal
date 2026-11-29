/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.service;

import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.asset.kernel.service.AssetEntryLocalService;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilderTestUtil;
import com.liferay.cdn.purge.CDNPurgeManager;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Collections;
import java.util.Set;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Gianmarco Brunialti Masera
 */
public class CDNAssetEntryLocalServiceWrapperTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-118087")
	public void testContribute() {
		long plid = RandomTestUtil.randomLong();

		AssetEntry assetEntry = _mockAssetEntry(
			Layout.class.getName(), plid, true);

		Set<String> cacheTags = SetUtil.fromArray(
			_NAMESPACE + "layout" + plid, _getCollectionCacheTag(),
			_NAMESPACE + "overflow" + _GROUP_ID);

		Assert.assertEquals(cacheTags, _contribute(assetEntry, assetEntry));
		Assert.assertEquals(cacheTags, _contribute(assetEntry, null));

		AssetEntry invisibleAssetEntry = _mockAssetEntry(
			Layout.class.getName(), plid, false);

		Assert.assertEquals(
			cacheTags, _contribute(assetEntry, invisibleAssetEntry));
		Assert.assertEquals(
			Collections.emptySet(),
			_contribute(invisibleAssetEntry, invisibleAssetEntry));

		Assert.assertEquals(
			SetUtil.fromArray(
				_getCollectionCacheTag(),
				_NAMESPACE + "overflow" + _GROUP_ID),
			_contribute(
				null,
				_mockAssetEntry(
					User.class.getName(), RandomTestUtil.randomLong(), true)));
	}

	@Test
	@TestInfo("LPD-118087")
	public void testUpdateEntry() throws PortalException {
		AssetEntry assetEntry = _mockAssetEntry(
			Layout.class.getName(), RandomTestUtil.randomLong(), true);

		long[] categoryIds = {RandomTestUtil.randomLong()};
		String[] tagNames = {RandomTestUtil.randomString()};
		long userId = RandomTestUtil.randomLong();

		AssetEntryLocalService assetEntryLocalService = Mockito.mock(
			AssetEntryLocalService.class);

		Mockito.when(
			assetEntryLocalService.updateEntry(
				userId, _GROUP_ID, assetEntry.getClassName(),
				assetEntry.getClassPK(), categoryIds, tagNames)
		).thenReturn(
			assetEntry
		);

		_cdnAssetEntryLocalServiceWrapper.setWrappedService(
			assetEntryLocalService);

		CDNPurgeManager cdnPurgeManager = Mockito.mock(CDNPurgeManager.class);

		ReflectionTestUtil.setFieldValue(
			_cdnAssetEntryLocalServiceWrapper, "_cdnPurgeManager",
			cdnPurgeManager);

		Assert.assertSame(
			assetEntry,
			_cdnAssetEntryLocalServiceWrapper.updateEntry(
				userId, _GROUP_ID, assetEntry.getClassName(),
				assetEntry.getClassPK(), categoryIds, tagNames));

		Mockito.verify(
			cdnPurgeManager
		).purge(
			assetEntry, assetEntry
		);
	}

	private Set<String> _contribute(
		AssetEntry originalAssetEntry, AssetEntry assetEntry) {

		CDNCacheTagBuilder cdnCacheTagBuilder =
			CDNCacheTagBuilderTestUtil.create(_NAMESPACE);

		_cdnAssetEntryLocalServiceWrapper.contribute(
			cdnCacheTagBuilder, originalAssetEntry, assetEntry);

		return cdnCacheTagBuilder.build();
	}

	private String _getCollectionCacheTag() {
		return StringBundler.concat(
			_NAMESPACE, "collection", _GROUP_ID, "-", _CLASS_NAME_ID);
	}

	private AssetEntry _mockAssetEntry(
		String className, long classPK, boolean visible) {

		AssetEntry assetEntry = Mockito.mock(AssetEntry.class);

		Mockito.when(
			assetEntry.getClassName()
		).thenReturn(
			className
		);

		Mockito.when(
			assetEntry.getClassNameId()
		).thenReturn(
			_CLASS_NAME_ID
		);

		Mockito.when(
			assetEntry.getClassPK()
		).thenReturn(
			classPK
		);

		Mockito.when(
			assetEntry.getGroupId()
		).thenReturn(
			_GROUP_ID
		);

		Mockito.when(
			assetEntry.isVisible()
		).thenReturn(
			visible
		);

		return assetEntry;
	}

	private static final String _NAMESPACE =
		RandomTestUtil.randomString();

	private static final long _CLASS_NAME_ID = RandomTestUtil.randomLong();

	private static final long _GROUP_ID = RandomTestUtil.randomLong();

	private final CDNAssetEntryLocalServiceWrapper
		_cdnAssetEntryLocalServiceWrapper =
			new CDNAssetEntryLocalServiceWrapper();

}