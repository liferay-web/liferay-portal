/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.client.extension.configuration;

import com.liferay.cdn.purge.CDNPurgeManager;
import com.liferay.client.extension.model.ClientExtensionEntry;
import com.liferay.client.extension.service.ClientExtensionEntryLocalService;
import com.liferay.client.extension.type.configuration.CETConfiguration;
import com.liferay.osgi.util.configuration.ConfigurationFactoryUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.service.CompanyLocalService;

import java.util.Collections;
import java.util.Dictionary;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;
import org.osgi.service.cm.ConfigurationEvent;
import org.osgi.service.cm.ConfigurationListener;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(service = ConfigurationListener.class)
public class CETConfigurationListener implements ConfigurationListener {

	@Override
	public void configurationEvent(ConfigurationEvent configurationEvent) {
		if ((configurationEvent.getType() != ConfigurationEvent.CM_UPDATED) ||
			!Objects.equals(
				configurationEvent.getFactoryPid(),
				CETConfiguration.class.getName()) ||
			_pids.add(configurationEvent.getPid())) {

			return;
		}

		try {
			Configuration configuration = _configurationAdmin.getConfiguration(
				configurationEvent.getPid(), StringPool.QUESTION);

			Dictionary<String, Object> dictionary =
				configuration.getProperties();

			if (dictionary == null) {
				return;
			}

			Map<String, Object> properties = new HashMap<>();

			for (String key : Collections.list(dictionary.keys())) {
				properties.put(key, dictionary.get(key));
			}

			String externalReferenceCode =
				ConfigurationFactoryUtil.getExternalReferenceCode(properties);

			ClientExtensionEntry clientExtensionEntry =
				_clientExtensionEntryLocalService.createClientExtensionEntry(0);

			clientExtensionEntry.setExternalReferenceCode(
				"LXC:" + externalReferenceCode);
			clientExtensionEntry.setCompanyId(
				ConfigurationFactoryUtil.getCompanyId(
					_companyLocalService, properties));

			_cdnPurgeManager.purge(clientExtensionEntry, clientExtensionEntry);
		}
		catch (Exception exception) {
			_log.error(
				"Unable to purge the CDN for client extension configuration " +
					configurationEvent.getPid(),
				exception);
		}
	}

	@Activate
	protected void activate() throws Exception {
		Configuration[] configurations = _configurationAdmin.listConfigurations(
			"(service.factoryPid=" + CETConfiguration.class.getName() + ")");

		if (configurations == null) {
			return;
		}

		for (Configuration configuration : configurations) {
			_pids.add(configuration.getPid());
		}
	}

	private static final Log _log = LogFactoryUtil.getLog(
		CETConfigurationListener.class);

	@Reference
	private CDNPurgeManager _cdnPurgeManager;

	@Reference
	private ClientExtensionEntryLocalService _clientExtensionEntryLocalService;

	@Reference
	private CompanyLocalService _companyLocalService;

	@Reference
	private ConfigurationAdmin _configurationAdmin;

	private final Set<String> _pids = ConcurrentHashMap.newKeySet();

}