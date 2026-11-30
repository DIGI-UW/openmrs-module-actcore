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

/**
 * Keeps the omod off api.impl. The source scan catches an import or a qualified name; the class
 * scan also catches an api.impl type the omod reaches without naming it, such as an API method's
 * return type.
 */
public class WebLayerTest {
	
	@Test
	public void namesNothingInApiImpl() throws IOException {
		List<String> read = new ArrayList<String>();
		List<String> reaching = reaching("src/main/java", ".java", "org.openmrs.module.actcore.api.impl", read);
		
		assertTrue(read.contains("RunChartController.java"));
		assertEquals(new ArrayList<String>(), reaching);
	}
	
	@Test
	public void compilesAgainstNothingInApiImpl() throws IOException {
		List<String> read = new ArrayList<String>();
		List<String> reaching = reaching("target/classes", ".class", "org/openmrs/module/actcore/api/impl/", read);
		
		assertTrue(read.contains("RunChartController.class"));
		assertEquals(new ArrayList<String>(), reaching);
	}
	
	private static List<String> reaching(String root, String suffix, String forbidden, List<String> read)
	        throws IOException {
		List<String> reaching = new ArrayList<String>();
		try (Stream<Path> files = Files.walk(new File(root).toPath())) {
			for (Path file : files.filter(f -> f.toString().endsWith(suffix)).collect(Collectors.toList())) {
				read.add(file.getFileName().toString());
				if (new String(Files.readAllBytes(file), StandardCharsets.ISO_8859_1).contains(forbidden)) {
					reaching.add(file.getFileName().toString());
				}
			}
		}
		return reaching;
	}
}
