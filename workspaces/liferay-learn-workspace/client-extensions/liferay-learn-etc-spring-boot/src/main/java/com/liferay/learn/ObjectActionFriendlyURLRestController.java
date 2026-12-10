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

		ObjectInfo objectInfo = _objectInfoMap.get(objectDefinitionName);

		JSONObject objectEntryJSONObject = new JSONObject(
			get(
				_getAuthorization(),
				UriComponentsBuilder.fromPath(
					objectInfo.getRESTPath() + StringPool.SLASH +
						jsonObject.getLong("classPK")
				).queryParam(
					"nestedFields",
					StringUtil.merge(
						TransformUtil.transform(
							_objectInfoMap.values(),
							ObjectInfo::getParentObjectRelationshipName))
				).queryParam(
					"nestedFieldsDepth", 2
				).build(
				).toUri()));

		Map<String, JSONArray> batchJSONArrays = new HashMap<>();

		_addToBatchJSONArrays(
			batchJSONArrays, objectDefinitionName, objectEntryJSONObject,
			_getParentFriendlyURLPath(objectEntryJSONObject, objectInfo));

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

		ObjectInfo objectInfo = _objectInfoMap.get(objectDefinitionName);

		JSONArray batchJSONArray = batchJSONArrays.computeIfAbsent(
			objectInfo.getRESTPath(), restPath -> new JSONArray());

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

			ObjectInfo childObjectInfo = _objectInfoMap.get(
				childObjectDefinitionName);

			JSONArray childObjectEntriesJSONArray =
				objectEntryJSONObject.getJSONArray(
					childObjectInfo.getParentObjectRelationshipName());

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
			_objectInfoMap.entrySet(),
			entry -> {
				ObjectInfo objectInfo = entry.getValue();

				if (!Objects.equals(
						objectDefinitionName,
						objectInfo.getParentObjectDefinitionName())) {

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
		for (String objectDefinitionName : _objectInfoMap.keySet()) {
			if (jsonObject.has("objectEntryDTO" + objectDefinitionName)) {
				return objectDefinitionName;
			}
		}

		return null;
	}

	private String _getParentFriendlyURLPath(
		JSONObject objectEntryJSONObject, ObjectInfo objectInfo) {

		if (objectInfo.getParentObjectDefinitionName() == null) {
			return StringPool.BLANK;
		}

		long parentObjectEntryId = objectEntryJSONObject.getLong(
			objectInfo.getParentObjectRelationshipFieldName());

		if (parentObjectEntryId == 0) {
			return StringPool.BLANK;
		}

		ObjectInfo parentObjectInfo = _objectInfoMap.get(
			objectInfo.getParentObjectDefinitionName());

		JSONObject parentObjectEntryJSONObject = new JSONObject(
			get(
				_getAuthorization(),
				UriComponentsBuilder.fromPath(
					parentObjectInfo.getRESTPath() + StringPool.SLASH +
						parentObjectEntryId
				).build(
				).toUri()));

		return parentObjectEntryJSONObject.getString("friendlyUrlPath");
	}

	private static final Map<String, ObjectInfo> _objectInfoMap =
		TreeMapBuilder.put(
			"P2S3Course", new ObjectInfo("/o/c/p2s3courses")
		).put(
			"P2S3Lesson",
			new ObjectInfo(
				"P2S3Module", "r_p2s3ModuleToP2S3Lessons_c_p2s3ModuleId",
				"p2s3ModuleToP2S3Lessons", "/o/c/p2s3lessons")
		).put(
			"P2S3Module",
			new ObjectInfo(
				"P2S3Course", "r_p2s3CourseToP2S3Modules_c_p2s3CourseId",
				"p2s3CourseToP2S3Modules", "/o/c/p2s3modules")
		).put(
			"P2S3Quiz",
			new ObjectInfo(
				"P2S3Module", "r_p2s3ModuleToP2S3Quizzes_c_p2s3ModuleId",
				"p2s3ModuleToP2S3Quizzes", "/o/c/p2s3quizes")
		).build();

	@Autowired
	private LiferayOAuth2AccessTokenManager _liferayOAuth2AccessTokenManager;

	private static class ObjectInfo {

		public ObjectInfo(String restPath) {
			this(null, null, null, restPath);
		}

		public ObjectInfo(
			String parentObjectDefinitionName,
			String parentObjectRelationshipFieldName,
			String parentObjectRelationshipName, String restPath) {

			_parentObjectDefinitionName = parentObjectDefinitionName;
			_parentObjectRelationshipFieldName =
				parentObjectRelationshipFieldName;
			_parentObjectRelationshipName = parentObjectRelationshipName;
			_restPath = restPath;
		}

		public String getParentObjectDefinitionName() {
			return _parentObjectDefinitionName;
		}

		public String getParentObjectRelationshipFieldName() {
			return _parentObjectRelationshipFieldName;
		}

		public String getParentObjectRelationshipName() {
			return _parentObjectRelationshipName;
		}

		public String getRESTPath() {
			return _restPath;
		}

		private final String _parentObjectDefinitionName;
		private final String _parentObjectRelationshipFieldName;
		private final String _parentObjectRelationshipName;
		private final String _restPath;

	}

}