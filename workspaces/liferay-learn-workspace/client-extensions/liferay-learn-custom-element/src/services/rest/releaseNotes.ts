/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Liferay} from '~/services/liferay';

const OAUTH2_APP = 'liferay-learn-etc-spring-boot-oaua';
const BASE_PATH = '/release-notes';

export type Highlight = {
	importantChanges?: string;
	keyHighlights?: string;
	knownIssues?: string;
	releaseDate?: string;
	releaseKey: string;
	security?: string;
	title: string;
};

export type HighlightsResponse = {
	hasQuarterlyReleases: boolean;
	items: Highlight[];
	total: number;
};

export type HighlightsParams = {
	from: string;
	to: string;
};

export type Release = {
	key: string;
	name: string;
};

export type ProductVersion = {
	key: string;
	line: string;
	name: string;
	releases: Release[];
};

export class ReleaseNotesError extends Error {
	status: number;

	constructor(status: number, message: string) {
		super(message);

		this.status = status;
	}
}

async function fetch<T = any>(path: string): Promise<T> {
	const oauth2Client =
		Liferay.OAuth2Client.FromUserAgentApplication(OAUTH2_APP);

	let response: Response;

	try {
		response = await oauth2Client.fetch(`${BASE_PATH}${path}`);
	}
	catch (error) {
		if (!(error instanceof Response)) {
			throw error;
		}

		throw new ReleaseNotesError(
			error.status,
			`Release notes API error: ${error.statusText}`
		);
	}

	return response.json();
}

export async function getHighlights({
	from,
	to,
}: HighlightsParams): Promise<HighlightsResponse> {
	const searchParams = new URLSearchParams({from, to});

	return fetch(`/highlights?${searchParams.toString()}`);
}

export async function getReleases(): Promise<ProductVersion[]> {
	return fetch('/releases');
}
