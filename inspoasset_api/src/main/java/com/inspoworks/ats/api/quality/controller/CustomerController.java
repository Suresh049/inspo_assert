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

import com.inspoworks.ats.api.almaha.BusinessPartnerDto;
import com.inspoworks.ats.api.almaha.ODataListResponse;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.dto.Result;
import com.inspoworks.ats.api.quality.Customer;
import com.inspoworks.ats.api.quality.service.CustomerService;
import com.inspoworks.ats.api.quantity.model.CustomerSummary;

@RestController
@RequestMapping("/rest/api/v1")
public class CustomerController {

	@Autowired
	private CustomerService service;

	@PostMapping("/customer")
	public ResponseEntity<Result<Customer>> create(@RequestBody Customer t) {
		Result<Customer> result = service.create(t);
		if ("0000".equals(result.getCode())) {
			return ResponseEntity.status(HttpStatus.CREATED).body(result);
		}
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(result);
	}

	@PutMapping("/customer/{id}")
	public ResponseEntity<Result<Customer>> update(@PathVariable Long id, @RequestBody Customer t) {
		Result<Customer> result = service.update(id, t);
		if ("0000".equals(result.getCode())) {
			return ResponseEntity.ok(result);
		}
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(result);
	}

	@GetMapping("/customer/{id}")
	public Result<Customer> getById(@PathVariable Long id) {
		return service.getById(id);
	}

	@PostMapping("/customer/page")
	public ResponseEntity<Page<Customer>> getAll(@RequestBody PageRequestData d) {
		return ResponseEntity.ok(service.getAll(d));
	}

	@DeleteMapping("/customer/{id}")
	public ResponseEntity<Result<Customer>> delete(@PathVariable Long id) {
		Result<Customer> result = service.delete(id);
		if ("0000".equals(result.getCode())) {
			return ResponseEntity.ok(result);
		}
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(result);
	}

	@GetMapping("/customer-count")
	public CustomerSummary count() {
		return service.count();
	}

	@PostMapping("/customer/bulk/create")
	public ODataListResponse<BusinessPartnerDto> bulkCreate(@RequestBody ODataListResponse<BusinessPartnerDto> d) {
		return service.bulkCreate(d);
	}
	
	@GetMapping("/customer")
	public List<Customer> getFindAll() {
		return service.getFindAll();
	}
}
