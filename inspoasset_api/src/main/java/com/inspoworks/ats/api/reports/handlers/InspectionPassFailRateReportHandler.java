package com.inspoworks.ats.api.reports.handlers;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

import com.inspoworks.ats.api.masters.model.Inspection;
import com.inspoworks.ats.api.masters.model.InspectionResponse;
import com.inspoworks.ats.api.masters.repository.InspectionRepository;
import com.inspoworks.ats.api.masters.repository.InspectionResponseRepository;
import com.inspoworks.ats.api.masters.service.InspectionService;
import com.inspoworks.ats.api.reports.ReportHandler;
import com.inspoworks.ats.api.reports.dto.ReportFilterDto;
import com.inspoworks.ats.api.reports.dto.ReportResult;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Component
public class InspectionPassFailRateReportHandler implements ReportHandler {

    private final InspectionService inspectionService;
    private final InspectionResponseRepository responseRepository;
    private final InspectionRepository inspectionRepository;

    public InspectionPassFailRateReportHandler(InspectionService inspectionService, InspectionResponseRepository responseRepository, InspectionRepository inspectionRepository) {
        this.inspectionService = inspectionService;
        this.responseRepository = responseRepository;
        this.inspectionRepository = inspectionRepository;
    }

    @Override
    public String getReportType() {
        return "INSPECTION_PASS_FAIL_RATE";
    }
@Override
public ReportResult generate(ReportFilterDto filter) {
    
    // SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
   LocalDateTime startDate = null;
    LocalDateTime endDate = null;
    try {
       
        startDate = LocalDate.parse(filter.getStartDate()).atStartOfDay();
        endDate = LocalDate.parse(filter.getEndDate()).plusDays(1).atStartOfDay(); 
    } catch (Exception e) {
        startDate = LocalDateTime.of(2000, 1, 1, 0, 0);
        endDate = LocalDateTime.now();
    }

    List<Inspection> list = inspectionRepository.findCompletedByDateRange(
         startDate, endDate
    );

   
    System.out.println(">>> Total inspections fetched: " + (list != null ? list.size() : 0));

    if (list == null) list = new ArrayList<>();

   
    Map<String, int[]> byForm = new HashMap<>();
    for (Inspection i : list) {
        String fid = (filter.getFormId() != null) ? filter.getFormId() : "unknown";
        byForm.putIfAbsent(fid, new int[]{0, 0});

        List<InspectionResponse> responses =
            responseRepository.findByInspectionId(i.getInspectionId());

        if (responses != null) {
            for (InspectionResponse r : responses) {
                Boolean passFail = r.getPassFail();
                if (Boolean.TRUE.equals(passFail))        byForm.get(fid)[0]++;
                else if (Boolean.FALSE.equals(passFail))  byForm.get(fid)[1]++;
            }
        }
    }

    List<Map<String, Object>> data = new ArrayList<>();
    for (Map.Entry<String, int[]> e : byForm.entrySet()) {
        int pass  = e.getValue()[0];
        int fail  = e.getValue()[1];
        int total = pass + fail;
        Map<String, Object> row = new HashMap<>();
        row.put("formId",          e.getKey());
        row.put("formName",        e.getKey());
        row.put("passCount",       pass);
        row.put("failCount",       fail);
        row.put("totalResponses",  total);
        row.put("passRatePercent", total > 0 ? String.format("%.1f%%", 100.0 * pass / total) : "0%");
        data.add(row);
    }

    Map<String, Object> summary = new HashMap<>();
    summary.put("totalRecords", data.size());
    summary.put("totalPass", data.stream().mapToInt(r -> (Integer) r.get("passCount")).sum());
    summary.put("totalFail", data.stream().mapToInt(r -> (Integer) r.get("failCount")).sum());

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
