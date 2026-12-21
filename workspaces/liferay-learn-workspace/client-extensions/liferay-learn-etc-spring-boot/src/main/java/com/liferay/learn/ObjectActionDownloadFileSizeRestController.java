/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.learn;

import com.liferay.client.extension.util.spring.boot3.BaseRestController;
import com.liferay.learn.service.DownloadsService;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.util.GetterUtil;

import java.io.InputStream;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import java.time.Duration;

import java.util.Locale;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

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
 */
@RequestMapping("/object/action/download/file/size")
@RestController
public class ObjectActionDownloadFileSizeRestController
	extends BaseRestController {

	@PostMapping
	public ResponseEntity<String> post(
		@AuthenticationPrincipal Jwt jwt, @RequestBody String json) {

		JSONObject jsonObject = new JSONObject(json);

		JSONObject objectEntryJSONObject = jsonObject.getJSONObject(
			"objectEntry");

		JSONObject valuesJSONObject = objectEntryJSONObject.getJSONObject(
			"values");

		long byteCount = _getByteCount(
			_downloadsService.getDownloadFileURL(
				valuesJSONObject.getString("url")));

		if (byteCount < 0) {
			return new ResponseEntity<>(json, HttpStatus.OK);
		}

		patch(
			"Bearer " + jwt.getTokenValue(),
			new JSONObject(
			).put(
				"size", _getSize(byteCount)
			).toString(),
			UriComponentsBuilder.fromPath(
				"/o/c/p2s3downloadfiles/" + jsonObject.getLong("classPK")
			).build(
			).toUri());

		return new ResponseEntity<>(json, HttpStatus.OK);
	}

	private long _getByteCount(String url) {
		try {
			HttpResponse<InputStream> httpResponse = _httpClient.send(
				HttpRequest.newBuilder(
					URI.create(url)
				).header(
					"Range", "bytes=0-0"
				).timeout(
					_TIMEOUT
				).build(),
				HttpResponse.BodyHandlers.ofInputStream());

			// A server that ignores the range sends the whole file, so close
			// the body without reading it

			InputStream inputStream = httpResponse.body();

			inputStream.close();

			HttpHeaders httpHeaders = httpResponse.headers();

			String contentType = httpHeaders.firstValue(
				"Content-Type"
			).orElse(
				StringPool.BLANK
			);

			if (contentType.startsWith("text/html")) {
				return -1;
			}

			if (httpResponse.statusCode() == HttpStatus.OK.value()) {
				return httpHeaders.firstValueAsLong(
					"Content-Length"
				).orElse(
					-1
				);
			}

			if (httpResponse.statusCode() ==
					HttpStatus.PARTIAL_CONTENT.value()) {

				String contentRange = httpHeaders.firstValue(
					"Content-Range"
				).orElse(
					StringPool.BLANK
				);

				return GetterUtil.getLong(
					contentRange.substring(contentRange.lastIndexOf('/') + 1),
					-1);
			}
		}
		catch (Exception exception) {
			if (_log.isWarnEnabled()) {
				_log.warn("Unable to get the size of " + url, exception);
			}
		}

		return -1;
	}

	private String _getSize(long byteCount) {
		double size = byteCount;
		String unit = "B";

		for (String largerUnit : new String[] {"KB", "MB", "GB"}) {
			if (size < 1024) {
				break;
			}

			size /= 1024;
			unit = largerUnit;
		}

		if (size < 10) {
			return String.format(Locale.ROOT, "%.2f %s", size, unit);
		}

		if (size < 100) {
			return String.format(Locale.ROOT, "%.1f %s", size, unit);
		}

		return String.format(Locale.ROOT, "%.0f %s", size, unit);
	}

	private static final Duration _TIMEOUT = Duration.ofSeconds(30);

	private static final Log _log = LogFactory.getLog(
		ObjectActionDownloadFileSizeRestController.class);

	@Autowired
	private DownloadsService _downloadsService;

	private final HttpClient _httpClient = HttpClient.newBuilder(
	).followRedirects(
		HttpClient.Redirect.NORMAL
	).build();

}
