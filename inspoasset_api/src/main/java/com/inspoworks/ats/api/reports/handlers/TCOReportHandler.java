package com.inspoworks.ats.api.reports.handlers;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.inspoworks.ats.api.model.Asset;
import com.inspoworks.ats.api.masters.model.Depreciation;
import com.inspoworks.ats.api.reports.ReportHandler;
import com.inspoworks.ats.api.reports.dto.ReportFilterDto;
import com.inspoworks.ats.api.reports.dto.ReportResult;
import com.inspoworks.ats.api.service.AssetService;
import com.inspoworks.ats.api.masters.repository.DepreciationRepository;

@Component
public class TCOReportHandler implements ReportHandler {

    private final AssetService assetService;
    private final DepreciationRepository depreciationRepository;

    public TCOReportHandler(AssetService assetService, DepreciationRepository depreciationRepository) {
        this.assetService = assetService;
        this.depreciationRepository = depreciationRepository;
    }

    @Override
    public String getReportType() {
        return "TCO_REPORT";
    }

    @Override
    public ReportResult generate(ReportFilterDto filter) {
        List<Asset> assets = assetService.findAll();
        if (assets == null) assets = new ArrayList<>();
        if (filter.getCategoryId() != null && !filter.getCategoryId().isBlank()) {
            assets = assets.stream().filter(a -> filter.getCategoryId().equals(a.getCategory())).collect(Collectors.toList());
        }

        List<Map<String, Object>> data = new ArrayList<>();
        for (Asset a : assets) {
            List<Depreciation> depList = depreciationRepository.findByAssetId(a.getAssetId());
            double depTotal = 0;
            if (depList != null) {
                for (Depreciation d : depList) {
                    if (d.getDepreciation() != null) depTotal += d.getDepreciation().doubleValue();
                }
            }
            int purchaseCost = a.getCost() != null ? a.getCost() : 0;
            double maintenanceCost = 0;
            double totalTCO = purchaseCost + maintenanceCost + depTotal;
            Map<String, Object> row = new HashMap<>();
            row.put("assetId", a.getAssetId());
            row.put("assetName", a.getAssetName() != null ? a.getAssetName() : "");
            row.put("purchaseCost", purchaseCost);
            row.put("maintenanceCost", maintenanceCost);
            row.put("depreciation", depTotal);
            row.put("totalTCO", totalTCO);
            row.put("category", a.getCategory() != null ? a.getCategory() : "");
            data.add(row);
        }

        double totalTCO = data.stream().mapToDouble(r -> ((Number) r.get("totalTCO")).doubleValue()).sum();
        double totalPurchase = data.stream().mapToDouble(r -> ((Number) r.get("purchaseCost")).doubleValue()).sum();
        double totalMaint = data.stream().mapToDouble(r -> ((Number) r.get("maintenanceCost")).doubleValue()).sum();
        double totalDep = data.stream().mapToDouble(r -> ((Number) r.get("depreciation")).doubleValue()).sum();
        Map<String, Object> summary = new HashMap<>();
        summary.put("totalRecords", data.size());
        summary.put("totalTCO", totalTCO);
        summary.put("totalPurchaseCost", totalPurchase);
        summary.put("totalMaintenanceCost", totalMaint);
        summary.put("totalDepreciation", totalDep);
        summary.put("averageTCO", data.isEmpty() ? 0 : totalTCO / data.size());

        ReportResult result = new ReportResult();
        result.setReportType(getReportType());
        result.setTitle("Total Cost of Ownership Report");
        result.setGeneratedDate(Instant.now());
        result.setFilter(filter);
        result.setData(data);
        result.setSummary(summary);
        return result;
    }
}
