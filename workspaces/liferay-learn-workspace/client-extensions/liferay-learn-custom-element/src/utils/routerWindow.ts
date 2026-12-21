/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

// Liferay and React Router share the browser history. On back and forward,
// Liferay loads a page only when its entry has the "path" and "senna" fields,
// which React Router does not write. Pass this window to HashRouter to add them
// to every entry.

function addSennaState(state: object, url: string = window.location.href) {
	const {hash, pathname, search} = new URL(url, window.location.href);

	return {
		...state,
		path: pathname + search + hash,
		senna: true,
	};
}

const routerWindow = {
	addEventListener: window.addEventListener.bind(window),
	document,
	history: {
		go: (delta: number) => window.history.go(delta),
		pushState: (state: object, title: string, url?: string) =>
			window.history.pushState(addSennaState(state, url), title, url),
		replaceState: (state: object, title: string, url?: string) =>
			window.history.replaceState(addSennaState(state, url), title, url),
		get state() {
			return window.history.state;
		},
	},
	location: window.location,
	removeEventListener: window.removeEventListener.bind(window),
} as unknown as Window;

export default routerWindow;
