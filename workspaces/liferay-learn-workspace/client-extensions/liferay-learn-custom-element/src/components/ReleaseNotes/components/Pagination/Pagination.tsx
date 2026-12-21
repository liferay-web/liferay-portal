/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {ClayPaginationBarWithBasicItems} from '@clayui/pagination-bar';

import {paginationLabels} from '../../../../utils/constants/paginationOptions';

export const PAGE_SIZES = [10, 25, 50, 100];

type PaginationProps = {
	active: number;
	onActiveChange: (page: number) => void;
	onPageSizeChange?: (pageSize: number) => void;
	pageSize: number;
	totalItems: number;
};

const Pagination = ({
	active,
	onActiveChange,
	onPageSizeChange,
	pageSize,
	totalItems,
}: PaginationProps) => (
	<ClayPaginationBarWithBasicItems
		active={active}
		activeDelta={pageSize}
		deltas={
			onPageSizeChange
				? PAGE_SIZES.map((label) => ({label}))
				: [{label: pageSize}]
		}
		labels={paginationLabels}
		onActiveChange={(page) => {
			onActiveChange(page);

			window.scrollTo(0, 0);
		}}
		onDeltaChange={onPageSizeChange}
		showDeltasDropDown={!!onPageSizeChange}
		totalItems={totalItems}
	/>
);

export default Pagination;
