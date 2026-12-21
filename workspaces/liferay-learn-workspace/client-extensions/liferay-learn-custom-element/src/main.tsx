/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {flushSync} from 'react-dom';
import {Root, createRoot} from 'react-dom/client';
import {ClayIconSpriteContext} from '@clayui/icon';

import Routes, {RouteType} from './Routes';
import getIconSpriteMap from './utils/getIconSpriteMap';

import './index.scss';

class WebComponent extends HTMLElement {
	private root: Root | undefined;

	connectedCallback() {
		if (!this.root) {
			this.root = createRoot(this);

			// Liferay's SPA navigation adds this element to the page while the
			// page is visible. Render synchronously so that the browser never
			// paints the element empty.

			flushSync(() =>
				this.root?.render(
					<ClayIconSpriteContext.Provider value={getIconSpriteMap()}>
						<Routes
							path={this.getAttribute('path') as RouteType}
						/>
					</ClayIconSpriteContext.Provider>
				)
			);
		}
	}

	disconnectedCallback() {
		this.root?.unmount();
		this.root = undefined;
	}
}

const ELEMENT_ID = 'liferay-learn-custom-element';

if (!customElements.get(ELEMENT_ID)) {
	customElements.define(ELEMENT_ID, WebComponent);
}
