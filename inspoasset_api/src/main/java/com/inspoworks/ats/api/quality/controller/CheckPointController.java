package com.inspoworks.ats.api.quality.controller;


import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.dto.Result;
import com.inspoworks.ats.api.quality.CheckPoint;
import com.inspoworks.ats.api.quality.service.CheckPointService;
import com.inspoworks.ats.api.quantity.model.CheckPointSummary;

@RestController
@RequestMapping("/rest/api/v1/check-points")
public class CheckPointController {

    @Autowired
    private CheckPointService checkPointService;

    @GetMapping
    public ResponseEntity<List<CheckPoint>> getAll() {
        return ResponseEntity.ok(checkPointService.getAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<CheckPoint> getById(@PathVariable Integer id) {
        return checkPointService.getById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public Result<CheckPoint> create(@RequestBody CheckPoint checkPoint) {
        return checkPointService.save(checkPoint);
    }

    @PutMapping
    public Result<CheckPoint> update(@RequestBody CheckPoint checkPoint) {
        return checkPointService.update(checkPoint);
    }

    @DeleteMapping("/{id}")
    public Result<CheckPoint> delete(@PathVariable Integer id) {
    	
        return checkPointService.delete(id);
       
    }
    
    // @PostMapping("/page")
    // public Page<CheckPoint> pageData(@RequestBody PageRequestData d) {
    //     return checkPointService.pageData(d);
    // }
    @PostMapping("/page")
    public ResponseEntity<Page<CheckPoint>> pageData(@RequestBody PageRequestData d) {
        return ResponseEntity.ok(checkPointService.pageData(d));
    }
    @GetMapping("/count")
    public CheckPointSummary count() {
        return checkPointService.count();
    }
}
