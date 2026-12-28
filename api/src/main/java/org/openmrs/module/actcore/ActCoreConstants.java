/*
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 *
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.module.actcore;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The names that ACT Core shares with its config.xml, its database and the modules it depends on:
 * the global properties it declares, the one core keeps of whether it is started, its user
 * property, its tables, and the privileges of other modules that it checks or proxies, the page
 * sizes of its logs, the patient fields a download may choose, and the run chart metrics with the
 * limits on a run chart's range. Each is spelled here once, and the code refers to it through these
 * constants. The config.xml describes each global property. ACT Core's own privileges are in
 * {@link ActCorePrivileges}.
 */
public final class ActCoreConstants {
	
	public static final String GP_REGISTRY_PROGRAM = "actcore.registryProgram";
	
	public static final String GP_STUDY_TEMPLATE_PROGRAM = "actcore.studyTemplateProgram";
	
	public static final String GP_STUDIES_CONSENT_ATTRIBUTE_TYPE = "actcore.studies.consentAttributeType";
	
	public static final String GP_STUDIES_OPT_IN_ATTRIBUTE_TYPE = "actcore.studies.optInAttributeType";
	
	public static final String GP_STUDIES_YES_CONCEPT = "actcore.studies.yesConcept";
	
	public static final String GP_STUDIES_PARTICIPANT_ID_ATTRIBUTE_TYPE = "actcore.studies.participantIdAttributeType";
	
	public static final String GP_REGISTRY_DEATH_STATE_CONCEPT = "actcore.registry.deathStateConcept";
	
	public static final String GP_STUDIES_DEATH_STATE_CONCEPT = "actcore.studies.deathStateConcept";
	
	public static final String GP_USERS_SITE_ADMINISTRATOR_ROLES = "actcore.users.siteAdministratorRoles";
	
	public static final String GP_USERS_INSTANCE_ADMINISTRATOR_ROLES = "actcore.users.instanceAdministratorRoles";
	
	public static final String GP_USERS_GLOBAL_ADMINISTRATOR_ROLES = "actcore.users.globalAdministratorRoles";
	
	public static final String GP_LIST_FLAG_TAG = "actcore.listFlagTag";
	
	public static final String GP_DISMISS_FLAG_TAG = "actcore.dismissFlagTag";
	
	public static final String GP_LIST_COHORT_TYPE = "actcore.listCohortType";
	
	public static final String GP_REFRESH_LAST_FINISHED = "actcore.refresh.lastFinished";
	
	public static final String GP_ADHERENCE_PRESCRIPTION_CONCEPT = "actcore.adherence.prescriptionConcept";
	
	public static final String GP_ADHERENCE_INJECTION_INTERVALS = "actcore.adherence.injectionIntervals";
	
	public static final String GP_ADHERENCE_NO_PROPHYLAXIS_ANSWERS = "actcore.adherence.noProphylaxisAnswers";
	
	public static final String GP_ADHERENCE_DATE_STARTED_CONCEPT = "actcore.adherence.dateStartedConcept";
	
	public static final String GP_ADHERENCE_DATE_STOPPED_CONCEPT = "actcore.adherence.dateStoppedConcept";
	
	public static final String GP_ADHERENCE_INJECTION_DATE_CONCEPT = "actcore.adherence.injectionDateConcept";
	
	public static final String GP_ADHERENCE_ESTIMATE_CONCEPT = "actcore.adherence.estimateConcept";
	
	public static final String GP_ADHERENCE_ESTIMATE_DATE_CONCEPT = "actcore.adherence.estimateDateConcept";
	
	public static final String GP_ADHERENCE_ORAL_FIRST_DUE_DAYS = "actcore.adherence.oralFirstDueDays";
	
	public static final String GP_ADHERENCE_PRESCRIPTION_DURATION_CONCEPT = "actcore.adherence.prescriptionDurationConcept";
	
	public static final String GP_ADHERENCE_PRESCRIPTION_DURATIONS = "actcore.adherence.prescriptionDurations";
	
	public static final String GP_ADHERENCE_CONSULTATION_DATE_CONCEPT = "actcore.adherence.consultationDateConcept";
	
	public static final String GP_ADHERENCE_DATA_ENTRY_CONCEPT = "actcore.adherence.dataEntryConcept";
	
	public static final String GP_ADHERENCE_DATA_ENTRY_INTERVALS = "actcore.adherence.dataEntryIntervals";
	
	public static final String GP_NEXT_STEPS_ENCOUNTER_TYPES = "actcore.nextSteps.encounterTypes";
	
	public static final String GP_NEXT_STEPS_FLAGS = "actcore.nextSteps.flags";
	
	public static final String GP_NEXT_STEPS_DOSE_WITHIN_DAYS = "actcore.nextSteps.doseWithinDays";
	
	public static final String GP_NEXT_STEPS_ECHO_MONTHS = "actcore.nextSteps.echoMonths";
	
	public static final String GP_NEXT_STEPS_ADHERENCE_BELOW = "actcore.nextSteps.adherenceBelow";
	
	public static final String GP_NEXT_STEPS_DOSE_AFTER_EARLIER_STEPS = "actcore.nextSteps.doseAfterEarlierSteps";
	
	public static final String GP_NEXT_STEPS_ECHO_DATE_CONCEPT = "actcore.nextSteps.echoDateConcept";
	
	public static final String GP_NEXT_STEPS_ANAPHYLAXIS_ANSWER = "actcore.nextSteps.anaphylaxisAnswer";
	
	public static final String GP_NEXT_STEPS_NEXT_INR_DATE_CONCEPT = "actcore.nextSteps.nextInrDateConcept";
	
	public static final String GP_INR_DATE_TESTED_CONCEPT = "actcore.inr.dateTestedConcept";
	
	public static final String GP_PROCEDURE_DATE_CONCEPT = "actcore.procedure.dateConcept";
	
	public static final String GP_ADMISSION_DATE_CONCEPT = "actcore.admission.dateConcept";
	
	public static final String GP_SERVICE_DATE_CONCEPT = "actcore.service.dateConcept";
	
	public static final String GP_CONSULTATION_NEXT_AMOUNT_CONCEPT = "actcore.consultation.nextAmountConcept";
	
	public static final String GP_CONSULTATION_NEXT_PERIOD_CONCEPT = "actcore.consultation.nextPeriodConcept";
	
	public static final String GP_CONSULTATION_ENCOUNTER_TYPE = "actcore.consultation.encounterType";
	
	public static final String GP_DOWNLOAD_IDENTIFYING_IDENTIFIER_TYPES = "actcore.download.identifyingIdentifierTypes";
	
	public static final String GP_DOWNLOAD_IDENTIFYING_ATTRIBUTE_TYPES = "actcore.download.identifyingAttributeTypes";
	
	public static final String GP_DOWNLOAD_IDENTIFYING_CONCEPTS = "actcore.download.identifyingConcepts";
	
	public static final String GP_LOGS_CLINIC_ATTRIBUTE_TYPES = "actcore.logs.clinicAttributeTypes";
	
	public static final String GP_RUN_CHARTS_REPORT = "actcore.runCharts.report";
	
	public static final String GP_FORMS_FEMALE_ONLY = "actcore.forms.femaleOnly";
	
	public static final String GP_TASKS_OFF_WHILE_STOPPED = "actcore.tasksOffWhileStopped";
	
	/**
	 * The global property core keeps of whether ACT Core is started. Core sets it to false on a stop,
	 * or a failed start that core records as stopped, and leaves it as it is when OpenMRS shuts down.
	 */
	public static final String MODULE_STARTED_PROPERTY = "actcore.started";
	
	/**
	 * The name of the user property that holds the user's clinics, as location uuids separated by
	 * commas.
	 */
	public static final String USER_PROPERTY_CLINICS = "actcore.clinics";
	
	/**
	 * The table holding one row per patient with a prescription: their regimen, adherence, last
	 * injection and next due date, as the latest refresh computed them.
	 */
	public static final String PROPHYLAXIS_ADHERENCE_TABLE = "actcore_prophylaxis_adherence";
	
	/**
	 * The table holding whether each injection was on time, timed as the chart times it, for reports
	 * that count on-time injections over a period.
	 */
	public static final String INJECTION_TIMING_TABLE = "actcore_injection_timing";
	
	/**
	 * The table that holds one row per flag raised for a patient, with when it was raised and any
	 * dismissal. A row is deleted once its flag lowers.
	 */
	public static final String RAISED_FLAG_TABLE = "actcore_raised_flag";
	
	/**
	 * The table that keeps each dismissal for good, since the refresh deletes a row of
	 * {@link #RAISED_FLAG_TABLE} once its flag lowers.
	 */
	public static final String FLAG_DISMISSAL_TABLE = "actcore_flag_dismissal";
	
	/** The table that holds one row per download recorded. */
	public static final String DOWNLOAD_LOG_TABLE = "actcore_download_log";
	
	/**
	 * The most bytes of UTF-8 a recorded download's detail holds, which is the size of MariaDB's TEXT,
	 * the type of {@link #DOWNLOAD_LOG_TABLE}'s detail column. A longer detail is refused.
	 */
	public static final int MAX_DOWNLOAD_DETAIL_BYTES = 65535;
	
	/** The table that holds the screening counts, one row per saved clinic month. */
	public static final String SCREENING_COUNT_TABLE = "actcore_screening_count";
	
	/**
	 * The void reason given to a month's screening counts when a later save of the month replaces them.
	 */
	public static final String SCREENING_COUNT_REPLACED_REASON = "Replaced by a later save of the month";
	
	/** The audit log module's privilege for reading its audit logs, which the activity log needs. */
	public static final String AUDITLOGWEB_VIEW_AUDIT_LOGS = "View Audit Logs";
	
	/**
	 * The audit log module's privilege for reading its read audit, which the read log and the list of
	 * downloads need, since a download is a read of patients' data.
	 */
	public static final String AUDITLOGWEB_VIEW_READ_AUDIT_LOGS = "View Read Audit Logs";
	
	/** The cohort module's privilege for reading cohorts, which the patient lists of flags need. */
	public static final String COHORT_VIEW_COHORTS = "View Cohorts In Cohort Module";
	
	/** The cohort module's privilege for changing cohorts, which the patient lists of flags need. */
	public static final String COHORT_EDIT_COHORTS = "Edit Cohorts in Cohort Module";
	
	/**
	 * The number of entries an activity or read log page holds when the request does not say how many
	 * it wants.
	 */
	public static final int LOG_DEFAULT_LIMIT = 20;
	
	/** The most entries an activity or read log page holds, whatever the request asks for. */
	public static final int LOG_MAX_LIMIT = 100;
	
	/**
	 * The number of downloads a download log page holds when the filter does not say how many it wants.
	 */
	public static final int DOWNLOAD_DEFAULT_LIMIT = 100;
	
	/** The most downloads a download log page holds, whatever the filter asks for. */
	public static final int DOWNLOAD_MAX_LIMIT = 500;
	
	/**
	 * The patient fields a download of saved forms may choose, as their keys mapped to their column
	 * labels, in the order their columns take. The ACT ID is not among them, since every row starts
	 * with it. The identifiers and phones fields each give a column per type that the identifying
	 * properties name.
	 */
	public static final Map<String, String> DOWNLOAD_PATIENT_FIELDS;
	
	/**
	 * The keys of the {@link #DOWNLOAD_PATIENT_FIELDS} that identify the patient, which only a download
	 * with identifiers gives.
	 */
	public static final List<String> DOWNLOAD_IDENTIFYING_PATIENT_FIELDS = Collections
	        .unmodifiableList(Arrays.asList("givenName", "familyName", "birthDate", "identifiers", "phones"));
	
	static {
		Map<String, String> fields = new LinkedHashMap<String, String>();
		fields.put("givenName", "Given name");
		fields.put("familyName", "Family name");
		fields.put("birthDate", "Birth date");
		fields.put("identifiers", "ID numbers");
		fields.put("phones", "Phone numbers");
		fields.put("sex", "Sex");
		fields.put("age", "Age");
		DOWNLOAD_PATIENT_FIELDS = Collections.unmodifiableMap(fields);
	}
	
	/**
	 * The run chart metric that the run charts report does not give, so ACT Core counts it: the
	 * patients on BPG whose adherence on the day was at least 80% and who were covered that day.
	 */
	public static final String RUN_CHART_ADHERENT = "active_registrants_adherent";
	
	/**
	 * ACT 2.0's eight run chart metrics, in the order they are charted. consultation_visit_total and
	 * active_registrants_rhd are not among them, as they serve only as denominators.
	 */
	public static final List<String> RUN_CHART_METRICS = Collections.unmodifiableList(Arrays.asList("total_registrants",
	    "active_registrants", "active_registrants_seen_last_7_months", "active_registrants_prescribed_prophylaxis",
	    RUN_CHART_ADHERENT, "consultation_visits_with_echocardiogram_resulted", "consultation_visits_with_intervention",
	    "interventions_completed"));
	
	/**
	 * The most run chart points one request may calculate, since MariaDB stops a recursive query at
	 * 1000 iterations.
	 */
	public static final int RUN_CHART_MOST_POINTS = 1000;
	
	/** The longest range, in days, that may be charted in daily points. */
	public static final int RUN_CHART_MOST_DAILY_DAYS = 92;
	
	private ActCoreConstants() {
	}
}
