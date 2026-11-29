/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilderTestUtil;
import com.liferay.journal.model.JournalArticle;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.service.GroupLocalService;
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
public class JournalArticleModelListenerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		ReflectionTestUtil.setFieldValue(
			_journalArticleModelListener, "_groupLocalService",
			_groupLocalService);
		ReflectionTestUtil.setFieldValue(
			_journalArticleModelListener, "_portal", _portal);

		Mockito.when(
			_portal.getClassNameId(JournalArticle.class)
		).thenReturn(
			_CLASS_NAME_ID
		);
	}

	@Test
	@TestInfo("LPD-115753")
	public void testContribute() {
		JournalArticle approvedJournalArticle = _mockJournalArticle(
			WorkflowConstants.STATUS_APPROVED);
		JournalArticle draftJournalArticle = _mockJournalArticle(
			WorkflowConstants.STATUS_DRAFT);
		JournalArticle expiredJournalArticle = _mockJournalArticle(
			WorkflowConstants.STATUS_EXPIRED);
		JournalArticle inTrashJournalArticle = _mockJournalArticle(
			WorkflowConstants.STATUS_IN_TRASH);
		JournalArticle pendingJournalArticle = _mockJournalArticle(
			WorkflowConstants.STATUS_PENDING);
		JournalArticle scheduledJournalArticle = _mockJournalArticle(
			WorkflowConstants.STATUS_SCHEDULED);

		Set<String> cacheTags = SetUtil.fromArray(
			_NAMESPACE + "journal-article" + _RESOURCE_PRIM_KEY,
			StringBundler.concat(
				_NAMESPACE, "collection", _GROUP_ID, "-",
				_CLASS_NAME_ID),
			_NAMESPACE + "overflow" + _GROUP_ID);

		Assert.assertEquals(
			cacheTags, _contribute(null, approvedJournalArticle));
		Assert.assertEquals(
			cacheTags,
			_contribute(approvedJournalArticle, approvedJournalArticle));
		Assert.assertEquals(
			cacheTags, _contribute(approvedJournalArticle, null));
		Assert.assertEquals(
			cacheTags,
			_contribute(approvedJournalArticle, expiredJournalArticle));
		Assert.assertEquals(
			cacheTags,
			_contribute(approvedJournalArticle, inTrashJournalArticle));
		Assert.assertEquals(
			cacheTags,
			_contribute(draftJournalArticle, approvedJournalArticle));
		Assert.assertEquals(
			cacheTags,
			_contribute(inTrashJournalArticle, approvedJournalArticle));
		Assert.assertEquals(
			cacheTags,
			_contribute(scheduledJournalArticle, approvedJournalArticle));

		for (JournalArticle journalArticle :
				new JournalArticle[] {
					draftJournalArticle, expiredJournalArticle,
					inTrashJournalArticle, pendingJournalArticle,
					scheduledJournalArticle
				}) {

			Assert.assertEquals(
				Collections.emptySet(), _contribute(null, journalArticle));
			Assert.assertEquals(
				Collections.emptySet(),
				_contribute(journalArticle, journalArticle));
			Assert.assertEquals(
				Collections.emptySet(), _contribute(journalArticle, null));
		}

		Assert.assertEquals(
			Collections.emptySet(),
			_contribute(draftJournalArticle, pendingJournalArticle));
		Assert.assertEquals(
			Collections.emptySet(),
			_contribute(expiredJournalArticle, inTrashJournalArticle));
		Assert.assertEquals(
			Collections.emptySet(),
			_contribute(pendingJournalArticle, scheduledJournalArticle));
	}

	@Test
	@TestInfo("LPD-115753")
	public void testGetGroupId() {
		JournalArticle journalArticle = _mockJournalArticle(
			WorkflowConstants.STATUS_APPROVED);

		Assert.assertEquals(
			_GROUP_ID, _journalArticleModelListener.getGroupId(journalArticle));

		Group group = Mockito.mock(Group.class);

		Mockito.when(
			_groupLocalService.fetchGroup(_GROUP_ID)
		).thenReturn(
			group
		);

		Assert.assertEquals(
			_GROUP_ID, _journalArticleModelListener.getGroupId(journalArticle));

		Mockito.when(
			group.isDepot()
		).thenReturn(
			true
		);

		Assert.assertEquals(
			0, _journalArticleModelListener.getGroupId(journalArticle));
	}

	private Set<String> _contribute(
		JournalArticle originalJournalArticle, JournalArticle journalArticle) {

		CDNCacheTagBuilder cdnCacheTagBuilder =
			CDNCacheTagBuilderTestUtil.create(_NAMESPACE);

		_journalArticleModelListener.contribute(
			cdnCacheTagBuilder, originalJournalArticle, journalArticle);

		return cdnCacheTagBuilder.build();
	}

	private JournalArticle _mockJournalArticle(int status) {
		JournalArticle journalArticle = Mockito.mock(JournalArticle.class);

		Mockito.when(
			journalArticle.getGroupId()
		).thenReturn(
			_GROUP_ID
		);

		Mockito.when(
			journalArticle.getResourcePrimKey()
		).thenReturn(
			_RESOURCE_PRIM_KEY
		);

		Mockito.when(
			journalArticle.isApproved()
		).thenReturn(
			status == WorkflowConstants.STATUS_APPROVED
		);

		return journalArticle;
	}

	private static final String _NAMESPACE =
		RandomTestUtil.randomString();

	private static final long _CLASS_NAME_ID = RandomTestUtil.randomLong();

	private static final long _GROUP_ID = RandomTestUtil.randomLong();

	private static final long _RESOURCE_PRIM_KEY = RandomTestUtil.randomLong();

	private final GroupLocalService _groupLocalService = Mockito.mock(
		GroupLocalService.class);
	private final JournalArticleModelListener _journalArticleModelListener =
		new JournalArticleModelListener();
	private final Portal _portal = Mockito.mock(Portal.class);

}