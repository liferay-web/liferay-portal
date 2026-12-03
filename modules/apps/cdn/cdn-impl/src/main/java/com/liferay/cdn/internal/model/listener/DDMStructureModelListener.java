/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.purge.CDNPurgeCacheTagsContributor;
import com.liferay.dynamic.data.mapping.model.DDMStructure;
import com.liferay.journal.model.JournalArticle;
import com.liferay.portal.kernel.model.ModelListener;
import com.liferay.portal.kernel.util.Portal;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(
	property = "model.class.name=com.liferay.dynamic.data.mapping.model.DDMStructure",
	service = {CDNPurgeCacheTagsContributor.class, ModelListener.class}
)
public class DDMStructureModelListener
	extends BaseJournalDDMCDNModelListener<DDMStructure> {

	@Override
	public void contribute(
		CDNCacheTagBuilder cdnCacheTagBuilder,
		DDMStructure originalDDMStructure, DDMStructure ddmStructure) {

		if ((originalDDMStructure == null) || (ddmStructure == null) ||
			(ddmStructure.getClassNameId() != _portal.getClassNameId(
				JournalArticle.class))) {

			return;
		}

		addDDMStructureCacheTags(
			cdnCacheTagBuilder, ddmStructure.getStructureId());
	}

	@Reference
	private Portal _portal;

}