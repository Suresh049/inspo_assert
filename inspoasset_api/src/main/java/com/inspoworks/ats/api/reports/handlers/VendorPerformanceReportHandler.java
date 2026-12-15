package com.inspoworks.ats.api.reports.handlers;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.inspoworks.ats.api.masters.model.Contract;
import com.inspoworks.ats.api.masters.model.Vendor;
import com.inspoworks.ats.api.masters.service.ContractService;
import com.inspoworks.ats.api.masters.service.VendorService;
import com.inspoworks.ats.api.reports.ReportHandler;
import com.inspoworks.ats.api.reports.dto.ReportFilterDto;
import com.inspoworks.ats.api.reports.dto.ReportResult;

@Component
public class VendorPerformanceReportHandler implements ReportHandler {

    private final VendorService vendorService;
    private final ContractService contractService;

    public VendorPerformanceReportHandler(VendorService vendorService, ContractService contractService) {
        this.vendorService = vendorService;
        this.contractService = contractService;
    }

    @Override
    public String getReportType() {
        return "VENDOR_PERFORMANCE";
    }

    @Override
    public ReportResult generate(ReportFilterDto filter) {
        List<Vendor> vendors = vendorService.findAll();
        if (vendors == null) vendors = new ArrayList<>();
        List<Contract> contracts = contractService.findAll();
        if (contracts == null) contracts = new ArrayList<>();

        List<Map<String, Object>> data = new ArrayList<>();
        for (Vendor v : vendors) {
            List<Contract> vc = contracts.stream().filter(c -> v.getVendorId().equals(c.getVendor())).collect(Collectors.toList());
            double totalContractValue = 0;
            for (Contract c : vc) {
                if (c.getCost() != null && !c.getCost().isEmpty()) {
                    try { totalContractValue += Double.parseDouble(c.getCost()); } catch (NumberFormatException ignored) {}
                }
            }
            int count = vc.size();
            Map<String, Object> row = new HashMap<>();
            row.put("vendorId", v.getVendorId());
            row.put("vendorName", v.getName());
            row.put("totalPurchases", totalContractValue);
            row.put("purchaseCount", count);
            row.put("averagePurchaseValue", count > 0 ? totalContractValue / count : 0);
            row.put("lastPurchaseDate", vc.isEmpty() ? null : vc.get(0).getFromDate());
            row.put("contractsCount", count);
            row.put("totalContractValue", totalContractValue);
            data.add(row);
        }

        double totalPurchases = data.stream().mapToDouble(r -> ((Number) r.get("totalPurchases")).doubleValue()).sum();
        int totalCount = data.stream().mapToInt(r -> ((Number) r.get("purchaseCount")).intValue()).sum();
        Map<String, Object> summary = new HashMap<>();
        summary.put("totalRecords", data.size());
        summary.put("totalPurchases", totalPurchases);
        summary.put("totalPurchaseCount", totalCount);
        summary.put("totalContractValue", totalPurchases);
        summary.put("averagePurchaseValue", data.isEmpty() ? 0 : totalPurchases / data.size());

        ReportResult result = new ReportResult();
        result.setReportType(getReportType());
        result.setTitle("Vendor Performance Report");
        result.setGeneratedDate(Instant.now());
        result.setFilter(filter);
        result.setData(data);
        result.setSummary(summary);
        return result;
    }
}
