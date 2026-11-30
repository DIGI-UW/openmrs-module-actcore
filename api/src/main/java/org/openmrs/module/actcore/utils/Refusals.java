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

import org.openmrs.api.ValidationException;
import org.springframework.validation.BindException;
import org.springframework.validation.Errors;

/**
 * The factory of the validation errors that ACT Core's services and calculations refuse a request
 * with.
 */
public final class Refusals {
	
	private Refusals() {
	}
	
	/**
	 * Creates a validation error whose message is its one global error. The REST layer answers it with
	 * 400 and that message, and reads a {@link ValidationException}'s errors without checking that it
	 * has any, so a refusal needs them.
	 *
	 * @param objectName the name of the object refused, as "runChart", which after "actcore." is the
	 *            global error's code
	 * @param message why the request is refused, which is also the global error's default message
	 * @return the validation error, to be thrown
	 */
	public static ValidationException refusal(String objectName, String message) {
		Errors errors = new BindException(new Object(), objectName);
		errors.reject("actcore." + objectName, message);
		return new ValidationException(message, errors);
	}
}
