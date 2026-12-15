package com.inspoworks.ats.api.reports.handlers;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.inspoworks.ats.api.dto.FormDto;
import com.inspoworks.ats.api.masters.model.Inspection;
import com.inspoworks.ats.api.masters.repository.InspectionFormRepository;
import com.inspoworks.ats.api.masters.service.InspectionService;
import com.inspoworks.ats.api.reports.ReportHandler;
import com.inspoworks.ats.api.reports.dto.ReportFilterDto;
import com.inspoworks.ats.api.reports.dto.ReportResult;

@Component
public class InspectionsByFormReportHandler implements ReportHandler {

    private final InspectionService inspectionService;
    
    private final InspectionFormRepository formRepository;

    public InspectionsByFormReportHandler(InspectionService inspectionService,InspectionFormRepository formRepository) {
        this.inspectionService = inspectionService;
        this.formRepository =formRepository;
    }

    @Override
    public String getReportType() {
        return "INSPECTIONS_BY_FORM";
    }
    
    @Override
public ReportResult generate(ReportFilterDto filter) {

    List<Inspection> list = inspectionService.findWithFilters(
        null, null, null, null,
        filter.getSiteId(),
        filter.getFormId(),
        null, null, null
    );
    if (list == null) list = new ArrayList<>();


    Map<String, List<Inspection>> groupedByForm = new HashMap<>();
    for (Inspection i : list) {
        List<String> formIds = i.getFormIds();
        if (formIds == null || formIds.isEmpty()) {
            groupedByForm.computeIfAbsent("UNKNOWN", k -> new ArrayList<>()).add(i);
        } else {
            for (String fid : formIds) {
                String formId = (fid != null && !fid.isBlank()) ? fid : "UNKNOWN";
                groupedByForm.computeIfAbsent(formId, k -> new ArrayList<>()).add(i);
            }
        }
    }

    List<String> realFormIds = groupedByForm.keySet().stream()
            .filter(id -> !"UNKNOWN".equals(id))
            .collect(Collectors.toList());

    Map<String, String> formNameById = realFormIds.isEmpty()
            ? new HashMap<>()
            : formRepository.getIncidentForms(realFormIds).stream()
                  .collect(Collectors.toMap(FormDto::getFormId, FormDto::getName));

    List<Map<String, Object>> data = new ArrayList<>();
    int totalInspections = 0;
    int totalCompleted = 0;
    int totalSubmitted = 0;
    int totalCancelled = 0;

    for (Map.Entry<String, List<Inspection>> entry : groupedByForm.entrySet()) {
        String formId = entry.getKey();
        List<Inspection> formInspections = entry.getValue();

        long completed   = formInspections.stream().filter(i -> "COMPLETED".equals(i.getStatus())).count();
        long submitted   = formInspections.stream().filter(i -> "SUBMITTED".equals(i.getStatus())).count();
        long overdue     = formInspections.stream().filter(i -> "OVERDUE".equals(i.getStatus())).count();
        long draft       = formInspections.stream().filter(i -> "DRAFT".equals(i.getStatus())).count();
        long inProgress  = formInspections.stream().filter(i -> "IN_PROGRESS".equals(i.getStatus())).count();
        long cancelled   = formInspections.stream().filter(i -> "CANCELLED".equals(i.getStatus())).count();

        String formName = formNameById.getOrDefault(formId, "Unknown");

        Map<String, Object> row = new HashMap<>();
        row.put("formId", formId);
        row.put("formName", formName);
        row.put("totalInspections", formInspections.size());
        row.put("totalCompleted", (int) completed);
        row.put("totalSubmitted", (int) submitted);
        row.put("totalOverdue", (int) overdue);
        row.put("totalDraft", (int) draft);
        row.put("totalInProgress", (int) inProgress);
        row.put("totalCancelled", (int) cancelled);

        data.add(row);

        totalInspections += formInspections.size();
        totalCompleted   += (int) completed;
        totalSubmitted   += (int) submitted;
        totalCancelled   += (int) cancelled;
    }

    Map<String, Object> summary = new HashMap<>();
    summary.put("totalRecords", data.size());
    summary.put("totalInspections", totalInspections);
    summary.put("totalCompleted", totalCompleted);
    summary.put("totalSubmitted", totalSubmitted);
    summary.put("totalCancelled", totalCancelled);

    ReportResult result = new ReportResult();
    result.setReportType(getReportType());
    result.setTitle("Inspections by Form");
    result.setGeneratedDate(Instant.now());
    result.setFilter(filter);
    result.setData(data);
    result.setSummary(summary);
    return result;
}

}
