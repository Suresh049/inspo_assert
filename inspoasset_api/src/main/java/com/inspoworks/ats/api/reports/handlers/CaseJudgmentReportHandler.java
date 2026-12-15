package com.inspoworks.ats.api.reports.handlers;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.inspoworks.ats.api.masters.model.Judgment;
import com.inspoworks.ats.api.masters.service.JudgmentService;
import com.inspoworks.ats.api.masters.service.CaseService;
import com.inspoworks.ats.api.reports.ReportHandler;
import com.inspoworks.ats.api.reports.dto.ReportFilterDto;
import com.inspoworks.ats.api.reports.dto.ReportResult;

@Component
public class CaseJudgmentReportHandler implements ReportHandler {

    private final JudgmentService judgmentService;
    private final CaseService caseService;

    public CaseJudgmentReportHandler(JudgmentService judgmentService, CaseService caseService) {
        this.judgmentService = judgmentService;
        this.caseService = caseService;
    }

    @Override
    public String getReportType() {
        return "CASE_JUDGMENT";
    }

    @Override
    public ReportResult generate(ReportFilterDto filter) {
        List<Judgment> list = judgmentService.findAll();
        if (list == null) list = new ArrayList<>();

        List<Map<String, Object>> data = new ArrayList<>();
        for (Judgment j : list) {
            String caseNumber = j.getCaseId();
            if (j.getCaseId() != null && caseService != null) {
                var c = caseService.findById(j.getCaseId());
                if (c != null && c.getCaseNumber() != null) caseNumber = c.getCaseNumber();
            }
            double amount = j.getJudgmentAmount() != null ? j.getJudgmentAmount().doubleValue() : 0;
            Map<String, Object> row = new HashMap<>();
            row.put("judgmentId", j.getJudgmentId());
            row.put("caseId", j.getCaseId());
            row.put("caseNumber", caseNumber);
            row.put("judgmentType", j.getJudgmentType());
            row.put("judgmentDate", j.getJudgmentDate());
            row.put("judgmentAmount", amount);
            row.put("isFinal", Boolean.TRUE.equals(j.getIsFinal()));
            data.add(row);
        }

        double totalAmount = data.stream().mapToDouble(r -> ((Number) r.get("judgmentAmount")).doubleValue()).sum();
        long finalCount = data.stream().filter(r -> Boolean.TRUE.equals(r.get("isFinal"))).count();
        Map<String, Object> summary = new HashMap<>();
        summary.put("totalRecords", data.size());
        summary.put("totalJudgmentAmount", totalAmount);
        summary.put("finalJudgments", finalCount);
        summary.put("averageJudgmentAmount", data.isEmpty() ? 0 : totalAmount / data.size());

        ReportResult result = new ReportResult();
        result.setReportType(getReportType());
        result.setTitle("Judgment Report");
        result.setGeneratedDate(Instant.now());
        result.setFilter(filter);
        result.setData(data);
        result.setSummary(summary);
        return result;
    }
}
