package com.inspoworks.ats.api.quality.controller;

import java.util.List;

import org.springframework.web.bind.annotation.*;

import com.inspoworks.ats.api.almaha.ODataListResponse;
import com.inspoworks.ats.api.almaha.WarehouseDto;
import com.inspoworks.ats.api.dto.Result;
import com.inspoworks.ats.api.quality.WarehouseMaster;
import com.inspoworks.ats.api.quality.service.WarehouseMasterService;


@RestController
@RequestMapping("/rest/api/v1/warehouse")
@CrossOrigin("*")
public class WarehouseMasterController {

    private final WarehouseMasterService service;

    public WarehouseMasterController(WarehouseMasterService service) {
        this.service = service;
    }

    @GetMapping
    public List<WarehouseMaster> getAll() {
        return service.getAll();
    }

    @GetMapping("/{id}")
    public WarehouseMaster getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @PostMapping
    public WarehouseMaster create(@RequestBody WarehouseMaster warehouse) {
        return service.save(warehouse);
    }

    @PutMapping("/{id}")
    public WarehouseMaster update(
            @PathVariable Long id,
            @RequestBody WarehouseMaster warehouse) {
        return service.update(id, warehouse);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
    
    @GetMapping("/fetch/sap")
    public Result<List<WarehouseDto>> getAllSapWarehouse() {
        return service.getAllSapWarehouse();
    }
    
    @PostMapping("/bulk/create")
    public Result<ODataListResponse<WarehouseDto>> bulkCreate(@RequestBody ODataListResponse<WarehouseDto> t) {
        return service.bulkCreate(t);
    }
}
