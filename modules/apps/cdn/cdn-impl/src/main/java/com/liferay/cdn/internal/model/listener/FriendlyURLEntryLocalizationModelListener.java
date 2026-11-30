/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.purge.CDNPurgeCacheTagsContributor;
import com.liferay.friendly.url.model.FriendlyURLEntryLocalization;
import com.liferay.portal.kernel.model.ModelListener;

import java.util.Objects;

import org.osgi.service.component.annotations.Component;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(
	property = "model.class.name=com.liferay.friendly.url.model.FriendlyURLEntryLocalization",
	service = {CDNPurgeCacheTagsContributor.class, ModelListener.class}
)
public class FriendlyURLEntryLocalizationModelListener
	extends BaseCDNModelListener<FriendlyURLEntryLocalization> {

	@Override
	public void contribute(
		CDNCacheTagBuilder cdnCacheTagBuilder,
		FriendlyURLEntryLocalization originalFriendlyURLEntryLocalization,
		FriendlyURLEntryLocalization friendlyURLEntryLocalization) {

		if ((originalFriendlyURLEntryLocalization == null) ||
			((friendlyURLEntryLocalization != null) &&
			 Objects.equals(
				 originalFriendlyURLEntryLocalization.getUrlTitle(),
				 friendlyURLEntryLocalization.getUrlTitle())) ||
			!cdnCacheTagBuilder.hasPrefix(
				originalFriendlyURLEntryLocalization.getClassName())) {

			return;
		}

		cdnCacheTagBuilder.add(
			originalFriendlyURLEntryLocalization.getClassName(),
			originalFriendlyURLEntryLocalization.getClassPK());
		cdnCacheTagBuilder.addOverflow(
			originalFriendlyURLEntryLocalization.getGroupId());
	}

	@Override
	public long getGroupId(
		FriendlyURLEntryLocalization friendlyURLEntryLocalization) {

		return friendlyURLEntryLocalization.getGroupId();
	}

}