/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayIcon from '@clayui/icon';
import updateLightGroup from '~/assets/downloads/update-light-group.svg';
import updateLightMaskGroup from '~/assets/downloads/update-light-mask-group.svg';
import i18n from '~/utils/I18n';

const DXP_RELEASE_NOTES_URL = '/release-notes/liferay-dxp/highlights';

const DownloadsReleaseNotesCard = () => (
	<aside className="d-flex downloads-release-notes-card flex-column">
		<span className="downloads-release-notes-card-icon position-relative">
			<img
				alt=""
				className="downloads-release-notes-card-icon-mask-group position-absolute"
				src={updateLightMaskGroup}
			/>

			<img
				alt=""
				className="downloads-release-notes-card-icon-group position-absolute"
				src={updateLightGroup}
			/>
		</span>

		<div className="d-flex downloads-release-notes-card-text flex-column">
			<h2 className="downloads-release-notes-card-title font-weight-bold m-0">
				{i18n.translate('installing-a-liferay-dxp-update')}
			</h2>

			<p className="m-0">
				{i18n.translate(
					'try-the-new-release-notes-tool-that-makes-it-easy-to-understand-patching-information-relevant-to-your-liferay-dxp-instance'
				)}
			</p>
		</div>

		<a
			className="align-items-center align-self-start c-gap-1 d-flex downloads-release-notes-card-link font-weight-semi-bold"
			href={DXP_RELEASE_NOTES_URL}
			rel="noopener noreferrer"
			target="_blank"
		>
			{i18n.translate('dxp-release-notes')}

			<ClayIcon symbol="shortcut" />
		</a>
	</aside>
);

export default DownloadsReleaseNotesCard;
