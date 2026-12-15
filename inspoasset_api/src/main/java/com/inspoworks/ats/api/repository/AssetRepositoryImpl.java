 package com.inspoworks.ats.api.repository;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.inspoworks.ats.api.dto.DashboardFilterData;
import com.inspoworks.ats.api.masters.model.AssetState;
import com.inspoworks.ats.api.model.Asset;
import com.inspoworks.ats.api.security.util.AsatraxUtil;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
@Component
public class AssetRepositoryImpl implements AssetRepositoryCustom {
	@Autowired
	@PersistenceContext
	EntityManager entityManager;
	

	@Override
	public List<Asset> findByFilters(DashboardFilterData filterData) {
		/*
		 * CriteriaBuilder builder=entityManager.getCriteriaBuilder();
		 * CriteriaQuery<Asset> criteria_query=builder.createQuery(Asset.class);
		 * criteria_query.
		 */
		 String query="SELECT * FROM tbl_assets aa WHERE";

		 if(filterData.getSiteId()!=null || filterData.getLocationId()!=null ||
			filterData.getCategoryId()!=null || filterData.getRoomId()!=null || 
			filterData.getAssetState()!=null) {
			
			if(null!=filterData.getSiteId()) {
				query+=" aa.site in("+AsatraxUtil.getCommaSeparatedStringWithSingleQuote(filterData.getSiteId())+")";
			}if(null!=filterData.getLocationId()) {
				query+=" and aa.building in("+AsatraxUtil.getCommaSeparatedStringWithSingleQuote(filterData.getLocationId())+")";
			}if(null!=filterData.getRoomId()) {
				query+=" and aa.room in("+AsatraxUtil.getCommaSeparatedStringWithSingleQuote(filterData.getRoomId())+")";
			}if(null!=filterData.getCategoryId()) {
				query+="  and aa.category in("+AsatraxUtil.getCommaSeparatedStringWithSingleQuote(filterData.getCategoryId())+")";
			}if(null!=filterData.getAssetState()) {
				query+="  aa.asset_state in("+AsatraxUtil.getCommaSeparatedStringWithSingleQuote(filterData.getAssetState())+")";
			}
			/*
				 * if(null!=filterData.getAssetType()) {
				 * query+=" aa.department='"+filterData.getAssetType()+"'"; }
				 */
			System.out.println("AssetRepositoryImpl - findByFilters query:"+query);
		}
		else {
			  query = null;
			  query = "SELECT * FROM tbl_assets aa ";
		}
		 System.err.println(query );
 		@SuppressWarnings("unchecked")
		List<Asset> assets=  entityManager.createNativeQuery(query, Asset.class).getResultList();
        System.err.println("AssetRepositoryImpl assets size:"+assets.size());
		return assets;
	}

	@Override
	public int countOfActiveAssetByFilters(DashboardFilterData filterData) {
		int activeAssetCount=0;
		String query="select * from tbl_assets aa where ";
		if(null!=filterData) {
			if(null!=filterData.getSiteId()) {
				query+=" aa.site in("+AsatraxUtil.getCommaSeparatedStringWithSingleQuote(filterData.getSiteId())+")";
			}if(null!=filterData.getLocationId()) {
				query+=" and aa.building in("+AsatraxUtil.getCommaSeparatedStringWithSingleQuote(filterData.getLocationId())+")";
			}if(null!=filterData.getRoomId()) {
				query+=" and aa.room in("+AsatraxUtil.getCommaSeparatedStringWithSingleQuote(filterData.getRoomId())+")";
			}if(null!=filterData.getCategoryId()) {
				query+="  and aa.category in("+AsatraxUtil.getCommaSeparatedStringWithSingleQuote(filterData.getCategoryId())+")";
			}
				query+=" and aa.asset_state in('"+getActiveAssetStateId()+"')";
			
			@SuppressWarnings("unchecked")
			List<Asset> assetList = entityManager.createNativeQuery(query, Asset.class).getResultList();
			activeAssetCount = assetList.size();
	}
	return activeAssetCount;
	}
	public String getActiveAssetStateId() {
		String query="select * from tbl_asset_state where asset_state='Active'";
		AssetState assetState=(AssetState) entityManager.createNativeQuery(query, AssetState.class).getResultList().get(0);
		return assetState.getAssetStateId();
	}

	@Override
	public List<Asset> findByAsset_Audit_Mapping(String id) {
		String query="SELECT aa.asset_id as assetId, ac.description as category, manu.make_name as make,md.model_name as model,d.department_name as department, astate.asset_state as assetState, ven.name as vendor, sf.description as fundingSource,bu.building_name as building, sit.site_name as site, ro.room_name as room FROM tbl_assets aa LEFT JOIN tbl_asset_classification ac ON ac.category_id = aa.category LEFT JOIN tbl_model md ON md.model_code = aa.model LEFT JOIN tbl_make manu ON manu.make_code = aa.manufacturer LEFT JOIN tbl_building bu ON bu.building_id = aa.building LEFT JOIN tbl_site sit ON sit.site_id = aa.site LEFT JOIN tbl_department d ON d.department_id = aa.department LEFT JOIN tbl_asset_state astate ON astate.asset_state_id = aa.asset_state LEFT JOIN tbl_vendor ven ON ven.vendor_id = aa.vendor LEFT JOIN tbl_source_fund sf ON sf.fund_id = aa.funding_source LEFT JOIN tbl_room ro ON ro.room_id = aa.room WHERE aa.asset_id  = '"+id+"'";
		 System.err.println(query );

		@SuppressWarnings("unchecked")
		List<Asset> assets=  entityManager.createNativeQuery(query, Asset.class).getResultList();
        System.err.println("AssetRepositoryImpl assets size:  " + assets.size());
		return assets; 
	}

}
