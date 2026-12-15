package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.DisposalMethod;

@Repository
public interface DisposalMethodRepository extends BaseRepository<DisposalMethod, String> {

	List<DisposalMethod> findByIsActive(Boolean isActive);

	@Query("SELECT d FROM DisposalMethod d WHERE d.methodCode = :methodCode")
	List<DisposalMethod> findByMethodCode(@Param("methodCode") String methodCode);

	@Query("SELECT d FROM DisposalMethod d " +
		       "WHERE LOWER(TRIM(d.methodName)) = LOWER(TRIM(:methodName)) ")
	List<DisposalMethod> findByMethodName(@Param("methodName") String methodName);

	@Query("SELECT d FROM DisposalMethod d " +
		       "WHERE (:search IS NULL OR TRIM(:search) = '' OR (" +
		       "LOWER(TRIM(d.methodName)) LIKE LOWER(CONCAT('%', TRIM(:search), '%')) OR " +
		       "LOWER(TRIM(d.methodCode)) LIKE LOWER(CONCAT('%', TRIM(:search), '%')) OR " +
		       "LOWER(TRIM(d.description)) LIKE LOWER(CONCAT('%', TRIM(:search), '%')) OR " +
		       "LOWER(TRIM(d.status)) LIKE LOWER(CONCAT('%', TRIM(:search), '%')) OR " +
		       "LOWER(TRIM(d.allowedLegalStatuses)) LIKE LOWER(CONCAT('%', TRIM(:search), '%')) OR " +
		       "STR(d.requiresCertification) = LOWER(TRIM(:search)) OR " +
		       "STR(d.isActive) = LOWER(TRIM(:search)) OR " +
		       "STR(d.requiresApproval) = LOWER(TRIM(:search))" +
		       "))" +
		       "ORDER BY COALESCE(d.modifiedOn, d.createdOn) DESC")
		Page<DisposalMethod> search(
		        @Param("search") String search,
		        Pageable pageable
		);

	@Query("SELECT d.methodCode FROM DisposalMethod d WHERE LOWER(d.methodCode) IN :methodCodes")
	List<String> findExistingCodes(@Param("methodCodes") List<String> methodCodes);

	@Query("SELECT d.methodName FROM DisposalMethod d WHERE LOWER(d.methodName) IN :methodNames")
	List<String> findExistingNames(@Param("methodNames") List<String> methodNames);
}
