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

import org.openmrs.api.context.Context;

/**
 * Gives the name users see for metadata such as a form or an encounter type.
 */
public final class MetadataNames {
	
	private MetadataNames() {
	}
	
	/**
	 * Gets the name users see for metadata of a type such as Form or EncounterType. That is its ui.i18n
	 * message, as REST displays it, or its stored name when it has no message.
	 *
	 * @param type the metadata's type, such as Form or EncounterType
	 * @param uuid the metadata's uuid, or null
	 * @param name its stored name
	 * @return the message, or the stored name when there is no message or no uuid
	 */
	public static String shown(String type, String uuid, String name) {
		if (uuid == null) {
			return name;
		}
		String code = "ui.i18n." + type + ".name." + uuid;
		String shown = Context.getMessageSourceService().getMessage(code);
		return shown == null || shown.equals(code) ? name : shown;
	}
}
