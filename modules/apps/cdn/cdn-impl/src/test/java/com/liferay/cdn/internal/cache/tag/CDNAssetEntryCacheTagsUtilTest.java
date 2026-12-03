/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.cache.tag;

import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Gianmarco Brunialti Masera
 */
public class CDNAssetEntryCacheTagsUtilTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-118087")
	public void testAddCacheTags() {
		long plid = RandomTestUtil.randomLong();

		List<AssetEntry> assetEntries = Arrays.asList(
			_mockAssetEntry(Layout.class.getName(), plid, true),
			_mockAssetEntry(
				Layout.class.getName(), RandomTestUtil.randomLong(), false),
			_mockAssetEntry(
				User.class.getName(), RandomTestUtil.randomLong(), true),
			null);

		String overflowCacheTag = _NAMESPACE + "overflow" + _GROUP_ID;
		String pageCacheTag = _NAMESPACE + "layout" + plid;

		Group group = Mockito.mock(Group.class);

		Mockito.when(
			group.getCompanyId()
		).thenReturn(
			_COMPANY_ID
		);

		Mockito.when(
			group.getGroupId()
		).thenReturn(
			_GROUP_ID
		);

		Assert.assertEquals(
			SetUtil.fromArray(overflowCacheTag, pageCacheTag),
			_addCacheTags(assetEntries, assetEntries.size(), false, group));
		Assert.assertEquals(
			SetUtil.fromArray(
				StringBundler.concat(
					_NAMESPACE, "collection", _GROUP_ID, "-",
					_CLASS_NAME_ID),
				overflowCacheTag, pageCacheTag),
			_addCacheTags(assetEntries, assetEntries.size(), true, group));

		Assert.assertEquals(
			Collections.singleton(_NAMESPACE + "group" + _GROUP_ID),
			_addCacheTags(null, _MAX_CACHE_TAGS_PER_REQUEST + 1, true, group));

		Mockito.when(
			group.isDepot()
		).thenReturn(
			true
		);

		Assert.assertEquals(
			Collections.singleton(
				_NAMESPACE + "company" + _COMPANY_ID),
			_addCacheTags(null, _MAX_CACHE_TAGS_PER_REQUEST + 1, false, group));
	}

	private Set<String> _addCacheTags(
		List<AssetEntry> assetEntries, int assetEntriesCount,
		boolean collection, Group group) {

		CDNCacheTagBuilder cdnCacheTagBuilder =
			CDNCacheTagBuilderTestUtil.create(_NAMESPACE);

		CDNAssetEntryCacheTagsUtil.addCacheTags(
			assetEntriesCount, () -> assetEntries, cdnCacheTagBuilder,
			collection, group, _MAX_CACHE_TAGS_PER_REQUEST);

		return cdnCacheTagBuilder.build();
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

	private static final long _COMPANY_ID = RandomTestUtil.randomLong();

	private static final long _GROUP_ID = RandomTestUtil.randomLong();

	private static final int _MAX_CACHE_TAGS_PER_REQUEST =
		RandomTestUtil.randomInt(10, 100);

}