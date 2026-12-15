 package com.inspoworks.ats.api.contoller;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.dto.AssetDetailDTO;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.dto.AssetAttributeValueDTO;
import com.inspoworks.ats.api.masters.dto.AssetAttributeValueUpsertDTO;
import com.inspoworks.ats.api.masters.model.AssetAudit;
import com.inspoworks.ats.api.masters.model.AssetHistory;
import com.inspoworks.ats.api.masters.model.DepreciationChart;
import com.inspoworks.ats.api.masters.service.AssetAttributeValueService;
import com.inspoworks.ats.api.model.Asset;
import com.inspoworks.ats.api.model.AssetLink;
import com.inspoworks.ats.api.model.AssetsByDepreciationMethodResponse;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.service.AssetLinkService;
import com.inspoworks.ats.api.service.AssetService;
import com.inspoworks.ats.api.service.FileImportResponse;
import org.springframework.http.HttpStatus;

@RestController()
@CrossOrigin
public class AssetController implements BaseCrudController<Asset, String> {


	@Autowired(required = true)
	private AssetService service;

	@Autowired
	private AssetAttributeValueService assetAttributeValueService;

	@GetMapping(value = "/assets")
	@Override
	public Iterable<Asset> findAll() {
		return service.findAll();
	}
	
	
	@GetMapping(value = "/listValues")
	public Map<String, List<?>> masterDataList() {
		return service.masterDataList();
	}  

	@GetMapping(value = "/asset/{id}")
	@Override
	public Asset findById(@PathVariable String id) {
		return service.findById(id);
	}

	@PostMapping(value = "/asset")
	@Override
	@ResponseBody
	public Result<Asset> create(@RequestBody Asset t) {
		return service.create(t);
	}

	@PutMapping(value = "/asset")
	@Override
	@ResponseBody
	public Result<Asset> update(@RequestBody Asset t) {
		return service.update(t);
	}

	@DeleteMapping(value = "/asset/{id}")
	@Override
	public Result<Asset> delete(@PathVariable String id) {
		return service.delete(id);
	}

	@GetMapping("/asset-details")
	public List<Asset> assetDetails(){
		return service.assetDetails();
	} 
	
	@GetMapping("/asset-audit/{assetId}")
	public List<AssetAudit> assetAuditDetails(@PathVariable String assetId){
		return service.assetAuditDetails(assetId);
	}
	
	@PostMapping("/serialNoVerification")
	public Result<Asset> serialNoExits(@RequestBody Asset serialNumber) {
		return service.serialNoExits(serialNumber);

	}
	
	@GetMapping("/depreciation/{assetId}")
	public DepreciationChart getDepreciations(@PathVariable String assetId){
		return service.getDepreciations(assetId);
	}

	@GetMapping("/associate/{assetId}")
	public List<Asset> getAssociates(@PathVariable String assetId){
		return service.getAssociates(assetId);
	}
	
	@GetMapping("/assetHistory/{assetId}")
	public List<AssetHistory> assetAuditTimelineHistory(@PathVariable String assetId){
		return service.assetAuditTimelineHistory(assetId);
	}
	
	@GetMapping("/assetList/{branchId}")
	public List<Asset> getAssetList(@PathVariable String branchId){
		return service.getAssetList(branchId);
	}
	
	@GetMapping("/asset-detail/{assetId}")
	public Result<AssetDetailDTO> mappedByAsset(@PathVariable String assetId){
		return service.mappedByAsset(assetId);
	}
	
	@GetMapping("/assetDetails")
	public Result<AssetDetailDTO> findAllDatByAsset(){
		return service.findAvailableListByAssetId();
	}
	
	@GetMapping("/assetDetails/{assetId}")
public Result<AssetDetailDTO> findAvailableDataByAsset(@PathVariable String assetId) {
    return service.findAvailableListByAssetId(assetId);
}
	
	@PostMapping("/asset/fileReader/{sheetIndex}")
public ResponseEntity<FileImportResponse> fileReader(
        @RequestParam(name = "file", required = true) MultipartFile file,
        @PathVariable String sheetIndex) throws FileNotFoundException, IOException {

    if (!file.getOriginalFilename().endsWith(".xlsx")) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
            new FileImportResponse(
                "FAILED",
                "Invalid file format. Only .xlsx files are allowed.",
                0, 0, new ArrayList<>(), new ArrayList<>(), new ArrayList<>()
            )
        );
    }

    return service.fileReader(file, sheetIndex);
}
	
	@PostMapping("/assetBarcodeMapping")
	public Result<Asset> mapBarcodeToAsset(@RequestBody Asset asset) {
		return service.mapBarcodeToAsset(asset);
	}

	@GetMapping("/asset/{assetId}/attributes")
	@ResponseBody
	public List<AssetAttributeValueDTO> getAssetAttributes(@PathVariable String assetId) {
		return assetAttributeValueService.getByAssetId(assetId);
	}

	@PutMapping("/asset/{assetId}/attributes")
	@ResponseBody
	public Result<java.util.List<AssetAttributeValueDTO>> upsertAssetAttributes(
			@PathVariable String assetId,
			@RequestBody List<AssetAttributeValueUpsertDTO> body) {
		return assetAttributeValueService.upsert(assetId, body);
	}
	
	
	@PostMapping("/asset/page")
	public Page<Asset> assetPagination(@RequestBody PageRequestData t) {

		return service.assetPagination(t);
	}

	@GetMapping("/depreciation-method-summary")
	public ResponseEntity<AssetsByDepreciationMethodResponse> getAssetsByDepreciationMethod() {
		return ResponseEntity.ok(service.getAssetsByDepreciationMethod());
	}

	@Autowired
private AssetLinkService assetLinkService;

@PostMapping("/asset/link")
public Result<AssetLink> linkAssets(@RequestBody Map<String, String> body) {
    String assetId = body.get("assetId");
    String linkedAssetId = body.get("linkedAssetId");
    return assetLinkService.linkAssets(assetId, linkedAssetId);
}

@GetMapping("/asset/link/{assetId}")
public Result<List<Asset>> getLinkedAssets(@PathVariable String assetId) {
    return assetLinkService.getLinkedAssets(assetId);
}

@DeleteMapping("/asset/link/{assetId}/{linkedAssetId}")
public Result<String> unlinkAssets(@PathVariable String assetId, @PathVariable String linkedAssetId) {
    return assetLinkService.unlinkAssets(assetId, linkedAssetId);
}
}
