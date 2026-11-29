/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilderTestUtil;
import com.liferay.dynamic.data.mapping.model.DDMStructure;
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

import java.util.Arrays;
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
public class DDMStructureModelListenerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		ReflectionTestUtil.setFieldValue(
			_ddmStructureModelListener, "_portal", _portal);
		ReflectionTestUtil.setFieldValue(
			_ddmStructureModelListener, "groupLocalService",
			_groupLocalService);
		ReflectionTestUtil.setFieldValue(
			_ddmStructureModelListener, "journalArticleLocalService",
			_journalArticleLocalService);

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
		long companyGroupId = RandomTestUtil.randomLong();
		long depotGroupId = RandomTestUtil.randomLong();
		long groupId = RandomTestUtil.randomLong();

		_mockGroup(true, false, companyGroupId);
		_mockGroup(false, true, depotGroupId);
		_mockGroup(false, false, groupId);

		DynamicQuery dynamicQuery = Mockito.mock(DynamicQuery.class);

		Mockito.when(
			_journalArticleLocalService.dynamicQuery()
		).thenReturn(
			dynamicQuery
		);

		Mockito.when(
			_journalArticleLocalService.dynamicQuery(dynamicQuery)
		).thenReturn(
			Arrays.asList(
				companyGroupId, depotGroupId, groupId,
				RandomTestUtil.randomLong())
		);

		DDMStructure ddmStructure = _mockDDMStructure(
			_JOURNAL_ARTICLE_CLASS_NAME_ID);

		Assert.assertEquals(
			Collections.emptySet(), _contribute(null, ddmStructure));
		Assert.assertEquals(
			Collections.emptySet(), _contribute(ddmStructure, null));
		Assert.assertEquals(
			SetUtil.fromArray(
				_NAMESPACE + "company" + _COMPANY_ID,
				_NAMESPACE + "group" + groupId),
			_contribute(ddmStructure, ddmStructure));

		DDMStructure otherDDMStructure = _mockDDMStructure(
			RandomTestUtil.randomLong());

		Assert.assertEquals(
			Collections.emptySet(),
			_contribute(otherDDMStructure, otherDDMStructure));
	}

	@Test
	@TestInfo("LPD-118073")
	public void testGetGroupId() {
		Assert.assertEquals(
			0,
			_ddmStructureModelListener.getGroupId(
				_mockDDMStructure(_JOURNAL_ARTICLE_CLASS_NAME_ID)));
	}

	private Set<String> _contribute(
		DDMStructure originalDDMStructure, DDMStructure ddmStructure) {

		CDNCacheTagBuilder cdnCacheTagBuilder =
			CDNCacheTagBuilderTestUtil.create(_NAMESPACE);

		_ddmStructureModelListener.contribute(
			cdnCacheTagBuilder, originalDDMStructure, ddmStructure);

		return cdnCacheTagBuilder.build();
	}

	private DDMStructure _mockDDMStructure(long classNameId) {
		DDMStructure ddmStructure = Mockito.mock(DDMStructure.class);

		Mockito.when(
			ddmStructure.getClassNameId()
		).thenReturn(
			classNameId
		);

		Mockito.when(
			ddmStructure.getStructureId()
		).thenReturn(
			RandomTestUtil.randomLong()
		);

		return ddmStructure;
	}

	private void _mockGroup(boolean company, boolean depot, long groupId) {
		Group group = Mockito.mock(Group.class);

		Mockito.when(
			group.getCompanyId()
		).thenReturn(
			_COMPANY_ID
		);

		Mockito.when(
			group.isCompany()
		).thenReturn(
			company
		);

		Mockito.when(
			group.isDepot()
		).thenReturn(
			depot
		);

		Mockito.when(
			_groupLocalService.fetchGroup(groupId)
		).thenReturn(
			group
		);
	}

	private static final String _NAMESPACE =
		RandomTestUtil.randomString();

	private static final long _COMPANY_ID = RandomTestUtil.randomLong();

	private static final long _JOURNAL_ARTICLE_CLASS_NAME_ID =
		RandomTestUtil.randomLong();

	private final DDMStructureModelListener _ddmStructureModelListener =
		new DDMStructureModelListener();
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