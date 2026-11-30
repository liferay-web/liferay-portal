/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.asset.entry.rel.service.AssetEntryAssetCategoryRelLocalService;
import com.liferay.asset.kernel.model.AssetCategory;
import com.liferay.asset.kernel.model.AssetVocabulary;
import com.liferay.asset.kernel.model.AssetVocabularyConstants;
import com.liferay.asset.kernel.service.AssetEntryLocalService;
import com.liferay.asset.kernel.service.AssetVocabularyLocalService;
import com.liferay.cdn.internal.cache.tag.CDNAssetEntryCacheTagsUtil;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.purge.CDNPurgeCacheTagsContributor;
import com.liferay.cdn.provider.CDNProvider;
import com.liferay.cdn.provider.CDNProviderRegistry;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ModelListener;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.kernel.util.UnicodePropertiesBuilder;
import com.liferay.site.navigation.menu.item.layout.constants.SiteNavigationMenuItemTypeConstants;
import com.liferay.site.navigation.model.SiteNavigationMenuItem;
import com.liferay.site.navigation.service.SiteNavigationMenuItemLocalService;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(
	property = "model.class.name=com.liferay.asset.kernel.model.AssetCategory",
	service = {CDNPurgeCacheTagsContributor.class, ModelListener.class}
)
public class AssetCategoryModelListener
	extends BaseCDNModelListener<AssetCategory> {

	@Override
	public void contribute(
			CDNCacheTagBuilder cdnCacheTagBuilder,
			AssetCategory originalAssetCategory, AssetCategory assetCategory)
		throws PortalException {

		Set<String> externalReferenceCodes = new HashSet<>();

		_addExternalReferenceCode(
			originalAssetCategory, externalReferenceCodes);
		_addExternalReferenceCode(assetCategory, externalReferenceCodes);

		if (externalReferenceCodes.isEmpty()) {
			return;
		}

		AssetCategory currentAssetCategory = assetCategory;

		if (currentAssetCategory == null) {
			currentAssetCategory = originalAssetCategory;
		}

		CDNProvider cdnProvider = _cdnProviderRegistry.fetchCDNProvider(
			currentAssetCategory.getCompanyId());

		if (cdnProvider == null) {
			return;
		}

		long categoryId = currentAssetCategory.getCategoryId();

		CDNAssetEntryCacheTagsUtil.addCacheTags(
			_assetEntryAssetCategoryRelLocalService.
				getAssetEntryAssetCategoryRelsCountByAssetCategoryId(
					categoryId),
			() -> TransformUtil.transform(
				_assetEntryAssetCategoryRelLocalService.
					getAssetEntryAssetCategoryRelsByAssetCategoryId(categoryId),
				assetEntryAssetCategoryRel ->
					_assetEntryLocalService.fetchEntry(
						assetEntryAssetCategoryRel.getAssetEntryId())),
			cdnCacheTagBuilder, assetCategory == null,
			_groupLocalService.getGroup(currentAssetCategory.getGroupId()),
			cdnProvider.getMaxCacheTagsPerRequest());

		for (SiteNavigationMenuItem siteNavigationMenuItem :
				_siteNavigationMenuItemLocalService.getSiteNavigationMenuItems(
					SiteNavigationMenuItemTypeConstants.ASSET_VOCABULARY)) {

			if (siteNavigationMenuItem.getCompanyId() !=
					currentAssetCategory.getCompanyId()) {

				continue;
			}

			UnicodeProperties typeSettingsUnicodeProperties =
				UnicodePropertiesBuilder.fastLoad(
					siteNavigationMenuItem.getTypeSettings()
				).build();

			if (!externalReferenceCodes.contains(
					typeSettingsUnicodeProperties.get(
						"externalReferenceCode"))) {

				continue;
			}

			cdnCacheTagBuilder.add(
				Group.class.getName(), siteNavigationMenuItem.getGroupId());
		}
	}

	@Override
	public void onAfterCreate(AssetCategory assetCategory) {
	}

	@Override
	public void onAfterRemove(AssetCategory assetCategory) {
	}

	@Override
	public void onAfterUpdate(
		AssetCategory originalAssetCategory, AssetCategory assetCategory) {

		if (!Objects.equals(
				originalAssetCategory.getName(), assetCategory.getName()) ||
			(originalAssetCategory.getParentCategoryId() !=
				assetCategory.getParentCategoryId()) ||
			!Objects.equals(
				originalAssetCategory.getTitle(), assetCategory.getTitle()) ||
			(originalAssetCategory.getVocabularyId() !=
				assetCategory.getVocabularyId())) {

			super.onAfterUpdate(originalAssetCategory, assetCategory);
		}
	}

	private void _addExternalReferenceCode(
		AssetCategory assetCategory, Set<String> externalReferenceCodes) {

		if (assetCategory == null) {
			return;
		}

		AssetVocabulary assetVocabulary =
			_assetVocabularyLocalService.fetchAssetVocabulary(
				assetCategory.getVocabularyId());

		if ((assetVocabulary != null) &&
			(assetVocabulary.getVisibilityType() !=
				AssetVocabularyConstants.VISIBILITY_TYPE_INTERNAL)) {

			externalReferenceCodes.add(
				assetVocabulary.getExternalReferenceCode());
		}
	}

	@Reference
	private AssetEntryAssetCategoryRelLocalService
		_assetEntryAssetCategoryRelLocalService;

	@Reference
	private AssetEntryLocalService _assetEntryLocalService;

	@Reference
	private AssetVocabularyLocalService _assetVocabularyLocalService;

	@Reference
	private CDNProviderRegistry _cdnProviderRegistry;

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private SiteNavigationMenuItemLocalService
		_siteNavigationMenuItemLocalService;

}