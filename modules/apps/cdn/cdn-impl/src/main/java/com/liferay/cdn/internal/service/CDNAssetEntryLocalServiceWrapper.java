/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.service;

import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.asset.kernel.service.AssetEntryLocalServiceWrapper;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.purge.CDNPurgeCacheTagsContributor;
import com.liferay.cdn.purge.CDNPurgeManager;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.service.ServiceWrapper;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(
	property = "model.class.name=com.liferay.asset.kernel.model.AssetEntry",
	service = {CDNPurgeCacheTagsContributor.class, ServiceWrapper.class}
)
public class CDNAssetEntryLocalServiceWrapper
	extends AssetEntryLocalServiceWrapper
	implements CDNPurgeCacheTagsContributor<AssetEntry> {

	@Override
	public void contribute(
		CDNCacheTagBuilder cdnCacheTagBuilder, AssetEntry originalAssetEntry,
		AssetEntry assetEntry) {

		if (!_isVisible(originalAssetEntry) && !_isVisible(assetEntry)) {
			return;
		}

		AssetEntry currentAssetEntry = assetEntry;

		if (currentAssetEntry == null) {
			currentAssetEntry = originalAssetEntry;
		}

		cdnCacheTagBuilder.add(
			currentAssetEntry.getClassName(), currentAssetEntry.getClassPK());
		cdnCacheTagBuilder.addCollection(
			currentAssetEntry.getClassNameId(), currentAssetEntry.getGroupId());
		cdnCacheTagBuilder.addOverflow(currentAssetEntry.getGroupId());
	}

	@Override
	public long getCompanyId(AssetEntry assetEntry) {
		return assetEntry.getCompanyId();
	}

	@Override
	public long getGroupId(AssetEntry assetEntry) {
		return assetEntry.getGroupId();
	}

	@Override
	public AssetEntry updateEntry(
			long userId, long groupId, String className, long classPK,
			long[] categoryIds, String[] tagNames)
		throws PortalException {

		AssetEntry assetEntry = super.updateEntry(
			userId, groupId, className, classPK, categoryIds, tagNames);

		_cdnPurgeManager.purge(assetEntry, assetEntry);

		return assetEntry;
	}

	private boolean _isVisible(AssetEntry assetEntry) {
		if ((assetEntry != null) && assetEntry.isVisible()) {
			return true;
		}

		return false;
	}

	@Reference
	private CDNPurgeManager _cdnPurgeManager;

}