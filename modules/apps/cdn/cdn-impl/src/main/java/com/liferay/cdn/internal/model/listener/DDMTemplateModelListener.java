/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.purge.CDNPurgeCacheTagsContributor;
import com.liferay.dynamic.data.mapping.model.DDMStructure;
import com.liferay.dynamic.data.mapping.model.DDMTemplate;
import com.liferay.journal.model.JournalArticle;
import com.liferay.portal.kernel.model.ModelListener;
import com.liferay.portal.kernel.util.Portal;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(
	property = "model.class.name=com.liferay.dynamic.data.mapping.model.DDMTemplate",
	service = {CDNPurgeCacheTagsContributor.class, ModelListener.class}
)
public class DDMTemplateModelListener
	extends BaseJournalDDMCDNModelListener<DDMTemplate> {

	@Override
	public void contribute(
		CDNCacheTagBuilder cdnCacheTagBuilder, DDMTemplate originalDDMTemplate,
		DDMTemplate ddmTemplate) {

		if ((originalDDMTemplate == null) || (ddmTemplate == null) ||
			(ddmTemplate.getResourceClassNameId() != _portal.getClassNameId(
				JournalArticle.class))) {

			return;
		}

		_addCacheTags(cdnCacheTagBuilder, ddmTemplate);

		if (originalDDMTemplate.getClassPK() != ddmTemplate.getClassPK()) {
			_addCacheTags(cdnCacheTagBuilder, originalDDMTemplate);
		}
	}

	private void _addCacheTags(
		CDNCacheTagBuilder cdnCacheTagBuilder, DDMTemplate ddmTemplate) {

		if ((ddmTemplate.getClassNameId() == _portal.getClassNameId(
				DDMStructure.class)) &&
			(ddmTemplate.getClassPK() > 0)) {

			addDDMStructureCacheTags(
				cdnCacheTagBuilder, ddmTemplate.getClassPK());
		}
		else {
			addGroupCacheTag(cdnCacheTagBuilder, ddmTemplate.getGroupId());
		}
	}

	@Reference
	private Portal _portal;

}