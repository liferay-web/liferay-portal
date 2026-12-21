/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.learn;

import com.liferay.client.extension.util.spring.boot3.BaseRestController;
import com.liferay.learn.constants.RoleConstants;
import com.liferay.learn.service.ReleaseChangelogService;
import com.liferay.learn.service.ReleaseNotesService;
import com.liferay.portal.kernel.security.auth.PrincipalException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import org.json.JSONArray;
import org.json.JSONObject;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * @author Caleb Hall
 */
@RequestMapping("/release-notes")
@RestController
public class ReleaseNotesRestController extends BaseRestController {

	@GetMapping("/changelog")
	public ResponseEntity<String> getChangelog(
		@AuthenticationPrincipal Jwt jwt, @RequestParam String from,
		@RequestParam(defaultValue = "", required = false) String keywords,
		@RequestParam(defaultValue = "1", required = false) int page,
		@RequestParam(defaultValue = "15", required = false) int pageSize,
		@RequestParam MultiValueMap<String, String> parameters,
		@RequestParam String to) {

		try {
			if (!_hasPermission(jwt)) {
				return new ResponseEntity<>(HttpStatus.FORBIDDEN);
			}

			if ((page < 1) || (pageSize < 1) || (pageSize > 100)) {
				return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
			}

			JSONObject changelogJSONObject =
				_releaseChangelogService.getChangelogJSONObject(
					parameters.getOrDefault(
						"components", Collections.emptyList()),
					from, keywords, page, pageSize, to);

			if (changelogJSONObject == null) {
				return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
			}

			return new ResponseEntity<>(
				changelogJSONObject.toString(), HttpStatus.OK);
		}
		catch (PrincipalException principalException) {
			if (_log.isDebugEnabled()) {
				_log.debug(principalException);
			}

			return new ResponseEntity<>(HttpStatus.FORBIDDEN);
		}
		catch (Exception exception) {
			_log.error(exception);

			return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	@GetMapping("/changelog/components")
	public ResponseEntity<String> getChangelogComponents(
		@AuthenticationPrincipal Jwt jwt, @RequestParam String from,
		@RequestParam String to) {

		try {
			if (!_hasPermission(jwt)) {
				return new ResponseEntity<>(HttpStatus.FORBIDDEN);
			}

			List<String> componentNames =
				_releaseChangelogService.getComponentNames(from, to);

			if (componentNames == null) {
				return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
			}

			return new ResponseEntity<>(
				new JSONArray(
					componentNames
				).toString(),
				HttpStatus.OK);
		}
		catch (PrincipalException principalException) {
			if (_log.isDebugEnabled()) {
				_log.debug(principalException);
			}

			return new ResponseEntity<>(HttpStatus.FORBIDDEN);
		}
		catch (Exception exception) {
			_log.error(exception);

			return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	@GetMapping("/releases")
	public ResponseEntity<String> getReleases(
		@AuthenticationPrincipal Jwt jwt) {

		try {
			if (!_hasPermission(jwt)) {
				return new ResponseEntity<>(HttpStatus.FORBIDDEN);
			}

			JSONArray productVersionsJSONArray =
				_releaseNotesService.getProductVersionsJSONArray();

			return new ResponseEntity<>(
				productVersionsJSONArray.toString(), HttpStatus.OK);
		}
		catch (PrincipalException principalException) {
			if (_log.isDebugEnabled()) {
				_log.debug(principalException);
			}

			return new ResponseEntity<>(HttpStatus.FORBIDDEN);
		}
		catch (Exception exception) {
			_log.error(exception);

			return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}

	private JSONObject _getMyUserAccountJSONObject(Jwt jwt) throws Exception {
		try {
			return new JSONObject(
				get(
					"Bearer " + jwt.getTokenValue(),
					UriComponentsBuilder.fromPath(
						"/o/headless-admin-user/v1.0/my-user-account"
					).build(
					).toUri()));
		}
		catch (Exception exception) {
			if (_log.isWarnEnabled()) {
				_log.warn("Unable to get user account", exception);
			}

			throw new PrincipalException();
		}
	}

	private List<String> _getUserRoleNames(Jwt jwt) throws Exception {
		List<String> roleNames = new ArrayList<>();

		JSONObject myUserAccountJSONObject = _getMyUserAccountJSONObject(jwt);

		JSONArray roleBriefsJSONArray = myUserAccountJSONObject.getJSONArray(
			"roleBriefs");

		for (int i = 0; i < roleBriefsJSONArray.length(); i++) {
			JSONObject roleBriefJSONObject = roleBriefsJSONArray.getJSONObject(
				i);

			roleNames.add(roleBriefJSONObject.getString("name"));
		}

		return roleNames;
	}

	private boolean _hasPermission(Jwt jwt) throws Exception {
		List<String> userRoleNames = _getUserRoleNames(jwt);

		if (userRoleNames.contains(RoleConstants.NAME_ADMINISTRATOR) ||
			userRoleNames.contains(RoleConstants.NAME_CUSTOMER) ||
			userRoleNames.contains(RoleConstants.NAME_EMPLOYEE)) {

			return true;
		}

		return false;
	}

	private static final Log _log = LogFactory.getLog(
		ReleaseNotesRestController.class);

	@Autowired
	private ReleaseChangelogService _releaseChangelogService;

	@Autowired
	private ReleaseNotesService _releaseNotesService;

}