/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {NavigateOptions, useSearchParams} from 'react-router-dom';

const useReleaseNotesSearchParams = () => {
	const [searchParams, setSearchParams] = useSearchParams();

	const updateSearchParams = (
		params: {[key: string]: string | string[]},
		navigateOptions?: NavigateOptions
	) => {
		const urlSearchParams = new URLSearchParams(searchParams);

		Object.entries(params).forEach(([key, value]) => {
			urlSearchParams.delete(key);

			(Array.isArray(value) ? value : [value])
				.filter(Boolean)
				.forEach((item) => urlSearchParams.append(key, item));
		});

		setSearchParams(urlSearchParams, navigateOptions);
	};

	return {searchParams, updateSearchParams};
};

export default useReleaseNotesSearchParams;
