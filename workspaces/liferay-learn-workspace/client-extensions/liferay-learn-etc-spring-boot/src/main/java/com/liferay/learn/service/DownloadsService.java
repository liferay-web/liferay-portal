/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.learn.service;

import com.liferay.client.extension.util.spring.boot3.client.LiferayOAuth2AccessTokenManager;
import com.liferay.client.extension.util.spring.boot3.service.BaseService;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;

import jakarta.annotation.PreDestroy;

import java.io.InputStream;

import java.net.URLEncoder;

import java.nio.charset.StandardCharsets;

import java.time.Duration;
import java.time.Instant;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import org.json.JSONArray;
import org.json.JSONObject;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * @author Caleb Hall
 */
@Component
public class DownloadsService extends BaseService {

	public JSONObject getDownloadFileJSONObject(long fileId) throws Exception {
		for (JSONObject downloadJSONObject : getDownloadJSONObjects()) {
			JSONArray fileGroupsJSONArray = downloadJSONObject.getJSONArray(
				"fileGroups");

			for (int i = 0; i < fileGroupsJSONArray.length(); i++) {
				JSONObject fileGroupJSONObject =
					fileGroupsJSONArray.getJSONObject(i);

				JSONArray filesJSONArray = fileGroupJSONObject.getJSONArray(
					"files");

				for (int j = 0; j < filesJSONArray.length(); j++) {
					JSONObject fileJSONObject = filesJSONArray.getJSONObject(j);

					if (fileJSONObject.getLong("id") == fileId) {
						return new JSONObject(
						).put(
							"download", downloadJSONObject
						).put(
							"file", fileJSONObject
						);
					}
				}
			}
		}

		return null;
	}

	public String getDownloadFileURL(String url) {
		if (!url.startsWith("/")) {
			return url;
		}

		int index = url.lastIndexOf('/');

		String fileName = StringUtil.replace(
			url.substring(index + 1), '+', ' ');

		String encodedFileName = StringUtil.replace(
			URLEncoder.encode(fileName, StandardCharsets.UTF_8), '+', "%20");

		return StringBundler.concat(
			_fileURL, url.substring(0, index + 1), encodedFileName);
	}

	public JSONObject getDownloadJSONObject(String urlTitle) throws Exception {
		for (JSONObject downloadJSONObject : getDownloadJSONObjects()) {
			if (urlTitle.equals(downloadJSONObject.optString("urlTitle"))) {
				return downloadJSONObject;
			}
		}

		return null;
	}

	public List<JSONObject> getDownloadJSONObjects() throws Exception {
		List<JSONObject> downloadJSONObjects = _downloadJSONObjects;

		if (downloadJSONObjects != null) {
			return downloadJSONObjects;
		}

		return _refreshDownloadJSONObjects();
	}

	public JSONObject getDownloadsJSONObject(
			String productKey, String fileTypeKey, int page, int pageSize)
		throws Exception {

		List<JSONObject> downloadJSONObjects = new ArrayList<>();

		for (JSONObject downloadJSONObject : getDownloadJSONObjects()) {
			if (!productKey.equals(downloadJSONObject.optString("product")) ||
				!_hasFileType(downloadJSONObject, fileTypeKey)) {

				continue;
			}

			downloadJSONObjects.add(downloadJSONObject);
		}

		pageSize = Math.min(Math.max(pageSize, 1), _MAX_PAGE_SIZE);

		int lastPage = Math.max(
			(downloadJSONObjects.size() + pageSize - 1) / pageSize, 1);

		page = Math.min(Math.max(page, 1), lastPage);

		int start = Math.min((page - 1) * pageSize, downloadJSONObjects.size());

		int end = Math.min(start + pageSize, downloadJSONObjects.size());

		return new JSONObject(
		).put(
			"items", new JSONArray(downloadJSONObjects.subList(start, end))
		).put(
			"page", page
		).put(
			"pageSize", pageSize
		).put(
			"totalCount", downloadJSONObjects.size()
		);
	}

	public JSONArray getProductsJSONArray() throws Exception {
		if (_productsJSONArray != null) {
			return _productsJSONArray;
		}

		try (InputStream inputStream =
				DownloadsService.class.getResourceAsStream(
					"/downloads/products.json")) {

			_productsJSONArray = new JSONArray(
				new String(inputStream.readAllBytes(), StandardCharsets.UTF_8));
		}

		return _productsJSONArray;
	}

	@PreDestroy
	public void preDestroy() {
		_executorService.shutdown();
	}

	@Scheduled(fixedDelay = 1, timeUnit = TimeUnit.MINUTES)
	public void refreshDownloadJSONObjects() {
		try {
			_refreshDownloadJSONObjects();
		}
		catch (Exception exception) {
			if (_log.isWarnEnabled()) {
				_log.warn("Unable to refresh downloads", exception);
			}
		}
	}

	private JSONObject _getDownloadJSONObject(
		JSONObject objectEntryJSONObject,
		List<JSONObject> fileObjectEntryJSONObjects,
		List<JSONObject> linkObjectEntryJSONObjects) {

		Map<String, JSONArray> filesJSONArrays = new LinkedHashMap<>();

		fileObjectEntryJSONObjects.sort(_priorityComparator);

		for (JSONObject fileObjectEntryJSONObject :
				fileObjectEntryJSONObjects) {

			JSONArray filesJSONArray = filesJSONArrays.computeIfAbsent(
				fileObjectEntryJSONObject.optString("groupName"),
				groupName -> new JSONArray());

			filesJSONArray.put(
				new JSONObject(
				).put(
					"id", fileObjectEntryJSONObject.getLong("id")
				).put(
					"md5", fileObjectEntryJSONObject.optString("md5")
				).put(
					"name", fileObjectEntryJSONObject.optString("name")
				).put(
					"otherDetails",
					fileObjectEntryJSONObject.optString("otherDetails")
				).put(
					"sha1", fileObjectEntryJSONObject.optString("sha1")
				).put(
					"sha512", fileObjectEntryJSONObject.optString("sha512")
				).put(
					"size", fileObjectEntryJSONObject.optString("size")
				).put(
					"url",
					getDownloadFileURL(
						fileObjectEntryJSONObject.optString("url"))
				));
		}

		JSONArray fileGroupsJSONArray = new JSONArray();

		for (Map.Entry<String, JSONArray> entry : filesJSONArrays.entrySet()) {
			fileGroupsJSONArray.put(
				new JSONObject(
				).put(
					"files", entry.getValue()
				).put(
					"name", entry.getKey()
				));
		}

		JSONArray linksJSONArray = new JSONArray();

		linkObjectEntryJSONObjects.sort(_priorityComparator);

		for (JSONObject linkObjectEntryJSONObject :
				linkObjectEntryJSONObjects) {

			linksJSONArray.put(
				new JSONObject(
				).put(
					"label", linkObjectEntryJSONObject.optString("label")
				).put(
					"url", linkObjectEntryJSONObject.optString("url")
				));
		}

		JSONArray fileTypesJSONArray = new JSONArray();

		JSONArray objectEntryFileTypesJSONArray =
			objectEntryJSONObject.optJSONArray("fileTypes");

		if (objectEntryFileTypesJSONArray != null) {
			for (int i = 0; i < objectEntryFileTypesJSONArray.length(); i++) {
				fileTypesJSONArray.put(
					_getKey(objectEntryFileTypesJSONArray.opt(i)));
			}
		}

		return new JSONObject(
		).put(
			"additionalNotes",
			objectEntryJSONObject.optString("additionalNotes")
		).put(
			"alertMessage", objectEntryJSONObject.optString("alertMessage")
		).put(
			"downloadNumber", objectEntryJSONObject.optLong("downloadNumber")
		).put(
			"fileGroups", fileGroupsJSONArray
		).put(
			"fileTypes", fileTypesJSONArray
		).put(
			"id", objectEntryJSONObject.getLong("id")
		).put(
			"links", linksJSONArray
		).put(
			"product", _getKey(objectEntryJSONObject.opt("product"))
		).put(
			"releaseDate", objectEntryJSONObject.optString("releaseDate")
		).put(
			"releaseKey", objectEntryJSONObject.optString("releaseKey")
		).put(
			"requiredAgreement",
			_getKey(objectEntryJSONObject.opt("requiredAgreement"))
		).put(
			"title", objectEntryJSONObject.optString("title")
		).put(
			"urlTitle", objectEntryJSONObject.optString("urlTitle")
		);
	}

	private String _getKey(Object object) {
		if (object instanceof JSONObject) {
			JSONObject jsonObject = (JSONObject)object;

			return jsonObject.optString("key");
		}

		if (object instanceof String) {
			return (String)object;
		}

		return "";
	}

	private List<JSONObject> _getObjectEntriesDownloadJSONObjects()
		throws Exception {

		String authorization =
			_liferayOAuth2AccessTokenManager.getAuthorization(
				"liferay-learn-etc-spring-boot-oahs");

		CompletableFuture<List<JSONObject>>
			fileObjectEntryJSONObjectsCompletableFuture =
				_getObjectEntryJSONObjectsCompletableFuture(
					authorization, "/o/c/p2s3downloadfiles", "groupName", "id",
					"md5", "name", "otherDetails", "priority",
					"r_p2s3DownloadToP2S3DownloadFiles_c_p2s3DownloadId",
					"sha1", "sha512", "size", "url");
		CompletableFuture<List<JSONObject>>
			linkObjectEntryJSONObjectsCompletableFuture =
				_getObjectEntryJSONObjectsCompletableFuture(
					authorization, "/o/c/p2s3downloadlinks", "id", "label",
					"priority",
					"r_p2s3DownloadToP2S3DownloadLinks_c_p2s3DownloadId",
					"url");
		CompletableFuture<List<JSONObject>>
			objectEntryJSONObjectsCompletableFuture =
				_getObjectEntryJSONObjectsCompletableFuture(
					authorization, "/o/c/p2s3downloads", "additionalNotes",
					"alertMessage", "downloadNumber", "fileTypes", "id",
					"product", "releaseDate", "releaseKey", "requiredAgreement",
					"title", "urlTitle");

		Map<Long, List<JSONObject>> fileObjectEntryJSONObjects =
			_getObjectEntryJSONObjectsMap(
				fileObjectEntryJSONObjectsCompletableFuture.join(),
				"r_p2s3DownloadToP2S3DownloadFiles_c_p2s3DownloadId");
		Map<Long, List<JSONObject>> linkObjectEntryJSONObjects =
			_getObjectEntryJSONObjectsMap(
				linkObjectEntryJSONObjectsCompletableFuture.join(),
				"r_p2s3DownloadToP2S3DownloadLinks_c_p2s3DownloadId");

		List<JSONObject> downloadJSONObjects = new ArrayList<>();

		for (JSONObject objectEntryJSONObject :
				objectEntryJSONObjectsCompletableFuture.join()) {

			long id = objectEntryJSONObject.getLong("id");

			downloadJSONObjects.add(
				_getDownloadJSONObject(
					objectEntryJSONObject,
					fileObjectEntryJSONObjects.getOrDefault(
						id, new ArrayList<>()),
					linkObjectEntryJSONObjects.getOrDefault(
						id, new ArrayList<>())));
		}

		downloadJSONObjects.sort(_downloadComparator);

		return Collections.unmodifiableList(downloadJSONObjects);
	}

	private List<JSONObject> _getObjectEntryJSONObjects(
		List<CompletableFuture<JSONObject>> pageJSONObjectCompletableFutures) {

		List<JSONObject> objectEntryJSONObjects = new ArrayList<>();

		for (CompletableFuture<JSONObject> pageJSONObjectCompletableFuture :
				pageJSONObjectCompletableFutures) {

			JSONObject pageJSONObject = pageJSONObjectCompletableFuture.join();

			JSONArray itemsJSONArray = pageJSONObject.getJSONArray("items");

			for (int i = 0; i < itemsJSONArray.length(); i++) {
				objectEntryJSONObjects.add(itemsJSONArray.getJSONObject(i));
			}
		}

		return objectEntryJSONObjects;
	}

	private CompletableFuture<List<JSONObject>>
		_getObjectEntryJSONObjectsCompletableFuture(
			String authorization, String fields, JSONObject pageJSONObject,
			String path) {

		List<CompletableFuture<JSONObject>> pageJSONObjectCompletableFutures =
			new ArrayList<>();

		pageJSONObjectCompletableFutures.add(
			CompletableFuture.completedFuture(pageJSONObject));

		int lastPage = pageJSONObject.optInt("lastPage", 1);

		for (int page = 2; page <= lastPage; page++) {
			pageJSONObjectCompletableFutures.add(
				_getPageJSONObjectCompletableFuture(
					authorization, fields, page, path));
		}

		return CompletableFuture.allOf(
			pageJSONObjectCompletableFutures.toArray(
				new CompletableFuture<?>[0])
		).thenApply(
			unused -> _getObjectEntryJSONObjects(
				pageJSONObjectCompletableFutures));
	}

	private CompletableFuture<List<JSONObject>>
		_getObjectEntryJSONObjectsCompletableFuture(
			String authorization, String path, String... fieldNames) {

		String fields = String.join(",", fieldNames);

		return _getPageJSONObjectCompletableFuture(
			authorization, fields, 1, path
		).thenCompose(
			pageJSONObject -> _getObjectEntryJSONObjectsCompletableFuture(
				authorization, fields, pageJSONObject, path));
	}

	private Map<Long, List<JSONObject>> _getObjectEntryJSONObjectsMap(
		List<JSONObject> objectEntryJSONObjects, String relationshipFieldName) {

		Map<Long, List<JSONObject>> objectEntryJSONObjectsMap = new HashMap<>();

		for (JSONObject objectEntryJSONObject : objectEntryJSONObjects) {
			long downloadId = objectEntryJSONObject.optLong(
				relationshipFieldName);

			if (downloadId == 0) {
				continue;
			}

			List<JSONObject> downloadObjectEntryJSONObjects =
				objectEntryJSONObjectsMap.computeIfAbsent(
					downloadId, key -> new ArrayList<>());

			downloadObjectEntryJSONObjects.add(objectEntryJSONObject);
		}

		return objectEntryJSONObjectsMap;
	}

	private CompletableFuture<JSONObject> _getPageJSONObjectCompletableFuture(
		String authorization, String fields, int page, String path) {

		return CompletableFuture.supplyAsync(
			() -> {
				String json = get(
					authorization,
					UriComponentsBuilder.fromPath(
						path
					).queryParam(
						"fields", fields
					).queryParam(
						"page", page
					).queryParam(
						"pageSize", _OBJECT_ENTRIES_PAGE_SIZE
					).build(
					).toUri());

				if (json == null) {
					throw new IllegalStateException("Unable to get " + path);
				}

				return new JSONObject(json);
			},
			_executorService);
	}

	private boolean _hasFileType(
		JSONObject downloadJSONObject, String fileTypeKey) {

		if (Validator.isNull(fileTypeKey)) {
			return true;
		}

		JSONArray fileTypesJSONArray = downloadJSONObject.getJSONArray(
			"fileTypes");

		for (int i = 0; i < fileTypesJSONArray.length(); i++) {
			if (fileTypeKey.equals(fileTypesJSONArray.optString(i))) {
				return true;
			}
		}

		return false;
	}

	private synchronized List<JSONObject> _refreshDownloadJSONObjects()
		throws Exception {

		Instant instant = Instant.now();

		if ((_downloadJSONObjects != null) &&
			instant.isBefore(_downloadsExpirationInstant)) {

			return _downloadJSONObjects;
		}

		try {
			_downloadJSONObjects = _getObjectEntriesDownloadJSONObjects();
			_downloadsExpirationInstant = Instant.now(
			).plus(
				_CACHE_DURATION
			);
		}
		catch (Exception exception) {
			if (_downloadJSONObjects == null) {
				throw exception;
			}

			if (_log.isWarnEnabled()) {
				_log.warn("Unable to refresh downloads", exception);
			}

			_downloadsExpirationInstant = Instant.now(
			).plus(
				_RETRY_DURATION
			);
		}

		return _downloadJSONObjects;
	}

	private static final Duration _CACHE_DURATION = Duration.ofMinutes(15);

	private static final int _MAX_PAGE_SIZE = 200;

	private static final int _OBJECT_ENTRIES_PAGE_SIZE = 500;

	private static final Duration _RETRY_DURATION = Duration.ofMinutes(1);

	private static final Log _log = LogFactory.getLog(DownloadsService.class);

	private static final Comparator<JSONObject> _downloadComparator =
		Comparator.comparingLong(
			(JSONObject jsonObject) -> jsonObject.optLong("downloadNumber")
		).thenComparing(
			jsonObject -> jsonObject.optString("releaseDate")
		).thenComparingLong(
			jsonObject -> jsonObject.optLong("id")
		).reversed();
	private static final Comparator<JSONObject> _priorityComparator =
		Comparator.comparingInt(
			(JSONObject jsonObject) -> jsonObject.optInt("priority")
		).thenComparingLong(
			jsonObject -> jsonObject.optLong("id")
		);

	private volatile List<JSONObject> _downloadJSONObjects;
	private volatile Instant _downloadsExpirationInstant;
	private final ExecutorService _executorService =
		Executors.newFixedThreadPool(8);

	@Value("${liferay.learn.downloads.file.url}")
	private String _fileURL;

	@Autowired
	private LiferayOAuth2AccessTokenManager _liferayOAuth2AccessTokenManager;

	private volatile JSONArray _productsJSONArray;

}