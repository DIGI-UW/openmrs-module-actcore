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

import java.util.Date;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;
import javax.persistence.Temporal;
import javax.persistence.TemporalType;

import org.hibernate.annotations.NotFound;
import org.hibernate.annotations.NotFoundAction;
import org.openmrs.BaseOpenmrsObject;
import org.openmrs.Patient;
import org.openmrs.User;
import org.openmrs.module.actcore.ActCoreConstants;
import org.openmrs.module.patientflags.Flag;

/**
 * One dismissal of a patient's flag: who dismissed which flag for which patient, and when. A
 * dismissal is kept after the flag lowers for the patient, and after the flag is purged.
 */
@Entity
@Table(name = ActCoreConstants.FLAG_DISMISSAL_TABLE)
public class FlagDismissal extends BaseOpenmrsObject {
	
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "dismissal_id")
	private Integer dismissalId;
	
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "patient_id", nullable = false)
	private Patient patient;
	
	// The column has no foreign key, so a purged flag leaves a dismissal whose flag reads as null.
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "flag_id", nullable = false)
	@NotFound(action = NotFoundAction.IGNORE)
	private Flag flag;
	
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "dismissed_by")
	private User dismissedBy;
	
	@Temporal(TemporalType.TIMESTAMP)
	@Column(name = "date_dismissed", nullable = false)
	private Date dateDismissed;
	
	protected FlagDismissal() {
	}
	
	public FlagDismissal(Patient patient, Flag flag, User dismissedBy, Date dateDismissed) {
		this.patient = patient;
		this.flag = flag;
		this.dismissedBy = dismissedBy;
		this.dateDismissed = dateDismissed;
	}
	
	/** @see org.openmrs.OpenmrsObject#getId() */
	@Override
	public Integer getId() {
		return dismissalId;
	}
	
	/** @see org.openmrs.OpenmrsObject#setId(Integer) */
	@Override
	public void setId(Integer id) {
		dismissalId = id;
	}
	
	public Patient getPatient() {
		return patient;
	}
	
	/**
	 * Gets the flag dismissed, or null once that flag has been purged.
	 */
	public Flag getFlag() {
		return flag;
	}
	
	public User getDismissedBy() {
		return dismissedBy;
	}
	
	public Date getDateDismissed() {
		return dateDismissed;
	}
}
