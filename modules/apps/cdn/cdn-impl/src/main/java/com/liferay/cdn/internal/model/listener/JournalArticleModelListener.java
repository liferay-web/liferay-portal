/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.purge.CDNPurgeCacheTagsContributor;
import com.liferay.journal.model.JournalArticle;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ModelListener;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.util.Portal;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(
	property = "model.class.name=com.liferay.journal.model.JournalArticle",
	service = {CDNPurgeCacheTagsContributor.class, ModelListener.class}
)
public class JournalArticleModelListener
	extends BaseCDNModelListener<JournalArticle> {

	@Override
	public void contribute(
		CDNCacheTagBuilder cdnCacheTagBuilder,
		JournalArticle originalJournalArticle, JournalArticle journalArticle) {

		if (!_isApproved(originalJournalArticle) &&
			!_isApproved(journalArticle)) {

			return;
		}

		JournalArticle currentJournalArticle = journalArticle;

		if (currentJournalArticle == null) {
			currentJournalArticle = originalJournalArticle;
		}

		cdnCacheTagBuilder.add(
			JournalArticle.class.getName(),
			currentJournalArticle.getResourcePrimKey());
		cdnCacheTagBuilder.addCollection(
			_portal.getClassNameId(JournalArticle.class),
			currentJournalArticle.getGroupId());
		cdnCacheTagBuilder.addOverflow(currentJournalArticle.getGroupId());
	}

	@Override
	public long getGroupId(JournalArticle journalArticle) {
		Group group = _groupLocalService.fetchGroup(
			journalArticle.getGroupId());

		if ((group != null) && group.isDepot()) {
			return 0;
		}

		return journalArticle.getGroupId();
	}

	private boolean _isApproved(JournalArticle journalArticle) {
		if ((journalArticle != null) && journalArticle.isApproved()) {
			return true;
		}

		return false;
	}

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private Portal _portal;

}