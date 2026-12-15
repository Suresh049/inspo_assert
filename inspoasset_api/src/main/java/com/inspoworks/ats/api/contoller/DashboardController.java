package com.inspoworks.ats.api.contoller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.controller.BaseRestController;
import com.inspoworks.ats.api.dto.DashboardFilterData;
import com.inspoworks.ats.api.service.DashboardService;


@RestController
public class DashboardController implements BaseRestController{

	
	@Autowired
	private DashboardService dashboardService;
 	
	@GetMapping(value = "/assetsummary")
	public  Map<String, Object> adminDashboardSummary() {
		return dashboardService.getAdminSummary();
	}
	
	@GetMapping(value = "/getAssetLocationDetails")
	public Map<String, Object> getAllAssetDetails(){
		return dashboardService.getAllAssetDetails();
	}
	
	@PostMapping(value = "/getByLocationType/{type}")
	public Map<String, Object> getByLocationType(@PathVariable String type ,  @RequestBody List<String> IDS){
		return dashboardService.getByType(type , IDS );
	}
	
	@PostMapping(value = "/getSummaryByfilters")
	 public Map<String, Object> getAdminDashboardSummaryByFilters(@RequestBody DashboardFilterData filterData){
		//siteId,locationId,roomId,categoryId,assetType,assetState
		 return dashboardService.getAdminDashboardSummaryByFilters(filterData);
	 }
	
//	@GetMapping("/testApi")
//	public Object testApi() {
////		return dashboardService.testSomething();
//	}
//	
	
	
}
