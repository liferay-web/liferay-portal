/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayIcon from '@clayui/icon';
import {
	ChangeEvent,
	KeyboardEvent,
	ReactNode,
	useEffect,
	useId,
	useMemo,
	useRef,
	useState,
} from 'react';
import i18n from '~/utils/I18n';

import Input from '~/components/Input/Input';

import './ReleaseSelect.scss';

export type ReleaseSelectGroup = {
	items: ReleaseSelectItem[];
	name: string;
};

export type ReleaseSelectItem = {
	badge?: string;
	hint?: string;
	key: string;
	name: string;
};

type ReleaseSelectOption = ReleaseSelectItem & {
	index: number;
};

type ReleaseSelectProps = {
	disabled?: boolean;
	getAliases?: (name: string) => string[];
	groups: ReleaseSelectGroup[];
	icon?: ReactNode;
	id: string;
	label: string;
	noneLabel?: string;
	onChange: (value: string) => void;
	placeholder: string;
	searchPlaceholder: string;
	value: string;
};

const normalize = (text: string) => text.toLowerCase().replace(/\s+/g, '');

const ReleaseSelect = ({
	disabled = false,
	getAliases,
	groups,
	icon,
	id,
	label,
	noneLabel,
	onChange,
	placeholder,
	searchPlaceholder,
	value,
}: ReleaseSelectProps) => {
	const listId = useId();

	const listRef = useRef<HTMLUListElement>(null);
	const searchRef = useRef<HTMLInputElement>(null);
	const triggerRef = useRef<HTMLButtonElement>(null);
	const wrapperRef = useRef<HTMLDivElement>(null);

	const [active, setActive] = useState(false);
	const [activeIndex, setActiveIndex] = useState(0);
	const [query, setQuery] = useState('');

	const selectedItem = useMemo(
		() =>
			groups
				.flatMap((group) => group.items)
				.find((item) => item.key === value),
		[groups, value]
	);

	const filteredGroups = useMemo(() => {
		const normalizedQuery = normalize(query);

		if (!normalizedQuery) {
			return groups;
		}

		return groups
			.map((group) => ({
				...group,
				items: group.items.filter((item) =>
					[item.name, group.name, ...(getAliases?.(item.name) ?? [])]
						.map(normalize)
						.join('|')
						.includes(normalizedQuery)
				),
			}))
			.filter((group) => group.items.length);
	}, [getAliases, groups, query]);

	const showNone = !!noneLabel && !query;

	const {groupOptions, options} = useMemo(() => {
		let index = showNone ? 1 : 0;

		const groupOptions = filteredGroups.map((group) => ({
			name: group.name,
			options: group.items.map<ReleaseSelectOption>((item) => ({
				...item,
				index: index++,
			})),
		}));

		const options: ReleaseSelectOption[] = [
			...(showNone ? [{index: 0, key: '', name: noneLabel!}] : []),
			...groupOptions.flatMap((group) => group.options),
		];

		return {groupOptions, options};
	}, [filteredGroups, noneLabel, showNone]);

	const isDisabled = disabled || !groups.some((group) => group.items.length);

	useEffect(() => {
		if (!active) {
			return;
		}

		searchRef.current?.focus();

		const handleMouseDown = (event: MouseEvent) => {
			if (!wrapperRef.current?.contains(event.target as Node)) {
				setActive(false);
				setQuery('');
			}
		};

		document.addEventListener('mousedown', handleMouseDown);

		return () => document.removeEventListener('mousedown', handleMouseDown);
	}, [active]);

	useEffect(() => {
		const list = listRef.current;

		const activeElement = list?.querySelector<HTMLElement>(
			'[data-active="true"]'
		);

		if (!active || !list || !activeElement) {
			return;
		}

		if (activeElement.offsetTop < list.scrollTop) {
			list.scrollTop = activeElement.offsetTop;
		}
		else if (
			activeElement.offsetTop + activeElement.offsetHeight >
			list.scrollTop + list.clientHeight
		) {
			list.scrollTop =
				activeElement.offsetTop +
				activeElement.offsetHeight -
				list.clientHeight;
		}
	}, [active, activeIndex, options]);

	const close = () => {
		setActive(false);
		setQuery('');
	};

	const open = () => {
		setActiveIndex(
			Math.max(
				options.findIndex((option) => option.key === value),
				0
			)
		);
		setActive(true);
	};

	const select = (key: string) => {
		onChange(key);

		close();

		triggerRef.current?.focus();
	};

	const handleKeyDown = (event: KeyboardEvent<HTMLInputElement>) => {
		if (event.key === 'ArrowDown') {
			event.preventDefault();

			setActiveIndex((index) => Math.min(index + 1, options.length - 1));
		}
		else if (event.key === 'ArrowUp') {
			event.preventDefault();

			setActiveIndex((index) => Math.max(index - 1, 0));
		}
		else if (event.key === 'Home') {
			event.preventDefault();

			setActiveIndex(0);
		}
		else if (event.key === 'End') {
			event.preventDefault();

			setActiveIndex(options.length - 1);
		}
		else if (event.key === 'Enter') {
			event.preventDefault();

			if (options[activeIndex]) {
				select(options[activeIndex].key);
			}
		}
		else if (event.key === 'Escape') {
			event.stopPropagation();

			close();

			triggerRef.current?.focus();
		}
		else if (event.key === 'Tab') {
			close();
		}
	};

	const renderOption = (option: ReleaseSelectOption) => (
		<li
			aria-selected={option.key === value}
			className="release-select-option"
			data-active={option.index === activeIndex}
			id={`${listId}-${option.index}`}
			key={option.key}
			onClick={() => select(option.key)}
			onMouseMove={() => setActiveIndex(option.index)}
			role="option"
		>
			<span className="align-items-center c-gap-2 d-flex">
				{option.name}

				{option.badge && (
					<span className="release-select-badge">{option.badge}</span>
				)}
			</span>

			{option.hint && (
				<span className="release-select-hint">{option.hint}</span>
			)}
		</li>
	);

	return (
		<div
			className={`d-flex flex-column form-group m-0 p-3 position-relative release-select${
				active ? ' is-open' : ''
			}`}
			ref={wrapperRef}
		>
			<label
				className="font-weight-bold m-0 text-3 text-uppercase"
				htmlFor={id}
			>
				{i18n.translate(label)}
			</label>

			<button
				aria-controls={active ? listId : undefined}
				aria-expanded={active}
				aria-haspopup="listbox"
				className="align-items-center c-gap-2 d-flex release-select-trigger"
				disabled={isDisabled}
				id={id}
				onClick={() => (active ? close() : open())}
				onKeyDown={(event) => {
					if (event.key === 'ArrowDown' && !active) {
						event.preventDefault();

						open();
					}
				}}
				ref={triggerRef}
				type="button"
			>
				{icon}

				<span
					className={`release-select-value${
						selectedItem ? '' : ' is-placeholder'
					}`}
				>
					{selectedItem
						? selectedItem.name
						: i18n.translate(placeholder)}
				</span>

				<ClayIcon
					className="release-select-caret"
					symbol={active ? 'caret-top' : 'caret-bottom'}
				/>
			</button>

			{active && (
				<div className="release-select-menu">
					<Input
						aria-activedescendant={`${listId}-${activeIndex}`}
						aria-controls={listId}
						aria-label={searchPlaceholder}
						autoComplete="off"
						onChange={(event: ChangeEvent<HTMLInputElement>) => {
							setActiveIndex(0);
							setQuery(event.target.value);
						}}
						onKeyDown={handleKeyDown}
						placeholder={searchPlaceholder}
						ref={searchRef}
						type="text"
						value={query}
					/>

					<ul
						className="list-unstyled m-0 release-select-list"
						id={listId}
						ref={listRef}
						role="listbox"
					>
						{showNone && renderOption(options[0])}

						{showNone && !!groupOptions.length && (
							<li
								className="release-select-separator"
								role="separator"
							/>
						)}

						{groupOptions.map((group, index) => (
							<li
								key={group.name || index}
								role="presentation"
							>
								{index > 0 && (
									<div
										className="release-select-separator"
										role="separator"
									/>
								)}

								{group.name && (
									<div className="release-select-group-name">
										{group.name}
									</div>
								)}

								<ul className="list-unstyled m-0" role="group">
									{group.options.map(renderOption)}
								</ul>
							</li>
						))}

						{!options.length && (
							<li className="release-select-empty" role="presentation">
								{i18n.translate('no-results-found')}
							</li>
						)}
					</ul>
				</div>
			)}
		</div>
	);
};

export default ReleaseSelect;
