package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.DisposalRecord;

@Repository
public interface DisposalRecordRepository extends BaseRepository<DisposalRecord, String> {

	List<DisposalRecord> findByDisposalStatus(String disposalStatus);

	List<DisposalRecord> findByAssetId(String assetId);

	List<DisposalRecord> findByAssetIdOrderByDisposalDateDesc(String assetId);

	List<DisposalRecord> findByDisposalMethodId(String disposalMethodId);

	List<DisposalRecord> findByAuctionId(String auctionId);

	List<DisposalRecord> findByOrderByDisposalDateDesc();

}
