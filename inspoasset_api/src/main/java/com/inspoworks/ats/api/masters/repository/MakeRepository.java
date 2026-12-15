package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.Make;


@Repository
public interface MakeRepository extends BaseRepository<Make, String>{

	List<Make> findByStatus(String status);

	@Query("SELECT m FROM Make m " +
		       "WHERE LOWER(TRIM(m.makeName)) = LOWER(TRIM(:makeName))")
	List<Make> findByMakeName(@Param("makeName") String makeName);

	
	@Query("SELECT m FROM Make m " +
       "WHERE m.status != 'DELETE' AND " +
       "(:search IS NULL OR TRIM(:search) = '' OR (" +
       "LOWER(TRIM(m.makeCode)) LIKE LOWER(CONCAT('%', TRIM(:search), '%')) OR " +
       "LOWER(TRIM(m.makeName)) LIKE LOWER(CONCAT('%', TRIM(:search), '%')) OR " +
       "LOWER(TRIM(m.country)) LIKE LOWER(CONCAT('%', TRIM(:search), '%')) OR " +
       "LOWER(TRIM(m.status)) LIKE LOWER(CONCAT('%', TRIM(:search), '%'))" +
       ")) " +
       "ORDER BY COALESCE(m.modifiedOn, m.createdOn) DESC")
Page<Make> search(
        @Param("search") String search,
        Pageable pageable
);
		List<Make> findByStatusIgnoreCase(String status);
		List<Make> findByMakeNameIgnoreCaseAndStatusIgnoreCase(String makeName, String status);
                @Query("SELECT MAX(m.makeCode) FROM Make m")
                String findMaxMakeCode();
}
