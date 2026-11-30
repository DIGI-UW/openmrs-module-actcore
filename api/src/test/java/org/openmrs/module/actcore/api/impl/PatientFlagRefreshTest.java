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
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;

import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.openmrs.Cohort;
import org.openmrs.api.APIException;
import org.openmrs.module.patientflags.Flag;
import org.openmrs.module.patientflags.PatientFlag;
import org.openmrs.module.patientflags.api.FlagService;

public class PatientFlagRefreshTest {
	
	private FlagService flagService;
	
	private Flag flag;
	
	private Set<Integer> alreadyFlagged;
	
	private PatientFlagRefresh task;
	
	private List<Integer> deleted;
	
	@Before
	public void setUp() {
		flagService = mock(FlagService.class);
		// Its message as given, as Flag.evalMessage would ask for an OpenMRS context.
		flag = new Flag() {
			
			@Override
			public String evalMessage(Integer patientId) {
				return getMessage();
			}
		};
		flag.setFlagId(1);
		flag.setName("overdue");
		flag.setMessage("overdue");
		flag.setEnabled(Boolean.TRUE);
		alreadyFlagged = new LinkedHashSet<Integer>();
		deleted = new ArrayList<Integer>();
		
		task = new PatientFlagRefresh() {
			
			@Override
			Map<Integer, String> alreadyFlagged(Flag flag) {
				Map<Integer, String> messages = new LinkedHashMap<Integer, String>();
				for (Integer patientId : alreadyFlagged) {
					messages.put(patientId, flag.getMessage());
				}
				return messages;
			}
			
			@Override
			void trackRaised(Flag flag, Set<Integer> matching) {
			}
			
			@Override
			void inPatientTransaction(int patientId, Runnable work) {
				work.run();
			}
			
			@Override
			void deleteFlagRows(Flag flag, int patientId) {
				deleted.add(patientId);
			}
		};
	}
	
	private void matches(Integer... patientIds) {
		Cohort cohort = new Cohort();
		for (Integer patientId : patientIds) {
			cohort.addMembership(new org.openmrs.CohortMembership(patientId));
		}
		when(flagService.getFlaggedPatients(eq(flag), any(Map.class))).thenReturn(cohort);
	}
	
	@Test
	public void raisesAFlagForAPatientThatHasStartedMatching() {
		matches(7);
		
		task.reconcile(flagService, flag);
		
		assertEquals(1, task.raised);
		assertEquals(0, task.cleared);
		ArgumentCaptor<PatientFlag> saved = ArgumentCaptor.forClass(PatientFlag.class);
		verify(flagService).savePatientFlag(saved.capture());
		assertEquals(Integer.valueOf(7), saved.getValue().getPatient().getPatientId());
	}
	
	@Test
	public void clearsAFlagForAPatientThatHasStoppedMatching() {
		alreadyFlagged.addAll(Arrays.asList(7));
		matches();
		
		task.reconcile(flagService, flag);
		
		assertEquals(0, task.raised);
		assertEquals(1, task.cleared);
		assertEquals(Arrays.asList(7), deleted);
	}
	
	/**
	 * Rewriting a row that did not change would reset its date_created.
	 */
	@Test
	public void leavesAPatientThatStillMatchesUntouched() {
		alreadyFlagged.addAll(Arrays.asList(7));
		matches(7);
		
		task.reconcile(flagService, flag);
		
		assertEquals(0, task.raised);
		assertEquals(0, task.cleared);
		verify(flagService, never()).savePatientFlag(any(PatientFlag.class));
		assertEquals(Collections.emptyList(), deleted);
	}
	
	@Test
	public void addsAndRemovesInTheSamePassWithoutDisturbingTheRest() {
		alreadyFlagged.addAll(Arrays.asList(7, 8));
		matches(8, 9);
		
		task.reconcile(flagService, flag);
		
		assertEquals(1, task.raised);
		assertEquals(1, task.cleared);
		verify(flagService, times(1)).savePatientFlag(any(PatientFlag.class));
		assertEquals(Arrays.asList(7), deleted);
	}
	
	@Test
	public void treatsAnEmptyResultAsNobodyMatching() {
		alreadyFlagged.addAll(new HashSet<Integer>(Arrays.asList(7)));
		when(flagService.getFlaggedPatients(eq(flag), any(Map.class))).thenReturn(null);
		
		task.reconcile(flagService, flag);
		
		assertEquals(0, task.raised);
		assertEquals(1, task.cleared);
	}
	
	@Test(timeout = 10000)
	public void runIfIdle_shouldStopAndLetTheNextRunStartWhenAPatientsRefreshHoldsTheRowsPastTheWait()
	        throws InterruptedException {
		CountDownLatch holding = new CountDownLatch(1);
		CountDownLatch release = new CountDownLatch(1);
		Thread patient = new Thread(() -> {
			PatientFlagRefresh.ROWS.readLock().lock();
			try {
				holding.countDown();
				release.await();
			}
			catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			}
			finally {
				PatientFlagRefresh.ROWS.readLock().unlock();
			}
		});
		patient.start();
		holding.await();
		try {
			new PatientFlagRefresh() {
				
				@Override
				long rowsWaitMillis() {
					return 100;
				}
			}.runIfIdle();
			fail("The refresh ran while a patient's refresh held the rows");
		}
		catch (APIException e) {
			assertTrue(e.getMessage(), e.getMessage().startsWith("The patient flag refresh did not run"));
			assertFalse(PatientFlagRefresh.isRunning());
		}
		finally {
			release.countDown();
			patient.join();
		}
	}
	
	@Test(timeout = 10000)
	public void refreshPatient_shouldLetGoOfTheRowsWhenTheThreadHasNoUserContext() throws InterruptedException {
		Throwable[] thrown = new Throwable[1];
		Thread noUserContext = new Thread(() -> {
			try {
				PatientFlagRefresh.refreshPatient(7, Runnable::run);
			}
			catch (Throwable e) {
				thrown[0] = e;
			}
		});
		noUserContext.start();
		noUserContext.join();
		
		assertTrue(String.valueOf(thrown[0]), thrown[0] instanceof APIException);
		assertTrue("The patient's refresh kept the rows", PatientFlagRefresh.ROWS.writeLock().tryLock());
		PatientFlagRefresh.ROWS.writeLock().unlock();
	}
	
	@Test
	public void rowsWaitMillis_shouldBeAMinute() {
		assertEquals(60000, new PatientFlagRefresh().rowsWaitMillis());
	}
}
