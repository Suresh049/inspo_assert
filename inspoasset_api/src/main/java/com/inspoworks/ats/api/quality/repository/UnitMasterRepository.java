package com.inspoworks.ats.api.quality.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.quality.UnitMaster;

@Repository
public interface UnitMasterRepository extends JpaRepository<UnitMaster, Integer> {
 
    boolean existsByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCaseAndIdNot(String code, Integer id);
    Optional<UnitMaster> findByCodeIgnoreCase(String code);
 
    @Query("""
        SELECT u FROM UnitMaster u
        WHERE
          (:search = '' OR LOWER(u.code) LIKE LOWER(CONCAT('%',:search,'%')))
        ORDER BY u.code ASC
        """)
    Page<UnitMaster> findAllFiltered(
            @Param("search") String search,
            Pageable pageable);
 
   
}
 