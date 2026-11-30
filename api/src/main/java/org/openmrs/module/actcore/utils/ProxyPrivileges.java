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

import java.util.function.Supplier;

import org.openmrs.api.context.Context;

/**
 * Runs a lookup with a privilege the user may not hold, for reads of configuration such as a clinic
 * or a form that any user may make.
 */
public final class ProxyPrivileges {
	
	private ProxyPrivileges() {
	}
	
	/**
	 * Runs a lookup while holding a proxy privilege, which is removed again once the lookup returns or
	 * throws.
	 *
	 * @param privilege the privilege to hold during the lookup
	 * @param lookup the lookup
	 * @return what the lookup returns
	 */
	public static <T> T proxied(String privilege, Supplier<T> lookup) {
		Context.addProxyPrivilege(privilege);
		try {
			return lookup.get();
		}
		finally {
			Context.removeProxyPrivilege(privilege);
		}
	}
}
