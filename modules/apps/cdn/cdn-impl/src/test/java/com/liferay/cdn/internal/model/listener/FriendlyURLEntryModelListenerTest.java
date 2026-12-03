/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilderTestUtil;
import com.liferay.friendly.url.model.FriendlyURLEntry;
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
public class FriendlyURLEntryModelListenerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-115752")
	public void testContribute() {
		FriendlyURLEntry friendlyURLEntry = _mockFriendlyURLEntry(
			JournalArticle.class.getName());

		Assert.assertEquals(
			Collections.emptySet(), _contribute(null, friendlyURLEntry));

		Set<String> cacheTags = SetUtil.fromArray(
			_NAMESPACE + "journal-article" + _CLASS_PK,
			_NAMESPACE + "overflow" + _GROUP_ID);

		Assert.assertEquals(cacheTags, _contribute(friendlyURLEntry, null));
		Assert.assertEquals(
			cacheTags, _contribute(friendlyURLEntry, friendlyURLEntry));

		friendlyURLEntry = _mockFriendlyURLEntry(RandomTestUtil.randomString());

		Assert.assertEquals(
			Collections.emptySet(), _contribute(friendlyURLEntry, null));
	}

	@Test
	@TestInfo("LPD-115752")
	public void testGetGroupId() {
		Assert.assertEquals(
			_GROUP_ID,
			_friendlyURLEntryModelListener.getGroupId(
				_mockFriendlyURLEntry(JournalArticle.class.getName())));
	}

	private Set<String> _contribute(
		FriendlyURLEntry originalFriendlyURLEntry,
		FriendlyURLEntry friendlyURLEntry) {

		CDNCacheTagBuilder cdnCacheTagBuilder =
			CDNCacheTagBuilderTestUtil.create(_NAMESPACE);

		_friendlyURLEntryModelListener.contribute(
			cdnCacheTagBuilder, originalFriendlyURLEntry, friendlyURLEntry);

		return cdnCacheTagBuilder.build();
	}

	private FriendlyURLEntry _mockFriendlyURLEntry(String className) {
		FriendlyURLEntry friendlyURLEntry = Mockito.mock(
			FriendlyURLEntry.class);

		Mockito.when(
			friendlyURLEntry.getClassName()
		).thenReturn(
			className
		);

		Mockito.when(
			friendlyURLEntry.getClassPK()
		).thenReturn(
			_CLASS_PK
		);

		Mockito.when(
			friendlyURLEntry.getGroupId()
		).thenReturn(
			_GROUP_ID
		);

		return friendlyURLEntry;
	}

	private static final String _NAMESPACE =
		RandomTestUtil.randomString();

	private static final long _CLASS_PK = RandomTestUtil.randomLong();

	private static final long _GROUP_ID = RandomTestUtil.randomLong();

	private final FriendlyURLEntryModelListener _friendlyURLEntryModelListener =
		new FriendlyURLEntryModelListener();

}