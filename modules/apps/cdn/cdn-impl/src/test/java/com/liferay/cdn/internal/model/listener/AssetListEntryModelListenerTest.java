/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.asset.list.model.AssetListEntry;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilderTestUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.Portal;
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
public class AssetListEntryModelListenerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		ReflectionTestUtil.setFieldValue(
			_assetListEntryModelListener, "_portal", _portal);
	}

	@Test
	@TestInfo("LPD-115752")
	public void testContribute() {
		String assetEntryType = RandomTestUtil.randomString();
		long classNameId = RandomTestUtil.randomLong();

		Mockito.when(
			_portal.getClassNameId(assetEntryType)
		).thenReturn(
			classNameId
		);

		AssetListEntry assetListEntry = _mockAssetListEntry(assetEntryType);

		Assert.assertEquals(
			Collections.emptySet(), _contribute(null, assetListEntry));

		Set<String> cacheTags = SetUtil.fromArray(
			_getCollectionCacheTag(classNameId),
			_NAMESPACE + "overflow" + _GROUP_ID);

		Assert.assertEquals(cacheTags, _contribute(assetListEntry, null));
		Assert.assertEquals(
			cacheTags, _contribute(assetListEntry, assetListEntry));

		String newAssetEntryType = RandomTestUtil.randomString();
		long newClassNameId = RandomTestUtil.randomLong();

		Mockito.when(
			_portal.getClassNameId(newAssetEntryType)
		).thenReturn(
			newClassNameId
		);

		Assert.assertEquals(
			SetUtil.fromArray(
				_getCollectionCacheTag(classNameId),
				_getCollectionCacheTag(newClassNameId),
				_NAMESPACE + "overflow" + _GROUP_ID),
			_contribute(
				assetListEntry, _mockAssetListEntry(newAssetEntryType)));
		Assert.assertEquals(
			SetUtil.fromArray(
				_getCollectionCacheTag(newClassNameId),
				_NAMESPACE + "overflow" + _GROUP_ID),
			_contribute(
				_mockAssetListEntry(null),
				_mockAssetListEntry(newAssetEntryType)));
	}

	private Set<String> _contribute(
		AssetListEntry originalAssetListEntry, AssetListEntry assetListEntry) {

		CDNCacheTagBuilder cdnCacheTagBuilder =
			CDNCacheTagBuilderTestUtil.create(_NAMESPACE);

		_assetListEntryModelListener.contribute(
			cdnCacheTagBuilder, originalAssetListEntry, assetListEntry);

		return cdnCacheTagBuilder.build();
	}

	private String _getCollectionCacheTag(long classNameId) {
		return StringBundler.concat(
			_NAMESPACE, "collection", _GROUP_ID, "-", classNameId);
	}

	private AssetListEntry _mockAssetListEntry(String assetEntryType) {
		AssetListEntry assetListEntry = Mockito.mock(AssetListEntry.class);

		Mockito.when(
			assetListEntry.getAssetEntryType()
		).thenReturn(
			assetEntryType
		);

		Mockito.when(
			assetListEntry.getGroupId()
		).thenReturn(
			_GROUP_ID
		);

		return assetListEntry;
	}

	private static final String _NAMESPACE =
		RandomTestUtil.randomString();

	private static final long _GROUP_ID = RandomTestUtil.randomLong();

	private final AssetListEntryModelListener _assetListEntryModelListener =
		new AssetListEntryModelListener();
	private final Portal _portal = Mockito.mock(Portal.class);

}