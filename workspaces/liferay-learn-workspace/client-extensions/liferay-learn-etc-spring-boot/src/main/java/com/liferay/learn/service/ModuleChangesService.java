/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.learn.service;

import com.liferay.learn.constants.ModuleOwnerConstants;
import com.liferay.learn.model.Artifact;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.json.JSONArray;
import org.json.JSONObject;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * @author Caleb Hall
 */
@Component
public class ModuleChangesService {

	public JSONArray getModuleChangesJSONArray(
			String fromReleaseKey, String toReleaseKey, boolean changesOnly,
			String keywords, Set<String> owners)
		throws Exception {

		Map<String, Artifact> fromArtifacts = _getArtifacts(fromReleaseKey);
		Map<String, Artifact> toArtifacts = _getArtifacts(toReleaseKey);

		if ((fromArtifacts == null) || (toArtifacts == null)) {
			return null;
		}

		Map<String, Artifact> artifacts = HashMapBuilder.putAll(
			fromArtifacts
		).putAll(
			toArtifacts
		).build();

		List<Artifact> sortedArtifacts = new ArrayList<>(artifacts.values());

		sortedArtifacts.sort(
			Comparator.comparing(
				Artifact::getGroup
			).thenComparing(
				Artifact::getName
			));

		keywords = StringUtil.replace(
			StringUtil.toLowerCase(StringUtil.trim(keywords)), CharPool.DASH,
			CharPool.PERIOD);

		JSONArray jsonArray = new JSONArray();

		for (Artifact artifact : sortedArtifacts) {
			if (!owners.contains(artifact.getOwner())) {
				continue;
			}

			Artifact fromArtifact = fromArtifacts.get(artifact.getKey());
			Artifact toArtifact = toArtifacts.get(artifact.getKey());

			if (changesOnly && _isUnchanged(fromArtifact, toArtifact)) {
				continue;
			}

			if (Validator.isNotNull(keywords)) {
				String group = StringUtil.toLowerCase(artifact.getGroup());
				String name = StringUtil.toLowerCase(artifact.getName());

				if (!group.contains(keywords) && !name.contains(keywords)) {
					continue;
				}
			}

			jsonArray.put(
				new JSONObject(
				).put(
					"fromURL", _getURL(fromArtifact)
				).put(
					"fromVersion", _getVersion(fromArtifact)
				).put(
					"group", artifact.getGroup()
				).put(
					"name", artifact.getName()
				).put(
					"owner", artifact.getOwner()
				).put(
					"toURL", _getURL(toArtifact)
				).put(
					"toVersion", _getVersion(toArtifact)
				));
		}

		return jsonArray;
	}

	public boolean isReleaseMetadataAvailable(
		String fromReleaseKey, String toReleaseKey) {

		if ((fromReleaseKey.startsWith(_RELEASE_KEY_PREFIX_7_4) ||
			 toReleaseKey.startsWith(_RELEASE_KEY_PREFIX_7_4)) &&
			!_releaseMetadataService.isAvailable()) {

			return false;
		}

		return true;
	}

	private Map<String, Artifact> _getArtifacts(String releaseKey)
		throws Exception {

		if (!releaseKey.startsWith(_RELEASE_KEY_PREFIX_7_4)) {
			return _getSnapshotArtifacts(releaseKey);
		}

		return _releaseMetadataService.getArtifacts(releaseKey);
	}

	private Map<String, Artifact> _getSnapshotArtifacts(String releaseKey)
		throws Exception {

		Map<String, Artifact> artifacts = _artifactsMap.get(releaseKey);

		if (artifacts != null) {
			return artifacts;
		}

		artifacts = _releaseSnapshotService.getArtifacts(releaseKey);

		if (artifacts == null) {
			return null;
		}

		artifacts = Collections.unmodifiableMap(artifacts);

		_artifactsMap.put(releaseKey, artifacts);

		return artifacts;
	}

	private String _getURL(Artifact artifact) {
		if ((artifact == null) ||
			!Objects.equals(artifact.getPackaging(), _PACKAGING_JAR) ||
			Objects.equals(artifact.getVersion(), _VERSION_RELEASE_DXP_API)) {

			return null;
		}

		String repositoryURL = _repositoryURLPublic;

		if (Objects.equals(
				artifact.getOwner(), ModuleOwnerConstants.THIRD_PARTY)) {

			repositoryURL = _repositoryURLThirdParty;
		}

		return StringBundler.concat(
			repositoryURL,
			StringUtil.replace(
				artifact.getGroup(), CharPool.PERIOD, CharPool.SLASH),
			StringPool.SLASH, artifact.getName(), StringPool.SLASH,
			artifact.getVersion(), StringPool.SLASH, artifact.getName(),
			StringPool.DASH, artifact.getVersion(), ".jar");
	}

	private String _getVersion(Artifact artifact) {
		if (artifact == null) {
			return null;
		}

		return artifact.getVersion();
	}

	private boolean _isUnchanged(Artifact fromArtifact, Artifact toArtifact) {
		if ((fromArtifact == null) || (toArtifact == null) ||
			Objects.equals(
				fromArtifact.getVersion(), _VERSION_RELEASE_DXP_API)) {

			return false;
		}

		return Objects.equals(
			fromArtifact.getVersion(), toArtifact.getVersion());
	}

	private static final String _PACKAGING_JAR = "jar";

	private static final String _RELEASE_KEY_PREFIX_7_4 = "7413-";

	private static final String _VERSION_RELEASE_DXP_API = "release.dxp.api";

	private final Map<String, Map<String, Artifact>> _artifactsMap =
		Collections.synchronizedMap(
			new LinkedHashMap<String, Map<String, Artifact>>(16, 0.75F, true) {

				@Override
				protected boolean removeEldestEntry(
					Map.Entry<String, Map<String, Artifact>> entry) {

					if (size() > 32) {
						return true;
					}

					return false;
				}

			});

	@Autowired
	private ReleaseMetadataService _releaseMetadataService;

	@Autowired
	private ReleaseSnapshotService _releaseSnapshotService;

	@Value("${liferay.learn.release.notes.repository.url.public}")
	private String _repositoryURLPublic;

	@Value("${liferay.learn.release.notes.repository.url.third.party}")
	private String _repositoryURLThirdParty;

}