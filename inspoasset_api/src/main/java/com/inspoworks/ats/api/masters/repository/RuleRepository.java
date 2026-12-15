package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.Rule;


@Repository
public interface RuleRepository extends BaseRepository<Rule, String> {

	List<Rule> findByStatus(String active);
	
//   public Optional<Rule> findByRoleId(String rue);
//	
//	public Optional<Rule> findByRoleName(String roleName);
//	
//	public void deleteByRoleId(Integer roleId);
	

}
