<%--
/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */
--%>

<%@ include file="/init.jsp" %>

<div id="<portlet:namespace />cdnPurge">
	<p class="c-mb-4 text-secondary">
		<liferay-ui:message key="cdn-instance-purge-description" />
	</p>

	<clay:sheet-section>
		<h3 class="sheet-subtitle"><liferay-ui:message key="cache-tags" /></h3>

		<aui:input helpMessage="cdn-purge-cache-tags-help" label="cache-tags" name="cacheTags" type="textarea" />

		<clay:button
			data='<%=
				HashMapBuilder.put(
					"cmd", "cacheTags"
				).build()
			%>'
			displayType="secondary"
			label="purge-cache-tags"
			type="submit"
		/>
	</clay:sheet-section>

	<clay:sheet-section>
		<h3 class="sheet-subtitle"><liferay-ui:message key="everything" /></h3>

		<clay:button
			data='<%=
				HashMapBuilder.put(
					"cmd", "all"
				).build()
			%>'
			displayType="secondary"
			label="purge-all"
			type="submit"
		/>
	</clay:sheet-section>
</div>

<%@ include file="/configuration/cmd.jspf" %>