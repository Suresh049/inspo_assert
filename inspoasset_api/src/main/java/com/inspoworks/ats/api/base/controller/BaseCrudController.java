package com.inspoworks.ats.api.base.controller;

import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.model.Result;

public interface BaseCrudController<T, T1> extends BaseRestController{
	
	public static final String SUCCESS = Constants.SUCCESS;
	public static final String ROLE_ADMIN =Constants.ROLEADMIN;
	public static final String ROLE_USER = Constants.ROLEUSER;

	public Iterable<T> findAll();

	public T findById(T1 id);

	public Result<T> create(T t);

	public Result<T> update(T t);

	public Result<T> delete(T1 id);

}
