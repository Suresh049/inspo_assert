package com.inspoworks.ats.api.reports;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.reports.dto.ReportFilterDto;
import com.inspoworks.ats.api.reports.dto.ReportResult;

@RestController
@CrossOrigin
@RequestMapping("/rest/api/v1/reports")
public class ReportController {

    private final ReportHandlerRegistry registry;

    public ReportController(ReportHandlerRegistry registry) {
        this.registry = registry;
    }

    @GetMapping("/{reportType}")
    public ResponseEntity<?> getReport(
            @PathVariable String reportType,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String organizationId,
            @RequestParam(required = false) String departmentId,
            @RequestParam(required = false) String categoryId,
            @RequestParam(required = false) String siteId,
            @RequestParam(required = false) String buildingId,
            @RequestParam(required = false) String roomId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String vendorId,
            @RequestParam(required = false) String assetId,
            @RequestParam(required = false) String contractId,
            @RequestParam(required = false) String caseId,
            @RequestParam(required = false) String userId,
            @RequestParam(required = false) String formId) {

        ReportHandler handler = registry.getHandler(reportType);
        if (handler == null) {
            return ResponseEntity.badRequest().body("Unknown report type: " + reportType);
        }

        ReportFilterDto filter = new ReportFilterDto();
        filter.setStartDate(startDate);
        filter.setEndDate(endDate);
        filter.setOrganizationId(organizationId);
        filter.setDepartmentId(departmentId);
        filter.setCategoryId(categoryId);
        filter.setSiteId(siteId);
        filter.setBuildingId(buildingId);
        filter.setRoomId(roomId);
        filter.setStatus(status);
        filter.setVendorId(vendorId);
        filter.setAssetId(assetId);
        filter.setContractId(contractId);
        filter.setCaseId(caseId);
        filter.setUserId(userId);
        filter.setFormId(formId);

        ReportResult result = handler.generate(filter);
        return ResponseEntity.ok(result);
    }
}
