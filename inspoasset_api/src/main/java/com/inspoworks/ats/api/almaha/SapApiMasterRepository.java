package com.inspoworks.ats.api.almaha;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SapApiMasterRepository extends JpaRepository<SapApiMaster, Integer> {

    // Find by API method (GET / POST / PATCH etc.)
    List<SapApiMaster> findByApiMethod(String apiMethod);

    // Find by company database
    List<SapApiMaster> findByCompanyDb(String companyDb);

    // Find by URL (exact)
    Optional<SapApiMaster> findByApiUrl(String apiUrl);

    // Search across url, method, companyDb
    @Query("SELECT s FROM SapApiMaster s WHERE " +
           "LOWER(s.apiUrl)    LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(s.apiMethod) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(s.companyDb) LIKE LOWER(CONCAT('%', :keyword, '%'))")
    List<SapApiMaster> search(@Param("keyword") String keyword);

    @Query("SELECT s FROM SapApiMaster s WHERE s.service = :service")
	Optional<SapApiMaster> findByService(@Param("service")String string);
    
    
}
