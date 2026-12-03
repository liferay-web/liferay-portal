/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.asset.list.model.AssetListEntry;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.purge.CDNPurgeCacheTagsContributor;
import com.liferay.portal.kernel.model.ModelListener;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.Validator;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(
	property = "model.class.name=com.liferay.asset.list.model.AssetListEntry",
	service = {CDNPurgeCacheTagsContributor.class, ModelListener.class}
)
public class AssetListEntryModelListener
	extends BaseCDNModelListener<AssetListEntry> {

	@Override
	public void contribute(
		CDNCacheTagBuilder cdnCacheTagBuilder,
		AssetListEntry originalAssetListEntry, AssetListEntry assetListEntry) {

		if (originalAssetListEntry == null) {
			return;
		}

		_addCollection(originalAssetListEntry, cdnCacheTagBuilder);

		if (assetListEntry != null) {
			_addCollection(assetListEntry, cdnCacheTagBuilder);
		}

		cdnCacheTagBuilder.addOverflow(originalAssetListEntry.getGroupId());
	}

	private void _addCollection(
		AssetListEntry assetListEntry, CDNCacheTagBuilder cdnCacheTagBuilder) {

		if (Validator.isNotNull(assetListEntry.getAssetEntryType())) {
			cdnCacheTagBuilder.addCollection(
				_portal.getClassNameId(assetListEntry.getAssetEntryType()),
				assetListEntry.getGroupId());
		}
	}

	@Reference
	private Portal _portal;

}