/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {DownloadLink} from '~/services/rest/downloads';
import i18n from '~/utils/I18n';

const QUARTERLY_RELEASE_KEY_PATTERN = /^dxp-(\d{4})\.q(\d)\.(\d+)(-lts)?$/;

function getCompatibilityMatrixURL(year: number, quarter: number) {
	let name = 'liferay-dxp-7-4-through-dxp-2025-q1-lts-quarterly-release';

	if (year > 2025 || (year === 2025 && quarter > 1)) {
		name = `liferay-dxp-${year}-q${quarter}`;

		if (quarter === 1) {
			name += '-lts';
		}
	}

	return `/w/dxp/self-hosted-installation-and-upgrades/reference/compatibility-matrices/${name}-compatibility-matrix`;
}

export default function getQuarterlyLinks(releaseKey: string): DownloadLink[] {
	const matcher = releaseKey.match(QUARTERLY_RELEASE_KEY_PATTERN);

	if (!matcher) {
		return [];
	}

	const year = Number(matcher[1]);
	const quarter = Number(matcher[2]);

	const line = `${year}.q${quarter}`;
	const tag = `${line}.${matcher[3]}`;

	return [
		{
			label: i18n.translate('dxp-quarterly-release-notes-page'),
			url: `/release-notes/liferay-dxp/highlights?r=${line}`,
		},
		{
			label: i18n.translate('anatomy-of-a-quarterly-release'),
			url: '/w/reference/customer-portal-legacy-articles/services-and-compatibility/anatomy-of-a-quarterly-release',
		},
		{
			label: i18n.translate('installation-instructions'),
			url: '/w/dxp/self-hosted-installation-and-upgrades',
		},
		{
			label: i18n.translate('changelog'),
			url: `/dxp-comparison-tool#/changelog?productVersion=${line}&from=7413-${tag}&to=7413-${tag}`,
		},
		{
			label: i18n.translate('source-code'),
			url: `https://github.com/liferay/liferay-dxp/tree/${tag}`,
		},
		{
			label: i18n.translate('compatibility-matrix'),
			url: getCompatibilityMatrixURL(year, quarter),
		},
	];
}
