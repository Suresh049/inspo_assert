//package com.inspoworks.ats.api.reports.handlers;
//
//import java.time.Instant;
//import java.util.ArrayList;
//import java.util.HashMap;
//import java.util.Map;
//
//import org.springframework.stereotype.Component;
//
//import com.inspoworks.ats.api.reports.ReportHandler;
//import com.inspoworks.ats.api.reports.dto.ReportFilterDto;
//import com.inspoworks.ats.api.reports.dto.ReportResult;
//
//@Component
//public class AssetPipelineReportHandler implements ReportHandler {
//
//    @Override
//    public String getReportType() {
//        return "ASSET_PIPELINE";
//    }
//
//    @Override
//    public ReportResult generate(ReportFilterDto filter) {
//        ReportResult result = new ReportResult();
//        result.setReportType(getReportType());
//        result.setTitle("Asset Pipeline Dashboard");
//        result.setGeneratedDate(Instant.now());
//        result.setFilter(filter);
//        result.setData(new ArrayList<>());
//        Map<String, Object> summary = new HashMap<>();
//        summary.put("totalRecords", 0);
//        summary.put("inPipeline", 0);
//        summary.put("totalValue", 0);
//        result.setSummary(summary);
//        return result;
//    }
//}
package com.inspoworks.ats.api.reports.handlers;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.inspoworks.ats.api.model.Asset;
import com.inspoworks.ats.api.masters.model.AssetHistory;
import com.inspoworks.ats.api.masters.repository.AssetHistoryRepository;
import com.inspoworks.ats.api.reports.ReportHandler;
import com.inspoworks.ats.api.reports.dto.ReportFilterDto;
import com.inspoworks.ats.api.reports.dto.ReportResult;
import com.inspoworks.ats.api.repository.AssetRepository;

@Component
public class AssetPipelineReportHandler implements ReportHandler {

    @Autowired
    private AssetRepository assetRepository;

    @Autowired
    private AssetHistoryRepository assetHistoryRepository;

    @Override
  public String getReportType() {
      return "ASSET_PIPELINE";
  }
    @Override
    public ReportResult generate(ReportFilterDto filter) {
        ReportResult result = new ReportResult();
        result.setReportType(getReportType());
        result.setTitle("Asset Pipeline Dashboard");
        result.setGeneratedDate(Instant.now());
        result.setFilter(filter);

      //  String search = filter.getSearch() != null ? filter.getSearch().trim().toLowerCase() : "";
        String status = filter.getStatus() != null ? filter.getStatus().trim() : "";
        LocalDate startDate = filter.getStartDate() != null && !filter.getStartDate().isBlank()
                ? LocalDate.parse(filter.getStartDate())
                : null;

        LocalDate endDate = filter.getEndDate() != null && !filter.getEndDate().isBlank()
                ? LocalDate.parse(filter.getEndDate())
                : null;

        List<Asset> allAssets = assetRepository.findAll();
        List<AssetHistory> allHistory = assetHistoryRepository.findAll();

        // Group history events by assetId for the join
        Map<String, List<AssetHistory>> historyByAsset = allHistory.stream()
                .filter(h -> h.getAssetId() != null)
                .collect(Collectors.groupingBy(AssetHistory::getAssetId));

        List<Map<String, Object>> rows = new ArrayList<>();
        int assetsWithHistory = 0;
        int totalEvents = 0;

        for (Asset asset : allAssets) {

            if (!status.isEmpty() && !status.equalsIgnoreCase(asset.getLifecycleStatus())) continue;

//            if (!search.isEmpty()) {
//                boolean matches = (asset.getAssetId() != null && asset.getAssetId().toLowerCase().contains(search))
//                        || (asset.getAssetName() != null && asset.getAssetName().toLowerCase().contains(search));
//                if (!matches) continue;
//            }

            List<AssetHistory> events = historyByAsset.getOrDefault(asset.getAssetId(), List.of());

            // Apply date range to events, not to the asset itself
            List<AssetHistory> filteredEvents = events.stream()
                    .filter(h -> h.getChangeOn() != null)
                    .filter(h -> startDate == null || !h.getChangeOn().toLocalDate().isBefore(startDate))
                    .filter(h -> endDate == null || !h.getChangeOn().toLocalDate().isAfter(endDate))
                    .sorted(Comparator.comparing(AssetHistory::getChangeOn).reversed())
                    .collect(Collectors.toList());

            // If a date range was specified and this asset has zero events in range, skip it
            if ((startDate != null || endDate != null) && filteredEvents.isEmpty()) continue;

            if (!filteredEvents.isEmpty()) {
                assetsWithHistory++;
                totalEvents += filteredEvents.size();

                for (AssetHistory h : filteredEvents) {
                    Map<String, Object> row = new HashMap<>();
                    row.put("assetId", asset.getAssetId());
                    row.put("assetName", asset.getAssetName());
                    row.put("assetTag", asset.getAssetTag());
                    row.put("category", asset.getCategory());
                    row.put("currentLifecycleStatus", asset.getLifecycleStatus());
                    row.put("event", h.getEvent());
                    row.put("changeFrom", h.getChangeFrom());
                    row.put("changeTo", h.getChangeTo());
                    row.put("changeOn", h.getChangeOn());
                    row.put("actionBy", h.getActionBy());
                    rows.add(row);
                }
            } else {
                // No history events at all for this asset — include a placeholder row
                Map<String, Object> row = new HashMap<>();
                row.put("assetId", asset.getAssetId());
                row.put("assetName", asset.getAssetName());
                row.put("assetTag", asset.getAssetTag());
                row.put("category", asset.getCategory());
                row.put("currentLifecycleStatus", asset.getLifecycleStatus());
                row.put("event", null);
                row.put("changeFrom", null);
                row.put("changeTo", null);
                row.put("changeOn", null);
                row.put("actionBy", null);
                rows.add(row);
            }
        }

        result.setData(new ArrayList<>(rows));

        Map<String, Object> summary = new HashMap<>();
        summary.put("totalRecords", rows.size());
        summary.put("totalAssets", allAssets.size());
        summary.put("assetsWithHistory", assetsWithHistory);
        summary.put("totalEvents", totalEvents);
        result.setSummary(summary);

        return result;
    }
}
