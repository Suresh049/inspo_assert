package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.Contract;


@Repository
public interface ContractRepository extends BaseRepository<Contract, String>{


    @Query(value = "SELECT * FROM tbl_contract c WHERE EXTRACT(DAY FROM (c.to_date - CURRENT_DATE)) = ?1 AND c.status = 'Active'", nativeQuery = true)
	List<Contract> findExpiringContract(int days);

//	Contract findByAssetsIn(String assetId);
boolean existsByType(String contractTypeId);
 boolean existsByTypeIn(List<String> values);

 @Query("SELECT c FROM Contract c WHERE " +
           "c.status <> 'INACTIVE' AND " +
	       "LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
	       "LOWER(c.type) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
	       "LOWER(c.description) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
	       "LOWER(c.vendor) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
	       "LOWER(c.cost) LIKE LOWER(CONCAT('%', :search, '%'))  " + 
	       "ORDER BY COALESCE(c.modifiedOn, c.createdOn) DESC")
Page<Contract> findBySearchData(@Param("search") String search, Pageable pageable);

//  @Query("SELECT c FROM Contract c ORDER BY COALESCE(c.modifiedOn, c.createdOn) DESC")
// Page<Contract> findAllPages(Pageable pageable);
@Query("SELECT c FROM Contract c WHERE c.status <> 'INACTIVE' " +
       "ORDER BY COALESCE(c.modifiedOn, c.createdOn) DESC")
Page<Contract> findAllPages(Pageable pageable);
boolean existsByVendor(String vendorId);

List<Contract> findByNameIgnoreCaseAndTypeIgnoreCaseAndVendorIgnoreCase(String name, String type, String vendor);
// @Query("SELECT c FROM Contract c JOIN c.assets a " +
//        "WHERE LOWER(c.name) = LOWER(:name) " +
//        "AND LOWER(c.type) = LOWER(:type) " +
//        "AND LOWER(c.vendor) = LOWER(:vendor) " +
//        "AND a IN :assets")
// List<Contract> findDuplicateContracts(@Param("name") String name,
//                                        @Param("type") String type,
//                                        @Param("vendor") String vendor,
//                                        @Param("assets") List<String> assets);
   
// List<Contract> findDuplicateContracts1(@Param("name") String name,
//                                        @Param("type") String type,
//                                        @Param("vendor") String vendor);   

@Query("SELECT c FROM Contract c WHERE c.name = :name AND c.type = :type AND c.vendor = :vendor")
List<Contract> findDuplicateContracts1(@Param("name") String name,
                                        @Param("type") String type,
                                        @Param("vendor") String vendor);
                                       
List<Contract> findByExpiryNotifiedFalse();
}
 