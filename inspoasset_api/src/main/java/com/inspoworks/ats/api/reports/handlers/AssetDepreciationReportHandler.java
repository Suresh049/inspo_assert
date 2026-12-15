package com.inspoworks.ats.api.reports.handlers;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.inspoworks.ats.api.model.Asset;
import com.inspoworks.ats.api.masters.model.Depreciation;
import com.inspoworks.ats.api.reports.ReportHandler;
import com.inspoworks.ats.api.reports.dto.ReportFilterDto;
import com.inspoworks.ats.api.reports.dto.ReportResult;
import com.inspoworks.ats.api.service.AssetService;
import com.inspoworks.ats.api.masters.repository.DepreciationRepository;

@Component
public class AssetDepreciationReportHandler implements ReportHandler {

    private final AssetService assetService;
    private final DepreciationRepository depreciationRepository;

    public AssetDepreciationReportHandler(AssetService assetService, DepreciationRepository depreciationRepository) {
        this.assetService = assetService;
        this.depreciationRepository = depreciationRepository;
    }

    @Override
    public String getReportType() {
        return "ASSET_DEPRECIATION";
    }

    @Override
    public ReportResult generate(ReportFilterDto filter) {
        List<Asset> assets = assetService.findAll();
        if (assets == null) assets = new ArrayList<>();

        List<Map<String, Object>> data = new ArrayList<>();
        for (Asset a : assets) {
            List<Depreciation> depList = depreciationRepository.findByAssetId(a.getAssetId());
            double depAmount = 0;
            double bookValue = a.getCost() != null ? a.getCost().doubleValue() : 0;
            String depDate = null;
            if (depList != null && !depList.isEmpty()) {
                for (Depreciation d : depList) {
                    if (d.getDepreciation() != null) depAmount += d.getDepreciation().doubleValue();
                }
                bookValue = depList.get(depList.size() - 1).getAssetValue() != null ? depList.get(depList.size() - 1).getAssetValue().doubleValue() : bookValue - depAmount;
                if (depList.get(depList.size() - 1).getYear() != null) depDate = depList.get(depList.size() - 1).getYear() + "-01-01";
            }
            int purchaseCost = a.getCost() != null ? a.getCost() : 0;
            Map<String, Object> row = new HashMap<>();
            row.put("assetId", a.getAssetId());
            row.put("assetName", a.getAssetName() != null ? a.getAssetName() : "");
            row.put("purchaseCost", purchaseCost);
            row.put("depreciationMethod", a.getDepreciationMethod() != null ? a.getDepreciationMethod() : "Straight Line");
            row.put("depreciationAmount", depAmount);
            row.put("bookValue", bookValue);
            row.put("depreciationDate", depDate);
            row.put("category", a.getCategory() != null ? a.getCategory() : "");
            data.add(row);
        }

        double totalValue = data.stream().mapToDouble(r -> ((Number) r.getOrDefault("purchaseCost", 0)).doubleValue()).sum();
        double totalDep = data.stream().mapToDouble(r -> ((Number) r.getOrDefault("depreciationAmount", 0)).doubleValue()).sum();
        double totalBook = data.stream().mapToDouble(r -> ((Number) r.getOrDefault("bookValue", 0)).doubleValue()).sum();
        Map<String, Object> summary = new HashMap<>();
        summary.put("totalRecords", data.size());
        summary.put("totalValue", totalValue);
        summary.put("totalDepreciation", totalDep);
        summary.put("totalBookValue", totalBook);
        summary.put("averageValue", data.isEmpty() ? 0 : totalValue / data.size());

        ReportResult result = new ReportResult();
        result.setReportType(getReportType());
        result.setTitle("Asset Depreciation Report");
        result.setGeneratedDate(Instant.now());
        result.setFilter(filter);
        result.setData(data);
        result.setSummary(summary);
        return result;
    }
}
