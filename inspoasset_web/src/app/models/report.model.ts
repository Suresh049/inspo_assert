/**
 * Report Models
 * TypeScript interfaces and enums for the reporting system
 */

export enum ReportType {
  // Asset Reports
  ASSET_INVENTORY = 'ASSET_INVENTORY',
  ASSET_DEPRECIATION = 'ASSET_DEPRECIATION',
  ASSET_LOCATION = 'ASSET_LOCATION',
  
  // Financial Reports
  FINANCIAL_SUMMARY = 'FINANCIAL_SUMMARY',
  TCO_REPORT = 'TCO_REPORT',
  
  // Contract Reports
  CONTRACT_STATUS = 'CONTRACT_STATUS',
  CONTRACT_EXPIRING = 'CONTRACT_EXPIRING',
  
  // Insurance Reports
  INSURANCE_COVERAGE = 'INSURANCE_COVERAGE',
  INSURANCE_EXPIRING = 'INSURANCE_EXPIRING',
  
  // Case Reports
  CASE_STATUS = 'CASE_STATUS',
  CASE_JUDGMENT = 'CASE_JUDGMENT',
  
  // Incident Reports
  INCIDENT_ANALYSIS = 'INCIDENT_ANALYSIS',
  INCIDENT_COST = 'INCIDENT_COST',
  
  // Vendor Reports
  VENDOR_PERFORMANCE = 'VENDOR_PERFORMANCE',
  VENDOR_PURCHASE = 'VENDOR_PURCHASE',
  
  // Inspection Reports (Phase 2)
  INSPECTIONS_BY_FORM = 'INSPECTIONS_BY_FORM',
  INSPECTION_PASS_FAIL_RATE = 'INSPECTION_PASS_FAIL_RATE',
  OVERDUE_INSPECTIONS = 'OVERDUE_INSPECTIONS',

  // Compliance Reports
  CHAIN_OF_CUSTODY = 'CHAIN_OF_CUSTODY',
  AUDIT_TRAIL = 'AUDIT_TRAIL',
  
  // Asset Pipeline & Performance Reports
  ASSET_PIPELINE = 'ASSET_PIPELINE',
  TIME_TO_FORFEITURE = 'TIME_TO_FORFEITURE',
  TIME_TO_DISPOSAL = 'TIME_TO_DISPOSAL',
  RECOVERED_VALUE = 'RECOVERED_VALUE',
  WORKFLOW_EFFICIENCY = 'WORKFLOW_EFFICIENCY',
  SLA_REPORT = 'SLA_REPORT'
}

export interface ReportFilter {
  startDate?: Date | string;
  endDate?: Date | string;
  organizationId?: string;
  departmentId?: string;
  categoryId?: string;
  siteId?: string;
  buildingId?: string;
  roomId?: string;
  status?: string;
  vendorId?: string;
  assetId?: string;
  contractId?: string;
  caseId?: string;
  userId?: string;
  formId?: string;
}

export interface ReportSummary {
  totalRecords?: number;
  totalValue?: number;
  averageValue?: number;
  minValue?: number;
  maxValue?: number;
  [key: string]: any; // Allow additional summary fields
}

export interface ReportData {
  reportType: ReportType;
  title: string;
  generatedBy?: string;
  generatedDate: Date;
  filter?: ReportFilter;
  data: any[];
  summary?: ReportSummary;
  charts?: ChartData[];
  metadata?: any;
}

// Chart Data Interfaces
export interface ChartData {
  type: 'pie' | 'bar' | 'line' | 'column';
  title: string;
  data: any[];
  categories?: string[];
  series?: ChartSeries[];
}

export interface ChartSeries {
  name: string;
  data: number[];
  color?: string;
}

// Asset Report Interfaces
export interface AssetInventoryData {
  assetId: string;
  assetName: string;
  category: string;
  status: string;
  location: string;
  site: string;
  building: string;
  room: string;
  department: string;
  assignedTo: string;
  purchaseCost: number;
  currentValue: number;
  purchaseDate: Date;
}

export interface AssetDepreciationData {
  assetId: string;
  assetName: string;
  purchaseCost: number;
  depreciationMethod: string;
  depreciationAmount: number;
  bookValue: number;
  depreciationDate: Date;
  category: string;
}

// Financial Report Interfaces
export interface FinancialSummaryData {
  totalAssets: number;
  totalValue: number;
  netValue: number;
  depreciationValue: number;
  currentFiscalYearValue: number;
  categoryBreakdown: CategoryFinancial[];
  budgetVsActual?: BudgetComparison[];
}

export interface CategoryFinancial {
  category: string;
  count: number;
  totalValue: number;
  averageValue: number;
  depreciation: number;
}

export interface BudgetComparison {
  category: string;
  budgeted: number;
  actual: number;
  variance: number;
  variancePercent: number;
}

export interface TCOData {
  assetId: string;
  assetName: string;
  purchaseCost: number;
  maintenanceCost: number;
  depreciation: number;
  totalTCO: number;
  category: string;
}

// Contract Report Interfaces
export interface ContractReportData {
  contractId: string;
  contractName: string;
  contractNumber: string;
  vendor: string;
  startDate: Date;
  endDate: Date;
  validityDate: Date;
  status: string;
  cost: number;
  renewalRule: string;
  daysUntilExpiry: number;
  category: string;
}

// Insurance Report Interfaces
export interface InsuranceReportData {
  insuranceId: string;
  policyNumber: string;
  insuranceType: string;
  coverageAmount: number;
  premium: number;
  startDate: Date;
  expiryDate: Date;
  status: string;
  assetsCovered: number;
  daysUntilExpiry: number;
}

// Case Report Interfaces
export interface CaseReportData {
  caseId: string;
  caseNumber: string;
  caseTitle: string;
  caseType: string;
  status: string;
  openedDate: Date;
  closedDate?: Date;
  courtName?: string;
  judgmentCount: number;
  milestoneCount: number;
  linkedAssets: number;
}

export interface JudgmentData {
  judgmentId: string;
  caseId: string;
  caseNumber: string;
  judgmentType: string;
  judgmentDate: Date;
  judgmentAmount: number;
  isFinal: boolean;
}

// Incident Report Interfaces
export interface IncidentReportData {
  incidentId: string;
  incidentType: string;
  assetId: string;
  assetName: string;
  description: string;
  status: string;
  reportedDate: Date;
  resolvedDate?: Date;
  resolutionTime?: number; // in days
  incidentCost?: number;
  repairCost?: number;
  assignedTo: string;
}

// Vendor Report Interfaces
export interface VendorReportData {
  vendorId: string;
  vendorName: string;
  totalPurchases: number;
  purchaseCount: number;
  averagePurchaseValue: number;
  lastPurchaseDate: Date;
  contractsCount: number;
  totalContractValue: number;
}

export interface VendorPurchaseData {
  purchaseId: string;
  vendorId: string;
  vendorName: string;
  assetId: string;
  assetName: string;
  purchaseDate: Date;
  purchaseCost: number;
  category: string;
}

// Compliance Report Interfaces
export interface CustodyTransferData {
  transferId: string;
  assetId: string;
  assetName: string;
  transferDate: Date;
  fromCustodian: string;
  toCustodian: string;
  locationFrom: string;
  locationTo: string;
  transferReason: string;
  transferType: string;
}

export interface AuditTrailData {
  auditId: string;
  entityType: string;
  entityId: string;
  entityName: string;
  action: string;
  userId: string;
  userName: string;
  timestamp: Date;
  beforeValue?: string;
  afterValue?: string;
  result: string;
}

// Asset Pipeline & Performance Report Interfaces
export interface AssetPipelineData {
  assetId: string;
  assetName: string;
  currentStage: string;
  stageStartDate: Date;
  daysInStage: number;
  nextStage?: string;
  estimatedCompletionDate?: Date;
  status: string;
  category: string;
  assignedTo?: string;
}

export interface TimeToForfeitureData {
  assetId: string;
  assetName: string;
  caseId: string;
  caseNumber: string;
  seizureDate: Date;
  forfeitureDate?: Date;
  daysToForfeiture?: number;
  status: string;
  estimatedForfeitureDate?: Date;
  category: string;
}

export interface TimeToDisposalData {
  assetId: string;
  assetName: string;
  forfeitureDate: Date;
  disposalDate?: Date;
  daysToDisposal?: number;
  disposalMethod?: string;
  status: string;
  estimatedDisposalDate?: Date;
  category: string;
}

export interface RecoveredValueData {
  assetId: string;
  assetName: string;
  estimatedValue: number;
  recoveredValue: number;
  recoveryRate: number;
  disposalMethod: string;
  disposalDate: Date;
  category: string;
  variance: number;
  variancePercent: number;
}

export interface WorkflowEfficiencyData {
  workflowId: string;
  workflowName: string;
  assetId: string;
  assetName: string;
  startDate: Date;
  completionDate?: Date;
  duration?: number; // in days
  status: string;
  stepsCompleted: number;
  totalSteps: number;
  averageStepDuration?: number;
  bottlenecks?: string[];
  assignedTo: string;
}

export interface SLAData {
  assetId: string;
  assetName: string;
  slaType: string;
  targetDate: Date;
  actualDate?: Date;
  status: string;
  slaStatus: 'MET' | 'AT_RISK' | 'BREACHED';
  daysRemaining?: number;
  daysOverdue?: number;
  category: string;
  assignedTo?: string;
}
