/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {useMemo} from 'react';
import DXPGlassIcon from '~/assets/DXPGlassIcon';
import Autocomplete, {AutocompleteGroup} from '~/components/Autocomplete/Autocomplete';
import {DownloadProduct} from '~/services/rest/downloads';

type DownloadsFilterProps = {
	fileTypeKey: string;
	onFileTypeChange: (fileTypeKey: string) => void;
	onProductChange: (productKey: string) => void;
	product?: DownloadProduct;
	products: DownloadProduct[];
};

const isDXPProduct = (product?: DownloadProduct) =>
	Boolean(product?.key.startsWith('dxp'));

const DownloadsFilter = ({
	fileTypeKey,
	onFileTypeChange,
	onProductChange,
	product,
	products,
}: DownloadsFilterProps) => {
	const productGroups = useMemo<AutocompleteGroup[]>(
		() => [{items: products, name: ''}],
		[products]
	);

	const fileTypeGroups = useMemo<AutocompleteGroup[]>(() => {
		if (!product) {
			return [];
		}

		return [{items: product.fileTypes, name: ''}];
	}, [product]);

	return (
		<div className="align-items-center bg-white d-flex downloads-filter">
			<Autocomplete
				groups={productGroups}
				icon={isDXPProduct(product) && <DXPGlassIcon />}
				id="downloadsProduct"
				label="product"
				onChange={onProductChange}
				placeholder="select-product"
				value={product?.key ?? ''}
			/>

			<Autocomplete
				disabled={!product}
				groups={fileTypeGroups}
				id="downloadsFileType"
				label="type"
				onChange={onFileTypeChange}
				placeholder="select-file-type"
				value={fileTypeKey}
			/>
		</div>
	);
};

export default DownloadsFilter;
