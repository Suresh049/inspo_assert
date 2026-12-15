package com.inspoworks.ats.api.reports.handlers;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.inspoworks.ats.api.quality.ComplaintDetails;
import com.inspoworks.ats.api.quality.repository.ComplaintDetailsRepository;
import com.inspoworks.ats.api.reports.ReportHandler;
import com.inspoworks.ats.api.reports.dto.ReportFilterDto;
import com.inspoworks.ats.api.reports.dto.ReportResult;

@Component
public class SLAReportHandler implements ReportHandler {
	
	@Autowired
	private ComplaintDetailsRepository complaintDetailsRepository;

    @Override
    public String getReportType() {
        return "SLA_REPORT";
    }

//    @Override
//    public ReportResult generate(ReportFilterDto filter) {
//        ReportResult result = new ReportResult();
//        result.setReportType(getReportType());
//        result.setTitle("SLA Compliance Report");
//        result.setGeneratedDate(Instant.now());
//        result.setFilter(filter);
//        result.setData(new ArrayList<>());
//        Map<String, Object> summary = new HashMap<>();
//        summary.put("totalRecords", 0);
//        summary.put("metCount", 0);
//        summary.put("breachedCount", 0);
//        summary.put("compliancePercent", "0%");
//        result.setSummary(summary);
//        return result;
//    }
    
    
    @Override
    public ReportResult generate(ReportFilterDto filter) {
        ReportResult result = new ReportResult();
        result.setReportType(getReportType());
        result.setTitle("SLA Compliance Report");
        result.setGeneratedDate(Instant.now());
        result.setFilter(filter);

      //  String search    = filter.getSearch()    != null ? filter.getSearch()    : "";
        String status    = filter.getStatus()    != null ? filter.getStatus()    : "";
        String startDate = filter.getStartDate() != null ? filter.getStartDate().toString() : "";
        String endDate   = filter.getEndDate()   != null ? filter.getEndDate().toString()   : "";

//        List<ComplaintDetails> complaints =
//                complaintDetailsRepository.findAllForExportBase(search, status, startDate, endDate);

        List<ComplaintDetails> complaints =
                complaintDetailsRepository.findAllForExportBaseReport(status, startDate, endDate);
        List<Map<String, Object>> rows = new ArrayList<>();
        int metCount = 0, breachedCount = 0, pendingCount = 0;
        LocalDate today = LocalDate.now();

        for (ComplaintDetails c : complaints) {
            if (c.getComplaintDate() == null) continue;

            int slaDays = getSlaDaysForPriority(c.getPriority());
            LocalDate dueDate = c.getComplaintDate().plusDays(slaDays);

            boolean isClosed = c.getComplaintStatus() == ComplaintDetails.ComplaintStatus.RESOLVED
                    || c.getComplaintStatus() == ComplaintDetails.ComplaintStatus.CLOSED;

            LocalDate resolvedDate = (isClosed && c.getUpdatedAt() != null)
                    ? c.getUpdatedAt().toLocalDate()
                    : null;

            String slaState;
            if (isClosed) {
                if (resolvedDate != null && !resolvedDate.isAfter(dueDate)) {
                    slaState = "MET";
                    metCount++;
                } else {
                    slaState = "BREACHED";
                    breachedCount++;
                }
            } else if (today.isAfter(dueDate)) {
                slaState = "BREACHED";
                breachedCount++;
            } else {
                slaState = "PENDING";
                pendingCount++;
            }

            Map<String, Object> row = new HashMap<>();
            row.put("complaintNo", c.getComplaintNo());
            row.put("code", c.getCode());
            row.put("customerName", c.getCustomerName());
            row.put("serviceEngineerName", c.getServiceEngineerName());
            row.put("priority", c.getPriority() != null ? c.getPriority().name() : null);
            row.put("complaintDate", c.getComplaintDate());
            row.put("dueDate", dueDate);
            row.put("resolvedDate", resolvedDate);
            row.put("status", c.getComplaintStatus() != null ? c.getComplaintStatus().name() : null);
            row.put("slaState", slaState);
            rows.add(row);
        }

        int totalRecords = rows.size();
        String compliancePercent = totalRecords == 0
                ? "0%"
                : String.format("%.1f%%", (metCount * 100.0) / totalRecords);

        result.setData(new ArrayList<>(rows));

        Map<String, Object> summary = new HashMap<>();
        summary.put("totalRecords", totalRecords);
        summary.put("metCount", metCount);
        summary.put("breachedCount", breachedCount);
        summary.put("pendingCount", pendingCount);
        summary.put("compliancePercent", compliancePercent);
        result.setSummary(summary);

        return result;
    }

    private int getSlaDaysForPriority(ComplaintDetails.ComplaintPriority priority) {
        if (priority == null) return 5;
        return switch (priority) {
            case CRITICAL -> 1;
            case HIGH     -> 2;
            case MEDIUM   -> 3;
            case LOW      -> 5;
        };
    }
}
