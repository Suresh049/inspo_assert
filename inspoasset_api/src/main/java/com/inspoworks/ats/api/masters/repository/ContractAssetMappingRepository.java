package com.inspoworks.ats.api.masters.repository;

import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.ContractAssetMapping;

@Repository
public interface ContractAssetMappingRepository extends BaseRepository<ContractAssetMapping, String>{

	
	public List<ContractAssetMapping> findByContractId(String contractId);
	List<ContractAssetMapping> findAllByContractId(String contractId);
	
	@Query(value = "SELECT * FROM tbl_contract_asset_mapping cm WHERE cm.contract_id = ?1", nativeQuery = true)
	ContractAssetMapping findByContract(String contractId);
	
	ContractAssetMapping findByAssetId(String assetId);

	public ContractAssetMapping findByContractIdAndAssetId(String contractId, String assetId);

	 @Query("SELECT m.contractId FROM ContractAssetMapping m WHERE m.assetId = :assetId")
    List<String> findContractIdsByAssetId(@Param("assetId") String assetId);
	
}
