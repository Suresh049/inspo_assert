package com.inspoworks.ats.api.masters.controller;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;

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
import org.springframework.web.multipart.MultipartFile;

import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.Site;
import com.inspoworks.ats.api.masters.service.SiteService;
import com.inspoworks.ats.api.model.Asset;


@Controller
public class SiteController implements BaseCrudController<Site, String>{
	
	@Autowired
	private SiteService siteService;

	
	@GetMapping("/sites")
	@Override
	public Iterable<Site> findAll() {
		return siteService.findAll();
	}

	@GetMapping("/site/{id}")
	@Override
	public Site findById(@PathVariable String id) {
		return siteService.findById(id);
	}

	@PostMapping("/site")
	@Override
	public Result<Site> create(@RequestBody Site t) {
		return siteService.create(t);
	}

	@PutMapping("/site")
	@Override
	public Result<Site> update(@RequestBody Site t) {
		return siteService.update(t);
	}

	@DeleteMapping("/site/{id}")
	@Override
	public Result<Site> delete(@PathVariable String id) {
		return siteService.delete(id);
	}
	
	@PostMapping("/site/fileReader/{sheetIndex}")
	public List<Site> fileReader(@RequestPart(name = "file" , required = true) 
	MultipartFile file , @PathVariable String sheetIndex) throws FileNotFoundException, IOException {
		if(!file.getOriginalFilename().endsWith(".xlsx")) {
			return Arrays.asList(new Site());
		}
			return siteService.fileReader(file , sheetIndex);
	}
	@PostMapping("/site/page")
	public Page<Site> sitePagination(@RequestBody PageRequestData t) {

		return siteService.sitePagination(t);
	}

	
	@GetMapping("/sites-list")
	 public List<Site> findAllSites() {
	        return siteService.findAllSites();
	
	}
	
}
