/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilderTestUtil;
import com.liferay.dynamic.data.mapping.model.DDMStructure;
import com.liferay.dynamic.data.mapping.model.DDMTemplate;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.service.JournalArticleLocalService;
import com.liferay.portal.kernel.dao.orm.DynamicQuery;
import com.liferay.portal.kernel.dao.orm.ProjectionFactoryUtil;
import com.liferay.portal.kernel.dao.orm.RestrictionsFactoryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Collections;
import java.util.Set;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Gianmarco Brunialti Masera
 */
public class DDMTemplateModelListenerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		ReflectionTestUtil.setFieldValue(
			_ddmTemplateModelListener, "_portal", _portal);
		ReflectionTestUtil.setFieldValue(
			_ddmTemplateModelListener, "groupLocalService", _groupLocalService);
		ReflectionTestUtil.setFieldValue(
			_ddmTemplateModelListener, "journalArticleLocalService",
			_journalArticleLocalService);

		Mockito.when(
			_portal.getClassNameId(DDMStructure.class)
		).thenReturn(
			_DDM_STRUCTURE_CLASS_NAME_ID
		);

		Mockito.when(
			_portal.getClassNameId(JournalArticle.class)
		).thenReturn(
			_JOURNAL_ARTICLE_CLASS_NAME_ID
		);

		_projectionFactoryUtilMockedStatic = Mockito.mockStatic(
			ProjectionFactoryUtil.class);
		_restrictionsFactoryUtilMockedStatic = Mockito.mockStatic(
			RestrictionsFactoryUtil.class);
	}

	@After
	public void tearDown() {
		_projectionFactoryUtilMockedStatic.close();
		_restrictionsFactoryUtilMockedStatic.close();
	}

	@Test
	@TestInfo("LPD-118073")
	public void testContribute() {
		long groupId = RandomTestUtil.randomLong();
		long otherGroupId = RandomTestUtil.randomLong();

		DynamicQuery dynamicQuery = Mockito.mock(DynamicQuery.class);

		Mockito.when(
			_journalArticleLocalService.dynamicQuery()
		).thenReturn(
			dynamicQuery
		);

		Mockito.when(
			_journalArticleLocalService.dynamicQuery(dynamicQuery)
		).thenReturn(
			Collections.singletonList(groupId),
			Collections.singletonList(groupId),
			Collections.singletonList(otherGroupId)
		);

		_mockGroup(groupId);
		_mockGroup(otherGroupId);

		DDMTemplate ddmTemplate = _mockDDMTemplate(
			_DDM_STRUCTURE_CLASS_NAME_ID, RandomTestUtil.randomLong(),
			_JOURNAL_ARTICLE_CLASS_NAME_ID);

		Assert.assertEquals(
			Collections.emptySet(), _contribute(null, ddmTemplate));
		Assert.assertEquals(
			Collections.emptySet(), _contribute(ddmTemplate, null));
		Assert.assertEquals(
			Collections.singleton(_NAMESPACE + "group" + groupId),
			_contribute(ddmTemplate, ddmTemplate));
		Assert.assertEquals(
			SetUtil.fromArray(
				_NAMESPACE + "group" + otherGroupId,
				_NAMESPACE + "group" + groupId),
			_contribute(
				_mockDDMTemplate(
					_DDM_STRUCTURE_CLASS_NAME_ID, RandomTestUtil.randomLong(),
					_JOURNAL_ARTICLE_CLASS_NAME_ID),
				ddmTemplate));

		DDMTemplate otherDDMTemplate = _mockDDMTemplate(
			_DDM_STRUCTURE_CLASS_NAME_ID, RandomTestUtil.randomLong(),
			RandomTestUtil.randomLong());

		Assert.assertEquals(
			Collections.emptySet(),
			_contribute(otherDDMTemplate, otherDDMTemplate));

		DDMTemplate structurelessDDMTemplate = _mockDDMTemplate(
			RandomTestUtil.randomLong(), 0, _JOURNAL_ARTICLE_CLASS_NAME_ID);

		Mockito.when(
			structurelessDDMTemplate.getGroupId()
		).thenReturn(
			groupId
		);

		Assert.assertEquals(
			Collections.singleton(_NAMESPACE + "group" + groupId),
			_contribute(structurelessDDMTemplate, structurelessDDMTemplate));
	}

	@Test
	@TestInfo("LPD-118073")
	public void testGetGroupId() {
		Assert.assertEquals(
			0,
			_ddmTemplateModelListener.getGroupId(
				_mockDDMTemplate(
					_DDM_STRUCTURE_CLASS_NAME_ID, RandomTestUtil.randomLong(),
					_JOURNAL_ARTICLE_CLASS_NAME_ID)));
	}

	private Set<String> _contribute(
		DDMTemplate originalDDMTemplate, DDMTemplate ddmTemplate) {

		CDNCacheTagBuilder cdnCacheTagBuilder =
			CDNCacheTagBuilderTestUtil.create(_NAMESPACE);

		_ddmTemplateModelListener.contribute(
			cdnCacheTagBuilder, originalDDMTemplate, ddmTemplate);

		return cdnCacheTagBuilder.build();
	}

	private DDMTemplate _mockDDMTemplate(
		long classNameId, long classPK, long resourceClassNameId) {

		DDMTemplate ddmTemplate = Mockito.mock(DDMTemplate.class);

		Mockito.when(
			ddmTemplate.getClassNameId()
		).thenReturn(
			classNameId
		);

		Mockito.when(
			ddmTemplate.getClassPK()
		).thenReturn(
			classPK
		);

		Mockito.when(
			ddmTemplate.getResourceClassNameId()
		).thenReturn(
			resourceClassNameId
		);

		return ddmTemplate;
	}

	private void _mockGroup(long groupId) {
		Mockito.when(
			_groupLocalService.fetchGroup(groupId)
		).thenReturn(
			Mockito.mock(Group.class)
		);
	}

	private static final String _NAMESPACE =
		RandomTestUtil.randomString();

	private static final long _DDM_STRUCTURE_CLASS_NAME_ID =
		RandomTestUtil.randomLong();

	private static final long _JOURNAL_ARTICLE_CLASS_NAME_ID =
		RandomTestUtil.randomLong();

	private final DDMTemplateModelListener _ddmTemplateModelListener =
		new DDMTemplateModelListener();
	private final GroupLocalService _groupLocalService = Mockito.mock(
		GroupLocalService.class);
	private final JournalArticleLocalService _journalArticleLocalService =
		Mockito.mock(JournalArticleLocalService.class);
	private final Portal _portal = Mockito.mock(Portal.class);
	private MockedStatic<ProjectionFactoryUtil>
		_projectionFactoryUtilMockedStatic;
	private MockedStatic<RestrictionsFactoryUtil>
		_restrictionsFactoryUtilMockedStatic;

}