package com.inspoworks.ats.api.quality.controller;


import java.io.IOException;
import java.util.List;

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

import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.quality.ProductRules;
import com.inspoworks.ats.api.quality.ProductRulesPageResponse;
import com.inspoworks.ats.api.quality.service.ProductRulesExportService;
import com.inspoworks.ats.api.quality.service.ProductRulesService;
import com.inspoworks.ats.api.quantity.model.ProductSummary;

import jakarta.servlet.http.HttpServletResponse;

@RestController
@RequestMapping("/rest/api/v1/product-rules")
public class ProductRulesController {

    private final ProductRulesService service;
    
    private final ProductRulesExportService productRulesExportService;

    public ProductRulesController(ProductRulesService service,ProductRulesExportService productRulesExportService) {
        this.service = service;
        this.productRulesExportService=productRulesExportService;
    }

    
    @PostMapping("/bulk")
    public Result<List<ProductRules>> bulkSave(
            @RequestBody List<ProductRules> requests) {

       return service.bulkSave(requests);
    }

   
    @PutMapping("/bulk")
    public Result<List<ProductRules>> bulkUpdate(
            @RequestBody List<ProductRules> requests) {
        return service.bulkUpdate(requests);
    }


   
   @DeleteMapping("{productCode}")
public ResponseEntity<Result<ProductRules>> softDelete(@PathVariable String productCode) {
    return ResponseEntity.ok(service.softDelete(productCode));
}
   
    @PostMapping("/page")
    public ResponseEntity<ProductRulesPageResponse> pageData(
            @RequestBody PageRequestData p) {
        return ResponseEntity.ok(service.pageData(p));
    }

@GetMapping("/by-product/{productCode}")
public ResponseEntity<List<ProductRules>> getByProductCode(
        @PathVariable String productCode) {
    return ResponseEntity.ok(service.getByProductCode(productCode));
}

@GetMapping("/count")
public ProductSummary count() {
    return service.count();
}

@PostMapping("/export")
public void exportData( HttpServletResponse response,
        @RequestBody PageRequestData p) throws IOException {
     productRulesExportService.exportExcel(response,p.getSearch());
}

}