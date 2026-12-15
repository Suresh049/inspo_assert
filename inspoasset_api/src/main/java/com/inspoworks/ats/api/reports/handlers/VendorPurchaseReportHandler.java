package com.inspoworks.ats.api.reports.handlers;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.inspoworks.ats.api.masters.service.VendorService;
import com.inspoworks.ats.api.model.Asset;
import com.inspoworks.ats.api.reports.ReportHandler;
import com.inspoworks.ats.api.reports.dto.ReportFilterDto;
import com.inspoworks.ats.api.reports.dto.ReportResult;
import com.inspoworks.ats.api.service.AssetService;

@Component
public class VendorPurchaseReportHandler implements ReportHandler {

    private final AssetService assetService;
    private final VendorService vendorService;

    public VendorPurchaseReportHandler(AssetService assetService, VendorService vendorService) {
        this.assetService = assetService;
        this.vendorService = vendorService;
    }

    @Override
    public String getReportType() {
        return "VENDOR_PURCHASE";
    }

    @Override
    public ReportResult generate(ReportFilterDto filter) {
        List<Asset> assets = assetService.findAll();
        if (assets == null) assets = new ArrayList<>();
        if (filter.getVendorId() != null && !filter.getVendorId().isBlank()) {
            assets = assets.stream().filter(a -> filter.getVendorId().equals(a.getVendor())).collect(Collectors.toList());
        }

        List<Map<String, Object>> data = new ArrayList<>();
        for (Asset a : assets) {
            Map<String, Object> row = new HashMap<>();
            row.put("purchaseId", a.getAssetId());
            row.put("vendorId", a.getVendor());
            row.put("vendorName", a.getVendor() != null ? a.getVendor() : "");
            row.put("assetId", a.getAssetId());
            row.put("assetName", a.getAssetName());
            row.put("purchaseDate", toDate(a.getPurchasedOn()));
            row.put("purchaseCost", a.getCost() != null ? a.getCost() : 0);
            row.put("category", a.getCategory());
            data.add(row);
        }

        double totalValue = data.stream().mapToDouble(r -> ((Number) r.get("purchaseCost")).doubleValue()).sum();
        Map<String, Object> summary = new HashMap<>();
        summary.put("totalRecords", data.size());
        summary.put("totalPurchaseValue", totalValue);
        summary.put("averagePurchaseValue", data.isEmpty() ? 0 : totalValue / data.size());
        summary.put("uniqueVendors", data.stream().map(r -> r.get("vendorId")).distinct().count());

        ReportResult result = new ReportResult();
        result.setReportType(getReportType());
        result.setTitle("Vendor Purchase History Report");
        result.setGeneratedDate(Instant.now());
        result.setFilter(filter);
        result.setData(data);
        result.setSummary(summary);
        return result;
    }

    private static Date toDate(LocalDateTime ldt) {
        if (ldt == null) return null;
        return Date.from(ldt.atZone(ZoneId.systemDefault()).toInstant());
    }
}
