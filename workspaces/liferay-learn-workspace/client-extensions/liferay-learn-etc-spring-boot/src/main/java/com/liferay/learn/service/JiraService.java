/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.learn.service;

import com.liferay.client.extension.util.spring.boot3.service.BaseService;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import org.json.JSONArray;
import org.json.JSONObject;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * @author Jenny Chen
 * @author Caleb Hall
 */
@Component
public class JiraService extends BaseService {

	public int calculateStartAt(int page, int pageSize) {
		return (page - 1) * pageSize;
	}

	@CacheEvict(allEntries = true, value = "affectedVersions")
	@Scheduled(
		cron = "${liferay.learn.jira.service.affected.versions.cache.eviction.cron}"
	)
	public void evictAffectedVersionsCache() throws Exception {
	}

	@CacheEvict(
		allEntries = true, value = {"componentNames", "issueIds", "issues"}
	)
	@Scheduled(
		cron = "${liferay.learn.jira.service.issues.cache.eviction.cron}"
	)
	public void evictIssuesCache() throws Exception {
	}

	@Cacheable("affectedVersions")
	public JSONArray getAffectedVersionsJSONArray() throws Exception {
		try {
			StringBundler sb = new StringBundler(7);

			sb.append("project = '");
			sb.append(_jiraSecurityVulnerabilityProject);
			sb.append("' AND ");
			sb.append(
				_toJQLCustomField(
					_jiraSecurityVulnerabilityFieldPublishingStatus));
			sb.append(" = 'Ready for Publishing' AND ");
			sb.append(
				_toJQLCustomField(
					_jiraSecurityVulnerabilityFieldPartnerPublishingDate));
			sb.append(" <= now()");

			String nextPageToken = StringPool.BLANK;
			String[] returnFields = {_FIELD_VERSIONS};

			Set<String> affectedVersions = new TreeSet<>();

			while (true) {
				JSONObject searchJSONObject = searchJSONObject(
					null, sb.toString(), 100, nextPageToken, returnFields);

				JSONArray issuesJSONArray = searchJSONObject.getJSONArray(
					"issues");

				for (int i = 0; i < issuesJSONArray.length(); i++) {
					JSONObject issueJSONObject = issuesJSONArray.getJSONObject(
						i);

					JSONObject fieldsJSONObject = issueJSONObject.getJSONObject(
						"fields");

					JSONArray versionsJSONArray = fieldsJSONObject.getJSONArray(
						"versions");

					for (int j = 0; j < versionsJSONArray.length(); j++) {
						JSONObject versionJSONObject =
							versionsJSONArray.getJSONObject(j);

						affectedVersions.add(
							versionJSONObject.optString("name"));
					}
				}

				nextPageToken = searchJSONObject.optString("nextPageToken");

				if (Validator.isNull(nextPageToken)) {
					break;
				}
			}

			return new JSONArray(affectedVersions);
		}
		catch (Exception exception) {
			_log.error("Unable to get affected versions", exception);
		}

		return null;
	}

	@Cacheable("componentNames")
	public Set<String> getComponentNames(String jql) throws Exception {
		long[] issueIds = getIssueIds(jql);

		List<Callable<JSONObject>> callables = new ArrayList<>();

		for (int i = 0; i < issueIds.length; i += _COMPONENT_NAMES_PAGE_SIZE) {
			long[] pageIssueIds = Arrays.copyOfRange(
				issueIds, i,
				Math.min(i + _COMPONENT_NAMES_PAGE_SIZE, issueIds.length));

			callables.add(
				() -> searchJSONObject(
					null,
					"id in (" + StringUtil.merge(pageIssueIds, ", ") + ")",
					pageIssueIds.length, null, _FIELD_COMPONENTS));
		}

		Set<String> componentNames = new HashSet<>();

		ExecutorService executorService = Executors.newFixedThreadPool(
			_COMPONENT_NAMES_THREAD_COUNT);

		try {
			List<Future<JSONObject>> futures = executorService.invokeAll(
				callables);

			for (Future<JSONObject> future : futures) {
				JSONObject searchJSONObject = future.get();

				JSONArray issuesJSONArray = searchJSONObject.getJSONArray(
					"issues");

				for (int i = 0; i < issuesJSONArray.length(); i++) {
					JSONObject issueJSONObject = issuesJSONArray.getJSONObject(i);

					JSONObject fieldsJSONObject = issueJSONObject.getJSONObject(
						"fields");

					JSONArray componentsJSONArray =
						fieldsJSONObject.optJSONArray(_FIELD_COMPONENTS);

					if (componentsJSONArray == null) {
						continue;
					}

					for (int j = 0; j < componentsJSONArray.length(); j++) {
						JSONObject componentJSONObject =
							componentsJSONArray.getJSONObject(j);

						componentNames.add(componentJSONObject.getString("name"));
					}
				}
			}
		}
		finally {
			executorService.shutdownNow();
		}

		return componentNames;
	}

	@Cacheable("issueIds")
	public long[] getIssueIds(String jql) throws Exception {
		List<Long> issueIds = new ArrayList<>();

		String nextPageToken = null;

		do {
			JSONObject searchJSONObject = searchJSONObject(
				null, jql, _ISSUE_IDS_PAGE_SIZE, nextPageToken, "id");

			JSONArray issuesJSONArray = searchJSONObject.getJSONArray("issues");

			for (int i = 0; i < issuesJSONArray.length(); i++) {
				JSONObject issueJSONObject = issuesJSONArray.getJSONObject(i);

				issueIds.add(issueJSONObject.getLong("id"));
			}

			nextPageToken = searchJSONObject.optString("nextPageToken");
		}
		while (Validator.isNotNull(nextPageToken));

		return ArrayUtil.toLongArray(issueIds);
	}

	public JSONObject getIssueJSONObject(String issueKey) throws Exception {
		try {
			JSONObject issueJSONObject = new JSONObject(
				get(
					_getCredentials(),
					UriComponentsBuilder.fromUriString(
						StringBundler.concat(
							_jiraURL, _URL_REST_API_3, "/issue/", issueKey)
					).queryParam(
						"expand", "renderedFields"
					).build(
					).toUri()));

			return _transformIssueJSONObject(issueJSONObject);
		}
		catch (Exception exception) {
			if (_log.isWarnEnabled()) {
				_log.warn(
					"Unable to get Jira issue with key " + issueKey, exception);
			}
		}

		return null;
	}

	@Cacheable("issues")
	public List<JSONObject> search(
			boolean earlyPublishAccess, String[] filterAffectedVersions,
			String[] filterCategories, String[] filterClassifications,
			String[] filterFixVersions, String[] filterSeverities,
			String keywords, String sortOrder)
		throws Exception {

		List<JSONObject> jsonObjects = new ArrayList<>();

		StringBundler sb = new StringBundler(47);

		sb.append("project = '");
		sb.append(_jiraSecurityVulnerabilityProject);
		sb.append("' AND ");
		sb.append(
			_toJQLCustomField(_jiraSecurityVulnerabilityFieldPublishingStatus));
		sb.append(" = 'Ready for Publishing'");

		if (earlyPublishAccess) {
			sb.append(" AND ");
			sb.append(
				_toJQLCustomField(
					_jiraSecurityVulnerabilityFieldPartnerPublishingDate));
			sb.append(" <= now()");
		}
		else {
			sb.append(" AND ");
			sb.append(
				_toJQLCustomField(
					_jiraSecurityVulnerabilityFieldCustomerPublishingDate));
			sb.append(" <= now()");
		}

		if (ArrayUtil.isNotEmpty(filterAffectedVersions)) {
			sb.append(" AND affectedVersion in (");
			sb.append(_toJQLValues(filterAffectedVersions));
			sb.append(")");
		}

		if (ArrayUtil.isNotEmpty(filterCategories)) {
			sb.append(" AND ");
			sb.append(
				_toJQLCustomField(_jiraSecurityVulnerabilityFieldCategories));
			sb.append(" in (");
			sb.append(_toJQLValues(filterCategories));
			sb.append(")");
		}

		if (ArrayUtil.isNotEmpty(filterClassifications)) {
			sb.append(" AND ");
			sb.append(
				_toJQLCustomField(
					_jiraSecurityVulnerabilityFieldIssueClassification));
			sb.append(" in (");
			sb.append(_toJQLValues(filterClassifications));
			sb.append(")");
		}

		if (ArrayUtil.isNotEmpty(filterFixVersions)) {
			sb.append(" AND ");
			sb.append(
				_toJQLCustomField(_jiraSecurityVulnerabilityFieldFixVersions));
			sb.append(" in (");
			sb.append(_toJQLValues(filterFixVersions));
			sb.append(")");
		}

		if (ArrayUtil.isNotEmpty(filterSeverities)) {
			sb.append(" AND ");
			sb.append(
				_toJQLCustomField(_jiraSecurityVulnerabilityFieldSeverity));
			sb.append(" in (");
			sb.append(_toJQLValues(filterSeverities));
			sb.append(")");
		}

		if (Validator.isNotNull(keywords)) {
			sb.append(" AND (");
			sb.append(
				_toJQLCustomField(
					_jiraSecurityVulnerabilityFieldCustomerPortalSummary));
			sb.append(" ~ ");
			sb.append(_toJQLValue(keywords));
			sb.append(" OR ");
			sb.append(_toJQLCustomField(_jiraSecurityVulnerabilityFieldCVEIds));
			sb.append(" ~ ");
			sb.append(_toJQLValue(keywords));
			sb.append(")");
		}

		sb.append(" ORDER BY ");

		if (earlyPublishAccess) {
			sb.append(
				_toJQLCustomField(
					_jiraSecurityVulnerabilityFieldPartnerPublishingDate));
		}
		else {
			sb.append(
				_toJQLCustomField(
					_jiraSecurityVulnerabilityFieldCustomerPublishingDate));
		}

		sb.append(" ");
		sb.append(sortOrder);
		sb.append(", ");
		sb.append(_toJQLCustomField(_jiraSecurityVulnerabilityFieldSeverity));
		sb.append(" ASC");

		String nextPageToken = StringPool.BLANK;
		String[] returnFields = {
			_FIELD_COMPONENTS, _FIELD_ISSUE_KEY, _FIELD_VERSIONS,
			_jiraSecurityVulnerabilityFieldAffectedVersionsDetails,
			_jiraSecurityVulnerabilityFieldAffects,
			_jiraSecurityVulnerabilityFieldCategories,
			_jiraSecurityVulnerabilityFieldCustomerPortalDescription,
			_jiraSecurityVulnerabilityFieldCustomerPortalSummary,
			_jiraSecurityVulnerabilityFieldCustomerPublishingDate,
			_jiraSecurityVulnerabilityFieldCVEIds,
			_jiraSecurityVulnerabilityFieldCVSSBaseScore,
			_jiraSecurityVulnerabilityFieldCVSSVectorString,
			_jiraSecurityVulnerabilityFieldCWEIds,
			_jiraSecurityVulnerabilityFieldFixVersions,
			_jiraSecurityVulnerabilityFieldIssueClassification,
			_jiraSecurityVulnerabilityFieldPartnerPublishingDate,
			_jiraSecurityVulnerabilityFieldPublishingStatus,
			_jiraSecurityVulnerabilityFieldSeverity
		};

		while (true) {
			JSONObject searchJSONObject = searchJSONObject(
				"renderedFields", sb.toString(), 100, nextPageToken,
				returnFields);

			JSONArray issuesJSONArray = searchJSONObject.getJSONArray("issues");

			for (int i = 0; i < issuesJSONArray.length(); i++) {
				jsonObjects.add(
					_transformIssueJSONObject(
						issuesJSONArray.getJSONObject(i)));
			}

			nextPageToken = searchJSONObject.optString("nextPageToken");

			if (Validator.isNull(nextPageToken)) {
				break;
			}
		}

		return jsonObjects;
	}

	public JSONObject searchJSONObject(
			String expand, String jql, int maxResults, String nextPageToken,
			String... fields)
		throws Exception {

		JSONObject jsonObject = new JSONObject(
		).put(
			"fields", new JSONArray(fields)
		).put(
			"jql", jql
		).put(
			"maxResults", maxResults
		);

		if (Validator.isNotNull(expand)) {
			jsonObject.put("expand", expand);
		}

		if (Validator.isNotNull(nextPageToken)) {
			jsonObject.put("nextPageToken", nextPageToken);
		}

		return new JSONObject(
			post(
				_getCredentials(), jsonObject.toString(),
				UriComponentsBuilder.fromUriString(
					StringBundler.concat(
						_jiraURL, _URL_REST_API_3, "/search/jql")
				).build(
				).toUri()));
	}

	private JSONArray _flattenJSONArray(JSONArray jsonArray) {
		if (jsonArray == null) {
			return new JSONArray();
		}

		JSONArray flattenedJSONArray = new JSONArray();

		for (int i = 0; i < jsonArray.length(); i++) {
			JSONObject itemJSONObject = jsonArray.getJSONObject(i);

			String name = itemJSONObject.optString("name");

			if (Validator.isNotNull(name)) {
				flattenedJSONArray.put(name);
			}

			String value = itemJSONObject.optString("value");

			if (Validator.isNull(value)) {
				continue;
			}

			flattenedJSONArray.put(value);
		}

		return flattenedJSONArray;
	}

	private String _getAssetObjectFieldId(JSONArray jsonArray) {
		if ((jsonArray != null) && (jsonArray.length() > 0)) {
			JSONObject assetJSONObject = jsonArray.getJSONObject(0);

			return assetJSONObject.getString("id");
		}

		return null;
	}

	private String _getCredentials() {
		String jiraUserNameAndJiraAPIToken =
			_jiraAPIEmailAddress + StringPool.COLON + _jiraAPIToken;

		Base64.Encoder encoder = Base64.getEncoder();

		return "Basic " +
			encoder.encodeToString(jiraUserNameAndJiraAPIToken.getBytes());
	}

	private String _getJSONObjectFieldValue(JSONObject jsonObject, String key) {
		if (jsonObject != null) {
			return jsonObject.optString(key);
		}

		return null;
	}

	private String _toJQLCustomField(String customField) {
		int index = customField.indexOf(StringPool.UNDERLINE);

		return "cf[" + customField.substring(index + 1) + "]";
	}

	private String _toJQLValue(String value) {
		value = value.replace("\\", "\\\\");

		return StringPool.QUOTE + value.replace("\"", "\\\"") +
			StringPool.QUOTE;
	}

	private String _toJQLValues(String[] values) {
		List<String> jqlValues = new ArrayList<>();

		for (String value : values) {
			jqlValues.add(_toJQLValue(value));
		}

		return String.join(", ", jqlValues);
	}

	private JSONObject _transformIssueFieldsJSONObject(
		JSONObject issueFieldsJSONObject,
		JSONObject issueRenderedFieldsJSONObject) {

		JSONObject transformedFieldsJSONObject = new JSONObject();

		if (issueFieldsJSONObject != null) {
			transformedFieldsJSONObject.put(
				"affectedVersions",
				_flattenJSONArray(
					issueFieldsJSONObject.optJSONArray(_FIELD_VERSIONS))
			).put(
				"affectedVersionsDetails",
				issueFieldsJSONObject.optString(
					_jiraSecurityVulnerabilityFieldAffectedVersionsDetails)
			).put(
				"affects",
				issueFieldsJSONObject.optString(
					_jiraSecurityVulnerabilityFieldAffects)
			).put(
				"categories",
				_flattenJSONArray(
					issueFieldsJSONObject.optJSONArray(
						_jiraSecurityVulnerabilityFieldCategories))
			).put(
				"components",
				_flattenJSONArray(
					issueFieldsJSONObject.optJSONArray(_FIELD_COMPONENTS))
			).put(
				"customerPortalSummary",
				issueFieldsJSONObject.optString(
					_jiraSecurityVulnerabilityFieldCustomerPortalSummary)
			).put(
				"customerPublishingDate",
				issueFieldsJSONObject.optString(
					_jiraSecurityVulnerabilityFieldCustomerPublishingDate)
			).put(
				"cveIds",
				issueFieldsJSONObject.optString(
					_jiraSecurityVulnerabilityFieldCVEIds)
			).put(
				"cvssBaseScore",
				issueFieldsJSONObject.optString(
					_jiraSecurityVulnerabilityFieldCVSSBaseScore)
			).put(
				"cvssVectorString",
				issueFieldsJSONObject.optString(
					_jiraSecurityVulnerabilityFieldCVSSVectorString)
			).put(
				"cweIds",
				issueFieldsJSONObject.optString(
					_jiraSecurityVulnerabilityFieldCWEIds)
			).put(
				"fixVersions",
				_flattenJSONArray(
					issueFieldsJSONObject.optJSONArray(
						_jiraSecurityVulnerabilityFieldFixVersions))
			).put(
				"issueClassification",
				_getJSONObjectFieldValue(
					issueFieldsJSONObject.optJSONObject(
						_jiraSecurityVulnerabilityFieldIssueClassification),
					"value")
			).put(
				"organization",
				_getAssetObjectFieldId(
					issueFieldsJSONObject.optJSONArray(
						_jiraSupportHCFieldOrganization))
			).put(
				"partnerPublishingDate",
				issueFieldsJSONObject.optString(
					_jiraSecurityVulnerabilityFieldPartnerPublishingDate)
			).put(
				"publishingStatus",
				_getJSONObjectFieldValue(
					issueFieldsJSONObject.optJSONObject(
						_jiraSecurityVulnerabilityFieldPublishingStatus),
					"value")
			).put(
				"severity",
				_getJSONObjectFieldValue(
					issueFieldsJSONObject.optJSONObject(
						_jiraSecurityVulnerabilityFieldSeverity),
					"value")
			).put(
				"status",
				_getJSONObjectFieldValue(
					issueFieldsJSONObject.optJSONObject("status"), "name")
			);
		}

		if (issueRenderedFieldsJSONObject != null) {
			transformedFieldsJSONObject.put(
				"customerPortalDescription",
				issueRenderedFieldsJSONObject.optString(
					_jiraSecurityVulnerabilityFieldCustomerPortalDescription));
		}

		return transformedFieldsJSONObject;
	}

	private JSONObject _transformIssueJSONObject(JSONObject issueJSONObject) {
		return new JSONObject(
		).put(
			"fields",
			_transformIssueFieldsJSONObject(
				issueJSONObject.optJSONObject("fields"),
				issueJSONObject.optJSONObject("renderedFields"))
		).put(
			"key", issueJSONObject.getString(_FIELD_ISSUE_KEY)
		);
	}

	private static final int _COMPONENT_NAMES_PAGE_SIZE = 100;

	private static final int _COMPONENT_NAMES_THREAD_COUNT = 8;

	private static final String _FIELD_COMPONENTS = "components";

	private static final String _FIELD_ISSUE_KEY = "key";

	private static final String _FIELD_VERSIONS = "versions";

	private static final int _ISSUE_IDS_PAGE_SIZE = 5000;

	private static final String _URL_REST_API_3 = "/rest/api/3";

	private static final Log _log = LogFactory.getLog(JiraService.class);

	@Value("${liferay.learn.jira.api.email.address}")
	private String _jiraAPIEmailAddress;

	@Value("${liferay.learn.jira.api.token}")
	private String _jiraAPIToken;

	@Value(
		"${liferay.learn.jira.security.vulnerability.field.affected.versions." +
			"details}"
	)
	private String _jiraSecurityVulnerabilityFieldAffectedVersionsDetails;

	@Value("${liferay.learn.jira.security.vulnerability.field.affects}")
	private String _jiraSecurityVulnerabilityFieldAffects;

	@Value("${liferay.learn.jira.security.vulnerability.field.cve.ids}")
	private String _jiraSecurityVulnerabilityFieldCVEIds;

	@Value("${liferay.learn.jira.security.vulnerability.field.cvss.base.score}")
	private String _jiraSecurityVulnerabilityFieldCVSSBaseScore;

	@Value(
		"${liferay.learn.jira.security.vulnerability.field.cvss.vector.string}"
	)
	private String _jiraSecurityVulnerabilityFieldCVSSVectorString;

	@Value("${liferay.learn.jira.security.vulnerability.field.cwe.ids}")
	private String _jiraSecurityVulnerabilityFieldCWEIds;

	@Value("${liferay.learn.jira.security.vulnerability.field.categories}")
	private String _jiraSecurityVulnerabilityFieldCategories;

	@Value(
		"${liferay.learn.jira.security.vulnerability.field.customer.portal." +
			"description}"
	)
	private String _jiraSecurityVulnerabilityFieldCustomerPortalDescription;

	@Value(
		"${liferay.learn.jira.security.vulnerability.field.customer.portal." +
			"summary}"
	)
	private String _jiraSecurityVulnerabilityFieldCustomerPortalSummary;

	@Value(
		"${liferay.learn.jira.security.vulnerability.field.customer." +
			"publishing.date}"
	)
	private String _jiraSecurityVulnerabilityFieldCustomerPublishingDate;

	@Value("${liferay.learn.jira.security.vulnerability.field.fix.versions}")
	private String _jiraSecurityVulnerabilityFieldFixVersions;

	@Value(
		"${liferay.learn.jira.security.vulnerability.field.issue." +
			"classification}"
	)
	private String _jiraSecurityVulnerabilityFieldIssueClassification;

	@Value(
		"${liferay.learn.jira.security.vulnerability.field.partner." +
			"publishing.date}"
	)
	private String _jiraSecurityVulnerabilityFieldPartnerPublishingDate;

	@Value(
		"${liferay.learn.jira.security.vulnerability.field.publishing.status}"
	)
	private String _jiraSecurityVulnerabilityFieldPublishingStatus;

	@Value("${liferay.learn.jira.security.vulnerability.field.severity}")
	private String _jiraSecurityVulnerabilityFieldSeverity;

	@Value("${liferay.learn.jira.security.vulnerability.project}")
	private String _jiraSecurityVulnerabilityProject;

	@Value("${liferay.learn.jira.support.hc.field.organization}")
	private String _jiraSupportHCFieldOrganization;

	@Value("${liferay.learn.jira.url}")
	private String _jiraURL;

}