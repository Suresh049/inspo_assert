package com.inspoworks.ats.api.reports.handlers;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.inspoworks.ats.api.masters.model.AuditLog;
import com.inspoworks.ats.api.masters.service.AuditLogService;
import com.inspoworks.ats.api.reports.ReportHandler;
import com.inspoworks.ats.api.reports.dto.ReportFilterDto;
import com.inspoworks.ats.api.reports.dto.ReportResult;

@Component
public class AuditTrailReportHandler implements ReportHandler {

    private final AuditLogService auditLogService;

    public AuditTrailReportHandler(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @Override
    public String getReportType() {
        return "AUDIT_TRAIL";
    }

    @Override
    public ReportResult generate(ReportFilterDto filter) {
        List<AuditLog> list = auditLogService.findAll();
        if (list == null) list = new ArrayList<>();

        List<Map<String, Object>> data = new ArrayList<>();
        for (AuditLog a : list) {
            Map<String, Object> row = new HashMap<>();
            row.put("auditId", a.getId());
            row.put("entityType", a.getEntityType());
            row.put("entityId", a.getEntityId());
            row.put("entityName", a.getEntityName());
            row.put("action", a.getAction());
            row.put("userId", a.getUserId());
            row.put("userName", a.getUserName());
            row.put("timestamp", a.getTimestamp());
            row.put("beforeValue", a.getBeforeValue());
            row.put("afterValue", a.getAfterValue());
            row.put("result", a.getResult());
            data.add(row);
        }

        Map<String, Object> summary = new HashMap<>();
        summary.put("totalRecords", Integer.valueOf(data.size()));

        ReportResult result = new ReportResult();
        result.setReportType(getReportType());
        result.setTitle("Audit Trail");
        result.setGeneratedDate(Instant.now());
        result.setFilter(filter);
        result.setData(data);
        result.setSummary(summary);
        return result;
    }
}
