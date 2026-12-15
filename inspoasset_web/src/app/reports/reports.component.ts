import { Component, OnInit } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { formValidAndTouched as formValidAndTouchedUtil } from '../utils/form.utils';
import { LangService } from '../lang.service';
import { ReportService } from '../services/report.service';
import { NotifierService } from 'angular-notifier';
import { ReportType, ReportFilter, ReportData, ChartData } from '../models/report.model';
import { formatIncidentTypeLabel } from '../incident/incident-type.util';
import {
  IncidentReportDashboardData,
  IncidentCostChartData,
  buildIncidentCostChartData,
  mapIncidentDashboardSlicesToChartData
} from '../incident/incident-report-dashboard.util';
import * as Highcharts from 'highcharts';

@Component({
  selector: 'app-reports',
  templateUrl: './reports.component.html',
  styleUrls: ['./reports.component.scss']
})
export class ReportsComponent implements OnInit {
  reportForm!: FormGroup;
  currentReport: ReportData | null = null;
  loading: boolean = false;
  selectedReportType: ReportType = ReportType.ASSET_INVENTORY;
  langRoute: string = 'en';
  filterDrawerOpen = false;

  // Report type groups
  reportTypeGroups: { [key: string]: { value: ReportType; label: string }[] } = {
    'Asset Reports': [
      { value: ReportType.ASSET_INVENTORY, label: 'Asset Inventory' },
      { value: ReportType.ASSET_DEPRECIATION, label: 'Asset Depreciation' },
      { value: ReportType.ASSET_LOCATION, label: 'Asset Location' }
    ],
    'Financial Reports': [
      { value: ReportType.FINANCIAL_SUMMARY, label: 'Financial Summary' },
      { value: ReportType.TCO_REPORT, label: 'Total Cost of Ownership' }
    ],
    'Contract Reports': [
      { value: ReportType.CONTRACT_STATUS, label: 'Contract Status' },
      { value: ReportType.CONTRACT_EXPIRING, label: 'Expiring Contracts' }
    ],
    'Insurance Reports': [
      { value: ReportType.INSURANCE_COVERAGE, label: 'Insurance Coverage' },
      { value: ReportType.INSURANCE_EXPIRING, label: 'Expiring Insurance' }
    ],
    'Case Reports': [
      { value: ReportType.CASE_STATUS, label: 'Case Status' },
      { value: ReportType.CASE_JUDGMENT, label: 'Judgment Report' }
    ],
    'Incident Reports': [
      { value: ReportType.INCIDENT_ANALYSIS, label: 'Incident Analysis' },
      { value: ReportType.INCIDENT_COST, label: 'Incident Cost' }
    ],
    'Vendor Reports': [
      { value: ReportType.VENDOR_PERFORMANCE, label: 'Vendor Performance' },
      { value: ReportType.VENDOR_PURCHASE, label: 'Vendor Purchase History' }
    ],
    'Inspection Reports': [
      { value: ReportType.INSPECTIONS_BY_FORM, label: 'Inspections by Form' },
      { value: ReportType.INSPECTION_PASS_FAIL_RATE, label: 'Pass/Fail Rate by Form' },
      { value: ReportType.OVERDUE_INSPECTIONS, label: 'Overdue Inspections' }
    ],
    'Compliance Reports': [
      { value: ReportType.CHAIN_OF_CUSTODY, label: 'Chain of Custody' },
      { value: ReportType.AUDIT_TRAIL, label: 'Audit Trail' }
    ],
    'Pipeline & Performance Reports': [
      { value: ReportType.ASSET_PIPELINE, label: 'Asset Pipeline Dashboard' },
      { value: ReportType.TIME_TO_FORFEITURE, label: 'Time to Forfeiture Metrics' },
      { value: ReportType.TIME_TO_DISPOSAL, label: 'Time to Disposal Metrics' },
      { value: ReportType.RECOVERED_VALUE, label: 'Recovered Value vs Estimated' },
      { value: ReportType.WORKFLOW_EFFICIENCY, label: 'Workflow Efficiency' },
      { value: ReportType.SLA_REPORT, label: 'SLA Compliance Report' }
    ]
  };

  // Chart options for Highcharts
  chartOptions: { [key: string]: Highcharts.Options } = {};
  incidentDashboard: IncidentReportDashboardData | null = null;
  incidentCostCharts: IncidentCostChartData | null = null;
  incidentStatusChartsData: Highcharts.Options = {};
  incidentScheduleTypeChartsData: Highcharts.Options = {};
  incidentPriorityChartsData: Highcharts.Options = {};
  incidentCostByTypeChartsData: Highcharts.Options = {};
  incidentCostByPriorityChartsData: Highcharts.Options = {};
  Highcharts: typeof Highcharts = Highcharts;

  constructor(
    private fb: FormBuilder,
    private reportService: ReportService,
    private notifier: NotifierService,
    private route: ActivatedRoute,
    private lang: LangService
  ) {
    this.initializeForm();
  }

  ngOnInit(): void {
    this.langRoute = this.lang.getLanguage() || 'en';
    const reportTypeParam = this.route.snapshot.queryParamMap.get('reportType');
    if (reportTypeParam && this.isValidReportType(reportTypeParam)) {
      this.reportForm.patchValue({ reportType: reportTypeParam });
      this.selectedReportType = reportTypeParam as ReportType;
    }
    this.generateReport();
  }

  private isValidReportType(value: string): boolean {
    return Object.values(ReportType).includes(value as ReportType);
  }

  formValidAndTouched(controlName: string): boolean {
    return formValidAndTouchedUtil(this.reportForm, controlName);
  }

  openFilterDrawer(): void {
    this.filterDrawerOpen = true;
  }

  closeFilterDrawer(): void {
    this.filterDrawerOpen = false;
  }

  /**
   * Initialize form
   */
  initializeForm(): void {
    const today = new Date();
    const lastMonth = new Date(today.getTime() - 30 * 24 * 60 * 60 * 1000);

    this.reportForm = this.fb.group({
      reportType: [ReportType.ASSET_INVENTORY, Validators.required],
      startDate: [lastMonth.toISOString().split('T')[0], Validators.required],
      endDate: [today.toISOString().split('T')[0], Validators.required],
      organizationId: [''],
      departmentId: [''],
      categoryId: [''],
      siteId: [''],
      status: [''],
      vendorId: ['']
    });

    // Watch report type changes
    this.reportForm.get('reportType')?.valueChanges.subscribe(type => {
      this.selectedReportType = type;
    });
  }

  /**
   * Generate report
   */
  generateReport(): void {
    if (this.reportForm.invalid) {
      this.reportForm.markAllAsTouched();
      return;
    }

    this.loading = true;
    const formValue = this.reportForm.value;

    const filter: ReportFilter = {
      startDate: formValue.startDate,
      endDate: formValue.endDate,
      organizationId: formValue.organizationId || undefined,
      departmentId: formValue.departmentId || undefined,
      categoryId: formValue.categoryId || undefined,
      siteId: formValue.siteId || undefined,
      status: formValue.status || undefined,
      vendorId: formValue.vendorId || undefined
    };

    const reportPromise = this.reportService.generateReport(formValue.reportType, filter);

    reportPromise.then(report => {
      this.currentReport = report;
      this.loading = false;
      this.notifier.notify('success', 'Report generated successfully');

      if (this.selectedReportType === ReportType.INCIDENT_ANALYSIS) {
        this.incidentDashboard = report.metadata?.incidentDashboard ?? null;
        this.incidentCostCharts = null;
        this.prepareIncidentAnalysisCharts();
      } else if (this.selectedReportType === ReportType.INCIDENT_COST) {
        this.incidentDashboard = null;
        this.incidentCostCharts = buildIncidentCostChartData(report.data ?? []);
        this.prepareIncidentCostCharts();
      } else {
        this.incidentDashboard = null;
        this.incidentCostCharts = null;
      }

      if (!this.isIncidentReportType) {
        this.prepareChartOptions();
      }
    }).catch(error => {
      this.loading = false;
      this.notifier.notify('error', 'Error generating report');
      console.error('Error:', error);
    });
  }

  /**
   * Export report
   */
  exportReport(format: 'pdf' | 'excel' | 'csv'): void {
    if (!this.currentReport) {
      this.notifier.notify('warning', 'Please generate a report first');
      return;
    }

    try {
      if (format === 'pdf') {
        this.reportService.exportToPDF(this.currentReport, 'report-content',
          `report-${this.currentReport.reportType}-${Date.now()}`);
      } else if (format === 'excel') {
        this.reportService.exportToExcel(this.currentReport,
          `report-${this.currentReport.reportType}-${Date.now()}`);
      } else if (format === 'csv') {
        this.reportService.exportToCSV(this.currentReport,
          `report-${this.currentReport.reportType}-${Date.now()}`);
      }
      this.notifier.notify('success', `Report exported as ${format.toUpperCase()}`);
    } catch (error) {
      this.notifier.notify('error', 'Error exporting report');
      console.error('Error:', error);
    }
  }

  /**
   * Prepare dashboard-style incident pie charts for Incident Analysis.
   */
  private prepareIncidentAnalysisCharts(): void {
    if (!this.incidentDashboard) {
      this.incidentStatusChartsData = {};
      this.incidentScheduleTypeChartsData = {};
      this.incidentPriorityChartsData = {};
      return;
    }

    this.incidentStatusChartsData = this.buildOperationsPieOptions(
      'By status',
      mapIncidentDashboardSlicesToChartData(this.incidentDashboard.byStatus)
    );
    this.incidentScheduleTypeChartsData = this.buildOperationsPieOptions(
      'Preventive vs breakdown',
      mapIncidentDashboardSlicesToChartData(this.incidentDashboard.byScheduleType)
    );
    this.incidentPriorityChartsData = this.buildOperationsPieOptions(
      'By priority',
      mapIncidentDashboardSlicesToChartData(this.incidentDashboard.byPriority)
    );
  }

  /** Prepare cost-focused charts for Incident Cost report. */
  private prepareIncidentCostCharts(): void {
    if (!this.incidentCostCharts) {
      this.incidentCostByTypeChartsData = {};
      this.incidentCostByPriorityChartsData = {};
      return;
    }

    this.incidentCostByTypeChartsData = this.buildCostColumnChartOptions(
      'Cost by incident type',
      this.incidentCostCharts.byType
    );
    this.incidentCostByPriorityChartsData = this.buildCostPieChartOptions(
      'Cost share by priority',
      this.incidentCostCharts.byPriority
    );
  }

  private buildCostColumnChartOptions(
    title: string,
    data: Array<{ name: string; y: number; color?: string }>
  ): Highcharts.Options {
    return {
      chart: { type: 'column', height: 220 },
      credits: { enabled: false },
      title: { text: title, align: 'left', style: { fontSize: '12px', fontWeight: '600' } },
      xAxis: { categories: data.map((item) => item.name), title: { text: undefined } },
      yAxis: { title: { text: 'Cost' } },
      legend: { enabled: false },
      tooltip: {
        pointFormat: '<b>{point.y:,.2f}</b>'
      },
      plotOptions: {
        column: {
          colorByPoint: true,
          dataLabels: { enabled: false }
        }
      },
      series: [{
        name: 'Cost',
        type: 'column',
        data: data.map((item) => ({ y: item.y, color: item.color }))
      }]
    };
  }

  private buildCostPieChartOptions(
    title: string,
    data: Array<{ name: string; y: number; color?: string }>
  ): Highcharts.Options {
    return {
      chart: { type: 'pie', plotShadow: false, height: 220 },
      credits: { enabled: false },
      title: { text: title, align: 'left', style: { fontSize: '12px', fontWeight: '600' } },
      tooltip: {
        pointFormat: '<b>{point.y:,.2f}</b> ({point.percentage:.1f}%)'
      },
      plotOptions: {
        pie: {
          allowPointSelect: true,
          cursor: 'pointer',
          dataLabels: { enabled: false },
          showInLegend: true,
          size: '78%',
          center: ['50%', '48%']
        }
      },
      series: [{
        name: title,
        type: 'pie',
        data: data.map((item) => ({ name: item.name, y: item.y, color: item.color }))
      }]
    };
  }


  private buildOperationsPieOptions(
    title: string,
    data: Array<{ name: string; y: number; color?: string }>
  ): Highcharts.Options {
    return {
      chart: { type: 'pie', plotShadow: false, height: 220 },
      credits: { enabled: false },
      title: { text: title, align: 'left', style: { fontSize: '12px', fontWeight: '600' } },
      tooltip: { pointFormat: '<b>{point.y}</b> ({point.percentage:.1f}%)' },
      plotOptions: {
        pie: {
          allowPointSelect: true,
          cursor: 'pointer',
          dataLabels: { enabled: false },
          showInLegend: true,
          size: '78%',
          center: ['50%', '48%']
        }
      },
      series: [{ name: title, type: 'pie', data } as Highcharts.SeriesOptionsType]
    };
  }

  get isIncidentReportType(): boolean {
    return this.selectedReportType === ReportType.INCIDENT_ANALYSIS
      || this.selectedReportType === ReportType.INCIDENT_COST;
  }

  get isIncidentAnalysisReport(): boolean {
    return this.selectedReportType === ReportType.INCIDENT_ANALYSIS;
  }

  get isIncidentCostReport(): boolean {
    return this.selectedReportType === ReportType.INCIDENT_COST;
  }

  get hasIncidentCostByTypeChartData(): boolean {
    return (this.incidentCostCharts?.byType?.length ?? 0) > 0;
  }

  get hasIncidentCostByPriorityChartData(): boolean {
    return (this.incidentCostCharts?.byPriority?.length ?? 0) > 0;
  }

  get incidentCostStatCards(): Array<{ label: string; value: string }> {
    const summary = this.currentReport?.summary;
    if (!summary || !this.isIncidentCostReport) {
      return [];
    }
    const cards: Array<{ label: string; value: string }> = [];
    if (summary['totalRecords'] != null) {
      cards.push({ label: 'Incidents with cost', value: this.formatSummaryValue(summary['totalRecords']) });
    }
    if (summary['totalIncidentCost'] != null) {
      cards.push({ label: 'Total incident cost', value: this.formatSummaryValue(summary['totalIncidentCost']) });
    }
    if (summary['averageIncidentCost'] != null) {
      cards.push({ label: 'Average incident cost', value: this.formatSummaryValue(summary['averageIncidentCost']) });
    }
    if (summary['maxIncidentCost'] != null) {
      cards.push({ label: 'Max incident cost', value: this.formatSummaryValue(summary['maxIncidentCost']) });
    }
    if (summary['minIncidentCost'] != null) {
      cards.push({ label: 'Min incident cost', value: this.formatSummaryValue(summary['minIncidentCost']) });
    }
    return cards;
  }

  get hasIncidentStatusChartData(): boolean {
    return (this.incidentDashboard?.byStatus?.length ?? 0) > 0;
  }

  get hasIncidentScheduleTypeChartData(): boolean {
    return (this.incidentDashboard?.byScheduleType?.length ?? 0) > 0;
  }

  get hasIncidentPriorityChartData(): boolean {
    return (this.incidentDashboard?.byPriority?.length ?? 0) > 0;
  }


  /**
   * Prepare chart options for Highcharts component
   */
  private prepareChartOptions(): void {
    this.chartOptions = {};
    
    if (!this.currentReport || !this.currentReport.charts) {
      return;
    }

    this.currentReport.charts.forEach((chartData, index) => {
      const chartId = `chart-${index}`;
      let chartOptions: Highcharts.Options = {};

      if (chartData.type === 'pie') {
        chartOptions = {
          chart: {
            type: 'pie',
            height: 300
          },
          title: {
            text: chartData.title
          },
          series: [{
            name: chartData.title,
            type: 'pie',
            data: chartData.data
          }],
          credits: {
            enabled: false
          },
          plotOptions: {
            pie: {
              allowPointSelect: true,
              cursor: 'pointer',
              dataLabels: {
                enabled: true,
                format: '<b>{point.name}</b>: {point.y}'
              }
            }
          }
        };
      } else if (chartData.type === 'bar' || chartData.type === 'column') {
        chartOptions = {
          chart: {
            type: 'column',
            height: 300
          },
          title: {
            text: chartData.title
          },
          xAxis: {
            categories: chartData.data.map((item: any) => item.name),
            title: {
              text: null
            }
          },
          yAxis: {
            title: {
              text: 'Count'
            }
          },
          series: [{
            name: chartData.title,
            type: 'column',
            data: chartData.data.map((item: any) => item.y)
          }],
          credits: {
            enabled: false
          }
        };
      } else if (chartData.type === 'line') {
        chartOptions = {
          chart: {
            type: 'line',
            height: 300
          },
          title: {
            text: chartData.title
          },
          xAxis: {
            categories: chartData.categories || [],
            title: {
              text: null
            }
          },
          yAxis: {
            title: {
              text: 'Value'
            }
          },
          series: (chartData.series || []).map(s => ({
            ...s,
            type: 'line'
          })),
          credits: {
            enabled: false
          }
        };
      }

      this.chartOptions[chartId] = chartOptions;
    });
  }

  /**
   * Get chart options by ID
   */
  getChartOptions(chartId: string): Highcharts.Options {
    return this.chartOptions[chartId] || {
      chart: {
        type: 'line',
        height: 300
      },
      title: {
        text: 'Chart'
      },
      series: [],
      credits: {
        enabled: false
      }
    };
  }

  /**
   * Get all report types as flat array
   */
  get allReportTypes(): { value: ReportType, label: string }[] {
    const allTypes: { value: ReportType, label: string }[] = [];
    Object.values(this.reportTypeGroups).forEach(group => {
      allTypes.push(...group);
    });
    return allTypes;
  }

  /**
   * Get report group keys for template
   */
  getReportGroupKeys(): string[] {
    return Object.keys(this.reportTypeGroups);
  }

  /**
   * Get table columns based on report type
   */
  getTableColumns(): string[] {
    if (!this.currentReport || this.currentReport.data.length === 0) {
      return [];
    }
    const defaultColumns = Object.keys(this.currentReport.data[0]);

    if (this.selectedReportType === ReportType.INSPECTIONS_BY_FORM) {
      const orderedColumns = [
        'formId',
        'formName',
        'totalDraft',
        'totalInProgress',
        'totalSubmitted',
        'totalCompleted',
        'totalOverdue',
        'totalInspections'
      ];

      const prioritized = orderedColumns.filter(col => defaultColumns.includes(col));
      const remaining = defaultColumns.filter(col => !prioritized.includes(col));
      return [...prioritized, ...remaining];
    }

    if (this.selectedReportType === ReportType.INCIDENT_ANALYSIS) {
      return [
        'incidentId',
        'assetName',
        'issue',
        'incidentType',
        'priority',
        'status',
        'assignedName',
        'reportedDate',
        'incidentCost'
      ];
    }

    if (this.selectedReportType === ReportType.INCIDENT_COST) {
      return [
        'incidentId',
        'assetName',
        'issue',
        'incidentType',
        'status',
        'assignedName',
        'reportedDate',
        'incidentCost'
      ];
    }

    return defaultColumns;
  }

  /**
   * Format value for display
   */
  formatValue(value: any, column?: string): string {
    if (column === 'incidentType') {
      return formatIncidentTypeLabel(value);
    }
    if (column === 'priority' && value) {
      const key = String(value).trim().toLowerCase();
      const labels: Record<string, string> = {
        low: 'Low',
        medium: 'Medium',
        high: 'High',
        critical: 'Critical'
      };
      return labels[key] ?? String(value);
    }
    if (value instanceof Date) {
      return new Date(value).toLocaleDateString();
    }
    if (typeof value === 'number') {
      if (column === 'incidentCost') {
        return value.toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 });
      }
      return value.toLocaleString();
    }
    if (value === null || value === undefined) {
      return '-';
    }
    return String(value);
  }

  /**
   * Get summary keys for display
   */
  getSummaryKeys(): string[] {
    if (!this.currentReport || !this.currentReport.summary || this.isIncidentReportType) {
      return [];
    }
    return Object.keys(this.currentReport.summary).filter(key =>
      key !== 'undefined' && this.currentReport!.summary![key] !== undefined
    );
  }

  /**
   * Format summary value
   */
  formatSummaryValue(value: any): string {
    if (typeof value === 'number') {
      // Format large numbers with commas
      if (value >= 1000) {
        return value.toLocaleString();
      }
      // Format decimals to 2 places
      if (value % 1 !== 0) {
        return value.toFixed(2);
      }
      return value.toString();
    }
    return value || '-';
  }

  /**
   * Format key name for display
   */
  formatKeyName(key: string): string {
    if (key === 'incidentCost') {
      return 'Incident cost';
    }
    // Convert camelCase to Title Case
    return key
      .replace(/([A-Z])/g, ' $1')
      .replace(/^./, str => str.toUpperCase())
      .trim();
  }
}
