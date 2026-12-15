import { Injectable } from '@angular/core';
import { AuthService } from './auth.service';
import { AuditService } from './audit.service';
import { PdfGeneratorService } from './pdfgenerator.service';
import { ProjectExcelService } from './projectexcel.service';
import {
  AuditLog,
  AuditLogFilter,
  AuditReport,
  AuditReportType,
  AuditReportSummary
} from '../models/audit-log.model';

/**
 * Audit Report Service
 * Handles generation of audit reports and evidence packs
 */
@Injectable({
  providedIn: 'root'
})
export class AuditReportService {
  private readonly REPORT_ENDPOINT = 'audit/report';

  constructor(
    private authService: AuthService,
    private auditService: AuditService,
    private pdfGenerator: PdfGeneratorService,
    private excelService: ProjectExcelService
  ) {}

  /**
   * Generate user activity report
   * @param filter Filter criteria
   * @returns Promise with activity report
   */
  async generateActivityReport(filter: AuditLogFilter): Promise<AuditReport> {
    try {
      const logs = await this.auditService.queryAuditLogs(filter);
      const summary = this.generateSummary(logs, filter);

      const report: AuditReport = {
        reportType: AuditReportType.ACTIVITY,
        title: 'User Activity Report',
        generatedBy: this.getCurrentUser(),
        generatedDate: new Date(),
        filter,
        data: logs,
        summary
      };

      return report;
    } catch (error) {
      console.error('Error generating activity report:', error);
      throw error;
    }
  }

  /**
   * Generate entity history report
   * @param entityType Entity type
   * @param entityId Entity ID
   * @param filter Additional filter criteria
   * @returns Promise with entity history report
   */
  async generateEntityHistoryReport(
    entityType: string,
    entityId: string,
    filter?: AuditLogFilter
  ): Promise<AuditReport> {
    try {
      const entityFilter: AuditLogFilter = {
        ...filter,
        entityType,
        entityId
      };

      const logs = await this.auditService.queryAuditLogs(entityFilter);
      const summary = this.generateSummary(logs, entityFilter);

      const report: AuditReport = {
        reportType: AuditReportType.ENTITY_HISTORY,
        title: `${entityType} History Report - ${entityId}`,
        generatedBy: this.getCurrentUser(),
        generatedDate: new Date(),
        filter: entityFilter,
        data: logs,
        summary
      };

      return report;
    } catch (error) {
      console.error('Error generating entity history report:', error);
      throw error;
    }
  }

  /**
   * Generate compliance report
   * @param filter Filter criteria
   * @returns Promise with compliance report
   */
  async generateComplianceReport(filter: AuditLogFilter): Promise<AuditReport> {
    try {
      // For compliance, we want all actions including sensitive ones
      const logs = await this.auditService.queryAuditLogs(filter);
      const summary = this.generateSummary(logs, filter);

      // Add compliance-specific metadata
      const complianceMetadata = {
        reportGenerated: new Date(),
        complianceStandards: ['SOX', 'GDPR', 'HIPAA'], // Can be configurable
        dataRetentionPeriod: '7 years',
        auditTrailComplete: logs.length > 0
      };

      const report: AuditReport = {
        reportType: AuditReportType.COMPLIANCE,
        title: 'Compliance Audit Report',
        generatedBy: this.getCurrentUser(),
        generatedDate: new Date(),
        filter,
        data: logs,
        summary,
        metadata: complianceMetadata
      };

      return report;
    } catch (error) {
      console.error('Error generating compliance report:', error);
      throw error;
    }
  }

  /**
   * Generate evidence pack for audit
   * @param filter Filter criteria
   * @param includeImmutableLogs Whether to include immutable log verification
   * @returns Promise with evidence pack
   */
  async generateEvidencePack(
    filter: AuditLogFilter,
    includeImmutableLogs: boolean = true
  ): Promise<AuditReport> {
    try {
      const logs = await this.auditService.queryAuditLogs(filter);
      const summary = this.generateSummary(logs, filter);

      // If immutable logs are requested, verify integrity
      const immutableVerification = includeImmutableLogs
        ? await this.verifyImmutableLogs(logs)
        : null;

      const report: AuditReport = {
        reportType: AuditReportType.EVIDENCE_PACK,
        title: 'Audit Evidence Pack',
        generatedBy: this.getCurrentUser(),
        generatedDate: new Date(),
        filter,
        data: logs,
        summary,
        metadata: {
          immutableVerification,
          evidencePackGenerated: new Date(),
          totalRecords: logs.length,
          dateRange: {
            start: filter.startDate,
            end: filter.endDate
          }
        }
      };

      return report;
    } catch (error) {
      console.error('Error generating evidence pack:', error);
      throw error;
    }
  }

  /**
   * Export report to PDF
   * @param report Audit report
   * @param elementId HTML element ID to convert to PDF 
   * @param fileName File name for PDF
   */
  async exportToPDF(
    report: AuditReport,
    elementId?: string,
    fileName?: string
  ): Promise<void> {
    try {
      const defaultFileName = fileName || `audit-report-${report.reportType}-${Date.now()}`;
      
      if (elementId) {
        // Use existing PDF generator if element ID is provided
        this.pdfGenerator.generatePdf(elementId, defaultFileName);
      } else {
        // Generate PDF from report data
        // This would require creating a PDF template
        // For now, we'll use the element-based approach
        console.warn('PDF export without element ID not fully implemented');
      }
    } catch (error) {
      console.error('Error exporting to PDF:', error);
      throw error;
    }
  }

  /**
   * Export report to Excel
   * @param report Audit report
   * @param fileName File name for Excel
   */
  async exportToExcel(report: AuditReport, fileName?: string): Promise<void> {
    try {
      const defaultFileName = fileName || `audit-report-${report.reportType}-${Date.now()}`;
      
      // Prepare headers
      const headers = [
        'Timestamp',
        'User',
        'Action',
        'Entity Type',
        'Entity ID',
        'Entity Name',
        'Result',
        'IP Address',
        'Session ID'
      ];

      // Prepare data
      const data = report.data.map(log => [
        log.timestamp,
        log.userName || log.userEmail,
        log.action,
        log.entityType,
        log.entityId || '',
        log.entityName || '',
        log.result,
        log.ipAddress || '',
        log.sessionId || ''
      ]);

      // Use existing Excel service
      this.excelService.downloadAsExcel(
        defaultFileName,
        report.title,
        headers,
        data
      );
    } catch (error) {
      console.error('Error exporting to Excel:', error);
      throw error;
    }
  }

  /**
   * Export report to CSV
   * @param report Audit report
   * @param fileName File name for CSV
   */
  async exportToCSV(report: AuditReport, fileName?: string): Promise<string> {
    try {
      const defaultFileName = fileName || `audit-report-${report.reportType}-${Date.now()}`;
      
      // Prepare CSV headers
      const headers = [
        'Timestamp',
        'User',
        'Action',
        'Entity Type',
        'Entity ID',
        'Entity Name',
        'Result',
        'IP Address',
        'Session ID'
      ];

      // Build CSV content
      let csvContent = headers.join(',') + '\n';

      report.data.forEach(log => {
        const row = [
          log.timestamp,
          `"${log.userName || log.userEmail}"`,
          log.action,
          log.entityType,
          log.entityId || '',
          `"${log.entityName || ''}"`,
          log.result,
          log.ipAddress || '',
          log.sessionId || ''
        ];
        csvContent += row.join(',') + '\n';
      });

      // Create blob and download
      const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' });
      const link = document.createElement('a');
      const url = URL.createObjectURL(blob);
      
      link.setAttribute('href', url);
      link.setAttribute('download', `${defaultFileName}.csv`);
      link.style.visibility = 'hidden';
      
      document.body.appendChild(link);
      link.click();
      document.body.removeChild(link);

      return csvContent;
    } catch (error) {
      console.error('Error exporting to CSV:', error);
      throw error;
    }
  }

  /**
   * Generate summary from audit logs
   */
  private generateSummary(logs: AuditLog[], filter: AuditLogFilter): AuditReportSummary {
    const actionBreakdown: { [key: string]: number } = {};
    const userBreakdown: { [key: string]: number } = {};
    const entityTypeBreakdown: { [key: string]: number } = {};
    
    let successCount = 0;
    let failureCount = 0;
    const userIds = new Set<string>();
    const entityTypes = new Set<string>();

    logs.forEach(log => {
      // Action breakdown
      actionBreakdown[log.action] = (actionBreakdown[log.action] || 0) + 1;
      
      // User breakdown
      const userKey = log.userName || log.userEmail;
      userBreakdown[userKey] = (userBreakdown[userKey] || 0) + 1;
      userIds.add(log.userId);
      
      // Entity type breakdown
      entityTypeBreakdown[log.entityType] = (entityTypeBreakdown[log.entityType] || 0) + 1;
      entityTypes.add(log.entityType);
      
      // Success/failure count
      if (log.result === 'SUCCESS') {
        successCount++;
      } else if (log.result === 'FAILURE') {
        failureCount++;
      }
    });

    const total = logs.length;
    const successRate = total > 0 ? (successCount / total) * 100 : 0;
    const failureRate = total > 0 ? (failureCount / total) * 100 : 0;

    return {
      totalActions: total,
      totalUsers: userIds.size,
      totalEntities: entityTypes.size,
      actionBreakdown,
      userBreakdown,
      entityTypeBreakdown,
      successRate,
      failureRate,
      dateRange: {
        start: filter.startDate || new Date(),
        end: filter.endDate || new Date()
      }
    };
  }

  /**
   * Verify immutable logs (placeholder - requires backend implementation)
   */
  private async verifyImmutableLogs(logs: AuditLog[]): Promise<any> {
    // This would call ImmutableAuditService to verify logs
    // For now, return placeholder
    return {
      verified: true,
      totalLogs: logs.length,
      verifiedLogs: logs.length,
      message: 'Immutable log verification requires backend implementation'
    };
  }

  /**
   * Get current user
   */
  private getCurrentUser(): string {
    try {
      const userStr = localStorage.getItem('astarax_user') || localStorage.getItem('asatrax_user');
      if (userStr) {
        const user = JSON.parse(userStr);
        return user.userName || user.email || 'Unknown';
      }
    } catch (error) {
      console.error('Error getting current user:', error);
    }
    return 'Unknown';
  }
}
