package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.SourceFund;

@Repository
public interface SourceFundRepository extends BaseRepository<SourceFund, String>  {


	List<SourceFund> findByFundName(String fundName);

	@Query("SELECT a FROM SourceFund a WHERE (a.status IS NULL OR a.status != 'DELETE') " +
       "ORDER BY COALESCE(a.modifiedOn, a.createdOn) DESC")
Page<SourceFund> findAllPages(Pageable pageable);

@Query("SELECT a FROM SourceFund a WHERE " +
       "(a.status IS NULL OR a.status != 'DELETE') AND (" +
       "LOWER(a.fundId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(a.fundName) LIKE LOWER(CONCAT('%', :search, '%')))" +
       " ORDER BY COALESCE(a.modifiedOn, a.createdOn) DESC")
Page<SourceFund> findBySearchData(@Param("search") String search, Pageable pageable);


List<SourceFund> findByFundNameIgnoreCaseAndStatusNot(String fundName, String status);
	
	boolean existsByFundNameIgnoreCaseAndOwner(String fundName, String owner);

    List<SourceFund> findByStatusIgnoreCase(String status);

    List<SourceFund> findByStatus(String status);
	

}
