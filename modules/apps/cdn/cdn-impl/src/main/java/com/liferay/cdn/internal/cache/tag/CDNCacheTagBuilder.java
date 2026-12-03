/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.cache.tag;

import com.liferay.cdn.info.item.provider.InfoItemCDNCacheTagProvider;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.info.search.InfoSearchClassMapperRegistry;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.util.HashMapBuilder;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * @author Gianmarco Brunialti Masera
 */
public class CDNCacheTagBuilder {

	public CDNCacheTagBuilder(
		InfoItemServiceRegistry infoItemServiceRegistry,
		InfoSearchClassMapperRegistry infoSearchClassMapperRegistry,
		String namespace) {

		_infoItemServiceRegistry = infoItemServiceRegistry;
		_infoSearchClassMapperRegistry = infoSearchClassMapperRegistry;
		_namespace = namespace;
	}

	public void add(String className, long classPK) {
		String cacheTag = get(className, classPK);

		if (cacheTag == null) {
			return;
		}

		_cacheTags.add(cacheTag);
	}

	public void addCollection(long classNameId, long groupId) {
		_cacheTags.add(
			StringBundler.concat(
				_namespace, "collection", groupId, StringPool.DASH,
				classNameId));
	}

	public void addOverflow(long groupId) {
		_cacheTags.add(StringBundler.concat(_namespace, "overflow", groupId));
	}

	public Set<String> build() {
		return _cacheTags;
	}

	public String get(String className, long classPK) {
		String fixedPrefix = _fixedPrefixes.get(className);

		if (fixedPrefix != null) {
			return StringBundler.concat(_namespace, fixedPrefix, classPK);
		}

		InfoItemCDNCacheTagProvider<?> infoItemCDNCacheTagProvider =
			_getInfoItemCDNCacheTagProvider(className);

		if (infoItemCDNCacheTagProvider == null) {
			return null;
		}

		return infoItemCDNCacheTagProvider.get(classPK, _namespace);
	}

	public boolean hasPrefix(String className) {
		if (_fixedPrefixes.containsKey(className) ||
			(_getInfoItemCDNCacheTagProvider(className) != null)) {

			return true;
		}

		return false;
	}

	private InfoItemCDNCacheTagProvider<?> _getInfoItemCDNCacheTagProvider(
		String className) {

		return _infoItemServiceRegistry.getFirstInfoItemService(
			InfoItemCDNCacheTagProvider.class,
			_infoSearchClassMapperRegistry.getClassName(className));
	}

	private static final Map<String, String> _fixedPrefixes =
		HashMapBuilder.put(
			Company.class.getName(), "company"
		).put(
			Group.class.getName(), "group"
		).build();

	private final Set<String> _cacheTags = new LinkedHashSet<>();
	private final InfoItemServiceRegistry _infoItemServiceRegistry;
	private final InfoSearchClassMapperRegistry _infoSearchClassMapperRegistry;
	private final String _namespace;

}