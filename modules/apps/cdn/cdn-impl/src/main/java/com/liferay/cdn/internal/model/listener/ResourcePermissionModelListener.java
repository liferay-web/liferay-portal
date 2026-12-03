/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.purge.CDNPurgeCacheTagsContributor;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.ModelListener;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.ResourcePermission;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;

import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(
	property = "model.class.name=com.liferay.portal.kernel.model.ResourcePermission",
	service = {CDNPurgeCacheTagsContributor.class, ModelListener.class}
)
public class ResourcePermissionModelListener
	extends BaseCDNModelListener<ResourcePermission> {

	@Override
	public void contribute(
			CDNCacheTagBuilder cdnCacheTagBuilder,
			ResourcePermission originalResourcePermission,
			ResourcePermission resourcePermission)
		throws PortalException {

		ResourcePermission currentResourcePermission = resourcePermission;

		if (currentResourcePermission == null) {
			currentResourcePermission = originalResourcePermission;
		}

		if (!cdnCacheTagBuilder.hasPrefix(
				currentResourcePermission.getName()) ||
			(_isGuestView(originalResourcePermission) == _isGuestView(
				resourcePermission))) {

			return;
		}

		int scope = currentResourcePermission.getScope();

		if (scope == ResourceConstants.SCOPE_COMPANY) {
			cdnCacheTagBuilder.add(
				Company.class.getName(),
				currentResourcePermission.getCompanyId());
		}
		else if (scope == ResourceConstants.SCOPE_GROUP) {
			Group group = _groupLocalService.fetchGroup(
				currentResourcePermission.getPrimKeyId());

			if (group == null) {
				return;
			}

			if (group.isCompany() || group.isDepot()) {
				cdnCacheTagBuilder.add(
					Company.class.getName(), group.getCompanyId());
			}
			else {
				cdnCacheTagBuilder.add(
					Group.class.getName(), group.getGroupId());
			}
		}
		else if ((scope == ResourceConstants.SCOPE_INDIVIDUAL) &&
				 (originalResourcePermission != null) &&
				 (resourcePermission != null)) {

			cdnCacheTagBuilder.add(
				resourcePermission.getName(),
				resourcePermission.getPrimKeyId());

			if (Objects.equals(
					resourcePermission.getName(), Layout.class.getName())) {

				Layout layout = _layoutLocalService.fetchLayout(
					resourcePermission.getPrimKeyId());

				if (_isNavigationLayout(layout)) {
					cdnCacheTagBuilder.add(
						Group.class.getName(), layout.getGroupId());
				}
			}
		}
	}

	@Override
	public long getGroupId(ResourcePermission resourcePermission) {
		if (resourcePermission.getScope() == ResourceConstants.SCOPE_GROUP) {
			return resourcePermission.getPrimKeyId();
		}

		return 0;
	}

	private boolean _isGuestView(ResourcePermission resourcePermission)
		throws PortalException {

		if ((resourcePermission == null) ||
			!resourcePermission.isViewActionId()) {

			return false;
		}

		Role role = _roleLocalService.getRole(
			resourcePermission.getCompanyId(), RoleConstants.GUEST);

		if (resourcePermission.getRoleId() == role.getRoleId()) {
			return true;
		}

		return false;
	}

	private boolean _isNavigationLayout(Layout layout) {
		if ((layout == null) || layout.isDraftLayout() || layout.isHidden() ||
			layout.isPrivateLayout() || layout.isSystem()) {

			return false;
		}

		return true;
	}

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private LayoutLocalService _layoutLocalService;

	@Reference
	private RoleLocalService _roleLocalService;

}