/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayButton from '@clayui/button';
import ClayIcon from '@clayui/icon';
import {useModal} from '@clayui/modal';
import {useId, useMemo, useState} from 'react';
import {
	Download,
	DownloadFile,
	recordDownload,
} from '~/services/rest/downloads';
import i18n from '~/utils/I18n';

import AgreementModal from '../AgreementModal/AgreementModal';
import {useDownloadAgreements} from '~/pages/Downloads/DownloadAgreementsContext';

type FileDownloadsProps = {
	download: Download;
};

const getDetails = (file: DownloadFile) =>
	[
		{label: i18n.translate('file-size'), value: file.size},
		{label: 'SHA-512', value: file.sha512},
		{label: 'SHA-1', value: file.sha1},
		{label: 'MD5', value: file.md5},
	].filter(({value}) => value);

const FileDownloads = ({download}: FileDownloadsProps) => {
	const {acceptAgreement, isAccepted} = useDownloadAgreements();
	const files = useMemo(
		() => download.fileGroups.flatMap((fileGroup) => fileGroup.files),
		[download.fileGroups]
	);
	const [fileId, setFileId] = useState(files[0]?.id);
	const {observer, onOpenChange, open} = useModal();
	const selectId = useId();

	const file = files.find((file) => file.id === fileId) ?? files[0];

	if (!file) {
		return null;
	}

	const {requiredAgreement} = download;

	const startDownload = () => {
		recordDownload(file.id).catch(() => {});

		window.location.assign(file.url);
	};

	const handleDownload = () => {
		if (requiredAgreement && !isAccepted(requiredAgreement)) {
			onOpenChange(true);

			return;
		}

		startDownload();
	};

	return (
		<div className="d-flex downloads-files flex-column">
			<div className="align-items-center d-flex downloads-file-actions flex-wrap">
				{files.length > 1 && (
					<div className="downloads-file-select position-relative">
						<select
							aria-label={i18n.translate('select-file')}
							className="form-control"
							id={selectId}
							onChange={(event) =>
								setFileId(Number(event.target.value))
							}
							value={file.id}
						>
							{download.fileGroups.map((fileGroup, index) =>
								fileGroup.name ? (
									<optgroup
										key={index}
										label={fileGroup.name}
									>
										{fileGroup.files.map((groupFile) => (
											<option
												key={groupFile.id}
												value={groupFile.id}
											>
												{groupFile.name}
											</option>
										))}
									</optgroup>
								) : (
									fileGroup.files.map((groupFile) => (
										<option
											key={groupFile.id}
											value={groupFile.id}
										>
											{groupFile.name}
										</option>
									))
								)
							)}
						</select>

						<ClayIcon
							className="downloads-file-select-caret"
							symbol="caret-bottom"
						/>
					</div>
				)}

				<ClayButton
					className="downloads-file-button font-weight-semi-bold"
					onClick={handleDownload}
				>
					{i18n.translate('download')}
				</ClayButton>
			</div>

			<div className="d-flex downloads-file-details flex-wrap">
				{files.length === 1 && (
					<span className="font-weight-semi-bold text-break">
						{file.name}
					</span>
				)}

				{getDetails(file).map(({label, value}) => (
					<span className="text-break" key={label}>
						<span className="font-weight-semi-bold">{label}</span>

						{`: ${value}`}
					</span>
				))}

				{file.otherDetails && (
					<span className="text-break">{file.otherDetails}</span>
				)}
			</div>

			{open && requiredAgreement && (
				<AgreementModal
					agreementType={requiredAgreement}
					downloadTitle={download.title}
					fileName={file.name}
					observer={observer}
					onAccept={async () => {
						await acceptAgreement(requiredAgreement);

						onOpenChange(false);

						startDownload();
					}}
					onOpenChange={onOpenChange}
				/>
			)}
		</div>
	);
};

export default FileDownloads;
