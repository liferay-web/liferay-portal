/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayIcon from '@clayui/icon';
import {Link} from 'react-router-dom';
import {Download} from '~/services/rest/downloads';
import i18n from '~/utils/I18n';
import {getFormattedDate} from '~/utils/getFormattedDate';
import getQuarterlyLinks from '~/utils/getQuarterlyLinks';

import FileDownloads from '../FileDownloads/FileDownloads';

type DownloadEntryProps = {
	download: Download;
};

const DownloadEntry = ({download}: DownloadEntryProps) => {
	const links = [
		...download.links,
		...getQuarterlyLinks(download.releaseKey),
	];

	return (
		<li className="d-flex downloads-entry flex-column flex-md-row list-unstyled">
			<div className="downloads-entry-date flex-shrink-0">
				<span className="sr-only">{i18n.translate('released')}</span>

				{getFormattedDate(
					download.releaseDate,
					'monthSDayNYearN',
					'UTC'
				)}
			</div>

			<div className="d-flex downloads-entry-content flex-column flex-grow-1">
				<h3 className="downloads-entry-title m-0">
					<Link
						to={`/download/${encodeURIComponent(download.urlTitle)}`}
					>
						{download.title}
					</Link>
				</h3>

				{!!links.length && (
					<div className="d-flex downloads-entry-links flex-wrap">
						{links.map((link, index) => (
							<a
								className="font-weight-semi-bold"
								href={link.url}
								key={index}
								rel="noopener noreferrer"
								target="_blank"
							>
								{link.label}
							</a>
						))}
					</div>
				)}

				{download.alertMessage && (
					<div className="c-gap-2 d-flex downloads-entry-alert">
						<ClayIcon
							className="downloads-entry-alert-icon flex-shrink-0"
							symbol="info-circle"
						/>

						<div
							dangerouslySetInnerHTML={{
								__html: download.alertMessage,
							}}
						/>
					</div>
				)}

				{download.additionalNotes && (
					<div
						className="downloads-entry-notes"
						dangerouslySetInnerHTML={{
							__html: download.additionalNotes,
						}}
					/>
				)}

				<FileDownloads download={download} />
			</div>
		</li>
	);
};

export default DownloadEntry;
