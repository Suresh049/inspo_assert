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

import com.inspoworks.ats.api.model.Asset;
import com.inspoworks.ats.api.reports.ReportHandler;
import com.inspoworks.ats.api.reports.dto.ReportFilterDto;
import com.inspoworks.ats.api.reports.dto.ReportResult;
import com.inspoworks.ats.api.service.AssetService;

@Component
public class AssetInventoryReportHandler implements ReportHandler {

    private final AssetService assetService;

    public AssetInventoryReportHandler(AssetService assetService) {
        this.assetService = assetService;
    }

    @Override
    public String getReportType() {
        return "ASSET_INVENTORY";
    }

    @Override
    public ReportResult generate(ReportFilterDto filter) {
        List<Asset> assets = assetService.findAll();
        if (assets == null) {
            assets = new ArrayList<>();
        }

        // Apply filters in memory
        if (filter.getCategoryId() != null && !filter.getCategoryId().isBlank()) {
            assets = assets.stream().filter(a -> filter.getCategoryId().equals(a.getCategory())).collect(Collectors.toList());
        }
        if (filter.getSiteId() != null && !filter.getSiteId().isBlank()) {
            assets = assets.stream().filter(a -> filter.getSiteId().equals(a.getSite())).collect(Collectors.toList());
        }
        if (filter.getDepartmentId() != null && !filter.getDepartmentId().isBlank()) {
            assets = assets.stream().filter(a -> filter.getDepartmentId().equals(a.getDepartment())).collect(Collectors.toList());
        }
        if (filter.getStatus() != null && !filter.getStatus().isBlank()) {
            assets = assets.stream().filter(a -> filter.getStatus().equals(a.getAssetState())).collect(Collectors.toList());
        }

        List<Map<String, Object>> data = new ArrayList<>();
        for (Asset a : assets) {
            Map<String, Object> row = new HashMap<>();
            row.put("assetId", a.getAssetId());
            row.put("assetName", a.getAssetName() != null ? a.getAssetName() : "");
            row.put("category", a.getCategory() != null ? a.getCategory() : "");
            row.put("status", a.getAssetState() != null ? a.getAssetState() : "");
            String location = buildLocation(a.getSite(), a.getBuilding(), a.getRoom());
            row.put("location", location);
            row.put("site", a.getSite() != null ? a.getSite() : "");
            row.put("building", a.getBuilding() != null ? a.getBuilding() : "");
            row.put("room", a.getRoom() != null ? a.getRoom() : "");
            row.put("department", a.getDepartment() != null ? a.getDepartment() : "");
            row.put("assignedTo", a.getAssignedTo() != null ? a.getAssignedTo() : "");
            int cost = a.getCost() != null ? a.getCost() : 0;
            row.put("purchaseCost", cost);
            row.put("currentValue", cost);
            row.put("purchaseDate", toDate(a.getPurchasedOn()));
            data.add(row);
        }

        Map<String, Object> summary = new HashMap<>();
        summary.put("totalRecords", data.size());
        double totalValue = data.stream().mapToDouble(r -> ((Number) r.getOrDefault("currentValue", 0)).doubleValue()).sum();
        summary.put("totalValue", totalValue);
        summary.put("averageValue", data.isEmpty() ? 0 : totalValue / data.size());
        summary.put("minValue", data.stream().mapToDouble(r -> ((Number) r.getOrDefault("currentValue", 0)).doubleValue()).min().orElse(0));
        summary.put("maxValue", data.stream().mapToDouble(r -> ((Number) r.getOrDefault("currentValue", 0)).doubleValue()).max().orElse(0));

        ReportResult result = new ReportResult();
        result.setReportType(getReportType());
        result.setTitle("Asset Inventory Report");
        result.setGeneratedDate(Instant.now());
        result.setFilter(filter);
        result.setData(data);
        result.setSummary(summary);
        return result;
    }

    private static String buildLocation(String site, String building, String room) {
        StringBuilder sb = new StringBuilder();
        if (site != null && !site.isEmpty()) sb.append(site);
        if (building != null && !building.isEmpty()) { if (sb.length() > 0) sb.append(", "); sb.append(building); }
        if (room != null && !room.isEmpty()) { if (sb.length() > 0) sb.append(", "); sb.append(room); }
        return sb.toString();
    }

    private static Date toDate(LocalDateTime ldt) {
        if (ldt == null) return null;
        return Date.from(ldt.atZone(ZoneId.systemDefault()).toInstant());
    }
}
