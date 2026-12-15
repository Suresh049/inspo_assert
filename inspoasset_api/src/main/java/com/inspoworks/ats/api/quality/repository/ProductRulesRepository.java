package com.inspoworks.ats.api.quality.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.quality.ProductRules;
import com.inspoworks.ats.api.quantity.model.ProductRuleList;
import com.inspoworks.ats.api.quantity.model.ProductRuleProjection;
import com.inspoworks.ats.api.quantity.model.ProductRuleReportProjection;

@Repository
public interface ProductRulesRepository extends JpaRepository<ProductRules, Integer> {

   
    List<ProductRules> findByStatusNot(String status);

  
    Optional<ProductRules> findByIdAndStatusNot(Integer id, String status);

  
    List<ProductRules> findAllByIdInAndStatusNot(List<Integer> ids, String status);

  
    @Query("SELECT COUNT(p) FROM ProductRules p " +
           "WHERE p.status != 'INACTIVE' AND LOWER(p.inspectionType) = 'numeric'")
    long countNumeric();

   
    @Query("SELECT COUNT(p) FROM ProductRules p " +
           "WHERE p.status != 'INACTIVE' AND LOWER(p.inspectionType) = 'visual'")
    long countVisual();

    @Query(value = """
    	    SELECT
    	        pr.product_code AS productCode,
    	        pm.product_name AS productName,
    	        COUNT(pr.id) AS checkPointSize
    	    FROM tbl_product_rules pr
    	    LEFT JOIN tbl_products pm
    	        ON pm.product_code = pr.product_code
    	    WHERE
    	        (
    	            :search IS NULL
    	            OR :search = ''
    	            OR LOWER(pr.product_code) LIKE LOWER(CONCAT('%', :search, '%'))
    	            OR LOWER(pm.product_name) LIKE LOWER(CONCAT('%', :search, '%'))
    	        )
    	        AND pr.status = 'Active'
    	    GROUP BY
    	        pr.product_code,
    	        pm.product_name
    	    ORDER BY
    	        pr.product_code
    	    """,
    	    countQuery = """
    	    SELECT COUNT(*)
    	    FROM (
    	        SELECT pr.product_code
    	        FROM tbl_product_rules pr
    	        LEFT JOIN tbl_products pm
    	            ON pm.product_code = pr.product_code
    	        WHERE
    	            (
    	                :search IS NULL
    	                OR :search = ''
    	                OR LOWER(pr.product_code) LIKE LOWER(CONCAT('%', :search, '%'))
    	                OR LOWER(pm.product_name) LIKE LOWER(CONCAT('%', :search, '%'))
    	            )
    	            AND pr.status = 'Active'
    	        GROUP BY
    	            pr.product_code,
    	            pm.product_name
    	    ) x
    	    """,
    	    nativeQuery = true)
    	Page<ProductRuleProjection> findByFilters(
    	        @Param("search") String search,
    	        Pageable pageable);

        @Query("SELECT p FROM ProductRules p WHERE p.productCode = :productCode " +
       "AND (p.status IS NULL OR p.status != 'INACTIVE')")
        List<ProductRules> findByProductCode(@Param("productCode") String productCode);

        @Query("SELECT COUNT(p) FROM ProductRules p WHERE  p.status = 'ACTIVE'")
		Integer findAllActiveCount();

        @Query("SELECT COUNT(p) FROM ProductRules p WHERE  p.inspectionType = :inspectionType")
		Integer findAllInspectionTypeCount(@Param("inspectionType")String string);

        @Query("SELECT COUNT(DISTINCT p.productCode) FROM ProductRules p ")
		Integer findAllProductCount();


		boolean existsByProductCode(String productCode);


		boolean existsByCheckPoint(String code);


		  @Query(value = """
			        SELECT
			            pr.product_code   AS productCode,
			            pm.product_name   AS productName,
			            pr.id             AS ruleId,
			            pr.check_point    AS checkPoint,
			            pr.inspection_type AS inspectionType,
			            pr.floor_value    AS floorValue,
			            pr.standard_value AS standardValue,
			            pr.ceiling_value  AS ceilingValue,
			            pr.unit           AS unit,
			            pr.remark         AS remark,
			            pr.status         AS status
			        FROM tbl_product_rules pr
			        LEFT JOIN tbl_products pm
			            ON pm.product_code = pr.product_code
			        WHERE
			            (
			                :search IS NULL OR :search = ''
			                OR LOWER(pr.product_code) LIKE LOWER(CONCAT('%', :search, '%'))
			                OR LOWER(pm.product_name) LIKE LOWER(CONCAT('%', :search, '%'))
			            )
			            AND pr.status = 'Active'
			        ORDER BY pr.product_code ASC, pr.check_point ASC
			        """, nativeQuery = true)
			    List<ProductRuleReportProjection> findAllForExport(@Param("search") String search);
}