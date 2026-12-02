/*
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 *
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.module.actcore.web;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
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
import org.openmrs.module.actcore.api.impl.AuditTables;
import org.openmrs.module.webservices.rest.SimpleObject;
import org.openmrs.module.webservices.rest.web.Hyperlink;
import org.openmrs.module.webservices.rest.web.response.IllegalRequestException;
import org.openmrs.module.webservices.rest.web.response.ObjectNotFoundException;
import org.openmrs.web.test.BaseModuleWebContextSensitiveTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/** The endpoints' privileges and shapes; the grouping and folding are the api tests'. */
public class LogsControllerTest extends BaseModuleWebContextSensitiveTest {
	
	private static final String SESSION_ID = "0123456789ABCDEF0123456789ABCDEF";
	
	@Autowired
	private ActivityController activity;
	
	@Autowired
	private ReadsController reads;
	
	@Before
	public void setUp() {
		AuditTables.create();
		sql("insert into revision_entity (id, timestamp, changedBy, changedOn) values (10, 0, 1, '2026-10-21 10:52:14')");
		sql("insert into encounter_AUD (encounter_id, REV, REVTYPE, uuid, voided, encounter_datetime, form_id, patient_id)"
		        + " values (3, 10, 0, 'enc', false, '2026-10-21 10:52:00', 1, 7)");
		sql("insert into read_audit_log (id, entity_name, read_success, username, user_uuid, event_time, session_id, uuid)"
		        + " values (1, 'Patient', true, 'admin', 'admin-uuid', '" + Timestamp.valueOf(LocalDate.now().atTime(7, 41))
		        + "', '" + SESSION_ID + "', '" + UUID.randomUUID() + "')");
	}
	
	@After
	public void tearDown() {
		RequestContextHolder.resetRequestAttributes();
	}
	
	@Test
	public void refusesTheActivityToAUserWithoutViewAuditLogs() {
		signInAs("reader", ActCoreConstants.AUDITLOGWEB_VIEW_READ_AUDIT_LOGS);
		for (Runnable call : new Runnable[] { () -> activity.getActivity(null, null, null, null, null, null, null, null),
		        () -> activity.getDetails(10) }) {
			try {
				call.run();
				fail("expected the activity to be refused");
			}
			catch (APIAuthenticationException e) {
				assertTrue(e.getMessage().contains(ActCoreConstants.AUDITLOGWEB_VIEW_AUDIT_LOGS));
			}
		}
	}
	
	@Test
	public void listsTheActivityWithItsCountForAUserWithViewAuditLogs() {
		signInAs("auditor", ActCoreConstants.AUDITLOGWEB_VIEW_AUDIT_LOGS);
		
		SimpleObject page = activity.getActivity(null, null, null, null, null, null, null, null);
		
		assertEquals(Integer.valueOf(1), page.get("totalCount"));
		assertEquals(java.time.LocalDate.now().minusMonths(12).toString(), page.get("from"));
		assertNull(page.get("to"));
		assertEquals(Integer.valueOf(1),
		    activity.getActivity(null, null, null, null, null, null, null, 0).get("totalCount"));
		assertEquals(Integer.valueOf(0),
		    activity.getActivity(null, null, "2026-10-20", null, null, null, null, null).get("totalCount"));
		SimpleObject entry = (SimpleObject) ((List<?>) page.get("results")).get(0);
		assertEquals(Integer.valueOf(10), entry.get("revisionId"));
		assertEquals("saved", entry.get("kind"));
		assertEquals("admin", ((SimpleObject) entry.get("user")).get("username"));
		assertEquals("6TS-4", ((SimpleObject) entry.get("target")).get("actId"));
		assertNull(entry.get("ip"));
		
		SimpleObject details = activity.getDetails(10);
		assertEquals(Integer.valueOf(10), details.get("revisionId"));
		assertTrue(((List<?>) details.get("fields")).isEmpty());
	}
	
	@Test
	public void refusesABadKindDateOrUnknownRevision() {
		signInAs("auditor", ActCoreConstants.AUDITLOGWEB_VIEW_AUDIT_LOGS);
		try {
			activity.getActivity(null, null, null, "deleted", null, null, null, null);
			fail("expected the kind to be refused");
		}
		catch (IllegalRequestException expected) {}
		try {
			activity.getActivity(null, "2026-10-22", "2026-10-21", null, null, null, null, null);
			fail("expected the dates to be refused");
		}
		catch (IllegalRequestException expected) {}
		try {
			activity.getDetails(999);
			fail("expected the revision to be unknown");
		}
		catch (ObjectNotFoundException expected) {}
	}
	
	@Test
	public void refusesTheReadsToAUserWithoutViewReadAuditLogs() {
		signInAs("auditor", ActCoreConstants.AUDITLOGWEB_VIEW_AUDIT_LOGS);
		try {
			reads.getReads(null, null, null, null, null, null);
			fail("expected the reads to be refused");
		}
		catch (APIAuthenticationException e) {
			assertTrue(e.getMessage().contains(ActCoreConstants.AUDITLOGWEB_VIEW_READ_AUDIT_LOGS));
		}
	}
	
	@Test
	public void listsTheReadsWithTheirCountForAUserWithViewReadAuditLogs() {
		signInAs("reader", ActCoreConstants.AUDITLOGWEB_VIEW_READ_AUDIT_LOGS);
		
		SimpleObject page = reads.getReads(null, null, null, null, null, null);
		
		assertEquals(Integer.valueOf(1), page.get("totalCount"));
		assertEquals(LocalDate.now().minusDays(30).toString(), page.get("from"));
		SimpleObject row = (SimpleObject) ((List<?>) page.get("results")).get(0);
		assertEquals(Integer.valueOf(1), row.get("count"));
		assertEquals("admin", ((SimpleObject) row.get("user")).get("username"));
		assertNull(row.get("patient"));
		assertEquals("no patient found", ((SimpleObject) ((List<?>) row.get("reads")).get(0)).get("description"));
		assertEquals("CD6C1F7D", row.get("sessionId"));
		assertFalse(page.toString().contains(SESSION_ID));
	}
	
	@Test
	public void refusesAKindFilterOverTooManyChangesAsABadRequest() {
		sql("insert into revision_entity (id, timestamp, changedBy, changedOn) select 1000 + x, 0, 1, '"
		        + Timestamp.valueOf(LocalDate.now().atStartOfDay()) + "' from system_range(1, 10001)");
		sql("insert into visit_AUD (visit_id, REV, REVTYPE, patient_id) select 1, 1000 + x, 0, 7 from system_range(1, 10001)");
		signInAs("auditor", ActCoreConstants.AUDITLOGWEB_VIEW_AUDIT_LOGS);
		
		try {
			activity.getActivity(null, null, null, "other", null, null, null, null);
			fail("expected the kind filter to be refused");
		}
		catch (ValidationException e) {
			assertTrue(e.getMessage(), e.getMessage().startsWith("More than 10000 changes"));
		}
	}
	
	@Test
	public void readsAKindFilterWithoutAStartDateOverTheLastThirtyDays() {
		sql("insert into revision_entity (id, timestamp, changedBy, changedOn) select 1000 + x, 0, 1, '"
		        + Timestamp.valueOf(LocalDate.now().minusDays(40).atStartOfDay()) + "' from system_range(1, 10001)");
		sql("insert into visit_AUD (visit_id, REV, REVTYPE, patient_id) select 1, 1000 + x, 0, 7 from system_range(1, 10001)");
		signInAs("auditor", ActCoreConstants.AUDITLOGWEB_VIEW_AUDIT_LOGS);
		
		SimpleObject page = activity.getActivity(null, null, null, "other", null, null, null, null);
		
		assertEquals(LocalDate.now().minusDays(30).toString(), page.get("from"));
		assertEquals(Integer.valueOf(0), page.get("totalCount"));
		assertEquals(LocalDate.now().minusMonths(12).toString(),
		    activity.getActivity(null, null, null, null, null, null, null, null).get("from"));
	}
	
	@Test
	public void answersMoreReadsThanOneQueryPageFetches() {
		sql("insert into read_audit_log (entity_name, read_success, username, user_uuid, event_time, uuid)"
		        + " select 'Patient', true, 'bulk', 'bulk-uuid', '" + Timestamp.valueOf(LocalDate.now().atStartOfDay())
		        + "', random_uuid() from system_range(1, 50001)");
		signInAs("reader", ActCoreConstants.AUDITLOGWEB_VIEW_READ_AUDIT_LOGS);
		
		SimpleObject page = reads.getReads("bulk", null, null, null, null, null);
		
		assertEquals(Integer.valueOf(1), page.get("totalCount"));
		assertEquals(Integer.valueOf(50001), ((SimpleObject) ((List<?>) page.get("results")).get(0)).get("count"));
	}
	
	@Test
	public void linksEachPageOfTheActivityToTheNextUntilTheLastAsTheRestModuleDoes() {
		revisions(11, 12);
		signInAs("auditor", ActCoreConstants.AUDITLOGWEB_VIEW_AUDIT_LOGS);
		
		SimpleObject first = activityPage(0);
		SimpleObject second = activityPage(1);
		SimpleObject last = activityPage(2);
		
		assertEquals(Integer.valueOf(3), first.get("totalCount"));
		assertEquals("http://localhost/openmrs/ws/rest/v1/actcore/activity?username=admin&limit=1&startIndex=1",
		    next(first));
		assertEquals("http://localhost/openmrs/ws/rest/v1/actcore/activity?username=admin&limit=1&startIndex=2",
		    next(second));
		assertNull(last.get("links"));
	}
	
	@Test
	public void givesNoLinksOutsideARequest() {
		revisions(11, 12);
		signInAs("auditor", ActCoreConstants.AUDITLOGWEB_VIEW_AUDIT_LOGS);
		
		SimpleObject page = activity.getActivity("admin", null, null, null, null, null, 0, 1);
		
		assertEquals(Integer.valueOf(3), page.get("totalCount"));
		assertNull(page.get("links"));
	}
	
	@Test
	public void linksAPageCutToTheLogCapToTheRowAfterItsLastEvenAboveTheRestModulesAbsoluteLimit() {
		revisions(11, 110);
		Context.getAdministrationService().setGlobalProperty("webservices.rest.maxResultsAbsolute", "50");
		signInAs("auditor", ActCoreConstants.AUDITLOGWEB_VIEW_AUDIT_LOGS);
		request("/openmrs/ws/rest/v1/actcore/activity", "limit=500");
		
		SimpleObject page = activity.getActivity(null, null, null, null, null, null, 0, 500);
		
		assertEquals(Integer.valueOf(101), page.get("totalCount"));
		assertEquals(ActCoreConstants.LOG_MAX_LIMIT, ((List<?>) page.get("results")).size());
		assertEquals("http://localhost/openmrs/ws/rest/v1/actcore/activity?limit=500&startIndex=100", next(page));
	}
	
	@Test
	public void linksAPageAskedToStartBelowZeroToTheRowAfterItsLast() {
		revisions(11, 12);
		signInAs("auditor", ActCoreConstants.AUDITLOGWEB_VIEW_AUDIT_LOGS);
		request("/openmrs/ws/rest/v1/actcore/activity", "limit=1&startIndex=-5");
		
		SimpleObject page = activity.getActivity(null, null, null, null, null, null, -5, 1);
		
		assertEquals(1, ((List<?>) page.get("results")).size());
		assertEquals("http://localhost/openmrs/ws/rest/v1/actcore/activity?limit=1&startIndex=1", next(page));
	}
	
	@Test
	public void linksAPageOfTheReadsCutToTheLogCapToTheRowAfterItsLast() {
		for (int id = 2; id <= 101; id++) {
			sql("insert into read_audit_log (id, entity_name, read_success, username, user_uuid, event_time, session_id,"
			        + " uuid) values (" + id + ", 'Patient', true, 'user" + id + "', 'user" + id + "-uuid', '"
			        + Timestamp.valueOf(LocalDate.now().atTime(7, 41)) + "', '" + SESSION_ID + "', '" + UUID.randomUUID()
			        + "')");
		}
		signInAs("reader", ActCoreConstants.AUDITLOGWEB_VIEW_READ_AUDIT_LOGS);
		request("/openmrs/ws/rest/v1/actcore/reads", "limit=500");
		
		SimpleObject page = reads.getReads(null, null, null, null, 0, 500);
		
		assertEquals(Integer.valueOf(101), page.get("totalCount"));
		assertEquals(ActCoreConstants.LOG_MAX_LIMIT, ((List<?>) page.get("results")).size());
		assertEquals("http://localhost/openmrs/ws/rest/v1/actcore/reads?limit=500&startIndex=100", next(page));
	}
	
	@Test
	public void linksAPageOfTheReadsToTheNext() {
		sql("insert into read_audit_log (id, entity_name, read_success, username, user_uuid, event_time, session_id, uuid)"
		        + " values (2, 'Patient', true, 'other', 'other-uuid', '" + Timestamp.valueOf(LocalDate.now().atTime(8, 0))
		        + "', '" + SESSION_ID + "', '" + UUID.randomUUID() + "')");
		signInAs("reader", ActCoreConstants.AUDITLOGWEB_VIEW_READ_AUDIT_LOGS);
		request("/openmrs/ws/rest/v1/actcore/reads", "limit=1");
		
		SimpleObject page = reads.getReads(null, null, null, null, 0, 1);
		
		assertEquals(Integer.valueOf(2), page.get("totalCount"));
		assertEquals("http://localhost/openmrs/ws/rest/v1/actcore/reads?limit=1&startIndex=1", next(page));
	}
	
	/** Adds an encounter's creation at each revision from the first to the last given. */
	private static void revisions(int first, int last) {
		for (int rev = first; rev <= last; rev++) {
			sql("insert into revision_entity (id, timestamp, changedBy, changedOn) values (" + rev
			        + ", 0, 1, '2026-10-21 10:52:14')");
			sql("insert into encounter_AUD (encounter_id, REV, REVTYPE, uuid, voided, encounter_datetime, form_id,"
			        + " patient_id) values (" + rev + ", " + rev + ", 0, 'enc" + rev
			        + "', false, '2026-10-21 10:52:00', 1, 7)");
		}
	}
	
	private SimpleObject activityPage(int startIndex) {
		request("/openmrs/ws/rest/v1/actcore/activity", "username=admin&limit=1&startIndex=" + startIndex);
		return activity.getActivity("admin", null, null, null, null, null, startIndex, 1);
	}
	
	private static void request(String uri, String query) {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", uri);
		request.setQueryString(query);
		for (String pair : query.split("&")) {
			String[] parts = pair.split("=", 2);
			request.addParameter(parts[0], parts[1]);
		}
		RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
	}
	
	private static String next(SimpleObject page) {
		List<?> links = (List<?>) page.get("links");
		assertEquals(1, links.size());
		Hyperlink link = (Hyperlink) links.get(0);
		assertEquals("next", link.getRel());
		return link.getUri();
	}
	
	private static void sql(String statement) {
		Context.getAdministrationService().executeSQL(statement, false);
	}
	
	private static void signInAs(String username, String... privileges) {
		UserService users = Context.getUserService();
		Context.authenticate("admin", "test");
		Role role = new Role("log reader " + UUID.randomUUID());
		for (String name : privileges) {
			Privilege privilege = users.getPrivilege(name);
			role.addPrivilege(privilege != null ? privilege : users.savePrivilege(new Privilege(name)));
		}
		users.saveRole(role);
		Person person = new Person();
		person.addName(new PersonName("Log", null, "Reader"));
		person.setGender("F");
		User user = new User(person);
		user.setUsername(username);
		user.addRole(role);
		users.createUser(user, "Reader123");
		Context.logout();
		Context.authenticate(username, "Reader123");
	}
}
