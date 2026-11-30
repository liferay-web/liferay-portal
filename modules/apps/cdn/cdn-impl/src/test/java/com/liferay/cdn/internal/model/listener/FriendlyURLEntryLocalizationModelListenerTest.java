/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilderTestUtil;
import com.liferay.friendly.url.model.FriendlyURLEntryLocalization;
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
public class FriendlyURLEntryLocalizationModelListenerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-115752")
	public void testContribute() {
		FriendlyURLEntryLocalization friendlyURLEntryLocalization =
			_mockFriendlyURLEntryLocalization(
				JournalArticle.class.getName(), _URL_TITLE);

		Assert.assertEquals(
			Collections.emptySet(),
			_contribute(null, friendlyURLEntryLocalization));
		Assert.assertEquals(
			Collections.emptySet(),
			_contribute(
				friendlyURLEntryLocalization,
				_mockFriendlyURLEntryLocalization(
					JournalArticle.class.getName(), _URL_TITLE)));

		Set<String> cacheTags = SetUtil.fromArray(
			_NAMESPACE + "journal-article" + _CLASS_PK,
			_NAMESPACE + "overflow" + _GROUP_ID);

		Assert.assertEquals(
			cacheTags, _contribute(friendlyURLEntryLocalization, null));
		Assert.assertEquals(
			cacheTags,
			_contribute(
				friendlyURLEntryLocalization,
				_mockFriendlyURLEntryLocalization(
					JournalArticle.class.getName(),
					RandomTestUtil.randomString())));

		Assert.assertEquals(
			Collections.emptySet(),
			_contribute(
				_mockFriendlyURLEntryLocalization(
					RandomTestUtil.randomString(), _URL_TITLE),
				null));
	}

	@Test
	@TestInfo("LPD-115752")
	public void testGetGroupId() {
		Assert.assertEquals(
			_GROUP_ID,
			_friendlyURLEntryLocalizationModelListener.getGroupId(
				_mockFriendlyURLEntryLocalization(
					JournalArticle.class.getName(), _URL_TITLE)));
	}

	private Set<String> _contribute(
		FriendlyURLEntryLocalization originalFriendlyURLEntryLocalization,
		FriendlyURLEntryLocalization friendlyURLEntryLocalization) {

		CDNCacheTagBuilder cdnCacheTagBuilder =
			CDNCacheTagBuilderTestUtil.create(_NAMESPACE);

		_friendlyURLEntryLocalizationModelListener.contribute(
			cdnCacheTagBuilder, originalFriendlyURLEntryLocalization,
			friendlyURLEntryLocalization);

		return cdnCacheTagBuilder.build();
	}

	private FriendlyURLEntryLocalization _mockFriendlyURLEntryLocalization(
		String className, String urlTitle) {

		FriendlyURLEntryLocalization friendlyURLEntryLocalization =
			Mockito.mock(FriendlyURLEntryLocalization.class);

		Mockito.when(
			friendlyURLEntryLocalization.getClassName()
		).thenReturn(
			className
		);

		Mockito.when(
			friendlyURLEntryLocalization.getClassPK()
		).thenReturn(
			_CLASS_PK
		);

		Mockito.when(
			friendlyURLEntryLocalization.getGroupId()
		).thenReturn(
			_GROUP_ID
		);

		Mockito.when(
			friendlyURLEntryLocalization.getUrlTitle()
		).thenReturn(
			urlTitle
		);

		return friendlyURLEntryLocalization;
	}

	private static final String _NAMESPACE =
		RandomTestUtil.randomString();

	private static final long _CLASS_PK = RandomTestUtil.randomLong();

	private static final long _GROUP_ID = RandomTestUtil.randomLong();

	private static final String _URL_TITLE = RandomTestUtil.randomString();

	private final FriendlyURLEntryLocalizationModelListener
		_friendlyURLEntryLocalizationModelListener =
			new FriendlyURLEntryLocalizationModelListener();

}