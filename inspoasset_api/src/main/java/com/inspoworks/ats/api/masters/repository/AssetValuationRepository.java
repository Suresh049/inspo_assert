package com.inspoworks.ats.api.masters.repository;

import java.util.Date;
import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.AssetValuation;

@Repository
public interface AssetValuationRepository extends BaseRepository<AssetValuation, String> {

	List<AssetValuation> findByAssetId(String assetId);

	List<AssetValuation> findByAssetIdOrderByValuationDateDesc(String assetId);

	AssetValuation findByAssetIdAndIsCurrent(String assetId, Boolean isCurrent);

	List<AssetValuation> findByValuationType(String valuationType);

	@Query("SELECT av FROM AssetValuation av WHERE av.valuationDate BETWEEN :startDate AND :endDate")
	List<AssetValuation> findByValuationDateBetween(@Param("startDate") Date startDate, @Param("endDate") Date endDate);

	@Query("SELECT av FROM AssetValuation av WHERE av.assetId = :assetId AND av.valuationType = :valuationType")
	List<AssetValuation> findByAssetIdAndValuationType(@Param("assetId") String assetId, @Param("valuationType") String valuationType);

}
