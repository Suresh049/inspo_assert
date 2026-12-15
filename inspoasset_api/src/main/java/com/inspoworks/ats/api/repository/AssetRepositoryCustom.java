package com.inspoworks.ats.api.repository;

import java.util.List;

import org.springframework.stereotype.Component;

import com.inspoworks.ats.api.dto.DashboardFilterData;
import com.inspoworks.ats.api.model.Asset;

@Component
public interface AssetRepositoryCustom {
List<Asset>	findByFilters(DashboardFilterData dashboardFilterData);
int countOfActiveAssetByFilters(DashboardFilterData dashboardFilterData);
List<Asset> findByAsset_Audit_Mapping(String id);

}
