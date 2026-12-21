/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {ReactNode} from 'react';
import {SVWaves} from '~/assets/SVWaves';
import uploadDownloadIcon from '~/assets/downloads/upload-download.svg';
import i18n from '~/utils/I18n';

type DownloadsHeroProps = {
	children?: ReactNode;
	title: string;
};

const DownloadsHero = ({children, title}: DownloadsHeroProps) => (
	<div className="downloads-hero overflow-hidden position-relative">
		<div className="container-fluid container-fluid-max-xl d-flex downloads-hero-content flex-column">
			<div className="align-items-center c-gap-3 d-flex">
				<span className="downloads-hero-icon flex-shrink-0">
					<img
						alt=""
						height="36"
						src={uploadDownloadIcon}
						width="36"
					/>
				</span>

				<h1 className="downloads-hero-title font-weight-bold m-0 text-white">
					{i18n.translate(title)}
				</h1>
			</div>

			{children}
		</div>

		<SVWaves
			aria-hidden="true"
			className="downloads-hero-waves"
			height="398"
			width="398"
		/>
	</div>
);

export default DownloadsHero;
