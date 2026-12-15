package com.inspoworks.ats.api.quality.repository;

import java.util.List;
import java.util.Map;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.quality.QcGatePassReading;

@Repository
public interface QcGatePassReadingRepository extends JpaRepository<QcGatePassReading, Integer> {

@Query(value = """
    SELECT
        r.product_code                                        AS productCode,
        (SELECT MAX(t.item_description) 
         FROM public.tbl_qc_inventory_tracking t 
         WHERE t.item_code = r.product_code)                  AS productName,
        SUM(CASE WHEN r.verdict = 'Pass' THEN 1 ELSE 0 END)  AS passCount,
        SUM(CASE WHEN r.verdict = 'Fail' THEN 1 ELSE 0 END)  AS failCount
    FROM public.tbl_qc_gate_pass_reading r
    GROUP BY r.product_code
    ORDER BY r.product_code
    """, nativeQuery = true)
List<Map<String, Object>> getItemCheckPoint();
}
