import { Component, OnInit } from '@angular/core';
import { LangService } from '../lang.service';
import { ReportType } from '../models/report.model';

export interface ReportItem {
  label: string;
  reportType: ReportType;
}

export interface ReportGroup {
  groupName: string;
  reports: ReportItem[];
}

@Component({
  selector: 'app-reports-overview',
  templateUrl: './reports-overview.component.html',
  styleUrls: ['./reports-overview.component.scss'],
})
export class ReportsOverviewComponent implements OnInit {
  langRoute: string = 'en';

  private readonly SUPER_ADMIN_ROLE = 'SuperAdmin'; // keep in sync with SuperAdminGuard

  userData: any = JSON.parse(localStorage.getItem('astarax_user') || '{}');
  roleName: string = this.userData?.roleName || '';

  get isSuperAdmin(): boolean {
    return this.roleName === this.SUPER_ADMIN_ROLE;
  }

  /** Groups shown to every role. */
  private readonly baseReportGroups: ReportGroup[] = [
    {
      groupName: 'Inspection Reports',
      reports: [
        { label: 'Inspections by Form', reportType: ReportType.INSPECTIONS_BY_FORM },
        { label: 'Pass/Fail Rate by Form', reportType: ReportType.INSPECTION_PASS_FAIL_RATE },
        { label: 'Overdue Inspections', reportType: ReportType.OVERDUE_INSPECTIONS },
      ],
    },
    {
      groupName: 'Incident Reports',
      reports: [
        { label: 'Incident Analysis', reportType: ReportType.INCIDENT_ANALYSIS },
        { label: 'Incident Cost', reportType: ReportType.INCIDENT_COST },
      ],
    },
  ];

  /** Additional groups — visible to Super Admin only. Mirrors ReportsComponent.reportTypeGroups. */
  private readonly superAdminOnlyReportGroups: ReportGroup[] = [
    {
      groupName: 'Asset Reports',
      reports: [
        { label: 'Asset Inventory', reportType: ReportType.ASSET_INVENTORY },
        { label: 'Asset Depreciation', reportType: ReportType.ASSET_DEPRECIATION },
        { label: 'Asset Location', reportType: ReportType.ASSET_LOCATION },
      ],
    },
    {
      groupName: 'Financial Reports',
      reports: [
        { label: 'Financial Summary', reportType: ReportType.FINANCIAL_SUMMARY },
        { label: 'Total Cost of Ownership', reportType: ReportType.TCO_REPORT },
      ],
    },
    {
      groupName: 'Contract Reports',
      reports: [
        { label: 'Contract Status', reportType: ReportType.CONTRACT_STATUS },
        { label: 'Expiring Contracts', reportType: ReportType.CONTRACT_EXPIRING },
      ],
    },
    {
      groupName: 'Insurance Reports',
      reports: [
        { label: 'Insurance Coverage', reportType: ReportType.INSURANCE_COVERAGE },
        { label: 'Expiring Insurance', reportType: ReportType.INSURANCE_EXPIRING },
      ],
    },
    {
      groupName: 'Case Reports',
      reports: [
        { label: 'Case Status', reportType: ReportType.CASE_STATUS },
        { label: 'Judgment Report', reportType: ReportType.CASE_JUDGMENT },
      ],
    },
    {
      groupName: 'Vendor Reports',
      reports: [
        { label: 'Vendor Performance', reportType: ReportType.VENDOR_PERFORMANCE },
        { label: 'Vendor Purchase History', reportType: ReportType.VENDOR_PURCHASE },
      ],
    },
    {
      groupName: 'Compliance Reports',
      reports: [
        { label: 'Chain of Custody', reportType: ReportType.CHAIN_OF_CUSTODY },
        { label: 'Audit Trail', reportType: ReportType.AUDIT_TRAIL },
      ],
    },
    {
      groupName: 'Pipeline & Performance Reports',
      reports: [
        { label: 'Asset Pipeline Dashboard', reportType: ReportType.ASSET_PIPELINE },
        { label: 'Time to Forfeiture Metrics', reportType: ReportType.TIME_TO_FORFEITURE },
        { label: 'Time to Disposal Metrics', reportType: ReportType.TIME_TO_DISPOSAL },
        { label: 'Recovered Value vs Estimated', reportType: ReportType.RECOVERED_VALUE },
        { label: 'Workflow Efficiency', reportType: ReportType.WORKFLOW_EFFICIENCY },
        { label: 'SLA Compliance Report', reportType: ReportType.SLA_REPORT },
      ],
    },
  ];

  /** Groups shown on this overview — Super Admin sees everything; other roles see the base set only. */
  reportGroups: ReportGroup[] = this.baseReportGroups;

  constructor(private lang: LangService) {}

  ngOnInit(): void {
    this.langRoute = this.lang.getLanguage() || 'en';
    this.reportGroups = this.isSuperAdmin
      ? [...this.baseReportGroups, ...this.superAdminOnlyReportGroups]
      : this.baseReportGroups;
  }

  /** Absolute path for report generation page (with optional query param for reportType). */
  getReportPageLink(): any[] {
    return ['/', this.langRoute, 'home', 'reports'];
  }
}
