/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayButton from '@clayui/button';
import {ClayCheckbox} from '@clayui/form';
import ClayModal, {useModal} from '@clayui/modal';
import {useState} from 'react';
import {useDownloadAgreements} from '~/pages/Downloads/DownloadAgreementsContext';
import {AgreementType} from '~/services/rest/downloads';
import i18n from '~/utils/I18n';

type AgreementModalProps = {
	agreementType: AgreementType;
	downloadTitle: string;
	fileName: string;
	observer: ReturnType<typeof useModal>['observer'];
	onAccept: () => Promise<void>;
	onOpenChange: (open: boolean) => void;
};

const AgreementModal = ({
	agreementType,
	downloadTitle,
	fileName,
	observer,
	onAccept,
	onOpenChange,
}: AgreementModalProps) => {
	const {agreements} = useDownloadAgreements();
	const [accepted, setAccepted] = useState(false);
	const [submitting, setSubmitting] = useState(false);

	const url = agreements?.[agreementType]?.url;

	const handleAccept = async () => {
		setSubmitting(true);

		try {
			await onAccept();
		}
		catch (error) {
			console.error('Error accepting agreement:', error);
		}

		setSubmitting(false);
	};

	return (
		<ClayModal observer={observer} size="lg">
			<ClayModal.Header closeButtonAriaLabel={i18n.translate('cancel')}>
				{`${i18n.translate('download')} ${downloadTitle}`}
			</ClayModal.Header>

			<ClayModal.Body>
				<p className="font-weight-semi-bold">{fileName}</p>

				<p className="text-secondary">
					{i18n.translate(
						'before-downloading-you-must-agree-to-the-following-terms-and-conditions'
					)}
				</p>

				<h3>{i18n.translate('terms-and-conditions')}</h3>

				{url ? (
					<iframe
						className="border downloads-agreement-content w-100"
						onLoad={({currentTarget: iframe}) => {
							const document = iframe.contentDocument;

							if (!document) {
								return;
							}

							document.body.style.fontFamily =
								getComputedStyle(iframe).fontFamily;

							iframe.style.height = '0';

							iframe.style.height = `${document.documentElement.scrollHeight}px`;
						}}
						sandbox="allow-popups allow-popups-to-escape-sandbox allow-same-origin"
						src={url}
						title={i18n.translate('terms-and-conditions')}
					/>
				) : (
					<div className="alert alert-warning">
						{i18n.translate('an-unexpected-error-occurred')}
					</div>
				)}

				<div className="mt-3">
					<ClayCheckbox
						checked={accepted}
						disabled={!url}
						label={i18n.translate('i-accept')}
						onChange={() => setAccepted(!accepted)}
					/>
				</div>
			</ClayModal.Body>

			<ClayModal.Footer
				last={
					<ClayButton.Group spaced>
						<ClayButton
							displayType="secondary"
							onClick={() => onOpenChange(false)}
						>
							{i18n.translate('cancel')}
						</ClayButton>

						<ClayButton
							disabled={!accepted || submitting}
							onClick={handleAccept}
						>
							{i18n.translate('download')}
						</ClayButton>
					</ClayButton.Group>
				}
			/>
		</ClayModal>
	);
};

export default AgreementModal;
