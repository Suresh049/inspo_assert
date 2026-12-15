package com.inspoworks.ats.api.reports.handlers;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.inspoworks.ats.api.masters.model.Case;
import com.inspoworks.ats.api.masters.service.CaseService;
import com.inspoworks.ats.api.reports.ReportHandler;
import com.inspoworks.ats.api.reports.dto.ReportFilterDto;
import com.inspoworks.ats.api.reports.dto.ReportResult;

@Component
public class CaseStatusReportHandler implements ReportHandler {

    private final CaseService caseService;

    public CaseStatusReportHandler(CaseService caseService) {
        this.caseService = caseService;
    }

    @Override
    public String getReportType() {
        return "CASE_STATUS";
    }

    @Override
    public ReportResult generate(ReportFilterDto filter) {
        List<Case> list = caseService.findAll();
        if (list == null) list = new ArrayList<>();
        if (filter.getStatus() != null && !filter.getStatus().isBlank()) {
            list = list.stream().filter(c -> filter.getStatus().equals(c.getStatus())).collect(Collectors.toList());
        }

        List<Map<String, Object>> data = new ArrayList<>();
        for (Case c : list) {
            Map<String, Object> row = new HashMap<>();
            row.put("caseId", c.getCaseId());
            row.put("caseNumber", c.getCaseNumber());
            row.put("caseTitle", c.getCaseTitle());
            row.put("caseType", c.getCaseType());
            row.put("status", c.getStatus());
            row.put("openedDate", c.getOpenedDate());
            row.put("closedDate", c.getClosedDate());
            row.put("courtName", c.getCourtName());
            row.put("judgmentCount", 0);
            row.put("milestoneCount", 0);
            row.put("linkedAssets", 0);
            data.add(row);
        }

        Map<String, Object> summary = new HashMap<>();
        summary.put("totalRecords", data.size());
        summary.put("activeCases", data.stream().filter(r -> "OPEN".equals(r.get("status")) || "ACTIVE".equals(r.get("status"))).count());
        summary.put("closedCases", data.stream().filter(r -> "CLOSED".equals(r.get("status"))).count());
        summary.put("pendingCases", data.stream().filter(r -> "PENDING".equals(r.get("status"))).count());
        summary.put("totalJudgments", 0);
        summary.put("totalMilestones", 0);

        ReportResult result = new ReportResult();
        result.setReportType(getReportType());
        result.setTitle("Case Status Report");
        result.setGeneratedDate(Instant.now());
        result.setFilter(filter);
        result.setData(data);
        result.setSummary(summary);
        return result;
    }
}
