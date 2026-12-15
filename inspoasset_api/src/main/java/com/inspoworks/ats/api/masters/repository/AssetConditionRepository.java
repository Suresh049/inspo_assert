package com.inspoworks.ats.api.masters.repository;

import java.util.Date;
import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.AssetCondition;

@Repository
public interface AssetConditionRepository extends BaseRepository<AssetCondition, String> {

	List<AssetCondition> findByAssetId(String assetId);

	List<AssetCondition> findByAssetIdOrderByConditionDateDesc(String assetId);

	AssetCondition findByAssetIdAndIsCurrent(String assetId, Boolean isCurrent);

	@Query("SELECT ac FROM AssetCondition ac WHERE ac.conditionDate BETWEEN :startDate AND :endDate")
	List<AssetCondition> findByConditionDateBetween(@Param("startDate") Date startDate, @Param("endDate") Date endDate);

}
