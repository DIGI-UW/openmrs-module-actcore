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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.openmrs.Concept;
import org.openmrs.Encounter;
import org.openmrs.EncounterType;
import org.openmrs.Obs;
import org.openmrs.Patient;
import org.openmrs.PatientProgram;
import org.openmrs.Person;
import org.openmrs.Program;
import org.openmrs.api.context.Context;
import org.openmrs.module.actcore.ActCoreConstants;
import org.openmrs.util.PrivilegeConstants;

/**
 * Works out the date a patient's next cardiology review is due, as the registry report's
 * next_consultation_date and the RHD cardiology follow-up due flag work it out. The date is the
 * Next Consultation Time Amount on the patient's latest consultation, the latest by its Date of
 * Consultation Visit (AR-272), counted from that date (else the day it was saved, AR-271) in the
 * Time Period recorded on the same encounter. A latest consultation that leaves them blank dates no
 * review: an earlier consultation's answer is not reused (AR-253).
 */
final class NextConsultation {
	
	private static final String DAYS = "1072AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA";
	
	private static final String WEEKS = "1073AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA";
	
	private static final String MONTHS = "1074AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA";
	
	private static final String YEARS = "1734AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA";
	
	private static final List<String> READS = Arrays.asList(PrivilegeConstants.GET_CONCEPTS,
	    PrivilegeConstants.GET_ENCOUNTER_TYPES, PrivilegeConstants.GET_PROGRAMS, PrivilegeConstants.GET_PATIENT_PROGRAMS);
	
	private NextConsultation() {
	}
	
	/**
	 * Gets the date the patient's next cardiology review is due. The caller must hold Get Encounters
	 * and Get Observations for a patient whose review date is read, while the configuration and the
	 * patient's enrolment are read with proxy privileges.
	 *
	 * @param patient the patient
	 * @return the due date. It is null when the amount and period concepts or the consultation
	 *         encounter type are not configured, when the patient is not enrolled in the registry now,
	 *         when the patient has died, when the patient has no consultation, when the latest
	 *         consultation records no amount or no period, and when the recorded period is not days,
	 *         weeks, months or years.
	 * @throws org.openmrs.api.APIAuthenticationException when the caller lacks Get Encounters or Get
	 *             Observations, the concepts and the type are configured, and the patient is alive and
	 *             enrolled in the registry
	 */
	public static LocalDate of(Patient patient) {
		Concept amount;
		Concept period;
		Concept visitDate;
		EncounterType type;
		boolean enrolled;
		proxyReads(true);
		try {
			amount = concept(ActCoreConstants.GP_CONSULTATION_NEXT_AMOUNT_CONCEPT);
			period = concept(ActCoreConstants.GP_CONSULTATION_NEXT_PERIOD_CONCEPT);
			visitDate = concept(ActCoreConstants.GP_ADHERENCE_CONSULTATION_DATE_CONCEPT);
			type = encounterType(ActCoreConstants.GP_CONSULTATION_ENCOUNTER_TYPE);
			enrolled = onRegistry(patient);
		}
		finally {
			proxyReads(false);
		}
		// The RHD cardiology follow-up due flag leaves out the dead too (p.dead = 0).
		if (amount == null || period == null || type == null || !enrolled || Boolean.TRUE.equals(patient.getDead())) {
			return null;
		}
		
		Encounter latest = latestConsultation(patient, type, visitDate);
		if (latest == null) {
			return null;
		}
		List<Concept> questions = new ArrayList<Concept>(Arrays.asList(amount, period));
		if (visitDate != null) {
			questions.add(visitDate);
		}
		List<Obs> answers = Context.getObsService().getObservations(Collections.<Person> singletonList(patient),
		    Collections.singletonList(latest), questions, null, null, null, null, null, null, null, null, false);
		// Only an amount whose encounter also records a period counts, as the report's join requires.
		Obs value = null;
		Concept unit = null;
		LocalDate seen = null;
		for (Obs obs : answers) {
			if (visitDate != null && obs.getConcept().equals(visitDate) && obs.getValueDatetime() != null) {
				LocalDate day = EncounterDay.day(obs.getValueDatetime());
				seen = seen == null || day.isAfter(seen) ? day : seen;
			} else if (obs.getConcept().equals(amount) && obs.getValueNumeric() != null
			        && (value == null || obs.getObsId() > value.getObsId())) {
				value = obs;
			} else if (obs.getConcept().equals(period) && obs.getValueCoded() != null && unit == null) {
				unit = obs.getValueCoded();
			}
		}
		if (value == null || unit == null) {
			return null;
		}
		return after(seen != null ? seen : EncounterDay.day(latest.getEncounterDatetime()),
		    Math.round(value.getValueNumeric()), unit);
	}
	
	/**
	 * Gets the patient's latest consultation: the last by its Date of Consultation Visit, else the day
	 * it was saved, and then the last saved (AR-272). Null for a patient with no consultation.
	 */
	private static Encounter latestConsultation(Patient patient, EncounterType type, Concept visitDate) {
		List<Encounter> consultations = Context.getEncounterService().getEncounters(patient, null, null, null, null,
		    Collections.singleton(type), null, null, null, false);
		if (consultations.isEmpty()) {
			return null;
		}
		Map<Encounter, LocalDate> days = new HashMap<Encounter, LocalDate>();
		if (visitDate != null) {
			Map<Encounter, List<Obs>> dates = new HashMap<Encounter, List<Obs>>();
			for (Obs obs : Context.getObsService().getObservations(Collections.<Person> singletonList(patient),
			    consultations, Collections.singletonList(visitDate), null, null, null, null, null, null, null, null,
			    false)) {
				if (!dates.containsKey(obs.getEncounter())) {
					dates.put(obs.getEncounter(), new ArrayList<Obs>());
				}
				dates.get(obs.getEncounter()).add(obs);
			}
			for (Map.Entry<Encounter, List<Obs>> entry : dates.entrySet()) {
				days.put(entry.getKey(),
				    EncounterDay.of(entry.getKey(), entry.getValue(), Collections.singleton(visitDate.getUuid())));
			}
		}
		return Collections.max(consultations, EncounterDay.order(days));
	}
	
	private static LocalDate after(LocalDate seen, long amount, Concept period) {
		String unit = period.getUuid();
		if (DAYS.equals(unit)) {
			return seen.plusDays(amount);
		}
		if (WEEKS.equals(unit)) {
			return seen.plusWeeks(amount);
		}
		if (MONTHS.equals(unit)) {
			return seen.plusMonths(amount);
		}
		if (YEARS.equals(unit)) {
			return seen.plusYears(amount);
		}
		return null;
	}
	
	private static boolean onRegistry(Patient patient) {
		String uuid = Context.getAdministrationService().getGlobalProperty(ActCoreConstants.GP_REGISTRY_PROGRAM);
		Program program = uuid == null ? null : Context.getProgramWorkflowService().getProgramByUuid(uuid.trim());
		if (program == null) {
			return false;
		}
		for (PatientProgram enrolment : Context.getProgramWorkflowService().getPatientPrograms(patient, program, null, null,
		    null, null, false)) {
			if (enrolment.getDateCompleted() == null) {
				return true;
			}
		}
		return false;
	}
	
	private static Concept concept(String property) {
		String uuid = Context.getAdministrationService().getGlobalProperty(property);
		return uuid == null ? null : Context.getConceptService().getConceptByUuid(uuid.trim());
	}
	
	private static EncounterType encounterType(String property) {
		String uuid = Context.getAdministrationService().getGlobalProperty(property);
		return uuid == null || uuid.trim().isEmpty() ? null
		        : Context.getEncounterService().getEncounterTypeByUuid(uuid.trim());
	}
	
	private static void proxyReads(boolean add) {
		for (String privilege : READS) {
			if (add) {
				Context.addProxyPrivilege(privilege);
			} else {
				Context.removeProxyPrivilege(privilege);
			}
		}
	}
}
