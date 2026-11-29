/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilderTestUtil;
import com.liferay.client.extension.model.ClientExtensionEntry;
import com.liferay.client.extension.service.ClientExtensionEntryRelLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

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
public class ClientExtensionEntryModelListenerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		ReflectionTestUtil.setFieldValue(
			_clientExtensionEntryModelListener,
			"_clientExtensionEntryRelLocalService",
			_clientExtensionEntryRelLocalService);
	}

	@Test
	@TestInfo("LPD-118076")
	public void testContribute() {
		ClientExtensionEntry clientExtensionEntry = Mockito.mock(
			ClientExtensionEntry.class);

		_mockGroupIds(Collections.emptyList());

		Assert.assertEquals(
			Collections.emptySet(), _contribute(null, clientExtensionEntry));
		Assert.assertEquals(
			Collections.emptySet(), _contribute(clientExtensionEntry, null));
		Assert.assertEquals(
			Collections.emptySet(),
			_contribute(clientExtensionEntry, clientExtensionEntry));

		long groupId1 = RandomTestUtil.randomLong();
		long groupId2 = RandomTestUtil.randomLong();

		_mockGroupIds(Arrays.asList(groupId1, groupId2));

		Set<String> cacheTags = SetUtil.fromArray(
			_NAMESPACE + "group" + groupId1,
			_NAMESPACE + "group" + groupId2);

		Assert.assertEquals(
			Collections.emptySet(), _contribute(null, clientExtensionEntry));
		Assert.assertEquals(cacheTags, _contribute(clientExtensionEntry, null));
		Assert.assertEquals(
			cacheTags, _contribute(clientExtensionEntry, clientExtensionEntry));
	}

	@Test
	@TestInfo("LPD-118076")
	public void testGetGroupId() {
		Assert.assertEquals(
			0,
			_clientExtensionEntryModelListener.getGroupId(
				Mockito.mock(ClientExtensionEntry.class)));
	}

	private Set<String> _contribute(
		ClientExtensionEntry originalClientExtensionEntry,
		ClientExtensionEntry clientExtensionEntry) {

		CDNCacheTagBuilder cdnCacheTagBuilder =
			CDNCacheTagBuilderTestUtil.create(_NAMESPACE);

		_clientExtensionEntryModelListener.contribute(
			cdnCacheTagBuilder, originalClientExtensionEntry,
			clientExtensionEntry);

		return cdnCacheTagBuilder.build();
	}

	private void _mockGroupIds(List<Long> groupIds) {
		Mockito.when(
			_clientExtensionEntryRelLocalService.dslQuery(Mockito.any())
		).thenReturn(
			groupIds
		);
	}

	private static final String _NAMESPACE =
		RandomTestUtil.randomString();

	private final ClientExtensionEntryModelListener
		_clientExtensionEntryModelListener =
			new ClientExtensionEntryModelListener();
	private final ClientExtensionEntryRelLocalService
		_clientExtensionEntryRelLocalService = Mockito.mock(
			ClientExtensionEntryRelLocalService.class);

}