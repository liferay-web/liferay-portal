/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.service;

import com.liferay.asset.kernel.model.AssetCategory;
import com.liferay.asset.kernel.service.AssetCategoryLocalServiceWrapper;
import com.liferay.cdn.purge.CDNPurgeManager;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.service.ServiceWrapper;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(
	reference = @Reference(name = "assetEntryAssetCategoryRelAssetCategoryLocalServiceWrapper", service = ServiceWrapper.class, target = "(component.name=com.liferay.asset.categories.internal.service.AssetEntryAssetCategoryRelAssetCategoryLocalServiceWrapper)"),
	service = ServiceWrapper.class
)
public class CDNAssetCategoryLocalServiceWrapper
	extends AssetCategoryLocalServiceWrapper {

	@Override
	public AssetCategory deleteCategory(
			AssetCategory category, boolean skipRebuildTree)
		throws PortalException {

		_cdnPurgeManager.purge(category, null);

		return super.deleteCategory(category, skipRebuildTree);
	}

	@Reference
	private CDNPurgeManager _cdnPurgeManager;

}