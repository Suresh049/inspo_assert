package com.inspoworks.ats.api.masters.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.Country;

@Repository
public interface CountryRepository extends  BaseRepository<Country, String> {
	
	Optional<Country> findByCountryCode(String countryCode);

	List<Country> findByCountryName(String countryName);

	List<Country> findByCountryNameAndCountryCode(String countryName, String countryCode);
	
	List<Country> findByCountryCodeIn(List<String> countryCodes);
	
	@Query(value = "SELECT MAX(CAST(SUBSTRING(id FROM 4) AS BIGINT)) FROM tbl_country", nativeQuery = true)
    Long findMaxSequence();

	@Query("SELECT c FROM Country c WHERE " +
       "c.status != 'DELETE' AND (" +
       "LOWER(c.countryCode) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(c.countryName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(c.id) LIKE LOWER(CONCAT('%', :search, '%'))) " +
       "ORDER BY COALESCE(c.modifiedOn,c.createdOn) DESC")
	Page<Country> findBySearchData(@Param("search") String search, Pageable pageable);

	@Query("SELECT c FROM Country c WHERE " +
		"c.status != 'DELETE' " +
		"ORDER BY COALESCE(c.modifiedOn,c.createdOn) DESC")
	Page<Country> findAllPages(Pageable pageable);
	Optional<Country> findByIdAndStatus(String id, String status);

List<Country> findAllByStatus(String status);

List<Country> findByStatusIgnoreCase(String status);
// List<Country> findByCountryNameAndCountryCodeAndStatusIgnoreCase(String countryName, String countryCode, String status);
List<Country> findByCountryNameIgnoreCaseAndCountryCodeIgnoreCase(String countryName, String countryCode);

}
