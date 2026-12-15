package com.inspoworks.ats.api.quality.controller;

import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.quality.StockTransferLog;
import com.inspoworks.ats.api.quality.service.StockTransferLogService;

@RestController
@RequestMapping("/rest/api/v1/stock-transfer-log")
@CrossOrigin("*")
public class StockTransferLogController {

    private final StockTransferLogService service;

    public StockTransferLogController(StockTransferLogService service) {
        this.service = service;
    }

    @PostMapping("/page")
    public Page<StockTransferLog> getPage(@RequestBody PageRequestData req) {
        return service.getPage(req);
    }

    @GetMapping("/{id}")
    public StockTransferLog getById(@PathVariable Long id) {
        return service.getById(id);
    }
}
