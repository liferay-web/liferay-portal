/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilderTestUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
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
public class GroupModelListenerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-118089")
	public void testContribute() {
		Group activeGroup = _mockGroup(true, false);
		Group inactiveGroup = _mockGroup(false, false);

		Set<String> cacheTags = Collections.singleton(
			_NAMESPACE + "group" + _GROUP_ID);

		Assert.assertEquals(cacheTags, _contribute(activeGroup, inactiveGroup));
		Assert.assertEquals(cacheTags, _contribute(inactiveGroup, activeGroup));

		Assert.assertEquals(
			Collections.emptySet(), _contribute(activeGroup, activeGroup));
		Assert.assertEquals(
			Collections.emptySet(), _contribute(activeGroup, null));
		Assert.assertEquals(
			Collections.emptySet(), _contribute(null, activeGroup));

		Assert.assertEquals(
			Collections.singleton(
				_NAMESPACE + "company" + _COMPANY_ID),
			_contribute(_mockGroup(true, true), _mockGroup(false, true)));
	}

	@Test
	@TestInfo("LPD-118089")
	public void testGetGroupId() {
		Assert.assertEquals(
			_GROUP_ID, _groupModelListener.getGroupId(_mockGroup(true, false)));
	}

	private Set<String> _contribute(Group originalGroup, Group group) {
		CDNCacheTagBuilder cdnCacheTagBuilder =
			CDNCacheTagBuilderTestUtil.create(_NAMESPACE);

		_groupModelListener.contribute(
			cdnCacheTagBuilder, originalGroup, group);

		return cdnCacheTagBuilder.build();
	}

	private Group _mockGroup(boolean active, boolean depot) {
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

		Mockito.when(
			group.isActive()
		).thenReturn(
			active
		);

		Mockito.when(
			group.isDepot()
		).thenReturn(
			depot
		);

		return group;
	}

	private static final String _NAMESPACE =
		RandomTestUtil.randomString();

	private static final long _COMPANY_ID = RandomTestUtil.randomLong();

	private static final long _GROUP_ID = RandomTestUtil.randomLong();

	private final GroupModelListener _groupModelListener =
		new GroupModelListener();

}