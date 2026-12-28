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
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.commons.lang3.StringUtils;
import org.openmrs.Concept;
import org.openmrs.Encounter;
import org.openmrs.EncounterType;
import org.openmrs.Obs;
import org.openmrs.Patient;
import org.openmrs.Person;
import org.openmrs.api.context.Context;
import org.openmrs.module.actcore.ActCoreConstants;
import org.openmrs.util.PrivilegeConstants;

/**
 * Tells whether a patient's latest BPG Delivery form that recorded anaphylaxis has not yet been
 * followed by an RHD Consultation Visit. Encounters are ordered as Next steps orders them: by the
 * day the form records (Date of Injection, Date of Consultation Visit), else the day it was saved,
 * then by when they were saved and by id (AR-271). It reads the encounter types and the anaphylaxis
 * answer from the same global properties that Next steps reads.
 */
final class UnreviewedAnaphylaxis {
	
	private static final List<String> READS = Arrays.asList(PrivilegeConstants.GET_ENCOUNTERS, PrivilegeConstants.GET_OBS,
	    PrivilegeConstants.GET_ENCOUNTER_TYPES, PrivilegeConstants.GET_CONCEPTS, PrivilegeConstants.GET_GLOBAL_PROPERTIES);
	
	private UnreviewedAnaphylaxis() {
	}
	
	static boolean of(Patient patient) {
		for (String privilege : READS) {
			Context.addProxyPrivilege(privilege);
		}
		try {
			EncounterType bpg = type("bpg");
			EncounterType consult = type("consult");
			Concept answer = Context.getConceptService()
			        .getConceptByUuid(property(ActCoreConstants.GP_NEXT_STEPS_ANAPHYLAXIS_ANSWER));
			if (bpg == null || answer == null) {
				return false;
			}
			Comparator<Encounter> later = EncounterDay.order(days(patient));
			Encounter trigger = null;
			for (Obs obs : Context.getObsService().getObservations(Collections.<Person> singletonList(patient), null, null,
			    Collections.singletonList(answer), null, null, null, null, null, null, null, false)) {
				Encounter encounter = obs.getEncounter();
				if (encounter != null && !encounter.getVoided() && bpg.equals(encounter.getEncounterType())
				        && (trigger == null || later.compare(encounter, trigger) > 0)) {
					trigger = encounter;
				}
			}
			if (trigger == null) {
				return false;
			}
			for (Encounter encounter : Context.getEncounterService().getEncountersByPatient(patient)) {
				if (!encounter.getVoided() && encounter.getEncounterType().equals(consult)
				        && later.compare(encounter, trigger) > 0) {
					return false;
				}
			}
			return true;
		}
		finally {
			for (String privilege : READS) {
				Context.removeProxyPrivilege(privilege);
			}
		}
	}
	
	/**
	 * Gets the day of each of the patient's encounters that answers a date question; the others are
	 * dated by the day they were saved.
	 */
	private static Map<Encounter, LocalDate> days(Patient patient) {
		Set<String> dateConcepts = EncounterDay.dateConcepts();
		Map<Encounter, List<Obs>> dates = new HashMap<Encounter, List<Obs>>();
		for (Obs obs : Context.getObsService().getObservationsByPerson(patient)) {
			if (!obs.getVoided() && obs.getEncounter() != null && dateConcepts.contains(obs.getConcept().getUuid())) {
				if (!dates.containsKey(obs.getEncounter())) {
					dates.put(obs.getEncounter(), new ArrayList<Obs>());
				}
				dates.get(obs.getEncounter()).add(obs);
			}
		}
		Map<Encounter, LocalDate> days = new HashMap<Encounter, LocalDate>();
		for (Map.Entry<Encounter, List<Obs>> entry : dates.entrySet()) {
			days.put(entry.getKey(), EncounterDay.of(entry.getKey(), entry.getValue(), dateConcepts));
		}
		return days;
	}
	
	/**
	 * Gets the encounter type mapped to the key in actcore.nextSteps.encounterTypes, which lists
	 * key:uuid pairs separated by commas. It is null when the key is not mapped or no type has the
	 * uuid.
	 */
	private static EncounterType type(String key) {
		for (String pair : StringUtils
		        .split(StringUtils.defaultString(property(ActCoreConstants.GP_NEXT_STEPS_ENCOUNTER_TYPES)), ',')) {
			String[] parts = StringUtils.split(pair, ':');
			if (parts.length == 2 && key.equals(parts[0].trim())) {
				return Context.getEncounterService().getEncounterTypeByUuid(parts[1].trim());
			}
		}
		return null;
	}
	
	private static String property(String name) {
		return Context.getAdministrationService().getGlobalProperty(name);
	}
}
