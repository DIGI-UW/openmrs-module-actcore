/*
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 *
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.module.actcore.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.Test;
import org.openmrs.api.ValidationException;
import org.openmrs.module.actcore.model.RunChartPeriod;
import org.openmrs.module.actcore.model.RunChartPoint;

public class RunChartRequestsTest {
	
	@Test
	public void median_shouldBeTheMiddleValueOrTheMeanOfTheMiddleTwoAndSkipDaysWithNoValue() {
		assertEquals(Double.valueOf(21), RunChartRequests.median(points(19, 21, 23)));
		assertEquals(Double.valueOf(22), RunChartRequests.median(points(19, 21, 23, 26)));
		assertEquals(Double.valueOf(21), RunChartRequests.median(points(19, null, 21, null, 23)));
		assertNull(RunChartRequests.median(points((Integer) null)));
		assertNull(RunChartRequests.median(points()));
	}
	
	private static List<RunChartPoint> points(Integer... values) {
		List<RunChartPoint> points = new ArrayList<RunChartPoint>();
		LocalDate day = LocalDate.of(2026, 10, 1);
		for (Integer value : values) {
			points.add(new RunChartPoint(day, value == null ? null : value.doubleValue()));
			day = day.plusDays(1);
		}
		return points;
	}
	
	@Test
	public void period_shouldBeNamedByTheRequestAndRefuseAnythingElse() {
		assertEquals(RunChartPeriod.WEEK, RunChartRequests.period(null));
		assertEquals(RunChartPeriod.DAY, RunChartRequests.period("day"));
		assertEquals(RunChartPeriod.MONTH, RunChartRequests.period("month"));
		try {
			RunChartRequests.period("year");
			fail("expected the period to be refused");
		}
		catch (ValidationException e) {
			assertTrue(e.getMessage().contains("day, week or month"));
			assertEquals("actcore.runChart", e.getErrors().getGlobalError().getCode());
		}
	}
}
