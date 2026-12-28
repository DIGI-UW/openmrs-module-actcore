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

import java.time.LocalDate;

import org.openmrs.Concept;
import org.openmrs.Encounter;

/**
 * A gap behind a patient's flag: a question that is missing from one of the patient's encounters,
 * as the flag's SQL criteria report it.
 */
public class FlagGap {
	
	private final Encounter encounter;
	
	private final Concept question;
	
	private final LocalDate clinicianDate;
	
	public FlagGap(Encounter encounter, Concept question) {
		this(encounter, question, null);
	}
	
	/**
	 * @param clinicianDate the day the encounter's form records, such as its Date of Consultation
	 *            Visit, or null when it records none
	 */
	public FlagGap(Encounter encounter, Concept question, LocalDate clinicianDate) {
		this.encounter = encounter;
		this.question = question;
		this.clinicianDate = clinicianDate;
	}
	
	public Encounter getEncounter() {
		return encounter;
	}
	
	public Concept getQuestion() {
		return question;
	}
	
	/**
	 * Gets the day the encounter's form records, such as its Date of Consultation Visit, or null when
	 * it records none and only the day it was saved dates it (AR-273).
	 */
	public LocalDate getClinicianDate() {
		return clinicianDate;
	}
}
