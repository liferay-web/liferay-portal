/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {ClayPaginationBarWithBasicItems} from '@clayui/pagination-bar';
import {useMemo} from 'react';
import {useSearchParams} from 'react-router-dom';
import useDownloadsRequest from '~/hooks/useDownloadsRequest';
import {getDownloadProducts, getDownloads} from '~/services/rest/downloads';
import i18n from '~/utils/I18n';
import {
	paginationDeltas,
	paginationLabels,
} from '~/utils/constants/paginationOptions';

import Loading from '~/components/Loading/Loading';
import DownloadEntry from '../components/DownloadEntry/DownloadEntry';
import DownloadsErrorAlert from '../components/DownloadsErrorAlert/DownloadsErrorAlert';
import DownloadsFilter from '../components/DownloadsFilter/DownloadsFilter';
import DownloadsHero from '../components/DownloadsHero/DownloadsHero';
import DownloadsReleaseNotesCard from '../components/DownloadsReleaseNotesCard/DownloadsReleaseNotesCard';

const DownloadsList = () => {
	const [searchParams, setSearchParams] = useSearchParams();

	const page = Number(searchParams.get('page')) || 1;
	const pageSize =
		paginationDeltas.find(
			({label}) => label === Number(searchParams.get('pageSize'))
		)?.label ?? paginationDeltas[0].label;

	const {
		data: products,
		error: productsError,
		loading: productsLoading,
	} = useDownloadsRequest(getDownloadProducts);

	const product = products?.find(
		(product) => product.key === searchParams.get('product')
	);

	const fileType = product?.fileTypes.find(
		(fileType) => fileType.key === searchParams.get('fileType')
	);

	const downloadsRequest = useMemo(() => {
		if (!product || !fileType) {
			return null;
		}

		return () =>
			getDownloads({
				fileType: fileType.key,
				page,
				pageSize,
				product: product.key,
			});
	}, [fileType, page, pageSize, product]);

	const {
		data: downloads,
		error,
		loading,
	} = useDownloadsRequest(downloadsRequest);

	const updateSearchParams = (params: {[key: string]: string}) => {
		const urlSearchParams = new URLSearchParams(searchParams);

		Object.entries(params).forEach(([key, value]) => {
			if (value) {
				urlSearchParams.set(key, value);
			}
			else {
				urlSearchParams.delete(key);
			}
		});

		setSearchParams(urlSearchParams);
	};

	const renderResults = () => {
		if (error) {
			return <DownloadsErrorAlert error={error} />;
		}

		if (loading) {
			return <Loading />;
		}

		if (!downloads) {
			return (
				<p className="downloads-empty text-secondary">
					{i18n.translate(
						'select-a-product-and-a-file-type-to-see-the-available-downloads'
					)}
				</p>
			);
		}

		if (!downloads.items.length) {
			return (
				<p className="downloads-empty text-secondary">
					{i18n.translate('no-downloads-were-found')}
				</p>
			);
		}

		return (
			<>
				<div
					aria-hidden="true"
					className="d-flex downloads-entries-header font-weight-semi-bold"
				>
					<span className="downloads-entry-date">
						{i18n.translate('released')}
					</span>

					<span>{i18n.translate('name')}</span>
				</div>

				<ul className="downloads-entries m-0 p-0">
					{downloads.items.map((download) => (
						<DownloadEntry download={download} key={download.id} />
					))}
				</ul>

				<ClayPaginationBarWithBasicItems
					active={downloads.page}
					activeDelta={pageSize}
					deltas={paginationDeltas}
					labels={paginationLabels}
					onActiveChange={(value: number) => {
						updateSearchParams({page: String(value)});

						window.scrollTo(0, 0);
					}}
					onDeltaChange={(value: number) =>
						updateSearchParams({page: '', pageSize: String(value)})
					}
					totalItems={downloads.totalCount}
				/>
			</>
		);
	};

	return (
		<div className="downloads">
			<DownloadsHero title="downloads">
				{!productsError && (
					<DownloadsFilter
						fileTypeKey={fileType?.key ?? ''}
						onFileTypeChange={(fileTypeKey) =>
							updateSearchParams({
								fileType: fileTypeKey,
								page: '',
							})
						}
						onProductChange={(productKey) => {
							const selectedProduct = products?.find(
								(product) => product.key === productKey
							);

							updateSearchParams({
								fileType:
									selectedProduct?.fileTypes.length === 1
										? selectedProduct.fileTypes[0].key
										: '',
								page: '',
								product: productKey,
							});
						}}
						product={product}
						products={products ?? []}
					/>
				)}
			</DownloadsHero>

			<div className="container-fluid container-fluid-max-xl d-flex downloads-body pb-5">
				<div className="downloads-main">
					{productsError && (
						<DownloadsErrorAlert error={productsError} />
					)}

					{productsLoading && <Loading />}

					{products && renderResults()}
				</div>

				<DownloadsReleaseNotesCard />
			</div>
		</div>
	);
};

export default DownloadsList;
