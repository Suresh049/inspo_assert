package com.inspoworks.ats.api.masters.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.VendorService;
import java.util.List;

@Repository
public interface VendorServiceRepository extends BaseRepository<VendorService, String> {

    @Query("SELECT COUNT(v) > 0 FROM VendorService v WHERE v.serviceName = :serviceTypeId OR v.serviceName = :serviceType")
    boolean existsByServiceName(@Param("serviceTypeId") String serviceTypeId,
            @Param("serviceType") String serviceType);

    boolean existsByServiceName(String serviceName);

    @Query("SELECT vs FROM VendorService vs WHERE " +
 	       "LOWER(vs.serviceId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
 	       "LOWER(vs.serviceName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
 	       "LOWER(vs.glAccount) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
 	       "LOWER(vs.description) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
 	       "LOWER(vs.status) LIKE LOWER(CONCAT('%', :search, '%')) " + 
 	       "ORDER BY COALESCE(vs.modifiedOn, vs.createdOn) DESC")
	Page<VendorService> findBySearchData(String search, Pageable pageable);

    @Query("SELECT vs FROM VendorService vs ORDER BY COALESCE(vs.modifiedOn, vs.createdOn) DESC")
	Page<VendorService> findAllPages(Pageable pageable);
    boolean existsByGlAccount(String glId);
   List<VendorService> findByAssetId(String assetId);
	
    @Query("SELECT a FROM VendorService a WHERE a.assetId = :assetId " +
           "ORDER BY CASE WHEN a.createdOn IS NULL THEN 1 ELSE 0 END ASC, " +
           "a.createdOn DESC, a.serviceId DESC")
    Page<VendorService> findByAssetIdPages(@Param("assetId") String assetId, Pageable pageable);

    @Query("SELECT a FROM VendorService a WHERE a.assetId = :assetId AND (" +
           "LOWER(a.serviceId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(a.serviceName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(a.description) LIKE LOWER(CONCAT('%', :search, '%'))) " +
           "ORDER BY CASE WHEN a.createdOn IS NULL THEN 1 ELSE 0 END ASC, " +
           "a.createdOn DESC, a.serviceId DESC")
    Page<VendorService> findByAssetIdAndSearchData(@Param("assetId") String assetId,
                                                    @Param("search") String search,
                                                    Pageable pageable);

 List<VendorService> findByStatusIgnoreCase(String status);

 List<VendorService> findByAssetIdAndStatusIgnoreCase(String assetId, String status);
@Query("SELECT v FROM VendorService v WHERE v.status = :status")
Page<VendorService> findByStatus(@Param("status") String status, Pageable pageable);

@Query("SELECT v FROM VendorService v WHERE v.status = :status AND (v.serviceName LIKE %:search% OR v.serviceTypeId LIKE %:search% OR v.vendor LIKE %:search%)")
Page<VendorService> findBySearchDataAndStatus(@Param("search") String search, @Param("status") String status, Pageable pageable);

// VendorService findByAssetIdAndServiceTypeIdAndVendor(String assetId, String serviceTypeId, String vendor);

VendorService findByAssetIdAndServiceTypeIdAndVendor(
    String assetId, String serviceTypeId, String vendor);

boolean existsByAssetIdAndServiceTypeIdAndVendor(
    String assetId, String serviceTypeId, String vendor);

@Query("SELECT s.serviceId FROM VendorService s ORDER BY s.serviceId DESC")
List<String> findAllServiceIdsSorted(Pageable pageable);

@Query("SELECT MAX(s.serviceId) FROM VendorService s")
String findMaxServiceId();

@Query("SELECT v FROM VendorService v WHERE v.serviceTypeId IN :ids")
List<VendorService> findAllByServiceTypeIdIn(@Param("ids") List<String> ids);

}
