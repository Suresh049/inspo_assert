package com.inspoworks.ats.api.security.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.dto.UserDto;
import com.inspoworks.ats.api.security.model.User;

@Repository
public interface UserRepository extends BaseRepository<User, String> {

	public Optional<User> email(String email);

	public User findByEmail(String email);
	
	public User findFirstByEmail(String email);

	public Optional<User> findByUserId(String userId);

	public Optional<User> findById(String userId);

	public Optional<User> findByPhoneNo(String phoneNo);

	public void deleteByUserId(String userId);

	public List<User> findByRoleId(String roleId);

	public List<User> findByStatus(String status);

	@Query("SELECT u FROM User u WHERE " +
		       "LOWER(u.firstName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
		       "LOWER(u.lastName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
		       "LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
		       "LOWER(u.userId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
		       "LOWER(u.status) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
		       "LOWER(u.roleName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
		       "LOWER(u.phoneNo) LIKE LOWER(CONCAT('%', :search, '%')) " + 
		       "ORDER BY COALESCE(u.modifiedOn, u.createdOn) DESC")
	public	Page<User> findBySearchData(@Param("search") String search, Pageable pageable);

	@Query("SELECT u FROM User u ORDER BY COALESCE(u.modifiedOn, u.createdOn) DESC")
	Page<User> findAllPages(Pageable pageable);
	boolean existsByRoleId(String roleId);


@Query("SELECT u FROM User u WHERE LOWER(u.status) = LOWER(:status) ORDER BY COALESCE(u.modifiedOn, u.createdOn) DESC")
List<User> findByStatusIgnoreCase(@Param("status") String status);
@Query("""
	    SELECT new com.inspoworks.ats.api.masters.dto.UserDto(
	        u.userId,
	        CONCAT(u.firstName, ' ', u.lastName)
	    )
	    FROM User u
	    WHERE u.roleName = 'TECHNICIAN'
	      AND u.status = 'Active'
	""")
	List<UserDto> technicianList();

@Query("""
	    SELECT new com.inspoworks.ats.api.masters.dto.UserDto(
	        u.userId,
	        CONCAT(u.firstName, ' ', u.lastName)
	    )
	    FROM User u
	    WHERE  u.status = 'Active'
	""")
public List<UserDto> userList();
}
