import { Injectable } from '@angular/core';
import { AuthService } from './auth.service';
import { MockDataService } from './mock-data.service';
import { PdfGeneratorService } from './pdfgenerator.service';
import { ProjectExcelService } from './projectexcel.service';
import { InspectionService } from './inspection.service';
import {
  formatIncidentTypeLabel,
  mapIncidentStatusSummaryToCount
} from '../incident/incident-type.util';
import {
  buildIncidentReportDashboard,
} from '../incident/incident-report-dashboard.util';
import {
  ReportType,
  ReportFilter,
  ReportData,
  ReportSummary,
  ChartData,
  AssetInventoryData,
  AssetDepreciationData,
  FinancialSummaryData,
  CategoryFinancial,
  BudgetComparison,
  TCOData,
  ContractReportData,
  InsuranceReportData,
  CaseReportData,
  JudgmentData,
  IncidentReportData,
  VendorReportData,
  VendorPurchaseData,
  CustodyTransferData,
  AuditTrailData,
  AssetPipelineData,
  TimeToForfeitureData,
  TimeToDisposalData,
  RecoveredValueData,
  WorkflowEfficiencyData,
  SLAData
} from '../models/report.model';

@Injectable({
  providedIn: 'root'
})
export class ReportService {

  constructor(
    private auth: AuthService,
    private mockDataService: MockDataService,
    private pdfGenerator: PdfGeneratorService,
    private excelService: ProjectExcelService,
    private inspectionService: InspectionService
  ) { }

  /**
   * Get current user for report metadata
   */
  private getCurrentUser(): string {
    try {
      const userStr = localStorage.getItem('user');
      if (userStr) {
        const user = JSON.parse(userStr);
        return user.email || user.userName || 'System User';
      }
    } catch (err) {
      console.error('Error getting current user:', err);
    }
    return 'System User';
  }

  /**
   * Single entry point: try API first, fall back to mock.
   */
  async generateReport(reportType: ReportType, filter?: ReportFilter): Promise<ReportData> {
    if (reportType === ReportType.INCIDENT_ANALYSIS || reportType === ReportType.INCIDENT_COST) {
      try {
        const report = await this.generateIncidentReportFromPageApi(reportType, filter);
        report.generatedBy = this.getCurrentUser();
        report.charts = [];
        return report;
      } catch (err) {
        console.warn('Incident page API failed, using mock data:', err);
        return this.generateReportWithMock(reportType, filter);
      }
    }

    try {
      const report = await this.getReportFromApi(reportType, filter);
      report.generatedBy = this.getCurrentUser();
      report.charts = this.buildChartsForReport(reportType, report.data);
      return report;
    } catch (err) {
      console.warn('Report API failed, using mock data:', err);
      return this.generateReportWithMock(reportType, filter);
    }
  }

  /**
   * Fetch all incidents via POST incident/page (same API as incident list page).
   */
  private async fetchAllIncidentsFromPageApi(filter?: ReportFilter): Promise<{
    content: any[];
    totalElements: number;
    statusSummary: Record<string, number>;
  }> {
    const pageSize = 100;
    let page = 0;
    let allContent: any[] = [];
    let totalElements = 0;
    let statusSummary: Record<string, number> = {};
    let last = false;

    while (!last) {
      const payload = {
        page,
        size: pageSize,
        search: '',
        startDate: filter?.startDate ? String(filter.startDate).substring(0, 10) : '',
        endDate: filter?.endDate ? String(filter.endDate).substring(0, 10) : '',
        status: filter?.status ? String(filter.status) : ''
      };

      const response: any = await this.auth.createService('incident/page', payload);
      if (!response) {
        break;
      }

      const content = Array.isArray(response.content) ? response.content : [];
      allContent = allContent.concat(content);
      totalElements = Number(response.totalElements) || allContent.length;
      if (response.statusSummary && typeof response.statusSummary === 'object') {
        statusSummary = response.statusSummary;
      }
      last = response.last === true || content.length === 0 || allContent.length >= totalElements;
      page += 1;
    }

    return { content: allContent, totalElements, statusSummary };
  }

  private parseIncidentReportDate(incident: any): Date | undefined {
    const raw = incident?.createdOn ?? incident?.startDate ?? incident?.scheduleDetails?.startDate;
    if (raw == null || String(raw).trim() === '') {
      return undefined;
    }
    const parsed = new Date(String(raw).slice(0, 10));
    return Number.isNaN(parsed.getTime()) ? undefined : parsed;
  }

  private mapIncidentRowForReport(incident: any): IncidentReportData & {
    issue: string;
    priority: string;
    incidentCost: number;
    assignedName: string;
  } {
    const incidentCost = Number(incident?.incidentCost) || 0;
    return {
      incidentId: incident?.incidentId ?? '',
      incidentType: incident?.incidentType ?? '',
      assetId: incident?.assetId ?? '',
      assetName: incident?.assetName ?? '',
      description: incident?.issue ?? '',
      issue: incident?.issue ?? '',
      status: incident?.status ?? '',
      reportedDate: this.parseIncidentReportDate(incident) ?? new Date(),
      incidentCost,
      assignedTo: incident?.assignTo ?? '',
      assignedName: incident?.assignedName ?? incident?.assignTo ?? '',
      priority: incident?.priority ?? ''
    };
  }

  private buildIncidentAnalysisSummaryFromApi(
    incidents: any[],
    statusSummary: Record<string, number>,
    totalElements: number
  ): ReportSummary {
    const counts = mapIncidentStatusSummaryToCount(statusSummary, totalElements);
    const totalCost = incidents.reduce((sum, row) => sum + (Number(row?.incidentCost) || 0), 0);

    return {
      totalRecords: totalElements,
      newIncidents: counts?.newCount ?? 0,
      inProgressIncidents: counts?.inprogres ?? 0,
      onHoldIncidents: counts?.holdCount ?? 0,
      closedIncidents: counts?.closedCount ?? 0,
      cancelledIncidents: counts?.cancelledCount ?? 0,
      totalIncidentCost: totalCost,
      averageIncidentCost: incidents.length > 0 ? totalCost / incidents.length : 0
    };
  }

  private buildIncidentCostSummaryFromApi(rows: Array<{ incidentCost?: number }>): ReportSummary {
    const costs = rows.map(i => Number(i?.incidentCost) || 0).filter(c => c > 0);

    return {
      totalRecords: rows.length,
      totalIncidentCost: costs.reduce((sum, c) => sum + c, 0),
      averageIncidentCost: costs.length > 0 ? costs.reduce((sum, c) => sum + c, 0) / costs.length : 0,
      minIncidentCost: costs.length > 0 ? Math.min(...costs) : 0,
      maxIncidentCost: costs.length > 0 ? Math.max(...costs) : 0
    };
  }

  private attachIncidentDashboardMetadata(
    report: ReportData,
    incidents: any[],
    statusSummary: Record<string, number>,
    totalElements: number
  ): ReportData {
    const incidentDashboard = buildIncidentReportDashboard(incidents, statusSummary, totalElements);
    return {
      ...report,
      metadata: {
        ...(report.metadata ?? {}),
        incidentDashboard
      }
    };
  }

  private async generateIncidentReportFromPageApi(
    reportType: ReportType,
    filter?: ReportFilter
  ): Promise<ReportData> {
    const { content, totalElements, statusSummary } = await this.fetchAllIncidentsFromPageApi(filter);
    const mappedRows = content.map(row => this.mapIncidentRowForReport(row));
    const incidentDashboard = buildIncidentReportDashboard(content, statusSummary, totalElements);

    if (reportType === ReportType.INCIDENT_COST) {
      const costRows = mappedRows.filter(row => row.incidentCost > 0);
      return this.attachIncidentDashboardMetadata(
        {
          reportType: ReportType.INCIDENT_COST,
          title: 'Incident Cost Report',
          generatedDate: new Date(),
          filter,
          data: costRows,
          summary: this.buildIncidentCostSummaryFromApi(costRows)
        },
        content,
        statusSummary,
        totalElements
      );
    }

    return this.attachIncidentDashboardMetadata(
      {
        reportType: ReportType.INCIDENT_ANALYSIS,
        title: 'Incident Analysis Report',
        generatedDate: new Date(),
        filter,
        data: mappedRows,
        summary: this.buildIncidentAnalysisSummaryFromApi(content, statusSummary, totalElements)
      },
      content,
      statusSummary,
      totalElements
    );
  }

  /**
   * Fetch report from API and return envelope (no charts, no generatedBy).
   */
  private getReportFromApi(reportType: ReportType, filter?: ReportFilter): Promise<ReportData> {
    return this.auth.getReportData(reportType as string, filter);
  }

  /**
   * Build charts from report data by type. Returns [] for types without chart config.
   */
  private buildChartsForReport(reportType: ReportType, data: any[]): ChartData[] {
    if (!data || data.length === 0) {
      return [];
    }
    try {
      switch (reportType) {
        case ReportType.ASSET_INVENTORY:
          return [
            this.generateCategoryChart(data),
            this.generateStatusChart(data),
            this.generateLocationChart(data)
          ];
        case ReportType.ASSET_DEPRECIATION:
          return [
            this.generateDepreciationMethodChart(data),
            this.generateDepreciationTrendChart(data)
          ];
        case ReportType.ASSET_LOCATION:
          return [this.generateLocationDistributionChart(data)];
        case ReportType.FINANCIAL_SUMMARY:
          return [this.generateCategoryFinancialChart(data)];
        case ReportType.TCO_REPORT:
          return [this.generateTCOByCategoryChart(data)];
        case ReportType.CONTRACT_STATUS:
        case ReportType.CONTRACT_EXPIRING:
          return [
            this.generateContractStatusChart(data),
            this.generateContractByVendorChart(data)
          ];
        case ReportType.INSURANCE_COVERAGE:
        case ReportType.INSURANCE_EXPIRING:
          return [
            this.generateInsuranceStatusChart(data)
          ];
        case ReportType.CASE_STATUS:
          return [
            this.generateCaseStatusChart(data),
            this.generateCaseTypeChart(data)
          ];
        case ReportType.CASE_JUDGMENT:
          return [this.generateJudgmentTypeChart(data)];
        case ReportType.INCIDENT_ANALYSIS:
          return [
            this.generateIncidentTypeChart(data),
            this.generateIncidentStatusChart(data),
            this.generateIncidentTrendChart(data)
          ];
        case ReportType.INCIDENT_COST:
          return [
            this.generateRepairCostByTypeChart(data),
            this.generateRepairCostTrendChart(data)
          ];
        case ReportType.VENDOR_PERFORMANCE:
          return [
            this.generateVendorSpendChart(data),
            this.generateVendorPurchaseFrequencyChart(data)
          ];
        case ReportType.VENDOR_PURCHASE:
          return [
            this.generatePurchaseByVendorChart(data),
            this.generatePurchaseTrendChart(data)
          ];
        case ReportType.INSPECTIONS_BY_FORM:
          return data.length ? [{
            type: 'column',
            title: 'Inspections by Form',
            data: data.map((d: any) => ({ name: d.formName || d.formId || 'Unknown', y: d.totalInspections || 0 }))
          }] : [];
        case ReportType.INSPECTION_PASS_FAIL_RATE:
          return data.length ? [{
            type: 'pie',
            title: 'Pass vs Fail by Form',
            data: data.flatMap((d: any) => [
              { name: (d.formName || d.formId) + ' Pass', y: d.passCount || 0 },
              { name: (d.formName || d.formId) + ' Fail', y: d.failCount || 0 }
            ]).filter((x: any) => x.y > 0)
          }] : [];
        case ReportType.OVERDUE_INSPECTIONS:
          return data.length ? [{
            type: 'bar',
            title: 'Overdue by Form',
            data: Object.entries(this.groupBy(data as any, 'formName')).map(([name, count]) => ({ name: name || 'Unknown', y: count }))
          }] : [];
        case ReportType.CHAIN_OF_CUSTODY:
          return [
            this.generateTransferTypeChart(data),
            this.generateTransferFrequencyChart(data)
          ];
        case ReportType.AUDIT_TRAIL:
          return [
            this.generateAuditActionChart(data),
            this.generateAuditEntityTypeChart(data)
          ];
        case ReportType.ASSET_PIPELINE:
          return [
            this.generatePipelineStageChart(data),
            this.generatePipelineStatusChart(data)
          ];
        case ReportType.TIME_TO_FORFEITURE:
          return [
            this.generateForfeitureStatusChart(data),
            this.generateForfeitureTrendChart(data)
          ];
        case ReportType.TIME_TO_DISPOSAL:
          return [
            this.generateDisposalMethodChart(data),
            this.generateDisposalTrendChart(data)
          ];
        case ReportType.RECOVERED_VALUE:
          return [
            this.generateRecoveryRateChart(data),
            this.generateRecoveredVsEstimatedChart(data)
          ];
        case ReportType.WORKFLOW_EFFICIENCY:
          return [
            this.generateWorkflowStatusChart(data),
            this.generateWorkflowDurationChart(data)
          ];
        case ReportType.SLA_REPORT:
          return [
            this.generateSLAStatusChart(data),
            this.generateSLATypeChart(data)
          ];
        default:
          return [];
      }
    } catch (err) {
      console.warn('buildChartsForReport error for', reportType, err);
      return [];
    }
  }

  /**
   * Fallback: generate report using mock data (existing per-report methods).
   */
  private generateReportWithMock(reportType: ReportType, filter?: ReportFilter): Promise<ReportData> {
    switch (reportType) {
      case ReportType.ASSET_INVENTORY: return this.generateAssetInventoryReport(filter);
      case ReportType.ASSET_DEPRECIATION: return this.generateAssetDepreciationReport(filter);
      case ReportType.ASSET_LOCATION: return this.generateAssetLocationReport(filter);
      case ReportType.FINANCIAL_SUMMARY: return this.generateFinancialSummaryReport(filter);
      case ReportType.TCO_REPORT: return this.generateTCOReport(filter);
      case ReportType.CONTRACT_STATUS: return this.generateContractStatusReport(filter);
      case ReportType.CONTRACT_EXPIRING: return this.generateExpiringContractsReport(filter);
      case ReportType.INSURANCE_COVERAGE: return this.generateInsuranceCoverageReport(filter);
      case ReportType.INSURANCE_EXPIRING: return this.generateExpiringInsuranceReport(filter);
      case ReportType.CASE_STATUS: return this.generateCaseStatusReport(filter);
      case ReportType.CASE_JUDGMENT: return this.generateJudgmentReport(filter);
      case ReportType.INCIDENT_ANALYSIS: return this.generateIncidentAnalysisReport(filter);
      case ReportType.INCIDENT_COST: return this.generateIncidentCostReport(filter);
      case ReportType.VENDOR_PERFORMANCE: return this.generateVendorPerformanceReport(filter);
      case ReportType.VENDOR_PURCHASE: return this.generateVendorPurchaseHistoryReport(filter);
      case ReportType.INSPECTIONS_BY_FORM: return this.generateInspectionsByFormReport(filter);
      case ReportType.INSPECTION_PASS_FAIL_RATE: return this.generateInspectionPassFailRateReport(filter);
      case ReportType.OVERDUE_INSPECTIONS: return this.generateOverdueInspectionsReport(filter);
      case ReportType.CHAIN_OF_CUSTODY: return this.generateChainOfCustodyReport(filter);
      case ReportType.AUDIT_TRAIL: return this.generateAuditTrailReport(filter);
      case ReportType.ASSET_PIPELINE: return this.generateAssetPipelineReport(filter);
      case ReportType.TIME_TO_FORFEITURE: return this.generateTimeToForfeitureReport(filter);
      case ReportType.TIME_TO_DISPOSAL: return this.generateTimeToDisposalReport(filter);
      case ReportType.RECOVERED_VALUE: return this.generateRecoveredValueReport(filter);
      case ReportType.WORKFLOW_EFFICIENCY: return this.generateWorkflowEfficiencyReport(filter);
      case ReportType.SLA_REPORT: return this.generateSLAReport(filter);
      default:
        return this.generateAssetInventoryReport(filter);
    }
  }

  /**
   * Generate Asset Inventory Report
   */
  async generateAssetInventoryReport(filter?: ReportFilter): Promise<ReportData> {
    const data = this.mockDataService.generateAssetInventoryData(filter, 100);

    const summary: ReportSummary = {
      totalRecords: data.length,
      totalValue: data.reduce((sum, item) => sum + item.currentValue, 0),
      averageValue: data.length > 0 ? data.reduce((sum, item) => sum + item.currentValue, 0) / data.length : 0,
      minValue: data.length > 0 ? Math.min(...data.map(item => item.currentValue)) : 0,
      maxValue: data.length > 0 ? Math.max(...data.map(item => item.currentValue)) : 0
    };

    const charts: ChartData[] = [
      this.generateCategoryChart(data),
      this.generateStatusChart(data),
      this.generateLocationChart(data)
    ];

    return {
      reportType: ReportType.ASSET_INVENTORY,
      title: 'Asset Inventory Report',
      generatedBy: this.getCurrentUser(),
      generatedDate: new Date(),
      filter: filter,
      data: data,
      summary: summary,
      charts: charts
    };
  }

  /**
   * Generate Asset Depreciation Report
   */
  async generateAssetDepreciationReport(filter?: ReportFilter): Promise<ReportData> {
    const data = this.mockDataService.generateAssetDepreciationData(filter, 80);

    const summary: ReportSummary = {
      totalRecords: data.length,
      totalValue: data.reduce((sum, item) => sum + item.purchaseCost, 0),
      totalDepreciation: data.reduce((sum, item) => sum + item.depreciationAmount, 0),
      totalBookValue: data.reduce((sum, item) => sum + item.bookValue, 0),
      averageValue: data.length > 0 ? data.reduce((sum, item) => sum + item.purchaseCost, 0) / data.length : 0
    };

    const charts: ChartData[] = [
      this.generateDepreciationMethodChart(data),
      this.generateDepreciationTrendChart(data)
    ];

    return {
      reportType: ReportType.ASSET_DEPRECIATION,
      title: 'Asset Depreciation Report',
      generatedBy: this.getCurrentUser(),
      generatedDate: new Date(),
      filter: filter,
      data: data,
      summary: summary,
      charts: charts
    };
  }

  /**
   * Generate Asset Location Report
   */
  async generateAssetLocationReport(filter?: ReportFilter): Promise<ReportData> {
    const data = this.mockDataService.generateAssetInventoryData(filter, 100);

    const locationSummary = this.groupByLocation(data);

    const summary: ReportSummary = {
      totalRecords: data.length,
      totalLocations: Object.keys(locationSummary).length,
      totalValue: data.reduce((sum, item) => sum + item.currentValue, 0)
    };

    const charts: ChartData[] = [
      this.generateLocationDistributionChart(data)
    ];

    return {
      reportType: ReportType.ASSET_LOCATION,
      title: 'Asset Location Report',
      generatedBy: this.getCurrentUser(),
      generatedDate: new Date(),
      filter: filter,
      data: data,
      summary: summary,
      charts: charts
    };
  }

  /**
   * Generate Financial Summary Report
   */
  async generateFinancialSummaryReport(filter?: ReportFilter): Promise<ReportData> {
    const financialData = this.mockDataService.generateFinancialSummaryData(filter);

    const summary: ReportSummary = {
      totalAssets: financialData.totalAssets,
      totalValue: financialData.totalValue,
      netValue: financialData.netValue,
      depreciationValue: financialData.depreciationValue,
      currentFiscalYearValue: financialData.currentFiscalYearValue
    };

    const charts: ChartData[] = [
      this.generateCategoryFinancialChart(financialData.categoryBreakdown),
      this.generateBudgetVsActualChart(financialData.budgetVsActual || [])
    ];

    // Convert FinancialSummaryData to array format for report display
    const dataArray = [
      {
        category: 'Summary',
        totalAssets: financialData.totalAssets,
        totalValue: financialData.totalValue,
        netValue: financialData.netValue,
        depreciationValue: financialData.depreciationValue,
        currentFiscalYearValue: financialData.currentFiscalYearValue
      },
      ...financialData.categoryBreakdown.map(cat => ({
        category: cat.category,
        count: cat.count,
        totalValue: cat.totalValue,
        averageValue: cat.averageValue,
        depreciation: cat.depreciation
      }))
    ];

    return {
      reportType: ReportType.FINANCIAL_SUMMARY,
      title: 'Financial Summary Report',
      generatedBy: this.getCurrentUser(),
      generatedDate: new Date(),
      filter: filter,
      data: dataArray,
      summary: summary,
      charts: charts
    };
  }

  /**
   * Generate TCO Report
   */
  async generateTCOReport(filter?: ReportFilter): Promise<ReportData> {
    const data = this.mockDataService.generateTCOData(filter, 60);

    const summary: ReportSummary = {
      totalRecords: data.length,
      totalTCO: data.reduce((sum, item) => sum + item.totalTCO, 0),
      totalPurchaseCost: data.reduce((sum, item) => sum + item.purchaseCost, 0),
      totalMaintenanceCost: data.reduce((sum, item) => sum + item.maintenanceCost, 0),
      totalDepreciation: data.reduce((sum, item) => sum + item.depreciation, 0),
      averageTCO: data.length > 0 ? data.reduce((sum, item) => sum + item.totalTCO, 0) / data.length : 0
    };

    const charts: ChartData[] = [
      this.generateTCOByCategoryChart(data)
    ];

    return {
      reportType: ReportType.TCO_REPORT,
      title: 'Total Cost of Ownership Report',
      generatedBy: this.getCurrentUser(),
      generatedDate: new Date(),
      filter: filter,
      data: data,
      summary: summary,
      charts: charts
    };
  }

  /**
   * Generate Contract Status Report
   */
  async generateContractStatusReport(filter?: ReportFilter): Promise<ReportData> {
    const data = this.mockDataService.generateContractData(filter, 50);

    const summary: ReportSummary = {
      totalRecords: data.length,
      activeContracts: data.filter(c => c.status === 'ACTIVE').length,
      expiringContracts: data.filter(c => c.daysUntilExpiry >= 0 && c.daysUntilExpiry <= 30).length,
      expiredContracts: data.filter(c => c.status === 'EXPIRED').length,
      totalValue: data.reduce((sum, item) => sum + item.cost, 0)
    };

    const charts: ChartData[] = [
      this.generateContractStatusChart(data),
      this.generateContractByVendorChart(data)
    ];

    return {
      reportType: ReportType.CONTRACT_STATUS,
      title: 'Contract Status Report',
      generatedBy: this.getCurrentUser(),
      generatedDate: new Date(),
      filter: filter,
      data: data,
      summary: summary,
      charts: charts
    };
  }

  /**
   * Generate Expiring Contracts Report
   */
  async generateExpiringContractsReport(filter?: ReportFilter): Promise<ReportData> {
    const allContracts = this.mockDataService.generateContractData(filter, 50);
    const data = allContracts.filter(c => c.daysUntilExpiry >= 0 && c.daysUntilExpiry <= 90);

    const summary: ReportSummary = {
      totalRecords: data.length,
      expiring30Days: data.filter(c => c.daysUntilExpiry <= 30).length,
      expiring60Days: data.filter(c => c.daysUntilExpiry > 30 && c.daysUntilExpiry <= 60).length,
      expiring90Days: data.filter(c => c.daysUntilExpiry > 60 && c.daysUntilExpiry <= 90).length,
      totalValue: data.reduce((sum, item) => sum + item.cost, 0)
    };

    return {
      reportType: ReportType.CONTRACT_EXPIRING,
      title: 'Expiring Contracts Report',
      generatedBy: this.getCurrentUser(),
      generatedDate: new Date(),
      filter: filter,
      data: data,
      summary: summary
    };
  }

  /**
   * Generate Insurance Coverage Report
   */
  async generateInsuranceCoverageReport(filter?: ReportFilter): Promise<ReportData> {
    const data = this.mockDataService.generateInsuranceData(filter, 40);

    const summary: ReportSummary = {
      totalRecords: data.length,
      totalCoverage: data.reduce((sum, item) => sum + item.coverageAmount, 0),
      totalPremium: data.reduce((sum, item) => sum + item.premium, 0),
      activePolicies: data.filter(i => i.status === 'ACTIVE').length,
      expiringPolicies: data.filter(i => i.daysUntilExpiry >= 0 && i.daysUntilExpiry <= 30).length,
      totalAssetsCovered: data.reduce((sum, item) => sum + item.assetsCovered, 0)
    };

    const charts: ChartData[] = [
      this.generateInsuranceTypeChart(data),
      this.generateInsuranceStatusChart(data)
    ];

    return {
      reportType: ReportType.INSURANCE_COVERAGE,
      title: 'Insurance Coverage Report',
      generatedBy: this.getCurrentUser(),
      generatedDate: new Date(),
      filter: filter,
      data: data,
      summary: summary,
      charts: charts
    };
  }

  /**
   * Generate Expiring Insurance Report
   */
  async generateExpiringInsuranceReport(filter?: ReportFilter): Promise<ReportData> {
    const allPolicies = this.mockDataService.generateInsuranceData(filter, 40);
    const data = allPolicies.filter(p => p.daysUntilExpiry >= 0 && p.daysUntilExpiry <= 90);

    const summary: ReportSummary = {
      totalRecords: data.length,
      expiring30Days: data.filter(p => p.daysUntilExpiry <= 30).length,
      expiring60Days: data.filter(p => p.daysUntilExpiry > 30 && p.daysUntilExpiry <= 60).length,
      expiring90Days: data.filter(p => p.daysUntilExpiry > 60 && p.daysUntilExpiry <= 90).length,
      totalCoverage: data.reduce((sum, item) => sum + item.coverageAmount, 0)
    };

    return {
      reportType: ReportType.INSURANCE_EXPIRING,
      title: 'Expiring Insurance Policies Report',
      generatedBy: this.getCurrentUser(),
      generatedDate: new Date(),
      filter: filter,
      data: data,
      summary: summary
    };
  }

  /**
   * Generate Case Status Report
   */
  async generateCaseStatusReport(filter?: ReportFilter): Promise<ReportData> {
    const data = this.mockDataService.generateCaseData(filter, 30);

    const summary: ReportSummary = {
      totalRecords: data.length,
      activeCases: data.filter(c => c.status === 'ACTIVE').length,
      closedCases: data.filter(c => c.status === 'CLOSED').length,
      pendingCases: data.filter(c => c.status === 'PENDING').length,
      totalJudgments: data.reduce((sum, item) => sum + item.judgmentCount, 0),
      totalMilestones: data.reduce((sum, item) => sum + item.milestoneCount, 0)
    };

    const charts: ChartData[] = [
      this.generateCaseStatusChart(data),
      this.generateCaseTypeChart(data)
    ];

    return {
      reportType: ReportType.CASE_STATUS,
      title: 'Case Status Report',
      generatedBy: this.getCurrentUser(),
      generatedDate: new Date(),
      filter: filter,
      data: data,
      summary: summary,
      charts: charts
    };
  }

  /**
   * Generate Judgment Report
   */
  async generateJudgmentReport(filter?: ReportFilter): Promise<ReportData> {
    const data = this.mockDataService.generateJudgmentData(filter, 20);

    const summary: ReportSummary = {
      totalRecords: data.length,
      totalJudgmentAmount: data.reduce((sum, item) => sum + item.judgmentAmount, 0),
      finalJudgments: data.filter(j => j.isFinal).length,
      averageJudgmentAmount: data.length > 0 ? data.reduce((sum, item) => sum + item.judgmentAmount, 0) / data.length : 0
    };

    const charts: ChartData[] = [
      this.generateJudgmentTypeChart(data)
    ];

    return {
      reportType: ReportType.CASE_JUDGMENT,
      title: 'Judgment Report',
      generatedBy: this.getCurrentUser(),
      generatedDate: new Date(),
      filter: filter,
      data: data,
      summary: summary,
      charts: charts
    };
  }

  /**
   * Generate Incident Analysis Report
   */
  async generateIncidentAnalysisReport(filter?: ReportFilter): Promise<ReportData> {
    const data = this.mockDataService.generateIncidentData(filter, 70).map((row) => ({
      ...row,
      incidentCost: Number(row.repairCost) || 0
    }));
    const statusSummary = this.buildStatusSummaryFromIncidentRows(data);

    const summary: ReportSummary = {
      totalRecords: data.length,
      resolvedIncidents: data.filter(i => i.status === 'RESOLVED').length,
      openIncidents: data.filter(i => i.status === 'OPEN').length,
      inProgressIncidents: data.filter(i => i.status === 'IN_PROGRESS').length,
      totalIncidentCost: data.reduce((sum, item) => sum + (Number((item as any).incidentCost) || 0), 0),
      averageResolutionTime: this.calculateAverageResolutionTime(data)
    };

    return this.attachIncidentDashboardMetadata(
      {
        reportType: ReportType.INCIDENT_ANALYSIS,
        title: 'Incident Analysis Report',
        generatedBy: this.getCurrentUser(),
        generatedDate: new Date(),
        filter: filter,
        data: data,
        summary: summary,
        charts: []
      },
      data,
      statusSummary,
      data.length
    );
  }

  /**
   * Generate Incident Cost Report
   */
  async generateIncidentCostReport(filter?: ReportFilter): Promise<ReportData> {
    const allIncidents = this.mockDataService.generateIncidentData(filter, 70);
    const data = allIncidents
      .map((row) => ({ ...row, incidentCost: Number(row.repairCost) || 0 }))
      .filter(i => i.incidentCost > 0);
    const statusSummary = this.buildStatusSummaryFromIncidentRows(allIncidents);

    const summary: ReportSummary = {
      totalRecords: data.length,
      totalIncidentCost: data.reduce((sum, item) => sum + (item.incidentCost || 0), 0),
      averageIncidentCost: data.length > 0
        ? data.reduce((sum, item) => sum + (item.incidentCost || 0), 0) / data.length
        : 0,
      minIncidentCost: data.length > 0 ? Math.min(...data.map(item => item.incidentCost || 0)) : 0,
      maxIncidentCost: data.length > 0 ? Math.max(...data.map(item => item.incidentCost || 0)) : 0
    };

    return this.attachIncidentDashboardMetadata(
      {
        reportType: ReportType.INCIDENT_COST,
        title: 'Incident Cost Report',
        generatedBy: this.getCurrentUser(),
        generatedDate: new Date(),
        filter: filter,
        data: data,
        summary: summary,
        charts: []
      },
      allIncidents,
      statusSummary,
      allIncidents.length
    );
  }

  private buildStatusSummaryFromIncidentRows(rows: any[]): Record<string, number> {
    const summary: Record<string, number> = {};
    rows.forEach((row) => {
      const key = String(row?.status ?? '')
        .trim()
        .toUpperCase()
        .replace(/\s+/g, '_');
      if (!key) return;
      summary[key] = (summary[key] ?? 0) + 1;
    });
    return summary;
  }

  /**
   * Generate Vendor Performance Report
   */
  async generateVendorPerformanceReport(filter?: ReportFilter): Promise<ReportData> {
    const data = this.mockDataService.generateVendorData(filter, 15);

    const summary: ReportSummary = {
      totalRecords: data.length,
      totalPurchases: data.reduce((sum, item) => sum + item.totalPurchases, 0),
      totalPurchaseCount: data.reduce((sum, item) => sum + item.purchaseCount, 0),
      totalContractValue: data.reduce((sum, item) => sum + item.totalContractValue, 0),
      averagePurchaseValue: data.length > 0 ? data.reduce((sum, item) => sum + item.averagePurchaseValue, 0) / data.length : 0
    };

    const charts: ChartData[] = [
      this.generateVendorSpendChart(data),
      this.generateVendorPurchaseFrequencyChart(data)
    ];

    return {
      reportType: ReportType.VENDOR_PERFORMANCE,
      title: 'Vendor Performance Report',
      generatedBy: this.getCurrentUser(),
      generatedDate: new Date(),
      filter: filter,
      data: data,
      summary: summary,
      charts: charts
    };
  }

  /**
   * Generate Vendor Purchase History Report
   */
  async generateVendorPurchaseHistoryReport(filter?: ReportFilter): Promise<ReportData> {
    const data = this.mockDataService.generateVendorPurchaseData(filter, 100);

    const summary: ReportSummary = {
      totalRecords: data.length,
      totalPurchaseValue: data.reduce((sum, item) => sum + item.purchaseCost, 0),
      averagePurchaseValue: data.length > 0 ? data.reduce((sum, item) => sum + item.purchaseCost, 0) / data.length : 0,
      uniqueVendors: new Set(data.map(item => item.vendorId)).size
    };

    const charts: ChartData[] = [
      this.generatePurchaseByVendorChart(data),
      this.generatePurchaseTrendChart(data)
    ];

    return {
      reportType: ReportType.VENDOR_PURCHASE,
      title: 'Vendor Purchase History Report',
      generatedBy: this.getCurrentUser(),
      generatedDate: new Date(),
      filter: filter,
      data: data,
      summary: summary,
      charts: charts
    };
  }

  /**
   * Generate Chain of Custody Report
   */
  async generateChainOfCustodyReport(filter?: ReportFilter): Promise<ReportData> {
    const data = this.mockDataService.generateCustodyTransferData(filter, 60);

    const summary: ReportSummary = {
      totalRecords: data.length,
      manualTransfers: data.filter(t => t.transferType === 'MANUAL').length,
      automaticTransfers: data.filter(t => t.transferType === 'AUTOMATIC').length,
      uniqueAssets: new Set(data.map(item => item.assetId)).size
    };

    const charts: ChartData[] = [
      this.generateTransferTypeChart(data),
      this.generateTransferFrequencyChart(data)
    ];

    return {
      reportType: ReportType.CHAIN_OF_CUSTODY,
      title: 'Chain of Custody Report',
      generatedBy: this.getCurrentUser(),
      generatedDate: new Date(),
      filter: filter,
      data: data,
      summary: summary,
      charts: charts
    };
  }

  /**
   * Generate Audit Trail Report
   */
  async generateAuditTrailReport(filter?: ReportFilter): Promise<ReportData> {
    const data = this.mockDataService.generateAuditTrailData(filter, 150);

    const summary: ReportSummary = {
      totalRecords: data.length,
      successActions: data.filter(a => a.result === 'SUCCESS').length,
      failureActions: data.filter(a => a.result === 'FAILURE').length,
      uniqueUsers: new Set(data.map(item => item.userId)).size,
      uniqueEntities: new Set(data.map(item => item.entityType)).size
    };

    const charts: ChartData[] = [
      this.generateAuditActionChart(data),
      this.generateAuditEntityTypeChart(data),
      this.generateAuditTrendChart(data)
    ];

    return {
      reportType: ReportType.AUDIT_TRAIL,
      title: 'Audit Trail Report',
      generatedBy: this.getCurrentUser(),
      generatedDate: new Date(),
      filter: filter,
      data: data,
      summary: summary,
      charts: charts
    };
  }

  /**
   * Generate Asset Pipeline Dashboard Report
   */
  async generateAssetPipelineReport(filter?: ReportFilter): Promise<ReportData> {
    const data = this.mockDataService.generateAssetPipelineData(filter, 80);

    const summary: ReportSummary = {
      totalRecords: data.length,
      inProgress: data.filter(a => a.status === 'IN_PROGRESS').length,
      pending: data.filter(a => a.status === 'PENDING').length,
      completed: data.filter(a => a.status === 'COMPLETED').length,
      blocked: data.filter(a => a.status === 'BLOCKED').length,
      averageDaysInStage: data.length > 0 ? data.reduce((sum, item) => sum + item.daysInStage, 0) / data.length : 0
    };

    const charts: ChartData[] = [
      this.generatePipelineStageChart(data),
      this.generatePipelineStatusChart(data),
      this.generatePipelineTrendChart(data)
    ];

    return {
      reportType: ReportType.ASSET_PIPELINE,
      title: 'Asset Pipeline Dashboard',
      generatedBy: this.getCurrentUser(),
      generatedDate: new Date(),
      filter: filter,
      data: data,
      summary: summary,
      charts: charts
    };
  }

  /**
   * Generate Time to Forfeiture Report
   */
  async generateTimeToForfeitureReport(filter?: ReportFilter): Promise<ReportData> {
    const data = this.mockDataService.generateTimeToForfeitureData(filter, 50);
    const completed = data.filter(d => d.daysToForfeiture !== undefined);

    const summary: ReportSummary = {
      totalRecords: data.length,
      forfeited: data.filter(d => d.status === 'FORFEITED').length,
      pending: data.filter(d => d.status === 'PENDING').length,
      averageDaysToForfeiture: completed.length > 0 ? completed.reduce((sum, item) => sum + (item.daysToForfeiture || 0), 0) / completed.length : 0,
      minDaysToForfeiture: completed.length > 0 ? Math.min(...completed.map(item => item.daysToForfeiture || 0)) : 0,
      maxDaysToForfeiture: completed.length > 0 ? Math.max(...completed.map(item => item.daysToForfeiture || 0)) : 0
    };

    const charts: ChartData[] = [
      this.generateForfeitureStatusChart(data),
      this.generateForfeitureTrendChart(data)
    ];

    return {
      reportType: ReportType.TIME_TO_FORFEITURE,
      title: 'Time to Forfeiture Metrics',
      generatedBy: this.getCurrentUser(),
      generatedDate: new Date(),
      filter: filter,
      data: data,
      summary: summary,
      charts: charts
    };
  }

  /**
   * Generate Time to Disposal Report
   */
  async generateTimeToDisposalReport(filter?: ReportFilter): Promise<ReportData> {
    const data = this.mockDataService.generateTimeToDisposalData(filter, 40);
    const completed = data.filter(d => d.daysToDisposal !== undefined);

    const summary: ReportSummary = {
      totalRecords: data.length,
      disposed: data.filter(d => d.status === 'DISPOSED').length,
      pending: data.filter(d => d.status === 'PENDING').length,
      averageDaysToDisposal: completed.length > 0 ? completed.reduce((sum, item) => sum + (item.daysToDisposal || 0), 0) / completed.length : 0,
      minDaysToDisposal: completed.length > 0 ? Math.min(...completed.map(item => item.daysToDisposal || 0)) : 0,
      maxDaysToDisposal: completed.length > 0 ? Math.max(...completed.map(item => item.daysToDisposal || 0)) : 0
    };

    const charts: ChartData[] = [
      this.generateDisposalMethodChart(data),
      this.generateDisposalTrendChart(data)
    ];

    return {
      reportType: ReportType.TIME_TO_DISPOSAL,
      title: 'Time to Disposal Metrics',
      generatedBy: this.getCurrentUser(),
      generatedDate: new Date(),
      filter: filter,
      data: data,
      summary: summary,
      charts: charts
    };
  }

  /**
   * Generate Recovered Value Report
   */
  async generateRecoveredValueReport(filter?: ReportFilter): Promise<ReportData> {
    const data = this.mockDataService.generateRecoveredValueData(filter, 60);

    const summary: ReportSummary = {
      totalRecords: data.length,
      totalEstimatedValue: data.reduce((sum, item) => sum + item.estimatedValue, 0),
      totalRecoveredValue: data.reduce((sum, item) => sum + item.recoveredValue, 0),
      averageRecoveryRate: data.length > 0 ? data.reduce((sum, item) => sum + item.recoveryRate, 0) / data.length : 0,
      totalVariance: data.reduce((sum, item) => sum + item.variance, 0)
    };

    const charts: ChartData[] = [
      this.generateRecoveryRateChart(data),
      this.generateRecoveredVsEstimatedChart(data),
      this.generateRecoveryByMethodChart(data)
    ];

    return {
      reportType: ReportType.RECOVERED_VALUE,
      title: 'Recovered Value vs Estimated Value Report',
      generatedBy: this.getCurrentUser(),
      generatedDate: new Date(),
      filter: filter,
      data: data,
      summary: summary,
      charts: charts
    };
  }

  /**
   * Generate Workflow Efficiency Report
   */
  async generateWorkflowEfficiencyReport(filter?: ReportFilter): Promise<ReportData> {
    const data = this.mockDataService.generateWorkflowEfficiencyData(filter, 70);
    const completed = data.filter(d => d.duration !== undefined);

    const summary: ReportSummary = {
      totalRecords: data.length,
      completed: data.filter(d => d.status === 'COMPLETED').length,
      inProgress: data.filter(d => d.status === 'IN_PROGRESS').length,
      blocked: data.filter(d => d.status === 'BLOCKED').length,
      averageDuration: completed.length > 0 ? completed.reduce((sum, item) => sum + (item.duration || 0), 0) / completed.length : 0,
      averageStepDuration: completed.length > 0 ? completed.reduce((sum, item) => sum + (item.averageStepDuration || 0), 0) / completed.length : 0
    };

    const charts: ChartData[] = [
      this.generateWorkflowStatusChart(data),
      this.generateWorkflowDurationChart(data),
      this.generateWorkflowBottleneckChart(data)
    ];

    return {
      reportType: ReportType.WORKFLOW_EFFICIENCY,
      title: 'Workflow Efficiency Report',
      generatedBy: this.getCurrentUser(),
      generatedDate: new Date(),
      filter: filter,
      data: data,
      summary: summary,
      charts: charts
    };
  }

  /**
   * Generate SLA Report
   */
  async generateSLAReport(filter?: ReportFilter): Promise<ReportData> {
    const data = this.mockDataService.generateSLAData(filter, 100);

    const summary: ReportSummary = {
      totalRecords: data.length,
      met: data.filter(d => d.slaStatus === 'MET').length,
      atRisk: data.filter(d => d.slaStatus === 'AT_RISK').length,
      breached: data.filter(d => d.slaStatus === 'BREACHED').length,
      completionRate: data.length > 0 ? (data.filter(d => d.status === 'COMPLETED').length / data.length) * 100 : 0
    };

    const charts: ChartData[] = [
      this.generateSLAStatusChart(data),
      this.generateSLATypeChart(data),
      this.generateSLATrendChart(data)
    ];

    return {
      reportType: ReportType.SLA_REPORT,
      title: 'SLA Compliance Report',
      generatedBy: this.getCurrentUser(),
      generatedDate: new Date(),
      filter: filter,
      data: data,
      summary: summary,
      charts: charts
    };
  }

  /**
   * Phase 2: Inspections by form report
   */
  async generateInspectionsByFormReport(filter?: ReportFilter): Promise<ReportData> {
    const dateFrom = filter?.startDate ? String(filter.startDate).substring(0, 10) : undefined;
    const dateTo = filter?.endDate ? String(filter.endDate).substring(0, 10) : undefined;
    const inspections = await this.inspectionService.getInspections({
      formId: filter?.formId,
      dateFrom,
      dateTo
    });
    const forms = await this.inspectionService.getForms({});
    const formNames: Record<string, string> = {};
    forms.forEach(f => { if (f.formId) formNames[f.formId] = f.name; });
    const byForm: Record<string, { formId: string; formName: string; count: number; completed: number }> = {};
    inspections.forEach(inv => {
      const fid = inv.formId || 'unknown';
      if (!byForm[fid]) byForm[fid] = { formId: fid, formName: formNames[fid] || fid, count: 0, completed: 0 };
      byForm[fid].count++;
      if (inv.status === 'COMPLETED') byForm[fid].completed++;
    });
    const data = Object.values(byForm).map(v => ({
      formId: v.formId,
      formName: v.formName,
      totalInspections: v.count,
      completed: v.completed,
      completionRate: v.count > 0 ? ((v.completed / v.count) * 100).toFixed(1) + '%' : '0%'
    }));
    const summary: ReportSummary = {
      totalRecords: data.length,
      totalInspections: inspections.length,
      totalCompleted: inspections.filter(i => i.status === 'COMPLETED').length
    };
    const charts: ChartData[] = data.length ? [{
      type: 'column',
      title: 'Inspections by Form',
      data: data.map(d => ({ name: d.formName, y: d.totalInspections }))
    }] : [];
    return {
      reportType: ReportType.INSPECTIONS_BY_FORM,
      title: 'Inspections by Form',
      generatedBy: this.getCurrentUser(),
      generatedDate: new Date(),
      filter: filter,
      data: data,
      summary: summary,
      charts: charts
    };
  }

  /**
   * Phase 2: Pass/fail rate by form (completed inspections with response aggregation)
   */
  async generateInspectionPassFailRateReport(filter?: ReportFilter): Promise<ReportData> {
    const dateFrom = filter?.startDate ? String(filter.startDate).substring(0, 10) : undefined;
    const dateTo = filter?.endDate ? String(filter.endDate).substring(0, 10) : undefined;
    const inspections = await this.inspectionService.getInspections({
      status: 'COMPLETED',
      formId: filter?.formId,
      dateFrom,
      dateTo
    });
    const forms = await this.inspectionService.getForms({});
    const formNames: Record<string, string> = {};
    forms.forEach(f => { if (f.formId) formNames[f.formId] = f.name; });
    const byForm: Record<string, { pass: number; fail: number; total: number }> = {};
    for (const inv of inspections) {
      const fid = inv.formId || 'unknown';
      if (!byForm[fid]) byForm[fid] = { pass: 0, fail: 0, total: 0 };
      const responses = inv.responses || [];
      responses.forEach((r: any) => {
        if (r.passFail === true) byForm[fid].pass++;
        else if (r.passFail === false) byForm[fid].fail++;
      });
      byForm[fid].total += responses.length;
    }
    const data = Object.entries(byForm).map(([formId, v]) => {
      const total = v.pass + v.fail;
      const rate = total > 0 ? ((v.pass / total) * 100).toFixed(1) : '0';
      return {
        formId,
        formName: formNames[formId] || formId,
        passCount: v.pass,
        failCount: v.fail,
        totalResponses: total,
        passRatePercent: rate + '%'
      };
    });
    const summary: ReportSummary = {
      totalRecords: data.length,
      totalPass: data.reduce((s, d) => s + (d.passCount || 0), 0),
      totalFail: data.reduce((s, d) => s + (d.failCount || 0), 0)
    };
    const charts: ChartData[] = data.length ? [{
      type: 'pie',
      title: 'Pass vs Fail by Form',
      data: data.flatMap(d => [
        { name: (d.formName || d.formId) + ' Pass', y: d.passCount || 0 },
        { name: (d.formName || d.formId) + ' Fail', y: d.failCount || 0 }
      ]).filter(x => x.y > 0)
    }] : [];
    return {
      reportType: ReportType.INSPECTION_PASS_FAIL_RATE,
      title: 'Inspection Pass/Fail Rate by Form',
      generatedBy: this.getCurrentUser(),
      generatedDate: new Date(),
      filter: filter,
      data: data,
      summary: summary,
      charts: charts
    };
  }

  /**
   * Phase 2: Overdue inspections (scheduled date in the past, not completed)
   */
  async generateOverdueInspectionsReport(filter?: ReportFilter): Promise<ReportData> {
    const today = new Date().toISOString().substring(0, 10);
    const inspections = await this.inspectionService.getInspections({
      dateTo: today,
      formId: filter?.formId,
      siteId: filter?.siteId
    });
    const overdue = inspections.filter(i =>
      i.scheduledDate && i.scheduledDate <= today &&
      i.status !== 'COMPLETED' && i.status !== 'CANCELLED'
    );
    const data = overdue.map(i => ({
      inspectionId: i.inspectionId,
      formName: i.formName || i.formId,
      scheduledDate: i.scheduledDate,
      status: i.status,
      inspectorName: i.inspectorName || i.inspectorId,
      assetName: i.assetName,
      siteName: i.siteName,
      daysOverdue: Math.floor((new Date().getTime() - new Date(i.scheduledDate).getTime()) / (24 * 60 * 60 * 1000))
    }));
    const summary: ReportSummary = {
      totalRecords: data.length,
      totalOverdue: data.length
    };
    return {
      reportType: ReportType.OVERDUE_INSPECTIONS,
      title: 'Overdue Inspections',
      generatedBy: this.getCurrentUser(),
      generatedDate: new Date(),
      filter: filter,
      data: data,
      summary: summary,
      charts: []
    };
  }

  // Chart Generation Helper Methods

  private generateCategoryChart(data: AssetInventoryData[]): ChartData {
    const categoryCount = this.groupBy(data, 'category');
    const chartData = Object.entries(categoryCount).map(([name, count]) => ({
      name: name,
      y: count as number
    }));

    return {
      type: 'pie',
      title: 'Assets by Category',
      data: chartData
    };
  }

  private generateStatusChart(data: AssetInventoryData[]): ChartData {
    const statusCount = this.groupBy(data, 'status');
    const chartData = Object.entries(statusCount).map(([name, count]) => ({
      name: name,
      y: count as number
    }));

    return {
      type: 'pie',
      title: 'Assets by Status',
      data: chartData
    };
  }

  private generateLocationChart(data: AssetInventoryData[]): ChartData {
    const locationCount = this.groupBy(data, 'site');
    const chartData = Object.entries(locationCount).map(([name, count]) => ({
      name: name,
      y: count as number
    }));

    return {
      type: 'bar',
      title: 'Assets by Location',
      data: chartData
    };
  }

  private generateDepreciationMethodChart(data: AssetDepreciationData[]): ChartData {
    const methodCount = this.groupBy(data, 'depreciationMethod');
    const chartData = Object.entries(methodCount).map(([name, count]) => ({
      name: name,
      y: count as number
    }));

    return {
      type: 'pie',
      title: 'Depreciation by Method',
      data: chartData
    };
  }

  private generateDepreciationTrendChart(data: AssetDepreciationData[]): ChartData {
    // Group by month
    const monthlyData = this.groupByMonth(data, 'depreciationDate', 'depreciationAmount');
    const categories = Object.keys(monthlyData).sort();
    const series = [{
      name: 'Depreciation',
      data: categories.map(cat => monthlyData[cat] as number)
    }];

    return {
      type: 'line',
      title: 'Depreciation Trend',
      data: [],
      categories: categories,
      series: series
    };
  }

  private generateLocationDistributionChart(data: AssetInventoryData[]): ChartData {
    const locationCount = this.groupBy(data, 'site');
    const chartData = Object.entries(locationCount).map(([name, count]) => ({
      name: name,
      y: count as number
    }));

    return {
      type: 'column',
      title: 'Asset Distribution by Location',
      data: chartData
    };
  }

  private generateCategoryFinancialChart(data: CategoryFinancial[]): ChartData {
    const chartData = data.map(item => ({
      name: item.category,
      y: item.totalValue
    }));

    return {
      type: 'bar',
      title: 'Financial Value by Category',
      data: chartData
    };
  }

  private generateBudgetVsActualChart(data: BudgetComparison[]): ChartData {
    const categories = data.map(item => item.category);
    const budgetSeries = {
      name: 'Budgeted',
      data: data.map(item => item.budgeted)
    };
    const actualSeries = {
      name: 'Actual',
      data: data.map(item => item.actual)
    };

    return {
      type: 'column',
      title: 'Budget vs Actual',
      data: [],
      categories: categories,
      series: [budgetSeries, actualSeries]
    };
  }

  private generateTCOByCategoryChart(data: TCOData[]): ChartData {
    const categoryTCO = this.groupBySum(data, 'category', 'totalTCO');
    const chartData = Object.entries(categoryTCO).map(([name, value]) => ({
      name: name,
      y: value as number
    }));

    return {
      type: 'bar',
      title: 'TCO by Category',
      data: chartData
    };
  }

  private generateContractStatusChart(data: ContractReportData[]): ChartData {
    const statusCount = this.groupBy(data, 'status');
    const chartData = Object.entries(statusCount).map(([name, count]) => ({
      name: name,
      y: count as number
    }));

    return {
      type: 'pie',
      title: 'Contracts by Status',
      data: chartData
    };
  }

  private generateContractByVendorChart(data: ContractReportData[]): ChartData {
    const vendorCount = this.groupBy(data, 'vendor');
    const chartData = Object.entries(vendorCount).map(([name, count]) => ({
      name: name,
      y: count as number
    }));

    return {
      type: 'bar',
      title: 'Contracts by Vendor',
      data: chartData
    };
  }

  private generateInsuranceTypeChart(data: InsuranceReportData[]): ChartData {
    const typeCount = this.groupBy(data, 'insuranceType');
    const chartData = Object.entries(typeCount).map(([name, count]) => ({
      name: name,
      y: count as number
    }));

    return {
      type: 'pie',
      title: 'Insurance by Type',
      data: chartData
    };
  }

  private generateInsuranceStatusChart(data: InsuranceReportData[]): ChartData {
    const statusCount = this.groupBy(data, 'status');
    const chartData = Object.entries(statusCount).map(([name, count]) => ({
      name: name,
      y: count as number
    }));

    return {
      type: 'pie',
      title: 'Insurance by Status',
      data: chartData
    };
  }

  private generateCaseStatusChart(data: CaseReportData[]): ChartData {
    const statusCount = this.groupBy(data, 'status');
    const chartData = Object.entries(statusCount).map(([name, count]) => ({
      name: name,
      y: count as number
    }));

    return {
      type: 'pie',
      title: 'Cases by Status',
      data: chartData
    };
  }

  private generateCaseTypeChart(data: CaseReportData[]): ChartData {
    const typeCount = this.groupBy(data, 'caseType');
    const chartData = Object.entries(typeCount).map(([name, count]) => ({
      name: name,
      y: count as number
    }));

    return {
      type: 'bar',
      title: 'Cases by Type',
      data: chartData
    };
  }

  private generateJudgmentTypeChart(data: JudgmentData[]): ChartData {
    const typeCount = this.groupBy(data, 'judgmentType');
    const chartData = Object.entries(typeCount).map(([name, count]) => ({
      name: name,
      y: count as number
    }));

    return {
      type: 'pie',
      title: 'Judgments by Type',
      data: chartData
    };
  }

  private generateIncidentTypeChart(data: IncidentReportData[]): ChartData {
    const typeCount = this.groupBy(data, 'incidentType');
    const chartData = Object.entries(typeCount).map(([name, count]) => ({
      name: formatIncidentTypeLabel(name),
      y: count as number
    }));

    return {
      type: 'pie',
      title: 'Incidents by Type',
      data: chartData
    };
  }

  private generateIncidentStatusChart(data: IncidentReportData[]): ChartData {
    const statusCount = this.groupBy(data, 'status');
    const chartData = Object.entries(statusCount).map(([name, count]) => ({
      name: name,
      y: count as number
    }));

    return {
      type: 'pie',
      title: 'Incidents by Status',
      data: chartData
    };
  }

  private generateIncidentTrendChart(data: IncidentReportData[]): ChartData {
    const monthlyData = this.groupByMonth(data, 'reportedDate', 'incidentId');
    const categories = Object.keys(monthlyData).sort();
    const series = [{
      name: 'Incidents',
      data: categories.map(cat => (monthlyData[cat] as any[]).length)
    }];

    return {
      type: 'line',
      title: 'Incident Trend',
      data: [],
      categories: categories,
      series: series
    };
  }

  private generateRepairCostByTypeChart(data: IncidentReportData[]): ChartData {
    const typeCost = this.groupBySum(data, 'incidentType', 'incidentCost' as keyof IncidentReportData);
    const chartData = Object.entries(typeCost).map(([name, value]) => ({
      name: formatIncidentTypeLabel(name),
      y: value as number
    }));

    return {
      type: 'bar',
      title: 'Repair Cost by Incident Type',
      data: chartData
    };
  }

  private generateRepairCostTrendChart(data: IncidentReportData[]): ChartData {
    const monthlyData = this.groupByMonth(data, 'reportedDate', 'incidentCost' as keyof IncidentReportData);
    const categories = Object.keys(monthlyData).sort();
    const series = [{
      name: 'Repair Cost',
      data: categories.map(cat => monthlyData[cat] as number)
    }];

    return {
      type: 'line',
      title: 'Repair Cost Trend',
      data: [],
      categories: categories,
      series: series
    };
  }

  private generateVendorSpendChart(data: VendorReportData[]): ChartData {
    const chartData = data.map(item => ({
      name: item.vendorName,
      y: item.totalPurchases
    }));

    return {
      type: 'bar',
      title: 'Total Spend by Vendor',
      data: chartData
    };
  }

  private generateVendorPurchaseFrequencyChart(data: VendorReportData[]): ChartData {
    const chartData = data.map(item => ({
      name: item.vendorName,
      y: item.purchaseCount
    }));

    return {
      type: 'bar',
      title: 'Purchase Frequency by Vendor',
      data: chartData
    };
  }

  private generatePurchaseByVendorChart(data: VendorPurchaseData[]): ChartData {
    const vendorCount = this.groupBy(data, 'vendorName');
    const chartData = Object.entries(vendorCount).map(([name, count]) => ({
      name: name,
      y: count as number
    }));

    return {
      type: 'pie',
      title: 'Purchases by Vendor',
      data: chartData
    };
  }

  private generatePurchaseTrendChart(data: VendorPurchaseData[]): ChartData {
    const monthlyData = this.groupByMonth(data, 'purchaseDate', 'purchaseCost');
    const categories = Object.keys(monthlyData).sort();
    const series = [{
      name: 'Purchase Value',
      data: categories.map(cat => monthlyData[cat] as number)
    }];

    return {
      type: 'line',
      title: 'Purchase Trend',
      data: [],
      categories: categories,
      series: series
    };
  }

  private generateTransferTypeChart(data: CustodyTransferData[]): ChartData {
    const typeCount = this.groupBy(data, 'transferType');
    const chartData = Object.entries(typeCount).map(([name, count]) => ({
      name: name,
      y: count as number
    }));

    return {
      type: 'pie',
      title: 'Custody Transfers by Type',
      data: chartData
    };
  }

  private generateTransferFrequencyChart(data: CustodyTransferData[]): ChartData {
    const monthlyData = this.groupByMonth(data, 'transferDate', 'transferId');
    const categories = Object.keys(monthlyData).sort();
    const series = [{
      name: 'Transfers',
      data: categories.map(cat => (monthlyData[cat] as any[]).length)
    }];

    return {
      type: 'line',
      title: 'Transfer Frequency Trend',
      data: [],
      categories: categories,
      series: series
    };
  }

  private generateAuditActionChart(data: AuditTrailData[]): ChartData {
    const actionCount = this.groupBy(data, 'action');
    const chartData = Object.entries(actionCount).map(([name, count]) => ({
      name: name,
      y: count as number
    }));

    return {
      type: 'pie',
      title: 'Audit Actions',
      data: chartData
    };
  }

  private generateAuditEntityTypeChart(data: AuditTrailData[]): ChartData {
    const entityCount = this.groupBy(data, 'entityType');
    const chartData = Object.entries(entityCount).map(([name, count]) => ({
      name: name,
      y: count as number
    }));

    return {
      type: 'bar',
      title: 'Audit by Entity Type',
      data: chartData
    };
  }

  private generateAuditTrendChart(data: AuditTrailData[]): ChartData {
    const monthlyData = this.groupByMonth(data, 'timestamp', 'auditId');
    const categories = Object.keys(monthlyData).sort();
    const series = [{
      name: 'Audit Events',
      data: categories.map(cat => (monthlyData[cat] as any[]).length)
    }];

    return {
      type: 'line',
      title: 'Audit Activity Trend',
      data: [],
      categories: categories,
      series: series
    };
  }

  // New chart methods for pipeline and performance reports

  private generatePipelineStageChart(data: AssetPipelineData[]): ChartData {
    const stageCount = this.groupBy(data, 'currentStage');
    const chartData = Object.entries(stageCount).map(([name, count]) => ({
      name: name,
      y: count as number
    }));

    return {
      type: 'pie',
      title: 'Assets by Pipeline Stage',
      data: chartData
    };
  }

  private generatePipelineStatusChart(data: AssetPipelineData[]): ChartData {
    const statusCount = this.groupBy(data, 'status');
    const chartData = Object.entries(statusCount).map(([name, count]) => ({
      name: name,
      y: count as number
    }));

    return {
      type: 'pie',
      title: 'Pipeline Status Distribution',
      data: chartData
    };
  }

  private generatePipelineTrendChart(data: AssetPipelineData[]): ChartData {
    const monthlyData = this.groupByMonth(data, 'stageStartDate', 'assetId');
    const categories = Object.keys(monthlyData).sort();
    const series = [{
      name: 'Assets in Pipeline',
      data: categories.map(cat => (monthlyData[cat] as any[]).length)
    }];

    return {
      type: 'line',
      title: 'Pipeline Trend',
      data: [],
      categories: categories,
      series: series
    };
  }

  private generateForfeitureStatusChart(data: TimeToForfeitureData[]): ChartData {
    const statusCount = this.groupBy(data, 'status');
    const chartData = Object.entries(statusCount).map(([name, count]) => ({
      name: name,
      y: count as number
    }));

    return {
      type: 'pie',
      title: 'Forfeiture Status',
      data: chartData
    };
  }

  private generateForfeitureTrendChart(data: TimeToForfeitureData[]): ChartData {
    const completed = data.filter(d => d.daysToForfeiture !== undefined);
    const avgDaysByMonth = this.groupByMonthAverage(completed, 'seizureDate', 'daysToForfeiture');
    const categories = Object.keys(avgDaysByMonth).sort();
    const series = [{
      name: 'Average Days to Forfeiture',
      data: categories.map(cat => avgDaysByMonth[cat] as number)
    }];

    return {
      type: 'line',
      title: 'Time to Forfeiture Trend',
      data: [],
      categories: categories,
      series: series
    };
  }

  private generateDisposalMethodChart(data: TimeToDisposalData[]): ChartData {
    const methodCount = this.groupBy(data.filter(d => d.disposalMethod), 'disposalMethod');
    const chartData = Object.entries(methodCount).map(([name, count]) => ({
      name: name,
      y: count as number
    }));

    return {
      type: 'pie',
      title: 'Disposal Methods',
      data: chartData
    };
  }

  private generateDisposalTrendChart(data: TimeToDisposalData[]): ChartData {
    const completed = data.filter(d => d.daysToDisposal !== undefined);
    const avgDaysByMonth = this.groupByMonthAverage(completed, 'forfeitureDate', 'daysToDisposal');
    const categories = Object.keys(avgDaysByMonth).sort();
    const series = [{
      name: 'Average Days to Disposal',
      data: categories.map(cat => avgDaysByMonth[cat] as number)
    }];

    return {
      type: 'line',
      title: 'Time to Disposal Trend',
      data: [],
      categories: categories,
      series: series
    };
  }

  private generateRecoveryRateChart(data: RecoveredValueData[]): ChartData {
    const avgRecoveryByCategory = this.groupByAverage(data, 'category', 'recoveryRate');
    const chartData = Object.entries(avgRecoveryByCategory).map(([name, value]) => ({
      name: name,
      y: value as number
    }));

    return {
      type: 'bar',
      title: 'Average Recovery Rate by Category',
      data: chartData
    };
  }

  private generateRecoveredVsEstimatedChart(data: RecoveredValueData[]): ChartData {
    const categories = data.map(item => item.category);
    const estimatedSeries = {
      name: 'Estimated Value',
      data: data.map(item => item.estimatedValue)
    };
    const recoveredSeries = {
      name: 'Recovered Value',
      data: data.map(item => item.recoveredValue)
    };

    return {
      type: 'column',
      title: 'Recovered vs Estimated Value',
      data: [],
      categories: categories,
      series: [estimatedSeries, recoveredSeries]
    };
  }

  private generateRecoveryByMethodChart(data: RecoveredValueData[]): ChartData {
    const methodRecovery = this.groupByAverage(data, 'disposalMethod', 'recoveryRate');
    const chartData = Object.entries(methodRecovery).map(([name, value]) => ({
      name: name,
      y: value as number
    }));

    return {
      type: 'bar',
      title: 'Recovery Rate by Disposal Method',
      data: chartData
    };
  }

  private generateWorkflowStatusChart(data: WorkflowEfficiencyData[]): ChartData {
    const statusCount = this.groupBy(data, 'status');
    const chartData = Object.entries(statusCount).map(([name, count]) => ({
      name: name,
      y: count as number
    }));

    return {
      type: 'pie',
      title: 'Workflow Status',
      data: chartData
    };
  }

  private generateWorkflowDurationChart(data: WorkflowEfficiencyData[]): ChartData {
    const completed = data.filter(d => d.duration !== undefined);
    const avgDurationByWorkflow = this.groupByAverage(completed, 'workflowName', 'duration');
    const chartData = Object.entries(avgDurationByWorkflow).map(([name, value]) => ({
      name: name,
      y: value as number
    }));

    return {
      type: 'bar',
      title: 'Average Workflow Duration',
      data: chartData
    };
  }

  private generateWorkflowBottleneckChart(data: WorkflowEfficiencyData[]): ChartData {
    const allBottlenecks: string[] = [];
    data.forEach(item => {
      if (item.bottlenecks && item.bottlenecks.length > 0) {
        allBottlenecks.push(...item.bottlenecks);
      }
    });
    const bottleneckCount: { [key: string]: number } = {};
    allBottlenecks.forEach(b => {
      bottleneckCount[b] = (bottleneckCount[b] || 0) + 1;
    });
    const chartData = Object.entries(bottleneckCount).map(([name, count]) => ({
      name: name,
      y: count
    }));

    return {
      type: 'bar',
      title: 'Workflow Bottlenecks',
      data: chartData
    };
  }

  private generateSLAStatusChart(data: SLAData[]): ChartData {
    const statusCount = this.groupBy(data, 'slaStatus');
    const chartData = Object.entries(statusCount).map(([name, count]) => ({
      name: name,
      y: count as number
    }));

    return {
      type: 'pie',
      title: 'SLA Status Distribution',
      data: chartData
    };
  }

  private generateSLATypeChart(data: SLAData[]): ChartData {
    const typeCount = this.groupBy(data, 'slaType');
    const chartData = Object.entries(typeCount).map(([name, count]) => ({
      name: name,
      y: count as number
    }));

    return {
      type: 'bar',
      title: 'SLA by Type',
      data: chartData
    };
  }

  private generateSLATrendChart(data: SLAData[]): ChartData {
    const monthlyData = this.groupByMonth(data, 'targetDate', 'assetId');
    const categories = Object.keys(monthlyData).sort();
    const series = [{
      name: 'SLA Items',
      data: categories.map(cat => (monthlyData[cat] as any[]).length)
    }];

    return {
      type: 'line',
      title: 'SLA Trend',
      data: [],
      categories: categories,
      series: series
    };
  }

  // Helper methods for data grouping

  private groupBy<T>(data: T[], key: keyof T): { [key: string]: number } {
    const result: { [key: string]: number } = {};
    data.forEach(item => {
      const value = String(item[key]);
      result[value] = (result[value] || 0) + 1;
    });
    return result;
  }

  private groupBySum<T>(data: T[], key: keyof T, sumKey: keyof T): { [key: string]: number } {
    const result: { [key: string]: number } = {};
    data.forEach(item => {
      const groupKey = String(item[key]);
      const sumValue = Number(item[sumKey]) || 0;
      result[groupKey] = (result[groupKey] || 0) + sumValue;
    });
    return result;
  }

  private groupByMonth<T>(data: T[], dateKey: keyof T, valueKey: keyof T): { [key: string]: number | any[] } {
    const result: { [key: string]: any[] } = {};
    data.forEach(item => {
      const rawDate = item[dateKey] as any;
      const date = rawDate instanceof Date ? rawDate : (rawDate ? new Date(String(rawDate).slice(0, 10)) : null);
      if (date instanceof Date && !Number.isNaN(date.getTime())) {
        const monthKey = `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}`;
        if (!result[monthKey]) {
          result[monthKey] = [];
        }
        result[monthKey].push(item[valueKey]);
      }
    });

    // Convert arrays to sums for numeric values
    const finalResult: { [key: string]: number } = {};
    Object.entries(result).forEach(([key, values]) => {
      if (typeof values[0] === 'number') {
        finalResult[key] = values.reduce((sum: number, val: any) => sum + (val || 0), 0);
      } else {
        finalResult[key] = values.length;
      }
    });

    return finalResult;
  }

  private groupByLocation(data: AssetInventoryData[]): { [key: string]: AssetInventoryData[] } {
    const result: { [key: string]: AssetInventoryData[] } = {};
    data.forEach(item => {
      const locationKey = `${item.site} - ${item.building}`;
      if (!result[locationKey]) {
        result[locationKey] = [];
      }
      result[locationKey].push(item);
    });
    return result;
  }

  private calculateAverageResolutionTime(data: IncidentReportData[]): number {
    const resolved = data.filter(i => i.resolutionTime !== undefined);
    if (resolved.length === 0) return 0;
    const total = resolved.reduce((sum, item) => sum + (item.resolutionTime || 0), 0);
    return total / resolved.length;
  }

  // Additional helper methods for new reports

  private groupByAverage<T>(data: T[], key: keyof T, valueKey: keyof T): { [key: string]: number } {
    const grouped: { [key: string]: { sum: number; count: number } } = {};
    data.forEach(item => {
      const groupKey = String(item[key]);
      const value = Number(item[valueKey]) || 0;
      if (!grouped[groupKey]) {
        grouped[groupKey] = { sum: 0, count: 0 };
      }
      grouped[groupKey].sum += value;
      grouped[groupKey].count += 1;
    });
    const result: { [key: string]: number } = {};
    Object.entries(grouped).forEach(([key, value]) => {
      result[key] = value.count > 0 ? value.sum / value.count : 0;
    });
    return result;
  }

  private groupByMonthAverage<T>(data: T[], dateKey: keyof T, valueKey: keyof T): { [key: string]: number } {
    const grouped: { [key: string]: { sum: number; count: number } } = {};
    data.forEach(item => {
      const date = item[dateKey] as any;
      if (date instanceof Date) {
        const monthKey = `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}`;
        const value = Number(item[valueKey]) || 0;
        if (!grouped[monthKey]) {
          grouped[monthKey] = { sum: 0, count: 0 };
        }
        grouped[monthKey].sum += value;
        grouped[monthKey].count += 1;
      }
    });
    const result: { [key: string]: number } = {};
    Object.entries(grouped).forEach(([key, value]) => {
      result[key] = value.count > 0 ? value.sum / value.count : 0;
    });
    return result;
  }

  // Export Methods

  /**
   * Export report to PDF
   */
  exportToPDF(report: ReportData, elementId: string, fileName?: string): void {
    const defaultFileName = fileName || `report-${report.reportType}-${Date.now()}`;
    this.pdfGenerator.generatePdf(elementId, defaultFileName);
  }

  /**
   * Export report to Excel
   */
  exportToExcel(report: ReportData, fileName?: string): void {
    const defaultFileName = fileName || `report-${report.reportType}-${Date.now()}`;

    // Determine columns based on report type
    let columns: string[] = [];
    let sheetName = report.title;

    if (report.data.length > 0) {
      columns = Object.keys(report.data[0]);

      // Format data for Excel (handle dates and nested objects)
      const formattedData = report.data.map(item => {
        const row: any = {};
        columns.forEach(col => {
          const value = (item as any)[col];
          if (value instanceof Date) {
            row[col] = value.toISOString().split('T')[0];
          } else if (value && typeof value === 'object') {
            row[col] = JSON.stringify(value);
          } else {
            row[col] = value;
          }
        });
        return row;
      });

      this.excelService.generateExcel(
        report.title,
        sheetName,
        formattedData,
        columns
      );
    } else {
      console.warn('No data to export to Excel');
    }
  }

  /**
   * Export report to CSV
   */
  exportToCSV(report: ReportData, fileName?: string): void {
    const defaultFileName = fileName || `report-${report.reportType}-${Date.now()}`;

    if (report.data.length === 0) {
      console.warn('No data to export');
      return;
    }

    // Get headers from first data item
    const headers = Object.keys(report.data[0]);

    // Create CSV content
    let csvContent = headers.join(',') + '\n';

    report.data.forEach(item => {
      const row = headers.map(header => {
        const value = (item as any)[header];
        // Handle dates and special characters
        if (value instanceof Date) {
          return value.toISOString().split('T')[0];
        }
        if (value === null || value === undefined) {
          return '';
        }
        // Escape commas and quotes
        const stringValue = String(value);
        if (stringValue.includes(',') || stringValue.includes('"')) {
          return `"${stringValue.replace(/"/g, '""')}"`;
        }
        return stringValue;
      });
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

    URL.revokeObjectURL(url);
  }
}
