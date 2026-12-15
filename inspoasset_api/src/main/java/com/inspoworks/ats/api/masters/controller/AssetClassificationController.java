package com.inspoworks.ats.api.masters.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.AssetClassification;
import com.inspoworks.ats.api.masters.service.AssetClassificationService;
import com.inspoworks.ats.api.model.Asset;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;

@Controller
public class AssetClassificationController implements BaseCrudController<AssetClassification, String>{
	
	@Autowired
	private AssetClassificationService classificationService;

	@GetMapping("/classifications")
	@Override
	public Iterable<AssetClassification> findAll() {
		return classificationService.findAll();
	}

	@GetMapping("/classification/{id}")
	@Override
	public AssetClassification findById(@PathVariable String id) {
		return classificationService.findById(id);
	}

	@PostMapping("/classification")
	@Override
	public Result<AssetClassification> create(@RequestBody AssetClassification t) {
		return classificationService.create(t);
	}

	@PutMapping("/classification")
	@Override
	public Result<AssetClassification> update(@RequestBody 
			AssetClassification t) {
		return classificationService.update(t);
	}

	@DeleteMapping("/classification/{id}")
	@Override
	public Result<AssetClassification> delete(@PathVariable String id) {
		return classificationService.delete(id);
	}
	
	@PostMapping("/classification/fileReader/{sheetIndex}")
	public List<AssetClassification> fileReader(@RequestPart(name = "file" , required = true) 
	MultipartFile file , @PathVariable String sheetIndex) throws FileNotFoundException, IOException {
		if(!file.getOriginalFilename().endsWith(".xlsx")) {
			return Arrays.asList(new AssetClassification());
		}
			return classificationService.fileReader(file , sheetIndex);
	}

// 	@GetMapping("/asset/{assetId}/classifications")
// @ResponseBody
// public Result<List<AssetClassification>> getCategoriesByAssetId(
//         @PathVariable String assetId) {
//     return classificationService.getCategoriesByAssetId(assetId);
// }


@GetMapping("/asset/{assetTypeId}/classifications")
@ResponseBody
public Result<List<AssetClassification>> getCategoriesByAssetId(
        @PathVariable String assetTypeId) {
    return classificationService.getCategoriesByAssetId(assetTypeId);
}
	@PostMapping("/classifications/page")
	public Page<AssetClassification> classificationsPagination(@RequestBody PageRequestData t) {

		return classificationService.classificationsPagination(t);
	}
}
