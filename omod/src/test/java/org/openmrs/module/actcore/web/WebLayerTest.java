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
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.Test;

public class WebLayerTest {
	
	@Test
	public void namesNothingInApiImpl() throws IOException {
		List<String> read = new ArrayList<String>();
		List<String> reaching = new ArrayList<String>();
		try (Stream<Path> files = Files.walk(new File("src/main/java").toPath())) {
			for (Path file : files.filter(f -> f.toString().endsWith(".java")).collect(Collectors.toList())) {
				read.add(file.getFileName().toString());
				if (new String(Files.readAllBytes(file), StandardCharsets.UTF_8)
				        .contains("org.openmrs.module.actcore.api.impl")) {
					reaching.add(file.getFileName().toString());
				}
			}
		}
		
		assertTrue(read.contains("RunChartController.java"));
		assertEquals(new ArrayList<String>(), reaching);
	}
}
