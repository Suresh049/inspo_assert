package com.inspoworks.ats.api.reports.handlers;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.inspoworks.ats.api.masters.model.Insurance;
import com.inspoworks.ats.api.masters.service.InsuranceService;
import com.inspoworks.ats.api.reports.ReportHandler;
import com.inspoworks.ats.api.reports.dto.ReportFilterDto;
import com.inspoworks.ats.api.reports.dto.ReportResult;
import java.time.LocalDateTime;
@Component
public class InsuranceExpiringReportHandler implements ReportHandler {

    private final InsuranceService insuranceService;

    public InsuranceExpiringReportHandler(InsuranceService insuranceService) {
        this.insuranceService = insuranceService;
    }

    @Override
    public String getReportType() {
        return "INSURANCE_EXPIRING";
    }

    @Override
    public ReportResult generate(ReportFilterDto filter) {
        List<Insurance> list = insuranceService.findAll();
        if (list == null) list = new ArrayList<>();
        long now = System.currentTimeMillis();
        List<Insurance> expiring = list.stream()
            .filter(i -> i.getEndDate() != null)
            .filter(i -> {
                long days = ChronoUnit.DAYS.between(LocalDateTime.now(), i.getEndDate());
                return days >= 0 && days <= 90;
            })
            .collect(Collectors.toList());

        List<Map<String, Object>> data = new ArrayList<>();
        for (Insurance i : expiring) {
            double coverageAmount = parseDouble(i.getCoverage(), 0);
            double premium = parseDouble(i.getPremium(), 0);
            long daysUntilExpiry = ChronoUnit.DAYS.between(LocalDateTime.now(), i.getEndDate());
            Map<String, Object> row = new HashMap<>();
            row.put("insuranceId", i.getInsuranceId());
            row.put("policyNumber", i.getPolicyNo());
            row.put("insuranceType", i.getName() != null ? i.getName() : i.getDescription());
            row.put("coverageAmount", coverageAmount);
            row.put("premium", premium);
            row.put("startDate", i.getStartDate());
            row.put("expiryDate", i.getEndDate());
            row.put("status", i.getStatus());
            row.put("assetsCovered", 1);
            row.put("daysUntilExpiry", (int) daysUntilExpiry);
            data.add(row);
        }

        Map<String, Object> summary = new HashMap<>();
        summary.put("totalRecords", data.size());
        summary.put("expiring30Days", data.stream().filter(r -> ((Number) r.get("daysUntilExpiry")).intValue() <= 30).count());
        summary.put("expiring60Days", data.stream().filter(r -> { int d = ((Number) r.get("daysUntilExpiry")).intValue(); return d > 30 && d <= 60; }).count());
        summary.put("expiring90Days", data.stream().filter(r -> { int d = ((Number) r.get("daysUntilExpiry")).intValue(); return d > 60 && d <= 90; }).count());
        summary.put("totalCoverage", data.stream().mapToDouble(r -> ((Number) r.get("coverageAmount")).doubleValue()).sum());

        ReportResult result = new ReportResult();
        result.setReportType(getReportType());
        result.setTitle("Expiring Insurance Policies Report");
        result.setGeneratedDate(Instant.now());
        result.setFilter(filter);
        result.setData(data);
        result.setSummary(summary);
        return result;
    }

    private static double parseDouble(String s, double def) {
        if (s == null || s.isEmpty()) return def;
        try { return Double.parseDouble(s.replaceAll("[^0-9.-]", "")); } catch (NumberFormatException e) { return def; }
    }
}
