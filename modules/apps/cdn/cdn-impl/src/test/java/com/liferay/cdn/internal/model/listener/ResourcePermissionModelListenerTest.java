/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilderTestUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.ResourcePermission;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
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
public class ResourcePermissionModelListenerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws PortalException {
		Role role = Mockito.mock(Role.class);

		Mockito.when(
			role.getRoleId()
		).thenReturn(
			_GUEST_ROLE_ID
		);

		Mockito.when(
			_roleLocalService.getRole(_COMPANY_ID, RoleConstants.GUEST)
		).thenReturn(
			role
		);

		ReflectionTestUtil.setFieldValue(
			_resourcePermissionModelListener, "_groupLocalService",
			_groupLocalService);
		ReflectionTestUtil.setFieldValue(
			_resourcePermissionModelListener, "_layoutLocalService",
			_layoutLocalService);
		ReflectionTestUtil.setFieldValue(
			_resourcePermissionModelListener, "_roleLocalService",
			_roleLocalService);
	}

	@Test
	@TestInfo("LPD-118075")
	public void testContribute() throws PortalException {
		long plid = RandomTestUtil.randomLong();

		ResourcePermission resourcePermission = _mockResourcePermission(
			Layout.class.getName(), plid, _GUEST_ROLE_ID,
			ResourceConstants.SCOPE_INDIVIDUAL, true);

		Set<String> cacheTags = Collections.singleton(
			_NAMESPACE + "layout" + plid);

		Assert.assertEquals(
			Collections.emptySet(), _contribute(null, resourcePermission));
		Assert.assertEquals(
			Collections.emptySet(), _contribute(resourcePermission, null));

		ResourcePermission noViewResourcePermission = _mockResourcePermission(
			Layout.class.getName(), plid, _GUEST_ROLE_ID,
			ResourceConstants.SCOPE_INDIVIDUAL, false);

		Assert.assertEquals(
			cacheTags,
			_contribute(resourcePermission, noViewResourcePermission));
		Assert.assertEquals(
			cacheTags,
			_contribute(noViewResourcePermission, resourcePermission));

		Assert.assertEquals(
			Collections.emptySet(),
			_contribute(resourcePermission, resourcePermission));
		Assert.assertEquals(
			Collections.emptySet(),
			_contribute(null, noViewResourcePermission));
		Assert.assertEquals(
			Collections.emptySet(),
			_contribute(
				null,
				_mockResourcePermission(
					Layout.class.getName(), plid, RandomTestUtil.randomLong(),
					ResourceConstants.SCOPE_INDIVIDUAL, true)));
		Assert.assertEquals(
			Collections.emptySet(),
			_contribute(
				null,
				_mockResourcePermission(
					User.class.getName(), _COMPANY_ID, _GUEST_ROLE_ID,
					ResourceConstants.SCOPE_COMPANY, true)));
		Assert.assertEquals(
			Collections.emptySet(),
			_contribute(
				null,
				_mockResourcePermission(
					Layout.class.getName(), RandomTestUtil.randomLong(),
					_GUEST_ROLE_ID, ResourceConstants.SCOPE_GROUP_TEMPLATE,
					true)));
	}

	@Test
	@TestInfo("LPD-118075")
	public void testContributeWithCompanyAndGroupScopes()
		throws PortalException {

		Set<String> companyCacheTags = Collections.singleton(
			_NAMESPACE + "company" + _COMPANY_ID);

		Assert.assertEquals(
			companyCacheTags,
			_contribute(
				null,
				_mockResourcePermission(
					Layout.class.getName(), _COMPANY_ID, _GUEST_ROLE_ID,
					ResourceConstants.SCOPE_COMPANY, true)));

		long companyGroupId = RandomTestUtil.randomLong();

		_mockGroup(true, companyGroupId);

		Assert.assertEquals(
			companyCacheTags,
			_contribute(
				null,
				_mockResourcePermission(
					Layout.class.getName(), companyGroupId, _GUEST_ROLE_ID,
					ResourceConstants.SCOPE_GROUP, true)));

		long groupId = RandomTestUtil.randomLong();

		_mockGroup(false, groupId);

		ResourcePermission resourcePermission = _mockResourcePermission(
			Layout.class.getName(), groupId, _GUEST_ROLE_ID,
			ResourceConstants.SCOPE_GROUP, true);

		Assert.assertEquals(
			Collections.singleton(_NAMESPACE + "group" + groupId),
			_contribute(resourcePermission, null));

		Assert.assertEquals(
			Collections.emptySet(),
			_contribute(
				null,
				_mockResourcePermission(
					Layout.class.getName(), RandomTestUtil.randomLong(),
					_GUEST_ROLE_ID, ResourceConstants.SCOPE_GROUP, true)));
	}

	@Test
	@TestInfo("LPD-118075")
	public void testContributeWithNavigationLayout() throws PortalException {
		long plid = RandomTestUtil.randomLong();

		ResourcePermission resourcePermission = _mockResourcePermission(
			Layout.class.getName(), plid, _GUEST_ROLE_ID,
			ResourceConstants.SCOPE_INDIVIDUAL, true);
		ResourcePermission noViewResourcePermission = _mockResourcePermission(
			Layout.class.getName(), plid, _GUEST_ROLE_ID,
			ResourceConstants.SCOPE_INDIVIDUAL, false);

		long groupId = RandomTestUtil.randomLong();

		Layout layout = Mockito.mock(Layout.class);

		Mockito.when(
			layout.getGroupId()
		).thenReturn(
			groupId
		);

		Mockito.when(
			_layoutLocalService.fetchLayout(plid)
		).thenReturn(
			layout
		);

		Assert.assertEquals(
			SetUtil.fromArray(
				_NAMESPACE + "layout" + plid,
				_NAMESPACE + "group" + groupId),
			_contribute(resourcePermission, noViewResourcePermission));

		Mockito.when(
			layout.isHidden()
		).thenReturn(
			true
		);

		Assert.assertEquals(
			Collections.singleton(_NAMESPACE + "layout" + plid),
			_contribute(noViewResourcePermission, resourcePermission));
	}

	@Test
	@TestInfo("LPD-118075")
	public void testGetGroupId() {
		long groupId = RandomTestUtil.randomLong();

		Assert.assertEquals(
			groupId,
			_resourcePermissionModelListener.getGroupId(
				_mockResourcePermission(
					Layout.class.getName(), groupId, _GUEST_ROLE_ID,
					ResourceConstants.SCOPE_GROUP, true)));

		Assert.assertEquals(
			0,
			_resourcePermissionModelListener.getGroupId(
				_mockResourcePermission(
					Layout.class.getName(), _COMPANY_ID, _GUEST_ROLE_ID,
					ResourceConstants.SCOPE_COMPANY, true)));
	}

	private Set<String> _contribute(
			ResourcePermission originalResourcePermission,
			ResourcePermission resourcePermission)
		throws PortalException {

		CDNCacheTagBuilder cdnCacheTagBuilder =
			CDNCacheTagBuilderTestUtil.create(_NAMESPACE);

		_resourcePermissionModelListener.contribute(
			cdnCacheTagBuilder, originalResourcePermission, resourcePermission);

		return cdnCacheTagBuilder.build();
	}

	private void _mockGroup(boolean company, long groupId) {
		Group group = Mockito.mock(Group.class);

		Mockito.when(
			group.getCompanyId()
		).thenReturn(
			_COMPANY_ID
		);

		Mockito.when(
			group.getGroupId()
		).thenReturn(
			groupId
		);

		Mockito.when(
			group.isCompany()
		).thenReturn(
			company
		);

		Mockito.when(
			_groupLocalService.fetchGroup(groupId)
		).thenReturn(
			group
		);
	}

	private ResourcePermission _mockResourcePermission(
		String name, long primKeyId, long roleId, int scope, boolean view) {

		ResourcePermission resourcePermission = Mockito.mock(
			ResourcePermission.class);

		Mockito.when(
			resourcePermission.getCompanyId()
		).thenReturn(
			_COMPANY_ID
		);

		Mockito.when(
			resourcePermission.getName()
		).thenReturn(
			name
		);

		Mockito.when(
			resourcePermission.getPrimKeyId()
		).thenReturn(
			primKeyId
		);

		Mockito.when(
			resourcePermission.getRoleId()
		).thenReturn(
			roleId
		);

		Mockito.when(
			resourcePermission.getScope()
		).thenReturn(
			scope
		);

		Mockito.when(
			resourcePermission.isViewActionId()
		).thenReturn(
			view
		);

		return resourcePermission;
	}

	private static final String _NAMESPACE =
		RandomTestUtil.randomString();

	private static final long _COMPANY_ID = RandomTestUtil.randomLong();

	private static final long _GUEST_ROLE_ID = RandomTestUtil.randomLong();

	private final GroupLocalService _groupLocalService = Mockito.mock(
		GroupLocalService.class);
	private final LayoutLocalService _layoutLocalService = Mockito.mock(
		LayoutLocalService.class);
	private final ResourcePermissionModelListener
		_resourcePermissionModelListener =
			new ResourcePermissionModelListener();
	private final RoleLocalService _roleLocalService = Mockito.mock(
		RoleLocalService.class);

}