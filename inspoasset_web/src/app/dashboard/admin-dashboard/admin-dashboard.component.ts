import { LangService } from './../../lang.service';
import { lang } from '../../../assets/vendor_components/moment/moment';
import { Component, HostListener, OnInit } from '@angular/core';
import { FormArray, FormBuilder, FormGroup } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { LocationStrategy } from '@angular/common';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { NotifierService } from 'angular-notifier';
import * as Highcharts from 'highcharts';
import { AuthService } from '../../services/auth.service';
import {
  formatIncidentTypeLabel
} from '../../incident/incident-type.util';
import { AdminDashboard, AssetCategorySummary, AssetStateSummary } from 'src/app/services/atsObjectModel';
import { highChartsDatabase } from 'src/app/services/highChartsDatabase';
import { DASHBOARD_FITLER_CARD, FILTER } from 'src/app/services/ATS_TYPES';

/** GET /incidents and GET /inspections list item shapes (api2.json). */
export interface DashboardApiIncident {
  incidentId?: string;
  assetId?: string;
  assetName?: string | null;
  incidentType?: string;
  assignTo?: string;
  assignedName?: string | null;
  priority?: string;
  issue?: string;
  note?: string;
  status?: string;
  source?: string | null;
  createdOn?: string;
  formIds?: string[];
  inspectionStatus?: string | null;
  inspectionData?: { inspectionId?: string; status?: string } | null;
}

/** GET dashboard/incident response (api2.json). */
export interface DashboardIncidentApiResponse {
  typeSummary?: {
    scheduled?: number;
    nonScheduled?: number;
  };
  statusSummary?: Record<string, number>;
  reportData?: Array<{ period?: string; count?: number }>;
  recentIncidents?: DashboardApiIncident[];
}

/** GET dashboard/inspection response (api2.json). */
export interface DashboardInspectionApiResponse {
  completionSummary?: {
    totalInRange?: number;
    completed?: number;
  };
  statusSummary?: Record<string, number>;
  reportData?: Array<{ period?: string; count?: number }>;
  recentData?: DashboardApiInspection[];
  typeSummary?: {
    scheduled?: number;
    nonScheduled?: number;
  };
}

export interface DashboardApiInspection {
  inspectionId?: string;
  incidentId?: string | null;
  auditId?: string | null;
  assetId?: string;
  assetName?: string | null;
  inspectorId?: string;
  inspectorName?: string | null;
  scheduledId?: string | null;
  scheduledDate?: string;
  completedDate?: string | null;
  scheduled?: boolean;
  status?: string;
  createdOn?: string;
  formIds?: string[];
  formName?: string | null;
  formData?: Array<{ formId?: string; name?: string; description?: string }>;
  serviceTypeId?: string | null;
  spareId?: string[] | null;
  isIncidentPresent?: boolean;
}

export interface DashboardReportSlice {
  name: string;
  count: number;
  color: string;
}

export interface DashboardIncidentReport {
  title: string;
  subtitle: string;
  period: string;
  generatedOn: string;
  summary: {
    totalCount: number;
    newCount: number;
    inProgressCount: number;
    onHoldCount: number;
    closedCount: number;
    cancelledCount: number;
    manualSourceCount: number;
    inspectionSourceCount: number;
    scheduledTypeCount: number;
    nonScheduledTypeCount: number;
  };
  byStatus: DashboardReportSlice[];
  byPriority: DashboardReportSlice[];
  bySource: DashboardReportSlice[];
  byScheduleType: DashboardReportSlice[];
  rows: DashboardApiIncident[];
}

export interface DashboardInspectionReport {
  title: string;
  subtitle: string;
  period: string;
  generatedOn: string;
  summary: {
    totalCount: number;
    scheduledCount: number;
    nonScheduledCount: number;
    inProgressCount: number;
    submittedCount: number;
    completedCount: number;
    overdueCount: number;
    cancelledCount: number;
    linkedToIncidentCount: number;
    withTicketCreatedCount: number;
  };
  byStatus: DashboardReportSlice[];
  incidentLinkage: DashboardReportSlice[];
  byScheduleType: DashboardReportSlice[];
  rows: DashboardApiInspection[];
}

/** GET quality-checking-response/qc-summary item shapes. */
export interface DashboardQcItemSummary {
  productCode?: string;
  productName?: string;
  acceptedQty?: number;
  rejectedQty?: number;
  quarantineQty?: number;
}

export interface DashboardQcCheckPoint {
  productCode?: string;
  productName?: string;
  passCount?: number;
  failCount?: number;
}

export interface DashboardQcSummaryResponse {
  totalAcceptedQty?: number;
  totalRejectedQty?: number;
  totalQuarantineQty?: number;
  itemSummary?: DashboardQcItemSummary[];
  itemCheckPoint?: DashboardQcCheckPoint[];
}

export interface DashboardQualityReport {
  title: string;
  subtitle: string;
  period: string;
  generatedOn: string;
  summary: {
    totalAcceptedQty: number;
    totalRejectedQty: number;
    totalQuarantineQty: number;
    totalQty: number;
    productCount: number;
    checkpointProductCount: number;
    passCount: number;
    failCount: number;
  };
  byDisposition: DashboardReportSlice[];
  byCheckPoint: DashboardReportSlice[];
  itemSummaryRows: DashboardQcItemSummary[];
  checkPointRows: DashboardQcCheckPoint[];
}

/** POST getSummaryByfilters response shape. */
interface DashboardSummaryByFiltersResponse {
  filterCard?: unknown;
  assetStateSummary?: AssetStateSummary | Record<string, number>;
  vendorSummary?: Record<string, number>;
  assetDepartmentSummary?: Record<string, number>;
  assetManufacturerSummary?: Record<string, number>;
  assetcategorySummary?: Partial<AssetCategorySummary>;
  assetCategorySummary?: Partial<AssetCategorySummary>;
  assetExecutiveSummary?: { totalAsset?: number; [key: string]: unknown };
}

/** GET /all/screens item — widget checkbox reflects `widgets` flag. */
export interface DashboardScreenWidget {
  screenId: string;
  screenName: string;
  screenDescription?: string;
  path?: string;
  type?: string;
  screenOrder?: number;
  widgets: boolean;
}

type DashboardScreenMatcher = {
  screenIds?: string[];
  paths?: string[];
  names?: string[];
};

/** Dashboard screen id excluded from widget picker (home shell only). */
const DASHBOARD_WIDGET_EXCLUDED_SCREEN_IDS = new Set(['100']);

/** Soft-deleted records use status DELETE (backend convention). */
const DASHBOARD_DELETED_STATUS_KEYS = new Set(['DELETE', 'DELETED']);

function normalizeDashboardDeletedStatusKey(status: unknown): string {
  return String(status ?? '').trim().toUpperCase().replace(/\s+/g, '_').replace(/-/g, '_');
}

function isDashboardDeletedStatus(status: unknown): boolean {
  return DASHBOARD_DELETED_STATUS_KEYS.has(normalizeDashboardDeletedStatusKey(status));
}

function isDashboardDeletedChartBucket(name: unknown): boolean {
  return DASHBOARD_DELETED_STATUS_KEYS.has(normalizeDashboardDeletedStatusKey(name));
}

function rowHasDashboardDeletedStatus(row: Record<string, unknown> | null | undefined): boolean {
  if (!row || typeof row !== 'object') return false;
  for (const field of ['status', 'auditStatus', 'complianceStatus', 'assetState', 'stateName']) {
    if (isDashboardDeletedStatus(row[field])) return true;
  }
  return false;
}

function excludeDashboardDeletedRows<T>(rows: T[]): T[] {
  return rows.filter((row) => !rowHasDashboardDeletedStatus(row as Record<string, unknown>));
}

/** Widget picker allowlists for roles with restricted dashboard modules. */
const DASHBOARD_ROLE_WIDGET_RESTRICTIONS: Record<string, DashboardScreenMatcher> = {
  TECHNICIAN: {
    screenIds: ['107', '120'],
    paths: ['/tickets', '/inspections'],
    names: ['incident', 'inspections']
  },
  QUALITY: {
    screenIds: ['123'],
    paths: ['/quality-inspection'],
    names: ['quality checking', 'quality checklist']
  }
};

export interface DashboardModuleReportView {
  moduleKey: string;
  title: string;
  subtitle: string;
  loading: boolean;
  loaded: boolean;
  summary: Array<{ label: string; value: string | number }>;
  columns: Array<{ key: string; label: string }>;
  rows: any[];
}

type DashboardModuleKey =
  | 'admin'
  | 'asset'
  | 'bidder'
  | 'auction'
  | 'cases'
  | 'incident'
  | 'inspections'
  | 'insurance'
  | 'contract'
  | 'audit'
  | 'parts'
  | 'services'
  | 'report'
  | 'customer'
  | 'qualityChecklist';

/** Maps MENU screens from GET /all/screens to dashboard module sections. */
const DASHBOARD_SCREEN_MODULE_MATCHERS: Array<{ moduleKey: DashboardModuleKey; matcher: DashboardScreenMatcher }> = [
  { moduleKey: 'admin', matcher: { screenIds: ['111'], paths: ['/admin-overview'], names: ['admin'] } },
  { moduleKey: 'asset', matcher: { screenIds: ['101'], paths: ['/asset-list'], names: ['asset'] } },
  { moduleKey: 'bidder', matcher: { screenIds: ['112'], paths: ['/bidder'], names: ['bidder'] } },
  { moduleKey: 'auction', matcher: { screenIds: ['113'], paths: ['/auction'], names: ['auction'] } },
  { moduleKey: 'cases', matcher: { screenIds: ['110'], paths: ['/cases'], names: ['cases'] } },
  { moduleKey: 'incident', matcher: { screenIds: ['107'], paths: ['/tickets'], names: ['incident'] } },
  { moduleKey: 'inspections', matcher: { screenIds: ['120'], paths: ['/inspections'], names: ['inspections'] } },
  { moduleKey: 'insurance', matcher: { screenIds: ['103'], paths: ['/insurance'], names: ['insurance'] } },
  { moduleKey: 'contract', matcher: { screenIds: ['104'], paths: ['/contract'], names: ['contract'] } },
  { moduleKey: 'audit', matcher: { screenIds: ['105'], paths: ['/asset-audit'], names: ['audit'] } },
  { moduleKey: 'parts', matcher: { screenIds: ['102'], paths: ['/spare'], names: ['parts'] } },
  { moduleKey: 'services', matcher: { screenIds: ['115'], paths: ['/services'], names: ['services'] } },
  { moduleKey: 'report', matcher: { screenIds: ['114'], paths: ['/reports-overview'], names: ['report'] } },
  { moduleKey: 'customer', matcher: { screenIds: ['121'], paths: ['/customer'], names: ['customer'] } },
  { moduleKey: 'qualityChecklist', matcher: { screenIds: ['123'], paths: ['/quality-inspection'], names: ['quality checking', 'quality checklist'] } }
];

const DASHBOARD_LIST_MODULE_KEYS: DashboardModuleKey[] = [
  'bidder', 'auction', 'cases', 'parts', 'services', 'audit', 'report', 'customer'
];

/** Max rows shown in incident / inspection dashboard tables. */
const DASHBOARD_OPERATIONS_RECENT_ROW_LIMIT = 3;

/** Max rows shown in quality dashboard tables. */
const DASHBOARD_QUALITY_REPORT_ROW_LIMIT = 10;

/** Form array key used by pushFields / getFilterArr */
export type DashboardFilterArrayKey = 'siteId' | 'locationId' | 'roomId' | 'categoryId' | 'assetType' | 'assetState';

export type chartData = {
  name : string,
  color : string ,
  y : number | any
}




@Component({
  selector: 'app-admin-dashboard',
  templateUrl: './admin-dashboard.component.html',
  styleUrls: ['./admin-dashboard.component.scss']
})
export class AdminDashboardComponent implements OnInit {

  formatIncidentTypeLabel = formatIncidentTypeLabel;

  @HostListener('document:click', ['$event']) onDocumentClick(event: MouseEvent) {
    const target = event.target as HTMLElement;
    if (!target.closest('.dropdown')) {
      this.widgetDropdownOpen = false;
      this.widgetSearchText = '';
    }
  }

  private readonly notifier: NotifierService;
  filterForm !: FormGroup;
  AssetStateDatabase : any = highChartsDatabase.ASSET_STATE_CHART;
  ManufacturerDatabase: any =  highChartsDatabase.MANUFACTURER_CHART;
  DepartmentDatabase: any =  highChartsDatabase.DEPARTMENT_CHART;
  VendorDatabase: any =  highChartsDatabase.VENDOR_CHART;
  adminDashboard : Partial<AdminDashboard> | any;
  /** From getSummaryByfilters → assetExecutiveSummary.totalAsset */
  executiveTotalAsset = 0;
  adminAssetType : Partial<AssetCategorySummary>  = {
    Buildings : 0,
    BuildingImprovement : 0,
    supplies : 0,
    machinery : 0,
    Vehicles : 0,
    tools : 0,
    ComputerEquipment : 0
  };
  assetType : Array<string> = [
     'Buildings' ,
     'Building Improvement' ,
     'Supplies' ,
     'Machinery' ,
     'Vehicles' ,
     'Tools' ,
     'Computer Equipment'
    // 'Furniture and Fixtures' , 'working' , 'Leasehold improvements' , 'Intangible assets' ,
  ]
  langRoute: any;
  assetStateChartRef !: Highcharts.Chart | any;
  vendorChartRef !: Highcharts.Chart | any;
  departmentChartRef !: Highcharts.Chart | any;
  manufacturerChartRef !: Highcharts.Chart | any;
  contractChartRef !: Highcharts.Chart | any;
  insuranceChartRef !: Highcharts.Chart | any;
  expiryChartRef !: Highcharts.Chart | any;
  assetTypeChartRef !: Highcharts.Chart | any;
  depreciationChartRef !: Highcharts.Chart | any;
  siteWiseChartRef !: Highcharts.Chart | any;
  locationWiseChartRef !: Highcharts.Chart | any;
  incidentStatusChartRef !: Highcharts.Chart | any;
  inspectionStatusChartRef !: Highcharts.Chart | any;
  incidentPriorityChartRef !: Highcharts.Chart | any;
  incidentScheduleTypeChartRef !: Highcharts.Chart | any;
  inspectionLinkageChartRef !: Highcharts.Chart | any;
  inspectionScheduleTypeChartRef !: Highcharts.Chart | any;
  qualityDispositionChartRef !: Highcharts.Chart | any;
  qualityCheckPointChartRef !: Highcharts.Chart | any;
  assetStateCallback: Highcharts.ChartCallbackFunction = chart => {
    this.assetStateChartRef = chart;
    this.syncAssetStateChartData();
  };
  vendorCallback: Highcharts.ChartCallbackFunction = chart => {
    this.vendorChartRef = chart;
    this.syncVendorChartData();
  };
  departmentCallback: Highcharts.ChartCallbackFunction = chart => {
    this.departmentChartRef = chart;
    this.syncDepartmentChartData();
  };
  manufacturerCallback: Highcharts.ChartCallbackFunction = chart => {
    this.manufacturerChartRef = chart;
    this.syncManufacturerChartData();
  };
  contractChartCallback: Highcharts.ChartCallbackFunction = chart => {
    this.contractChartRef = chart;
    this.applyPieChartData(chart, this.contractStatusChartData);
  };
  insuranceChartCallback: Highcharts.ChartCallbackFunction = chart => {
    this.insuranceChartRef = chart;
    this.applyPieChartData(chart, this.insuranceStatusChartData);
  };
  expiryChartCallback: Highcharts.ChartCallbackFunction = chart => {
    this.expiryChartRef = chart;
    this.applyPieChartData(chart, this.expiryOverviewChartData);
  };
  assetTypeChartCallback: Highcharts.ChartCallbackFunction = chart => {
    this.assetTypeChartRef = chart;
    this.applyPieChartData(chart, this.assetTypeChartData);
  };
  depreciationChartCallback: Highcharts.ChartCallbackFunction = chart => { this.depreciationChartRef = chart;};
  siteWiseChartCallback: Highcharts.ChartCallbackFunction = chart => { this.siteWiseChartRef = chart;};
  locationWiseChartCallback: Highcharts.ChartCallbackFunction = chart => { this.locationWiseChartRef = chart;};
  incidentStatusChartCallback: Highcharts.ChartCallbackFunction = chart => { this.incidentStatusChartRef = chart; };
  inspectionStatusChartCallback: Highcharts.ChartCallbackFunction = chart => { this.inspectionStatusChartRef = chart; };
  incidentPriorityChartCallback: Highcharts.ChartCallbackFunction = chart => { this.incidentPriorityChartRef = chart; };
  incidentScheduleTypeChartCallback: Highcharts.ChartCallbackFunction = chart => { this.incidentScheduleTypeChartRef = chart; };
  inspectionLinkageChartCallback: Highcharts.ChartCallbackFunction = chart => { this.inspectionLinkageChartRef = chart; };
  inspectionScheduleTypeChartCallback: Highcharts.ChartCallbackFunction = chart => { this.inspectionScheduleTypeChartRef = chart; };
  qualityDispositionChartCallback: Highcharts.ChartCallbackFunction = chart => { this.qualityDispositionChartRef = chart; };
  qualityCheckPointChartCallback: Highcharts.ChartCallbackFunction = chart => { this.qualityCheckPointChartRef = chart; };

  /** Static incident / inspection / quality reports. */
  incidentReport: DashboardIncidentReport | null = null;
  inspectionReport: DashboardInspectionReport | null = null;
  qualityReport: DashboardQualityReport | null = null;
  operationsIncidents: DashboardApiIncident[] = [];
  operationsInspections: DashboardApiInspection[] = [];
  operationsReportsLoaded = false;
  operationsReportsLoading = false;
  qualityChecklistReportsLoaded = false;
  qualityChecklistReportsLoading = false;
  private readonly operationsReportColors = {
    status: ['#40916c', '#2d6a4f', '#e9c46a', '#588157', '#95d5b2', '#e76f51'],
    priority: ['#b7e4c7', '#72c052', '#e76f51', '#d62828'],
    source: ['#3a5a40', '#609966', '#a3b18a'],
    linkage: ['#609966', '#a3b18a'],
    schedule: ['#40916c', '#e9c46a']
  };
  incidentStatusChartData: chartData[] = [];
  incidentPriorityChartData: chartData[] = [];
  incidentScheduleTypeChartData: chartData[] = [];
  inspectionStatusChartData: chartData[] = [];
  inspectionLinkageChartData: chartData[] = [];
  inspectionScheduleTypeChartData: chartData[] = [];
  qualityDispositionChartData: chartData[] = [];
  qualityCheckPointChartData: chartData[] = [];

  /** Chart data for contract/insurance/expiry/asset-type widgets (populated in loadDashboardCounts). */
  contractStatusChartData: chartData[] = [];
  insuranceStatusChartData: chartData[] = [];
  expiryOverviewChartData: chartData[] = [];
  assetTypeChartData: chartData[] = [];
  /** Depreciation method breakdown (from depreciation-method-summary API). */
  depreciationBreakdownChartData: chartData[] = [];
  /** Asset count per site (from assets list). */
  siteWiseChartData: chartData[] = [];
  /** Asset count per location/building (from assets list). */
  locationWiseChartData: chartData[] = [];


  constructor(
    private auth: AuthService,
    private router: Router,
    private lang: LangService,
    private route: ActivatedRoute,
    private modalService: NgbModal,
    notifierService: NotifierService,
    private formBuilder: FormBuilder,
    private Location: LocationStrategy
  ) {
    this.notifier = notifierService;
    history.pushState(null, window.location.href);
    this.Location.onPopState(() => {
      history.pushState(null, window.location.href);
    });

    this.route.params.subscribe((params: any) => {
      let l = params["language"];
      this.langRoute = lang.getLanguage();
      lang.changeLang(l);
    })
  }


  filterArray: Array<DASHBOARD_FITLER_CARD> = [];

  /** Config for filter dropdowns (DRY template). */
  readonly filterConfigs: { key: DashboardFilterArrayKey; label: string; noDataMsg: string }[] = [
    { key: 'siteId', label: 'Sites', noDataMsg: 'No Site Found' },
    { key: 'locationId', label: 'Location', noDataMsg: 'No Location Found' },
    { key: 'roomId', label: 'Room', noDataMsg: 'No Room Found' },
    { key: 'categoryId', label: 'Category', noDataMsg: 'No Category Found' },
    { key: 'assetType', label: 'Asset Type', noDataMsg: 'No Asset Type Found' },
    { key: 'assetState', label: 'Asset State', noDataMsg: 'No Asset State Found' },
  ];

  getFilterArr(key: DashboardFilterArrayKey): FormArray {
    return this.filterForm?.get(key) as FormArray;
  }

  /** Screens shown in widget dropdown (excludes Dashboard shell; role-restricted). */
  get widgetDropdownScreens(): DashboardScreenWidget[] {
    return this.dashboardScreens.filter((screen) => {
      const screenId = String(screen.screenId ?? '').trim();
      if (DASHBOARD_WIDGET_EXCLUDED_SCREEN_IDS.has(screenId)) return false;
      if (String(screen.type ?? '').toUpperCase() !== 'MENU') return false;
      return this.isScreenAllowedForCurrentRole(screen);
    });
  }

  /** Widget picker list after search filter (empty query = full list). */
  get widgetPickerScreens(): DashboardScreenWidget[] {
    const query = String(this.widgetSearchText ?? '').trim().toLowerCase();
    const screens = this.widgetDropdownScreens;
    if (!query) return screens;
    return screens.filter((screen) => this.screenMatchesWidgetSearch(screen, query));
  }

  get widgetPickerAllSelected(): boolean {
    const screens = this.widgetPickerScreens;
    return screens.length > 0 && screens.every((s) => this.isScreenWidgetsFlagEnabled(s));
  }

  get widgetPickerSomeSelected(): boolean {
    const screens = this.widgetPickerScreens;
    if (!screens.length) return false;
    const enabledCount = screens.filter((s) => this.isScreenWidgetsFlagEnabled(s)).length;
    return enabledCount > 0 && enabledCount < screens.length;
  }

  /** True if at least one KPI card is visible (admin module enabled). */
  get hasVisibleWidget(): boolean {
    if (!this.showAdminModuleSection) return false;
    return Array.isArray(this.filterArray) && this.filterArray.some((f) => f.show);
  }

  get activeScreenWidgetCount(): number {
    return this.widgetDropdownScreens.filter((s) => this.isScreenWidgetsFlagEnabled(s)).length;
  }

  get allWidgetsSelected(): boolean {
    const screens = this.widgetDropdownScreens;
    return screens.length > 0 && screens.every((s) => this.isScreenWidgetsFlagEnabled(s));
  }

  get someWidgetsSelected(): boolean {
    const screens = this.widgetDropdownScreens;
    if (!screens.length) return false;
    const enabledCount = screens.filter((s) => this.isScreenWidgetsFlagEnabled(s)).length;
    return enabledCount > 0 && enabledCount < screens.length;
  }

  get showAdminModuleSection(): boolean {
    return this.isModuleEnabled('admin');
  }

  /** Asset charts when Asset is selected without full Admin module. */
  get showAssetModuleSection(): boolean {
    return this.isModuleEnabled('asset') && !this.showAdminModuleSection;
  }

  get showInsuranceModuleSection(): boolean {
    return this.isModuleEnabled('insurance') && !this.showAdminModuleSection;
  }

  get showContractModuleSection(): boolean {
    return this.isModuleEnabled('contract') && !this.showAdminModuleSection;
  }

  get showContractChartCard(): boolean {
    return this.isModuleEnabled('contract');
  }

  get showInsuranceChartCard(): boolean {
    return this.isModuleEnabled('insurance');
  }

  get showAssetTypeChartCard(): boolean {
    return this.showAdminModuleSection || this.showAssetModuleSection;
  }

  get showContractInsuranceChartsSection(): boolean {
    return this.showContractChartCard || this.showInsuranceChartCard;
  }

  /** Section heading for contract / insurance chart row (widget-driven). */
  get contractInsuranceSectionTitle(): string {
    const contract = this.showContractChartCard;
    const insurance = this.showInsuranceChartCard;
    if (contract && insurance) return 'Contracts & Insurance';
    if (contract) return 'Contracts';
    if (insurance) return 'Insurance';
    return '';
  }

  /** Asset state / type / site charts (admin or asset-only). */
  get showAssetChartsSection(): boolean {
    return this.showAdminModuleSection || this.showAssetModuleSection;
  }

  /** Contract or insurance chart row (widget-selected modules only). */
  get showComplianceChartsSection(): boolean {
    return this.showContractInsuranceChartsSection;
  }

  get showIncidentReportSection(): boolean {
    return this.isModuleEnabled('incident');
  }

  get showInspectionReportSection(): boolean {
    return this.isModuleEnabled('inspections');
  }

  get showQualityChecklistReportSection(): boolean {
    return this.isModuleEnabled('qualityChecklist');
  }

  get showOperationsReportsSection(): boolean {
    return this.showIncidentReportSection || this.showInspectionReportSection;
  }

  get enabledListModuleKeys(): string[] {
    return DASHBOARD_LIST_MODULE_KEYS.filter((key) => this.isModuleEnabled(key));
  }

  isModuleEnabled(moduleKey: DashboardModuleKey | string): boolean {
    return this.widgetDropdownScreens.some((screen) => {
      if (!this.isScreenWidgetsFlagEnabled(screen)) return false;
      return this.resolveScreenModuleKey(screen) === moduleKey;
    });
  }

  /** Number of filter checkboxes currently checked (across all filter dropdowns). */
  get activeFilterCount(): number {
    if (!this.filterForm) return 0;
    let count = 0;
    this.filterConfigs.forEach((config) => {
      const arr = this.getFilterArr(config.key);
      if (arr?.controls) {
        count += arr.controls.filter((c: any) => c.get('checked')?.value === true).length;
      }
    });
    return count;
  }

  /** True when dashboard data is being refetched (filters or refresh). */
  dashboardLoading = false;

  /** True when chart/table data has been loaded at least once (for empty state). */
  dashboardDataLoaded = false;

  /** Widgets dropdown open state (for aria-expanded). */
  widgetDropdownOpen = false;
  /** Search text for filtering screens in the widget picker dropdown. */
  widgetSearchText = '';
  private rolename = '';
  dashboardScreens: DashboardScreenWidget[] = [];
  dashboardScreensLoading = false;
  dashboardScreensLoaded = false;
  moduleReportViews: Record<string, DashboardModuleReportView> = {};
  widgetPatchSaving = false;
  /** Ignores stale getSummaryByfilters responses (e.g. refresh vs filter race). */
  private dashboardDataRequestSeq = 0;

  /** Counts for contract, insurance, warranty, depreciation, expiry (loaded separately). */
  dashboardCounts: {
    contracts: number;
    insurances: number;
    contractsExpired: number;
    insurancesExpired: number;
    expiringContracts: number;
    expiringInsurances: number;
    warrantyCount: number;
    depreciationValue: number;
  } = {
    contracts: 0,
    insurances: 0,
    contractsExpired: 0,
    insurancesExpired: 0,
    expiringContracts: 0,
    expiringInsurances: 0,
    warrantyCount: 0,
    depreciationValue: 0,
  };

  /** True when chart has data to display. */
  get hasAssetStateChartData(): boolean {
    return Array.isArray(this.AssetStateDatabase) && this.AssetStateDatabase.length > 0;
  }
  get hasVendorChartData(): boolean {
    return Array.isArray(this.VendorDatabase) && this.VendorDatabase.length > 0;
  }
  get hasDepartmentChartData(): boolean {
    return Array.isArray(this.DepartmentDatabase) && this.DepartmentDatabase.length > 0;
  }
  get hasManufacturerChartData(): boolean {
    return Array.isArray(this.ManufacturerDatabase) && this.ManufacturerDatabase.length > 0;
  }
  get hasContractChartData(): boolean {
    return Array.isArray(this.contractStatusChartData) && this.contractStatusChartData.length > 0;
  }
  get hasInsuranceChartData(): boolean {
    return Array.isArray(this.insuranceStatusChartData) && this.insuranceStatusChartData.length > 0;
  }
  get hasExpiryChartData(): boolean {
    return Array.isArray(this.expiryOverviewChartData) && this.expiryOverviewChartData.length > 0;
  }
  get hasAssetTypeChartData(): boolean {
    return Array.isArray(this.assetTypeChartData) && this.assetTypeChartData.length > 0;
  }
  get hasDepreciationChartData(): boolean {
    return Array.isArray(this.depreciationBreakdownChartData) && this.depreciationBreakdownChartData.length > 0;
  }
  get hasSiteWiseChartData(): boolean {
    return Array.isArray(this.siteWiseChartData) && this.siteWiseChartData.length > 0;
  }
  get hasLocationWiseChartData(): boolean {
    return Array.isArray(this.locationWiseChartData) && this.locationWiseChartData.length > 0;
  }
  get hasIncidentStatusChartData(): boolean {
    return this.incidentStatusChartData.length > 0;
  }
  get hasIncidentPriorityChartData(): boolean {
    return this.incidentPriorityChartData.length > 0;
  }
  get hasIncidentScheduleTypeChartData(): boolean {
    return this.incidentScheduleTypeChartData.length > 0;
  }
  get hasInspectionStatusChartData(): boolean {
    return this.inspectionStatusChartData.length > 0;
  }
  get hasInspectionLinkageChartData(): boolean {
    return this.inspectionLinkageChartData.length > 0;
  }
  get hasInspectionScheduleTypeChartData(): boolean {
    return this.inspectionScheduleTypeChartData.length > 0;
  }
  get hasIncidentReportTable(): boolean {
    return (this.incidentReport?.rows?.length ?? 0) > 0;
  }
  get hasInspectionReportTable(): boolean {
    return (this.inspectionReport?.rows?.length ?? 0) > 0;
  }
  get hasQualityDispositionChartData(): boolean {
    return this.qualityDispositionChartData.length > 0;
  }
  get hasQualityCheckPointChartData(): boolean {
    return this.qualityCheckPointChartData.length > 0;
  }

  /** True if asset type summary table has any data to show. */
  get hasAssetTypeTableData(): boolean {
    if (!this.assetType?.length) return false;
    return this.assetType.some((name) => {
      const v = this.getAssetValue(name);
      return v != null && v !== '' && Number(v) !== 0;
    });
  }

  /** Total assets from assetExecutiveSummary.totalAsset (getSummaryByfilters). */
  get totalAssetCount(): number {
    const n = Number(this.executiveTotalAsset);
    return Number.isFinite(n) ? n : 0;
  }

  /** Count from asset-state chart data by state name (e.g. Active, Expired, InRepair). */
  getAssetStateCount(stateKey: string): number {
    const arr = this.AssetStateDatabase;
    if (!Array.isArray(arr)) return 0;
    const entry = arr.find((e: chartData) => String(e.name).toLowerCase() === stateKey.toLowerCase());
    return entry != null && typeof entry.y === 'number' ? entry.y : 0;
  }

  /** Meaningful summary widgets computed from current dashboard data. */
  get computedWidgets(): DASHBOARD_FITLER_CARD[] {
    const total = this.totalAssetCount;
    const sitesCount = this.getFilterArr('siteId')?.controls?.length ?? 0;
    const locationsCount = this.getFilterArr('locationId')?.controls?.length ?? 0;
    const roomsCount = this.getFilterArr('roomId')?.controls?.length ?? 0;
    const categoriesCount = this.getFilterArr('categoryId')?.controls?.length ?? 0;
    // API assetStateSummary keys: Active → Working, Expired → Expired, InRepair → Under repair
    const working = this.getAssetStateCount('Active');
    const expired = this.getAssetStateCount('Expired');
    const repair = this.getAssetStateCount('InRepair');
    return [
      {
        id: 'computed_total_assets',
        label: 'AM_DASHBOARD.AD-129',
        value: total.toLocaleString(),
        icon: 'ASSET_VALUE',
        name: 'TOTAL_ASSETS',
        show: true,
      },
      {
        id: 'computed_asset_types',
        label: 'AM_DASHBOARD.AD-130',
        value: String(this.assetType?.length ?? 0),
        footer: 'Types tracked',
        icon: 'TOOLS',
        name: 'ASSET_TYPES',
        show: true,
      },
      {
        id: 'computed_vendors',
        label: 'AM_DASHBOARD.AD-131',
        value: String(this.VendorDatabase?.length ?? 0),
        footer: 'With assets',
        icon: 'PURCHASE',
        name: 'VENDORS',
        show: true,
      },
      {
        id: 'computed_departments',
        label: 'AM_DASHBOARD.AD-132',
        value: String(this.DepartmentDatabase?.length ?? 0),
        footer: 'With allocation',
        icon: 'USER',
        name: 'DEPARTMENTS',
        show: true,
      },
      {
        id: 'computed_manufacturers',
        label: 'AM_DASHBOARD.AD-133',
        value: String(this.ManufacturerDatabase?.length ?? 0),
        footer: 'In portfolio',
        icon: 'RECYCLE',
        name: 'MANUFACTURERS',
        show: true,
      },
      {
        id: 'computed_asset_states',
        label: 'AM_DASHBOARD.AD-134',
        value: String(this.AssetStateDatabase?.length ?? 0),
        footer: 'Lifecycle states',
        icon: 'RIGHT_ARROW',
        name: 'ASSET_STATES',
        show: true,
      },
      {
        id: 'computed_sites',
        label: 'AM_DASHBOARD.AD-135',
        value: String(sitesCount),
        footer: 'In master data',
        icon: 'TOOLS',
        name: 'SITES',
        show: true,
      },
      {
        id: 'computed_locations',
        label: 'AM_DASHBOARD.AD-136',
        value: String(locationsCount),
        footer: 'Buildings',
        icon: 'ASSET_VALUE',
        name: 'LOCATIONS',
        show: true,
      },
      {
        id: 'computed_rooms',
        label: 'AM_DASHBOARD.AD-137',
        value: String(roomsCount),
        footer: 'In master data',
        icon: 'USER',
        name: 'ROOMS',
        show: true,
      },
      {
        id: 'computed_categories',
        label: 'AM_DASHBOARD.AD-138',
        value: String(categoriesCount),
        footer: 'Asset categories',
        icon: 'TOOLS',
        name: 'CATEGORIES',
        show: true,
      },
      {
        id: 'computed_working',
        label: 'AM_DASHBOARD.AD-139',
        value: String(working),
        footer: 'In use',
        icon: 'RIGHT_ARROW',
        name: 'WORKING',
        show: true,
      },
      {
        id: 'computed_expired',
        label: 'AM_DASHBOARD.AD-140',
        value: String(expired),
        footer: 'End of life',
        icon: 'THUMBS_DOWN',
        name: 'EXPIRED',
        show: true,
      },
      {
        id: 'computed_repair',
        label: 'AM_DASHBOARD.AD-141',
        value: String(repair),
        footer: 'In maintenance',
        icon: 'BROKEN',
        name: 'REPAIR',
        show: true,
      },
      {
        id: 'computed_contracts',
        label: 'AM_DASHBOARD.AD-143',
        value: String(this.dashboardCounts.contracts),
        footer: 'Total contracts',
        icon: 'PURCHASE',
        name: 'CONTRACTS',
        show: this.isModuleEnabled('contract'),
      },
      {
        id: 'computed_insurances',
        label: 'AM_DASHBOARD.AD-144',
        value: String(this.dashboardCounts.insurances),
        footer: 'Policies',
        icon: 'INSURANCE',
        name: 'INSURANCES',
        show: this.isModuleEnabled('insurance'),
      },
      {
        id: 'computed_warranty',
        label: 'AM_DASHBOARD.AD-145',
        value: String(this.dashboardCounts.warrantyCount),
        footer: 'Warranties tracked',
        icon: 'WARRANTY',
        name: 'WARRANTY',
        show: true,
      },
      {
        id: 'computed_depreciation',
        label: 'AM_DASHBOARD.AD-146',
        value: String(this.dashboardCounts.depreciationValue),
        footer: 'Depreciation value',
        icon: 'DOLLAR',
        name: 'DEPRECIATION',
        show: true,
      },
      {
        id: 'computed_expiring',
        label: 'AM_DASHBOARD.AD-147',
        value: String(
          (this.isModuleEnabled('contract') ? this.dashboardCounts.expiringContracts : 0) +
          (this.isModuleEnabled('insurance') ? this.dashboardCounts.expiringInsurances : 0)
        ),
        footer: 'Expiring in 30 days',
        icon: 'RIGHT_ARROW',
        name: 'EXPIRING',
        show: this.isModuleEnabled('contract') || this.isModuleEnabled('insurance'),
      },
      {
        id: 'computed_expired_contracts_insurance',
        label: 'AM_DASHBOARD.AD-148',
        value: String(
          (this.isModuleEnabled('contract') ? this.dashboardCounts.contractsExpired : 0) +
          (this.isModuleEnabled('insurance') ? this.dashboardCounts.insurancesExpired : 0)
        ),
        footer: 'Contracts & insurance expired',
        icon: 'THUMBS_DOWN',
        name: 'EXPIRED_CI',
        show: this.isModuleEnabled('contract') || this.isModuleEnabled('insurance'),
      },
    ];
  }

  ngOnInit(): void {
    this.loadRoleFromStorage();
    this.filterArray.sort((a, b) => +a.id - +b.id);
    this.filterForm = this.formBuilder.group({
      siteId: this.formBuilder.array([]),
      locationId: this.formBuilder.array([]),
      roomId: this.formBuilder.array([]),
      categoryId: this.formBuilder.array([]),
      assetType: this.formBuilder.array([]),
      assetState: this.formBuilder.array([])
    });
    this.queryAssetDetails();
    this.reloadDashboardData();
    window.scrollTo(0, 0);
  }

  /** Reload all dashboard data (same path as initial load). */
  private reloadDashboardData(): void {
    const requestSeq = ++this.dashboardDataRequestSeq;
    this.resetDashboardFilterSelection();
    this.widgetChartsLoaded = false;
    this.moduleReportViews = {};
    this.operationsReportsLoaded = false;
    this.operationsReportsLoading = false;
    this.qualityChecklistReportsLoaded = false;
    this.qualityChecklistReportsLoading = false;

    this.loadDashboardFilters(this.defaultData, requestSeq);
    this.loadDashboardCounts();
    this.loadDashboardScreens();
  }

  private resetDashboardFilterSelection(): void {
    if (!this.filterForm) return;
    this.filterConfigs.forEach((config) => {
      const arr = this.getFilterArr(config.key);
      arr?.controls?.forEach((c: any) => c.get('checked')?.setValue(false));
    });
  }

  private readonly CONTRACT_CHART_COLORS: string[] = ['#40916c', '#2d6a4f', '#95d5b2', '#b7e4c7', '#d8f3dc'];
  private readonly INSURANCE_CHART_COLORS: string[] = ['#588157', '#3a5a40', '#a3b18a', '#dad7cd', '#344e41'];
  private readonly EXPIRY_CHART_COLORS: string[] = ['#72c052', '#e9c46a', '#e76f51'];
  private readonly ASSET_TYPE_CHART_COLORS: string[] = ['#081c15', '#b7e4c7', '#95d5b2', '#a3b18a', '#588157', '#3a5a40', '#dad7cd'];
  private readonly DEPRECIATION_CHART_COLORS: string[] = ['#2d6a4f', '#40916c', '#e76f51', '#e9c46a', '#95d5b2'];
  private readonly SITE_LOCATION_CHART_COLORS: string[] = ['#40513B', '#609966', '#9DC08B', '#A4BE7B', '#72c052', '#588157', '#3a5a40'];

  /** Load contract, insurance, warranty, depreciation and expiry counts (runs in parallel, non-blocking). */
  loadDashboardCounts(): void {
    const now = new Date();
    const in30Days = new Date(now.getTime() + 30 * 24 * 60 * 60 * 1000);
    const parseDate = (v: any): Date | null => {
      if (v == null) return null;
      if (v instanceof Date) return v;
      const d = new Date(v);
      return isNaN(d.getTime()) ? null : d;
    };
    const isExpiringSoon = (d: Date | null): boolean =>
      d != null && d.getTime() >= now.getTime() && d.getTime() <= in30Days.getTime();

    Promise.all([
      this.auth.queryService('contracts', {}).then((data: any) => {
        const rawList = Array.isArray(data) ? data : (data?.data != null && Array.isArray(data.data) ? data.data : []);
        const list = excludeDashboardDeletedRows(rawList);
        let expired = 0;
        let expiringSoon = 0;
        const statusCounts: Record<string, number> = {};
        list.forEach((c: any) => {
          const st = c?.status ?? 'Unknown';
          if (isDashboardDeletedStatus(st)) return;
          statusCounts[st] = (statusCounts[st] || 0) + 1;
          if (st === 'EXPIRED' || st === 'TERMINATED') expired++;
          else {
            const toDate = parseDate(c?.toDate);
            if (toDate && toDate.getTime() < now.getTime()) expired++;
            else if (isExpiringSoon(toDate)) expiringSoon++;
          }
        });
        this.dashboardCounts.contracts = list.length;
        this.dashboardCounts.contractsExpired = expired;
        this.dashboardCounts.expiringContracts = expiringSoon;
        this.contractStatusChartData = Object.entries(statusCounts)
          .filter(([name]) => !isDashboardDeletedChartBucket(name))
          .map(([name], i) => ({
          name,
          y: statusCounts[name],
          color: this.CONTRACT_CHART_COLORS[i % this.CONTRACT_CHART_COLORS.length],
        }));
      }).catch(() => { this.contractStatusChartData = []; }),
      this.auth.queryService('insurances', {}).then((data: any) => {
        const rawList = Array.isArray(data) ? data : (data?.data != null && Array.isArray(data.data) ? data.data : []);
        const list = excludeDashboardDeletedRows(rawList);
        let expired = 0;
        let expiringSoon = 0;
        const statusCounts: Record<string, number> = {};
        list.forEach((i: any) => {
          const st = i?.status ?? 'Unknown';
          if (isDashboardDeletedStatus(st)) return;
          statusCounts[st] = (statusCounts[st] || 0) + 1;
          if (st === 'EXPIRED' || st === 'CANCELLED') expired++;
          else {
            const endDate = parseDate(i?.endDate);
            if (endDate && endDate.getTime() < now.getTime()) expired++;
            else if (isExpiringSoon(endDate)) expiringSoon++;
          }
        });
        this.dashboardCounts.insurances = list.length;
        this.dashboardCounts.insurancesExpired = expired;
        this.dashboardCounts.expiringInsurances = expiringSoon;
        this.insuranceStatusChartData = Object.entries(statusCounts)
          .filter(([name]) => !isDashboardDeletedChartBucket(name))
          .map(([name], idx) => ({
          name,
          y: statusCounts[name],
          color: this.INSURANCE_CHART_COLORS[idx % this.INSURANCE_CHART_COLORS.length],
        }));
      }).catch(() => { this.insuranceStatusChartData = []; }),
      this.auth.queryService('assetsummary', {}).then((data: any) => {
        const summary = data?.assetExecutiveSummary ?? data;
        const val = summary?.deprecationValue ?? summary?.depreciationValue;
        this.dashboardCounts.depreciationValue = typeof val === 'number' ? val : 0;
        const cat = data?.assetcategorySummary ?? data?.assetCategorySummary;
        if (cat) {
          this.adminAssetType = this.updateFromPartial(this.adminAssetType, cat);
        }
        if (this.assetType?.length) {
          const summary = cat ?? this.adminAssetType;
          this.assetTypeChartData = this.assetType.map((name, idx) => {
            const v = this.getAssetValueFromSummary(summary, name);
            return {
              name,
              y: typeof v === 'number' ? v : Number(v) || 0,
              color: this.ASSET_TYPE_CHART_COLORS[idx % this.ASSET_TYPE_CHART_COLORS.length],
            };
          }).filter(d => d.y > 0);
        } else {
          this.assetTypeChartData = [];
        }
      }).catch(() => { this.assetTypeChartData = []; }),
      this.auth.queryService('depreciation-method-summary', {}).then((data: any) => {
        this.buildDepreciationMethodChart(data);
      }).catch(() => { this.depreciationBreakdownChartData = []; }),
      this.auth.queryService('assets', {}).then((data: any) => {
        const rawList = Array.isArray(data) ? data : (data?.data != null && Array.isArray(data.data) ? data.data : []);
        this.buildSiteAndLocationWiseCharts(excludeDashboardDeletedRows(rawList));
      }).catch(() => { this.siteWiseChartData = []; this.locationWiseChartData = []; }),
      this.auth.queryService('warranties', {}).then((data: any) => {
        const rawList = Array.isArray(data) ? data : (data?.data != null && Array.isArray(data.data) ? data.data : []);
        const list = excludeDashboardDeletedRows(rawList);
        this.dashboardCounts.warrantyCount = Array.isArray(list) ? list.length : 0;
      }).catch(() => { this.dashboardCounts.warrantyCount = 0; }),
    ]).then(() => {
      this.buildExpiryOverviewChart();
      this.buildAssetTypeChartFromLocal();
      this.widgetChartsLoaded = true;
      this.scheduleWidgetChartsRefresh();
    }).catch(() => {
      this.widgetChartsLoaded = true;
      this.scheduleWidgetChartsRefresh();
    });
  }

  /** Set when contract/insurance/expiry chart data has been loaded (for empty states). */
  widgetChartsLoaded = false;

  private getAssetValueFromSummary(cat: any, typeName: string): number {
    const keyMap: Record<string, string> = {
      'Buildings': 'Buildings',
      'Building Improvement': 'BuildingImprovement',
      'Supplies': 'supplies',
      'Machinery': 'machinery',
      'Vehicles': 'Vehicles',
      'Tools': 'tools',
      'Computer Equipment': 'ComputerEquipment',
    };
    const key = keyMap[typeName];
    const val = key ? cat[key] : undefined;
    return typeof val === 'number' ? val : (val != null && val !== '' ? Number(val) : 0);
  }

  private buildExpiryOverviewChart(): void {
    const active = this.dashboardCounts.contracts + this.dashboardCounts.insurances
      - this.dashboardCounts.contractsExpired - this.dashboardCounts.insurancesExpired
      - this.dashboardCounts.expiringContracts - this.dashboardCounts.expiringInsurances;
    const expiring = this.dashboardCounts.expiringContracts + this.dashboardCounts.expiringInsurances;
    const expired = this.dashboardCounts.contractsExpired + this.dashboardCounts.insurancesExpired;
    this.expiryOverviewChartData = [];
    if (active > 0) this.expiryOverviewChartData.push({ name: 'Active', y: active, color: this.EXPIRY_CHART_COLORS[0] });
    if (expiring > 0) this.expiryOverviewChartData.push({ name: 'Expiring soon', y: expiring, color: this.EXPIRY_CHART_COLORS[1] });
    if (expired > 0) this.expiryOverviewChartData.push({ name: 'Expired', y: expired, color: this.EXPIRY_CHART_COLORS[2] });
  }

  private buildDepreciationMethodChart(response: any): void {
    const items = Array.isArray(response?.data) ? response.data : [];
    if (!items.length) {
      this.depreciationBreakdownChartData = [];
      return;
    }
    this.depreciationBreakdownChartData = items
      .filter((item: any) => Number(item?.count) > 0)
      .map((item: any, i: number) => ({
        name: String(item.depreciationMethod ?? 'Unknown'),
        y: Number(item.count) || 0,
        color: this.DEPRECIATION_CHART_COLORS[i % this.DEPRECIATION_CHART_COLORS.length],
      }));
  }

  private buildSiteAndLocationWiseCharts(assets: any[]): void {
    const siteCounts: Record<string, number> = {};
    const locationCounts: Record<string, number> = {};
    assets.forEach((a: any) => {
      if (rowHasDashboardDeletedStatus(a)) return;
      const siteKey = a?.siteName ?? a?.site ?? a?.siteId ?? 'Unknown';
      const siteLabel = typeof siteKey === 'string' ? siteKey : String(siteKey);
      siteCounts[siteLabel] = (siteCounts[siteLabel] || 0) + 1;
      const locKey = a?.buildingName ?? a?.building ?? a?.locationName ?? a?.locationId ?? a?.buildingId ?? 'Unknown';
      const locLabel = typeof locKey === 'string' ? locKey : String(locKey);
      locationCounts[locLabel] = (locationCounts[locLabel] || 0) + 1;
    });
    this.siteWiseChartData = Object.entries(siteCounts)
      .map(([name], i) => ({ name, y: siteCounts[name], color: this.SITE_LOCATION_CHART_COLORS[i % this.SITE_LOCATION_CHART_COLORS.length] }))
      .sort((a, b) => b.y - a.y);
    this.locationWiseChartData = Object.entries(locationCounts)
      .map(([name], i) => ({ name, y: locationCounts[name], color: this.SITE_LOCATION_CHART_COLORS[i % this.SITE_LOCATION_CHART_COLORS.length] }))
      .sort((a, b) => b.y - a.y);
  }

  private buildAssetTypeChartFromLocal(): void {
    if (this.assetTypeChartData.length > 0) return;
    if (!this.assetType?.length) return;
    this.assetTypeChartData = this.assetType.map((name, idx) => {
      const v = this.getAssetValue(name);
      const num = v != null && v !== '' ? Number(v) : 0;
      return {
        name,
        y: num,
        color: this.ASSET_TYPE_CHART_COLORS[idx % this.ASSET_TYPE_CHART_COLORS.length],
      };
    }).filter(d => d.y > 0);
  }

  private applyPieChartData(chart: Highcharts.Chart | undefined, data: chartData[]): void {
    if (!chart?.series?.[0]) return;
    chart.series[0].setData(data, true, undefined, false);
    setTimeout(() => chart.reflow(), 0);
  }

  private refreshComplianceChartOptions(): void {
    this.contractStatusChartsData = this.buildCompliancePieOptions(
      'Contract by team',
      this.contractStatusChartData,
      'Contracts'
    );
    this.insuranceStatusChartsData = this.buildCompliancePieOptions(
      'Insurance by team',
      this.insuranceStatusChartData,
      'Insurance'
    );
    this.expiryOverviewChartsData = this.buildCompliancePieOptions(
      'Expiry overview',
      this.expiryOverviewChartData,
      'Items'
    );
    this.assetTypeChartsData = this.buildCompliancePieOptions(
      'Asset by type',
      this.assetTypeChartData,
      'Asset type'
    );
    this.depreciationBreakdownChartsData = this.buildCompliancePieOptions(
      'Depreciation by method',
      this.depreciationBreakdownChartData,
      'Assets'
    );
  }

  /** Rebuild options and push data after charts mount (e.g. widget enabled after async load). */
  private scheduleWidgetChartsRefresh(): void {
    this.refreshComplianceChartOptions();
    setTimeout(() => {
      this.updateWidgetChartRefs();
      [this.contractChartRef, this.insuranceChartRef, this.expiryChartRef, this.assetTypeChartRef, this.depreciationChartRef]
        .forEach((chart) => chart?.reflow?.());
    }, 120);
  }

  private updateWidgetChartRefs(): void {
    this.applyPieChartData(this.contractChartRef, this.contractStatusChartData);
    this.applyPieChartData(this.insuranceChartRef, this.insuranceStatusChartData);
    this.applyPieChartData(this.expiryChartRef, this.expiryOverviewChartData);
    this.applyPieChartData(this.assetTypeChartRef, this.assetTypeChartData);
    this.applyPieChartData(this.depreciationChartRef, this.depreciationBreakdownChartData);
    if (this.siteWiseChartRef?.series?.[0]) this.siteWiseChartRef.series[0].update({ data: this.siteWiseChartData });
    if (this.locationWiseChartRef?.series?.[0]) this.locationWiseChartRef.series[0].update({ data: this.locationWiseChartData });
    this.updateOperationsReportChartRefs();
  }

  loadDashboardScreens(): void {
    this.dashboardScreensLoading = true;
    this.auth.queryService('all/screens', {}).then((data: any) => {
      this.dashboardScreens = this.unwrapApiList<DashboardScreenWidget>(data)
        .map((screen) => this.normalizeDashboardScreen(screen))
        .sort((a, b) => (a.screenOrder ?? 0) - (b.screenOrder ?? 0));
    }).catch(() => {
      this.dashboardScreens = [];
      this.notifier.notify('error', 'Failed to load dashboard widgets');
    }).finally(() => {
      this.dashboardScreensLoading = false;
      this.dashboardScreensLoaded = true;
      this.loadModuleReportsIfNeeded(true);
      if (this.widgetChartsLoaded) {
        this.scheduleWidgetChartsRefresh();
      }
    });
  }

  private normalizeDashboardScreen(raw: DashboardScreenWidget): DashboardScreenWidget {
    return {
      ...raw,
      screenId: String(raw?.screenId ?? '').trim(),
      screenName: String(raw?.screenName ?? '').trim() || String(raw?.screenId ?? ''),
      widgets: this.isScreenWidgetsFlagEnabled(raw)
    };
  }

  private loadRoleFromStorage(): void {
    const fromKey = localStorage.getItem('asatrax_rolename');
    if (fromKey?.trim()) {
      this.rolename = this.normalizeRoleName(fromKey);
      return;
    }
    try {
      const roleRaw = localStorage.getItem('asatrax_role');
      if (roleRaw) {
        const role = JSON.parse(roleRaw);
        this.rolename = this.normalizeRoleName(role?.roleName ?? role?.name);
        return;
      }
    } catch {
      /* ignore */
    }
    try {
      const userRaw = localStorage.getItem('astarax_user') ?? localStorage.getItem('asatrax_user');
      if (userRaw) {
        const user = JSON.parse(userRaw);
        this.rolename = this.normalizeRoleName(user?.roleName);
      }
    } catch {
      /* ignore */
    }
  }

  private normalizeRoleName(value: unknown): string {
    let name = String(value ?? '').trim();
    if (name.toUpperCase().startsWith('ROLE_')) {
      name = name.slice(5).trim();
    }
    return name;
  }

  private get normalizedRoleName(): string {
    return this.normalizeRoleName(this.rolename).toUpperCase();
  }

  private hasUnrestrictedWidgetAccess(): boolean {
    const role = this.normalizedRoleName;
    return role === 'ADMIN' || role === 'SUPERADMIN' || role === 'SUPER_ADMIN';
  }

  private isScreenAllowedForCurrentRole(screen: DashboardScreenWidget): boolean {
    if (this.hasUnrestrictedWidgetAccess()) return true;
    const matcher = DASHBOARD_ROLE_WIDGET_RESTRICTIONS[this.normalizedRoleName];
    if (!matcher) return true;
    return this.screenMatches(screen, matcher);
  }

  isScreenWidgetsFlagEnabled(screen: DashboardScreenWidget | null | undefined): boolean {
    if (!screen) return false;
    const raw = screen.widgets as unknown;
    if (raw === true || raw === 1) return true;
    if (typeof raw === 'string') {
      const t = raw.trim().toLowerCase();
      return t === 'true' || t === '1' || t === 'yes';
    }
    return false;
  }

  isScreenWidgetEnabled(matcher: DashboardScreenMatcher): boolean {
    if (!this.widgetDropdownScreens.length) return false;
    return this.widgetDropdownScreens.some((screen) => {
      if (!this.isScreenWidgetsFlagEnabled(screen)) return false;
      return this.screenMatches(screen, matcher);
    });
  }

  private screenMatches(screen: DashboardScreenWidget, matcher: DashboardScreenMatcher): boolean {
    const id = String(screen.screenId ?? '').trim();
    const path = String(screen.path ?? '').trim().toLowerCase();
    const name = String(screen.screenName ?? '').trim().toLowerCase();
    if (matcher.screenIds?.some((sid) => id === String(sid).trim())) return true;
    if (matcher.paths?.some((p) => {
      const needle = p.trim().toLowerCase();
      return path === needle || path.endsWith(needle);
    })) return true;
    if (matcher.names?.some((n) => name === n.trim().toLowerCase())) return true;
    return false;
  }

  private resolveScreenModuleKey(screen: DashboardScreenWidget): string {
    const match = DASHBOARD_SCREEN_MODULE_MATCHERS.find((entry) =>
      this.screenMatches(screen, entry.matcher)
    );
    return match?.moduleKey ?? `screen_${String(screen.screenId ?? '').trim()}`;
  }

  onScreenWidgetToggle(screen: DashboardScreenWidget, checked: boolean): void {
    const screenId = String(screen?.screenId ?? '').trim();
    if (!screenId || this.widgetPatchSaving) return;

    const previous = screen.widgets;
    screen.widgets = checked;
    this.widgetPatchSaving = true;

    this.patchScreenWidgets([screenId], checked)
      .then(() => {
        this.loadModuleReportsIfNeeded();
        this.scheduleWidgetChartsRefresh();
      })
      .catch(() => {
        screen.widgets = previous;
        this.notifier.notify('error', 'Failed to update widget');
      })
      .finally(() => {
        this.widgetPatchSaving = false;
      });
  }

  private screenMatchesWidgetSearch(screen: DashboardScreenWidget, query: string): boolean {
    const haystack = [
      screen.screenName,
      screen.screenDescription,
      screen.path
    ]
      .map((value) => String(value ?? '').toLowerCase())
      .join(' ');
    return haystack.includes(query);
  }

  onSelectAllWidgetsToggle(checked: boolean): void {
    const screens = this.widgetPickerScreens;
    const screenIds = screens
      .map((s) => String(s.screenId ?? '').trim())
      .filter(Boolean);
    if (!screenIds.length || this.widgetPatchSaving) return;

    const previous = screens.map((s) => ({
      screenId: String(s.screenId ?? '').trim(),
      widgets: s.widgets
    }));
    screens.forEach((s) => { s.widgets = checked; });
    this.widgetPatchSaving = true;

    this.patchScreenWidgets(screenIds, checked)
      .then(() => {
        this.loadModuleReportsIfNeeded();
        this.scheduleWidgetChartsRefresh();
      })
      .catch(() => {
        previous.forEach(({ screenId, widgets }) => {
          const screen = this.dashboardScreens.find(
            (s) => String(s.screenId ?? '').trim() === screenId
          );
          if (screen) screen.widgets = widgets;
        });
        this.notifier.notify('error', 'Failed to update widgets');
      })
      .finally(() => {
        this.widgetPatchSaving = false;
      });
  }

  /** PATCH /screens/widgets — batch update widget flags. */
  private patchScreenWidgets(screenIds: string[], widgets: boolean): Promise<void> {
    return this.auth.patchService('screens/widgets', { screenIds, widgets }).then((data: any) => {
      const updated = this.unwrapApiList<DashboardScreenWidget>(data)
        .map((screen) => this.normalizeDashboardScreen(screen));
      if (updated.length) {
        this.mergeWidgetApiUpdates(updated);
      }
    });
  }

  private mergeWidgetApiUpdates(updated: DashboardScreenWidget[]): void {
    const byId = new Map(
      updated.map((screen) => [String(screen.screenId ?? '').trim(), screen])
    );
    this.dashboardScreens = this.dashboardScreens.map((screen) => {
      const id = String(screen.screenId ?? '').trim();
      const patch = byId.get(id);
      if (!patch) return screen;
      return { ...screen, widgets: patch.widgets };
    });
  }

  getScreenForModule(moduleKey: DashboardModuleKey): DashboardScreenWidget | undefined {
    return this.widgetDropdownScreens.find((screen) => this.resolveScreenModuleKey(screen) === moduleKey);
  }

  loadModuleReportsIfNeeded(forceReload = false): void {
    this.loadOperationsReportsIfNeeded(forceReload);
    this.loadQualityChecklistReportIfNeeded(forceReload);
    DASHBOARD_LIST_MODULE_KEYS.forEach((moduleKey) => {
      if (this.isModuleEnabled(moduleKey)) {
        this.loadListModuleReport(moduleKey, forceReload);
      } else {
        delete this.moduleReportViews[moduleKey];
      }
    });
  }

  getModuleReport(moduleKey: string): DashboardModuleReportView | null {
    return this.moduleReportViews[moduleKey] ?? null;
  }

  private loadListModuleReport(moduleKey: DashboardModuleKey, forceReload = false): void {
    const existing = this.moduleReportViews[moduleKey];
    if (existing?.loading) return;
    if (!forceReload && existing?.loaded) return;

    if (moduleKey === 'report') {
      this.moduleReportViews[moduleKey] = {
        moduleKey: 'report',
        title: 'Reports Overview',
        subtitle: 'Inspection and incident report types',
        loading: false,
        loaded: true,
        summary: [
          { label: 'Inspection reports', value: 3 },
          { label: 'Incident reports', value: 2 },
          { label: 'Total types', value: 5 }
        ],
        columns: [
          { key: 'group', label: 'Group' },
          { key: 'label', label: 'Report' }
        ],
        rows: [
          { group: 'Inspection', label: 'Inspections by Form' },
          { group: 'Inspection', label: 'Pass/Fail Rate by Form' },
          { group: 'Inspection', label: 'Overdue Inspections' },
          { group: 'Incident', label: 'Incident Analysis' },
          { group: 'Incident', label: 'Incident Cost' }
        ]
      };
      return;
    }

    const config = this.getListModuleReportConfig(moduleKey);
    if (!config) return;

    this.moduleReportViews[moduleKey] = {
      moduleKey,
      title: config.title,
      subtitle: config.subtitle,
      loading: true,
      loaded: false,
      summary: [],
      columns: config.columns,
      rows: []
    };

    const pagePayload = { page: 0, size: 10, search: '' };
    const request = config.usePageApi
      ? (config.useQueryApi
        ? this.auth.queryService(config.endpoint, pagePayload)
        : this.auth.createService(config.endpoint, pagePayload))
      : this.auth.queryService(config.endpoint, {});

    request.then((data: any) => {
      const rawRows = config.usePageApi
        ? (Array.isArray(data?.content) ? data.content : [])
        : this.unwrapApiList<any>(data);
      const rows = excludeDashboardDeletedRows(rawRows);
      const total = rows.length;
      this.moduleReportViews[moduleKey] = {
        moduleKey,
        title: config.title,
        subtitle: config.subtitle,
        loading: false,
        loaded: true,
        summary: config.buildSummary(rows, total),
        columns: config.columns,
        rows: rows.slice(0, 10)
      };
    }).catch(() => {
      this.moduleReportViews[moduleKey] = {
        moduleKey,
        title: config.title,
        subtitle: config.subtitle,
        loading: false,
        loaded: true,
        summary: config.buildSummary([], 0),
        columns: config.columns,
        rows: []
      };
    });
  }

  private getListModuleReportConfig(moduleKey: DashboardModuleKey): {
    endpoint: string;
    usePageApi: boolean;
    useQueryApi?: boolean;
    title: string;
    subtitle: string;
    columns: Array<{ key: string; label: string }>;
    buildSummary: (rows: any[], total: number) => Array<{ label: string; value: string | number }>;
  } | null {
    const configs: Partial<Record<DashboardModuleKey, {
      endpoint: string;
      usePageApi: boolean;
      useQueryApi?: boolean;
      title: string;
      subtitle: string;
      columns: Array<{ key: string; label: string }>;
      buildSummary: (rows: any[], total: number) => Array<{ label: string; value: string | number }>;
    }>> = {
      bidder: {
        endpoint: 'bidder/page',
        usePageApi: true,
        title: 'Bidder Summary',
        subtitle: 'Registered bidders and compliance status',
        columns: [
          { key: 'bidderNumber', label: 'Bidder #' },
          { key: 'firstName', label: 'Name' },
          { key: 'email', label: 'Email' },
          { key: 'status', label: 'Status' },
          { key: 'complianceStatus', label: 'Compliance' }
        ],
        buildSummary: (rows, total) => [
          { label: 'Total', value: total },
          { label: 'Active', value: rows.filter((r) => String(r?.status ?? '').toUpperCase() === 'ACTIVE').length },
          { label: 'Compliant', value: rows.filter((r) => String(r?.complianceStatus ?? '').toUpperCase() === 'COMPLIANT').length }
        ]
      },
      auction: {
        endpoint: 'auction/page',
        usePageApi: true,
        useQueryApi: true,
        title: 'Auction Summary',
        subtitle: 'Auction listings and disposal activity',
        columns: [
          { key: 'auctionId', label: 'Auction ID' },
          { key: 'auctionName', label: 'Name' },
          { key: 'status', label: 'Status' },
          { key: 'startDate', label: 'Start' },
          { key: 'endDate', label: 'End' }
        ],
        buildSummary: (rows, total) => [
          { label: 'Total', value: total },
          { label: 'Open', value: rows.filter((r) => String(r?.status ?? '').toUpperCase() === 'OPEN').length },
          { label: 'Closed', value: rows.filter((r) => String(r?.status ?? '').toUpperCase() === 'CLOSED').length }
        ]
      },
      cases: {
        endpoint: 'cases/page',
        usePageApi: true,
        title: 'Cases Summary',
        subtitle: 'Legal and investigation cases',
        columns: [
          { key: 'caseNumber', label: 'Case #' },
          { key: 'caseTitle', label: 'Title' },
          { key: 'caseType', label: 'Type' },
          { key: 'status', label: 'Status' },
          { key: 'openedDate', label: 'Opened' }
        ],
        buildSummary: (rows, total) => [
          { label: 'Total', value: total },
          { label: 'Open', value: rows.filter((r) => String(r?.status ?? '').toUpperCase() === 'OPEN').length },
          { label: 'Closed', value: rows.filter((r) => String(r?.status ?? '').toUpperCase() === 'CLOSED').length }
        ]
      },
      parts: {
        endpoint: 'spare/page',
        usePageApi: true,
        title: 'Parts Summary',
        subtitle: 'Spare parts inventory overview',
        columns: [
          { key: 'partNumber', label: 'Part #' },
          { key: 'partName', label: 'Name' },
          { key: 'partQuantity', label: 'Qty' },
          { key: 'status', label: 'Status' }
        ],
        buildSummary: (rows, total) => [
          { label: 'Total', value: total },
          { label: 'In stock', value: rows.filter((r) => Number(r?.partQuantity ?? 0) > 0).length }
        ]
      },
      services: {
        endpoint: 'vendor-services/page',
        usePageApi: true,
        title: 'Services Summary',
        subtitle: 'Vendor services catalogue',
        columns: [
          { key: 'serviceId', label: 'Service ID' },
          { key: 'serviceName', label: 'Name' },
          { key: 'serviceType', label: 'Type' },
          { key: 'status', label: 'Status' }
        ],
        buildSummary: (rows, total) => [
          { label: 'Total', value: total },
          { label: 'Active', value: rows.filter((r) => String(r?.status ?? '').toUpperCase() === 'ACTIVE').length }
        ]
      },
      audit: {
        endpoint: 'assetAudits',
        usePageApi: false,
        title: 'Audit Summary',
        subtitle: 'Asset audit assignments',
        columns: [
          { key: 'auditId', label: 'Audit ID' },
          { key: 'auditName', label: 'Name' },
          { key: 'status', label: 'Status' },
          { key: 'startDate', label: 'Start' }
        ],
        buildSummary: (rows, total) => [
          { label: 'Total', value: total },
          { label: 'Active', value: rows.filter((r) => {
            const st = String(r?.status ?? r?.auditStatus ?? '').toLowerCase();
            return st === 'active' || st === 'open' || st === 'in_progress';
          }).length }
        ]
      },
      customer: {
        endpoint: 'customer/page',
        usePageApi: true,
        title: 'Customer Summary',
        subtitle: 'Registered customers overview',
        columns: [
          { key: 'customerId', label: 'Customer ID' },
          { key: 'cardCode', label: 'Code' },
          { key: 'cardName', label: 'Name' },
          { key: 'status', label: 'Status' }
        ],
        buildSummary: (rows, total) => [
          { label: 'Total', value: total },
          { label: 'Active', value: rows.filter((r) => String(r?.status ?? '').toUpperCase() === 'ACTIVE').length }
        ]
      }
    };
    return configs[moduleKey] ?? null;
  }

  displayModuleReportCell(row: any, columnKey: string): string {
    if (!row || !columnKey) return '—';
    if (columnKey === 'firstName') {
      const first = String(row?.firstName ?? '').trim();
      const last = String(row?.lastName ?? '').trim();
      const full = `${first} ${last}`.trim();
      return full || '—';
    }
    const raw = row[columnKey];
    if (raw == null || raw === '') return '—';
    if (columnKey.toLowerCase().includes('date') && String(raw).length >= 10) {
      return String(raw).slice(0, 10);
    }
    return String(raw);
  }

  trackModuleReportKey(_index: number, key: string): string {
    return key;
  }

  trackDashboardScreen(_index: number, screen: DashboardScreenWidget): string {
    return screen.screenId;
  }

  loadOperationsReportsIfNeeded(forceReload = false): void {
    if (!this.showIncidentReportSection && !this.showInspectionReportSection) {
      this.operationsReportsLoaded = true;
      this.operationsReportsLoading = false;
      this.operationsIncidents = [];
      this.operationsInspections = [];
      this.incidentReport = null;
      this.inspectionReport = null;
      return;
    }
    if (forceReload || !this.operationsReportsLoaded) {
      this.loadOperationsReports();
    }
  }

  loadQualityChecklistReportIfNeeded(forceReload = false): void {
    if (!this.showQualityChecklistReportSection) {
      this.qualityChecklistReportsLoaded = true;
      this.qualityChecklistReportsLoading = false;
      this.qualityReport = null;
      this.qualityDispositionChartData = [];
      this.qualityCheckPointChartData = [];
      return;
    }
    if (forceReload || !this.qualityChecklistReportsLoaded) {
      this.loadQualityChecklistReport();
    }
  }

  loadOperationsReports(): void {
    this.operationsReportsLoading = true;

    const incidentPromise = this.showIncidentReportSection
      ? this.fetchIncidentDashboard().then((data) => this.applyIncidentDashboardApi(data))
      : Promise.resolve().then(() => {
          this.operationsIncidents = [];
          this.incidentReport = null;
        });

    const inspectionPromise = this.showInspectionReportSection
      ? this.fetchInspectionDashboard().then((data) => this.applyInspectionDashboardApi(data))
      : Promise.resolve().then(() => {
          this.operationsInspections = [];
          this.inspectionReport = null;
        });

    Promise.all([incidentPromise, inspectionPromise])
      .catch(() => {
        this.operationsIncidents = [];
        this.operationsInspections = [];
        this.incidentReport = null;
        this.inspectionReport = null;
        this.notifier.notify('error', 'Failed to load incident and inspection reports');
      })
      .finally(() => {
        this.operationsReportsLoading = false;
        this.operationsReportsLoaded = true;
      });
  }

  loadQualityChecklistReport(): void {
    this.qualityChecklistReportsLoading = true;

    this.fetchQualitySummary()
      .then((data) => this.applyQualityReport(data))
      .catch(() => {
        this.qualityReport = null;
        this.qualityDispositionChartData = [];
        this.qualityCheckPointChartData = [];
        this.notifier.notify('error', 'Failed to load quality checklist report');
      })
      .finally(() => {
        this.qualityChecklistReportsLoading = false;
        this.qualityChecklistReportsLoaded = true;
      });
  }

  private fetchIncidentDashboard(): Promise<DashboardIncidentApiResponse> {
    return this.auth
      .queryService('dashboard/incident', {})
      .then((data: unknown) =>
        data && typeof data === 'object' ? (data as DashboardIncidentApiResponse) : {}
      );
  }

  private fetchInspectionDashboard(): Promise<DashboardInspectionApiResponse> {
    return this.auth
      .queryService('dashboard/inspection', {})
      .then((data: unknown) =>
        data && typeof data === 'object' ? (data as DashboardInspectionApiResponse) : {}
      );
  }

  private unwrapApiList<T>(data: unknown): T[] {
    if (Array.isArray(data)) return data as T[];
    if (data == null || typeof data !== 'object') return [];
    const wrapped = data as { data?: unknown; list?: unknown; content?: unknown };
    if (Array.isArray(wrapped.data)) return wrapped.data as T[];
    if (Array.isArray(wrapped.list)) return wrapped.list as T[];
    if (Array.isArray(wrapped.content)) return wrapped.content as T[];
    return [];
  }

  private applyIncidentDashboardApi(data: DashboardIncidentApiResponse): void {
    const recentIncidents = excludeDashboardDeletedRows(
      Array.isArray(data.recentIncidents) ? data.recentIncidents : []
    );
    this.operationsIncidents = recentIncidents;
    this.incidentReport = this.buildIncidentReportFromDashboardApi(data, recentIncidents);
    this.incidentStatusChartData = this.mapReportSlicesToChartData(this.incidentReport?.byStatus);
    this.incidentPriorityChartData = this.mapReportSlicesToChartData(this.incidentReport?.byPriority);
    this.incidentScheduleTypeChartData = this.mapReportSlicesToChartData(this.incidentReport?.byScheduleType);
    setTimeout(() => this.updateOperationsReportChartRefs(), 0);
  }

  private applyInspectionDashboardApi(data: DashboardInspectionApiResponse): void {
    const recentInspections = excludeDashboardDeletedRows(
      Array.isArray(data.recentData) ? data.recentData : []
    );
    this.operationsInspections = recentInspections;
    this.inspectionReport = this.buildInspectionReportFromDashboardApi(data, recentInspections);
    this.inspectionStatusChartData = this.mapReportSlicesToChartData(this.inspectionReport?.byStatus);
    this.inspectionLinkageChartData = this.mapReportSlicesToChartData(this.inspectionReport?.incidentLinkage);
    this.inspectionScheduleTypeChartData = this.mapReportSlicesToChartData(this.inspectionReport?.byScheduleType);
    setTimeout(() => this.updateOperationsReportChartRefs(), 0);
  }

  private fetchQualitySummary(): Promise<DashboardQcSummaryResponse> {
    return this.auth.queryService('quality-checking-response/qc-summary', {})
      .then((data: unknown) => (data && typeof data === 'object' ? data as DashboardQcSummaryResponse : {}));
  }

  private applyQualityReport(data: DashboardQcSummaryResponse): void {
    this.qualityReport = this.buildQualityReportFromApi(data);
    this.qualityDispositionChartData = this.mapReportSlicesToChartData(this.qualityReport?.byDisposition);
    this.qualityCheckPointChartData = this.mapReportSlicesToChartData(this.qualityReport?.byCheckPoint);
    setTimeout(() => this.updateOperationsReportChartRefs(), 0);
  }

  private buildQualityReportFromApi(data: DashboardQcSummaryResponse): DashboardQualityReport {
    const itemSummary = Array.isArray(data.itemSummary) ? data.itemSummary : [];
    const itemCheckPoint = Array.isArray(data.itemCheckPoint) ? data.itemCheckPoint : [];
    const totalAccepted = Number(data.totalAcceptedQty ?? 0);
    const totalRejected = Number(data.totalRejectedQty ?? 0);
    const totalQuarantine = Number(data.totalQuarantineQty ?? 0);
    const passCount = itemCheckPoint.reduce((sum, row) => sum + Number(row.passCount ?? 0), 0);
    const failCount = itemCheckPoint.reduce((sum, row) => sum + Number(row.failCount ?? 0), 0);
    const byDisposition = this.slicesFromCounts(
      { ACCEPTED: totalAccepted, REJECTED: totalRejected, QUARANTINE: totalQuarantine },
      ['#40916c', '#e76f51', '#e9c46a']
    );
    const byCheckPoint = this.slicesFromCounts(
      { PASS: passCount, FAIL: failCount },
      ['#40916c', '#e76f51']
    );
    return {
      title: 'Quality Checklist Summary',
      subtitle: 'Accepted, rejected and quarantine quantities from quality checks',
      period: 'All quality checklist records',
      generatedOn: new Date().toISOString().slice(0, 10),
      summary: {
        totalAcceptedQty: totalAccepted,
        totalRejectedQty: totalRejected,
        totalQuarantineQty: totalQuarantine,
        totalQty: totalAccepted + totalRejected + totalQuarantine,
        productCount: itemSummary.length,
        checkpointProductCount: itemCheckPoint.length,
        passCount,
        failCount
      },
      byDisposition,
      byCheckPoint,
      itemSummaryRows: itemSummary.slice(0, DASHBOARD_QUALITY_REPORT_ROW_LIMIT),
      checkPointRows: itemCheckPoint.slice(0, DASHBOARD_QUALITY_REPORT_ROW_LIMIT)
    };
  }

  private buildIncidentReportFromDashboardApi(
    data: DashboardIncidentApiResponse,
    recentIncidents: DashboardApiIncident[]
  ): DashboardIncidentReport {
    const typeSummary = data.typeSummary ?? {};
    const scheduledTypeCount = Number(typeSummary.scheduled ?? 0);
    const nonScheduledTypeCount = Number(typeSummary.nonScheduled ?? 0);

    const statusCounts: Record<string, number> = {};
    Object.entries(data.statusSummary ?? {}).forEach(([key, value]) => {
      const normalized = this.normalizeIncidentStatusKey(key);
      if (!normalized || isDashboardDeletedChartBucket(normalized)) return;
      statusCounts[normalized] = Number(value ?? 0);
    });

    const priorityCounts = this.countByKey(recentIncidents, (r) => this.normalizePriorityKey(r.priority));
    const totalFromStatus = Object.values(statusCounts).reduce((sum, count) => sum + count, 0);
    const totalCount = totalFromStatus > 0 ? totalFromStatus : scheduledTypeCount + nonScheduledTypeCount;

    const reportData = Array.isArray(data.reportData) ? data.reportData : [];
    const period = reportData.length > 0
      ? reportData.map((row) => `${row.period ?? '—'}: ${Number(row.count ?? 0)}`).join(' · ')
      : 'Incident dashboard';

    const rows = [...recentIncidents].sort((a, b) =>
      String(b.createdOn ?? '').localeCompare(String(a.createdOn ?? ''))
    );

    return {
      title: 'Incident Summary',
      subtitle: 'Open tickets and maintenance requests',
      period,
      generatedOn: new Date().toISOString().slice(0, 10),
      summary: {
        totalCount,
        newCount: statusCounts['NEW'] ?? 0,
        inProgressCount: statusCounts['IN_PROGRESS'] ?? 0,
        onHoldCount: (statusCounts['ONHOLD'] ?? 0) + (statusCounts['ON_HOLD'] ?? 0),
        closedCount: (statusCounts['CLOSED'] ?? 0) + (statusCounts['CLOSE'] ?? 0),
        cancelledCount: statusCounts['CANCELLED'] ?? 0,
        manualSourceCount: 0,
        inspectionSourceCount: 0,
        scheduledTypeCount,
        nonScheduledTypeCount
      },
      byStatus: this.slicesFromCounts(statusCounts, this.operationsReportColors.status),
      byPriority: this.slicesFromCounts(priorityCounts, this.operationsReportColors.priority),
      bySource: [],
      byScheduleType: [
        { name: 'Scheduled', count: scheduledTypeCount, color: this.operationsReportColors.schedule[0] },
        { name: 'Non-scheduled', count: nonScheduledTypeCount, color: this.operationsReportColors.schedule[1] }
      ].filter((slice) => slice.count > 0),
      rows: rows.slice(0, DASHBOARD_OPERATIONS_RECENT_ROW_LIMIT)
    };
  }

  private buildInspectionReportFromDashboardApi(
    data: DashboardInspectionApiResponse,
    recentInspections: DashboardApiInspection[]
  ): DashboardInspectionReport {
    const typeSummary = data.typeSummary ?? {};
    const scheduledCount = Number(typeSummary.scheduled ?? 0);
    const nonScheduledCount = Number(typeSummary.nonScheduled ?? 0);
    const completionSummary = data.completionSummary ?? {};

    const statusCounts: Record<string, number> = {};
    Object.entries(data.statusSummary ?? {}).forEach(([key, value]) => {
      const normalized = this.normalizeInspectionStatusKey(key);
      if (!normalized || isDashboardDeletedChartBucket(normalized)) return;
      statusCounts[normalized] = Number(value ?? 0);
    });

    const totalFromStatus = Object.values(statusCounts).reduce((sum, count) => sum + count, 0);
    const totalCount = Number(completionSummary.totalInRange ?? 0) > 0
      ? Number(completionSummary.totalInRange)
      : totalFromStatus > 0
        ? totalFromStatus
        : scheduledCount + nonScheduledCount;
    const completedCount = Number(completionSummary.completed ?? statusCounts['COMPLETED'] ?? 0);

    const reportData = Array.isArray(data.reportData) ? data.reportData : [];
    const period = reportData.length > 0
      ? reportData.map((row) => `${row.period ?? '—'}: ${Number(row.count ?? 0)}`).join(' · ')
      : 'Inspection dashboard';

    const rows = [...recentInspections].sort((a, b) => {
      const dateA = String(a.completedDate ?? a.scheduledDate ?? a.createdOn ?? '');
      const dateB = String(b.completedDate ?? b.scheduledDate ?? b.createdOn ?? '');
      return dateB.localeCompare(dateA);
    });

    const linkedToIncidentCount = rows.filter((r) => !!String(r.incidentId ?? '').trim()).length;

    return {
      title: 'Inspection Summary',
      subtitle: 'Checklists linked to incidents and assets',
      period,
      generatedOn: new Date().toISOString().slice(0, 10),
      summary: {
        totalCount,
        scheduledCount,
        nonScheduledCount,
        inProgressCount: statusCounts['IN_PROGRESS'] ?? 0,
        submittedCount: statusCounts['SUBMITTED'] ?? 0,
        completedCount,
        overdueCount: statusCounts['OVERDUE'] ?? 0,
        cancelledCount: statusCounts['CANCELLED'] ?? 0,
        linkedToIncidentCount,
        withTicketCreatedCount: rows.filter((r) => this.isIncidentPresentFlag(r.isIncidentPresent)).length
      },
      byStatus: this.slicesFromCounts(statusCounts, this.operationsReportColors.status),
      incidentLinkage: [],
      byScheduleType: [
        { name: 'Scheduled', count: scheduledCount, color: this.operationsReportColors.schedule[0] },
        { name: 'Non-scheduled', count: nonScheduledCount, color: this.operationsReportColors.schedule[1] }
      ].filter((slice) => slice.count > 0),
      rows: rows.slice(0, DASHBOARD_OPERATIONS_RECENT_ROW_LIMIT)
    };
  }

  private countByKey<T>(rows: T[], getKey: (row: T) => string): Record<string, number> {
    const out: Record<string, number> = {};
    rows.forEach((row) => {
      const key = getKey(row);
      if (!key) return;
      out[key] = (out[key] ?? 0) + 1;
    });
    return out;
  }

  private slicesFromCounts(counts: Record<string, number>, colors: string[]): DashboardReportSlice[] {
    return Object.entries(counts)
      .filter(([name, count]) => count > 0 && !isDashboardDeletedChartBucket(name))
      .map(([name, count], index) => ({
        name: this.formatReportBucketLabel(name),
        count,
        color: colors[index % colors.length]
      }));
  }

  private normalizeIncidentStatusKey(status: string | null | undefined): string {
    return String(status ?? '')
      .trim()
      .toUpperCase()
      .replace(/\s+/g, '_');
  }

  private normalizeInspectionStatusKey(status: string | null | undefined): string {
    const raw = String(status ?? '').trim().toUpperCase().replace(/\s+/g, '').replace(/-/g, '');
    if (raw === 'INPROGRESS') return 'IN_PROGRESS';
    if (raw === 'CANCELED') return 'CANCELLED';
    return raw;
  }

  private normalizePriorityKey(priority: string | null | undefined): string {
    return String(priority ?? 'medium').trim().toLowerCase() || 'medium';
  }

  formatReportBucketLabel(bucket: string): string {
    const map: Record<string, string> = {
      NOT_SET: 'Not set',
      FROM_INCIDENT: 'From incident',
      STANDALONE: 'Standalone / audit',
      IN_PROGRESS: 'In progress',
      ON_HOLD: 'On hold',
      ONHOLD: 'On hold',
      SCHEDULED: 'Preventive',
      NON_SCHEDULED: 'Breakdown',
      ACCEPTED: 'Accepted',
      REJECTED: 'Rejected',
      QUARANTINE: 'Quarantine',
      PASS: 'Pass',
      FAIL: 'Fail'
    };
    const key = String(bucket ?? '').trim();
    if (map[key]) return map[key];
    return this.formatReportLabel(key);
  }

  displayIncidentAsset(row: DashboardApiIncident): string {
    const name = String(row?.assetName ?? '').trim();
    if (name && name !== 'null') return name;
    return String(row?.assetId ?? '—');
  }

  displayIncidentAssignee(row: DashboardApiIncident): string {
    const name = String(row?.assignedName ?? '').trim();
    if (name && name !== 'null') return name;
    const id = String(row?.assignTo ?? '').trim();
    return id || '—';
  }

  findInspectionForIncident(
    incident: DashboardApiIncident,
    inspections: DashboardApiInspection[] = this.operationsInspections
  ): DashboardApiInspection | null {
    const incidentId = String(incident?.incidentId ?? '').trim();
    if (!incidentId) return null;
    const nestedId = String(incident?.inspectionData?.inspectionId ?? '').trim();
    if (nestedId) {
      const byNested = inspections.find((i) => String(i.inspectionId ?? '').trim() === nestedId);
      if (byNested) return byNested;
    }
    return inspections.find((i) => String(i.incidentId ?? '').trim() === incidentId) ?? null;
  }

  displayIncidentInspectionCell(incident: DashboardApiIncident): string {
    const linked = this.findInspectionForIncident(incident);
    if (!linked?.inspectionId) {
      const status = incident?.inspectionStatus ?? incident?.inspectionData?.status;
      return status ? `— (${this.formatReportLabel(status)})` : '—';
    }
    const status = linked.status ?? incident?.inspectionStatus ?? incident?.inspectionData?.status;
    return status
      ? `${linked.inspectionId} (${this.formatReportLabel(status)})`
      : String(linked.inspectionId);
  }

  displayInspectionFormNames(row: DashboardApiInspection): string {
    const formData = Array.isArray(row?.formData) ? row.formData : [];
    const names = formData
      .map((f) => String(f?.name ?? '').trim())
      .filter((n) => n && n !== 'undefined' && n !== 'null');
    if (names.length) return names.join(', ');
    const legacy = String(row?.formName ?? '').trim();
    if (legacy && legacy !== 'undefined' && legacy !== 'null') return legacy;
    const ids = Array.isArray(row?.formIds) ? row.formIds : [];
    if (ids.length) return ids.join(', ');
    return '—';
  }

  displayInspectionServices(row: DashboardApiInspection): string {
    const raw = row?.serviceTypeId;
    if (raw == null || String(raw).trim() === '') return '—';
    return String(raw).trim();
  }

  displayInspectionSpares(row: DashboardApiInspection): string {
    const ids = Array.isArray(row?.spareId) ? row.spareId : [];
    if (ids.length) return ids.join(', ');
    return '—';
  }

  formatReportDate(value: string | null | undefined): string {
    if (!value) return '—';
    const raw = String(value).trim();
    return raw.length >= 10 ? raw.slice(0, 10) : raw;
  }

  private isIncidentPresentFlag(value: unknown): boolean {
    if (value === true || value === 1) return true;
    if (typeof value === 'string') {
      const t = value.trim().toLowerCase();
      return t === 'true' || t === '1' || t === 'yes';
    }
    return false;
  }

  private mapReportSlicesToChartData(slices: DashboardReportSlice[] | undefined): chartData[] {
    if (!Array.isArray(slices)) return [];
    return slices
      .filter((s) => s && s.count > 0 && !isDashboardDeletedChartBucket(s.name))
      .map((s) => ({
        name: this.formatReportLabel(s.name),
        y: s.count,
        color: s.color
      }));
  }

  formatReportLabel(value: string | null | undefined): string {
    if (!value) return '—';
    return String(value).replace(/_/g, ' ');
  }

  formatReportPriority(value: string | null | undefined): string {
    const key = String(value ?? '').trim().toLowerCase();
    const map: Record<string, string> = {
      low: 'Low',
      medium: 'Medium',
      high: 'High',
      critical: 'Critical'
    };
    return map[key] ?? this.formatReportLabel(value);
  }

  getIncidentStatusBadgeClass(status: string | null | undefined): string {
    const s = String(status ?? '').trim().toLowerCase().replace(/\s+/g, '_');
    if (s === 'closed') return 'dashboard-report-badge dashboard-report-badge--success';
    if (s === 'cancelled') return 'dashboard-report-badge dashboard-report-badge--muted';
    if (s === 'onhold' || s === 'on_hold') return 'dashboard-report-badge dashboard-report-badge--warning';
    if (s === 'in_progress') return 'dashboard-report-badge dashboard-report-badge--primary';
    return 'dashboard-report-badge dashboard-report-badge--info';
  }

  getInspectionStatusBadgeClass(status: string | null | undefined): string {
    const s = String(status ?? '').trim().toUpperCase();
    if (s === 'COMPLETED') return 'dashboard-report-badge dashboard-report-badge--success';
    if (s === 'CANCELLED') return 'dashboard-report-badge dashboard-report-badge--muted';
    if (s === 'OVERDUE') return 'dashboard-report-badge dashboard-report-badge--danger';
    if (s === 'SUBMITTED') return 'dashboard-report-badge dashboard-report-badge--warning';
    if (s === 'IN_PROGRESS') return 'dashboard-report-badge dashboard-report-badge--primary';
    return 'dashboard-report-badge dashboard-report-badge--info';
  }

  navigateToIncidentList(): void {
    const langSeg = this.langRoute || this.lang.getLanguage() || 'en';
    this.router.navigate(['/', langSeg, 'home', 'incident']);
  }

  navigateToInspectionList(): void {
    const langSeg = this.langRoute || this.lang.getLanguage() || 'en';
    this.router.navigate(['/', langSeg, 'home', 'inspections']);
  }

  navigateToQualityInspection(): void {
    const langSeg = this.langRoute || this.lang.getLanguage() || 'en';
    this.router.navigate(['/', langSeg, 'home', 'quality-inspection']);
  }

  openIncidentDetails(row: DashboardApiIncident): void {
    const langSeg = this.langRoute || this.lang.getLanguage() || 'en';
    const queryParams: Record<string, string> = {
      incidentId: String(row.incidentId ?? ''),
      assetId: String(row.assetId ?? '')
    };
    const linked = this.findInspectionForIncident(row);
    if (linked?.inspectionId) {
      queryParams['inspectionId'] = String(linked.inspectionId);
    }
    this.router.navigate(['/', langSeg, 'home', 'incident-details'], { queryParams });
  }

  openInspectionDetail(row: DashboardApiInspection): void {
    const langSeg = this.langRoute || this.lang.getLanguage() || 'en';
    const queryParams: Record<string, string> = {};
    if (row.incidentId) {
      queryParams['incidentId'] = row.incidentId;
    }
    this.router.navigate(['/', langSeg, 'home', 'inspection', row.inspectionId], { queryParams });
  }

  private updateOperationsReportChartRefs(): void {
    if (this.incidentStatusChartRef?.series?.[0]) {
      this.incidentStatusChartRef.series[0].update({ data: this.incidentStatusChartData });
    }
    if (this.incidentPriorityChartRef?.series?.[0]) {
      this.incidentPriorityChartRef.series[0].update({ data: this.incidentPriorityChartData });
    }
    if (this.incidentScheduleTypeChartRef?.series?.[0]) {
      this.incidentScheduleTypeChartRef.series[0].update({ data: this.incidentScheduleTypeChartData });
    }
    if (this.inspectionStatusChartRef?.series?.[0]) {
      this.inspectionStatusChartRef.series[0].update({ data: this.inspectionStatusChartData });
    }
    if (this.inspectionLinkageChartRef?.series?.[0]) {
      this.inspectionLinkageChartRef.series[0].update({ data: this.inspectionLinkageChartData });
    }
    if (this.inspectionScheduleTypeChartRef?.series?.[0]) {
      this.inspectionScheduleTypeChartRef.series[0].update({ data: this.inspectionScheduleTypeChartData });
    }
    if (this.qualityDispositionChartRef?.series?.[0]) {
      this.qualityDispositionChartRef.series[0].update({ data: this.qualityDispositionChartData });
    }
    if (this.qualityCheckPointChartRef?.series?.[0]) {
      this.qualityCheckPointChartRef.series[0].update({ data: this.qualityCheckPointChartData });
    }
  }

  private buildOperationsPieOptions(title: string, data: chartData[], compact = true): Highcharts.Options {
    return {
      chart: { type: 'pie', plotShadow: false, height: compact ? 220 : 260 },
      credits: { enabled: false },
      title: { text: title, align: 'left', style: { fontSize: compact ? '12px' : '13px', fontWeight: '600' } },
      tooltip: { pointFormat: '<b>{point.y}</b> ({point.percentage:.1f}%)' },
      plotOptions: {
        pie: {
          allowPointSelect: true,
          cursor: 'pointer',
          dataLabels: { enabled: false },
          showInLegend: true,
          size: compact ? '78%' : '82%',
          center: ['50%', '48%']
        }
      },
      series: [{ name: title, type: 'pie', data } as Highcharts.SeriesOptionsType]
    };
  }

  private buildCompliancePieOptions(title: string, data: chartData[], seriesName: string): Highcharts.Options {
    return {
      chart: { type: 'pie', plotShadow: false, height: 220, spacing: [10, 10, 10, 10] },
      credits: { enabled: false },
      title: { text: title, align: 'left', margin: 6, style: { fontSize: '12px', fontWeight: '600' } },
      tooltip: { pointFormat: '<b>{point.y}</b> ({point.percentage:.1f}%)' },
      legend: {
        enabled: true,
        align: 'center',
        verticalAlign: 'bottom',
        layout: 'horizontal',
        itemStyle: { fontSize: '11px', fontWeight: 'normal' },
        itemMarginTop: 4,
        margin: 4
      },
      plotOptions: {
        pie: {
          allowPointSelect: true,
          cursor: 'pointer',
          dataLabels: { enabled: false },
          showInLegend: true,
          size: '72%',
          center: ['50%', '45%']
        }
      },
      series: [{ name: seriesName, type: 'pie', data: [...data] } as Highcharts.SeriesOptionsType]
    };
  }

  defaultData =
  {
    assetState : null,
    assetType:null,
    categoryId:null,
    locationId:null,
    roomId:null,
    siteId:null
  }


  get siteIdArr()  {
    return (this.filterForm.get('siteId') as FormArray);
  }
  get locationIdArr()  {
    return (this.filterForm.get('locationId') as FormArray);
  }
  get roomIdArr()  {
    return (this.filterForm.get('roomId') as FormArray);
  }
  get categoryIdArr()  {
    return (this.filterForm.get('categoryId') as FormArray);
  }
  get assetTypeArr()  {
    return (this.filterForm.get('assetType') as FormArray);
  }
  get assetStateArr()  {
    return (this.filterForm.get('assetState') as FormArray);
  }

  pushFields(data: any, content: 'siteIdArr' | 'locationIdArr' | 'roomIdArr' | 'categoryIdArr' | 'assetTypeArr' | 'assetStateArr') {
      if(data){
        data.forEach((element:any) => {
          if (rowHasDashboardDeletedStatus(element)) return;

            this[content].push(
            this.formBuilder.group({
              id : [this.getId(content, element)] ,
              name : [this.getName(content , element)],
              checked :[false]
            })
          );

        });
      }

   }

  getId(val: 'siteIdArr' | 'locationIdArr' | 'roomIdArr' | 'categoryIdArr' | 'assetTypeArr' | 'assetStateArr', data: any) {

    if(val === "siteIdArr"){
      return data.siteId
    }
    else if(val === "locationIdArr"){
      return data.buildingId
    }
    else if(val === "roomIdArr"){
      return data.roomId
    }
    else if(val === "categoryIdArr"){
      return data.categoryId
    }
    if(val === "assetTypeArr"){
      return data.id
    }
    if(val === "assetStateArr"){
      return data.assetStateId
    }

   }

  getName(val: 'siteIdArr' | 'locationIdArr' | 'roomIdArr' | 'categoryIdArr' | 'assetTypeArr' | 'assetStateArr', data: any) {

    if(val === "siteIdArr"){
      return data.siteName
    }
    else if(val === "locationIdArr"){
      return data.buildingName
    }
    else if(val === "roomIdArr"){
      return data.roomName
    }
    else if(val === "categoryIdArr"){
      return data.description
    }
    if(val === "assetTypeArr"){
      return data.assetType
    }
    if(val === "assetStateArr"){
      return data.assetState
    }

   }


  filters(data: Record<keyof FILTER, Array<any> | string | any> = this.defaultData): void {
    const requestSeq = ++this.dashboardDataRequestSeq;
    this.loadDashboardFilters(data, requestSeq);
  }

  private loadDashboardFilters(
    data: Record<keyof FILTER, Array<any> | string | any>,
    requestSeq: number
  ): void {
    this.dashboardLoading = true;
    this.auth.createService('getSummaryByfilters', data).then((response: any) => {
      if (requestSeq !== this.dashboardDataRequestSeq) return;
      if (!response) return;

      try {
        const summary = this.unwrapSummaryResponse(response);
        const {
          filterCard,
          assetStateSummary,
          vendorSummary,
          assetDepartmentSummary,
          assetManufacturerSummary,
          assetcategorySummary,
          assetCategorySummary,
          assetExecutiveSummary
        } = summary;

        const categorySummary = assetcategorySummary ?? assetCategorySummary;
        if (categorySummary) {
          this.adminAssetType = this.updateFromPartial(this.adminAssetType, categorySummary);
        }

        const totalAsset = Number(assetExecutiveSummary?.totalAsset);
        this.executiveTotalAsset = Number.isFinite(totalAsset) ? totalAsset : 0;

        if (Array.isArray(filterCard)) {
          this.filterArray = filterCard;
          this.filterArray.sort((a, b) => +a.id - +b.id);
        }

        this.updateAssetSummaryStateCharts(assetStateSummary);
        this.updateVendorCharts(vendorSummary);
        this.updateDepartmentCharts(assetDepartmentSummary);
        this.updateManufacturerCharts(assetManufacturerSummary);
        this.dashboardDataLoaded = true;
      } catch (err) {
        console.error('Failed to apply dashboard summary', err);
      }
    }).catch((err) => {
      if (requestSeq !== this.dashboardDataRequestSeq) return;
      console.error('getSummaryByfilters request failed', err);
      this.notifier.notify('error', 'Failed to load dashboard summary');
    }).finally(() => {
      if (requestSeq === this.dashboardDataRequestSeq) {
        this.dashboardLoading = false;
      }
    });
  }

  /** API may return fields at top level or nested under data/result. */
  private unwrapSummaryResponse(data: any): DashboardSummaryByFiltersResponse {
    if (!data || typeof data !== 'object') return {};
    if (
      data.filterCard != null ||
      data.assetStateSummary != null ||
      data.vendorSummary != null ||
      data.assetDepartmentSummary != null ||
      data.assetManufacturerSummary != null ||
      data.assetExecutiveSummary != null
    ) {
      return data as DashboardSummaryByFiltersResponse;
    }
    const inner = data.data ?? data.result ?? data.response;
    return inner && typeof inner === 'object'
      ? (inner as DashboardSummaryByFiltersResponse)
      : (data as DashboardSummaryByFiltersResponse);
  }

  /** Refetch dashboard data (same as initial load — default filters, full reload). */
  refreshDashboard(): void {
    this.reloadDashboardData();
  }

  /** Clear all filter checkboxes and refetch with no filters. */
  clearFilters(): void {
    if (!this.filterForm) return;
    this.resetDashboardFilterSelection();
    this.filters(this.defaultData);
  }

  trackFilter(index: number, item: any){
       return item.id;
  }

  getClass(val : string){
    return val.trim().length > 10 ? 'col-xl-7' : 'col-xl-5';
  }

  getStyle(d : any){
    return d.footer === undefined && '1.5rem 0';
  }

  onChangeFilter(element : any , item : string){
    this.filterArray.sort((a,b) => +a.id - +b.id);
    // this.filterArray.forEach(ele=>{

    //   if(ele.label === item){
    //       ele.show = element.checked
    //   }

    // });

  }


  assetLocationDetails !: any;
  queryAssetDetails() {
    this.auth.openSpinner();
    this.auth.queryService("getAssetLocationDetails", {}).then((data: any) => {
      this.assetLocationDetails = data;
      const {sites , rooms , category , buildings , assetTypes , assetStates} = this.assetLocationDetails;

       this.pushFields(sites , "siteIdArr");
       this.pushFields(rooms , "roomIdArr");
       this.pushFields(category , "categoryIdArr");
       this.pushFields(buildings, "locationIdArr");
       this.pushFields(assetTypes, "assetTypeArr");
       this.pushFields(assetStates, "assetStateArr");

       console.log(this.filterForm);



      this.auth.closeSpinner();
    }).catch((err) => {
      this.auth.closeSpinner();
      console.log(err);
    });

  }


  getAssetValue(val : string) : any {
    switch (val) {
      case "Buildings":
          return this.adminAssetType.Buildings
      break;
      case "Building Improvement":
          return this.adminAssetType.BuildingImprovement
      break;
      case "Supplies":
          return this.adminAssetType.supplies
      break;
      case "Machinery":
          return this.adminAssetType.machinery
      break;
      case "Vehicles":
          return this.adminAssetType.Vehicles
      break;
      case "Tools":
          return this.adminAssetType.tools
      break;
      case "Computer Equipment":
          return this.adminAssetType.ComputerEquipment
      break;
      default:
        break;
    }
  }

  siteId : Array<string> = []
  buildingId : Array<string> = []
  roomId : Array<string> = []
  categoryId : Array<string> = []
  assetTypeId : Array<string> = []
  assetState : Array<string> = []
  onChange( content : string ){

      if(content === "siteId" || content === "locationId"){
        const data = content === "siteId" ? this.siteIdArr.controls : this.locationIdArr.controls;
        let formData =  data.filter(x=> x.get('checked')?.value === true).map(c=> c.get('id')?.value);
        this.getByLocationType(content , formData);
      }

      const formvalue = this.convertValue();
      if(formvalue){
        this.filters(formvalue);
      }
  }

  isFilterArr(data : keyof AdminDashboardComponent) {
    return data === "siteId" || data === "buildingId" || data === "roomId" || data === "categoryId"
    || data === "assetTypeId" || data === "assetState"
  }

  convertValue() {
    return {
      assetState : this.getFields('assetStateArr'),
      assetType:this.getFields('assetTypeArr'),
      categoryId:this.getFields('categoryIdArr'),
      locationId:this.getFields('locationIdArr'),
      roomId:this.getFields('roomIdArr'),
      siteId:this.getFields('siteIdArr')
    }
  }

  getFields(key : keyof AdminDashboardComponent) {
      const d = this[key].controls.filter((x:any)=> x.get('checked')?.value === true).map((c:any)=> c.get('id')?.value).join(",");
      return d === "" ? null : d;
    }


   getBasedOnContent(st :string) : string{
    return st === "site" ? 'locationId' :
    st === "building" ? 'roomId' : "";
   }


  getControl(key : string){
    return this.filterForm.get(key);
  }

  getControlValue(key : string){
    return this.filterForm.get(key)?.value;
  }


  getByLocationType(content ?: string , ids ?: Array<string>){
    this.auth.openSpinner();
    this.auth.createService(`getByLocationType/${content}` , ids).then((data:any)=>{

        if(content === "siteId"){
          this.locationIdArr.clear();
          this.pushFields(data.buildings , "locationIdArr")
        }
        else if(content === "locationId"){
          this.roomIdArr.clear();
          this.pushFields(data.rooms , "roomIdArr");
        }

        this.auth.closeSpinner();
    }).catch((err) => {
      this.auth.closeSpinner();
      console.log(err);
    });

  }

  getBuildingBySite() : Array<any> {
      const siteId = this.filterForm.get('site')?.value;
      if(siteId){
        return [...this.assetLocationDetails.buildings].filter(_b=>_b.siteId === siteId);
      }
      return this.assetLocationDetails && this.assetLocationDetails.buildings;
  }

  public queryAdminDashboard(): void {

    this.auth.openSpinner();
    this.auth.queryService("assetsummary", {}).then((data: any) => {
      this.adminDashboard = data;
      // this.adminAssetType = this.updateFromPartial(this.adminAssetType,data.assetcategorySummary);
      this.updateAssetSummaryStateCharts(data.assetStateSummary);
      this.updateVendorCharts(data.vendorSummary);
      this.updateDepartmentCharts(data.assetDepartmentSummary);
      this.updateManufacturerCharts(data.assetManufacturerSummary);
      this.auth.closeSpinner();
    }).catch((err) => {
      this.auth.closeSpinner();
      console.log(err);
    });

  }

  updateFromPartial<T>(obj: T, updates: Partial<T>):T{
    return {...obj, ...updates};
  }

  removeDuplicates(myArray: any, Prop: any) {
    return myArray.filter((obj: any, pos: any, arr: any) => {
      return arr.map((mapObj: { [x: string]: any; }) => mapObj[Prop]).indexOf(obj[Prop]) === pos;
    });
  }

  updateAssetSummaryStateCharts(data: AssetStateSummary | Record<string, number> | null | undefined): void {
    const colors = ['#72c052', '#081c15', '#b7e4c7', '#95d5b2', '#a3b18a', '#dad7cd', '#588157'];
    this.AssetStateDatabase = [];
    if (data && typeof data === 'object') {
      let index = 0;
      for (const [name, raw] of Object.entries(data)) {
        if (isDashboardDeletedChartBucket(name)) continue;
        const y = Number(raw);
        if (!Number.isFinite(y) || y <= 0) continue;
        this.AssetStateDatabase.push({
          name,
          y,
          color: colors[index % colors.length]
        });
        index++;
      }
    }
    this.syncAssetStateChartData();
  }

  private syncAssetStateChartData(): void {
    const chartData = [...this.AssetStateDatabase];
    if (this.assetStateChartRef?.series?.[0]) {
      this.assetStateChartRef.series[0].setData(chartData, true, undefined, false);
      setTimeout(() => this.assetStateChartRef?.reflow?.(), 0);
    }
    const series = this.assetStateMonthChartsData.series;
    const firstSeries = Array.isArray(series) ? series[0] : undefined;
    if (firstSeries && typeof firstSeries === 'object') {
      (firstSeries as Highcharts.SeriesColumnOptions).data = chartData;
    }
  }

  updateVendorCharts(data: any): void {
    const colors = ['#344e41', '#3a5a40', '#588157', '#a3b18a', '#dad7cd'];
    let index = 0;
    this.VendorDatabase = [];

    if (data && typeof data === 'object') {
      for (const value of Object.entries(data)) {
        if (isDashboardDeletedChartBucket(value[0])) continue;
        this.VendorDatabase.push({
          name: value[0],
          y: value[1],
          color: colors[index % colors.length]
        });
        index++;
      }
    }
    this.syncVendorChartData();
  }

  updateManufacturerCharts(data: any): void {
    const colors = ['#081c15', '#b7e4c7', '#95d5b2', '#a3b18a', '#dad7cd'];
    let index = 0;
    this.ManufacturerDatabase = [];
    if (data && typeof data === 'object') {
      for (const value of Object.entries(data)) {
        if (isDashboardDeletedChartBucket(value[0])) continue;
        this.ManufacturerDatabase.push({
          name: value[0],
          y: value[1],
          color: colors[index % colors.length]
        });
        index++;
      }
    }
    this.syncManufacturerChartData();
  }

  updateDepartmentCharts(data: any): void {
    const colors = ['#A4BE7B', '#9DC08B', '#609966', '#40513B', '#72c052'];
    let index = 0;
    this.DepartmentDatabase = [];
    if (data && typeof data === 'object') {
      for (const value of Object.entries(data)) {
        if (isDashboardDeletedChartBucket(value[0])) continue;
        this.DepartmentDatabase.push({
          name: value[0],
          y: value[1],
          color: colors[index % colors.length]
        });
        index++;
      }
    }
    this.syncDepartmentChartData();
  }

  private syncVendorChartData(): void {
    if (!this.vendorChartRef?.series?.[0]) return;
    this.vendorChartRef.series[0].setData([...this.VendorDatabase], true, undefined, false);
    setTimeout(() => this.vendorChartRef?.reflow?.(), 0);
  }

  private syncDepartmentChartData(): void {
    if (!this.departmentChartRef?.series?.[0]) return;
    this.departmentChartRef.series[0].setData([...this.DepartmentDatabase], true, undefined, false);
    setTimeout(() => this.departmentChartRef?.reflow?.(), 0);
  }

  private syncManufacturerChartData(): void {
    if (!this.manufacturerChartRef?.series?.[0]) return;
    this.manufacturerChartRef.series[0].setData([...this.ManufacturerDatabase], true, undefined, false);
    setTimeout(() => this.manufacturerChartRef?.reflow?.(), 0);
  }




  manufacturerPieCharts = Highcharts;
  manufacturerPieChartsData: any = {


    tooltip: {
      // pointFormat: '{series.name}: <b>{point.percentage:.1f}%</b>'
    },
    accessibility: {
      point: {
        valueSuffix: ''
      }
    },
    plotOptions: {
      pie: {
        allowPointSelect: true,
        cursor: 'pointer',
        dataLabels: {
          enabled: false,
          format: '<b>{point.name}</b>: {point.percentage:.1f} %'
        },
        showInLegend: false
      }
    },
    series:[{
      name: 'Manufacturer',
      colorByPoint: true,
      data : this.ManufacturerDatabase
    }],
    chart: {
      plotBackgroundColor: null,
      plotBorderWidth: null,
      plotShadow: false,
      type: 'pie',
    }, credits: {
      enabled: false
    },
    title: {
      text: 'Summary By Manufacturer',
      align: 'left'
    },
  };

  //--------------------------------------

  vendorPieCharts = Highcharts;
  vendorPieChartsData: any = {


    tooltip: {
      // pointFormat: '{series.name}: <b>{point.percentage:.1f}%</b>'
    },
    accessibility: {
      point: {
        valueSuffix: ''
      }
    },
    plotOptions: {
      pie: {
        allowPointSelect: true,
        cursor: 'pointer',
        dataLabels: {
          enabled: false,
          format: '<b>{point.name}</b>: {point.percentage:.1f} %'
        },
        showInLegend: false
      }
    },
    series:[
      {
        name: 'Vendor',
        colorByPoint: true,
        data : this.VendorDatabase
      }
    ],
    chart: {
      plotBackgroundColor: null,
      plotBorderWidth: null,
      plotShadow: false,
      type: 'pie',
    }, credits: {
      enabled: false
    },
    title: {
      text: 'Summary By Vendor',
      align: 'left'
    },
  };




  //-------------------------------------------
  departmentSemiCharts = Highcharts;
  departmentSemiChartsData: any = {
    chart: {
      plotBackgroundColor: null,
      plotBorderWidth: 0,
      plotShadow: false
    },
    credits: {
      enabled: false
    },
    title: {
      text: 'Summary By Department',
      align: 'left'
    },
    tooltip: {
      pointFormat: '{series.name}: <b>{point.percentage:.1f}%</b>'
    },
    accessibility: {
      point: {
        valueSuffix: '%'
      }
    },
    plotOptions: {
      pie: {
        dataLabels: {
          enabled: true,
          distance: -50,
          style: {
            fontWeight: 'bold',
            color: 'white'
          }
        },
        startAngle: -90,
        endAngle: 90,
        center: ['50%', '75%'],
        size: '110%',
      },

    },
    series: [{
      type: 'pie',
      name: 'Department',
      innerSize: '50%',
      data : this.DepartmentDatabase
    }]
  }



  //---------------------------------------
  // Widget charts: contract by status, insurance by status, expiry overview, asset by type

  contractStatusCharts = Highcharts;
  contractStatusChartsData: Highcharts.Options = this.buildCompliancePieOptions(
    'Contract by team',
    this.contractStatusChartData,
    'Contracts'
  );

  insuranceStatusCharts = Highcharts;
  insuranceStatusChartsData: Highcharts.Options = this.buildCompliancePieOptions(
    'Insurance by team',
    this.insuranceStatusChartData,
    'Insurance'
  );

  expiryOverviewCharts = Highcharts;
  expiryOverviewChartsData: Highcharts.Options = this.buildCompliancePieOptions(
    'Expiry overview',
    this.expiryOverviewChartData,
    'Items'
  );

  assetTypeCharts = Highcharts;
  assetTypeChartsData: Highcharts.Options = this.buildCompliancePieOptions(
    'Asset by type',
    this.assetTypeChartData,
    'Asset type'
  );

  depreciationBreakdownCharts = Highcharts;
  depreciationBreakdownChartsData: Highcharts.Options = this.buildCompliancePieOptions(
    'Depreciation by method',
    this.depreciationBreakdownChartData,
    'Assets'
  );

  siteWiseCharts = Highcharts;
  siteWiseChartsData: Highcharts.Options = {
    chart: { type: 'column' },
    credits: { enabled: false },
    title: { text: 'Assets by site', align: 'left' },
    xAxis: { type: 'category', categories: [] },
    yAxis: { title: { text: 'Asset count' } },
    legend: { enabled: false },
    tooltip: { pointFormat: '<b>{point.y}</b> assets' },
    plotOptions: { column: { dataLabels: { enabled: true } } },
    series: [{ name: 'Assets', type: 'column', data: this.siteWiseChartData } as Highcharts.SeriesOptionsType],
  };

  locationWiseCharts = Highcharts;
  locationWiseChartsData: Highcharts.Options = {
    chart: { type: 'column' },
    credits: { enabled: false },
    title: { text: 'Assets by location', align: 'left' },
    xAxis: { type: 'category', categories: [] },
    yAxis: { title: { text: 'Asset count' } },
    legend: { enabled: false },
    tooltip: { pointFormat: '<b>{point.y}</b> assets' },
    plotOptions: { column: { dataLabels: { enabled: true } } },
    series: [{ name: 'Assets', type: 'column', data: this.locationWiseChartData } as Highcharts.SeriesOptionsType],
  };

  incidentStatusCharts = Highcharts;
  incidentStatusChartsData: Highcharts.Options = this.buildOperationsPieOptions('By status', this.incidentStatusChartData);

  incidentPriorityCharts = Highcharts;
  incidentPriorityChartsData: Highcharts.Options = this.buildOperationsPieOptions('By priority', this.incidentPriorityChartData);

  incidentScheduleTypeCharts = Highcharts;
  incidentScheduleTypeChartsData: Highcharts.Options = this.buildOperationsPieOptions(
    'Preventive vs breakdown',
    this.incidentScheduleTypeChartData
  );

  inspectionStatusCharts = Highcharts;
  inspectionStatusChartsData: Highcharts.Options = this.buildOperationsPieOptions('By status', this.inspectionStatusChartData);

  inspectionLinkageCharts = Highcharts;
  inspectionLinkageChartsData: Highcharts.Options = this.buildOperationsPieOptions('Incident linkage', this.inspectionLinkageChartData);

  inspectionScheduleTypeCharts = Highcharts;
  inspectionScheduleTypeChartsData: Highcharts.Options = this.buildOperationsPieOptions(
    'Preventive vs breakdown',
    this.inspectionScheduleTypeChartData
  );

  qualityDispositionCharts = Highcharts;
  qualityDispositionChartsData: Highcharts.Options = this.buildOperationsPieOptions(
    'By disposition',
    this.qualityDispositionChartData
  );

  qualityCheckPointCharts = Highcharts;
  qualityCheckPointChartsData: Highcharts.Options = this.buildOperationsPieOptions(
    'Check point results',
    this.qualityCheckPointChartData
  );

  //---------------------------------------

  assetStateMonthCharts = Highcharts;
  assetStateMonthChartsData: Highcharts.Options = {
    chart: {
      type: 'column'
    },
    credits: {
      enabled: false
    },
    title: {
      align: 'left',
      text: 'Asset Summary By State'
    },

    accessibility: {
      announceNewData: {
        enabled: true
      }
    },
    xAxis: {
      type: 'category'
    },
    yAxis: {
      title: {
          text: 'Asset Count'
      }

    },
    legend: {
      enabled: false
    },
    plotOptions: {
      series: {
        borderWidth: 0,

        dataLabels: {
          enabled: true,
          format: '{point.y:.1f}%'
        }
      }
    },

    tooltip: {
      headerFormat: '<span style="font-size:11px">{series.name}</span><br>',
      pointFormat: '<span style="color:{point.color}">{point.name}</span>: <b>{point.y:.2f}%</b> of total<br/>'
    },

    series: [
      {
        type : "column",
        data: this.AssetStateDatabase
      }
    ],
    drilldown: {
      breadcrumbs: {
        position: {
          align: 'right'
        }
      },
      // series: [
      //   {
      //     name: 'Chrome',
      //     id: 'Chrome',
      //     data: [
      //       [
      //         'v65.0',
      //         0.1
      //       ],
      //       [
      //         'v64.0',
      //         1.3
      //       ],
      //       [
      //         'v63.0',
      //         53.02
      //       ],
      //       [
      //         'v62.0',
      //         1.4
      //       ],
      //       [
      //         'v61.0',
      //         0.88
      //       ],
      //       [
      //         'v60.0',
      //         0.56
      //       ],
      //       [
      //         'v59.0',
      //         0.45
      //       ],
      //       [
      //         'v58.0',
      //         0.49
      //       ],
      //       [
      //         'v57.0',
      //         0.32
      //       ],
      //       [
      //         'v56.0',
      //         0.29
      //       ],
      //       [
      //         'v55.0',
      //         0.79
      //       ],
      //       [
      //         'v54.0',
      //         0.18
      //       ],
      //       [
      //         'v51.0',
      //         0.13
      //       ],
      //       [
      //         'v49.0',
      //         2.16
      //       ],
      //       [
      //         'v48.0',
      //         0.13
      //       ],
      //       [
      //         'v47.0',
      //         0.11
      //       ],
      //       [
      //         'v43.0',
      //         0.17
      //       ],
      //       [
      //         'v29.0',
      //         0.26
      //       ]
      //     ]
      //   },
      //   {
      //     name: 'Firefox',
      //     id: 'Firefox',
      //     data: [
      //       [
      //         'v58.0',
      //         1.02
      //       ],
      //       [
      //         'v57.0',
      //         7.36
      //       ],
      //       [
      //         'v56.0',
      //         0.35
      //       ],
      //       [
      //         'v55.0',
      //         0.11
      //       ],
      //       [
      //         'v54.0',
      //         0.1
      //       ],
      //       [
      //         'v52.0',
      //         0.95
      //       ],
      //       [
      //         'v51.0',
      //         0.15
      //       ],
      //       [
      //         'v50.0',
      //         0.1
      //       ],
      //       [
      //         'v48.0',
      //         0.31
      //       ],
      //       [
      //         'v47.0',
      //         0.12
      //       ]
      //     ]
      //   },
      //   {
      //     name: 'Internet Explorer',
      //     id: 'Internet Explorer',
      //     data: [
      //       [
      //         'v11.0',
      //         6.2
      //       ],
      //       [
      //         'v10.0',
      //         0.29
      //       ],
      //       [
      //         'v9.0',
      //         0.27
      //       ],
      //       [
      //         'v8.0',
      //         0.47
      //       ]
      //     ]
      //   },
      //   {
      //     name: 'Safari',
      //     id: 'Safari',
      //     data: [
      //       [
      //         'v11.0',
      //         3.39
      //       ],
      //       [
      //         'v10.1',
      //         0.96
      //       ],
      //       [
      //         'v10.0',
      //         0.36
      //       ],
      //       [
      //         'v9.1',
      //         0.54
      //       ],
      //       [
      //         'v9.0',
      //         0.13
      //       ],
      //       [
      //         'v5.1',
      //         0.2
      //       ]
      //     ]
      //   },
      //   {
      //     name: 'Edge',
      //     id: 'Edge',
      //     data: [
      //       [
      //         'v16',
      //         2.6
      //       ],
      //       [
      //         'v15',
      //         0.92
      //       ],
      //       [
      //         'v14',
      //         0.4
      //       ],
      //       [
      //         'v13',
      //         0.1
      //       ]
      //     ]
      //   },
      //   {
      //     name: 'Opera',
      //     id: 'Opera',
      //     data: [
      //       [
      //         'v50.0',
      //         0.96
      //       ],
      //       [
      //         'v49.0',
      //         0.82
      //       ],
      //       [
      //         'v12.1',
      //         0.14
      //       ]
      //     ]
      //   }
      // ]
    }
  }


  clickedFilter : string = "";
  openFitler(val : string){
    if(val){
      const ele = document.getElementById(val);

      this.clickedFilter = val;
      if(ele?.classList.contains('hide')){
        ele?.classList.remove("hide");
        ele?.classList.add("show");
      }
      else if(ele?.classList.contains('show')){
        ele?.classList.remove("show");
        ele?.classList.add("hide");
      }



    }

  }

  // @HostListener('click' , ['$event']) onClick(event:any) {
  //   const ele = document.getElementById(this.clickedFilter)
  //   if(ele){
  //     console.log('Host element was clicked' ,ele , event.target ,this.clickedFilter);
  //     if(!ele.contains(event.target) && ele.classList.contains('show')){
  //       ele?.classList.remove("show");
  //       ele?.classList.add("hide");
  //     }

  //   }
  //   // Do something when the host element is clicked
  // }


  closeFitler(val : string){
    if(val){
      const ele = document.getElementById(val);
      ele?.classList.remove("show");
      ele?.classList.add("hide");
    }
  }











}
