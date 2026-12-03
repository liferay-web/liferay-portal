/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.blogs.model.BlogsEntry;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilderTestUtil;
import com.liferay.petra.string.StringBundler;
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
public class BlogsEntryModelListenerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		Mockito.when(
			_portal.getClassNameId(BlogsEntry.class)
		).thenReturn(
			_CLASS_NAME_ID
		);

		ReflectionTestUtil.setFieldValue(
			_blogsEntryModelListener, "_portal", _portal);
	}

	@Test
	@TestInfo("LPD-115753")
	public void testContribute() {
		BlogsEntry approvedBlogsEntry = _mockBlogsEntry(
			WorkflowConstants.STATUS_APPROVED);
		BlogsEntry draftBlogsEntry = _mockBlogsEntry(
			WorkflowConstants.STATUS_DRAFT);

		Set<String> cacheTags = SetUtil.fromArray(
			_NAMESPACE + "blogs-entry" + _ENTRY_ID,
			StringBundler.concat(
				_NAMESPACE, "collection", _GROUP_ID, "-",
				_CLASS_NAME_ID),
			_NAMESPACE + "overflow" + _GROUP_ID);

		Assert.assertEquals(cacheTags, _contribute(null, approvedBlogsEntry));
		Assert.assertEquals(cacheTags, _contribute(approvedBlogsEntry, null));
		Assert.assertEquals(
			cacheTags, _contribute(approvedBlogsEntry, approvedBlogsEntry));

		Assert.assertEquals(
			cacheTags, _contribute(approvedBlogsEntry, draftBlogsEntry));
		Assert.assertEquals(
			cacheTags, _contribute(draftBlogsEntry, approvedBlogsEntry));

		Assert.assertEquals(
			Collections.emptySet(), _contribute(null, draftBlogsEntry));
		Assert.assertEquals(
			Collections.emptySet(), _contribute(draftBlogsEntry, null));
		Assert.assertEquals(
			Collections.emptySet(),
			_contribute(draftBlogsEntry, draftBlogsEntry));
	}

	private Set<String> _contribute(
		BlogsEntry originalBlogsEntry, BlogsEntry blogsEntry) {

		CDNCacheTagBuilder cdnCacheTagBuilder =
			CDNCacheTagBuilderTestUtil.create(_NAMESPACE);

		_blogsEntryModelListener.contribute(
			cdnCacheTagBuilder, originalBlogsEntry, blogsEntry);

		return cdnCacheTagBuilder.build();
	}

	private BlogsEntry _mockBlogsEntry(int status) {
		BlogsEntry blogsEntry = Mockito.mock(BlogsEntry.class);

		Mockito.when(
			blogsEntry.getEntryId()
		).thenReturn(
			_ENTRY_ID
		);

		Mockito.when(
			blogsEntry.getGroupId()
		).thenReturn(
			_GROUP_ID
		);

		Mockito.when(
			blogsEntry.isApproved()
		).thenReturn(
			status == WorkflowConstants.STATUS_APPROVED
		);

		return blogsEntry;
	}

	private static final String _NAMESPACE =
		RandomTestUtil.randomString();

	private static final long _CLASS_NAME_ID = RandomTestUtil.randomLong();

	private static final long _ENTRY_ID = RandomTestUtil.randomLong();

	private static final long _GROUP_ID = RandomTestUtil.randomLong();

	private final BlogsEntryModelListener _blogsEntryModelListener =
		new BlogsEntryModelListener();
	private final Portal _portal = Mockito.mock(Portal.class);

}