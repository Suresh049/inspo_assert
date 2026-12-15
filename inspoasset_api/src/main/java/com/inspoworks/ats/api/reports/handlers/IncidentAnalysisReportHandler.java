package com.inspoworks.ats.api.reports.handlers;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.inspoworks.ats.api.masters.model.Inspection;
import com.inspoworks.ats.api.masters.model.InspectionResponse;
import com.inspoworks.ats.api.masters.repository.InspectionRepository;
import com.inspoworks.ats.api.masters.repository.InspectionResponseRepository;
import com.inspoworks.ats.api.reports.ReportHandler;
import com.inspoworks.ats.api.reports.dto.ReportFilterDto;
import com.inspoworks.ats.api.reports.dto.ReportResult;

@Component
public class IncidentAnalysisReportHandler  implements ReportHandler {

    private final InspectionResponseRepository responseRepository;
    private final InspectionRepository inspectionRepository;

    public IncidentAnalysisReportHandler (
            InspectionResponseRepository responseRepository,
            InspectionRepository inspectionRepository) {
        this.responseRepository  = responseRepository;
        this.inspectionRepository = inspectionRepository;
    }

    @Override
    public String getReportType() {
        return "INSPECTION_PASS_FAIL_RATE";
    }

    @Override
    public ReportResult generate(ReportFilterDto filter) {

        LocalDateTime startDate;
        LocalDateTime endDate;
        try {
            startDate = LocalDate.parse(filter.getStartDate()).atStartOfDay();
            endDate   = LocalDate.parse(filter.getEndDate()).plusDays(1).atStartOfDay();
        } catch (Exception e) {
            startDate = LocalDateTime.of(2000, 1, 1, 0, 0);
            endDate   = LocalDateTime.now();
        }

        //  fetch completed inspections 
        List<Inspection> inspections =
                inspectionRepository.findCompletedByDateRange(startDate, endDate);
        if (inspections == null) inspections = new ArrayList<>();

        System.out.println(">>> [REPORT] Total inspections: " + inspections.size());

        // collect inspection IDs 
        List<String> inspectionIds = inspections.stream()
                .map(Inspection::getInspectionId)
                .collect(Collectors.toList());

        if (inspectionIds.isEmpty()) {
            return buildResult(filter, new ArrayList<>());
        }

        // batch fetch all responses in ONE query
        List<InspectionResponse> allResponses =
                responseRepository.findByInspectionIdIn(inspectionIds);

        System.out.println(">>> [REPORT] Total responses: " + allResponses.size());

        //  DEBUG each response 
        allResponses.forEach(r ->
            System.out.println(">>> [REPORT] responseId=" + r.getResponseId()
                    + " | inspectionId=" + r.getInspectionId()
                    + " | formId=" + r.getFormId()
                    + " | passFail=" + r.getPassFail()));

        // group by formId 
        Map<String, int[]> countByForm = new LinkedHashMap<>();

        for (InspectionResponse r : allResponses) {
            String fid = r.getFormId();
            if (fid == null || fid.isBlank()) fid = "unknown";

            // optional filter: ?formId=INF003
            if (filter.getFormId() != null && !filter.getFormId().isBlank()
                    && !filter.getFormId().equalsIgnoreCase(fid)) continue;

            countByForm.putIfAbsent(fid, new int[]{0, 0});
            if (Boolean.TRUE.equals(r.getPassFail()))       countByForm.get(fid)[0]++;
            else if (Boolean.FALSE.equals(r.getPassFail())) countByForm.get(fid)[1]++;
        }

        // build data rows
        List<Map<String, Object>> data = new ArrayList<>();
        for (Map.Entry<String, int[]> e : countByForm.entrySet()) {
            String fid   = e.getKey();
            int    pass  = e.getValue()[0];
            int    fail  = e.getValue()[1];
            int    total = pass + fail;

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("formId",          fid);
            row.put("formName",        fid);   // replace with FormRepository lookup if needed
            row.put("passCount",       pass);
            row.put("failCount",       fail);
            row.put("totalResponses",  total);
            row.put("passRatePercent", total > 0
                    ? String.format("%.1f%%", 100.0 * pass / total) : "0%");
            data.add(row);
        }

        return buildResult(filter, data);
    }

    private ReportResult buildResult(ReportFilterDto filter, List<Map<String, Object>> data) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalRecords", data.size());
        summary.put("totalPass",    data.stream().mapToInt(r -> (Integer) r.get("passCount")).sum());
        summary.put("totalFail",    data.stream().mapToInt(r -> (Integer) r.get("failCount")).sum());

        ReportResult result = new ReportResult();
        result.setReportType(getReportType());
        result.setTitle("Inspection Pass/Fail Rate by Form");
        result.setGeneratedDate(Instant.now());
        result.setFilter(filter);
        result.setData(data);
        result.setSummary(summary);
        return result;
    }
}