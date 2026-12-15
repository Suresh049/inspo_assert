package com.inspoworks.ats.api.quality.controller;


import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.quality.UnitMaster;
import com.inspoworks.ats.api.quality.service.UnitMasterService;
 
@RestController
@RequestMapping("/rest/api/v1/unit-master")
public class UnitMasterController {
 
    private final UnitMasterService service;
 
    public UnitMasterController(UnitMasterService service) {
        this.service      = service;
    }
 
    // GET /api/unit-master/page?page=0&size=10&search=&status=
    @PostMapping("/page")
    public Page<UnitMaster> getPage(@RequestBody PageRequestData p) {
        return service.getPage(p.getPage(), p.getSize(),p.getSearch());
    }
 
    // GET /api/unit-master/count
    @GetMapping("/count")
    public Map<String, Long> getCounts() {
        return service.getCounts();
    }
 
    // GET /api/unit-master/dropdown   — returns ["Kgs","Nos","Box",...]
    @GetMapping("/dropdown")
    public List<UnitMaster> getDropdown() {
        return service.getActiveUnitCodes();
    }
 
    // GET /api/unit-master/{id}
    @GetMapping("/{id}")
    public UnitMaster getById(@PathVariable Integer id) {
        return service.getById(id);
    }
 
  
 
    // POST /api/unit-master/sap/sync  — pull SAP → upsert local DB
    @GetMapping("/sap/sync")
    public Result<Map<String, Object>> syncFromSap() {
       return service.syncFromSap();
      
    }
}
