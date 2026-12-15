package com.inspoworks.ats.api.masters.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.State;


@Repository
public interface StateRepository extends BaseRepository<State, String> {

	Optional<State> findAllByStateCode(String stateCode);

	Optional<State> findAllByStateName(String stateName);

	// List<State> findByCountryCode(String countryCode);

	List<State> findByStateNameAndStateCodeAndCountryCode(String stateName, String stateCode, String countryCode);

	 @Query("SELECT s FROM State s WHERE s.countryCode = :countryCode")
    List<State> findByCountryCode(@Param("countryCode") String countryCode);
	boolean existsByCountryCode(String countryCode);

	// @Query("SELECT s FROM State s WHERE " +
	// 	       "LOWER(s.countryCode) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
	// 	       "LOWER(s.stateCode) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
	// 	       "LOWER(s.stateName) LIKE LOWER(CONCAT('%', :search, '%')) " +
	// 	       "ORDER BY COALESCE(s.modifiedOn, s.createdOn) DESC")
	// Page<State> findBySearchData(@Param("search") String search, Pageable pageable);
	@Query("SELECT s FROM State s WHERE s.status = 'Active' " +
       "ORDER BY CASE WHEN s.createdOn IS NULL THEN 1 ELSE 0 END ASC, " +
       "s.createdOn DESC, s.id DESC")
Page<State> findAllPages(Pageable pageable);

@Query("SELECT s FROM State s WHERE s.status = 'Active' AND (" +
       "LOWER(s.countryCode) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(s.stateCode) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(s.stateName) LIKE LOWER(CONCAT('%', :search, '%'))) " +
       "ORDER BY CASE WHEN s.createdOn IS NULL THEN 1 ELSE 0 END ASC, " +
       "s.createdOn DESC, s.id DESC")
Page<State> findBySearchData(@Param("search") String search, Pageable pageable);
	
	// @Query("SELECT s FROM State s ORDER BY COALESCE(s.modifiedOn, s.createdOn) DESC")
	// Page<State> findAllPages(Pageable pageable);

	Optional<State> findByIdAndStatus(String id, String status);

List<State> findAllByStatus(String status);
List<State> findByStateNameIgnoreCaseAndStateCodeIgnoreCaseAndCountryCodeIgnoreCase(
        String stateName, String stateCode, String countryCode);

List<State> findByStatusIgnoreCase(String status);

@Query("SELECT MAX(s.id) FROM State s")
String findMaxStateId();
}

