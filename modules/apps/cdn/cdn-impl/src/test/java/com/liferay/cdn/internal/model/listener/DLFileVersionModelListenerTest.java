/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilderTestUtil;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.document.library.kernel.model.DLFileVersion;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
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
public class DLFileVersionModelListenerTest {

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
			_dlFileVersionModelListener, "_portal", _portal);
	}

	@Test
	@TestInfo("LPD-115753")
	public void testContribute() {
		DLFileVersion approvedDLFileVersion = _mockDLFileVersion(
			WorkflowConstants.STATUS_APPROVED);

		DLFileVersion draftDLFileVersion = _mockDLFileVersion(
			WorkflowConstants.STATUS_DRAFT);

		Assert.assertEquals(
			Collections.emptySet(), _contribute(null, draftDLFileVersion));
		Assert.assertEquals(
			Collections.emptySet(), _contribute(draftDLFileVersion, null));
		Assert.assertEquals(
			Collections.emptySet(),
			_contribute(draftDLFileVersion, draftDLFileVersion));

		Set<String> cacheTags = SetUtil.fromArray(
			_NAMESPACE + "file-entry" + _FILE_ENTRY_ID,
			StringBundler.concat(
				_NAMESPACE, "collection", _GROUP_ID, "-",
				_DL_FILE_ENTRY_CLASS_NAME_ID),
			StringBundler.concat(
				_NAMESPACE, "collection", _GROUP_ID, "-",
				_FILE_ENTRY_CLASS_NAME_ID),
			_NAMESPACE + "overflow" + _GROUP_ID);

		Assert.assertEquals(
			cacheTags, _contribute(null, approvedDLFileVersion));
		Assert.assertEquals(
			cacheTags, _contribute(approvedDLFileVersion, null));
		Assert.assertEquals(
			cacheTags, _contribute(approvedDLFileVersion, draftDLFileVersion));
		Assert.assertEquals(
			cacheTags, _contribute(draftDLFileVersion, approvedDLFileVersion));

		Mockito.when(
			approvedDLFileVersion.getRepositoryId()
		).thenReturn(
			RandomTestUtil.randomLong()
		);

		Assert.assertEquals(
			Collections.emptySet(), _contribute(null, approvedDLFileVersion));
	}

	@Test
	@TestInfo("LPD-115753")
	public void testGetGroupId() {
		Assert.assertEquals(
			0,
			_dlFileVersionModelListener.getGroupId(
				_mockDLFileVersion(WorkflowConstants.STATUS_APPROVED)));
	}

	private Set<String> _contribute(
		DLFileVersion originalDLFileVersion, DLFileVersion dlFileVersion) {

		CDNCacheTagBuilder cdnCacheTagBuilder =
			CDNCacheTagBuilderTestUtil.create(_NAMESPACE);

		_dlFileVersionModelListener.contribute(
			cdnCacheTagBuilder, originalDLFileVersion, dlFileVersion);

		return cdnCacheTagBuilder.build();
	}

	private DLFileVersion _mockDLFileVersion(int status) {
		DLFileVersion dlFileVersion = Mockito.mock(DLFileVersion.class);

		Mockito.when(
			dlFileVersion.getFileEntryId()
		).thenReturn(
			_FILE_ENTRY_ID
		);

		Mockito.when(
			dlFileVersion.getGroupId()
		).thenReturn(
			_GROUP_ID
		);

		Mockito.when(
			dlFileVersion.getRepositoryId()
		).thenReturn(
			_GROUP_ID
		);

		Mockito.when(
			dlFileVersion.isApproved()
		).thenReturn(
			status == WorkflowConstants.STATUS_APPROVED
		);

		return dlFileVersion;
	}

	private static final String _NAMESPACE =
		RandomTestUtil.randomString();

	private static final long _DL_FILE_ENTRY_CLASS_NAME_ID =
		RandomTestUtil.randomLong();

	private static final long _FILE_ENTRY_CLASS_NAME_ID =
		RandomTestUtil.randomLong();

	private static final long _FILE_ENTRY_ID = RandomTestUtil.randomLong();

	private static final long _GROUP_ID = RandomTestUtil.randomLong();

	private final DLFileVersionModelListener _dlFileVersionModelListener =
		new DLFileVersionModelListener();
	private final Portal _portal = Mockito.mock(Portal.class);

}