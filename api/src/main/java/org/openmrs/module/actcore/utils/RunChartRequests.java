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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.apache.commons.lang3.StringUtils;
import org.openmrs.api.ValidationException;
import org.openmrs.module.actcore.api.RunChartService;
import org.openmrs.module.actcore.model.RunChartPeriod;
import org.openmrs.module.actcore.model.RunChartPoint;

/**
 * Helpers for a request for run charts: they read the period the request names and give the median
 * of the points that {@link RunChartService} calculates.
 */
public final class RunChartRequests {
	
	private RunChartRequests() {
	}
	
	/**
	 * Gets the period a request names, which is a week when it names none.
	 *
	 * @param name day, week or month, ignoring case, or blank
	 * @return the period; WEEK for a blank name
	 * @throws ValidationException when the name is none of them
	 */
	public static RunChartPeriod period(String name) {
		if (StringUtils.isBlank(name)) {
			return RunChartPeriod.WEEK;
		}
		for (RunChartPeriod period : RunChartPeriod.values()) {
			if (period.name().equalsIgnoreCase(name.trim())) {
				return period;
			}
		}
		throw Refusals.refusal("runChart", "points must be day, week or month");
	}
	
	/**
	 * Gets the median of the points' values: the middle value, or the mean of the middle two when there
	 * is an even number of them. Points without a value are ignored.
	 *
	 * @param points the points
	 * @return the median, or null when no point has a value
	 */
	public static Double median(List<RunChartPoint> points) {
		List<Double> values = new ArrayList<Double>();
		for (RunChartPoint point : points) {
			if (point.getValue() != null) {
				values.add(point.getValue());
			}
		}
		if (values.isEmpty()) {
			return null;
		}
		Collections.sort(values);
		int middle = values.size() / 2;
		return values.size() % 2 == 1 ? values.get(middle) : (values.get(middle - 1) + values.get(middle)) / 2;
	}
}
