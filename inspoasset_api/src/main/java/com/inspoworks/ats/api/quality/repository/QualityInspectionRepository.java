package com.inspoworks.ats.api.quality.repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.quality.QualityChecking;
import com.inspoworks.ats.api.quantity.model.GrnList;

@Repository
public interface QualityInspectionRepository extends JpaRepository<QualityChecking, Integer> {

	@Query("SELECT COUNT(*) FROM QualityChecking ")
	Integer totalCount();

	@Query("SELECT COUNT(*) FROM QualityChecking as qn WHERE qn.documentType = :docType ")
	Integer statusCount(@Param("docType") String status);

	QualityChecking findTopByOrderByIdDesc();

	@Query("""
		    SELECT new com.inspoworks.ats.api.quantity.model.GrnList(
		        q.docNum,
		        q.docEntry,
		        q.cardName,
		        q.docDate,
		        q.productionNo
		    )
		    FROM QualityChecking q
		    WHERE q.documentType = 'grn' AND q.warehouseCode = :warehouse AND  CAST(q.docEntry as string) NOT IN (
		        SELECT qcr.grNumber
		        FROM QualityCheckingResponse qcr
		    )
		""")
		List<GrnList> findAllGrNumbers(@Param("warehouse") String warehouse);

	@Query("""
		    SELECT new com.inspoworks.ats.api.quantity.model.GrnList(
		        q.docEntry,
		        q.cardName,
		        q.docDate,
		        q.productionNo
		    )
		    FROM QualityChecking q
		    WHERE q.documentType = 'production' AND q.warehouseCode = :warehouse
		    AND CAST(q.docEntry as string) NOT IN (
		        SELECT qcr.grNumber
		        FROM QualityCheckingResponse qcr
		    )
		""")
		List<GrnList> findAllProductionNumbers(@Param("warehouse") String warehouse);

	@Query("SELECT q FROM QualityChecking q WHERE q.docNum =:docNum")
	Optional<QualityChecking> findByDocNum(@Param("docNum") Integer docNum);

	@Query("SELECT q FROM QualityChecking q WHERE q.docEntry =:docEntry")
	Optional<QualityChecking> findByDocEntry(@Param("docEntry") Integer docEntry);


@Query(value = """
    SELECT
        t.item_code                                      AS productCode,
        MAX(t.item_description)                          AS productName,
        SUM(CAST(t.accepted_qty   AS NUMERIC))           AS acceptedQty,
        SUM(CAST(t.rejected_qty   AS NUMERIC))           AS rejectedQty,
        SUM(CAST(t.quarantine_qty AS NUMERIC))           AS quarantineQty
    FROM tbl_qc_inventory_tracking t
    GROUP BY t.item_code
    ORDER BY t.item_code
    """, nativeQuery = true)
List<Map<String, Object>> getItemSummary();

@Query("""
	    SELECT new com.inspoworks.ats.api.quantity.model.GrnList(
	        q.docEntry,
	        q.cardName,
	        q.docDate
	    )
	    FROM QualityChecking q
	    WHERE CAST(q.docEntry AS string) NOT IN (
	        SELECT cd.grNumber FROM ComplaintDetails cd
	        WHERE cd.customerId = :customerId
	          AND cd.grNumber IS NOT NULL
	    )
	""")
	List<GrnList> getAllComplaintsGrNumbers(@Param("customerId") String customerId);

@Query("SELECT q FROM QualityChecking q WHERE q.docNum =:docNum AND q.warehouseCode = :qualityWarehouse")
Optional<QualityChecking> findByDocNumAndWharehouse(@Param("docNum")Integer receiptNo,@Param("qualityWarehouse") String qualityWarehouse);
}
