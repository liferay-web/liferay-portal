/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.learn.service;

import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.util.GetterUtil;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.json.JSONArray;
import org.json.JSONObject;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * @author Caleb Hall
 */
@Component
public class ReleaseNotesService {

	public JSONObject getProductVersionJSONObject(String releaseKey)
		throws Exception {

		JSONArray productVersionsJSONArray = getProductVersionsJSONArray();

		for (int i = 0; i < productVersionsJSONArray.length(); i++) {
			JSONObject productVersionJSONObject =
				productVersionsJSONArray.getJSONObject(i);

			JSONArray releasesJSONArray = productVersionJSONObject.getJSONArray(
				"releases");

			for (int j = 0; j < releasesJSONArray.length(); j++) {
				JSONObject releaseJSONObject = releasesJSONArray.getJSONObject(
					j);

				if (Objects.equals(
						releaseKey, releaseJSONObject.getString("key"))) {

					return productVersionJSONObject;
				}
			}
		}

		return null;
	}

	public synchronized JSONArray getProductVersionsJSONArray()
		throws Exception {

		Set<String> releaseKeys = _releaseMetadataService.getReleaseKeys();

		if ((_productVersionsJSONArray == null) ||
			!releaseKeys.equals(_releaseKeys)) {

			_productVersionsJSONArray = _getProductVersionsJSONArray(
				releaseKeys);
			_releaseKeys = releaseKeys;
		}

		return _productVersionsJSONArray;
	}

	public List<String> getReleaseKeys(
			String fromReleaseKey, String toReleaseKey)
		throws Exception {

		JSONArray productVersionsJSONArray = getProductVersionsJSONArray();

		String line = null;
		List<String> releaseKeys = new ArrayList<>();

		for (int i = 0; i < productVersionsJSONArray.length(); i++) {
			JSONObject productVersionJSONObject =
				productVersionsJSONArray.getJSONObject(i);

			if ((line != null) &&
				!Objects.equals(
					line, productVersionJSONObject.getString("line"))) {

				continue;
			}

			JSONArray releasesJSONArray = productVersionJSONObject.getJSONArray(
				"releases");

			for (int j = 0; j < releasesJSONArray.length(); j++) {
				JSONObject releaseJSONObject = releasesJSONArray.getJSONObject(
					j);

				String releaseKey = releaseJSONObject.getString("key");

				if (line == null) {
					if (!Objects.equals(fromReleaseKey, releaseKey)) {
						continue;
					}

					line = productVersionJSONObject.getString("line");
				}

				releaseKeys.add(releaseKey);

				if (Objects.equals(releaseKey, toReleaseKey)) {
					return releaseKeys;
				}
			}
		}

		return null;
	}

	public String getTargetPlatformVersion(String releaseKey) {
		if (!releaseKey.startsWith(_RELEASE_KEY_PREFIX_7_4)) {
			return null;
		}

		String suffix = releaseKey.substring(_RELEASE_KEY_PREFIX_7_4.length());

		Matcher matcher = _updateSuffixPattern.matcher(suffix);

		if (matcher.matches()) {
			return "7.4.13." + suffix;
		}

		matcher = _dxpQuarterlyPattern.matcher(suffix);

		if (matcher.matches()) {
			return suffix;
		}

		return null;
	}

	public boolean isQuarterlyRelease(String releaseKey) {
		Matcher matcher = _dxpQuarterlyPattern.matcher(
			GetterUtil.getString(getTargetPlatformVersion(releaseKey)));

		return matcher.matches();
	}

	private JSONArray _getProductVersionsJSONArray(Set<String> releaseKeys)
		throws Exception {

		JSONArray productVersionsJSONArray = new JSONArray();

		for (JSONObject productVersionJSONObject :
				_releaseSnapshotService.getProductVersionJSONObjects()) {

			productVersionsJSONArray.put(productVersionJSONObject);
		}

		if (releaseKeys.isEmpty()) {
			return productVersionsJSONArray;
		}

		List<String> sortedReleaseKeys = new ArrayList<>(releaseKeys);

		sortedReleaseKeys.sort(Comparator.comparingLong(this::_getSortKey));

		JSONArray releasesJSONArray = new JSONArray();

		for (String releaseKey : sortedReleaseKeys) {
			releasesJSONArray.put(
				new JSONObject(
				).put(
					"key", releaseKey
				).put(
					"name", _getReleaseName(releaseKey)
				));
		}

		JSONObject productVersionJSONObject = new JSONObject(
		).put(
			"key", _PRODUCT_VERSION_7_4
		).put(
			"line", _PRODUCT_VERSION_7_4
		).put(
			"name", "DXP " + _PRODUCT_VERSION_7_4
		).put(
			"releases", releasesJSONArray
		);

		productVersionsJSONArray.put(productVersionJSONObject);

		for (JSONObject quarterlyProductVersionJSONObject :
				_removeQuarterlyReleases(productVersionJSONObject)) {

			productVersionsJSONArray.put(quarterlyProductVersionJSONObject);
		}

		return productVersionsJSONArray;
	}

	private String _getQuarterlyReleaseName(String quarter, String year) {
		String quarterlyReleaseName = StringBundler.concat(
			"DXP ", year, ".Q", quarter);

		if (_isLTS(year, quarter)) {
			return quarterlyReleaseName + " (LTS)";
		}

		return quarterlyReleaseName;
	}

	private String _getReleaseName(String releaseKey) {
		if (Objects.equals(releaseKey, _RELEASE_KEY_7_4_GA)) {
			return "GA";
		}

		String targetPlatformVersion = GetterUtil.getString(
			getTargetPlatformVersion(releaseKey));

		Matcher matcher = _dxpUpdatePattern.matcher(targetPlatformVersion);

		if (matcher.matches()) {
			return "Update " + matcher.group(1);
		}

		matcher = _dxpQuarterlyPattern.matcher(targetPlatformVersion);

		if (!matcher.matches()) {
			return releaseKey;
		}

		String releaseName = StringBundler.concat(
			matcher.group(1), ".Q", matcher.group(2), StringPool.PERIOD,
			matcher.group(3), " Quarterly Release");

		if (_isLTS(matcher.group(1), matcher.group(2))) {
			return releaseName + " (LTS)";
		}

		return releaseName;
	}

	private long _getSortKey(String releaseKey) {
		String targetPlatformVersion = getTargetPlatformVersion(releaseKey);

		if (targetPlatformVersion == null) {
			return 0;
		}

		Matcher matcher = _dxpQuarterlyPattern.matcher(targetPlatformVersion);

		if (matcher.matches()) {
			return (GetterUtil.getLong(matcher.group(1)) * 10000) +
				(GetterUtil.getLong(matcher.group(2)) * 1000) +
					GetterUtil.getLong(matcher.group(3));
		}

		matcher = _dxpUpdatePattern.matcher(targetPlatformVersion);

		if (matcher.matches()) {
			return GetterUtil.getLong(matcher.group(1));
		}

		return 0;
	}

	private boolean _isLTS(String year, String quarter) {
		if ((GetterUtil.getInteger(quarter) == 1) &&
			(GetterUtil.getInteger(year) >= 2024)) {

			return true;
		}

		return false;
	}

	private List<JSONObject> _removeQuarterlyReleases(
		JSONObject productVersionJSONObject) {

		JSONArray releasesJSONArray = productVersionJSONObject.getJSONArray(
			"releases");

		Map<String, JSONObject> quarterlyProductVersionJSONObjects =
			new LinkedHashMap<>();
		JSONArray updateReleasesJSONArray = new JSONArray();

		for (int i = 0; i < releasesJSONArray.length(); i++) {
			JSONObject releaseJSONObject = releasesJSONArray.getJSONObject(i);

			Matcher matcher = _dxpQuarterlyPattern.matcher(
				GetterUtil.getString(
					getTargetPlatformVersion(
						releaseJSONObject.getString("key"))));

			if (!matcher.matches()) {
				updateReleasesJSONArray.put(releaseJSONObject);

				continue;
			}

			String quarter = matcher.group(2);
			String year = matcher.group(1);

			JSONObject quarterlyProductVersionJSONObject =
				quarterlyProductVersionJSONObjects.computeIfAbsent(
					year + ".q" + quarter,
					key -> new JSONObject(
					).put(
						"key", key
					).put(
						"line", _PRODUCT_VERSION_7_4
					).put(
						"name", _getQuarterlyReleaseName(quarter, year)
					).put(
						"releases", new JSONArray()
					));

			JSONArray quarterlyReleasesJSONArray =
				quarterlyProductVersionJSONObject.getJSONArray("releases");

			quarterlyReleasesJSONArray.put(releaseJSONObject);
		}

		productVersionJSONObject.put("releases", updateReleasesJSONArray);

		return new ArrayList<>(quarterlyProductVersionJSONObjects.values());
	}

	private static final String _PRODUCT_VERSION_7_4 = "7.4";

	private static final String _RELEASE_KEY_7_4_GA = "7413-base";

	private static final String _RELEASE_KEY_PREFIX_7_4 = "7413-";

	private static final Pattern _dxpQuarterlyPattern = Pattern.compile(
		"(\\d{4})\\.q(\\d)\\.(\\d+)");
	private static final Pattern _dxpUpdatePattern = Pattern.compile(
		"7\\.4\\.13\\.u(\\d+)");
	private static final Pattern _updateSuffixPattern = Pattern.compile(
		"u\\d+");

	private JSONArray _productVersionsJSONArray;
	private Set<String> _releaseKeys;

	@Autowired
	private ReleaseMetadataService _releaseMetadataService;

	@Autowired
	private ReleaseSnapshotService _releaseSnapshotService;

}