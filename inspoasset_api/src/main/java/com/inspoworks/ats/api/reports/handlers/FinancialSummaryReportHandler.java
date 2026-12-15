package com.inspoworks.ats.api.reports.handlers;

import java.time.Instant;
import java.util.ArrayList;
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
public class FinancialSummaryReportHandler implements ReportHandler {

    private final AssetService assetService;

    public FinancialSummaryReportHandler(AssetService assetService) {
        this.assetService = assetService;
    }

    @Override
    public String getReportType() {
        return "FINANCIAL_SUMMARY";
    }

    @Override
    public ReportResult generate(ReportFilterDto filter) {
        List<Asset> assets = assetService.findAll();
        if (assets == null) assets = new ArrayList<>();
        if (filter.getCategoryId() != null && !filter.getCategoryId().isBlank()) {
            assets = assets.stream().filter(a -> filter.getCategoryId().equals(a.getCategory())).collect(Collectors.toList());
        }

        Map<String, List<Asset>> byCategory = assets.stream().collect(Collectors.groupingBy(a -> a.getCategory() != null ? a.getCategory() : "Uncategorized"));
        List<Map<String, Object>> data = new ArrayList<>();
        double totalValue = 0;
        for (Map.Entry<String, List<Asset>> e : byCategory.entrySet()) {
            List<Asset> list = e.getValue();
            double catValue = list.stream().mapToDouble(a -> a.getCost() != null ? a.getCost() : 0).sum();
            totalValue += catValue;
            Map<String, Object> row = new HashMap<>();
            row.put("category", e.getKey());
            row.put("count", list.size());
            row.put("totalValue", catValue);
            row.put("averageValue", list.isEmpty() ? 0 : catValue / list.size());
            row.put("depreciation", 0);
            data.add(row);
        }

        Map<String, Object> summary = new HashMap<>();
        summary.put("totalAssets", assets.size());
        summary.put("totalValue", totalValue);
        summary.put("netValue", totalValue);
        summary.put("depreciationValue", 0);
        summary.put("currentFiscalYearValue", totalValue);

        ReportResult result = new ReportResult();
        result.setReportType(getReportType());
        result.setTitle("Financial Summary Report");
        result.setGeneratedDate(Instant.now());
        result.setFilter(filter);
        result.setData(data);
        result.setSummary(summary);
        return result;
    }
}
