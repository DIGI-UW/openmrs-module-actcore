/*
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 *
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.module.actcore.model;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;

import org.hibernate.annotations.NotFound;
import org.hibernate.annotations.NotFoundAction;
import org.openmrs.BaseOpenmrsData;
import org.openmrs.Form;
import org.openmrs.module.actcore.ActCoreConstants;

/**
 * One recorded download, as {@link org.openmrs.module.actcore.api.DownloadLogService} saves it: the
 * form downloaded when the download held exactly one, and what the download held as JSON. Its
 * creator is the user who downloaded, and its date created is when the download was recorded.
 */
@Entity
@Table(name = ActCoreConstants.DOWNLOAD_LOG_TABLE)
public class DownloadRecord extends BaseOpenmrsData {
	
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "download_id")
	private Integer downloadId;
	
	// The column has no foreign key, so a purged form leaves a download whose form reads as null.
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "form_id")
	@NotFound(action = NotFoundAction.IGNORE)
	private Form form;
	
	@Column(name = "detail", columnDefinition = "text")
	private String detail;
	
	protected DownloadRecord() {
	}
	
	public DownloadRecord(Form form, String detail) {
		this.form = form;
		this.detail = detail;
	}
	
	/** @see org.openmrs.OpenmrsObject#getId() */
	@Override
	public Integer getId() {
		return downloadId;
	}
	
	/** @see org.openmrs.OpenmrsObject#setId(Integer) */
	@Override
	public void setId(Integer id) {
		downloadId = id;
	}
	
	/**
	 * Gets the form downloaded, or null when the download held more or fewer than one form, or once
	 * that form has been purged.
	 */
	public Form getForm() {
		return form;
	}
	
	public String getDetail() {
		return detail;
	}
}
