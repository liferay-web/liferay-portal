/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilderTestUtil;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.model.ObjectEntry;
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
public class ObjectEntryModelListenerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		Mockito.when(
			_portal.getClassNameId(_CLASS_NAME)
		).thenReturn(
			_CLASS_NAME_ID
		);

		ReflectionTestUtil.setFieldValue(
			_objectEntryModelListener, "_portal", _portal);
	}

	@Test
	@TestInfo("LPD-115753")
	public void testContribute() {
		long groupId = RandomTestUtil.randomLong();

		ObjectEntry approvedObjectEntry = _mockObjectEntry(
			_CLASS_NAME, groupId, WorkflowConstants.STATUS_APPROVED);
		ObjectEntry draftObjectEntry = _mockObjectEntry(
			_CLASS_NAME, groupId, WorkflowConstants.STATUS_DRAFT);
		ObjectEntry inTrashObjectEntry = _mockObjectEntry(
			_CLASS_NAME, groupId, WorkflowConstants.STATUS_IN_TRASH);

		Set<String> cacheTags = SetUtil.fromArray(
			_NAMESPACE + "object-entry" + _OBJECT_ENTRY_ID,
			StringBundler.concat(
				_NAMESPACE, "collection", groupId, "-",
				_CLASS_NAME_ID),
			_NAMESPACE + "overflow" + groupId);

		Assert.assertEquals(cacheTags, _contribute(null, approvedObjectEntry));
		Assert.assertEquals(
			cacheTags, _contribute(approvedObjectEntry, approvedObjectEntry));
		Assert.assertEquals(cacheTags, _contribute(approvedObjectEntry, null));

		Assert.assertEquals(
			Collections.emptySet(), _contribute(null, draftObjectEntry));
		Assert.assertEquals(
			cacheTags, _contribute(draftObjectEntry, draftObjectEntry));
		Assert.assertEquals(cacheTags, _contribute(draftObjectEntry, null));
		Assert.assertEquals(
			cacheTags, _contribute(draftObjectEntry, approvedObjectEntry));

		Assert.assertEquals(
			cacheTags, _contribute(approvedObjectEntry, inTrashObjectEntry));
		Assert.assertEquals(cacheTags, _contribute(inTrashObjectEntry, null));

		Assert.assertEquals(
			SetUtil.fromArray(
				_NAMESPACE + "object-entry" + _OBJECT_ENTRY_ID,
				StringBundler.concat(
					_NAMESPACE, "collection0-", _CLASS_NAME_ID),
				_NAMESPACE + "overflow0"),
			_contribute(
				null,
				_mockObjectEntry(
					_CLASS_NAME, 0, WorkflowConstants.STATUS_APPROVED)));

		Assert.assertEquals(
			Collections.emptySet(),
			_contribute(
				null,
				_mockObjectEntry(
					null, groupId, WorkflowConstants.STATUS_APPROVED)));
	}

	private Set<String> _contribute(
		ObjectEntry originalObjectEntry, ObjectEntry objectEntry) {

		CDNCacheTagBuilder cdnCacheTagBuilder =
			CDNCacheTagBuilderTestUtil.create(_NAMESPACE);

		_objectEntryModelListener.contribute(
			cdnCacheTagBuilder, originalObjectEntry, objectEntry);

		return cdnCacheTagBuilder.build();
	}

	private ObjectEntry _mockObjectEntry(
		String className, long groupId, int status) {

		ObjectEntry objectEntry = Mockito.mock(ObjectEntry.class);

		Mockito.when(
			objectEntry.getGroupId()
		).thenReturn(
			groupId
		);

		Mockito.when(
			objectEntry.getModelClassName()
		).thenReturn(
			className
		);

		Mockito.when(
			objectEntry.getObjectEntryId()
		).thenReturn(
			_OBJECT_ENTRY_ID
		);

		Mockito.when(
			objectEntry.isApproved()
		).thenReturn(
			status == WorkflowConstants.STATUS_APPROVED
		);

		return objectEntry;
	}

	private static final String _NAMESPACE =
		RandomTestUtil.randomString();

	private static final String _CLASS_NAME =
		ObjectDefinitionConstants.CLASS_NAME_PREFIX_CUSTOM_OBJECT_DEFINITION +
			RandomTestUtil.randomString();

	private static final long _CLASS_NAME_ID = RandomTestUtil.randomLong();

	private static final long _OBJECT_ENTRY_ID = RandomTestUtil.randomLong();

	private final ObjectEntryModelListener _objectEntryModelListener =
		new ObjectEntryModelListener();
	private final Portal _portal = Mockito.mock(Portal.class);

}