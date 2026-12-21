/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {useEffect, useState} from 'react';
import {
	ChangelogComponentsParams,
	getChangelogComponents,
} from '~/services/rest/releaseNotes';

type ChangelogComponents = ChangelogComponentsParams & {
	components: string[];
};

const useChangelogComponents = ({from, to}: ChangelogComponentsParams) => {
	const [changelogComponents, setChangelogComponents] = useState<
		ChangelogComponents | undefined
	>(undefined);
	const [error, setError] = useState<Error | undefined>(undefined);

	useEffect(() => {
		let ignore = false;

		const fetchChangelogComponents = async () => {
			try {
				const response = await getChangelogComponents({from, to});

				if (!ignore) {
					setChangelogComponents({components: response, from, to});
					setError(undefined);
				}
			}
			catch (error) {
				console.error('Error fetching changelog components:', error);

				if (!ignore) {
					setError(error as Error);
				}
			}
		};

		fetchChangelogComponents();

		return () => {
			ignore = true;
		};
	}, [from, to]);

	const components =
		changelogComponents?.from === from && changelogComponents.to === to
			? changelogComponents.components
			: undefined;

	return {components, error};
};

export default useChangelogComponents;
