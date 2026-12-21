/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayIcon from '@clayui/icon';
import {useMemo} from 'react';
import {Highlight, HighlightsResponse} from '~/services/rest/releaseNotes';
import i18n from '~/utils/I18n';
import {getFormattedDate} from '~/utils/getFormattedDate';
import toggleArrayItem from '~/utils/toggleArrayItem';

import useHighlights from '../../../../hooks/useHighlights';
import useReleaseNotesSearchParams from '../../../../hooks/useReleaseNotesSearchParams';
import EmptyState from '../EmptyState/EmptyState';
import Facet from '../Facet/Facet';
import Pagination, {PAGE_SIZES} from '../Pagination/Pagination';
import SearchFacet from '../SearchFacet/SearchFacet';
import TabHeader from '../TabHeader/TabHeader';
import TabResults from '../TabResults/TabResults';

import Checkbox from '~/components/Checkbox/Checkbox';
import {useReleaseNotesContext} from '~/components/ReleaseNotes/ReleaseNotesOutlet';

import './Highlights.scss';

type HighlightType =
	| 'importantChanges'
	| 'keyHighlights'
	| 'knownIssues'
	| 'security';

const HIGHLIGHTS: {label: string; value: HighlightType}[] = [
	{label: 'key-highlights', value: 'keyHighlights'},
	{label: 'important-changes', value: 'importantChanges'},
	{label: 'known-issues', value: 'knownIssues'},
	{label: 'security', value: 'security'},
];

const QUARTERLY_RELEASE_HIGHLIGHTS_URL =
	'/release-notes/liferay-dxp/highlights';

const QUARTERLY_RELEASE_KEY_PATTERN = /^7413-(\d{4}\.q\d)\.\d+$/;

function getQuarterlyReleaseHighlightsURL(releaseKey: string) {
	const matcher = releaseKey.match(QUARTERLY_RELEASE_KEY_PATTERN);

	if (!matcher) {
		return QUARTERLY_RELEASE_HIGHLIGHTS_URL;
	}

	return `${QUARTERLY_RELEASE_HIGHLIGHTS_URL}?r=${matcher[1]}`;
}

const Highlights = () => {
	const {from, to} = useReleaseNotesContext();
	const {searchParams, updateSearchParams} = useReleaseNotesSearchParams();

	const dateAscending = searchParams.get('highlightsOrder') === 'asc';
	const keywords = searchParams.get('highlightsKeywords') ?? '';
	const page = Number(searchParams.get('highlightsPage')) || 1;
	const pageSize =
		PAGE_SIZES.find(
			(pageSize) =>
				pageSize === Number(searchParams.get('highlightsPageSize'))
		) ?? PAGE_SIZES[0];

	const selectedHighlights = useMemo<HighlightType[]>(() => {
		const highlightTypes = searchParams.getAll('highlightsType');

		return HIGHLIGHTS.map(({value}) => value).filter((value) =>
			highlightTypes.includes(value)
		);
	}, [searchParams]);

	const {error, highlights, loading} = useHighlights({
		from: from.key,
		to: to.key,
	});

	const updateSelectedHighlights = (highlightTypes: HighlightType[]) =>
		updateSearchParams({
			highlightsPage: '',
			highlightsType: highlightTypes,
		});

	const filteredHighlights = useMemo<Highlight[]>(() => {
		const normalizedKeywords = keywords.trim().toLowerCase();

		const items = (highlights?.items ?? [])
			.filter(
				(item) =>
					!selectedHighlights.length ||
					selectedHighlights.some(
						(selectedHighlight) => item[selectedHighlight]
					)
			)
			.filter(
				(item) =>
					!normalizedKeywords ||
					[
						item.title,
						...HIGHLIGHTS.map(({value}) =>
							(item[value] ?? '').replace(/<[^>]*>/g, ' ')
						),
					]
						.join(' ')
						.toLowerCase()
						.includes(normalizedKeywords)
			);

		return [...items].sort((a, b) => {
			const order = (a.releaseDate ?? '').localeCompare(
				b.releaseDate ?? ''
			);

			return dateAscending ? order : -order;
		});
	}, [dateAscending, highlights, keywords, selectedHighlights]);

	const pageHighlights = filteredHighlights.slice(
		(page - 1) * pageSize,
		page * pageSize
	);

	const quarterlyOnly =
		!!highlights?.hasQuarterlyReleases && !highlights.items.length;

	const visibleHighlightTypes = selectedHighlights.length
		? HIGHLIGHTS.filter(({value}) => selectedHighlights.includes(value))
		: HIGHLIGHTS;

	const renderHighlight = (highlight: Highlight) => {
		const sections = visibleHighlightTypes.filter(
			({value}) => highlight[value]
		);

		return (
			<tr className="highlights-item" key={highlight.releaseKey}>
				<td className="highlights-date text-nowrap">
					{getFormattedDate(
						highlight.releaseDate
							? `${highlight.releaseDate}T00:00:00`
							: undefined,
						'monthSDayNYearN'
					)}
				</td>

				<td>
					<div className="c-gap-3 d-flex flex-column">
						<h3 className="font-weight-bold highlights-title m-0 text-6">
							{highlight.title}
						</h3>

						{sections.length ? (
							sections.map(({label, value}) => (
								<div className="highlights-section" key={value}>
									<h4 className="font-weight-semi-bold highlights-section-title m-0 mb-1 text-4">
										{i18n.translate(label)}
									</h4>

									<div
										className="highlights-section-body text-3"
										dangerouslySetInnerHTML={{
											__html: highlight[value] as string,
										}}
									/>
								</div>
							))
						) : (
							<p className="font-italic highlights-none m-0 text-3">
								{i18n.translate('no-highlights-for-this-release')}
							</p>
						)}
					</div>
				</td>
			</tr>
		);
	};

	const renderResults = (highlights: HighlightsResponse) => (
		<>
			{highlights.hasQuarterlyReleases && (
				<div className="alert alert-info">
					{i18n.translate(
						'highlights-for-quarterly-releases-are-on-their-own-page'
					)}{' '}
					<a href={getQuarterlyReleaseHighlightsURL(to.key)}>
						{i18n.translate('view-quarterly-release-highlights')}
					</a>
				</div>
			)}

			{!!filteredHighlights.length && (
				<>
					<table className="highlights-table release-notes-table">
						<thead>
							<tr>
								<th className="highlights-date">
									<button
										className="align-items-center btn-unstyled c-gap-1 d-inline-flex highlights-sort p-0"
										onClick={() =>
											updateSearchParams({
												highlightsOrder: dateAscending
													? ''
													: 'asc',
												highlightsPage: '',
											})
										}
										type="button"
									>
										{i18n.translate('date')}

										<ClayIcon symbol="order-arrow" />
									</button>
								</th>

								<th>{i18n.translate('release')}</th>
							</tr>
						</thead>

						<tbody>{pageHighlights.map(renderHighlight)}</tbody>
					</table>

					<Pagination
						active={page}
						onActiveChange={(value: number) =>
							updateSearchParams({highlightsPage: String(value)})
						}
						onPageSizeChange={(value: number) =>
							updateSearchParams({
								highlightsPage: '',
								highlightsPageSize: String(value),
							})
						}
						pageSize={pageSize}
						totalItems={filteredHighlights.length}
					/>
				</>
			)}

			{!filteredHighlights.length &&
				(!highlights.hasQuarterlyReleases ||
					!!selectedHighlights.length ||
					!!keywords.trim()) && (
					<EmptyState
						description="try-modifying-your-criteria"
						title="no-results-found-to-match-your-selection"
					/>
				)}
		</>
	);

	return (
		<div className="align-items-start d-flex highlights release-notes-tab">
			<div className="release-notes-tab-main">
				<TabHeader
					description="the-following-information-summarizes-the-important-changes-known-issues-and-security-details-in-each-release"
					title="highlights"
				/>

				<TabResults data={highlights} error={error} loading={loading}>
					{renderResults}
				</TabResults>
			</div>

			{!quarterlyOnly && (
				<div className="c-gap-4 d-flex flex-column release-notes-tab-facets">
					<SearchFacet
						id="highlightsSearch"
						onChange={(value) =>
							updateSearchParams(
								{highlightsKeywords: value, highlightsPage: ''},
								{replace: true}
							)
						}
						value={keywords}
					/>

					<Facet
						clearDisabled={!selectedHighlights.length}
						collapsible
						id="highlightsTypes"
						onClear={() => updateSelectedHighlights([])}
						onSelectAll={() =>
							updateSelectedHighlights(
								HIGHLIGHTS.map(({value}) => value)
							)
						}
						selectAllDisabled={
							selectedHighlights.length === HIGHLIGHTS.length
						}
						title="type"
					>
						{HIGHLIGHTS.map(({label, value}) => (
							<Checkbox
								checked={selectedHighlights.includes(value)}
								key={value}
								label={i18n.translate(label)}
								onChange={() =>
									updateSelectedHighlights(
										toggleArrayItem(
											selectedHighlights,
											value
										)
									)
								}
							/>
						))}
					</Facet>
				</div>
			)}
		</div>
	);
};

export default Highlights;
