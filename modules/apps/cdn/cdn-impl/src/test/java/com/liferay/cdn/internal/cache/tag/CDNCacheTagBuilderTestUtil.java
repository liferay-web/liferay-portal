/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.cache.tag;

import com.liferay.blogs.model.BlogsEntry;
import com.liferay.cdn.info.item.provider.InfoItemCDNCacheTagProvider;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.info.search.InfoSearchClassMapperRegistry;
import com.liferay.journal.model.JournalArticle;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.util.HashMapBuilder;

import java.util.Map;

import org.mockito.Mockito;

/**
 * @author Gianmarco Brunialti Masera
 */
public class CDNCacheTagBuilderTestUtil {

	public static CDNCacheTagBuilder create(String namespace) {
		return new CDNCacheTagBuilder(
			mockInfoItemServiceRegistry(), mockInfoSearchClassMapperRegistry(),
			namespace);
	}

	public static InfoItemServiceRegistry mockInfoItemServiceRegistry() {
		InfoItemServiceRegistry infoItemServiceRegistry = Mockito.mock(
			InfoItemServiceRegistry.class);

		Mockito.when(
			infoItemServiceRegistry.getFirstInfoItemService(
				Mockito.eq(InfoItemCDNCacheTagProvider.class),
				Mockito.anyString())
		).thenAnswer(
			invocation -> {
				String cacheTagPrefix = _getCacheTagPrefix(
					invocation.getArgument(1));

				if (cacheTagPrefix == null) {
					return null;
				}

				return (InfoItemCDNCacheTagProvider<?>)() -> cacheTagPrefix;
			}
		);

		return infoItemServiceRegistry;
	}

	public static InfoSearchClassMapperRegistry
		mockInfoSearchClassMapperRegistry() {

		InfoSearchClassMapperRegistry infoSearchClassMapperRegistry =
			Mockito.mock(InfoSearchClassMapperRegistry.class);

		Mockito.when(
			infoSearchClassMapperRegistry.getClassName(Mockito.anyString())
		).thenAnswer(
			invocation -> {
				String className = invocation.getArgument(0);

				if (className.equals(DLFileEntry.class.getName())) {
					return FileEntry.class.getName();
				}

				return className;
			}
		);

		return infoSearchClassMapperRegistry;
	}

	private static String _getCacheTagPrefix(String className) {
		if (className.startsWith(
				ObjectDefinitionConstants.
					CLASS_NAME_PREFIX_CUSTOM_OBJECT_DEFINITION)) {

			return "object-entry";
		}

		return _cacheTagPrefixes.get(className);
	}

	private static final Map<String, String> _cacheTagPrefixes =
		HashMapBuilder.put(
			BlogsEntry.class.getName(), "blogs-entry"
		).put(
			FileEntry.class.getName(), "file-entry"
		).put(
			JournalArticle.class.getName(), "journal-article"
		).put(
			Layout.class.getName(), "layout"
		).build();

}