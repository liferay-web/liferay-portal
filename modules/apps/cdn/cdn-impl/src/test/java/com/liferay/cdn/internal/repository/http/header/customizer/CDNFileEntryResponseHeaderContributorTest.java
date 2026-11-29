/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.repository.http.header.customizer;

import com.liferay.cdn.configuration.CDNConfiguration;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilderTestUtil;
import com.liferay.cdn.provider.CDNProvider;
import com.liferay.cdn.provider.CDNProviderRegistry;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.servlet.HttpMethods;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Gianmarco Brunialti Masera
 */
public class CDNFileEntryResponseHeaderContributorTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		Mockito.when(
			_cdnConfiguration.namespace()
		).thenReturn(
			_NAMESPACE
		);

		Mockito.when(
			_cdnConfiguration.emitCacheTags()
		).thenReturn(
			true
		);

		Mockito.when(
			_cdnProvider.getCacheTagHeaderName()
		).thenReturn(
			_CACHE_TAG_HEADER_NAME
		);

		Mockito.when(
			_cdnProvider.getCacheTagHeaderSeparator()
		).thenReturn(
			" "
		);

		Mockito.when(
			_cdnProviderRegistry.fetchCDNProvider(_COMPANY_ID)
		).thenReturn(
			_cdnProvider
		);

		Mockito.when(
			_configurationProvider.getCompanyConfiguration(
				CDNConfiguration.class, _COMPANY_ID)
		).thenReturn(
			_cdnConfiguration
		);

		Mockito.when(
			_fileEntry.getCompanyId()
		).thenReturn(
			_COMPANY_ID
		);

		Mockito.when(
			_fileEntry.getFileEntryId()
		).thenReturn(
			_FILE_ENTRY_ID
		);

		Mockito.when(
			_fileEntry.getGroupId()
		).thenReturn(
			_GROUP_ID
		);

		Mockito.when(
			_fileEntry.getRepositoryId()
		).thenReturn(
			_GROUP_ID
		);

		ReflectionTestUtil.setFieldValue(
			_cdnFileEntryResponseHeaderContributor, "_infoItemServiceRegistry",
			CDNCacheTagBuilderTestUtil.mockInfoItemServiceRegistry());
		ReflectionTestUtil.setFieldValue(
			_cdnFileEntryResponseHeaderContributor,
			"_infoSearchClassMapperRegistry",
			CDNCacheTagBuilderTestUtil.mockInfoSearchClassMapperRegistry());
		ReflectionTestUtil.setFieldValue(
			_cdnFileEntryResponseHeaderContributor, "_cdnProviderRegistry",
			_cdnProviderRegistry);
		ReflectionTestUtil.setFieldValue(
			_cdnFileEntryResponseHeaderContributor, "_configurationProvider",
			_configurationProvider);
	}

	@After
	public void tearDown() {
		PermissionThreadLocal.setPermissionChecker(null);
	}

	@Test
	@TestInfo("LPD-115752")
	public void testContribute() throws Exception {
		Assert.assertEquals(
			StringBundler.concat(
				_NAMESPACE, "company", _COMPANY_ID, " ",
				_NAMESPACE, "file-entry", _FILE_ENTRY_ID),
			_contribute(HttpMethods.GET, false));

		Assert.assertNull(_contribute(HttpMethods.GET, true));
		Assert.assertNull(_contribute(HttpMethods.POST, false));

		Mockito.when(
			_fileEntry.getRepositoryId()
		).thenReturn(
			RandomTestUtil.randomLong()
		);

		Assert.assertNull(_contribute(HttpMethods.GET, false));

		Mockito.when(
			_fileEntry.getRepositoryId()
		).thenReturn(
			_GROUP_ID
		);

		Mockito.when(
			_cdnConfiguration.emitCacheTags()
		).thenReturn(
			false
		);

		Assert.assertNull(_contribute(HttpMethods.GET, false));

		Mockito.when(
			_cdnProviderRegistry.fetchCDNProvider(_COMPANY_ID)
		).thenReturn(
			null
		);

		Assert.assertNull(_contribute(HttpMethods.GET, false));
	}

	private String _contribute(String method, boolean signedIn)
		throws Exception {

		PermissionChecker permissionChecker = Mockito.mock(
			PermissionChecker.class);

		Mockito.when(
			permissionChecker.isSignedIn()
		).thenReturn(
			signedIn
		);

		PermissionThreadLocal.setPermissionChecker(permissionChecker);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_cdnFileEntryResponseHeaderContributor.contribute(
			_fileEntry,
			new MockHttpServletRequest(method, RandomTestUtil.randomString()),
			mockHttpServletResponse);

		return mockHttpServletResponse.getHeader(_CACHE_TAG_HEADER_NAME);
	}

	private static final String _CACHE_TAG_HEADER_NAME =
		RandomTestUtil.randomString();

	private static final String _NAMESPACE =
		RandomTestUtil.randomString();

	private static final long _COMPANY_ID = RandomTestUtil.randomLong();

	private static final long _FILE_ENTRY_ID = RandomTestUtil.randomLong();

	private static final long _GROUP_ID = RandomTestUtil.randomLong();

	private final CDNConfiguration _cdnConfiguration = Mockito.mock(
		CDNConfiguration.class);
	private final CDNFileEntryResponseHeaderContributor
		_cdnFileEntryResponseHeaderContributor =
			new CDNFileEntryResponseHeaderContributor();
	private final CDNProvider _cdnProvider = Mockito.mock(CDNProvider.class);
	private final CDNProviderRegistry _cdnProviderRegistry = Mockito.mock(
		CDNProviderRegistry.class);
	private final ConfigurationProvider _configurationProvider = Mockito.mock(
		ConfigurationProvider.class);
	private final FileEntry _fileEntry = Mockito.mock(FileEntry.class);

}