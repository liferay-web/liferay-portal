/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.learn.service;

import com.liferay.client.extension.util.spring.boot3.client.LiferayOAuth2AccessTokenManager;
import com.liferay.client.extension.util.spring.boot3.service.BaseService;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.json.JSONObject;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * @author Caleb Hall
 */
@Component
public class DownloadRecordsService extends BaseService {

	public void addDownloadRecord(
			JSONObject downloadFileJSONObject, long userId)
		throws Exception {

		JSONObject downloadJSONObject = downloadFileJSONObject.getJSONObject(
			"download");
		JSONObject fileJSONObject = downloadFileJSONObject.getJSONObject(
			"file");

		post(
			_liferayOAuth2AccessTokenManager.getAuthorization(
				"liferay-learn-etc-spring-boot-oahs"),
			new JSONObject(
			).put(
				"downloadedDate",
				Instant.now(
				).truncatedTo(
					ChronoUnit.SECONDS
				).toString()
			).put(
				"downloadTitle", downloadJSONObject.getString("title")
			).put(
				"fileName", fileJSONObject.getString("name")
			).put(
				"fileURL", fileJSONObject.getString("url")
			).put(
				"r_lUserToP2S3DownloadRecords_userId", userId
			).toString(),
			UriComponentsBuilder.fromPath(
				"/o/c/p2s3downloadrecords"
			).build(
			).toUri());
	}

	@Autowired
	private LiferayOAuth2AccessTokenManager _liferayOAuth2AccessTokenManager;

}
