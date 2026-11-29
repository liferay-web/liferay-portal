/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.change.tracking.spi.listener.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.change.tracking.model.CTCollection;
import com.liferay.change.tracking.service.CTCollectionLocalService;
import com.liferay.change.tracking.service.CTCollectionService;
import com.liferay.change.tracking.spi.listener.CTEventListener;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.field.builder.TextObjectFieldBuilder;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.test.util.ObjectDefinitionTestUtil;
import com.liferay.petra.io.StreamUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.test.util.CompanyConfigurationTemporarySwapper;
import com.liferay.portal.kernel.change.tracking.CTCollectionThreadLocal;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.LayoutSetLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import com.sun.net.httpserver.HttpServer;

import java.io.InputStream;
import java.io.Serializable;

import java.net.InetSocketAddress;

import java.util.Collections;
import java.util.TreeMap;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Gianmarco Brunialti Masera
 */
@RunWith(Arquillian.class)
public class CDNCTEventListenerTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_httpServer = HttpServer.create(
			new InetSocketAddress("127.0.0.1", 0), 0);

		_httpServer.createContext(
			"/purge",
			httpExchange -> {
				try (InputStream inputStream = httpExchange.getRequestBody()) {
					_bodies.add(
						new String(StreamUtil.toByteArray(inputStream)));
				}

				httpExchange.sendResponseHeaders(200, -1);

				httpExchange.close();
			});

		_httpServer.start();
	}

	@After
	public void tearDown() {
		_httpServer.stop(0);
	}

	@FeatureFlag("LPD-107638")
	@Test
	@TestInfo("LPD-115753")
	public void testAddObjectEntryWithCTCollection() throws Exception {
		_objectDefinition = ObjectDefinitionTestUtil.publishObjectDefinition(
			Collections.singletonList(
				new TextObjectFieldBuilder(
				).labelMap(
					RandomTestUtil.randomLocaleStringMap()
				).name(
					"name"
				).build()),
			ObjectDefinitionConstants.SCOPE_SITE);

		try (CompanyConfigurationTemporarySwapper
				cdnCompanyConfigurationTemporarySwapper =
					_getCDNCompanyConfigurationTemporarySwapper()) {

			CTCollection ctCollection = _addCTCollection();

			try (SafeCloseable safeCloseable =
					CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
						ctCollection.getCtCollectionId())) {

				ObjectEntry objectEntry =
					_objectEntryLocalService.addObjectEntry(
						_group.getGroupId(), TestPropsValues.getUserId(),
						_objectDefinition.getObjectDefinitionId(), 0, null,
						HashMapBuilder.<String, Serializable>put(
							"name", RandomTestUtil.randomString()
						).build(),
						ServiceContextTestUtil.getServiceContext(
							_group.getGroupId(), TestPropsValues.getUserId()));

				_assertPurge(_getObjectEntryCacheTags(objectEntry));
			}
		}
	}

	@FeatureFlag("LPD-107638")
	@Test
	@TestInfo("LPD-115753")
	public void testOnBeforePublish() throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentPublishedLayout(
			_group, RandomTestUtil.randomString(),
			WorkflowConstants.STATUS_APPROVED);

		try (CompanyConfigurationTemporarySwapper
				cdnCompanyConfigurationTemporarySwapper =
					_getCDNCompanyConfigurationTemporarySwapper()) {

			CTCollection ctCollection = _addCTCollection();

			try (SafeCloseable safeCloseable =
					CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
						ctCollection.getCtCollectionId())) {

				Layout ctLayout = _layoutLocalService.getLayout(
					layout.getPlid());

				ctLayout.setTitle(RandomTestUtil.randomString());

				_layoutLocalService.updateLayout(ctLayout);
			}

			_assertNoPurge();

			_ctCollectionService.publishCTCollection(
				TestPropsValues.getUserId(), ctCollection.getCtCollectionId());

			_assertPurge("lfr-p" + layout.getPlid());

			ctCollection = _addCTCollection();

			try (SafeCloseable safeCloseable =
					CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
						ctCollection.getCtCollectionId())) {

				_layoutLocalService.updateName(
					_layoutLocalService.getLayout(layout.getPlid()),
					RandomTestUtil.randomString(),
					LocaleUtil.toLanguageId(LocaleUtil.getSiteDefault()));
			}

			_assertNoPurge();

			_ctCollectionService.publishCTCollection(
				TestPropsValues.getUserId(), ctCollection.getCtCollectionId());

			_assertPurge(
				"lfr-p" + layout.getPlid(), "lfr-s" + _group.getGroupId());

			ctCollection = _addCTCollection();

			try (SafeCloseable safeCloseable =
					CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
						ctCollection.getCtCollectionId())) {

				_layoutLocalService.deleteLayout(layout.getPlid());
			}

			_assertNoPurge();

			_ctCollectionService.publishCTCollection(
				TestPropsValues.getUserId(), ctCollection.getCtCollectionId());

			_assertPurge(
				"lfr-p" + layout.getPlid(), "lfr-s" + _group.getGroupId());

			Assert.assertNull(
				_layoutLocalService.fetchLayout(layout.getPlid()));
		}
	}

	@FeatureFlag("LPD-107638")
	@Test
	@TestInfo("LPD-115753")
	public void testOnBeforePublishWithFailure() throws Exception {
		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		try (CompanyConfigurationTemporarySwapper
				cdnCompanyConfigurationTemporarySwapper =
					_getCDNCompanyConfigurationTemporarySwapper()) {

			CTCollection ctCollection = _addCTCollection();

			try (SafeCloseable safeCloseable =
					CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
						ctCollection.getCtCollectionId())) {

				_layoutLocalService.updateName(
					_layoutLocalService.getLayout(layout.getPlid()),
					RandomTestUtil.randomString(),
					LocaleUtil.toLanguageId(LocaleUtil.getSiteDefault()));
			}

			CountDownLatch countDownLatch = new CountDownLatch(1);

			Bundle bundle = FrameworkUtil.getBundle(
				CDNCTEventListenerTest.class);

			BundleContext bundleContext = bundle.getBundleContext();

			ServiceRegistration<CTEventListener> serviceRegistration =
				bundleContext.registerService(
					CTEventListener.class,
					new CTEventListener() {

						@Override
						public void onAfterPublish(long ctCollectionId) {
							countDownLatch.countDown();

							throw new IllegalStateException();
						}

					},
					null);

			try {
				_ctCollectionService.publishCTCollection(
					TestPropsValues.getUserId(),
					ctCollection.getCtCollectionId());

				Assert.assertTrue(countDownLatch.await(30, TimeUnit.SECONDS));
			}
			finally {
				serviceRegistration.unregister();
			}

			_assertNoPurge();

			Layout productionLayout = _layoutLocalService.getLayout(
				layout.getPlid());

			Assert.assertEquals(layout.getName(), productionLayout.getName());
		}
	}

	@FeatureFlag("LPD-107638")
	@Test
	@TestInfo("LPD-115753")
	public void testOnBeforePublishWithVirtualHost() throws Exception {
		try (CompanyConfigurationTemporarySwapper
				cdnCompanyConfigurationTemporarySwapper =
					_getCDNCompanyConfigurationTemporarySwapper()) {

			CTCollection ctCollection = _addCTCollection();

			try (SafeCloseable safeCloseable =
					CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
						ctCollection.getCtCollectionId())) {

				_layoutSetLocalService.updateVirtualHosts(
					_group.getGroupId(), false,
					new TreeMap<>(
						HashMapBuilder.put(
							StringUtil.toLowerCase(
								RandomTestUtil.randomString() + ".com"),
							StringPool.BLANK
						).build()));
			}

			_assertNoPurge();

			_ctCollectionService.publishCTCollection(
				TestPropsValues.getUserId(), ctCollection.getCtCollectionId());

			_assertPurge("lfr-s" + _group.getGroupId());

			ctCollection = _addCTCollection();

			try (SafeCloseable safeCloseable =
					CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
						ctCollection.getCtCollectionId())) {

				_layoutSetLocalService.updateVirtualHosts(
					_group.getGroupId(), false, new TreeMap<>());
			}

			_assertNoPurge();

			_ctCollectionService.publishCTCollection(
				TestPropsValues.getUserId(), ctCollection.getCtCollectionId());

			_assertPurge("lfr-s" + _group.getGroupId());
		}
	}

	private CTCollection _addCTCollection() throws Exception {
		return _ctCollectionLocalService.addCTCollection(
			null, TestPropsValues.getCompanyId(), TestPropsValues.getUserId(),
			0, RandomTestUtil.randomString(), null);
	}

	private void _assertNoPurge() throws Exception {
		Assert.assertNull(_bodies.poll(2, TimeUnit.SECONDS));
	}

	private void _assertPurge(String... cacheTags) throws Exception {
		String body = _bodies.poll(30, TimeUnit.SECONDS);

		Assert.assertNotNull(body);

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject(body);

		Assert.assertEquals(
			SetUtil.fromArray(cacheTags),
			SetUtil.fromList(
				JSONUtil.toStringList(jsonObject.getJSONArray("tags"))));

		_assertNoPurge();
	}

	private CompanyConfigurationTemporarySwapper
			_getCDNCompanyConfigurationTemporarySwapper()
		throws Exception {

		InetSocketAddress inetSocketAddress = _httpServer.getAddress();

		return new CompanyConfigurationTemporarySwapper(
			TestPropsValues.getCompanyId(),
			"com.liferay.cdn.configuration.CDNConfiguration",
			HashMapDictionaryBuilder.<String, Object>put(
				"coalesceWindowMs", 100L
			).put(
				"enabled", true
			).put(
				"endpoint",
				StringBundler.concat(
					"http://127.0.0.1:", inetSocketAddress.getPort(), "/purge")
			).put(
				"providerKey", "custom"
			).build());
	}

	private String[] _getObjectEntryCacheTags(ObjectEntry objectEntry) {
		return new String[] {
			"lfr-o" + objectEntry.getObjectEntryId(),
			StringBundler.concat(
				"lfr-l", objectEntry.getGroupId(), "-",
				_portal.getClassNameId(objectEntry.getModelClassName())),
			"lfr-x" + objectEntry.getGroupId()
		};
	}

	private final BlockingQueue<String> _bodies = new LinkedBlockingQueue<>();

	@Inject
	private CTCollectionLocalService _ctCollectionLocalService;

	@Inject
	private CTCollectionService _ctCollectionService;

	@DeleteAfterTestRun
	private Group _group;

	private HttpServer _httpServer;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private LayoutSetLocalService _layoutSetLocalService;

	@DeleteAfterTestRun
	private ObjectDefinition _objectDefinition;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	@Inject
	private Portal _portal;

}