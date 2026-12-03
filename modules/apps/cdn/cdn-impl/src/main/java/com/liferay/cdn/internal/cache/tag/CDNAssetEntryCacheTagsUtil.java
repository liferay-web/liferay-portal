/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.cache.tag;

import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;

import java.util.List;
import java.util.function.Supplier;

/**
 * @author Gianmarco Brunialti Masera
 */
public class CDNAssetEntryCacheTagsUtil {

	public static void addCacheTags(
		int assetEntriesCount, Supplier<List<AssetEntry>> assetEntriesSupplier,
		CDNCacheTagBuilder cdnCacheTagBuilder, boolean collection, Group group,
		int maxCacheTagsPerRequest) {

		if (assetEntriesCount > maxCacheTagsPerRequest) {
			if (group.isCompany() || group.isDepot()) {
				cdnCacheTagBuilder.add(
					Company.class.getName(), group.getCompanyId());
			}
			else {
				cdnCacheTagBuilder.add(
					Group.class.getName(), group.getGroupId());
			}

			return;
		}

		for (AssetEntry assetEntry : assetEntriesSupplier.get()) {
			if ((assetEntry == null) || !assetEntry.isVisible()) {
				continue;
			}

			cdnCacheTagBuilder.add(
				assetEntry.getClassName(), assetEntry.getClassPK());

			if (collection) {
				cdnCacheTagBuilder.addCollection(
					assetEntry.getClassNameId(), assetEntry.getGroupId());
			}

			cdnCacheTagBuilder.addOverflow(assetEntry.getGroupId());
		}
	}

}