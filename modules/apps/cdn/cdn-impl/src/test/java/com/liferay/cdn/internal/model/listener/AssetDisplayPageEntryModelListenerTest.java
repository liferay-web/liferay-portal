/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.asset.display.page.model.AssetDisplayPageEntry;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilderTestUtil;
import com.liferay.journal.model.JournalArticle;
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
public class AssetDisplayPageEntryModelListenerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-115752")
	public void testContribute() {
		Set<String> cacheTags = SetUtil.fromArray(
			_NAMESPACE + "journal-article" + _CLASS_PK,
			_NAMESPACE + "overflow" + _GROUP_ID);

		AssetDisplayPageEntry assetDisplayPageEntry =
			_mockAssetDisplayPageEntry(
				JournalArticle.class.getName(), _LAYOUT_PAGE_TEMPLATE_ENTRY_ID,
				_PLID, _TYPE);

		Assert.assertEquals(
			cacheTags, _contribute(null, assetDisplayPageEntry));
		Assert.assertEquals(
			cacheTags, _contribute(assetDisplayPageEntry, null));
		Assert.assertEquals(
			Collections.emptySet(),
			_contribute(
				assetDisplayPageEntry,
				_mockAssetDisplayPageEntry(
					JournalArticle.class.getName(),
					_LAYOUT_PAGE_TEMPLATE_ENTRY_ID, _PLID, _TYPE)));

		for (AssetDisplayPageEntry changedAssetDisplayPageEntry :
				new AssetDisplayPageEntry[] {
					_mockAssetDisplayPageEntry(
						JournalArticle.class.getName(),
						RandomTestUtil.randomLong(), _PLID, _TYPE),
					_mockAssetDisplayPageEntry(
						JournalArticle.class.getName(),
						_LAYOUT_PAGE_TEMPLATE_ENTRY_ID,
						RandomTestUtil.randomLong(), _TYPE),
					_mockAssetDisplayPageEntry(
						JournalArticle.class.getName(),
						_LAYOUT_PAGE_TEMPLATE_ENTRY_ID, _PLID,
						RandomTestUtil.randomInt())
				}) {

			Assert.assertEquals(
				cacheTags,
				_contribute(
					assetDisplayPageEntry, changedAssetDisplayPageEntry));
		}

		Assert.assertEquals(
			Collections.emptySet(),
			_contribute(
				null,
				_mockAssetDisplayPageEntry(
					RandomTestUtil.randomString(),
					_LAYOUT_PAGE_TEMPLATE_ENTRY_ID, _PLID, _TYPE)));
	}

	private Set<String> _contribute(
		AssetDisplayPageEntry originalAssetDisplayPageEntry,
		AssetDisplayPageEntry assetDisplayPageEntry) {

		CDNCacheTagBuilder cdnCacheTagBuilder =
			CDNCacheTagBuilderTestUtil.create(_NAMESPACE);

		_assetDisplayPageEntryModelListener.contribute(
			cdnCacheTagBuilder, originalAssetDisplayPageEntry,
			assetDisplayPageEntry);

		return cdnCacheTagBuilder.build();
	}

	private AssetDisplayPageEntry _mockAssetDisplayPageEntry(
		String className, long layoutPageTemplateEntryId, long plid, int type) {

		AssetDisplayPageEntry assetDisplayPageEntry = Mockito.mock(
			AssetDisplayPageEntry.class);

		Mockito.when(
			assetDisplayPageEntry.getClassName()
		).thenReturn(
			className
		);

		Mockito.when(
			assetDisplayPageEntry.getClassPK()
		).thenReturn(
			_CLASS_PK
		);

		Mockito.when(
			assetDisplayPageEntry.getGroupId()
		).thenReturn(
			_GROUP_ID
		);

		Mockito.when(
			assetDisplayPageEntry.getLayoutPageTemplateEntryId()
		).thenReturn(
			layoutPageTemplateEntryId
		);

		Mockito.when(
			assetDisplayPageEntry.getPlid()
		).thenReturn(
			plid
		);

		Mockito.when(
			assetDisplayPageEntry.getType()
		).thenReturn(
			type
		);

		return assetDisplayPageEntry;
	}

	private static final String _NAMESPACE =
		RandomTestUtil.randomString();

	private static final long _CLASS_PK = RandomTestUtil.randomLong();

	private static final long _GROUP_ID = RandomTestUtil.randomLong();

	private static final long _LAYOUT_PAGE_TEMPLATE_ENTRY_ID =
		RandomTestUtil.randomLong();

	private static final long _PLID = RandomTestUtil.randomLong();

	private static final int _TYPE = RandomTestUtil.randomInt();

	private final AssetDisplayPageEntryModelListener
		_assetDisplayPageEntryModelListener =
			new AssetDisplayPageEntryModelListener();

}