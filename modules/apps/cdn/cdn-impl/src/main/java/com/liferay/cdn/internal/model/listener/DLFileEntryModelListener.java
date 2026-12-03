/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.purge.CDNPurgeCacheTagsContributor;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.portal.kernel.model.ModelListener;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.util.Portal;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(
	property = "model.class.name=com.liferay.document.library.kernel.model.DLFileEntry",
	service = {CDNPurgeCacheTagsContributor.class, ModelListener.class}
)
public class DLFileEntryModelListener
	extends BaseCDNModelListener<DLFileEntry> {

	@Override
	public void contribute(
		CDNCacheTagBuilder cdnCacheTagBuilder, DLFileEntry originalDLFileEntry,
		DLFileEntry dlFileEntry) {

		if ((originalDLFileEntry == null) ||
			(originalDLFileEntry.getGroupId() !=
				originalDLFileEntry.getRepositoryId())) {

			return;
		}

		cdnCacheTagBuilder.add(
			DLFileEntry.class.getName(), originalDLFileEntry.getFileEntryId());
		cdnCacheTagBuilder.addCollection(
			_portal.getClassNameId(DLFileEntry.class),
			originalDLFileEntry.getGroupId());
		cdnCacheTagBuilder.addCollection(
			_portal.getClassNameId(FileEntry.class),
			originalDLFileEntry.getGroupId());
		cdnCacheTagBuilder.addOverflow(originalDLFileEntry.getGroupId());
	}

	@Override
	public long getGroupId(DLFileEntry dlFileEntry) {
		return 0;
	}

	@Reference
	private Portal _portal;

}