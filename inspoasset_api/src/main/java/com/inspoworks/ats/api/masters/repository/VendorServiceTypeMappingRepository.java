package com.inspoworks.ats.api.masters.repository;

import org.springframework.stereotype.Repository;

import com.inspoworks.ats.api.base.repository.BaseRepository;
import com.inspoworks.ats.api.masters.model.VendorServiceTypeMapping;
import java.util.List;

@Repository
public interface VendorServiceTypeMappingRepository extends BaseRepository<VendorServiceTypeMapping, String> {
    VendorServiceTypeMapping findByServiceTypeIdAndAssetId(String serviceTypeId, String assetId);
    List<VendorServiceTypeMapping> findAllByAssetId(String assetId);
}
