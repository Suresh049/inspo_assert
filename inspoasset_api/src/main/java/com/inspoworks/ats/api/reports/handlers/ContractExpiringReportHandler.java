package com.inspoworks.ats.api.reports.handlers;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.inspoworks.ats.api.masters.model.Contract;
import com.inspoworks.ats.api.masters.service.ContractService;
import com.inspoworks.ats.api.reports.ReportHandler;
import com.inspoworks.ats.api.reports.dto.ReportFilterDto;
import com.inspoworks.ats.api.reports.dto.ReportResult;

@Component
public class ContractExpiringReportHandler implements ReportHandler {

    private final ContractService contractService;

    public ContractExpiringReportHandler(ContractService contractService) {
        this.contractService = contractService;
    }

    @Override
    public String getReportType() {
        return "CONTRACT_EXPIRING";
    }

    @Override
    public ReportResult generate(ReportFilterDto filter) {
        List<Contract> contracts = contractService.findAll();
        if (contracts == null) contracts = new ArrayList<>();
        long now = System.currentTimeMillis();
        List<Contract> expiring = contracts.stream()
            .filter(c -> c.getToDate() != null)
            .filter(c -> {
                long days = TimeUnit.MILLISECONDS.toDays(c.getToDate().getTime() - now);
                return days >= 0 && days <= 90;
            })
            .collect(Collectors.toList());

        List<Map<String, Object>> data = new ArrayList<>();
        for (Contract c : expiring) {
            Map<String, Object> row = new HashMap<>();
            long daysUntilExpiry = TimeUnit.MILLISECONDS.toDays(c.getToDate().getTime() - now);
            double costVal = 0;
            if (c.getCost() != null && !c.getCost().isEmpty()) {
                try { costVal = Double.parseDouble(c.getCost()); } catch (NumberFormatException ignored) {}
            }
            row.put("contractId", c.getId());
            row.put("contractName", c.getName());
            row.put("contractNumber", c.getId());
            row.put("vendor", c.getVendor());
            row.put("startDate", c.getFromDate());
            row.put("endDate", c.getToDate());
            row.put("validityDate", c.getToDate());
            row.put("status", c.getStatus());
            row.put("cost", costVal);
            row.put("renewalRule", c.isRenewed() ? "Renewable" : "Non-Renewable");
            row.put("daysUntilExpiry", (int) daysUntilExpiry);
            row.put("category", c.getType());
            data.add(row);
        }

        Map<String, Object> summary = new HashMap<>();
        summary.put("totalRecords", data.size());
        summary.put("expiring30Days", data.stream().filter(r -> ((Number) r.get("daysUntilExpiry")).intValue() <= 30).count());
        summary.put("expiring60Days", data.stream().filter(r -> { int d = ((Number) r.get("daysUntilExpiry")).intValue(); return d > 30 && d <= 60; }).count());
        summary.put("expiring90Days", data.stream().filter(r -> { int d = ((Number) r.get("daysUntilExpiry")).intValue(); return d > 60 && d <= 90; }).count());
        summary.put("totalValue", data.stream().mapToDouble(r -> ((Number) r.get("cost")).doubleValue()).sum());

        ReportResult result = new ReportResult();
        result.setReportType(getReportType());
        result.setTitle("Expiring Contracts Report");
        result.setGeneratedDate(Instant.now());
        result.setFilter(filter);
        result.setData(data);
        result.setSummary(summary);
        return result;
    }
}
