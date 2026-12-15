package com.inspoworks.ats.api.base.constant;

public class QueryConstants {

	
	public final static String QUERY_ASSETS =
			"SELECT  " 
			+ "ac.description ,"
			+ "model.model_name, "
			+ "manu.manufacturer_name  \r\n"
			+ "FROM tbl_assets aa \r\n"
			+ "LEFT JOIN tbl_asset_classification ac ON ac.category_id = aa.category \r\n"
			+ "LEFT JOIN tbl_model model ON model.model_id = aa.model \r\n"
			+ "LEFT JOIN tbl_Manufacturer manu ON manu.manufacturer_id = aa.manufacturer \r\n"
			+ "WHERE aa.org_id = ?1";
	
	public final static String QUERY_ASSET_MAPPING = 
			"SELECT aa.asset_id as assetId, \r\n"
			+ "ac.description as category, \r\n"
			+ "md.model_name as model,\r\n"
			+ "manu.make_name as manufacturer, \r\n"
			+ "bu.building_name as building, \r\n"
			+ "sit.site_name as site, \r\n"
			+ "d.department_name as department, \r\n"
			+ "astate.asset_state as assetState, \r\n"
			+ "ven.name as vendor, \r\n" 
			+ "sf.description as fundingSource, \r\n"
			+ "ro.room_name as room, \r\n" 
			+ "at.asset_type as assetTypeName \r\n" 
	        + "FROM tbl_assets aa\r\n"
	        + "LEFT JOIN tbl_asset_classification ac ON ac.category_id = aa.category \r\n"
	        + "LEFT JOIN tbl_model md ON md.model_code = aa.model \r\n"
	        + "LEFT JOIN tbl_make manu ON manu.make_code = aa.manufacturer \r\n"
	        + "LEFT JOIN tbl_building bu ON bu.building_id = aa.building \r\n"
	    	+ "LEFT JOIN tbl_site sit ON sit.site_id = aa.site \r\n"
			+ "LEFT JOIN tbl_department d ON d.department_id = aa.department \r\n"
			+ "LEFT JOIN tbl_asset_state astate ON astate.asset_state_id = aa.asset_state \r\n"
			+ "LEFT JOIN tbl_vendor ven ON ven.vendor_id = aa.vendor \r\n"
			+ "LEFT JOIN tbl_source_fund sf ON sf.fund_id = aa.funding_source \r\n"
			+ "LEFT JOIN tbl_room ro ON ro.room_id = aa.room \r\n"
			+ "LEFT JOIN tbl_asset_type at ON at.id = aa.asset_type_id \r\n"
	        + "WHERE aa.asset_id = :assetId "; 
	
	public final static String QUERY_ASSET_DETAIL_MAPPING = 
			"SELECT DISTINCT asset_id AS asset\r\n"
			+ "FROM tbl_assets\r\n"
			+ "WHERE asset_id = ?1 \r\n"
			+ "UNION\r\n"
			+ "SELECT DISTINCT CONCAT(contract_id, '_CN') AS contract\r\n"
			+ "FROM tbl_contract_asset_mapping\r\n"
			+ "WHERE asset_id = ?1 \r\n"
			+ "UNION\r\n"
			+ "SELECT DISTINCT CONCAT(insurance_id, '_IA') AS insurance\r\n"
			+ "FROM tbl_insurance_asset_mapping\r\n"
			+ "WHERE asset_id = ?1 \r\n"
			+ "UNION\r\n"
			+ "SELECT DISTINCT CONCAT(spare_id, '_SP') AS spare\r\n"
			+ "FROM tbl_spare_asset_mapping\r\n"
			+ "WHERE asset_id = ?1 \r\n"
			+ "UNION\r\n"
			+ "SELECT DISTINCT CONCAT(warranty_id, '_WA') AS warranty\r\n"
			+ "FROM tbl_warranty \r\n"
			+ "WHERE asset_id = ?1 "        
			+ "UNION\r\n"
			+ "SELECT DISTINCT CONCAT(service_type_id, '_SV') AS service\r\n"  
			+ "FROM tbl_vendor_service_type_mapping\r\n"                       
			+ "WHERE asset_id = ?1 ";                                           
	
	public final static String query="SELECT aa.*S,  \r\n" 
			+ "ac.description AS categoryName,\r\n"
			+ "md.model_name AS modelName,\r\n"
			+ "manu.manufacturer_name AS manufacturerName,\r\n"
			+ "bu.building_name AS buildingName,\r\n"
			+ "sit.site_name AS siteName,\r\n"
			+ "d.department_name AS departmentName,\r\n"
			+ "astate.asset_state AS assetStateName,\r\n"
			+ "ven.name AS vendorName, \r\n"
			+ "sf.description AS sourceName,\r\n"
			+ "ro.room_name AS roomName,\r\n"
			+ "au.status as status \r\n"
			+ "from tbl_assets aa \r\n"
			+ "JOIN tbl_audit au ON au.ast_id = aa.asset_id \r\n"
			+ " JOIN  tbl_asset_classification ac ON ac.category_id = aa.category\r\n"
			+ " JOIN  tbl_model md ON md.model_id = aa.model \r\n"
			+ " JOIN  tbl_manufacturer manu ON manu.manufacturer_id = aa.manufacturer\r\n"
			+ " JOIN  tbl_building bu ON bu.building_id = aa.building\r\n"
			+ " JOIN  tbl_site sit ON sit.site_id = aa.site\r\n"
			+ " JOIN  tbl_department d ON d.department_id = aa.department\r\n"
			+ " JOIN  tbl_asset_state astate ON astate.asset_state_id = aa.asset_state\r\n"
			+ " JOIN  tbl_vendor ven ON ven.vendor_id = aa.vendor\r\n"
			+ " JOIN  tbl_source_fund sf ON sf.fund_id = aa.funding_source\r\n"
			+ " JOIN  tbl_room ro ON ro.room_id = aa.room \r\n"
			+ "WHERE au.audit_id = ?1";
	
 

}
