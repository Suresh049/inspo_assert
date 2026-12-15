package com.inspoworks.ats.api.masters.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.InsuranceAssetMapping;

@Repository
public interface InsuranceAssetMappingRepository extends BaseRepository<InsuranceAssetMapping, String>{

	List<InsuranceAssetMapping> findByAssetId(String assetId);
	@Query(value = "SELECT * FROM tbl_insurance_asset_mapping am WHERE am.asset_id = ?1", nativeQuery = true)
	InsuranceAssetMapping findByAsset(String assetId);
	
	InsuranceAssetMapping findByInsuranceId(String insuranceId);
	InsuranceAssetMapping findByInsuranceIdAndAssetId(String insuranceId, String assetId);

	boolean existsByInsuranceId(String insuranceId);
	List<InsuranceAssetMapping> findAllByInsuranceId(String insuranceId);
	List<InsuranceAssetMapping> findAllByInsuranceIdAndExpiryNotifiedFalse(String insuranceId);

	long countByInsuranceId(String insuranceId);

	 @Query("SELECT m.insuranceId FROM InsuranceAssetMapping m WHERE m.assetId = :assetId")
    List<String> findInsuranceIdsByAssetId(@Param("assetId") String assetId);

}
