/*
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 *
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.module.actcore.api.db.hibernate;

import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.hibernate.Query;
import org.openmrs.Form;
import org.openmrs.api.db.hibernate.DbSessionFactory;
import org.openmrs.module.actcore.api.db.DownloadLogDAO;
import org.openmrs.module.actcore.model.DownloadLogEntry;
import org.openmrs.module.actcore.model.DownloadRecord;

/** Hibernate implementation of {@link org.openmrs.module.actcore.api.db.DownloadLogDAO}. */
public class HibernateDownloadLogDAO implements DownloadLogDAO {
	
	private DbSessionFactory sessionFactory;
	
	public void setSessionFactory(DbSessionFactory sessionFactory) {
		this.sessionFactory = sessionFactory;
	}
	
	/**
	 * @see org.openmrs.module.actcore.api.db.DownloadLogDAO#saveDownloadRecord(DownloadRecord)
	 */
	@Override
	public void saveDownloadRecord(DownloadRecord record) {
		sessionFactory.getCurrentSession().save(record);
	}
	
	/**
	 * @see org.openmrs.module.actcore.api.db.DownloadLogDAO#getFormReference(Integer)
	 */
	@Override
	public Form getFormReference(Integer formId) {
		return formId == null ? null : (Form) sessionFactory.getCurrentSession().load(Form.class, formId);
	}
	
	/**
	 * @see org.openmrs.module.actcore.api.db.DownloadLogDAO#getDownloads(Integer, Date, Date)
	 */
	@Override
	public List<DownloadLogEntry> getDownloads(Integer userId, Date from, Date before) {
		StringBuilder where = new StringBuilder();
		Map<String, Object> params = new LinkedHashMap<String, Object>();
		if (userId != null) {
			where.append(" and u.userId = :user");
			params.put("user", userId);
		}
		if (from != null) {
			where.append(" and d.dateCreated >= :from");
			params.put("from", from);
		}
		if (before != null) {
			where.append(" and d.dateCreated < :to");
			params.put("to", before);
		}
		Query query = sessionFactory.getCurrentSession()
		        .createQuery("select d.uuid, d.dateCreated, u.uuid, f.uuid, f.name, d.detail from DownloadRecord d"
		                + " join d.creator u left join d.form f where 1 = 1" + where
		                + " order by d.dateCreated desc, d.downloadId desc");
		for (Map.Entry<String, Object> param : params.entrySet()) {
			query.setParameter(param.getKey(), param.getValue());
		}
		List<DownloadLogEntry> entries = new ArrayList<DownloadLogEntry>();
		for (Object row : query.list()) {
			Object[] columns = (Object[]) row;
			DownloadLogEntry entry = new DownloadLogEntry();
			entry.setUuid((String) columns[0]);
			entry.setDate((Date) columns[1]);
			entry.setUserUuid((String) columns[2]);
			entry.setFormUuid((String) columns[3]);
			entry.setFormName((String) columns[4]);
			entry.setDetail((String) columns[5]);
			entries.add(entry);
		}
		return entries;
	}
}
