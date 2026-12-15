package com.inspoworks.ats.api.reports;

import com.inspoworks.ats.api.reports.dto.ReportFilterDto;
import com.inspoworks.ats.api.reports.dto.ReportResult;

/**
 * Contract for report type handlers. Each report type has one handler
 * registered in ReportHandlerRegistry.
 */
public interface ReportHandler {
    /**
     * Must return the same string the frontend sends (e.g. ASSET_INVENTORY).
     */
    String getReportType();

    /**
     * Build report data and summary, return standard envelope.
     */
    ReportResult generate(ReportFilterDto filter);
}
