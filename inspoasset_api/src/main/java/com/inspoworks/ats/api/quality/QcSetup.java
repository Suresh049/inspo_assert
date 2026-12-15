package com.inspoworks.ats.api.quality;



import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;


@Entity
@Table(name = "tbl_qc_setup")
public class QcSetup {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;



    /**
     * Cleared Warehouse code — e.g. BM
     * Warehouse where items go after passing QC
     */
    @Column(name = "cleared_warehouse", nullable = false, length = 20)
    private String clearedWarehouse;

    /**
     * Scrapped Warehouse code — e.g. SCRAP
     * Warehouse where rejected/scrapped items are stored
     */
    @Column(name = "scrapped_warehouse", nullable = false, length = 20)
    private String scrappedWarehouse;

    /**
     * Quarantine Warehouse code — e.g. WSP
     * Warehouse where items are held pending QC inspection
     */
    @Column(name = "quarantine_warehouse", nullable = false, length = 20)
    private String quarantineWarehouse;

    /**
     * Quality Warehouse code — e.g. QW
     * Warehouse designated for quality-hold items
     */
    @Column(name = "quality_warehouse", nullable = false, length = 20)
    private String qualityWarehouse;

 

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	

	

	public String getClearedWarehouse() {
		return clearedWarehouse;
	}

	public void setClearedWarehouse(String clearedWarehouse) {
		this.clearedWarehouse = clearedWarehouse;
	}

	public String getScrappedWarehouse() {
		return scrappedWarehouse;
	}

	public void setScrappedWarehouse(String scrappedWarehouse) {
		this.scrappedWarehouse = scrappedWarehouse;
	}

	public String getQuarantineWarehouse() {
		return quarantineWarehouse;
	}

	public void setQuarantineWarehouse(String quarantineWarehouse) {
		this.quarantineWarehouse = quarantineWarehouse;
	}

	public String getQualityWarehouse() {
		return qualityWarehouse;
	}

	public void setQualityWarehouse(String qualityWarehouse) {
		this.qualityWarehouse = qualityWarehouse;
	}

	
    
    
}
