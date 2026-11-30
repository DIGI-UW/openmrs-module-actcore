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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.time.YearMonth;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang3.StringUtils;
import org.junit.Before;
import org.junit.Test;
import org.openmrs.Location;
import org.openmrs.Person;
import org.openmrs.PersonName;
import org.openmrs.Privilege;
import org.openmrs.Role;
import org.openmrs.User;
import org.openmrs.api.APIAuthenticationException;
import org.openmrs.api.UserService;
import org.openmrs.api.ValidationException;
import org.openmrs.api.context.Context;
import org.openmrs.module.actcore.ActCoreConstants;
import org.openmrs.module.actcore.ActCorePrivileges;
import org.openmrs.module.actcore.ModuleTables;
import org.openmrs.module.actcore.api.ScreeningCountService;
import org.openmrs.module.actcore.model.ScreeningCount;
import org.openmrs.module.actcore.model.ScreeningCountMonth;
import org.openmrs.module.actcore.model.ScreeningCountSummary;
import org.openmrs.test.BaseModuleContextSensitiveTest;
import org.openmrs.util.PrivilegeConstants;

public class ScreeningCountsContextTest extends BaseModuleContextSensitiveTest {
	
	private static final int CLINIC_A = 1;
	
	private static final int CLINIC_B = 2;
	
	private ScreeningCountService screeningCounts;
	
	@Before
	public void createModuleTables() {
		ModuleTables.create();
		screeningCounts = Context.getService(ScreeningCountService.class);
	}
	
	/**
	 * A school row of 412 screened (96, 316, 0), 231 female, 14 positive, and the other settings as
	 * given.
	 */
	private static Map<String, Integer> september(int communityScreened) {
		Map<String, Integer> counts = new HashMap<String, Integer>();
		counts.put("school_screened", 412);
		counts.put("school_children", 96);
		counts.put("school_adolescents", 316);
		counts.put("school_adults", 0);
		counts.put("school_females", 231);
		counts.put("school_positive", 14);
		counts.put("community_screened", communityScreened);
		counts.put("community_adults", communityScreened);
		counts.put("community_females", 0);
		counts.put("community_positive", 1);
		return counts;
	}
	
	@Test
	public void save_shouldKeepTheMonthsCountsAndNotesWithAQuoteAsTyped() {
		screeningCounts.saveMonth(location(CLINIC_A), YearMonth.of(2026, 9), september(138), "Two primary schools'); --");
		
		ScreeningCountMonth month = screeningCounts.getMonth(location(CLINIC_A), YearMonth.of(2026, 9));
		
		assertTrue(month.isSaved());
		assertEquals(Integer.valueOf(412), month.getCounts().get("school_screened"));
		assertEquals(Integer.valueOf(316), month.getCounts().get("school_adolescents"));
		assertEquals(Integer.valueOf(138), month.getCounts().get("community_screened"));
		assertEquals(Integer.valueOf(0), month.getCounts().get("facility_screened"));
		assertEquals(ScreeningCount.COLUMNS.size(), month.getCounts().size());
		assertEquals("Two primary schools'); --", month.getNotes());
	}
	
	@Test
	public void save_shouldVoidTheMonthItReplacesAndKeepIt() {
		screeningCounts.saveMonth(location(CLINIC_A), YearMonth.of(2026, 9), september(138), "first");
		screeningCounts.saveMonth(location(CLINIC_A), YearMonth.of(2026, 9), september(55), null);
		
		ScreeningCountMonth month = screeningCounts.getMonth(location(CLINIC_A), YearMonth.of(2026, 9));
		
		assertEquals(Integer.valueOf(55), month.getCounts().get("community_screened"));
		assertNull(month.getNotes());
		assertEquals(1, count("voided = false"));
		assertEquals(1, count("voided = true and voided_by is not null and date_voided is not null"
		        + " and void_reason is not null and notes = 'first'"));
		assertEquals(1, screeningCounts.getSummary(null, YearMonth.of(2026, 9), YearMonth.of(2026, 9)).getMonths());
	}
	
	private static int count(String where) {
		List<List<Object>> rows = Context.getAdministrationService()
		        .executeSQL("select count(*) from " + ActCoreConstants.SCREENING_COUNT_TABLE + " where " + where, true);
		return ((Number) rows.get(0).get(0)).intValue();
	}
	
	@Test
	public void get_shouldGiveZerosForAMonthNotSaved() {
		ScreeningCountMonth month = screeningCounts.getMonth(location(CLINIC_A), YearMonth.of(2026, 8));
		
		assertFalse(month.isSaved());
		assertEquals(ScreeningCount.COLUMNS.size(), month.getCounts().size());
		assertEquals(Integer.valueOf(0), month.getCounts().get("school_screened"));
		assertNull(month.getNotes());
	}
	
	@Test
	public void save_shouldRefuseAgeGroupsThatDoNotAddUpToTheScreened() {
		Map<String, Integer> counts = september(138);
		counts.put("school_children", 95);
		
		refused(counts, "school");
	}
	
	@Test
	public void save_shouldRefuseMoreFemalesOrPositivesThanScreened() {
		Map<String, Integer> females = september(138);
		females.put("community_females", 139);
		refused(females, "community");
		
		Map<String, Integer> positive = september(138);
		positive.put("community_positive", 139);
		refused(positive, "community");
	}
	
	@Test
	public void save_shouldRefuseANegativeCountAColumnItDoesNotKnowAndAMonthToCome() {
		Map<String, Integer> negative = september(138);
		negative.put("facility_females", -1);
		refused(negative, "facility_females");
		
		Map<String, Integer> unknown = september(138);
		unknown.put("school_total", 412);
		refused(unknown, "school_total");
		
		try {
			screeningCounts.saveMonth(location(CLINIC_A),
			    YearMonth.now(ScreeningCountServiceImpl.FIRST_TO_START).plusMonths(1), september(138), null);
			fail("expected a month to come to be refused");
		}
		catch (ValidationException e) {
			assertTrue(e.getMessage(), e.getMessage().contains("has not started"));
		}
	}
	
	@Test
	public void save_shouldRefuseAgeGroupsWhoseSumOverflowsAnInt() {
		Map<String, Integer> counts = september(138);
		counts.put("facility_children", Integer.MAX_VALUE);
		counts.put("facility_adolescents", Integer.MAX_VALUE);
		counts.put("facility_adults", 2);
		
		refused(counts, "facility");
	}
	
	@Test
	public void save_shouldKeepNotesOfTheMostCharactersAndRefuseOneMore() {
		String most = StringUtils.repeat("n", ScreeningCount.NOTES_LENGTH);
		screeningCounts.saveMonth(location(CLINIC_A), YearMonth.of(2026, 8), september(138), " " + most + " ");
		assertEquals(most, screeningCounts.getMonth(location(CLINIC_A), YearMonth.of(2026, 8)).getNotes());
		
		try {
			screeningCounts.saveMonth(location(CLINIC_A), YearMonth.of(2026, 9), september(138), most + "n");
			fail("expected notes too long to be refused");
		}
		catch (ValidationException e) {
			assertTrue(e.getMessage(), e.getMessage().contains("Notes may be at most"));
		}
		assertFalse(screeningCounts.getMonth(location(CLINIC_A), YearMonth.of(2026, 9)).isSaved());
	}
	
	@Test
	public void summary_shouldSumTheClinicsAndMonthsInTheRange() {
		screeningCounts.saveMonth(location(CLINIC_A), YearMonth.of(2026, 8), september(10), null);
		screeningCounts.saveMonth(location(CLINIC_A), YearMonth.of(2026, 9), september(20), null);
		screeningCounts.saveMonth(location(CLINIC_B), YearMonth.of(2026, 9), september(30), null);
		screeningCounts.saveMonth(location(CLINIC_A), YearMonth.of(2026, 10), september(40), null);
		
		ScreeningCountSummary both = screeningCounts.getSummary(Arrays.asList(CLINIC_A, CLINIC_B), YearMonth.of(2026, 8),
		    YearMonth.of(2026, 9));
		
		assertEquals(3, both.getMonths());
		assertEquals(Long.valueOf(3 * 412 + 10 + 20 + 30), both.screened());
		assertEquals(Long.valueOf(3 * 14 + 3), both.positive());
		assertEquals(Long.valueOf(3 * 412 + 60 - 45), both.negative());
		assertEquals(Long.valueOf(60), both.getSums().get("community_screened"));
		assertEquals(Long.valueOf(3 * 96), both.total("children"));
		assertEquals(Long.valueOf(3 * 231), both.total("females"));
		
		ScreeningCountSummary every = screeningCounts.getSummary(null, YearMonth.of(2026, 1), YearMonth.of(2026, 12));
		assertEquals(4, every.getMonths());
		assertEquals(Long.valueOf(4 * 412 + 100), every.screened());
		
		ScreeningCountSummary one = screeningCounts.getSummary(Collections.singletonList(CLINIC_B), YearMonth.of(2026, 1),
		    YearMonth.of(2026, 12));
		assertEquals(1, one.getMonths());
		assertEquals(Long.valueOf(412 + 30), one.screened());
	}
	
	@Test
	public void summary_shouldCountNothingForNoClinicsRatherThanEveryClinic() {
		screeningCounts.saveMonth(location(CLINIC_A), YearMonth.of(2026, 9), september(20), null);
		
		ScreeningCountSummary none = screeningCounts.getSummary(Collections.<Integer> emptyList(), YearMonth.of(2026, 1),
		    YearMonth.of(2026, 12));
		
		assertEquals(0, none.getMonths());
		assertEquals(Long.valueOf(0), none.screened());
		assertEquals(Long.valueOf(0), none.getSums().get("school_screened"));
	}
	
	@Test
	public void getMonthAndSaveMonth_shouldRefuseASiteAdministratorAClinicNotOnTheirAccount() {
		Location theirs = location(CLINIC_A);
		Location other = location(CLINIC_B);
		screeningCounts.saveMonth(other, YearMonth.of(2026, 9), september(20), null);
		signInAsSiteAdministratorOf(theirs.getUuid());
		
		screeningCounts.saveMonth(theirs, YearMonth.of(2026, 9), september(10), null);
		assertTrue(screeningCounts.getMonth(theirs, YearMonth.of(2026, 9)).isSaved());
		notTheirs(() -> screeningCounts.getMonth(other, YearMonth.of(2026, 9)));
		notTheirs(() -> screeningCounts.saveMonth(other, YearMonth.of(2026, 9), september(30), null));
	}
	
	@Test
	public void summary_shouldSumOnlyTheClinicsOnASiteAdministratorsAccount() {
		screeningCounts.saveMonth(location(CLINIC_A), YearMonth.of(2026, 9), september(10), null);
		screeningCounts.saveMonth(location(CLINIC_B), YearMonth.of(2026, 9), september(20), null);
		signInAsSiteAdministratorOf(location(CLINIC_A).getUuid() + ",gone-clinic");
		
		YearMonth september = YearMonth.of(2026, 9);
		assertEquals(Long.valueOf(412 + 10), screeningCounts.getSummary(null, september, september).screened());
		assertEquals(Long.valueOf(412 + 10),
		    screeningCounts.getSummary(Arrays.asList(CLINIC_A, CLINIC_B), september, september).screened());
		assertEquals(0, screeningCounts.getSummary(Collections.singletonList(CLINIC_B), september, september).getMonths());
	}
	
	@Test
	public void summary_shouldSumNothingForASiteAdministratorWithoutClinics() {
		screeningCounts.saveMonth(location(CLINIC_A), YearMonth.of(2026, 9), september(10), null);
		signInAsSiteAdministratorOf("");
		
		assertEquals(0, screeningCounts.getSummary(null, YearMonth.of(2026, 9), YearMonth.of(2026, 9)).getMonths());
	}
	
	private static void notTheirs(Runnable call) {
		try {
			call.run();
			fail("expected the clinic to be refused");
		}
		catch (APIAuthenticationException e) {
			assertTrue(e.getMessage(), e.getMessage().endsWith("is not one of your clinics"));
		}
	}
	
	/** Signs in a site administrator who may read and enter the counts, with these clinics. */
	private static void signInAsSiteAdministratorOf(String clinics) {
		UserService users = Context.getUserService();
		Role role = new Role("screening site administrator");
		for (String name : new String[] { ActCorePrivileges.SCREENING_COUNTS, ActCorePrivileges.ENTER_SCREENING_COUNTS,
		        PrivilegeConstants.EDIT_USERS }) {
			Privilege privilege = users.getPrivilege(name);
			role.addPrivilege(privilege != null ? privilege : users.savePrivilege(new Privilege(name)));
		}
		users.saveRole(role);
		Person person = new Person();
		person.addName(new PersonName("Site", null, "Administrator"));
		person.setGender("F");
		User user = new User(person);
		user.setUsername("siteadministrator");
		user.addRole(role);
		user.setUserProperty(ActCoreConstants.USER_PROPERTY_CLINICS, clinics);
		users.createUser(user, "Screening123");
		Context.logout();
		Context.authenticate("siteadministrator", "Screening123");
	}
	
	private void refused(Map<String, Integer> counts, String naming) {
		try {
			screeningCounts.saveMonth(location(CLINIC_A), YearMonth.of(2026, 9), counts, null);
			fail("expected the counts to be refused");
		}
		catch (ValidationException e) {
			assertTrue(e.getMessage(), e.getMessage().contains(naming));
		}
		assertFalse(screeningCounts.getMonth(location(CLINIC_A), YearMonth.of(2026, 9)).isSaved());
	}
	
	private static Location location(int id) {
		return Context.getLocationService().getLocation(id);
	}
}
