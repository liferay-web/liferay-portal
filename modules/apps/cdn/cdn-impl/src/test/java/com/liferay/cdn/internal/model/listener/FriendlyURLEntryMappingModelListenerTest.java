/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilderTestUtil;
import com.liferay.friendly.url.model.FriendlyURLEntry;
import com.liferay.friendly.url.model.FriendlyURLEntryMapping;
import com.liferay.friendly.url.service.FriendlyURLEntryLocalService;
import com.liferay.journal.model.JournalArticle;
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
public class FriendlyURLEntryMappingModelListenerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		ReflectionTestUtil.setFieldValue(
			_friendlyURLEntryMappingModelListener,
			"_friendlyURLEntryLocalService", _friendlyURLEntryLocalService);
	}

	@Test
	@TestInfo("LPD-115752")
	public void testContribute() {
		FriendlyURLEntryMapping friendlyURLEntryMapping =
			_mockFriendlyURLEntryMapping(
				JournalArticle.class.getName(), _FRIENDLY_URL_ENTRY_ID);

		Assert.assertEquals(
			Collections.emptySet(), _contribute(null, friendlyURLEntryMapping));
		Assert.assertEquals(
			Collections.emptySet(), _contribute(friendlyURLEntryMapping, null));
		Assert.assertEquals(
			Collections.emptySet(),
			_contribute(
				friendlyURLEntryMapping,
				_mockFriendlyURLEntryMapping(
					JournalArticle.class.getName(), _FRIENDLY_URL_ENTRY_ID)));

		FriendlyURLEntryMapping newFriendlyURLEntryMapping =
			_mockFriendlyURLEntryMapping(
				JournalArticle.class.getName(), RandomTestUtil.randomLong());

		String journalArticleCacheTag =
			_NAMESPACE + "journal-article" + _CLASS_PK;

		Assert.assertEquals(
			Collections.singleton(journalArticleCacheTag),
			_contribute(friendlyURLEntryMapping, newFriendlyURLEntryMapping));

		long groupId = RandomTestUtil.randomLong();

		FriendlyURLEntry friendlyURLEntry = Mockito.mock(
			FriendlyURLEntry.class);

		Mockito.when(
			friendlyURLEntry.getGroupId()
		).thenReturn(
			groupId
		);

		Mockito.when(
			_friendlyURLEntryLocalService.fetchFriendlyURLEntry(
				_FRIENDLY_URL_ENTRY_ID)
		).thenReturn(
			friendlyURLEntry
		);

		Assert.assertEquals(
			SetUtil.fromArray(
				journalArticleCacheTag,
				_NAMESPACE + "overflow" + groupId),
			_contribute(friendlyURLEntryMapping, newFriendlyURLEntryMapping));
		Assert.assertEquals(
			Collections.emptySet(),
			_contribute(
				_mockFriendlyURLEntryMapping(
					RandomTestUtil.randomString(), _FRIENDLY_URL_ENTRY_ID),
				_mockFriendlyURLEntryMapping(
					RandomTestUtil.randomString(),
					RandomTestUtil.randomLong())));
	}

	@Test
	@TestInfo("LPD-115752")
	public void testGetGroupId() {
		Assert.assertEquals(
			0,
			_friendlyURLEntryMappingModelListener.getGroupId(
				_mockFriendlyURLEntryMapping(
					JournalArticle.class.getName(), _FRIENDLY_URL_ENTRY_ID)));
	}

	private Set<String> _contribute(
		FriendlyURLEntryMapping originalFriendlyURLEntryMapping,
		FriendlyURLEntryMapping friendlyURLEntryMapping) {

		CDNCacheTagBuilder cdnCacheTagBuilder =
			CDNCacheTagBuilderTestUtil.create(_NAMESPACE);

		_friendlyURLEntryMappingModelListener.contribute(
			cdnCacheTagBuilder, originalFriendlyURLEntryMapping,
			friendlyURLEntryMapping);

		return cdnCacheTagBuilder.build();
	}

	private FriendlyURLEntryMapping _mockFriendlyURLEntryMapping(
		String className, long friendlyURLEntryId) {

		FriendlyURLEntryMapping friendlyURLEntryMapping = Mockito.mock(
			FriendlyURLEntryMapping.class);

		Mockito.when(
			friendlyURLEntryMapping.getClassName()
		).thenReturn(
			className
		);

		Mockito.when(
			friendlyURLEntryMapping.getClassPK()
		).thenReturn(
			_CLASS_PK
		);

		Mockito.when(
			friendlyURLEntryMapping.getFriendlyURLEntryId()
		).thenReturn(
			friendlyURLEntryId
		);

		return friendlyURLEntryMapping;
	}

	private static final String _NAMESPACE =
		RandomTestUtil.randomString();

	private static final long _CLASS_PK = RandomTestUtil.randomLong();

	private static final long _FRIENDLY_URL_ENTRY_ID =
		RandomTestUtil.randomLong();

	private final FriendlyURLEntryLocalService _friendlyURLEntryLocalService =
		Mockito.mock(FriendlyURLEntryLocalService.class);
	private final FriendlyURLEntryMappingModelListener
		_friendlyURLEntryMappingModelListener =
			new FriendlyURLEntryMappingModelListener();

}