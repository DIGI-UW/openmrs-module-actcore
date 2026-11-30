/*
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 *
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.module.actcore.adherence;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import org.junit.Before;
import org.junit.Test;
import org.openmrs.Encounter;
import org.openmrs.GlobalProperty;
import org.openmrs.Obs;
import org.openmrs.api.context.Context;
import org.openmrs.module.actcore.runchart.RunCharts;
import org.openmrs.module.reporting.dataset.definition.SqlDataSetDefinition;
import org.openmrs.module.reporting.evaluation.parameter.Mapped;
import org.openmrs.module.reporting.evaluation.parameter.Parameter;
import org.openmrs.module.reporting.report.definition.ReportDefinition;
import org.openmrs.module.reporting.report.definition.service.ReportDefinitionService;

/** The adherent count of a past point is a replay of each listed patient's history to that day. */
public class RunChartAdherenceContextTest extends AdherenceContextTest {
	
	private static final String REPORT_UUID = "7b0f6a9e-3c51-4e0b-9d1a-2f6c8e4a1b33";
	
	private static final LocalDate EARLIER = TODAY.minusDays(35);
	
	/**
	 * A report listing patient 7 as the one active BPG patient on two days 35 days apart, and nobody on
	 * the days between, from the start on.
	 */
	@Before
	public void pointAtAReportListingPatient7() {
		StringBuilder select = new StringBuilder("select cast(dateadd('DAY', -x, date '" + TODAY
		        + "') as date) as point_date, null as clinic_uuid, 0 as total_registrants, 0 as active_registrants,"
		        + " 0 as active_registrants_rhd, 0 as active_registrants_seen_last_7_months, 0 as active_registrants_prescribed_prophylaxis,"
		        + " 0 as consultation_visit_total, 0 as consultation_visits_with_echocardiogram_resulted,"
		        + " 0 as consultation_visits_with_intervention, 0 as interventions_completed,"
		        + " 0 as active_registrants_on_bpg, null as bpg_patient_ids from system_range(1, 34)");
		for (LocalDate day : new LocalDate[] { EARLIER, TODAY }) {
			select.append(" union all ");
			select.append("select date '").append(day).append("' as point_date, null as clinic_uuid,")
			        .append(" 1 as total_registrants, 1 as active_registrants, 1 as active_registrants_rhd,")
			        .append(" 1 as active_registrants_seen_last_7_months,")
			        .append(" 1 as active_registrants_prescribed_prophylaxis, 0 as consultation_visit_total,")
			        .append(
			            " 0 as consultation_visits_with_echocardiogram_resulted, 0 as consultation_visits_with_intervention,")
			        .append(" 0 as interventions_completed, 1 as active_registrants_on_bpg, '7' as bpg_patient_ids");
		}
		SqlDataSetDefinition sql = new SqlDataSetDefinition();
		sql.addParameter(new Parameter("startDate", "From", java.util.Date.class));
		sql.addParameter(new Parameter("endDate", "To", java.util.Date.class));
		sql.addParameter(new Parameter("points", "Points", String.class));
		sql.setSqlQuery("select * from (" + select + ") points where point_date >= :startDate");
		ReportDefinition report = new ReportDefinition();
		report.setUuid(REPORT_UUID);
		report.setName("Run chart adherence test report");
		report.addParameter(new Parameter("startDate", "From", java.util.Date.class));
		report.addParameter(new Parameter("endDate", "To", java.util.Date.class));
		report.addParameter(new Parameter("points", "Points", String.class));
		report.addDataSetDefinition("metrics", Mapped.mapStraightThrough(sql));
		Context.getService(ReportDefinitionService.class).saveDefinition(report);
		Context.getAdministrationService().saveGlobalProperty(new GlobalProperty(RunCharts.GP_REPORT, REPORT_UUID));
	}
	
	@Test
	public void calculate_shouldReplayEachListedPatientsAdherenceToThePointsDayAndWriteNoRow() {
		// Q21 BPG started 60 days ago, given then and 21 days later, then never again.
		Encounter consultation = encounter(7, 60);
		prescribe(consultation, q21, 60, null);
		given(consultation, 60);
		given(encounter(7, 39), 39);
		
		List<RunCharts.Point> adherent = new RunCharts().calculate(null, EARLIER, TODAY, RunCharts.Period.DAY)
		        .get("active_registrants_adherent");
		
		// On the earlier day the next injection, due 18 days ago, was not yet late; today it is 18 days late.
		assertEquals(EARLIER, adherent.get(0).date);
		assertEquals(Double.valueOf(100), adherent.get(0).value);
		assertEquals(Long.valueOf(1), adherent.get(0).count);
		assertEquals(TODAY, adherent.get(35).date);
		assertEquals(Double.valueOf(0), adherent.get(35).value);
		// A day the report lists nobody for counts nobody, whatever the patient's adherence then.
		assertNull(adherent.get(1).value);
		assertEquals(0, rows().size());
	}
	
	@Test
	public void calculate_shouldCountAPatientAdherentOnlyOnADayTheyAreCovered() {
		// Q28 on time from 200 days ago until 32 days ago, so the next injection was due 4 days ago.
		onTimeUntil(32);
		Map<LocalDate, AdherenceSeries.Day> replayed = AdherenceSeries
		        .adherenceOn(Collections.singleton(7), new TreeSet<LocalDate>(Arrays.asList(EARLIER, TODAY))).get(7);
		assertTrue(replayed.get(EARLIER).adherence >= 0.8);
		assertTrue(replayed.get(EARLIER).coveredOn(EARLIER));
		assertTrue(replayed.get(TODAY).adherence >= 0.8);
		assertFalse(replayed.get(TODAY).coveredOn(TODAY));
		
		List<RunCharts.Point> adherent = new RunCharts().calculate(null, EARLIER, TODAY, RunCharts.Period.DAY)
		        .get("active_registrants_adherent");
		
		assertEquals(EARLIER, adherent.get(0).date);
		assertEquals(Long.valueOf(1), adherent.get(0).count);
		assertEquals(TODAY, adherent.get(35).date);
		assertEquals(Long.valueOf(0), adherent.get(35).count);
	}
	
	@Test
	public void calculate_shouldCountAPatientCoveredOnTheDayTheirNextInjectionIsDue() {
		// Q28 on time from 196 days ago until 28 days ago, so the next injection is due today.
		prescribe(encounter(7, 196), q28, 196, null);
		for (int daysAgo = 196; daysAgo >= 28; daysAgo -= 28) {
			given(encounter(7, daysAgo), daysAgo);
		}
		AdherenceSeries.Day replayed = AdherenceSeries
		        .adherenceOn(Collections.singleton(7), new TreeSet<LocalDate>(Collections.singleton(TODAY))).get(7)
		        .get(TODAY);
		assertEquals(TODAY, replayed.nextDue);
		assertTrue(replayed.coveredOn(TODAY));
		
		RunCharts.Point today = new RunCharts().calculate(null, TODAY, TODAY, RunCharts.Period.DAY)
		        .get("active_registrants_adherent").get(0);
		
		assertEquals(Long.valueOf(1), today.count);
	}
	
	@Test
	public void calculate_shouldCountAnAdherenceOfExactlyEightyPercentAsAdherent() {
		prescribe(encounter(7, 60), oralPenicillin, 60, null);
		estimate(encounter(7, 15), 80.0);
		
		RunCharts.Point today = new RunCharts().calculate(null, TODAY, TODAY, RunCharts.Period.DAY)
		        .get("active_registrants_adherent").get(0);
		
		assertEquals(Long.valueOf(1), today.count);
		assertEquals(Double.valueOf(100), today.value);
	}
	
	@Test
	public void calculate_shouldNotCountAnAdherentPatientWithNoNextDueDate() {
		// Oral penicillin 60 days ago, an estimate of 90 saved 15 days ago with no Prescription duration.
		prescribe(encounter(7, 60), oralPenicillin, 60, null);
		Obs value = obs(encounter(7, 15), estimate);
		value.setValueNumeric(90.0);
		Context.getObsService().saveObs(value, null);
		AdherenceSeries.Day replayed = AdherenceSeries
		        .adherenceOn(Collections.singleton(7), new TreeSet<LocalDate>(Collections.singleton(TODAY))).get(7)
		        .get(TODAY);
		assertTrue(replayed.adherence >= 0.8);
		assertNull(replayed.nextDue);
		
		RunCharts.Point today = new RunCharts().calculate(null, TODAY, TODAY, RunCharts.Period.DAY)
		        .get("active_registrants_adherent").get(0);
		
		assertEquals(Long.valueOf(0), today.count);
	}
}
