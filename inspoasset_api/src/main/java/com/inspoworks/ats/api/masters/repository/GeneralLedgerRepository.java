package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.GeneralLedger;
import java.util.Optional;

@Repository
public interface GeneralLedgerRepository extends BaseRepository<GeneralLedger, String>{

    Optional<GeneralLedger> findByGlNameIgnoreCase(String glName);

    
    @Query(value = "SELECT MAX(CAST(SUBSTRING(gl_id FROM 4) AS BIGINT)) FROM tbl_general_ledger", nativeQuery = true)
Long findMaxSequence();


    @Query("SELECT a FROM GeneralLedger a WHERE " +
       "(a.status IS NULL OR a.status <> 'DELETE') AND " +
       "(LOWER(a.glId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(a.glName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(a.description) LIKE LOWER(CONCAT('%', :search, '%')) ) " +
       "ORDER BY COALESCE(a.modifiedOn, a.createdOn) DESC")
Page<GeneralLedger> findBySearchData(String search, Pageable pageable);

@Query("SELECT a FROM GeneralLedger a WHERE " +
       "(a.status IS NULL OR a.status <> 'DELETE') " +
       "ORDER BY COALESCE(a.modifiedOn, a.createdOn) DESC")
Page<GeneralLedger> findAllPages(Pageable pageable);


    List<GeneralLedger> findByStatusIgnoreCase(String status);


	List<GeneralLedger> findByGlNameIgnoreCaseAndStatusIgnoreCase(String trim, String status);

}
