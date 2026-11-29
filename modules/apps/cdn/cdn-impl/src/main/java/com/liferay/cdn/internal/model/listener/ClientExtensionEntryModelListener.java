/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.purge.CDNPurgeCacheTagsContributor;
import com.liferay.client.extension.model.ClientExtensionEntry;
import com.liferay.client.extension.model.ClientExtensionEntryRelTable;
import com.liferay.client.extension.service.ClientExtensionEntryRelLocalService;
import com.liferay.petra.sql.dsl.DSLQueryFactoryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ModelListener;

import java.util.List;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(
	property = "model.class.name=com.liferay.client.extension.model.ClientExtensionEntry",
	service = {CDNPurgeCacheTagsContributor.class, ModelListener.class}
)
public class ClientExtensionEntryModelListener
	extends BaseCDNModelListener<ClientExtensionEntry> {

	@Override
	public void contribute(
		CDNCacheTagBuilder cdnCacheTagBuilder,
		ClientExtensionEntry originalClientExtensionEntry,
		ClientExtensionEntry clientExtensionEntry) {

		if (originalClientExtensionEntry == null) {
			return;
		}

		ClientExtensionEntry currentClientExtensionEntry = clientExtensionEntry;

		if (currentClientExtensionEntry == null) {
			currentClientExtensionEntry = originalClientExtensionEntry;
		}

		List<Long> groupIds = _clientExtensionEntryRelLocalService.dslQuery(
			DSLQueryFactoryUtil.selectDistinct(
				ClientExtensionEntryRelTable.INSTANCE.groupId
			).from(
				ClientExtensionEntryRelTable.INSTANCE
			).where(
				ClientExtensionEntryRelTable.INSTANCE.companyId.eq(
					currentClientExtensionEntry.getCompanyId()
				).and(
					ClientExtensionEntryRelTable.INSTANCE.
						cetExternalReferenceCode.eq(
							currentClientExtensionEntry.
								getExternalReferenceCode())
				)
			));

		for (long groupId : groupIds) {
			cdnCacheTagBuilder.add(Group.class.getName(), groupId);
		}
	}

	@Override
	public long getGroupId(ClientExtensionEntry clientExtensionEntry) {
		return 0;
	}

	@Reference
	private ClientExtensionEntryRelLocalService
		_clientExtensionEntryRelLocalService;

}