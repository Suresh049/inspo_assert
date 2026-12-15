package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.Vendor;

@Repository
public interface VendorRepository extends BaseRepository<Vendor, String> {

	List<Vendor> findByName(String name);

	List<Vendor> findByEmailId(String emailId);

	List<Vendor> findByContactNo(String contactNo);

	List<Vendor> findByNameIgnoreCase(String name);

	List<Vendor> findByContactPersonIgnoreCase(String contactPerson);

	List<Vendor> findByEmailIdIgnoreCase(String emailId);

	List<Vendor> findByContactPersonIgnoreCaseAndEmailIdIgnoreCaseAndContactNo(String contactPerson, String emailId,
			String contactNo);

       List<Vendor> findByEmailIdIgnoreCaseAndStatusIgnoreCase(String emailId, String status);
       List<Vendor> findByContactNoAndStatusIgnoreCase(String contactNo, String status);
       List<Vendor> findByContactPersonIgnoreCaseAndEmailIdIgnoreCaseAndContactNoAndStatusIgnoreCase(
       String contactPerson, String emailId, String contactNo, String status);

	@Query("SELECT a FROM Vendor a WHERE " +
       "(a.status IS NULL OR a.status != 'DELETE') AND (" +
       "LOWER(a.vendorId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(a.name) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(a.contactPerson) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(a.emailId) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(a.contactNo) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(a.currency) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
       "LOWER(a.description) LIKE LOWER(CONCAT('%', :search, '%')))" +
       " ORDER BY COALESCE(a.modifiedOn, a.createdOn) DESC")
Page<Vendor> findBySearchData(@Param("search") String search, Pageable pageable);

@Query("SELECT a FROM Vendor a WHERE (a.status IS NULL OR a.status != 'DELETE') " +
       "ORDER BY COALESCE(a.modifiedOn, a.createdOn) DESC")
Page<Vendor> findAllPages(Pageable pageable);

	@Query("SELECT v.vendorId FROM Vendor v WHERE v.vendorId LIKE 'VDR%' ORDER BY LENGTH(v.vendorId) DESC, v.vendorId DESC")
    List<String> findAllVendorIdsSorted();

    boolean existsByVendorId(String vendorId);
	List<Vendor> findByStatusNot(String status);

}
