package com.inspoworks.ats.api.masters.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.AssetAttributeDefinition;
import com.inspoworks.ats.api.masters.service.AssetAttributeDefinitionService;
import com.inspoworks.ats.api.model.Asset;

@RestController
@CrossOrigin
@RequestMapping("/rest/api/v1")
public class AssetAttributeDefinitionController {

    @Autowired
    private AssetAttributeDefinitionService service;

    @GetMapping("/attributeDefinitions")
    public List<AssetAttributeDefinition> findAll(
            @RequestParam(required = false) String categoryId,
            @RequestParam(required = false) String status) {
        return service.findAll(categoryId, status);
    }

    @GetMapping("/attributeDefinitions/active")
public List<AssetAttributeDefinition> findAllActive() {
    return service.findAll(null, "ACTIVE");
}
    @GetMapping("/attributeDefinitions/{id}")
    public AssetAttributeDefinition findById(@PathVariable String id) {
        return service.findById(id);
    }

    @PostMapping("/attributeDefinitions")
    @ResponseBody
    public Result<AssetAttributeDefinition> create(@RequestBody AssetAttributeDefinition body) {
        return service.create(body);
    }

    @PutMapping("/attributeDefinitions")
    @ResponseBody
    public Result<AssetAttributeDefinition> update(@RequestBody AssetAttributeDefinition body) {
        return service.update(body);
    }

    @DeleteMapping("/attributeDefinitions/{id}")
    @ResponseBody
    public Result<AssetAttributeDefinition> delete(@PathVariable String id) {
        return service.delete(id);
    }
    
    @PostMapping("/attributeDefinitions/page")
	public Page<AssetAttributeDefinition> attributeDefinitionsPagination(@RequestBody PageRequestData t) {

		return service.attributeDefinitionsPagination(t);
	}
}
