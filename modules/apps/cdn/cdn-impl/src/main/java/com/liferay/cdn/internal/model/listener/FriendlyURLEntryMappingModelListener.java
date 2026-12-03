/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.purge.CDNPurgeCacheTagsContributor;
import com.liferay.friendly.url.model.FriendlyURLEntry;
import com.liferay.friendly.url.model.FriendlyURLEntryMapping;
import com.liferay.friendly.url.service.FriendlyURLEntryLocalService;
import com.liferay.portal.kernel.model.ModelListener;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(
	property = "model.class.name=com.liferay.friendly.url.model.FriendlyURLEntryMapping",
	service = {CDNPurgeCacheTagsContributor.class, ModelListener.class}
)
public class FriendlyURLEntryMappingModelListener
	extends BaseCDNModelListener<FriendlyURLEntryMapping> {

	@Override
	public void contribute(
		CDNCacheTagBuilder cdnCacheTagBuilder,
		FriendlyURLEntryMapping originalFriendlyURLEntryMapping,
		FriendlyURLEntryMapping friendlyURLEntryMapping) {

		if ((originalFriendlyURLEntryMapping == null) ||
			(friendlyURLEntryMapping == null) ||
			(originalFriendlyURLEntryMapping.getFriendlyURLEntryId() ==
				friendlyURLEntryMapping.getFriendlyURLEntryId()) ||
			!cdnCacheTagBuilder.hasPrefix(
				friendlyURLEntryMapping.getClassName())) {

			return;
		}

		cdnCacheTagBuilder.add(
			friendlyURLEntryMapping.getClassName(),
			friendlyURLEntryMapping.getClassPK());

		FriendlyURLEntry friendlyURLEntry =
			_friendlyURLEntryLocalService.fetchFriendlyURLEntry(
				originalFriendlyURLEntryMapping.getFriendlyURLEntryId());

		if (friendlyURLEntry != null) {
			cdnCacheTagBuilder.addOverflow(friendlyURLEntry.getGroupId());
		}
	}

	@Override
	public long getGroupId(FriendlyURLEntryMapping friendlyURLEntryMapping) {
		return 0;
	}

	@Reference
	private FriendlyURLEntryLocalService _friendlyURLEntryLocalService;

}