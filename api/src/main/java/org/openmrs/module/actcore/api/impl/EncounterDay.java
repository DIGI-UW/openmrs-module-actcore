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

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.commons.lang3.StringUtils;
import org.openmrs.Concept;
import org.openmrs.Encounter;
import org.openmrs.Obs;
import org.openmrs.Patient;
import org.openmrs.Person;
import org.openmrs.api.context.Context;
import org.openmrs.module.actcore.ActCoreConstants;

/**
 * Dates an encounter by the day its form records, the clinician's date, rather than by when the
 * form was saved. The forms leave the encounter's own date to the moment of saving, which falls on
 * a later day when a visit is entered afterwards or saved west of the server (AR-258, AR-271). The
 * day is the Date of Consultation Visit, Date of Injection, Date of Adherence Estimate, Date of
 * Echocardiogram, Date Tested, Date of Procedure, Date Admitted or Date of Service the encounter
 * records, as their global properties name them, and else the day it was saved (AR-272).
 */
final class EncounterDay {
	
	/** How many encounters to read the dates of in one query. */
	private static final int BATCH = 500;
	
	private EncounterDay() {
	}
	
	/**
	 * Gets the uuids of the date questions that date their encounter, from the global properties that
	 * are set.
	 */
	static Set<String> dateConcepts() {
		Set<String> uuids = new HashSet<String>();
		for (String name : new String[] { ActCoreConstants.GP_ADHERENCE_CONSULTATION_DATE_CONCEPT,
		        ActCoreConstants.GP_ADHERENCE_INJECTION_DATE_CONCEPT, ActCoreConstants.GP_ADHERENCE_ESTIMATE_DATE_CONCEPT,
		        ActCoreConstants.GP_NEXT_STEPS_ECHO_DATE_CONCEPT, ActCoreConstants.GP_INR_DATE_TESTED_CONCEPT,
		        ActCoreConstants.GP_PROCEDURE_DATE_CONCEPT, ActCoreConstants.GP_ADMISSION_DATE_CONCEPT,
		        ActCoreConstants.GP_SERVICE_DATE_CONCEPT }) {
			String uuid = StringUtils.trimToNull(Context.getAdministrationService().getGlobalProperty(name));
			if (uuid != null) {
				uuids.add(uuid);
			}
		}
		return uuids;
	}
	
	/**
	 * Gets the encounter's day: the latest of the date questions it answers, else the day it was saved.
	 *
	 * @param encounter the encounter
	 * @param obs the encounter's obs that are not voided
	 * @param dateConcepts the uuids of the date questions, as {@link #dateConcepts()} gives them
	 * @return the day
	 */
	static LocalDate of(Encounter encounter, Collection<Obs> obs, Set<String> dateConcepts) {
		LocalDate dated = null;
		for (Obs one : obs) {
			if (one.getValueDatetime() != null && dateConcepts.contains(one.getConcept().getUuid())) {
				LocalDate day = day(one.getValueDatetime());
				dated = dated == null || day.isAfter(dated) ? day : dated;
			}
		}
		return dated != null ? dated : day(encounter.getEncounterDatetime());
	}
	
	/**
	 * Gets the day each encounter records, the latest of the date questions it answers, for the
	 * encounters that answer one; the others are left out. The caller must hold Get Observations and
	 * Get Concepts.
	 *
	 * @param patient the patient whose encounters they are, or null for encounters of any patient
	 * @param encounters the encounters
	 */
	static Map<Encounter, LocalDate> recorded(Patient patient, List<Encounter> encounters) {
		Map<Encounter, LocalDate> days = new HashMap<Encounter, LocalDate>();
		List<Concept> questions = new ArrayList<Concept>();
		for (String uuid : dateConcepts()) {
			Concept question = Context.getConceptService().getConceptByUuid(uuid);
			if (question != null) {
				questions.add(question);
			}
		}
		if (questions.isEmpty() || encounters.isEmpty()) {
			return days;
		}
		List<Person> persons = patient == null ? null : Collections.<Person> singletonList(patient);
		for (int i = 0; i < encounters.size(); i += BATCH) {
			for (Obs obs : Context.getObsService().getObservations(persons,
			    encounters.subList(i, Math.min(encounters.size(), i + BATCH)), questions, null, null, null, null, null, null,
			    null, null, false)) {
				if (obs.getValueDatetime() != null) {
					LocalDate day = day(obs.getValueDatetime());
					LocalDate dated = days.get(obs.getEncounter());
					days.put(obs.getEncounter(), dated == null || day.isAfter(dated) ? day : dated);
				}
			}
		}
		return days;
	}
	
	/**
	 * Orders encounters by their day, then, on the same day, by when they were saved and by id, which
	 * keeps the order of saving between forms of one day.
	 *
	 * @param days each encounter's day, as {@link #of} gives it
	 */
	static Comparator<Encounter> order(final Map<Encounter, LocalDate> days) {
		return new Comparator<Encounter>() {
			
			@Override
			public int compare(Encounter a, Encounter b) {
				LocalDate dayA = days.containsKey(a) ? days.get(a) : day(a.getEncounterDatetime());
				LocalDate dayB = days.containsKey(b) ? days.get(b) : day(b.getEncounterDatetime());
				int byDay = dayA.compareTo(dayB);
				if (byDay != 0) {
					return byDay;
				}
				int bySaved = a.getEncounterDatetime().compareTo(b.getEncounterDatetime());
				return bySaved != 0 ? bySaved : a.getEncounterId().compareTo(b.getEncounterId());
			}
		};
	}
	
	static LocalDate day(Date date) {
		return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
	}
}
