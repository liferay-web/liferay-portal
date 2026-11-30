/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.service;

import com.liferay.asset.kernel.model.AssetCategory;
import com.liferay.asset.kernel.service.AssetCategoryLocalService;
import com.liferay.cdn.purge.CDNPurgeManager;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.InOrder;
import org.mockito.Mockito;

/**
 * @author Gianmarco Brunialti Masera
 */
public class CDNAssetCategoryLocalServiceWrapperTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-118087")
	public void testDeleteCategory() throws PortalException {
		AssetCategory assetCategory = Mockito.mock(AssetCategory.class);
		boolean skipRebuildTree = RandomTestUtil.randomBoolean();

		AssetCategoryLocalService assetCategoryLocalService = Mockito.mock(
			AssetCategoryLocalService.class);

		Mockito.when(
			assetCategoryLocalService.deleteCategory(
				assetCategory, skipRebuildTree)
		).thenReturn(
			assetCategory
		);

		CDNAssetCategoryLocalServiceWrapper
			cdnAssetCategoryLocalServiceWrapper =
				new CDNAssetCategoryLocalServiceWrapper();

		cdnAssetCategoryLocalServiceWrapper.setWrappedService(
			assetCategoryLocalService);

		CDNPurgeManager cdnPurgeManager = Mockito.mock(CDNPurgeManager.class);

		ReflectionTestUtil.setFieldValue(
			cdnAssetCategoryLocalServiceWrapper, "_cdnPurgeManager",
			cdnPurgeManager);

		Assert.assertSame(
			assetCategory,
			cdnAssetCategoryLocalServiceWrapper.deleteCategory(
				assetCategory, skipRebuildTree));

		InOrder inOrder = Mockito.inOrder(
			assetCategoryLocalService, cdnPurgeManager);

		inOrder.verify(
			cdnPurgeManager
		).purge(
			assetCategory, null
		);

		inOrder.verify(
			assetCategoryLocalService
		).deleteCategory(
			assetCategory, skipRebuildTree
		);
	}

}