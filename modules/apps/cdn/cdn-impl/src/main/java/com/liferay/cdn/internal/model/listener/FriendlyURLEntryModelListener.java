/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.purge.CDNPurgeCacheTagsContributor;
import com.liferay.friendly.url.model.FriendlyURLEntry;
import com.liferay.portal.kernel.model.ModelListener;

import org.osgi.service.component.annotations.Component;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(
	property = "model.class.name=com.liferay.friendly.url.model.FriendlyURLEntry",
	service = {CDNPurgeCacheTagsContributor.class, ModelListener.class}
)
public class FriendlyURLEntryModelListener
	extends BaseCDNModelListener<FriendlyURLEntry> {

	@Override
	public void contribute(
		CDNCacheTagBuilder cdnCacheTagBuilder,
		FriendlyURLEntry originalFriendlyURLEntry,
		FriendlyURLEntry friendlyURLEntry) {

		if ((originalFriendlyURLEntry == null) ||
			!cdnCacheTagBuilder.hasPrefix(
				originalFriendlyURLEntry.getClassName())) {

			return;
		}

		cdnCacheTagBuilder.add(
			originalFriendlyURLEntry.getClassName(),
			originalFriendlyURLEntry.getClassPK());
		cdnCacheTagBuilder.addOverflow(originalFriendlyURLEntry.getGroupId());
	}

	@Override
	public long getGroupId(FriendlyURLEntry friendlyURLEntry) {
		return friendlyURLEntry.getGroupId();
	}

}