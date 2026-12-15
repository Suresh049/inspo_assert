package com.inspoworks.ats.api.security.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.security.model.Role;

import java.util.List;



@Repository
public interface RoleRepository extends BaseRepository<Role, String> {
	
    public Optional<Role> findByRoleId(String roleId);
	
	public Optional<Role> findByRoleName(String roleName);
	
	public void deleteByRoleId(String roleId);

	// @Query("SELECT a FROM Role a WHERE " +
	// 	       "LOWER(a.roleId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
	// 	       "LOWER(a.roleName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
	// 	       "LOWER(a.description) LIKE LOWER(CONCAT('%', :search, '%')) " +
	// 	       "ORDER BY COALESCE(a.modifiedOn, a.createdOn) DESC")
	// public Page<Role> findBySearchData(String search, Pageable pageable);

	// @Query("SELECT a FROM Role a ORDER BY COALESCE(a.modifiedOn, a.createdOn) DESC")
	// public Page<Role> findAllPages(Pageable pageable);
	@Query("SELECT a FROM Role a " +
       "ORDER BY CASE WHEN a.createdOn IS NULL THEN 1 ELSE 0 END ASC, " +
       "a.createdOn DESC, a.roleId DESC")
public Page<Role> findAllPages(Pageable pageable);

@Query("SELECT a FROM Role a WHERE " +
       "LOWER(a.roleId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(a.roleName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(a.description) LIKE LOWER(CONCAT('%', :search, '%')) " +
       "ORDER BY CASE WHEN a.createdOn IS NULL THEN 1 ELSE 0 END ASC, " +
       "a.createdOn DESC, a.roleId DESC")
public Page<Role> findBySearchData(String search, Pageable pageable);

@Query("SELECT a FROM Role a " +
       "ORDER BY CASE WHEN a.createdOn IS NULL THEN 1 ELSE 0 END ASC, " +
       "a.createdOn DESC, a.roleId DESC")
List<Role> findAllRolesSorted();

//	public List<Role> findByScreens();
}
