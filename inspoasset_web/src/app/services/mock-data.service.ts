import { Injectable } from '@angular/core';
import {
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
  SLAData,
  ReportFilter
} from '../models/report.model';

@Injectable({
  providedIn: 'root'
})
export class MockDataService {

  private readonly categories = ['Buildings', 'Building Improvement', 'Supplies', 'Machinery', 'Vehicles', 'Tools', 'Computer Equipment'];
  private readonly statuses = ['Working', 'Repair', 'Expired', 'New', 'Disposed', 'Lost'];
  private readonly sites = ['Main Office', 'Branch Office 1', 'Branch Office 2', 'Warehouse', 'Remote Site'];
  private readonly buildings = ['Building A', 'Building B', 'Building C', 'Building D'];
  private readonly rooms = ['Room 101', 'Room 102', 'Room 201', 'Room 202', 'Room 301', 'Room 302'];
  private readonly departments = ['IT', 'Finance', 'HR', 'Operations', 'Sales', 'Marketing', 'Legal'];
  private readonly vendors = ['TechCorp Inc', 'Office Supplies Co', 'Vehicle Solutions Ltd', 'Hardware Pro', 'Software Solutions'];
  private readonly users = ['John Doe', 'Jane Smith', 'Mike Johnson', 'Sarah Williams', 'David Brown'];
  private readonly caseTypes = ['COURT_CASE', 'INVESTIGATION', 'FORFEITURE', 'SEIZURE'];
  private readonly caseStatuses = ['ACTIVE', 'CLOSED', 'PENDING', 'SETTLED'];
  private readonly incidentTypes = ['Hardware Failure', 'Software Issue', 'Damage', 'Theft', 'Maintenance'];
  private readonly insuranceTypes = ['Property', 'Liability', 'Equipment', 'General'];
  private readonly contractTypes = ['Software', 'Hardware', 'Service', 'Consulting', 'Maintenance'];

  constructor() { }

  /**
   * Generate random date within range
   */
  private randomDate(start: Date, end: Date): Date {
    return new Date(start.getTime() + Math.random() * (end.getTime() - start.getTime()));
  }

  /**
   * Generate random number between min and max
   */
  private randomNumber(min: number, max: number): number {
    return Math.floor(Math.random() * (max - min + 1)) + min;
  }

  /**
   * Get random item from array
   */
  private randomItem<T>(array: T[]): T {
    return array[Math.floor(Math.random() * array.length)];
  }

  /**
   * Generate Asset Inventory Mock Data
   */
  generateAssetInventoryData(filter?: ReportFilter, count: number = 100): AssetInventoryData[] {
    const data: AssetInventoryData[] = [];
    const startDate = filter?.startDate ? new Date(filter.startDate) : new Date(Date.now() - 365 * 24 * 60 * 60 * 1000);
    const endDate = filter?.endDate ? new Date(filter.endDate) : new Date();

    for (let i = 0; i < count; i++) {
      const purchaseDate = this.randomDate(startDate, endDate);
      const purchaseCost = this.randomNumber(1000, 50000);
      const depreciation = purchaseCost * 0.1 * ((Date.now() - purchaseDate.getTime()) / (365 * 24 * 60 * 60 * 1000));
      const currentValue = Math.max(0, purchaseCost - depreciation);

      data.push({
        assetId: `AST${String(i + 1).padStart(6, '0')}`,
        assetName: `${this.randomItem(this.categories)} Asset ${i + 1}`,
        category: this.randomItem(this.categories),
        status: this.randomItem(this.statuses),
        location: `${this.randomItem(this.sites)}, ${this.randomItem(this.buildings)}, ${this.randomItem(this.rooms)}`,
        site: this.randomItem(this.sites),
        building: this.randomItem(this.buildings),
        room: this.randomItem(this.rooms),
        department: this.randomItem(this.departments),
        assignedTo: this.randomItem(this.users),
        purchaseCost: purchaseCost,
        currentValue: currentValue,
        purchaseDate: purchaseDate
      });
    }

    return this.applyAssetFilters(data, filter);
  }

  /**
   * Generate Asset Depreciation Mock Data
   */
  generateAssetDepreciationData(filter?: ReportFilter, count: number = 80): AssetDepreciationData[] {
    const data: AssetDepreciationData[] = [];
    const startDate = filter?.startDate ? new Date(filter.startDate) : new Date(Date.now() - 365 * 24 * 60 * 60 * 1000);
    const endDate = filter?.endDate ? new Date(filter.endDate) : new Date();
    const methods = ['Straight Line', 'Double Declining Balance', '150% Declining Balance', 'Sum of Years Digits'];

    for (let i = 0; i < count; i++) {
      const purchaseCost = this.randomNumber(5000, 100000);
      const depreciationMethod = this.randomItem(methods);
      const depreciationAmount = purchaseCost * (this.randomNumber(5, 20) / 100);
      const bookValue = purchaseCost - depreciationAmount;
      const depreciationDate = this.randomDate(startDate, endDate);

      data.push({
        assetId: `AST${String(i + 1).padStart(6, '0')}`,
        assetName: `${this.randomItem(this.categories)} Asset ${i + 1}`,
        purchaseCost: purchaseCost,
        depreciationMethod: depreciationMethod,
        depreciationAmount: depreciationAmount,
        bookValue: bookValue,
        depreciationDate: depreciationDate,
        category: this.randomItem(this.categories)
      });
    }

    return data;
  }

  /**
   * Generate Financial Summary Mock Data
   */
  generateFinancialSummaryData(filter?: ReportFilter): FinancialSummaryData {
    const categoryBreakdown: CategoryFinancial[] = this.categories.map(cat => ({
      category: cat,
      count: this.randomNumber(10, 50),
      totalValue: this.randomNumber(100000, 500000),
      averageValue: this.randomNumber(5000, 25000),
      depreciation: this.randomNumber(10000, 50000)
    }));

    const totalAssets = categoryBreakdown.reduce((sum, cat) => sum + cat.count, 0);
    const totalValue = categoryBreakdown.reduce((sum, cat) => sum + cat.totalValue, 0);
    const depreciationValue = categoryBreakdown.reduce((sum, cat) => sum + cat.depreciation, 0);
    const netValue = totalValue - depreciationValue;

    const budgetVsActual: BudgetComparison[] = this.categories.map(cat => {
      const budgeted = this.randomNumber(80000, 400000);
      const actual = budgeted + this.randomNumber(-50000, 50000);
      const variance = actual - budgeted;
      return {
        category: cat,
        budgeted: budgeted,
        actual: actual,
        variance: variance,
        variancePercent: (variance / budgeted) * 100
      };
    });

    return {
      totalAssets: totalAssets,
      totalValue: totalValue,
      netValue: netValue,
      depreciationValue: depreciationValue,
      currentFiscalYearValue: totalValue * 0.85,
      categoryBreakdown: categoryBreakdown,
      budgetVsActual: budgetVsActual
    };
  }

  /**
   * Generate TCO Mock Data
   */
  generateTCOData(filter?: ReportFilter, count: number = 60): TCOData[] {
    const data: TCOData[] = [];

    for (let i = 0; i < count; i++) {
      const purchaseCost = this.randomNumber(10000, 100000);
      const maintenanceCost = purchaseCost * (this.randomNumber(5, 15) / 100);
      const depreciation = purchaseCost * (this.randomNumber(10, 25) / 100);
      const totalTCO = purchaseCost + maintenanceCost + depreciation;

      data.push({
        assetId: `AST${String(i + 1).padStart(6, '0')}`,
        assetName: `${this.randomItem(this.categories)} Asset ${i + 1}`,
        purchaseCost: purchaseCost,
        maintenanceCost: maintenanceCost,
        depreciation: depreciation,
        totalTCO: totalTCO,
        category: this.randomItem(this.categories)
      });
    }

    return data;
  }

  /**
   * Generate Contract Report Mock Data
   */
  generateContractData(filter?: ReportFilter, count: number = 50): ContractReportData[] {
    const data: ContractReportData[] = [];
    const startDate = filter?.startDate ? new Date(filter.startDate) : new Date(Date.now() - 365 * 24 * 60 * 60 * 1000);
    const endDate = filter?.endDate ? new Date(filter.endDate) : new Date(Date.now() + 365 * 24 * 60 * 60 * 1000);
    const statuses = ['ACTIVE', 'EXPIRED', 'RENEWED', 'TERMINATED'];
    const renewalRules = ['Renewable', 'Non-Renewable'];

    for (let i = 0; i < count; i++) {
      const contractStart = this.randomDate(startDate, endDate);
      const contractEnd = new Date(contractStart.getTime() + this.randomNumber(30, 365) * 24 * 60 * 60 * 1000);
      const validityDate = new Date(contractEnd.getTime() - this.randomNumber(0, 30) * 24 * 60 * 60 * 1000);
      const daysUntilExpiry = Math.ceil((contractEnd.getTime() - Date.now()) / (24 * 60 * 60 * 1000));
      const status = daysUntilExpiry < 0 ? 'EXPIRED' : daysUntilExpiry < 30 ? 'EXPIRING_SOON' : 'ACTIVE';

      data.push({
        contractId: `CON${String(i + 1).padStart(6, '0')}`,
        contractName: `Contract ${i + 1} - ${this.randomItem(this.contractTypes)}`,
        contractNumber: `CON${new Date().getFullYear()}${String(i + 1).padStart(5, '0')}`,
        vendor: this.randomItem(this.vendors),
        startDate: contractStart,
        endDate: contractEnd,
        validityDate: validityDate,
        status: status,
        cost: this.randomNumber(5000, 100000),
        renewalRule: this.randomItem(renewalRules),
        daysUntilExpiry: daysUntilExpiry,
        category: this.randomItem(this.contractTypes)
      });
    }

    return data;
  }

  /**
   * Generate Insurance Report Mock Data
   */
  generateInsuranceData(filter?: ReportFilter, count: number = 40): InsuranceReportData[] {
    const data: InsuranceReportData[] = [];
    const startDate = filter?.startDate ? new Date(filter.startDate) : new Date(Date.now() - 365 * 24 * 60 * 60 * 1000);
    const endDate = filter?.endDate ? new Date(filter.endDate) : new Date(Date.now() + 365 * 24 * 60 * 60 * 1000);
    const statuses = ['ACTIVE', 'EXPIRED', 'PENDING_RENEWAL'];

    for (let i = 0; i < count; i++) {
      const policyStart = this.randomDate(startDate, endDate);
      const policyEnd = new Date(policyStart.getTime() + this.randomNumber(180, 365) * 24 * 60 * 60 * 1000);
      const daysUntilExpiry = Math.ceil((policyEnd.getTime() - Date.now()) / (24 * 60 * 60 * 1000));
      const status = daysUntilExpiry < 0 ? 'EXPIRED' : daysUntilExpiry < 30 ? 'EXPIRING_SOON' : 'ACTIVE';
      const coverageAmount = this.randomNumber(50000, 500000);
      const premium = coverageAmount * (this.randomNumber(1, 5) / 100);

      data.push({
        insuranceId: `INS${String(i + 1).padStart(6, '0')}`,
        policyNumber: `POL-${new Date().getFullYear()}-${String(i + 1).padStart(4, '0')}`,
        insuranceType: this.randomItem(this.insuranceTypes),
        coverageAmount: coverageAmount,
        premium: premium,
        startDate: policyStart,
        expiryDate: policyEnd,
        status: status,
        assetsCovered: this.randomNumber(1, 10),
        daysUntilExpiry: daysUntilExpiry
      });
    }

    return data;
  }

  /**
   * Generate Case Report Mock Data
   */
  generateCaseData(filter?: ReportFilter, count: number = 30): CaseReportData[] {
    const data: CaseReportData[] = [];
    const startDate = filter?.startDate ? new Date(filter.startDate) : new Date(Date.now() - 730 * 24 * 60 * 60 * 1000);
    const endDate = filter?.endDate ? new Date(filter.endDate) : new Date();

    for (let i = 0; i < count; i++) {
      const openedDate = this.randomDate(startDate, endDate);
      const isClosed = Math.random() > 0.4;
      const closedDate = isClosed ? this.randomDate(openedDate, endDate) : undefined;

      data.push({
        caseId: `CASE${String(i + 1).padStart(6, '0')}`,
        caseNumber: `CASE-${new Date().getFullYear()}-${String(i + 1).padStart(4, '0')}`,
        caseTitle: `Case ${i + 1}: ${this.randomItem(['Asset Seizure', 'Forfeiture', 'Investigation', 'Legal Dispute'])}`,
        caseType: this.randomItem(this.caseTypes),
        status: isClosed ? 'CLOSED' : this.randomItem(['ACTIVE', 'PENDING']),
        openedDate: openedDate,
        closedDate: closedDate,
        courtName: this.randomItem(['District Court', 'High Court', 'Supreme Court', 'Federal Court']),
        judgmentCount: this.randomNumber(0, 3),
        milestoneCount: this.randomNumber(2, 8),
        linkedAssets: this.randomNumber(1, 5)
      });
    }

    return data;
  }

  /**
   * Generate Judgment Mock Data
   */
  generateJudgmentData(filter?: ReportFilter, count: number = 20): JudgmentData[] {
    const data: JudgmentData[] = [];
    const startDate = filter?.startDate ? new Date(filter.startDate) : new Date(Date.now() - 365 * 24 * 60 * 60 * 1000);
    const endDate = filter?.endDate ? new Date(filter.endDate) : new Date();
    const judgmentTypes = ['FORFEITURE', 'RETURN', 'DISMISSAL', 'SETTLEMENT'];

    for (let i = 0; i < count; i++) {
      data.push({
        judgmentId: `JUD${String(i + 1).padStart(6, '0')}`,
        caseId: `CASE${String(this.randomNumber(1, 30)).padStart(6, '0')}`,
        caseNumber: `CASE-${new Date().getFullYear()}-${String(this.randomNumber(1, 30)).padStart(4, '0')}`,
        judgmentType: this.randomItem(judgmentTypes),
        judgmentDate: this.randomDate(startDate, endDate),
        judgmentAmount: this.randomNumber(10000, 500000),
        isFinal: Math.random() > 0.3
      });
    }

    return data;
  }

  /**
   * Generate Incident Report Mock Data
   */
  generateIncidentData(filter?: ReportFilter, count: number = 70): IncidentReportData[] {
    const data: IncidentReportData[] = [];
    const startDate = filter?.startDate ? new Date(filter.startDate) : new Date(Date.now() - 180 * 24 * 60 * 60 * 1000);
    const endDate = filter?.endDate ? new Date(filter.endDate) : new Date();
    const incidentStatuses = ['OPEN', 'IN_PROGRESS', 'RESOLVED', 'CLOSED'];

    for (let i = 0; i < count; i++) {
      const reportedDate = this.randomDate(startDate, endDate);
      const isResolved = Math.random() > 0.3;
      const resolvedDate = isResolved ? this.randomDate(reportedDate, endDate) : undefined;
      const resolutionTime = resolvedDate ? Math.ceil((resolvedDate.getTime() - reportedDate.getTime()) / (24 * 60 * 60 * 1000)) : undefined;
      const repairCost = isResolved ? this.randomNumber(100, 5000) : undefined;

      data.push({
        incidentId: `INC${String(i + 1).padStart(6, '0')}`,
        incidentType: this.randomItem(this.incidentTypes),
        assetId: `AST${String(this.randomNumber(1, 100)).padStart(6, '0')}`,
        assetName: `Asset ${this.randomNumber(1, 100)}`,
        description: `Incident description ${i + 1}`,
        status: isResolved ? 'RESOLVED' : this.randomItem(['OPEN', 'IN_PROGRESS']),
        reportedDate: reportedDate,
        resolvedDate: resolvedDate,
        resolutionTime: resolutionTime,
        repairCost: repairCost,
        assignedTo: this.randomItem(this.users)
      });
    }

    return data;
  }

  /**
   * Generate Vendor Report Mock Data
   */
  generateVendorData(filter?: ReportFilter, count: number = 15): VendorReportData[] {
    const data: VendorReportData[] = [];
    const startDate = filter?.startDate ? new Date(filter.startDate) : new Date(Date.now() - 730 * 24 * 60 * 60 * 1000);
    const endDate = filter?.endDate ? new Date(filter.endDate) : new Date();

    for (let i = 0; i < count; i++) {
      const purchaseCount = this.randomNumber(5, 50);
      const totalPurchases = this.randomNumber(50000, 500000);
      const averagePurchaseValue = totalPurchases / purchaseCount;
      const lastPurchaseDate = this.randomDate(startDate, endDate);

      data.push({
        vendorId: `VND${String(i + 1).padStart(6, '0')}`,
        vendorName: this.vendors[i % this.vendors.length] || `Vendor ${i + 1}`,
        totalPurchases: totalPurchases,
        purchaseCount: purchaseCount,
        averagePurchaseValue: averagePurchaseValue,
        lastPurchaseDate: lastPurchaseDate,
        contractsCount: this.randomNumber(1, 10),
        totalContractValue: this.randomNumber(100000, 1000000)
      });
    }

    return data;
  }

  /**
   * Generate Vendor Purchase History Mock Data
   */
  generateVendorPurchaseData(filter?: ReportFilter, count: number = 100): VendorPurchaseData[] {
    const data: VendorPurchaseData[] = [];
    const startDate = filter?.startDate ? new Date(filter.startDate) : new Date(Date.now() - 365 * 24 * 60 * 60 * 1000);
    const endDate = filter?.endDate ? new Date(filter.endDate) : new Date();

    for (let i = 0; i < count; i++) {
      data.push({
        purchaseId: `PUR${String(i + 1).padStart(6, '0')}`,
        vendorId: `VND${String(this.randomNumber(1, 15)).padStart(6, '0')}`,
        vendorName: this.randomItem(this.vendors),
        assetId: `AST${String(i + 1).padStart(6, '0')}`,
        assetName: `Asset ${i + 1}`,
        purchaseDate: this.randomDate(startDate, endDate),
        purchaseCost: this.randomNumber(1000, 50000),
        category: this.randomItem(this.categories)
      });
    }

    return data;
  }

  /**
   * Generate Chain of Custody Mock Data
   */
  generateCustodyTransferData(filter?: ReportFilter, count: number = 60): CustodyTransferData[] {
    const data: CustodyTransferData[] = [];
    const startDate = filter?.startDate ? new Date(filter.startDate) : new Date(Date.now() - 180 * 24 * 60 * 60 * 1000);
    const endDate = filter?.endDate ? new Date(filter.endDate) : new Date();
    const transferReasons = ['Location Change', 'Assignment Change', 'Maintenance', 'Repair', 'Disposal', 'Transfer'];
    const transferTypes = ['MANUAL', 'AUTOMATIC'];

    for (let i = 0; i < count; i++) {
      data.push({
        transferId: `CT${String(i + 1).padStart(6, '0')}`,
        assetId: `AST${String(this.randomNumber(1, 100)).padStart(6, '0')}`,
        assetName: `Asset ${this.randomNumber(1, 100)}`,
        transferDate: this.randomDate(startDate, endDate),
        fromCustodian: this.randomItem(this.users),
        toCustodian: this.randomItem(this.users),
        locationFrom: `${this.randomItem(this.sites)}, ${this.randomItem(this.buildings)}`,
        locationTo: `${this.randomItem(this.sites)}, ${this.randomItem(this.buildings)}`,
        transferReason: this.randomItem(transferReasons),
        transferType: this.randomItem(transferTypes)
      });
    }

    return data;
  }

  /**
   * Generate Audit Trail Mock Data
   */
  generateAuditTrailData(filter?: ReportFilter, count: number = 150): AuditTrailData[] {
    const data: AuditTrailData[] = [];
    const startDate = filter?.startDate ? new Date(filter.startDate) : new Date(Date.now() - 90 * 24 * 60 * 60 * 1000);
    const endDate = filter?.endDate ? new Date(filter.endDate) : new Date();
    const actions = ['CREATE', 'UPDATE', 'DELETE', 'VIEW', 'TRANSFER', 'ASSIGN', 'DISPOSE'];
    const entityTypes = ['ASSET', 'CONTRACT', 'INSURANCE', 'CASE', 'INCIDENT', 'VENDOR'];
    const results = ['SUCCESS', 'SUCCESS', 'SUCCESS', 'FAILURE']; // Mostly success

    for (let i = 0; i < count; i++) {
      const action = this.randomItem(actions);
      const entityType = this.randomItem(entityTypes);
      const beforeValue = action === 'UPDATE' ? `Old Value ${i}` : undefined;
      const afterValue = action === 'UPDATE' || action === 'CREATE' ? `New Value ${i}` : undefined;

      data.push({
        auditId: `AUD${String(i + 1).padStart(6, '0')}`,
        entityType: entityType,
        entityId: `${entityType.substring(0, 3)}${String(this.randomNumber(1, 100)).padStart(6, '0')}`,
        entityName: `${entityType} ${this.randomNumber(1, 100)}`,
        action: action,
        userId: `USR${String(this.randomNumber(1, 10)).padStart(6, '0')}`,
        userName: this.randomItem(this.users),
        timestamp: this.randomDate(startDate, endDate),
        beforeValue: beforeValue,
        afterValue: afterValue,
        result: this.randomItem(results)
      });
    }

    return data.sort((a, b) => b.timestamp.getTime() - a.timestamp.getTime());
  }

  /**
   * Apply filters to asset inventory data
   */
  private applyAssetFilters(data: AssetInventoryData[], filter?: ReportFilter): AssetInventoryData[] {
    if (!filter) return data;

    let filtered = [...data];

    if (filter.categoryId) {
      filtered = filtered.filter(item => item.category === filter.categoryId);
    }

    if (filter.siteId) {
      filtered = filtered.filter(item => item.site === filter.siteId);
    }

    if (filter.departmentId) {
      filtered = filtered.filter(item => item.department === filter.departmentId);
    }

    if (filter.status) {
      filtered = filtered.filter(item => item.status === filter.status);
    }

    return filtered;
  }

  /**
   * Generate Asset Pipeline Mock Data
   */
  generateAssetPipelineData(filter?: ReportFilter, count: number = 80): AssetPipelineData[] {
    const data: AssetPipelineData[] = [];
    const startDate = filter?.startDate ? new Date(filter.startDate) : new Date(Date.now() - 180 * 24 * 60 * 60 * 1000);
    const endDate = filter?.endDate ? new Date(filter.endDate) : new Date();
    const stages = ['Seizure', 'Custody', 'Valuation', 'Forfeiture', 'Disposal', 'Completed'];
    const statuses = ['IN_PROGRESS', 'PENDING', 'COMPLETED', 'BLOCKED'];

    for (let i = 0; i < count; i++) {
      const stageStartDate = this.randomDate(startDate, endDate);
      const daysInStage = Math.floor((Date.now() - stageStartDate.getTime()) / (24 * 60 * 60 * 1000));
      const currentStageIndex = this.randomNumber(0, stages.length - 2);
      const currentStage = stages[currentStageIndex];
      const nextStage = currentStageIndex < stages.length - 1 ? stages[currentStageIndex + 1] : undefined;
      const estimatedCompletionDate = new Date(stageStartDate.getTime() + this.randomNumber(30, 180) * 24 * 60 * 60 * 1000);

      data.push({
        assetId: `AST${String(i + 1).padStart(6, '0')}`,
        assetName: `${this.randomItem(this.categories)} Asset ${i + 1}`,
        currentStage: currentStage,
        stageStartDate: stageStartDate,
        daysInStage: daysInStage,
        nextStage: nextStage,
        estimatedCompletionDate: estimatedCompletionDate,
        status: this.randomItem(statuses),
        category: this.randomItem(this.categories),
        assignedTo: this.randomItem(this.users)
      });
    }

    return data;
  }

  /**
   * Generate Time to Forfeiture Mock Data
   */
  generateTimeToForfeitureData(filter?: ReportFilter, count: number = 50): TimeToForfeitureData[] {
    const data: TimeToForfeitureData[] = [];
    const startDate = filter?.startDate ? new Date(filter.startDate) : new Date(Date.now() - 365 * 24 * 60 * 60 * 1000);
    const endDate = filter?.endDate ? new Date(filter.endDate) : new Date();
    const statuses = ['PENDING', 'FORFEITED', 'RETURNED', 'IN_PROGRESS'];

    for (let i = 0; i < count; i++) {
      const seizureDate = this.randomDate(startDate, endDate);
      const isForfeited = Math.random() > 0.4;
      const forfeitureDate = isForfeited ? this.randomDate(seizureDate, endDate) : undefined;
      const daysToForfeiture = forfeitureDate ? Math.ceil((forfeitureDate.getTime() - seizureDate.getTime()) / (24 * 60 * 60 * 1000)) : undefined;
      const estimatedForfeitureDate = !isForfeited ? new Date(seizureDate.getTime() + this.randomNumber(60, 180) * 24 * 60 * 60 * 1000) : undefined;

      data.push({
        assetId: `AST${String(i + 1).padStart(6, '0')}`,
        assetName: `${this.randomItem(this.categories)} Asset ${i + 1}`,
        caseId: `CASE${String(this.randomNumber(1, 30)).padStart(6, '0')}`,
        caseNumber: `CASE-${new Date().getFullYear()}-${String(this.randomNumber(1, 30)).padStart(4, '0')}`,
        seizureDate: seizureDate,
        forfeitureDate: forfeitureDate,
        daysToForfeiture: daysToForfeiture,
        status: isForfeited ? 'FORFEITED' : this.randomItem(['PENDING', 'IN_PROGRESS']),
        estimatedForfeitureDate: estimatedForfeitureDate,
        category: this.randomItem(this.categories)
      });
    }

    return data;
  }

  /**
   * Generate Time to Disposal Mock Data
   */
  generateTimeToDisposalData(filter?: ReportFilter, count: number = 40): TimeToDisposalData[] {
    const data: TimeToDisposalData[] = [];
    const startDate = filter?.startDate ? new Date(filter.startDate) : new Date(Date.now() - 365 * 24 * 60 * 60 * 1000);
    const endDate = filter?.endDate ? new Date(filter.endDate) : new Date();
    const disposalMethods = ['Sale', 'Donation', 'Destruction', 'Transfer', 'Auction'];
    const statuses = ['PENDING', 'DISPOSED', 'IN_PROGRESS'];

    for (let i = 0; i < count; i++) {
      const forfeitureDate = this.randomDate(startDate, endDate);
      const isDisposed = Math.random() > 0.3;
      const disposalDate = isDisposed ? this.randomDate(forfeitureDate, endDate) : undefined;
      const daysToDisposal = disposalDate ? Math.ceil((disposalDate.getTime() - forfeitureDate.getTime()) / (24 * 60 * 60 * 1000)) : undefined;
      const estimatedDisposalDate = !isDisposed ? new Date(forfeitureDate.getTime() + this.randomNumber(30, 120) * 24 * 60 * 60 * 1000) : undefined;

      data.push({
        assetId: `AST${String(i + 1).padStart(6, '0')}`,
        assetName: `${this.randomItem(this.categories)} Asset ${i + 1}`,
        forfeitureDate: forfeitureDate,
        disposalDate: disposalDate,
        daysToDisposal: daysToDisposal,
        disposalMethod: isDisposed ? this.randomItem(disposalMethods) : undefined,
        status: isDisposed ? 'DISPOSED' : this.randomItem(['PENDING', 'IN_PROGRESS']),
        estimatedDisposalDate: estimatedDisposalDate,
        category: this.randomItem(this.categories)
      });
    }

    return data;
  }

  /**
   * Generate Recovered Value Mock Data
   */
  generateRecoveredValueData(filter?: ReportFilter, count: number = 60): RecoveredValueData[] {
    const data: RecoveredValueData[] = [];
    const startDate = filter?.startDate ? new Date(filter.startDate) : new Date(Date.now() - 180 * 24 * 60 * 60 * 1000);
    const endDate = filter?.endDate ? new Date(filter.endDate) : new Date();
    const disposalMethods = ['Sale', 'Auction', 'Donation', 'Destruction', 'Transfer'];

    for (let i = 0; i < count; i++) {
      const estimatedValue = this.randomNumber(10000, 200000);
      const recoveryRate = this.randomNumber(40, 95) / 100; // 40% to 95% recovery
      const recoveredValue = Math.round(estimatedValue * recoveryRate);
      const variance = recoveredValue - estimatedValue;
      const variancePercent = (variance / estimatedValue) * 100;
      const disposalDate = this.randomDate(startDate, endDate);

      data.push({
        assetId: `AST${String(i + 1).padStart(6, '0')}`,
        assetName: `${this.randomItem(this.categories)} Asset ${i + 1}`,
        estimatedValue: estimatedValue,
        recoveredValue: recoveredValue,
        recoveryRate: recoveryRate * 100,
        disposalMethod: this.randomItem(disposalMethods),
        disposalDate: disposalDate,
        category: this.randomItem(this.categories),
        variance: variance,
        variancePercent: variancePercent
      });
    }

    return data;
  }

  /**
   * Generate Workflow Efficiency Mock Data
   */
  generateWorkflowEfficiencyData(filter?: ReportFilter, count: number = 70): WorkflowEfficiencyData[] {
    const data: WorkflowEfficiencyData[] = [];
    const startDate = filter?.startDate ? new Date(filter.startDate) : new Date(Date.now() - 90 * 24 * 60 * 60 * 1000);
    const endDate = filter?.endDate ? new Date(filter.endDate) : new Date();
    const workflowNames = ['Asset Seizure', 'Forfeiture Process', 'Disposal Approval', 'Valuation Review', 'Transfer Workflow'];
    const statuses = ['IN_PROGRESS', 'COMPLETED', 'PENDING', 'BLOCKED'];
    const bottlenecks = ['Approval Pending', 'Documentation Missing', 'Valuation Required', 'Legal Review', 'None'];

    for (let i = 0; i < count; i++) {
      const startDateWorkflow = this.randomDate(startDate, endDate);
      const isCompleted = Math.random() > 0.3;
      const completionDate = isCompleted ? this.randomDate(startDateWorkflow, endDate) : undefined;
      const duration = completionDate ? Math.ceil((completionDate.getTime() - startDateWorkflow.getTime()) / (24 * 60 * 60 * 1000)) : undefined;
      const totalSteps = this.randomNumber(3, 8);
      const stepsCompleted = isCompleted ? totalSteps : this.randomNumber(1, totalSteps - 1);
      const averageStepDuration = duration ? duration / totalSteps : undefined;

      data.push({
        workflowId: `WF${String(i + 1).padStart(6, '0')}`,
        workflowName: this.randomItem(workflowNames),
        assetId: `AST${String(this.randomNumber(1, 100)).padStart(6, '0')}`,
        assetName: `Asset ${this.randomNumber(1, 100)}`,
        startDate: startDateWorkflow,
        completionDate: completionDate,
        duration: duration,
        status: isCompleted ? 'COMPLETED' : this.randomItem(['IN_PROGRESS', 'PENDING', 'BLOCKED']),
        stepsCompleted: stepsCompleted,
        totalSteps: totalSteps,
        averageStepDuration: averageStepDuration,
        bottlenecks: Math.random() > 0.5 ? [this.randomItem(bottlenecks)] : [],
        assignedTo: this.randomItem(this.users)
      });
    }

    return data;
  }

  /**
   * Generate SLA Report Mock Data
   */
  generateSLAData(filter?: ReportFilter, count: number = 100): SLAData[] {
    const data: SLAData[] = [];
    const startDate = filter?.startDate ? new Date(filter.startDate) : new Date(Date.now() - 90 * 24 * 60 * 60 * 1000);
    const endDate = filter?.endDate ? new Date(filter.endDate) : new Date(Date.now() + 30 * 24 * 60 * 60 * 1000);
    const slaTypes = ['Forfeiture SLA', 'Disposal SLA', 'Valuation SLA', 'Transfer SLA', 'Approval SLA'];
    const statuses = ['ACTIVE', 'COMPLETED', 'PENDING'];

    for (let i = 0; i < count; i++) {
      const targetDate = this.randomDate(startDate, endDate);
      const isCompleted = Math.random() > 0.4;
      const actualDate = isCompleted ? this.randomDate(startDate, new Date(targetDate.getTime() + 30 * 24 * 60 * 60 * 1000)) : undefined;
      const daysRemaining = !isCompleted && targetDate > new Date() ? Math.ceil((targetDate.getTime() - Date.now()) / (24 * 60 * 60 * 1000)) : undefined;
      const daysOverdue = !isCompleted && targetDate < new Date() ? Math.ceil((Date.now() - targetDate.getTime()) / (24 * 60 * 60 * 1000)) : undefined;
      
      let slaStatus: 'MET' | 'AT_RISK' | 'BREACHED' = 'MET';
      if (isCompleted && actualDate && actualDate <= targetDate) {
        slaStatus = 'MET';
      } else if (isCompleted && actualDate && actualDate > targetDate) {
        slaStatus = 'BREACHED';
      } else if (!isCompleted && daysRemaining !== undefined && daysRemaining <= 7) {
        slaStatus = 'AT_RISK';
      } else if (!isCompleted && daysOverdue !== undefined) {
        slaStatus = 'BREACHED';
      }

      data.push({
        assetId: `AST${String(i + 1).padStart(6, '0')}`,
        assetName: `${this.randomItem(this.categories)} Asset ${i + 1}`,
        slaType: this.randomItem(slaTypes),
        targetDate: targetDate,
        actualDate: actualDate,
        status: isCompleted ? 'COMPLETED' : this.randomItem(['ACTIVE', 'PENDING']),
        slaStatus: slaStatus,
        daysRemaining: daysRemaining,
        daysOverdue: daysOverdue,
        category: this.randomItem(this.categories),
        assignedTo: this.randomItem(this.users)
      });
    }

    return data;
  }
}
