/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.learn.service;

import com.liferay.learn.constants.ModuleOwnerConstants;
import com.liferay.learn.model.Artifact;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import java.nio.charset.StandardCharsets;

import java.time.Duration;
import java.time.Instant;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * @author Caleb Hall
 */
@Component
public class ReleaseMetadataService {

	public Map<String, Artifact> getArtifacts(String releaseKey) {
		return _artifactsMap.get(releaseKey);
	}

	public Set<String> getReleaseKeys() {
		return _artifactsMap.keySet();
	}

	public boolean isAvailable() {
		return !_artifactsMap.isEmpty();
	}

	@Scheduled(fixedDelay = 5, timeUnit = TimeUnit.MINUTES)
	public void refreshArtifacts() {
		Instant instant = Instant.now();

		if (instant.isBefore(_expirationInstant)) {
			return;
		}

		try {
			_artifactsMap = _getArtifactsMap();

			_expirationInstant = instant.plus(Duration.ofHours(1));
		}
		catch (Exception exception) {
			_log.error("Unable to read " + _metadata74xZipURL, exception);
		}
	}

	private Artifact _getArtifact(String fileType, String line) {
		String[] parts = StringUtil.split(line);

		if (Objects.equals(fileType, "dependencies")) {
			return new Artifact(
				parts[1].intern(), parts[2].intern(),
				ModuleOwnerConstants.THIRD_PARTY, _PACKAGING_JAR,
				parts[3].intern());
		}

		String owner = ModuleOwnerConstants.LIFERAY;

		if (Objects.equals(parts[0], "com.liferay.commerce")) {
			owner = ModuleOwnerConstants.COMMERCE;
		}

		String packaging = _PACKAGING_JAR;

		if (parts.length > 6) {
			packaging = parts[6].intern();
		}

		return new Artifact(
			parts[0].intern(), parts[1].intern(), owner, packaging,
			parts[2].intern());
	}

	private Map<String, Artifact> _getArtifacts(
			String fileType, ZipInputStream zipInputStream)
		throws IOException {

		Map<String, Artifact> artifacts = new HashMap<>();

		for (String line :
				StringUtil.splitLines(
					new String(
						zipInputStream.readAllBytes(),
						StandardCharsets.UTF_8))) {

			if (Validator.isNull(line)) {
				continue;
			}

			Artifact artifact = _getArtifact(fileType, line);

			String key = artifact.getKey();

			artifacts.put(key.intern(), artifact);
		}

		return artifacts;
	}

	private Map<String, Map<String, Artifact>> _getArtifactsMap()
		throws Exception {

		HttpResponse<byte[]> httpResponse = _httpClient.send(
			HttpRequest.newBuilder(
				URI.create(_metadata74xZipURL)
			).timeout(
				Duration.ofMinutes(5)
			).build(),
			HttpResponse.BodyHandlers.ofByteArray());

		if (httpResponse.statusCode() != HttpStatus.OK.value()) {
			throw new IOException(
				StringBundler.concat(
					"Unexpected status ", httpResponse.statusCode(), " from ",
					_metadata74xZipURL));
		}

		InputStream inputStream = new ByteArrayInputStream(httpResponse.body());

		HttpHeaders httpHeaders = httpResponse.headers();

		List<String> contentEncodings = httpHeaders.allValues(
			"Content-Encoding");

		if (contentEncodings.contains("gzip")) {
			inputStream = new GZIPInputStream(inputStream);
		}

		Map<String, Map<String, Artifact>> fileArtifactsMap = new HashMap<>();
		Set<String> releaseKeys = new HashSet<>();

		try (ZipInputStream zipInputStream = new ZipInputStream(inputStream)) {
			ZipEntry zipEntry = null;

			while ((zipEntry = zipInputStream.getNextEntry()) != null) {
				Matcher matcher = _fileNamePattern.matcher(zipEntry.getName());

				if (!matcher.matches() || _isDroppedUpdate(matcher.group(2))) {
					continue;
				}

				String fileType = matcher.group(1);

				if (Objects.equals(fileType, "bootstrap")) {
					releaseKeys.add(matcher.group(2));
				}

				fileArtifactsMap.put(
					zipEntry.getName(), _getArtifacts(fileType, zipInputStream));
			}
		}

		Map<String, Map<String, Artifact>> artifactsMap = new HashMap<>();

		for (String releaseKey : releaseKeys) {
			Map<String, Artifact> artifacts = new HashMap<>();

			for (String fileName :
					new String[] {
						"bootstrap-" + releaseKey + ".txt",
						"bundleinfo-" + releaseKey + ".txt",
						"bundleinfo-" + releaseKey + "-private.txt",
						"dependencies-" + releaseKey + ".txt"
					}) {

				Map<String, Artifact> fileArtifacts = fileArtifactsMap.get(
					fileName);

				if (fileArtifacts != null) {
					artifacts.putAll(fileArtifacts);
				}
			}

			artifactsMap.put(releaseKey, Collections.unmodifiableMap(artifacts));
		}

		if (artifactsMap.isEmpty()) {
			throw new IOException("No 7.4 releases in " + _metadata74xZipURL);
		}

		for (String releaseKey : _releaseKeysWithoutModuleData) {
			artifactsMap.put(releaseKey, Collections.emptyMap());
		}

		return artifactsMap;
	}

	private boolean _isDroppedUpdate(String releaseKey) {
		Matcher matcher = _updatePattern.matcher(releaseKey);

		if (matcher.matches() &&
			(GetterUtil.getInteger(matcher.group(1)) > 92)) {

			return true;
		}

		return false;
	}

	private static final String _PACKAGING_JAR = "jar";

	private static final Pattern _fileNamePattern = Pattern.compile(
		"(bootstrap|bundleinfo|dependencies)-(7413-[^-]+)(?:-private)?\\.txt");
	private static final Log _log = LogFactory.getLog(
		ReleaseMetadataService.class);
	private static final Set<String> _releaseKeysWithoutModuleData = Set.of(
		"7413-u11", "7413-u12", "7413-u13", "7413-u14");
	private static final Pattern _updatePattern = Pattern.compile(
		"7413-u(\\d+)");

	private volatile Map<String, Map<String, Artifact>> _artifactsMap =
		Collections.emptyMap();
	private Instant _expirationInstant = Instant.MIN;
	private final HttpClient _httpClient = HttpClient.newBuilder(
	).followRedirects(
		HttpClient.Redirect.NORMAL
	).build();

	@Value("${liferay.learn.release.notes.metadata.74x.zip.url}")
	private String _metadata74xZipURL;

}