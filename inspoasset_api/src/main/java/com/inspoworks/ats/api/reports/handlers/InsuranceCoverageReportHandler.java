package com.inspoworks.ats.api.reports.handlers;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.inspoworks.ats.api.masters.model.Insurance;
import com.inspoworks.ats.api.masters.service.InsuranceService;
import com.inspoworks.ats.api.reports.ReportHandler;
import com.inspoworks.ats.api.reports.dto.ReportFilterDto;
import com.inspoworks.ats.api.reports.dto.ReportResult;
import java.time.LocalDateTime;


@Component
public class InsuranceCoverageReportHandler implements ReportHandler {

    private final InsuranceService insuranceService;

    public InsuranceCoverageReportHandler(InsuranceService insuranceService) {
        this.insuranceService = insuranceService;
    }

    @Override
    public String getReportType() {
        return "INSURANCE_COVERAGE";
    }

    @Override
    public ReportResult generate(ReportFilterDto filter) {
        List<Insurance> list = insuranceService.findAll();
        if (list == null) list = new ArrayList<>();
        if (filter.getStatus() != null && !filter.getStatus().isBlank()) {
            list = list.stream().filter(i -> filter.getStatus().equals(i.getStatus())).collect(Collectors.toList());
        }

        List<Map<String, Object>> data = new ArrayList<>();
        long now = System.currentTimeMillis();
        for (Insurance i : list) {
            double coverageAmount = toDouble(i.getCoverage());
            double premium = toDouble(i.getPremium());
            // long daysUntilExpiry = i.getEndDate() != null ? TimeUnit.MILLISECONDS.toDays(i.getEndDate().getTime() - now) : 0;
       
long daysUntilExpiry = i.getEndDate() != null 
    ? ChronoUnit.DAYS.between(LocalDateTime.now(), i.getEndDate()) 
    : 0;


long daysLeft = i.getStartDate() != null 
    ? ChronoUnit.DAYS.between(LocalDateTime.now(), i.getStartDate()) 
    : 0;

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

        double totalCoverage = data.stream().mapToDouble(r -> ((Number) r.get("coverageAmount")).doubleValue()).sum();
        double totalPremium = data.stream().mapToDouble(r -> ((Number) r.get("premium")).doubleValue()).sum();
        long active = data.stream().filter(r -> "ACTIVE".equals(r.get("status"))).count();
        long expiring = data.stream().filter(r -> { int d = (Integer) r.get("daysUntilExpiry"); return d >= 0 && d <= 30; }).count();
        Map<String, Object> summary = new HashMap<>();
        summary.put("totalRecords", data.size());
        summary.put("totalCoverage", totalCoverage);
        summary.put("totalPremium", totalPremium);
        summary.put("activePolicies", active);
        summary.put("expiringPolicies", expiring);
        summary.put("totalAssetsCovered", data.size());

        ReportResult result = new ReportResult();
        result.setReportType(getReportType());
        result.setTitle("Insurance Coverage Report");
        result.setGeneratedDate(Instant.now());
        result.setFilter(filter);
        result.setData(data);
        result.setSummary(summary);
        return result;
    }

    private static double toDouble(String s) {
        if (s == null || s.isEmpty()) return 0;
        try { return Double.parseDouble(s); } catch (NumberFormatException e) { return 0; }
    }
}
