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

/**
 * What a patient held on a day, as the adherence replay gives it: the adherence, and when the next
 * dose was due.
 */
public final class AdherenceDay {
	
	private final double adherence;
	
	private final LocalDate nextDue;
	
	/**
	 * Creates a day's adherence.
	 *
	 * @param adherence the adherence as a fraction
	 * @param nextDue when the next dose was due, or null when the replay set none
	 */
	public AdherenceDay(double adherence, LocalDate nextDue) {
		this.adherence = adherence;
		this.nextDue = nextDue;
	}
	
	public double getAdherence() {
		return adherence;
	}
	
	/** Gets when the next dose was due, or null when the replay set none. */
	public LocalDate getNextDue() {
		return nextDue;
	}
	
	/**
	 * Tells whether the patient was covered on a day: the next dose not yet due, as the care cascade's
	 * Covered today reads it.
	 *
	 * @param day the day to check
	 * @return true when a next due date is set and is not before the day
	 */
	public boolean isCoveredOn(LocalDate day) {
		return nextDue != null && !nextDue.isBefore(day);
	}
}
