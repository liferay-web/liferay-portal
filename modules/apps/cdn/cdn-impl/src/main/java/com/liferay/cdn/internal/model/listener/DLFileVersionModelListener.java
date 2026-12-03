/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.purge.CDNPurgeCacheTagsContributor;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.document.library.kernel.model.DLFileVersion;
import com.liferay.portal.kernel.model.ModelListener;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.util.Portal;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(
	property = "model.class.name=com.liferay.document.library.kernel.model.DLFileVersion",
	service = {CDNPurgeCacheTagsContributor.class, ModelListener.class}
)
public class DLFileVersionModelListener
	extends BaseCDNModelListener<DLFileVersion> {

	@Override
	public void contribute(
		CDNCacheTagBuilder cdnCacheTagBuilder,
		DLFileVersion originalDLFileVersion, DLFileVersion dlFileVersion) {

		if (!_isApproved(originalDLFileVersion) &&
			!_isApproved(dlFileVersion)) {

			return;
		}

		DLFileVersion currentDLFileVersion = dlFileVersion;

		if (currentDLFileVersion == null) {
			currentDLFileVersion = originalDLFileVersion;
		}

		if (currentDLFileVersion.getGroupId() !=
				currentDLFileVersion.getRepositoryId()) {

			return;
		}

		cdnCacheTagBuilder.add(
			DLFileEntry.class.getName(), currentDLFileVersion.getFileEntryId());
		cdnCacheTagBuilder.addCollection(
			_portal.getClassNameId(DLFileEntry.class),
			currentDLFileVersion.getGroupId());
		cdnCacheTagBuilder.addCollection(
			_portal.getClassNameId(FileEntry.class),
			currentDLFileVersion.getGroupId());
		cdnCacheTagBuilder.addOverflow(currentDLFileVersion.getGroupId());
	}

	@Override
	public long getGroupId(DLFileVersion dlFileVersion) {
		return 0;
	}

	private boolean _isApproved(DLFileVersion dlFileVersion) {
		if ((dlFileVersion != null) && dlFileVersion.isApproved()) {
			return true;
		}

		return false;
	}

	@Reference
	private Portal _portal;

}