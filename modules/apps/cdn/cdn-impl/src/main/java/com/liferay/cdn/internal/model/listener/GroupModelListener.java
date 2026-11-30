/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.purge.CDNPurgeCacheTagsContributor;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ModelListener;

import org.osgi.service.component.annotations.Component;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(
	property = "model.class.name=com.liferay.portal.kernel.model.Group",
	service = {CDNPurgeCacheTagsContributor.class, ModelListener.class}
)
public class GroupModelListener extends BaseCDNModelListener<Group> {

	@Override
	public void contribute(
		CDNCacheTagBuilder cdnCacheTagBuilder, Group originalGroup,
		Group group) {

		if ((originalGroup == null) || (group == null) ||
			(originalGroup.isActive() == group.isActive())) {

			return;
		}

		if (group.isCompany() || group.isDepot()) {
			cdnCacheTagBuilder.add(
				Company.class.getName(), group.getCompanyId());
		}
		else {
			cdnCacheTagBuilder.add(Group.class.getName(), group.getGroupId());
		}
	}

	@Override
	public long getGroupId(Group group) {
		return group.getGroupId();
	}

}