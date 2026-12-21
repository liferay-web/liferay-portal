/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {HashRouter, Route, Routes} from 'react-router-dom';
import DXPGlassIcon from '~/assets/DXPGlassIcon';

import ReleaseNotesOutlet from '~/components/ReleaseNotes/ReleaseNotesOutlet';
import EmptyTab from '~/components/ReleaseNotes/components/EmptyTab/EmptyTab';
import RedirectToHighlights from '~/components/ReleaseNotes/components/RedirectToHighlights/RedirectToHighlights';
import Highlights from '../../components/ReleaseNotes/components/Highlights/Highlights';

const DXPReleaseNotesRoutes = () => {
	return (
		<HashRouter>
			<Routes>
				<Route
					element={
						<ReleaseNotesOutlet
							productIcon={<DXPGlassIcon />}
							title="dxp-release-notes"
						/>
					}
					path="/"
				>
					<Route element={<Highlights />} index />

					<Route
						element={
							<EmptyTab
								description="reference-all-the-fixes-and-improvements-included-in-your-release-range"
								title="changelog"
							/>
						}
						path="changelog"
					/>

					<Route
						element={
							<EmptyTab
								description="reference-the-bundle-or-module-version-you-should-compile-against"
								title="module-version-changes"
							/>
						}
						path="module-changes"
					/>

					<Route element={<RedirectToHighlights />} path="*" />
				</Route>
			</Routes>
		</HashRouter>
	);
};

export default DXPReleaseNotesRoutes;
