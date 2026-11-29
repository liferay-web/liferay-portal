/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.model.listener;

import com.liferay.blogs.model.BlogsEntry;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.purge.CDNPurgeCacheTagsContributor;
import com.liferay.portal.kernel.model.ModelListener;
import com.liferay.portal.kernel.util.Portal;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(
	property = "model.class.name=com.liferay.blogs.model.BlogsEntry",
	service = {CDNPurgeCacheTagsContributor.class, ModelListener.class}
)
public class BlogsEntryModelListener extends BaseCDNModelListener<BlogsEntry> {

	@Override
	public void contribute(
		CDNCacheTagBuilder cdnCacheTagBuilder, BlogsEntry originalBlogsEntry,
		BlogsEntry blogsEntry) {

		if (!_isApproved(originalBlogsEntry) && !_isApproved(blogsEntry)) {
			return;
		}

		BlogsEntry currentBlogsEntry = blogsEntry;

		if (currentBlogsEntry == null) {
			currentBlogsEntry = originalBlogsEntry;
		}

		cdnCacheTagBuilder.add(
			BlogsEntry.class.getName(), currentBlogsEntry.getEntryId());
		cdnCacheTagBuilder.addCollection(
			_portal.getClassNameId(BlogsEntry.class),
			currentBlogsEntry.getGroupId());
		cdnCacheTagBuilder.addOverflow(currentBlogsEntry.getGroupId());
	}

	private boolean _isApproved(BlogsEntry blogsEntry) {
		if ((blogsEntry != null) && blogsEntry.isApproved()) {
			return true;
		}

		return false;
	}

	@Reference
	private Portal _portal;

}