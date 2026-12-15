package com.inspoworks.ats.api.masters.repository;

import java.util.Date;
import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.AssetCustodyTransfer;

@Repository
public interface AssetCustodyTransferRepository extends BaseRepository<AssetCustodyTransfer, String> {

	List<AssetCustodyTransfer> findByAssetIdOrderByTransferDateDesc(String assetId);

	List<AssetCustodyTransfer> findByFromCustodian(String custodianId);

	List<AssetCustodyTransfer> findByToCustodian(String custodianId);

	@Query("SELECT act FROM AssetCustodyTransfer act WHERE act.transferDate BETWEEN :startDate AND :endDate")
	List<AssetCustodyTransfer> findByTransferDateBetween(@Param("startDate") Date startDate, @Param("endDate") Date endDate);

}
