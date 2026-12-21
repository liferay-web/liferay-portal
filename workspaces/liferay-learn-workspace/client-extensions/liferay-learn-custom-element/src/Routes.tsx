/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import CommerceReleaseNotesRouter from './pages/CommerceReleaseNotes/CommerceReleaseNotesRouter';
import DXPReleaseNotesRouter from './pages/DXPReleaseNotes/DXPReleaseNotesRouter';
import DownloadsRouter from './pages/Downloads/DownloadsRouter';
import SecurityVulnerabilitiesRouter from './pages/security-vulnerabilities/SecurityVulnerabilitiesRouter';

const routes = {
	'commerce-release-notes': CommerceReleaseNotesRouter,
	'downloads': DownloadsRouter,
	'dxp-release-notes': DXPReleaseNotesRouter,
	'security-vulnerabilities': SecurityVulnerabilitiesRouter,
};

export type RouteType = keyof typeof routes;

export default function Routes({path}: {path: RouteType}) {
	const Route = routes[path];

	if (!Route) {
		return <h1>Page not found</h1>;
	}

	return <Route />;
}
