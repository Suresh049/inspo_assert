package com.inspoworks.ats.api.quality.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.quality.InventoryTrackingDetail;
import com.inspoworks.ats.api.quality.ProductMaster;

@Repository
public interface InventoryTrackingDetailRepository extends JpaRepository<InventoryTrackingDetail, Integer> {

	@Query("SELECT itd FROM InventoryTrackingDetail AS itd WHERE itd.qualityCheckingId =:qualityCheckingId")
	List<InventoryTrackingDetail> findByQcId(@Param("qualityCheckingId") Integer id);

	@Query("SELECT new com.inspoworks.ats.api.quality.ProductMaster(itd.itemCode,itd.itemDescription) FROM InventoryTrackingDetail AS itd WHERE itd.qualityCheckingId =:qualityCheckingId")
	List<ProductMaster> findByProducts(@Param("qualityCheckingId") Integer id);

	@Query("SELECT itd FROM InventoryTrackingDetail AS itd WHERE itd.trackingType = :trackingType AND itd.qualityCheckingId =:qualityCheckingId")
	List<InventoryTrackingDetail> findTrackingList(@Param("trackingType")String string,@Param("qualityCheckingId") Integer id);


}
