package com.inspoworks.ats.api.quality.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.almaha.ItemDto;
import com.inspoworks.ats.api.almaha.ODataListResponse;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.dto.Result;
import com.inspoworks.ats.api.quality.ProductMaster;
import com.inspoworks.ats.api.quality.service.ProductMasterService;
import com.inspoworks.ats.api.quantity.model.ProductSummary;

@RestController
@RequestMapping("/rest/api/v1/products")
public class ProductMasterController {

	@Autowired
	private ProductMasterService productMasterService;

	public ProductMasterController(ProductMasterService productMasterService) {
		this.productMasterService = productMasterService;
	}

	@GetMapping
	public ResponseEntity<List<ProductMaster>> getAll() {
		return ResponseEntity.ok(productMasterService.getAll());
	}
	
	@GetMapping("/rule-product")
	public ResponseEntity<List<ProductMaster>> getRuleProductAll() {
		return ResponseEntity.ok(productMasterService.getRuleProductAll());
	}

	@GetMapping("/{id}")
	public ResponseEntity<ProductMaster> getById(@PathVariable Long id) {

		return productMasterService.getById(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
	}

	@PostMapping
	public Result<ProductMaster> create(@RequestBody ProductMaster productMaster) {
		return productMasterService.create(productMaster);

	}

	@PutMapping
	public Result<ProductMaster> update(@RequestBody ProductMaster productMaster) {
		return productMasterService.update(productMaster);
	
	}

	@DeleteMapping("/{id}")
	public Result<ProductMaster> delete(@PathVariable Long id) {
		return productMasterService.delete(id);

	}

	@PostMapping("/page")
	public ResponseEntity<Page<ProductMaster>> pageData(@RequestBody PageRequestData p) {
		return ResponseEntity.ok(productMasterService.pageData(p));
	}

	@GetMapping("/count")
	public ProductSummary count() {
		return productMasterService.count();
	}
	
	@PostMapping("/bulk/create")
	public ODataListResponse<ItemDto> bulkCreate(@RequestBody ODataListResponse<ItemDto> t){
		return productMasterService.bulkCreate(t);
		
	}
}
