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

import java.math.BigInteger;

import java.net.URI;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import java.util.ArrayList;
import java.util.List;

import org.json.JSONArray;
import org.json.JSONObject;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.keygen.BytesKeyGenerator;
import org.springframework.security.crypto.keygen.KeyGenerators;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component
public class LinkedEmailService extends BaseService {

	public synchronized void addLinkedEmail(
			String code, String emailAddress, long userId)
		throws Exception {

		emailAddress = _normalize(emailAddress);

		_validate(emailAddress, userId);

		Instant instant = Instant.now(
		).minus(
			Duration.ofMinutes(15)
		);

		JSONObject latestLinkedEmailCodeJSONObject =
			_getLatestLinkedEmailCodeJSONObject(emailAddress, userId);

		if ((latestLinkedEmailCodeJSONObject == null) ||
			instant.isAfter(
				Instant.parse(
					latestLinkedEmailCodeJSONObject.getString(
						"dateCreated")))) {

			throw new Exception("code-expired");
		}

		int attempts = latestLinkedEmailCodeJSONObject.getInt("attempts");

		if (attempts >= 5) {
			throw new Exception("too-many-attempts");
		}

		String path =
			"/o/c/p2s3linkedemailcodes/" +
				latestLinkedEmailCodeJSONObject.getLong("id");

		patch(
			_getAuthorization(),
			new JSONObject(
			).put(
				"attempts", attempts + 1
			).toString(),
			_toURI(path));

		if (!code.equals(latestLinkedEmailCodeJSONObject.getString("code"))) {
			throw new Exception("code-wrong");
		}

		JSONArray jsonArray = _getItemsJSONArray(
			"id", "emailAddress eq '" + _escape(emailAddress) + "'",
			"/o/c/p2s3linkedemails");

		if (!jsonArray.isEmpty()) {
			throw new Exception("linked-to-another-account");
		}

		post(
			_getAuthorization(),
			new JSONObject(
			).put(
				"emailAddress", emailAddress
			).put(
				"r_lUserToP2S3LinkedEmails_userId", userId
			).toString(),
			_toURI("/o/c/p2s3linkedemails"));

		_delete(path);
	}

	public void deleteLinkedEmail(long linkedEmailId, long userId)
		throws Exception {

		JSONArray jsonArray = getLinkedEmailsJSONArray(userId);

		for (int i = 0; i < jsonArray.length(); i++) {
			JSONObject jsonObject = jsonArray.getJSONObject(i);

			if (jsonObject.getLong("id") == linkedEmailId) {
				_delete("/o/c/p2s3linkedemails/" + linkedEmailId);

				return;
			}
		}

		throw new Exception("not-found");
	}

	public String getEmailAddress(long userId) {
		return new JSONObject(
			get(
				_getAuthorization(),
				UriComponentsBuilder.fromPath(
					"/o/headless-admin-user/v1.0/user-accounts/" + userId
				).queryParam(
					"fields", "emailAddress"
				).build(
				).toUri())
		).getString(
			"emailAddress"
		);
	}

	public JSONArray getLinkedEmailsJSONArray(long userId) {
		return _getItemsJSONArray(
			"emailAddress,id",
			"r_lUserToP2S3LinkedEmails_userId eq '" + userId + "'",
			"/o/c/p2s3linkedemails");
	}

	public synchronized void sendLinkedEmailCode(
			String emailAddress, long userId)
		throws Exception {

		emailAddress = _normalize(emailAddress);

		_validate(emailAddress, userId);

		_deleteOldLinkedEmailCodes();

		JSONArray jsonArray = _getItemsJSONArray(
			"id",
			StringBundler.concat(
				"learnerUserId eq ", userId, " or emailAddress eq '",
				_escape(emailAddress), "'"),
			"/o/c/p2s3linkedemailcodes");

		if (jsonArray.length() >= 5) {
			throw new Exception("too-many-codes");
		}

		BigInteger bigInteger = new BigInteger(
			1, _bytesKeyGenerator.generateKey());

		post(
			_getAuthorization(),
			new JSONObject(
			).put(
				"attempts", 0
			).put(
				"code",
				String.format(
					"%06d", bigInteger.mod(BigInteger.valueOf(1000000)))
			).put(
				"emailAddress", emailAddress
			).put(
				"learnerUserId", userId
			).toString(),
			_toURI("/o/c/p2s3linkedemailcodes"));
	}

	private void _delete(String path) {
		delete(_getAuthorization(), "", _toURI(path));
	}

	private void _deleteOldLinkedEmailCodes() {
		Instant instant = Instant.now(
		).minus(
			Duration.ofHours(1)
		).truncatedTo(
			ChronoUnit.SECONDS
		);

		JSONArray jsonArray = _getItemsJSONArray(
			"id", "dateCreated lt " + instant, "/o/c/p2s3linkedemailcodes");

		for (int i = 0; i < jsonArray.length(); i++) {
			JSONObject jsonObject = jsonArray.getJSONObject(i);

			_delete("/o/c/p2s3linkedemailcodes/" + jsonObject.getLong("id"));
		}
	}

	private String _escape(String value) {
		return StringUtil.replace(value, '\'', "''");
	}

	private String _getAuthorization() {
		return _liferayOAuth2AccessTokenManager.getAuthorization(
			"liferay-learn-etc-spring-boot-oahs");
	}

	private JSONArray _getItemsJSONArray(
		String fields, String filterString, String path) {

		return new JSONObject(
			get(
				_getAuthorization(),
				UriComponentsBuilder.fromPath(
					path
				).queryParam(
					"fields", "{fields}"
				).queryParam(
					"filter", "{filter}"
				).queryParam(
					"pageSize", "500"
				).encode(
				).buildAndExpand(
					fields, filterString
				).toUri())
		).getJSONArray(
			"items"
		);
	}

	private JSONObject _getLatestLinkedEmailCodeJSONObject(
		String emailAddress, long userId) {

		Instant latestDateCreatedInstant = Instant.MIN;
		JSONObject latestJSONObject = null;

		JSONArray jsonArray = _getItemsJSONArray(
			"attempts,code,dateCreated,id",
			StringBundler.concat(
				"learnerUserId eq ", userId, " and emailAddress eq '",
				_escape(emailAddress), "'"),
			"/o/c/p2s3linkedemailcodes");

		for (int i = 0; i < jsonArray.length(); i++) {
			JSONObject jsonObject = jsonArray.getJSONObject(i);

			Instant dateCreatedInstant = Instant.parse(
				jsonObject.getString("dateCreated"));

			if (!dateCreatedInstant.isAfter(latestDateCreatedInstant)) {
				continue;
			}

			latestDateCreatedInstant = dateCreatedInstant;
			latestJSONObject = jsonObject;
		}

		return latestJSONObject;
	}

	private String _normalize(String emailAddress) {
		if (emailAddress == null) {
			return "";
		}

		return StringUtil.toLowerCase(emailAddress.trim());
	}

	private URI _toURI(String path) {
		return UriComponentsBuilder.fromPath(
			path
		).build(
		).toUri();
	}

	private void _validate(String emailAddress, long userId) throws Exception {
		if ((emailAddress.length() > 254) ||
			!Validator.isEmailAddress(emailAddress)) {

			throw new Exception("email-invalid");
		}

		List<String> emailAddresses = new ArrayList<>();

		emailAddresses.add(_normalize(getEmailAddress(userId)));

		JSONArray jsonArray = getLinkedEmailsJSONArray(userId);

		for (int i = 0; i < jsonArray.length(); i++) {
			JSONObject jsonObject = jsonArray.getJSONObject(i);

			emailAddresses.add(
				_normalize(jsonObject.getString("emailAddress")));
		}

		if (emailAddresses.contains(emailAddress)) {
			throw new Exception("already-linked");
		}

		if (jsonArray.length() >= 5) {
			throw new Exception("too-many-emails");
		}
	}

	private final BytesKeyGenerator _bytesKeyGenerator =
		KeyGenerators.secureRandom(8);

	@Autowired
	private LiferayOAuth2AccessTokenManager _liferayOAuth2AccessTokenManager;

}