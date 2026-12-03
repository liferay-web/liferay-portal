/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.asset.display.page.model.AssetDisplayPageEntry;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.purge.CDNPurgeCacheTagsContributor;
import com.liferay.portal.kernel.model.ModelListener;

import org.osgi.service.component.annotations.Component;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(
	property = "model.class.name=com.liferay.asset.display.page.model.AssetDisplayPageEntry",
	service = {CDNPurgeCacheTagsContributor.class, ModelListener.class}
)
public class AssetDisplayPageEntryModelListener
	extends BaseCDNModelListener<AssetDisplayPageEntry> {

	@Override
	public void contribute(
		CDNCacheTagBuilder cdnCacheTagBuilder,
		AssetDisplayPageEntry originalAssetDisplayPageEntry,
		AssetDisplayPageEntry assetDisplayPageEntry) {

		if ((originalAssetDisplayPageEntry != null) &&
			(assetDisplayPageEntry != null) &&
			(originalAssetDisplayPageEntry.getLayoutPageTemplateEntryId() ==
				assetDisplayPageEntry.getLayoutPageTemplateEntryId()) &&
			(originalAssetDisplayPageEntry.getPlid() ==
				assetDisplayPageEntry.getPlid()) &&
			(originalAssetDisplayPageEntry.getType() ==
				assetDisplayPageEntry.getType())) {

			return;
		}

		AssetDisplayPageEntry currentAssetDisplayPageEntry =
			assetDisplayPageEntry;

		if (currentAssetDisplayPageEntry == null) {
			currentAssetDisplayPageEntry = originalAssetDisplayPageEntry;
		}

		String className = currentAssetDisplayPageEntry.getClassName();

		if (!cdnCacheTagBuilder.hasPrefix(className)) {
			return;
		}

		cdnCacheTagBuilder.add(
			className, currentAssetDisplayPageEntry.getClassPK());
		cdnCacheTagBuilder.addOverflow(
			currentAssetDisplayPageEntry.getGroupId());
	}

}