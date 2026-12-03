/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilderTestUtil;
import com.liferay.client.extension.model.ClientExtensionEntryRel;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.service.LayoutLocalService;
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
public class ClientExtensionEntryRelModelListenerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		Mockito.when(
			_portal.getClassNameId(Layout.class)
		).thenReturn(
			_LAYOUT_CLASS_NAME_ID
		);

		ReflectionTestUtil.setFieldValue(
			_clientExtensionEntryRelModelListener, "_layoutLocalService",
			_layoutLocalService);
		ReflectionTestUtil.setFieldValue(
			_clientExtensionEntryRelModelListener, "_portal", _portal);
	}

	@Test
	@TestInfo("LPD-118076")
	public void testContribute() {
		long groupId = RandomTestUtil.randomLong();

		ClientExtensionEntryRel clientExtensionEntryRel =
			_mockClientExtensionEntryRel(
				RandomTestUtil.randomLong(), RandomTestUtil.randomLong(),
				groupId);

		Set<String> cacheTags = Collections.singleton(
			_NAMESPACE + "group" + groupId);

		Assert.assertEquals(
			cacheTags, _contribute(null, clientExtensionEntryRel));
		Assert.assertEquals(
			cacheTags, _contribute(clientExtensionEntryRel, null));
		Assert.assertEquals(
			cacheTags,
			_contribute(clientExtensionEntryRel, clientExtensionEntryRel));

		long plid = RandomTestUtil.randomLong();

		ClientExtensionEntryRel layoutClientExtensionEntryRel =
			_mockClientExtensionEntryRel(
				_LAYOUT_CLASS_NAME_ID, plid, RandomTestUtil.randomLong());

		Assert.assertEquals(
			Collections.emptySet(),
			_contribute(null, layoutClientExtensionEntryRel));

		Layout layout = Mockito.mock(Layout.class);

		Mockito.when(
			layout.getPlid()
		).thenReturn(
			plid
		);

		Mockito.when(
			_layoutLocalService.fetchLayout(plid)
		).thenReturn(
			layout
		);

		Assert.assertEquals(
			Collections.singleton(_NAMESPACE + "layout" + plid),
			_contribute(layoutClientExtensionEntryRel, null));
		Assert.assertEquals(
			SetUtil.fromArray(
				_NAMESPACE + "layout" + plid,
				_NAMESPACE + "group" + groupId),
			_contribute(
				layoutClientExtensionEntryRel, clientExtensionEntryRel));

		Mockito.when(
			layout.isDraftLayout()
		).thenReturn(
			true
		);

		Assert.assertEquals(
			Collections.emptySet(),
			_contribute(null, layoutClientExtensionEntryRel));

		Mockito.when(
			layout.isDraftLayout()
		).thenReturn(
			false
		);

		Mockito.when(
			layout.isPrivateLayout()
		).thenReturn(
			true
		);

		Assert.assertEquals(
			Collections.emptySet(),
			_contribute(null, layoutClientExtensionEntryRel));
	}

	private Set<String> _contribute(
		ClientExtensionEntryRel originalClientExtensionEntryRel,
		ClientExtensionEntryRel clientExtensionEntryRel) {

		CDNCacheTagBuilder cdnCacheTagBuilder =
			CDNCacheTagBuilderTestUtil.create(_NAMESPACE);

		_clientExtensionEntryRelModelListener.contribute(
			cdnCacheTagBuilder, originalClientExtensionEntryRel,
			clientExtensionEntryRel);

		return cdnCacheTagBuilder.build();
	}

	private ClientExtensionEntryRel _mockClientExtensionEntryRel(
		long classNameId, long classPK, long groupId) {

		ClientExtensionEntryRel clientExtensionEntryRel = Mockito.mock(
			ClientExtensionEntryRel.class);

		Mockito.when(
			clientExtensionEntryRel.getClassNameId()
		).thenReturn(
			classNameId
		);

		Mockito.when(
			clientExtensionEntryRel.getClassPK()
		).thenReturn(
			classPK
		);

		Mockito.when(
			clientExtensionEntryRel.getGroupId()
		).thenReturn(
			groupId
		);

		return clientExtensionEntryRel;
	}

	private static final String _NAMESPACE =
		RandomTestUtil.randomString();

	private static final long _LAYOUT_CLASS_NAME_ID =
		RandomTestUtil.randomLong();

	private final ClientExtensionEntryRelModelListener
		_clientExtensionEntryRelModelListener =
			new ClientExtensionEntryRelModelListener();
	private final LayoutLocalService _layoutLocalService = Mockito.mock(
		LayoutLocalService.class);
	private final Portal _portal = Mockito.mock(Portal.class);

}