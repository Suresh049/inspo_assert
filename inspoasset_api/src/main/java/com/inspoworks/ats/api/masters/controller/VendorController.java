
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

import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.Vendor;
import com.inspoworks.ats.api.masters.service.VendorService;
import com.inspoworks.ats.api.model.Asset;


@Controller
public class VendorController implements BaseCrudController<Vendor, String> {
	
	@Autowired
	private VendorService service;

	@GetMapping("/vendors")
	@Override
	public Iterable<Vendor> findAll() {
		return service.findAll();
	}

	@GetMapping("/vendor/{id}")
	@Override
	public Vendor findById(@PathVariable String id) {
		return service.findById(id);
	}

	@PostMapping("/vendor")
	@Override
	public Result<Vendor> create(@RequestBody Vendor t) {
		return service.create(t);
	}

	@PutMapping("/vendor")
	@Override
	public Result<Vendor> update(@RequestBody Vendor t) {
		return service.update(t);
	}

	@DeleteMapping("/vendor/{id}")
	@Override
	public Result<Vendor> delete(@PathVariable String id) {
		return service.delete(id);
	}

	@GetMapping("/vendor-details/{contractId}")
	public Vendor findVendorDetails(@PathVariable String contractId) {
		return service.findVendorDetails(contractId);
	}
	@PostMapping("/vendor/page")
	public Page<Vendor> vendorPagination(@RequestBody PageRequestData t) {

		return service.vendorPagination(t);
	}
}
