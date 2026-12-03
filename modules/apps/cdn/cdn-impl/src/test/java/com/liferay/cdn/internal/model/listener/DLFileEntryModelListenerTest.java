/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilderTestUtil;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Collections;
import java.util.Set;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Gianmarco Brunialti Masera
 */
public class DLFileEntryModelListenerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		Mockito.when(
			_portal.getClassNameId(DLFileEntry.class)
		).thenReturn(
			_DL_FILE_ENTRY_CLASS_NAME_ID
		);

		Mockito.when(
			_portal.getClassNameId(FileEntry.class)
		).thenReturn(
			_FILE_ENTRY_CLASS_NAME_ID
		);

		ReflectionTestUtil.setFieldValue(
			_dlFileEntryModelListener, "_portal", _portal);
	}

	@Test
	@TestInfo("LPD-115753")
	public void testContribute() {
		DLFileEntry dlFileEntry = Mockito.mock(DLFileEntry.class);

		long fileEntryId = RandomTestUtil.randomLong();

		Mockito.when(
			dlFileEntry.getFileEntryId()
		).thenReturn(
			fileEntryId
		);

		long groupId = RandomTestUtil.randomLong();

		Mockito.when(
			dlFileEntry.getGroupId()
		).thenReturn(
			groupId
		);

		Mockito.when(
			dlFileEntry.getRepositoryId()
		).thenReturn(
			groupId
		);

		Assert.assertEquals(
			Collections.emptySet(), _contribute(null, dlFileEntry));

		Set<String> cacheTags = SetUtil.fromArray(
			_NAMESPACE + "file-entry" + fileEntryId,
			StringBundler.concat(
				_NAMESPACE, "collection", groupId, "-",
				_DL_FILE_ENTRY_CLASS_NAME_ID),
			StringBundler.concat(
				_NAMESPACE, "collection", groupId, "-",
				_FILE_ENTRY_CLASS_NAME_ID),
			_NAMESPACE + "overflow" + groupId);

		Assert.assertEquals(cacheTags, _contribute(dlFileEntry, null));
		Assert.assertEquals(cacheTags, _contribute(dlFileEntry, dlFileEntry));

		Mockito.when(
			dlFileEntry.getRepositoryId()
		).thenReturn(
			RandomTestUtil.randomLong()
		);

		Assert.assertEquals(
			Collections.emptySet(), _contribute(dlFileEntry, dlFileEntry));
	}

	@Test
	@TestInfo("LPD-115753")
	public void testGetGroupId() {
		Assert.assertEquals(
			0,
			_dlFileEntryModelListener.getGroupId(
				Mockito.mock(DLFileEntry.class)));
	}

	private Set<String> _contribute(
		DLFileEntry originalDLFileEntry, DLFileEntry dlFileEntry) {

		CDNCacheTagBuilder cdnCacheTagBuilder =
			CDNCacheTagBuilderTestUtil.create(_NAMESPACE);

		_dlFileEntryModelListener.contribute(
			cdnCacheTagBuilder, originalDLFileEntry, dlFileEntry);

		return cdnCacheTagBuilder.build();
	}

	private static final String _NAMESPACE =
		RandomTestUtil.randomString();

	private static final long _DL_FILE_ENTRY_CLASS_NAME_ID =
		RandomTestUtil.randomLong();

	private static final long _FILE_ENTRY_CLASS_NAME_ID =
		RandomTestUtil.randomLong();

	private final DLFileEntryModelListener _dlFileEntryModelListener =
		new DLFileEntryModelListener();
	private final Portal _portal = Mockito.mock(Portal.class);

}