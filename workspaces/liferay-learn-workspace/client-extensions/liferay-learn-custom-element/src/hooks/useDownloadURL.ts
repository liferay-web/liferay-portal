/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {useEffect, useState} from 'react';
import {Download, getDownload, getDownloads} from '~/services/rest/downloads';
import {ProductVersion, Release} from '~/services/rest/releaseNotes';

const DOWNLOADS_URL = '/downloads';
const GA_RELEASE_NAME = 'GA';
const GA_TITLE_SUFFIX_PATTERN = /^( GA1| and Liferay Commerce \d+\.\d+)?$/;
const LEGACY_PRODUCT_VERSION_KEY_PATTERN = /^7\.\d$/;
const PAGE_SIZE = 100;
const QUARTERLY_RELEASE_KEY_PATTERN = /^\d+-(\d{4})\.q(\d)\.(\d+)$/;

type ResolvedDownloadURL = {
	releaseKey: string;
	url: string;
};

function getDownloadURL(urlTitle: string) {
	return `${DOWNLOADS_URL}#/download/${urlTitle}`;
}

function isLegacyDownload(
	download: Download,
	productVersion: ProductVersion,
	release: Release
) {
	const productTitle = `Liferay ${productVersion.name}`;
	const releaseName = release.name.replace(/\s*\([^)]*\)\s*$/, '');

	if (releaseName !== GA_RELEASE_NAME) {
		return download.title === `${productTitle} ${releaseName}`;
	}

	return (
		download.title.startsWith(productTitle) &&
		GA_TITLE_SUFFIX_PATTERN.test(download.title.slice(productTitle.length))
	);
}

function getQuarterlyURLTitle(productVersion: ProductVersion, release: Release) {
	const matcher = release.key.match(QUARTERLY_RELEASE_KEY_PATTERN);

	if (!matcher) {
		return undefined;
	}

	const lts = productVersion.name.includes('(LTS)') ? '-lts' : '';

	return `dxp-${matcher[1]}-q${matcher[2]}-${matcher[3]}-quarterly-release${lts}`;
}

async function fetchLegacyURLTitle(
	productVersion: ProductVersion,
	release: Release
) {
	const product = `dxp${productVersion.key.replace('.', '')}`;

	let page = 1;

	while (true) {
		const downloads = await getDownloads({
			fileType: '',
			page,
			pageSize: PAGE_SIZE,
			product,
		});

		const download = downloads.items.find((download) =>
			isLegacyDownload(download, productVersion, release)
		);

		if (download) {
			return download.urlTitle;
		}

		if (page * PAGE_SIZE >= downloads.totalCount) {
			return undefined;
		}

		page++;
	}
}

const useDownloadURL = (
	productVersions: ProductVersion[],
	release: Release | undefined
) => {
	const [resolvedDownloadURL, setResolvedDownloadURL] = useState<
		ResolvedDownloadURL | undefined
	>(undefined);

	const productVersion = release
		? productVersions.find((productVersion) =>
				productVersion.releases.some(
					(productVersionRelease) =>
						productVersionRelease.key === release.key
				)
			)
		: undefined;

	const quarterlyURLTitle =
		productVersion && release
			? getQuarterlyURLTitle(productVersion, release)
			: undefined;

	const legacy =
		!!productVersion &&
		!!release &&
		!quarterlyURLTitle &&
		LEGACY_PRODUCT_VERSION_KEY_PATTERN.test(productVersion.key);

	useEffect(() => {
		if ((!legacy && !quarterlyURLTitle) || !productVersion || !release) {
			return;
		}

		let ignore = false;

		const resolveDownloadURL = async () => {
			try {
				const urlTitle = quarterlyURLTitle
					? (await getDownload(quarterlyURLTitle)).urlTitle
					: await fetchLegacyURLTitle(productVersion, release);

				if (urlTitle && !ignore) {
					setResolvedDownloadURL({
						releaseKey: release.key,
						url: getDownloadURL(urlTitle),
					});
				}
			}
			catch (error) {
				console.error('Error fetching download:', error);
			}
		};

		resolveDownloadURL();

		return () => {
			ignore = true;
		};
	}, [legacy, productVersion, quarterlyURLTitle, release]);

	if (resolvedDownloadURL?.releaseKey === release?.key) {
		return resolvedDownloadURL?.url ?? DOWNLOADS_URL;
	}

	return DOWNLOADS_URL;
};

export default useDownloadURL;
