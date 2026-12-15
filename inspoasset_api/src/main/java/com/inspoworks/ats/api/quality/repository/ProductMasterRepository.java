package com.inspoworks.ats.api.quality.repository;


import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.quality.ProductMaster;
import com.inspoworks.ats.api.quality.ProductRules;

@Repository
public interface ProductMasterRepository extends JpaRepository<ProductMaster, Long> {

    Optional<ProductMaster> findByProductCode(String productCode);

    boolean existsByProductCode(String productCode);

	@Query("SELECT COUNT(*) FROM ProductMaster AS cp ")
	Integer findAllActiveCount();
	
	

	@Query(value = """
    SELECT * FROM tbl_products p
    WHERE (CAST(:search AS text) IS NULL
        OR LOWER(p.product_name) LIKE LOWER(CONCAT('%', CAST(:search AS text), '%'))
        OR LOWER(p.product_code) LIKE LOWER(CONCAT('%', CAST(:search AS text), '%')))
    ORDER BY p.id DESC
    """,
    nativeQuery = true)
Page<ProductMaster> findByFilters(
    @Param("search") String search,
    Pageable pageable);

	boolean existsByProductName(String productName);

	@Query("SELECT cp FROM ProductMaster AS cp WHERE cp.productCode NOT IN (SELECT DISTINCT pr.productCode FROM ProductRules AS pr)")
	List<ProductMaster> getRuleProductAll();
	
}
