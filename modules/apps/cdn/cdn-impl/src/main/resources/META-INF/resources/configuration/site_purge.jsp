<%--
/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */
--%>

<%@ include file="/init.jsp" %>

<div id="<portlet:namespace />cdnPurge">
	<liferay-ui:error exception="<%= NoSuchLayoutException.class %>" message="the-page-could-not-be-found" />

	<p class="c-mb-4 text-secondary">
		<liferay-ui:message key="cdn-site-purge-description" />
	</p>

	<clay:sheet-section>
		<h3 class="sheet-subtitle"><liferay-ui:message key="page" /></h3>

		<aui:input helpMessage="cdn-purge-friendly-url-help" label="friendly-url" name="friendlyURL" />

		<clay:button
			data='<%=
				HashMapBuilder.put(
					"cmd", "layout"
				).build()
			%>'
			displayType="secondary"
			label="purge-page"
			type="submit"
		/>
	</clay:sheet-section>

	<clay:sheet-section>
		<h3 class="sheet-subtitle"><liferay-ui:message key="site" /></h3>

		<clay:button
			data='<%=
				HashMapBuilder.put(
					"cmd", "group"
				).build()
			%>'
			displayType="secondary"
			label="purge-site"
			type="submit"
		/>
	</clay:sheet-section>
</div>

<%@ include file="/configuration/cmd.jspf" %>