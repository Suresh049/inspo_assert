package com.inspoworks.ats.api.security.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.security.model.RoleServices;


@Repository
public interface RoleServiceRepository extends  BaseRepository<RoleServices, Integer> {
	
	public Optional<List<RoleServices>> findByRoleId(Integer roleId);
}
