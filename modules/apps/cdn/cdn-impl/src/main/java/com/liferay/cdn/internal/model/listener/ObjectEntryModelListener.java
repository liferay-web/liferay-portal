/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.purge.CDNPurgeCacheTagsContributor;
import com.liferay.object.model.ObjectEntry;
import com.liferay.portal.kernel.model.ModelListener;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.Validator;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(
	property = "model.class.name=com.liferay.object.model.ObjectEntry",
	service = {CDNPurgeCacheTagsContributor.class, ModelListener.class}
)
public class ObjectEntryModelListener
	extends BaseCDNModelListener<ObjectEntry> {

	@Override
	public void contribute(
		CDNCacheTagBuilder cdnCacheTagBuilder, ObjectEntry originalObjectEntry,
		ObjectEntry objectEntry) {

		if ((originalObjectEntry == null) && !objectEntry.isApproved()) {
			return;
		}

		ObjectEntry currentObjectEntry = objectEntry;

		if (currentObjectEntry == null) {
			currentObjectEntry = originalObjectEntry;
		}

		String className = currentObjectEntry.getModelClassName();

		if (Validator.isNull(className)) {
			return;
		}

		cdnCacheTagBuilder.add(
			className, currentObjectEntry.getObjectEntryId());
		cdnCacheTagBuilder.addCollection(
			_portal.getClassNameId(className), currentObjectEntry.getGroupId());
		cdnCacheTagBuilder.addOverflow(currentObjectEntry.getGroupId());
	}

	@Reference
	private Portal _portal;

}