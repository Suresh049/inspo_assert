package com.inspoworks.ats.api.reports.handlers;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.inspoworks.ats.api.masters.model.DisposalRecord;
import com.inspoworks.ats.api.masters.repository.DisposalRecordRepository;
import com.inspoworks.ats.api.reports.ReportHandler;
import com.inspoworks.ats.api.reports.dto.ReportFilterDto;
import com.inspoworks.ats.api.reports.dto.ReportResult;

@Component
public class TimeToDisposalReportHandler implements ReportHandler {
	
	@Autowired
	private DisposalRecordRepository disposalRecordRepository;

    @Override
    public String getReportType() {
        return "TIME_TO_DISPOSAL";
    }

//    @Override
//    public ReportResult generate(ReportFilterDto filter) {
//        ReportResult result = new ReportResult();
//        result.setReportType(getReportType());
//        result.setTitle("Time to Disposal Metrics");
//        result.setGeneratedDate(Instant.now());
//        result.setFilter(filter);
//        result.setData(new ArrayList<Map<String, Object>>());
//        Map<String, Object> summary = new HashMap<>();
//        summary.put("totalRecords", Integer.valueOf(0));
//        summary.put("averageDays", Integer.valueOf(0));
//        result.setSummary(summary);
//        return result;
//    }
    
    @Override
    public ReportResult generate(ReportFilterDto filter) {
        ReportResult result = new ReportResult();
        result.setReportType(getReportType());
        result.setTitle("Time to Disposal Metrics");
        result.setGeneratedDate(Instant.now());
        result.setFilter(filter);

       // String search = filter.getSearch() != null ? filter.getSearch().trim().toLowerCase() : "";
        String status = filter.getStatus() != null ? filter.getStatus().trim() : "";
//        LocalDate startDate = filter.getStartDate();
//        LocalDate endDate = filter.getEndDate();

        LocalDate startDate = filter.getStartDate() != null && !filter.getStartDate().isBlank()
                ? LocalDate.parse(filter.getStartDate())
                : null;

        LocalDate endDate = filter.getEndDate() != null && !filter.getEndDate().isBlank()
                ? LocalDate.parse(filter.getEndDate())
                : null;

        List<DisposalRecord> allRecords = disposalRecordRepository.findByOrderByDisposalDateDesc();

        List<Map<String, Object>> rows = new ArrayList<>();
        long totalDaysSum = 0;
        int completedCount = 0;

        for (DisposalRecord d : allRecords) {

            if (!status.isEmpty() && !status.equalsIgnoreCase(d.getDisposalStatus())) {
                continue;
            }

            LocalDate disposalLocalDate = toLocalDate(d.getDisposalDate());
            if (startDate != null && (disposalLocalDate == null || disposalLocalDate.isBefore(startDate))) {
                continue;
            }
            if (endDate != null && (disposalLocalDate == null || disposalLocalDate.isAfter(endDate))) {
                continue;
            }

//            if (!search.isEmpty()) {
//                boolean matches = (d.getAssetId() != null && d.getAssetId().toLowerCase().contains(search))
//                        || (d.getDisposedTo() != null && d.getDisposedTo().toLowerCase().contains(search))
//                        || (d.getDisposalId() != null && d.getDisposalId().toLowerCase().contains(search));
//                if (!matches) continue;
//            }

            Long daysToDisposal = null;
            LocalDate createdLocalDate = toLocalDate(d.getCreatedOn());
            boolean isCompleted = "COMPLETED".equalsIgnoreCase(d.getDisposalStatus());

            if (isCompleted && createdLocalDate != null && disposalLocalDate != null) {
                daysToDisposal = ChronoUnit.DAYS.between(createdLocalDate, disposalLocalDate);
                totalDaysSum += daysToDisposal;
                completedCount++;
            }

            Map<String, Object> row = new HashMap<>();
            row.put("disposalId", d.getDisposalId());
            row.put("assetId", d.getAssetId());
            row.put("disposalMethodId", d.getDisposalMethodId());
            row.put("disposalStatus", d.getDisposalStatus());
            row.put("disposalDate", d.getDisposalDate());
            row.put("createdDate", d.getCreatedOn());
            row.put("daysToDisposal", daysToDisposal);
            row.put("recoveredValue", d.getRecoveredValue());
            row.put("estimatedValue", d.getEstimatedValue());
            row.put("variance", d.getVariance());
            rows.add(row);
        }

        result.setData(new ArrayList<>(rows));

        int averageDays = completedCount == 0 ? 0 : Math.round((float) totalDaysSum / completedCount);

        Map<String, Object> summary = new HashMap<>();
        summary.put("totalRecords", rows.size());
        summary.put("completedCount", completedCount);
        summary.put("averageDays", averageDays);
        result.setSummary(summary);

        return result;
    }

    private LocalDate toLocalDate(Date date) {
        if (date == null) return null;
        return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }
}
