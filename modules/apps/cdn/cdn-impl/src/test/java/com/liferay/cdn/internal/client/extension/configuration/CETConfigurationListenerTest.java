/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.client.extension.configuration;

import com.liferay.cdn.purge.CDNPurgeManager;
import com.liferay.client.extension.model.ClientExtensionEntry;
import com.liferay.client.extension.service.ClientExtensionEntryLocalService;
import com.liferay.client.extension.type.configuration.CETConfiguration;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

import org.osgi.framework.Constants;
import org.osgi.framework.ServiceReference;
import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;
import org.osgi.service.cm.ConfigurationEvent;

/**
 * @author Gianmarco Brunialti Masera
 */
public class CETConfigurationListenerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		ReflectionTestUtil.setFieldValue(
			_cetConfigurationListener, "_cdnPurgeManager", _cdnPurgeManager);
		ReflectionTestUtil.setFieldValue(
			_cetConfigurationListener, "_clientExtensionEntryLocalService",
			_clientExtensionEntryLocalService);
		ReflectionTestUtil.setFieldValue(
			_cetConfigurationListener, "_configurationAdmin",
			_configurationAdmin);

		Mockito.when(
			_clientExtensionEntryLocalService.createClientExtensionEntry(0)
		).thenReturn(
			_clientExtensionEntry
		);
	}

	@Test
	@TestInfo("LPD-118076")
	public void testConfigurationEvent() throws Exception {
		String name = RandomTestUtil.randomString();

		Configuration configuration = _mockConfiguration(name);

		Mockito.when(
			_configurationAdmin.listConfigurations(
				"(service.factoryPid=" + CETConfiguration.class.getName() + ")")
		).thenReturn(
			new Configuration[] {configuration}
		);

		ReflectionTestUtil.invoke(
			_cetConfigurationListener, "activate", new Class<?>[0]);

		_configurationEvent(
			CETConfiguration.class.getName(), configuration.getPid(),
			ConfigurationEvent.CM_DELETED);
		_configurationEvent(
			RandomTestUtil.randomString(), configuration.getPid(),
			ConfigurationEvent.CM_UPDATED);

		_assertNoPurge();

		_configurationEvent(
			CETConfiguration.class.getName(), configuration.getPid(),
			ConfigurationEvent.CM_UPDATED);

		_assertPurge("LXC:" + name);

		String newName = RandomTestUtil.randomString();

		Configuration newConfiguration = _mockConfiguration(newName);

		_configurationEvent(
			CETConfiguration.class.getName(), newConfiguration.getPid(),
			ConfigurationEvent.CM_UPDATED);

		_assertNoPurge();

		_configurationEvent(
			CETConfiguration.class.getName(), newConfiguration.getPid(),
			ConfigurationEvent.CM_UPDATED);

		_assertPurge("LXC:" + newName);
	}

	private void _assertNoPurge() {
		Mockito.verifyNoInteractions(_cdnPurgeManager);
	}

	private void _assertPurge(String externalReferenceCode) {
		Mockito.verify(
			_clientExtensionEntry
		).setCompanyId(
			_COMPANY_ID
		);

		Mockito.verify(
			_clientExtensionEntry
		).setExternalReferenceCode(
			externalReferenceCode
		);

		Mockito.verify(
			_cdnPurgeManager
		).purge(
			_clientExtensionEntry, _clientExtensionEntry
		);

		Mockito.clearInvocations(_cdnPurgeManager, _clientExtensionEntry);
	}

	private void _configurationEvent(String factoryPid, String pid, int type) {
		_cetConfigurationListener.configurationEvent(
			new ConfigurationEvent(
				Mockito.mock(ServiceReference.class), type, factoryPid, pid));
	}

	private Configuration _mockConfiguration(String name) throws Exception {
		String pid = CETConfiguration.class.getName() + StringPool.TILDE + name;

		Configuration configuration = Mockito.mock(Configuration.class);

		Mockito.when(
			configuration.getPid()
		).thenReturn(
			pid
		);

		Mockito.when(
			configuration.getProperties()
		).thenReturn(
			HashMapDictionaryBuilder.<String, Object>put(
				Constants.SERVICE_PID, pid
			).put(
				"companyId", _COMPANY_ID
			).put(
				"service.factoryPid", CETConfiguration.class.getName()
			).build()
		);

		Mockito.when(
			_configurationAdmin.getConfiguration(pid, StringPool.QUESTION)
		).thenReturn(
			configuration
		);

		return configuration;
	}

	private static final long _COMPANY_ID = RandomTestUtil.randomLong();

	private final CDNPurgeManager _cdnPurgeManager = Mockito.mock(
		CDNPurgeManager.class);
	private final CETConfigurationListener _cetConfigurationListener =
		new CETConfigurationListener();
	private final ClientExtensionEntry _clientExtensionEntry = Mockito.mock(
		ClientExtensionEntry.class);
	private final ClientExtensionEntryLocalService
		_clientExtensionEntryLocalService = Mockito.mock(
			ClientExtensionEntryLocalService.class);
	private final ConfigurationAdmin _configurationAdmin = Mockito.mock(
		ConfigurationAdmin.class);

}