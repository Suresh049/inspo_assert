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
public class ContractStatusReportHandler implements ReportHandler {

    private final ContractService contractService;

    public ContractStatusReportHandler(ContractService contractService) {
        this.contractService = contractService;
    }

    @Override
    public String getReportType() {
        return "CONTRACT_STATUS";
    }

    @Override
    public ReportResult generate(ReportFilterDto filter) {
        List<Contract> contracts = contractService.findAll();
        if (contracts == null) {
            contracts = new ArrayList<>();
        }

        if (filter.getVendorId() != null && !filter.getVendorId().isBlank()) {
            contracts = contracts.stream().filter(c -> filter.getVendorId().equals(c.getVendor())).collect(Collectors.toList());
        }
        if (filter.getStatus() != null && !filter.getStatus().isBlank()) {
            contracts = contracts.stream().filter(c -> filter.getStatus().equals(c.getStatus())).collect(Collectors.toList());
        }

        List<Map<String, Object>> data = new ArrayList<>();
        long now = System.currentTimeMillis();
        for (Contract c : contracts) {
            Map<String, Object> row = new HashMap<>();
            row.put("contractId", c.getId());
            row.put("contractName", c.getName() != null ? c.getName() : "");
            row.put("contractNumber", c.getId() != null ? c.getId() : "");
            row.put("vendor", c.getVendor() != null ? c.getVendor() : "");
            row.put("startDate", c.getFromDate());
            row.put("endDate", c.getToDate());
            row.put("validityDate", c.getToDate());
            row.put("status", c.getStatus() != null ? c.getStatus() : "");
            double costVal = 0;
            if (c.getCost() != null && !c.getCost().isEmpty()) {
                try {
                    costVal = Double.parseDouble(c.getCost());
                } catch (NumberFormatException ignored) {}
            }
            row.put("cost", costVal);
            row.put("renewalRule", c.isRenewed() ? "Renewable" : "Non-Renewable");
            long daysUntilExpiry = daysBetween(now, c.getToDate());
            row.put("daysUntilExpiry", (int) daysUntilExpiry);
            row.put("category", c.getType() != null ? c.getType() : "");
            data.add(row);
        }

        Map<String, Object> summary = new HashMap<>();
        summary.put("totalRecords", data.size());
        summary.put("activeContracts", data.stream().filter(r -> "ACTIVE".equalsIgnoreCase((String) r.get("status"))).count());
        summary.put("expiringContracts", data.stream().filter(r -> {
            Number d = (Number) r.get("daysUntilExpiry");
            if (d == null) return false;
            int days = d.intValue();
            return days >= 0 && days <= 30;
        }).count());
        summary.put("expiredContracts", data.stream().filter(r -> "EXPIRED".equalsIgnoreCase((String) r.get("status"))).count());
        double totalValue = data.stream().mapToDouble(r -> ((Number) r.getOrDefault("cost", 0)).doubleValue()).sum();
        summary.put("totalValue", totalValue);

        ReportResult result = new ReportResult();
        result.setReportType(getReportType());
        result.setTitle("Contract Status Report");
        result.setGeneratedDate(Instant.now());
        result.setFilter(filter);
        result.setData(data);
        result.setSummary(summary);
        return result;
    }

    private static long daysBetween(long nowMs, java.util.Date endDate) {
        if (endDate == null) return 0;
        long diff = endDate.getTime() - nowMs;
        return TimeUnit.MILLISECONDS.toDays(diff);
    }
}
