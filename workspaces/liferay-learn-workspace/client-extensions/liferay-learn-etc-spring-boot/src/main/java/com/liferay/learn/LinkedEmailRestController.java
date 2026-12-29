/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.learn;

import com.liferay.client.extension.util.spring.boot3.BaseRestController;
import com.liferay.learn.service.LinkedEmailService;
import com.liferay.portal.kernel.util.GetterUtil;

import java.util.Map;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import org.json.JSONArray;
import org.json.JSONObject;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author Gianmarco Brunialti Masera
 */
@RequestMapping("/linked-emails")
@RestController
public class LinkedEmailRestController extends BaseRestController {

	@DeleteMapping("/{linkedEmailId}")
	public ResponseEntity<String> deleteLinkedEmail(
			@AuthenticationPrincipal Jwt jwt, @PathVariable long linkedEmailId)
		throws Exception {

		_linkedEmailService.deleteLinkedEmail(linkedEmailId, _getUserId(jwt));

		return getLinkedEmails(jwt);
	}

	@GetMapping
	public ResponseEntity<String> getLinkedEmails(
		@AuthenticationPrincipal Jwt jwt) {

		JSONArray jsonArray = _linkedEmailService.getLinkedEmailsJSONArray(
			_getUserId(jwt));

		return new ResponseEntity<>(jsonArray.toString(), HttpStatus.OK);
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<String> handleException(Exception exception) {
		_log.error(exception);

		return new ResponseEntity<>(
			new JSONObject(
			).put(
				"error", exception.getMessage()
			).toString(),
			HttpStatus.INTERNAL_SERVER_ERROR);
	}

	@PostMapping
	public ResponseEntity<String> postLinkedEmail(
			@AuthenticationPrincipal Jwt jwt, @RequestBody String json)
		throws Exception {

		JSONObject jsonObject = new JSONObject(json);

		_linkedEmailService.addLinkedEmail(
			jsonObject.optString("code"), jsonObject.optString("emailAddress"),
			_getUserId(jwt));

		return getLinkedEmails(jwt);
	}

	@PostMapping("/codes")
	public ResponseEntity<String> postLinkedEmailCode(
			@AuthenticationPrincipal Jwt jwt, @RequestBody String json)
		throws Exception {

		JSONObject jsonObject = new JSONObject(json);

		_linkedEmailService.sendLinkedEmailCode(
			jsonObject.optString("emailAddress"), _getUserId(jwt));

		return new ResponseEntity<>(HttpStatus.OK);
	}

	private long _getUserId(Jwt jwt) {
		Map<String, Object> claims = jwt.getClaims();

		return GetterUtil.getLong(claims.get("sub"));
	}

	private static final Log _log = LogFactory.getLog(
		LinkedEmailRestController.class);

	@Autowired
	private LinkedEmailService _linkedEmailService;

}