/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.layout;

import com.liferay.cdn.configuration.CDNConfiguration;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.provider.CDNProvider;
import com.liferay.cdn.provider.CDNProviderRegistry;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.info.search.InfoSearchClassMapperRegistry;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.change.tracking.CTCollectionThreadLocal;
import com.liferay.portal.kernel.cookies.constants.CookiesConstants;
import com.liferay.portal.kernel.layout.LayoutResponseHeaderContributor;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.servlet.HttpHeaders;
import com.liferay.portal.kernel.servlet.HttpMethods;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.segments.constants.SegmentsWebKeys;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;

import java.util.Objects;
import java.util.Set;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(service = LayoutResponseHeaderContributor.class)
public class CDNLayoutResponseHeaderContributor
	implements LayoutResponseHeaderContributor {

	@Override
	public void contribute(
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse, Layout layout)
		throws Exception {

		if (!Objects.equals(httpServletRequest.getMethod(), HttpMethods.GET) ||
			layout.isDraftLayout() || layout.isPrivateLayout() ||
			!CTCollectionThreadLocal.isProductionMode()) {

			return;
		}

		ThemeDisplay themeDisplay =
			(ThemeDisplay)httpServletRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		if (themeDisplay.isSignedIn()) {
			return;
		}

		CDNProvider cdnProvider = _cdnProviderRegistry.fetchCDNProvider(
			layout.getCompanyId());

		if (cdnProvider == null) {
			return;
		}

		CDNConfiguration cdnConfiguration =
			_configurationProvider.getCompanyConfiguration(
				CDNConfiguration.class, layout.getCompanyId());

		if ((cdnConfiguration.cacheControlMaxAge() > 0) &&
			_isShareable(
				httpServletRequest, httpServletResponse, layout,
				themeDisplay)) {

			httpServletResponse.setHeader(
				cdnProvider.getCDNCacheControlHeaderName(),
				_getCDNCacheControlHeaderValue(cdnConfiguration));
		}

		if (!cdnConfiguration.emitCacheTags()) {
			return;
		}

		CDNCacheTagBuilder cdnCacheTagBuilder = new CDNCacheTagBuilder(
			_infoItemServiceRegistry, _infoSearchClassMapperRegistry,
			cdnConfiguration.namespace());

		cdnCacheTagBuilder.add(Company.class.getName(), layout.getCompanyId());
		cdnCacheTagBuilder.add(Group.class.getName(), layout.getGroupId());
		cdnCacheTagBuilder.add(Layout.class.getName(), layout.getPlid());

		if (layout.getMasterLayoutPlid() > 0) {
			cdnCacheTagBuilder.add(
				Layout.class.getName(), layout.getMasterLayoutPlid());
		}

		httpServletResponse.setHeader(
			cdnProvider.getCacheTagHeaderName(),
			StringUtil.merge(
				cdnCacheTagBuilder.build(),
				cdnProvider.getCacheTagHeaderSeparator()));
	}

	private String _getCDNCacheControlHeaderValue(
		CDNConfiguration cdnConfiguration) {

		StringBundler sb = new StringBundler(6);

		sb.append("max-age=");
		sb.append(cdnConfiguration.cacheControlMaxAge());

		if (cdnConfiguration.cacheControlStaleWhileRevalidate() > 0) {
			sb.append(", stale-while-revalidate=");
			sb.append(cdnConfiguration.cacheControlStaleWhileRevalidate());
		}

		if (cdnConfiguration.cacheControlStaleIfError() > 0) {
			sb.append(", stale-if-error=");
			sb.append(cdnConfiguration.cacheControlStaleIfError());
		}

		return sb.toString();
	}

	private boolean _hasCookies(HttpServletResponse httpServletResponse) {
		if (httpServletResponse instanceof HttpServletResponseWrapper) {
			HttpServletResponseWrapper httpServletResponseWrapper =
				(HttpServletResponseWrapper)httpServletResponse;

			return _hasCookies(
				(HttpServletResponse)httpServletResponseWrapper.getResponse());
		}

		for (String setCookieHeaderValue :
				httpServletResponse.getHeaders(HttpHeaders.SET_COOKIE)) {

			String cookieName = StringUtil.extractFirst(
				setCookieHeaderValue, CharPool.EQUAL);

			if (!_ignoredCookieNames.contains(StringUtil.trim(cookieName))) {
				return true;
			}
		}

		return false;
	}

	private boolean _hasSegmentsExperiences(
		HttpServletRequest httpServletRequest, Layout layout) {

		Object segmentsExperienceIds = httpServletRequest.getAttribute(
			SegmentsWebKeys.SEGMENTS_EXPERIENCE_IDS);

		if (segmentsExperienceIds == null) {
			return false;
		}

		int segmentsExperiencesCount =
			_segmentsExperienceLocalService.getSegmentsExperiencesCount(
				layout.getGroupId(), layout.getPlid(), true);

		if (segmentsExperiencesCount > 1) {
			return true;
		}

		return false;
	}

	private boolean _isShareable(
		HttpServletRequest httpServletRequest,
		HttpServletResponse httpServletResponse, Layout layout,
		ThemeDisplay themeDisplay) {

		if ((httpServletResponse.getStatus() != HttpServletResponse.SC_OK) ||
			themeDisplay.isAddSessionIdToURL() ||
			_hasCookies(httpServletResponse)) {

			return false;
		}

		String languageId = themeDisplay.getI18nLanguageId();

		if (Validator.isNull(languageId)) {
			languageId = LocaleUtil.toLanguageId(
				themeDisplay.getSiteDefaultLocale());
		}

		if (!Objects.equals(themeDisplay.getLanguageId(), languageId) ||
			_hasSegmentsExperiences(httpServletRequest, layout)) {

			return false;
		}

		return true;
	}

	private static final Set<String> _ignoredCookieNames = SetUtil.fromArray(
		CookiesConstants.NAME_COOKIE_SUPPORT,
		CookiesConstants.NAME_GUEST_LANGUAGE_ID,
		CookiesConstants.NAME_JSESSIONID);

	@Reference
	private CDNProviderRegistry _cdnProviderRegistry;

	@Reference
	private ConfigurationProvider _configurationProvider;

	@Reference
	private InfoItemServiceRegistry _infoItemServiceRegistry;

	@Reference
	private InfoSearchClassMapperRegistry _infoSearchClassMapperRegistry;

	@Reference
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

}