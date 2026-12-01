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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.List;

import liquibase.Contexts;
import org.junit.Before;
import org.junit.Test;
import org.openmrs.api.context.Context;
import org.openmrs.module.actcore.utils.TransactionsInTest;
import org.openmrs.test.BaseModuleContextSensitiveTest;
import org.openmrs.util.DatabaseUpdater;

public class DownloadLogDataChangesetContextTest extends BaseModuleContextSensitiveTest {
	
	private static final String CHANGESETS = "'actcore-2026-11-30-download-log-data',"
	        + " 'actcore-2026-11-30-download-log-creator', 'actcore-2026-11-30-download-log-creator-required'";
	
	@Before
	public void createModuleTables() {
		ModuleTables.create();
	}
	
	@Test
	public void makesEachDownloadsUserItsCreatorAndKeepsItsDateCreated() throws Exception {
		TransactionsInTest.inNewTransaction(() -> {
			createTableBeforeTheChangesets();
			sql("delete from liquibasechangelog where id in (" + CHANGESETS + ")");
		});
		
		DatabaseUpdater.executeChangelog("liquibase.xml", new Contexts(), null, getClass().getClassLoader());
		
		assertCarriedOver();
	}
	
	@Test
	public void requiresACreatorOnARerunAfterTheRenameLeftItNullableAndTheRunStopped() throws Exception {
		TransactionsInTest.inNewTransaction(() -> {
			createTableBeforeTheChangesets();
			sql("alter table actcore_download_log alter column user_id rename to creator");
			sql("alter table actcore_download_log alter column creator set null");
			sql("delete from liquibasechangelog where id in (" + CHANGESETS + ")");
		});
		
		DatabaseUpdater.executeChangelog("liquibase.xml", new Contexts(), null, getClass().getClassLoader());
		
		assertCarriedOver();
	}
	
	private static void createTableBeforeTheChangesets() {
		sql("drop table " + ActCoreConstants.DOWNLOAD_LOG_TABLE);
		sql("create table actcore_download_log (download_id int auto_increment primary key,"
		        + " user_id int not null, form_id int, detail text, date_created datetime not null,"
		        + " uuid char(38) not null, constraint actcore_download_log_user foreign key (user_id)"
		        + " references users (user_id), constraint actcore_download_log_uuid unique (uuid))");
		sql("create index actcore_download_log_date on actcore_download_log (date_created)");
		sql("insert into actcore_download_log (user_id, form_id, detail, date_created, uuid) values"
		        + " (501, 1, 'first', '2026-10-02 08:30:00', 'download-1'),"
		        + " (502, null, null, '2026-10-03 09:45:00', 'download-2')");
	}
	
	private static void assertCarriedOver() {
		List<List<Object>> rows = Context.getAdministrationService()
		        .executeSQL("select uuid, creator, form_id, cast(detail as varchar(255)), "
		                + "date_created, voided from actcore_download_log order by uuid",
		            true);
		assertEquals(2, rows.size());
		assertRow(rows.get(0), "download-1", 501, 1, "first", "2026-10-02 08:30:00.0");
		assertRow(rows.get(1), "download-2", 502, null, null, "2026-10-03 09:45:00.0");
		assertTrue(Context.getAdministrationService()
		        .executeSQL("select column_name from information_schema.columns where lower(table_name) ="
		                + " 'actcore_download_log' and lower(column_name) = 'user_id'",
		            true)
		        .isEmpty());
		try {
			TransactionsInTest.inNewTransaction(() -> sql(
			    "insert into actcore_download_log (date_created, uuid) values ('2026-10-04 10:00:00', 'download-3')"));
			fail("A download with no creator was saved");
		}
		catch (RuntimeException expected) {
			assertEquals(2,
			    Context.getAdministrationService().executeSQL("select uuid from actcore_download_log", true).size());
		}
	}
	
	private static void assertRow(List<Object> row, String uuid, int creator, Integer formId, String detail,
	        String dateCreated) {
		assertEquals(uuid, row.get(0));
		assertEquals(creator, ((Number) row.get(1)).intValue());
		assertEquals(formId, row.get(2) == null ? null : ((Number) row.get(2)).intValue());
		assertEquals(detail, row.get(3) == null ? null : row.get(3).toString());
		assertEquals(dateCreated, row.get(4).toString());
		assertEquals(Boolean.FALSE, row.get(5));
	}
	
	private static void sql(String sql) {
		Context.getAdministrationService().executeSQL(sql, false);
	}
}
