/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.journal.service.JournalArticleLocalService;
import com.liferay.portal.kernel.dao.orm.DynamicQuery;
import com.liferay.portal.kernel.dao.orm.ProjectionFactoryUtil;
import com.liferay.portal.kernel.dao.orm.RestrictionsFactoryUtil;
import com.liferay.portal.kernel.model.BaseModel;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.workflow.WorkflowConstants;

import java.util.List;

import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
public abstract class BaseJournalDDMCDNModelListener<T extends BaseModel<T>>
	extends BaseCDNModelListener<T> {

	@Override
	public long getGroupId(T model) {
		return 0;
	}

	protected void addDDMStructureCacheTags(
		CDNCacheTagBuilder cdnCacheTagBuilder, long ddmStructureId) {

		DynamicQuery dynamicQuery = journalArticleLocalService.dynamicQuery();

		dynamicQuery.add(
			RestrictionsFactoryUtil.eq("DDMStructureId", ddmStructureId));
		dynamicQuery.add(
			RestrictionsFactoryUtil.eq(
				"status", WorkflowConstants.STATUS_APPROVED));
		dynamicQuery.setProjection(
			ProjectionFactoryUtil.distinct(
				ProjectionFactoryUtil.property("groupId")));

		List<Long> groupIds = journalArticleLocalService.dynamicQuery(
			dynamicQuery);

		for (long groupId : groupIds) {
			addGroupCacheTag(cdnCacheTagBuilder, groupId);
		}
	}

	protected void addGroupCacheTag(
		CDNCacheTagBuilder cdnCacheTagBuilder, long groupId) {

		Group group = groupLocalService.fetchGroup(groupId);

		if (group == null) {
			return;
		}

		if (group.isCompany() || group.isDepot()) {
			cdnCacheTagBuilder.add(
				Company.class.getName(), group.getCompanyId());
		}
		else {
			cdnCacheTagBuilder.add(Group.class.getName(), groupId);
		}
	}

	@Reference
	protected GroupLocalService groupLocalService;

	@Reference
	protected JournalArticleLocalService journalArticleLocalService;

}