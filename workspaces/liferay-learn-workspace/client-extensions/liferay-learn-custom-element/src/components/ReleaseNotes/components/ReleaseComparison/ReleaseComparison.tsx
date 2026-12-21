/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {ReactNode, useMemo} from 'react';
import {ProductVersion} from '~/services/rest/releaseNotes';

import getToReleaseGroups from '~/utils/getToReleaseGroups';
import i18n from '~/utils/I18n';

import ReleaseSelect, {ReleaseSelectGroup} from '../ReleaseSelect/ReleaseSelect';

import './ReleaseComparison.scss';

export type ReleaseRange = {
	from: string;
	productVersion: string;
	to: string;
};

type ReleaseComparisonProps = {
	onChange: (releaseRange: ReleaseRange) => void;
	productIcon?: ReactNode;
	productVersions: ProductVersion[];
	releaseRange: ReleaseRange;
};

const QUARTERLY_PRODUCT_VERSION_PATTERN = /^(\d{4})\./;

const RELEASE_ALIASES: [RegExp, (match: RegExpMatchArray) => string][] = [
	[/^Update (\d+)/, (match) => `u${match[1]}`],
	[/^Fix Pack (\d+)/, (match) => `fp${match[1]}`],
	[/^Service Pack (\d+)/, (match) => `sp${match[1]}`],
];

function getReleaseAliases(name: string) {
	return RELEASE_ALIASES.flatMap(([regExp, getAlias]) => {
		const match = name.match(regExp);

		return match ? [getAlias(match)] : [];
	});
}

function getProductVersionGroups(productVersions: ProductVersion[]) {
	const groups: ReleaseSelectGroup[] = [];

	const latestProductVersion = productVersions[productVersions.length - 1];

	[...productVersions].reverse().forEach((productVersion) => {
		const year =
			productVersion.key.match(QUARTERLY_PRODUCT_VERSION_PATTERN)?.[1] ??
			'';

		let group = groups.find((group) => group.name === year);

		if (!group) {
			group = {items: [], name: year};

			groups.push(group);
		}

		group.items.push({
			...productVersion,
			badge:
				productVersion === latestProductVersion
					? i18n.translate('latest')
					: undefined,
		});
	});

	return groups;
}

function getReleasesAheadHint(releasesAhead: number) {
	if (releasesAhead < 1) {
		return undefined;
	}

	return i18n.sub(
		releasesAhead === 1 ? 'x-release-ahead' : 'x-releases-ahead',
		[String(releasesAhead)]
	);
}

const ReleaseComparison = ({
	onChange,
	productIcon,
	productVersions,
	releaseRange,
}: ReleaseComparisonProps) => {
	const productVersion = useMemo(
		() =>
			productVersions.find(
				(productVersion) =>
					productVersion.key === releaseRange.productVersion
			),
		[productVersions, releaseRange.productVersion]
	);

	const fromReleaseGroups = useMemo<ReleaseSelectGroup[]>(() => {
		if (!productVersion) {
			return [];
		}

		return [{items: productVersion.releases, name: productVersion.name}];
	}, [productVersion]);

	const productVersionGroups = useMemo(
		() => getProductVersionGroups(productVersions),
		[productVersions]
	);

	const toReleaseGroups = useMemo<ReleaseSelectGroup[]>(() => {
		const releaseGroups = getToReleaseGroups(
			releaseRange.from,
			productVersions,
			releaseRange.productVersion
		);

		let fromPosition = releaseGroups
			.flatMap((releaseGroup) => releaseGroup.releases)
			.findIndex((release) => release.key === releaseRange.from);

		if (fromPosition < 0 && productVersion) {
			fromPosition =
				productVersion.releases.findIndex(
					(release) => release.key === releaseRange.from
				) - productVersion.releases.length;
		}

		let position = 0;

		return releaseGroups.map((releaseGroup) => ({
			items: releaseGroup.releases.map((release) => ({
				...release,
				hint: getReleasesAheadHint(position++ - fromPosition),
			})),
			name: releaseGroup.name,
		}));
	}, [
		productVersion,
		productVersions,
		releaseRange.from,
		releaseRange.productVersion,
	]);

	const handleProductVersionChange = (value: string) => {
		const releases =
			productVersions.find(
				(productVersion) => productVersion.key === value
			)?.releases ?? [];

		const autopopulatedRelease =
			releases.length === 1 ? releases[0].key : '';

		onChange({
			from: autopopulatedRelease,
			productVersion: value,
			to: autopopulatedRelease,
		});
	};

	return (
		<div className="align-items-center bg-white d-flex release-comparison">
			<ReleaseSelect
				groups={productVersionGroups}
				icon={productIcon}
				id="releaseRangeProductVersion"
				label="product"
				noneLabel={i18n.translate('none')}
				onChange={handleProductVersionChange}
				placeholder="select-product"
				searchPlaceholder={i18n.translate('search-products')}
				value={releaseRange.productVersion}
			/>

			<ReleaseSelect
				disabled={!productVersion}
				getAliases={getReleaseAliases}
				groups={fromReleaseGroups}
				id="releaseRangeFrom"
				label="my-version"
				onChange={(value) =>
					onChange({...releaseRange, from: value, to: ''})
				}
				placeholder="select-version"
				searchPlaceholder={i18n.translate('search-releases')}
				value={releaseRange.from}
			/>

			<ReleaseSelect
				disabled={!productVersion || !releaseRange.from}
				getAliases={getReleaseAliases}
				groups={toReleaseGroups}
				id="releaseRangeTo"
				label="to"
				onChange={(value) => onChange({...releaseRange, to: value})}
				placeholder="select-version-comparison"
				searchPlaceholder={i18n.translate('search-releases')}
				value={releaseRange.to}
			/>
		</div>
	);
};

export default ReleaseComparison;
