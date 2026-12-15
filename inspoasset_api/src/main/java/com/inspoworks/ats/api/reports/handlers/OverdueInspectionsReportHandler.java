package com.inspoworks.ats.api.reports.handlers;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.inspoworks.ats.api.masters.model.Inspection;
import com.inspoworks.ats.api.masters.repository.InspectionFormRepository;
import com.inspoworks.ats.api.masters.service.InspectionService;
import com.inspoworks.ats.api.reports.ReportHandler;
import com.inspoworks.ats.api.reports.dto.ReportFilterDto;
import com.inspoworks.ats.api.reports.dto.ReportResult;

@Component
public class OverdueInspectionsReportHandler implements ReportHandler {

    private final InspectionService inspectionService;
    private final InspectionFormRepository formRepository;
    public OverdueInspectionsReportHandler(InspectionService inspectionService,InspectionFormRepository formRepository) {
        this.inspectionService = inspectionService;
        this.formRepository =formRepository;
    }

    @Override
    public String getReportType() {
        return "OVERDUE_INSPECTIONS";
    }

    @Override
    public ReportResult generate(ReportFilterDto filter) {
        List<Inspection> list = inspectionService.findWithFilters(null, null, null, null, filter.getSiteId(), null, null, null, Boolean.TRUE);
        if (list == null) list = new ArrayList<>();

        List<Map<String, Object>> data = new ArrayList<>();
        long todayMs = System.currentTimeMillis();
        for (Inspection i : list) {
            long daysOverdue = 0;
            if (i.getScheduledDate() != null) {
                daysOverdue = (todayMs - i.getScheduledDate().getTime()) / (24 * 60 * 60 * 1000L);
            }
          String  formName =  formRepository.findByFormName(Arrays.asList(filter.getFormId()));
            Map<String, Object> row = new HashMap<>();
            row.put("inspectionId", i.getInspectionId());
            row.put("formName", formName );
            row.put("scheduledDate", i.getScheduledDate());
            row.put("status", i.getStatus());
            row.put("inspectorName", i.getInspectorName() != null ? i.getInspectorName() : i.getInspectorId());
            row.put("assetName", i.getAssetName());
            row.put("siteName", i.getSiteName());
            row.put("daysOverdue", Long.valueOf(daysOverdue));
            data.add(row);
        }

        Map<String, Object> summary = new HashMap<>();
        summary.put("totalRecords", Integer.valueOf(data.size()));
        summary.put("totalOverdue", Integer.valueOf(data.size()));

        ReportResult result = new ReportResult();
        result.setReportType(getReportType());
        result.setTitle("Overdue Inspections");
        result.setGeneratedDate(Instant.now());
        result.setFilter(filter);
        result.setData(data);
        result.setSummary(summary);
        return result;
    }
}
