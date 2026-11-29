/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.purge.CDNPurgeCacheTagsContributor;
import com.liferay.client.extension.model.ClientExtensionEntryRel;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.ModelListener;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.util.Portal;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(
	property = "model.class.name=com.liferay.client.extension.model.ClientExtensionEntryRel",
	service = {CDNPurgeCacheTagsContributor.class, ModelListener.class}
)
public class ClientExtensionEntryRelModelListener
	extends BaseCDNModelListener<ClientExtensionEntryRel> {

	@Override
	public void contribute(
		CDNCacheTagBuilder cdnCacheTagBuilder,
		ClientExtensionEntryRel originalClientExtensionEntryRel,
		ClientExtensionEntryRel clientExtensionEntryRel) {

		if (originalClientExtensionEntryRel != null) {
			_addCacheTag(cdnCacheTagBuilder, originalClientExtensionEntryRel);
		}

		if (clientExtensionEntryRel != null) {
			_addCacheTag(cdnCacheTagBuilder, clientExtensionEntryRel);
		}
	}

	private void _addCacheTag(
		CDNCacheTagBuilder cdnCacheTagBuilder,
		ClientExtensionEntryRel clientExtensionEntryRel) {

		if (clientExtensionEntryRel.getClassNameId() != _portal.getClassNameId(
				Layout.class)) {

			cdnCacheTagBuilder.add(
				Group.class.getName(), clientExtensionEntryRel.getGroupId());

			return;
		}

		Layout layout = _layoutLocalService.fetchLayout(
			clientExtensionEntryRel.getClassPK());

		if ((layout != null) && !layout.isDraftLayout() &&
			!layout.isPrivateLayout()) {

			cdnCacheTagBuilder.add(Layout.class.getName(), layout.getPlid());
		}
	}

	@Reference
	private LayoutLocalService _layoutLocalService;

	@Reference
	private Portal _portal;

}