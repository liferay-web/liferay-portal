/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayAutocomplete from '@clayui/autocomplete';
import ClayIcon from '@clayui/icon';
import {
	KeyboardEvent,
	ReactNode,
	useEffect,
	useMemo,
	useState,
} from 'react';
import i18n from '~/utils/I18n';

import Input from '~/components/Input/Input';

import './Autocomplete.scss';

export type AutocompleteGroup = {
	items: AutocompleteItem[];
	name: string;
};

export type AutocompleteItem = {
	key: string;
	name: string;
};

type AutocompleteOption = AutocompleteItem & {
	groupName: string;
	searchText: string;
};

type AutocompleteProps = {
	disabled?: boolean;
	getAliases?: (name: string) => string[];
	groups: AutocompleteGroup[];
	icon?: ReactNode;
	id: string;
	label: string;
	onChange: (value: string) => void;
	placeholder: string;
	value: string;
};

const normalize = (text: string) => text.toLowerCase().replace(/\s+/g, '');

const Autocomplete = ({
	disabled = false,
	getAliases,
	groups,
	icon,
	id,
	label,
	onChange,
	placeholder,
	value,
}: AutocompleteProps) => {
	const options = useMemo<AutocompleteOption[]>(
		() =>
			groups.flatMap((group) =>
				group.items.map((item) => ({
					groupName: group.name,
					key: item.key,
					name: item.name,
					searchText: [
						item.name,
						group.name,
						...(getAliases?.(item.name) ?? []),
					]
						.map(normalize)
						.join('|'),
				}))
			),
		[getAliases, groups]
	);

	const selectedOption = options.find((option) => option.key === value);

	const [active, setActive] = useState(false);
	const [inputValue, setInputValue] = useState(selectedOption?.name ?? '');

	useEffect(() => {
		if (!active) {
			setInputValue(selectedOption?.name ?? '');
		}
	}, [active, selectedOption]);

	const filteredOptions = useMemo(() => {
		if (!inputValue || inputValue === selectedOption?.name) {
			return options;
		}

		const query = normalize(inputValue);

		return options.filter((option) => option.searchText.includes(query));
	}, [inputValue, options, selectedOption]);

	if (!options.length) {
		return (
			<div className="autocomplete d-flex flex-column form-group m-0 p-3 position-relative">
				<label
					className="font-weight-bold m-0 text-3 text-uppercase"
					htmlFor={id}
				>
					{i18n.translate(label)}
				</label>

				<div className="align-items-center autocomplete-control c-gap-2 d-flex position-relative">
					{icon}

					<Input
						className="form-control"
						disabled
						id={id}
						placeholder={i18n.translate(placeholder)}
						type="text"
					/>

					<ClayIcon
						className="autocomplete-caret"
						symbol="caret-bottom"
					/>
				</div>
			</div>
		);
	}

	return (
		<div className="autocomplete d-flex flex-column form-group m-0 p-3 position-relative">
			<label
				className="font-weight-bold m-0 text-3 text-uppercase"
				htmlFor={id}
			>
				{i18n.translate(label)}
			</label>

			<div className="align-items-center autocomplete-control c-gap-2 d-flex position-relative">
				{icon}

				<ClayAutocomplete
					active={active}
					allowsCustomValue
					disabled={disabled}
					filterKey="name"
					id={id}
					items={filteredOptions}
					menuTrigger="focus"
					messages={{
						loading: i18n.translate('loading'),
						notFound: i18n.translate('no-results-found'),
					}}
					onActiveChange={setActive}
					onChange={(text: string) => {
						setInputValue(text);

						if (!text) {
							onChange('');
						}
					}}
					onItemsChange={() => {}}
					onKeyDown={(event: KeyboardEvent<HTMLInputElement>) => {
						if (
							event.key === 'Enter' &&
							active &&
							filteredOptions.length &&
							inputValue !== (selectedOption?.name ?? '') &&
							!event.currentTarget.getAttribute(
								'aria-activedescendant'
							)
						) {
							event.preventDefault();

							onChange(filteredOptions[0].key);
						}
					}}
					placeholder={i18n.translate(placeholder)}
					selectedKeys={value ? [value] : []}
					value={inputValue}
				>
					{(option: AutocompleteOption) => (
						<ClayAutocomplete.Item
							key={option.key}
							onClick={() => onChange(option.key)}
							textValue={option.name}
						>
							<span className="c-gap-3 d-flex justify-content-between">
								<span>{option.name}</span>

								{groups.length > 1 && (
									<span className="text-2 text-nowrap text-secondary">
										{option.groupName}
									</span>
								)}
							</span>
						</ClayAutocomplete.Item>
					)}
				</ClayAutocomplete>

				<ClayIcon
					className="autocomplete-caret"
					symbol="caret-bottom"
				/>
			</div>
		</div>
	);
};

export default Autocomplete;
