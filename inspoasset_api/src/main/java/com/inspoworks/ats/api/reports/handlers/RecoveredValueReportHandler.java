package com.inspoworks.ats.api.reports.handlers;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.inspoworks.ats.api.reports.ReportHandler;
import com.inspoworks.ats.api.reports.dto.ReportFilterDto;
import com.inspoworks.ats.api.reports.dto.ReportResult;

@Component
public class RecoveredValueReportHandler implements ReportHandler {

    @Override
    public String getReportType() {
        return "RECOVERED_VALUE";
    }

    @Override
    public ReportResult generate(ReportFilterDto filter) {
        ReportResult result = new ReportResult();
        result.setReportType(getReportType());
        result.setTitle("Recovered Value vs Estimated");
        result.setGeneratedDate(Instant.now());
        result.setFilter(filter);
        result.setData(new ArrayList<Map<String, Object>>());
        Map<String, Object> summary = new HashMap<>();
        summary.put("totalRecords", Integer.valueOf(0));
        summary.put("totalRecovered", Integer.valueOf(0));
        summary.put("totalEstimated", Integer.valueOf(0));
        result.setSummary(summary);
        return result;
    }
}
