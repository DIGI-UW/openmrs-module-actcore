/*
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 *
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.module.actcore.api.impl;

import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.commons.lang3.StringUtils;
import org.openmrs.Form;
import org.openmrs.api.context.Context;
import org.openmrs.api.impl.BaseOpenmrsService;
import org.openmrs.module.actcore.ActCoreConstants;
import org.openmrs.module.actcore.api.AuditLogService;
import org.openmrs.module.actcore.api.DownloadLogService;
import org.openmrs.module.actcore.api.db.DownloadLogDAO;
import org.openmrs.module.actcore.api.search.DownloadSearchCriteria;
import org.openmrs.module.actcore.model.DownloadLogItem;
import org.openmrs.module.actcore.model.DownloadLogEntry;
import org.openmrs.module.actcore.model.DownloadPage;
import org.openmrs.module.actcore.model.DownloadRecord;
import org.openmrs.module.actcore.model.LogUser;
import org.openmrs.module.actcore.utils.MetadataNames;
import org.openmrs.module.actcore.utils.ProxyPrivileges;
import org.openmrs.module.actcore.utils.Refusals;
import org.openmrs.util.PrivilegeConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Default implementation of {@link org.openmrs.module.actcore.api.DownloadLogService}. */
@Transactional
public class DownloadLogServiceImpl extends BaseOpenmrsService implements DownloadLogService {
	
	private static final Logger log = LoggerFactory.getLogger(DownloadLogServiceImpl.class);
	
	private DownloadLogDAO dao;
	
	public void setDao(DownloadLogDAO dao) {
		this.dao = dao;
	}
	
	/**
	 * @see org.openmrs.module.actcore.api.DownloadLogService#recordDownload(Integer, String)
	 */
	@Override
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void recordDownload(Integer formId, String detail) {
		if (detail != null && detail.getBytes(StandardCharsets.UTF_8).length > ActCoreConstants.MAX_DOWNLOAD_DETAIL_BYTES) {
			throw Refusals.refusal("download", "Too many or too long columns and filters to record");
		}
		if (detail != null && DownloadDetails.read(detail) == null) {
			throw Refusals.refusal("download", "A download's detail must be a JSON object of the shape a download records");
		}
		int userId = Context.getAuthenticatedUser().getUserId();
		dao.saveDownloadRecord(new DownloadRecord(userId, formId, detail, new Date()));
	}
	
	/**
	 * @see org.openmrs.module.actcore.api.DownloadLogService#getDownloads(DownloadSearchCriteria)
	 */
	@Override
	@Transactional(readOnly = true)
	public DownloadPage getDownloads(DownloadSearchCriteria filter) {
		DownloadPage page = new DownloadPage();
		AuditLogService logs = Context.getService(AuditLogService.class);
		Integer userId = null;
		if (StringUtils.isNotBlank(filter.getUsername())) {
			userId = logs.getUserId(filter.getUsername().trim());
			if (userId == null) {
				return page;
			}
		}
		String chosenForm = null;
		if (StringUtils.isNotBlank(filter.getFormUuid())) {
			Form form = ProxyPrivileges.proxied(PrivilegeConstants.GET_FORMS,
			    () -> Context.getFormService().getFormByUuid(filter.getFormUuid().trim()));
			if (form == null) {
				return page;
			}
			chosenForm = form.getUuid();
		}
		List<DownloadLogEntry> entries = dao.getDownloads(userId,
		    filter.getFrom() == null ? null : Timestamp.valueOf(filter.getFrom().atStartOfDay()),
		    filter.getTo() == null ? null : Timestamp.valueOf(filter.getTo().plusDays(1).atStartOfDay()));
		Set<String> userUuids = new HashSet<String>();
		for (DownloadLogEntry entry : entries) {
			userUuids.add(entry.getUserUuid());
		}
		Map<String, LogUser> users = logs.getUsers(userUuids);
		List<DownloadLogItem> matching = new ArrayList<DownloadLogItem>();
		// Matched here rather than by the log's form_id, which a download of several forms leaves empty.
		for (DownloadLogEntry entry : entries) {
			DownloadLogItem download = read(entry);
			if (filter.getIdentifiers() != null && !filter.getIdentifiers().equals(download.getIdentifiers())) {
				continue;
			}
			if (chosenForm != null && !(download.isUnreadable() && entry.getFormUuid() == null)
			        && !chosenForm.equals(entry.getFormUuid()) && !formsOf(download.getDetail()).contains(chosenForm)) {
				continue;
			}
			download.setDate(entry.getDate());
			download.setUser(users.get(entry.getUserUuid()));
			download.setFormUuid(entry.getFormUuid());
			download.setFormName(MetadataNames.shown("Form", entry.getFormUuid(), entry.getFormName()));
			matching.add(download);
		}
		int start = Math.min(Math.max(filter.getStartIndex(), 0), matching.size());
		int size = filter.getLimit() < 1 ? ActCoreConstants.DOWNLOAD_DEFAULT_LIMIT
		        : Math.min(filter.getLimit(), ActCoreConstants.DOWNLOAD_MAX_LIMIT);
		page.getResults().addAll(matching.subList(start, Math.min(start + size, matching.size())));
		page.setTotalCount(matching.size());
		return page;
	}
	
	/**
	 * Reads a download's detail into a new item, with what the identifiers filter calls it. A detail
	 * recorded that does not read as a JSON object of the shape a download records, the JSON null among
	 * them, is logged and left out, and the item is marked unreadable and called "with", since it may
	 * have given identifiers and an auditor must not miss it.
	 */
	private static DownloadLogItem read(DownloadLogEntry entry) {
		DownloadLogItem download = new DownloadLogItem();
		if (entry.getDetail() != null) {
			download.setDetail(DownloadDetails.read(entry.getDetail()));
			download.setUnreadable(download.getDetail() == null);
		}
		if (download.isUnreadable()) {
			log.warn(
			    "Download {} has a recorded detail that cannot be read as a JSON object of the shape a download records, so the detail is left out when the download is listed",
			    entry.getUuid());
		}
		download.setIdentifiers(download.isUnreadable() ? "with" : identifiersOf(download.getDetail()));
		return download;
	}
	
	/**
	 * Tells what a recorded download held, in the identifiers filter's terms. It is "research" for a
	 * download of research data only, "with" for any other download that gave identifiers, and
	 * "without" for the rest, a download with no detail recorded among them.
	 */
	private static String identifiersOf(Map<?, ?> detail) {
		if (detail == null) {
			return "without";
		}
		if (Boolean.TRUE.equals(detail.get("researchOnly"))) {
			return "research";
		}
		return Boolean.TRUE.equals(detail.get("identifiers")) ? "with" : "without";
	}
	
	/**
	 * Gets the uuids of the forms a recorded download held. The list is empty for a list the app made
	 * itself, and for an entry recorded before the forms were.
	 */
	private static List<String> formsOf(Map<?, ?> detail) {
		List<String> uuids = new ArrayList<String>();
		Object forms = detail == null ? null : detail.get("forms");
		if (forms instanceof List) {
			for (Object form : (List<?>) forms) {
				if (form instanceof Map && ((Map<?, ?>) form).get("uuid") != null) {
					uuids.add(((Map<?, ?>) form).get("uuid").toString());
				}
			}
		}
		return uuids;
	}
}
