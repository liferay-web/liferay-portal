/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.learn;

import com.liferay.client.extension.util.spring.boot3.BaseRestController;
import com.liferay.client.extension.util.spring.boot3.client.LiferayOAuth2AccessTokenManager;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.TreeMapBuilder;
import com.liferay.portal.kernel.util.Validator;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.json.JSONArray;
import org.json.JSONObject;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * @author Caleb Hall
 * @author Francesco Acciaro
 */
@RequestMapping("/object/action/friendly/url")
@RestController
public class ObjectActionFriendlyURLRestController extends BaseRestController {

	@PostMapping
	public ResponseEntity<String> post(
		@AuthenticationPrincipal Jwt jwt, @RequestBody String json) {

		JSONObject jsonObject = new JSONObject(json);

		String objectDefinitionName = _getObjectDefinitionName(jsonObject);

		ObjectNode objectNode = _objectNodes.get(objectDefinitionName);

		JSONObject objectEntryJSONObject = new JSONObject(
			get(
				_getAuthorization(),
				UriComponentsBuilder.fromPath(
					objectNode.getRESTPath() + StringPool.SLASH +
						jsonObject.getLong("classPK")
				).queryParam(
					"nestedFields",
					StringUtil.merge(
						TransformUtil.transform(
							_objectNodes.values(),
							ObjectNode::getParentRelationshipName))
				).queryParam(
					"nestedFieldsDepth", 2
				).build(
				).toUri()));

		Map<String, JSONArray> batchJSONArrays = new HashMap<>();

		_addToBatchJSONArrays(
			batchJSONArrays, objectDefinitionName, objectEntryJSONObject,
			_getParentFriendlyURLPath(objectEntryJSONObject, objectNode));

		for (Map.Entry<String, JSONArray> entry : batchJSONArrays.entrySet()) {
			put(
				_getAuthorization(), String.valueOf(entry.getValue()),
				UriComponentsBuilder.fromPath(
					entry.getKey() + "/batch"
				).queryParam(
					"updateStrategy", "PARTIAL_UPDATE"
				).build(
				).toUri());
		}

		return new ResponseEntity<>(json, HttpStatus.OK);
	}

	private void _addToBatchJSONArrays(
		Map<String, JSONArray> batchJSONArrays, String objectDefinitionName,
		JSONObject objectEntryJSONObject, String parentFriendlyURLPath) {

		ObjectNode objectNode = _objectNodes.get(objectDefinitionName);

		JSONArray batchJSONArray = batchJSONArrays.computeIfAbsent(
			objectNode.getRESTPath(), restPath -> new JSONArray());

		String friendlyURLPath = _getFriendlyURLPath(
			objectEntryJSONObject, parentFriendlyURLPath);

		batchJSONArray.put(
			new JSONObject(
			).put(
				"friendlyUrlPath_i18n",
				new JSONObject(
				).put(
					objectEntryJSONObject.getString("defaultLanguageId"),
					friendlyURLPath
				)
			).put(
				"id", objectEntryJSONObject.getLong("id")
			).put(
				"status", objectEntryJSONObject.getJSONObject("status")
			));

		for (String childObjectDefinitionName :
				_getChildObjectDefinitionNames(objectDefinitionName)) {

			ObjectNode childObjectNode = _objectNodes.get(
				childObjectDefinitionName);

			JSONArray childObjectEntriesJSONArray =
				objectEntryJSONObject.getJSONArray(
					childObjectNode.getParentRelationshipName());

			for (int i = 0; i < childObjectEntriesJSONArray.length(); i++) {
				_addToBatchJSONArrays(
					batchJSONArrays, childObjectDefinitionName,
					childObjectEntriesJSONArray.getJSONObject(i),
					friendlyURLPath);
			}
		}
	}

	private String _getAuthorization() {
		return _liferayOAuth2AccessTokenManager.getAuthorization(
			"liferay-learn-etc-spring-boot-oahs");
	}

	private List<String> _getChildObjectDefinitionNames(
		String objectDefinitionName) {

		return TransformUtil.transform(
			_objectNodes.entrySet(),
			entry -> {
				ObjectNode objectNode = entry.getValue();

				if (!Objects.equals(
						objectDefinitionName,
						objectNode.getParentDefinitionName())) {

					return null;
				}

				return entry.getKey();
			});
	}

	private String _getFriendlyURLPath(
		JSONObject objectEntryJSONObject, String parentFriendlyURLPath) {

		String urlTitle = StringUtil.replace(
			objectEntryJSONObject.getString("title"), CharPool.SLASH,
			CharPool.DASH);

		if (Validator.isNull(urlTitle)) {
			urlTitle = objectEntryJSONObject.getString("externalReferenceCode");
		}

		if (Validator.isNull(parentFriendlyURLPath)) {
			return urlTitle;
		}

		return parentFriendlyURLPath + StringPool.SLASH + urlTitle;
	}

	private String _getObjectDefinitionName(JSONObject jsonObject) {
		for (String objectDefinitionName : _objectNodes.keySet()) {
			if (jsonObject.has("objectEntryDTO" + objectDefinitionName)) {
				return objectDefinitionName;
			}
		}

		return null;
	}

	private String _getParentFriendlyURLPath(
		JSONObject objectEntryJSONObject, ObjectNode objectNode) {

		if (objectNode.getParentDefinitionName() == null) {
			return StringPool.BLANK;
		}

		long parentObjectEntryId = objectEntryJSONObject.getLong(
			objectNode.getParentIdFieldName());

		if (parentObjectEntryId == 0) {
			return StringPool.BLANK;
		}

		ObjectNode parentObjectNode = _objectNodes.get(
			objectNode.getParentDefinitionName());

		JSONObject parentObjectEntryJSONObject = new JSONObject(
			get(
				_getAuthorization(),
				UriComponentsBuilder.fromPath(
					parentObjectNode.getRESTPath() + StringPool.SLASH +
						parentObjectEntryId
				).build(
				).toUri()));

		return parentObjectEntryJSONObject.getString("friendlyUrlPath");
	}

	private static final Map<String, ObjectNode> _objectNodes =
		TreeMapBuilder.put(
			"P2S3Course", new ObjectNode("/o/c/p2s3courses")
		).put(
			"P2S3Lesson",
			new ObjectNode(
				"P2S3Module", "r_p2s3ModuleToP2S3Lessons_c_p2s3ModuleId",
				"p2s3ModuleToP2S3Lessons", "/o/c/p2s3lessons")
		).put(
			"P2S3Module",
			new ObjectNode(
				"P2S3Course", "r_p2s3CourseToP2S3Modules_c_p2s3CourseId",
				"p2s3CourseToP2S3Modules", "/o/c/p2s3modules")
		).put(
			"P2S3Quiz",
			new ObjectNode(
				"P2S3Module", "r_p2s3ModuleToP2S3Quizzes_c_p2s3ModuleId",
				"p2s3ModuleToP2S3Quizzes", "/o/c/p2s3quizes")
		).build();

	@Autowired
	private LiferayOAuth2AccessTokenManager _liferayOAuth2AccessTokenManager;

	private static class ObjectNode {

		public ObjectNode(String restPath) {
			this(null, null, null, restPath);
		}

		public ObjectNode(
			String parentDefinitionName, String parentIdFieldName,
			String parentRelationshipName, String restPath) {

			_parentDefinitionName = parentDefinitionName;
			_parentIdFieldName = parentIdFieldName;
			_parentRelationshipName = parentRelationshipName;
			_restPath = restPath;
		}

		public String getParentDefinitionName() {
			return _parentDefinitionName;
		}

		public String getParentIdFieldName() {
			return _parentIdFieldName;
		}

		public String getParentRelationshipName() {
			return _parentRelationshipName;
		}

		public String getRESTPath() {
			return _restPath;
		}

		private final String _parentDefinitionName;
		private final String _parentIdFieldName;
		private final String _parentRelationshipName;
		private final String _restPath;

	}

}