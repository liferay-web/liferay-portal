/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {ClayToggle} from '@clayui/form';
import ClayIcon from '@clayui/icon';
import {ClayTooltipProvider} from '@clayui/tooltip';
import {useEffect, useMemo, useState} from 'react';
import {ModuleChange, ModuleChangesResponse} from '~/services/rest/releaseNotes';
import i18n from '~/utils/I18n';
import toggleArrayItem from '~/utils/toggleArrayItem';

import useModuleChanges from '~/hooks/useModuleChanges';
import useReleaseNotesSearchParams from '~/hooks/useReleaseNotesSearchParams';
import EmptyState from '../EmptyState/EmptyState';
import Facet from '../Facet/Facet';
import Pagination, {PAGE_SIZES} from '../Pagination/Pagination';
import SearchFacet from '../SearchFacet/SearchFacet';
import TabHeader from '../TabHeader/TabHeader';
import TabResults from '../TabResults/TabResults';

import Checkbox from '~/components/Checkbox/Checkbox';
import {useReleaseNotesContext} from '~/components/ReleaseNotes/ReleaseNotesOutlet';
import Table, {Column, Row} from '~/components/Table/Table';

import './ModuleChanges.scss';

type ModuleChangesProps = {
	owners: {label: string; value: string}[];
};

const RELEASE_DXP_API = 'release.dxp.api';

const ModuleDownloadLink = ({
	url,
	version,
}: {
	url?: string;
	version?: string;
}) => {
	if (version === RELEASE_DXP_API) {
		return (
			<ClayTooltipProvider>
				<span
					className="align-items-center c-gap-1 d-inline-flex"
					title={i18n.translate(
						'no-jar-of-this-module-matches-this-release-compile-against-release-dxp-api-instead'
					)}
				>
					{version}

					<ClayIcon symbol="info-circle" />
				</span>
			</ClayTooltipProvider>
		);
	}

	if (!version || !url) {
		return version ? <>{version}</> : <>-</>;
	}

	return (
		<a
			className="align-items-center c-gap-1 d-inline-flex"
			href={url}
			rel="noopener noreferrer"
			target="_blank"
		>
			{version}

			<ClayIcon symbol="download" />
		</a>
	);
};

const ModuleChangeStatus = ({
	fromVersion,
	toVersion,
}: {
	fromVersion?: string;
	toVersion?: string;
}) => {
	if (fromVersion === toVersion) {
		return <>-</>;
	}

	let label = 'changed';

	if (!fromVersion) {
		label = 'added';
	}
	else if (!toVersion) {
		label = 'removed';
	}

	return (
		<span className="border-0 d-inline-block label m-0 module-changes-tag px-2 py-1">
			{i18n.translate(label)}
		</span>
	);
};

const ModuleChanges = ({owners}: ModuleChangesProps) => {
	const {from, to} = useReleaseNotesContext();
	const {searchParams, updateSearchParams} = useReleaseNotesSearchParams();

	const changesOnly = searchParams.get('modulesChangesOnly') !== 'false';
	const keywordsInput = searchParams.get('modulesKeywords') ?? '';
	const page = Number(searchParams.get('modulesPage')) || 1;
	const pageSize =
		PAGE_SIZES.find(
			(pageSize) =>
				pageSize === Number(searchParams.get('modulesPageSize'))
		) ?? PAGE_SIZES[0];
	const selectedOwners = owners
		.map((owner) => owner.value)
		.filter((value) => searchParams.getAll('modulesGroup').includes(value));

	const [keywords, setKeywords] = useState(keywordsInput.trim());

	const {error, loading, moduleChanges} = useModuleChanges({
		changesOnly,
		from: from.key,
		keywords,
		owners: selectedOwners.length
			? selectedOwners
			: owners.map((owner) => owner.value),
		to: to.key,
	});

	useEffect(() => {
		const timeout = setTimeout(
			() => setKeywords(keywordsInput.trim()),
			500
		);

		return () => clearTimeout(timeout);
	}, [keywordsInput]);

	const updateSelectedOwners = (selectedOwners: string[]) =>
		updateSearchParams({modulesGroup: selectedOwners, modulesPage: ''});

	const pageItems = useMemo<ModuleChange[]>(
		() =>
			moduleChanges?.items.slice(
				(page - 1) * pageSize,
				page * pageSize
			) ?? [],
		[moduleChanges, page, pageSize]
	);

	const renderResults = (moduleChanges: ModuleChangesResponse) => {
		if (!moduleChanges.total) {
			return (
				<EmptyState
					description="try-modifying-your-criteria"
					title="no-results-found-to-match-your-selection"
				/>
			);
		}

		const columns: Column[] = [
			{
				columnKey: 'name',
				label: i18n.translate('module'),
			},
			{
				className: 'module-changes-status',
				columnKey: 'status',
				label: '',
			},
			{
				columnKey: 'group',
				label: i18n.translate('group'),
			},
			{
				className: 'module-changes-version',
				columnKey: 'fromVersion',
				label: from.name.replace(/\s+Quarterly Release/i, ''),
			},
			{
				className: 'module-changes-version',
				columnKey: 'toVersion',
				label: to.name.replace(/\s+Quarterly Release/i, ''),
			},
		];

		const rows: Row[] = pageItems.map((moduleChange) => ({
			fromVersion: (
				<ModuleDownloadLink
					url={moduleChange.fromURL}
					version={moduleChange.fromVersion}
				/>
			),
			group: moduleChange.group,
			id: `${moduleChange.group}:${moduleChange.name}`,
			name: moduleChange.name,
			status: (
				<ModuleChangeStatus
					fromVersion={moduleChange.fromVersion}
					toVersion={moduleChange.toVersion}
				/>
			),
			toVersion: (
				<ModuleDownloadLink
					url={moduleChange.toURL}
					version={moduleChange.toVersion}
				/>
			),
		}));

		return (
			<>
				<Table
					className="module-changes-table release-notes-table"
					columns={columns}
					rows={rows}
				/>

				<Pagination
					active={page}
					onActiveChange={(value: number) =>
						updateSearchParams({modulesPage: String(value)})
					}
					onPageSizeChange={(value: number) =>
						updateSearchParams({
							modulesPage: '',
							modulesPageSize: String(value),
						})
					}
					pageSize={pageSize}
					totalItems={moduleChanges.total}
				/>
			</>
		);
	};

	return (
		<div className="align-items-start d-flex module-changes release-notes-tab">
			<div className="release-notes-tab-main">
				<TabHeader
					description="reference-the-bundle-or-module-version-you-should-compile-against"
					title="module-version-changes"
				/>

				<TabResults
					data={moduleChanges}
					error={error}
					loading={loading}
					notFoundMessage="module-changes-are-not-available-for-the-selected-releases"
				>
					{renderResults}
				</TabResults>
			</div>

			<div className="c-gap-4 d-flex flex-column release-notes-tab-facets">
				<SearchFacet
					id="moduleChangesSearch"
					onChange={(value) =>
						updateSearchParams(
							{modulesKeywords: value, modulesPage: ''},
							{replace: true}
						)
					}
					value={keywordsInput}
				/>

				<section className="bg-neutral-1 module-changes-toggle-section px-3 release-notes-facet">
					<ClayToggle
						containerProps={{
							className: 'm-0 module-changes-toggle',
						}}
						label={i18n.translate('only-show-changes')}
						onToggle={(toggled) =>
							updateSearchParams({
								modulesChangesOnly: toggled ? '' : 'false',
								modulesPage: '',
							})
						}
						toggled={changesOnly}
					/>
				</section>

				<Facet
					clearDisabled={!selectedOwners.length}
					collapsible
					id="moduleChangesFilters"
					onClear={() => updateSelectedOwners([])}
					onSelectAll={() =>
						updateSelectedOwners(owners.map((owner) => owner.value))
					}
					selectAllDisabled={selectedOwners.length === owners.length}
					title="group"
				>
					{owners.map((owner) => (
						<Checkbox
							checked={selectedOwners.includes(owner.value)}
							key={owner.value}
							label={i18n.translate(owner.label)}
							onChange={() =>
								updateSelectedOwners(
									toggleArrayItem(selectedOwners, owner.value)
								)
							}
						/>
					))}
				</Facet>
			</div>
		</div>
	);
};

export default ModuleChanges;
