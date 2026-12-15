package com.inspoworks.ats.api.masters.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.City;

@Repository
public interface CityRepository extends  BaseRepository<City, String> {
	

	List<City> findAllByStateCode( String stateCode);
	

	Optional<City> findAllByCountryCode(String countryCode);
	
	Optional<City> findAllByCityCode(String cityCode);
	
	Optional<City> findAllByCityName(String cityName);
	
	
	@Query("select rs from City rs where rs.countryCode =:countryCode and rs.stateCode =:stateCode ")
	Optional<City> findAllByCode(@Param(Constants.COUNTRYCODE) String countryCode,@Param(Constants.STATECODE) String stateCode);


	List<City> findByCountryCodeAndStateCodeAndCityCodeAndCityName(String countryCode, String stateCode,
			String cityCode, String cityName);
 

	boolean existsByStateCode(String stateCode);
	 List<City> findByStateCode(String stateCode);

	@Query("SELECT c FROM City c WHERE " +
       "c.status != 'DELETE' AND (" +
       "LOWER(c.countryCode) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(c.stateCode) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(c.cityCode) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(c.cityName) LIKE LOWER(CONCAT('%', :search, '%'))) " +
       "ORDER BY COALESCE(c.modifiedOn, c.createdOn) DESC")
Page<City> findBySearchData(String search, Pageable pageable);

@Query("SELECT c FROM City c WHERE " +
       "c.status != 'DELETE' " +
       "ORDER BY COALESCE(c.modifiedOn, c.createdOn) DESC")
Page<City> findAllPages(Pageable pageable);
Optional<City> findByIdAndStatus(String id, String status);

List<City> findAllByStatus(String status);

		@Query(value = "SELECT COALESCE(MAX(CAST(SUBSTRING(id, 4) AS BIGINT)), 0) FROM tbl_city WHERE id LIKE 'CTY%'", nativeQuery = true)
		Long findMaxSequence();

		List<City> findByCountryCodeIgnoreCaseAndStateCodeIgnoreCaseAndCityCodeIgnoreCaseAndCityNameIgnoreCase(
        String countryCode, String stateCode, String cityCode, String cityName);


		List<City> findByStatusIgnoreCase(String status);
}
