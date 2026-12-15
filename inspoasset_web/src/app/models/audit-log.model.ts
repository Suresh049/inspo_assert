/**
 * Audit Log Model
 * Defines interfaces for audit logging, filtering, reporting, and conflict of interest
 */

export interface AuditLog {
  id?: string;
  userId: string;
  userName: string;
  userEmail: string;
  action: AuditAction;
  entityType: string;
  entityId?: string;
  entityName?: string;
  timestamp: Date;
  createdBy?: string;
  ipAddress?: string;
  userAgent?: string;
  sessionId?: string;
  beforeValue?: any;
  afterValue?: any;
  result: AuditResult;
  errorMessage?: string;
  metadata?: any;
  organizationId?: string;
  departmentId?: string;
}

export enum AuditAction {
  CREATE = 'CREATE',
  UPDATE = 'UPDATE',
  DELETE = 'DELETE',
  VIEW = 'VIEW',
  LOGIN = 'LOGIN',
  LOGOUT = 'LOGOUT',
  APPROVE = 'APPROVE',
  REJECT = 'REJECT',
  TRANSFER = 'TRANSFER',
  DISPOSE = 'DISPOSE',
  SELL = 'SELL',
  REPAIR = 'REPAIR',
  DONATE = 'DONATE',
  UPLOAD = 'UPLOAD',
  DOWNLOAD = 'DOWNLOAD',
  EXPORT = 'EXPORT',
  IMPORT = 'IMPORT',
  STATE_CHANGE = 'STATE_CHANGE',
  PERMISSION_CHANGE = 'PERMISSION_CHANGE',
  CONFIGURATION_CHANGE = 'CONFIGURATION_CHANGE'
}

export enum AuditResult {
  SUCCESS = 'SUCCESS',
  FAILURE = 'FAILURE',
  PARTIAL = 'PARTIAL'
}

export interface AuditLogFilter {
  startDate?: Date;
  endDate?: Date;
  userId?: string;
  userEmail?: string;
  action?: AuditAction | AuditAction[];
  entityType?: string;
  entityId?: string;
  result?: AuditResult;
  ipAddress?: string;
  sessionId?: string;
  organizationId?: string;
  departmentId?: string;
  searchText?: string;
  page?: number;
  pageSize?: number;
  sortBy?: string;
  sortOrder?: 'asc' | 'desc';
}

export interface AuditReport {
  id?: string;
  reportType: AuditReportType;
  title: string;
  generatedBy: string;
  generatedDate: Date;
  filter: AuditLogFilter;
  data: AuditLog[];
  summary: AuditReportSummary;
  metadata?: any;
}

export enum AuditReportType {
  ACTIVITY = 'ACTIVITY',
  ENTITY_HISTORY = 'ENTITY_HISTORY',
  COMPLIANCE = 'COMPLIANCE',
  EVIDENCE_PACK = 'EVIDENCE_PACK',
  USER_ACTIVITY = 'USER_ACTIVITY',
  SYSTEM_EVENTS = 'SYSTEM_EVENTS'
}

export interface AuditReportSummary {
  totalActions: number;
  totalUsers: number;
  totalEntities: number;
  actionBreakdown: { [key: string]: number };
  userBreakdown: { [key: string]: number };
  entityTypeBreakdown: { [key: string]: number };
  successRate: number;
  failureRate: number;
  dateRange: {
    start: Date;
    end: Date;
  };
}

export interface ConflictOfInterest {
  id?: string;
  userId: string;
  userName?: string;
  userEmail?: string;
  declarationType: COIDeclarationType;
  entityType: string;
  entityId: string;
  entityName?: string;
  relationship: COIRelationship;
  description: string;
  status: COIStatus;
  declaredDate: Date;
  reviewedBy?: string;
  reviewedDate?: Date;
  reviewComments?: string;
  notes?: string;
  organizationId?: string;
}

export enum COIDeclarationType {
  FINANCIAL = 'FINANCIAL',
  PERSONAL = 'PERSONAL',
  EMPLOYMENT = 'EMPLOYMENT',
  BUSINESS = 'BUSINESS',
  GIFT = 'GIFT',
  OTHER = 'OTHER'
}

export enum COIRelationship {
  OWNER = 'OWNER',
  SHAREHOLDER = 'SHAREHOLDER',
  EMPLOYEE = 'EMPLOYEE',
  CONSULTANT = 'CONSULTANT',
  FAMILY_MEMBER = 'FAMILY_MEMBER',
  CLOSE_ASSOCIATE = 'CLOSE_ASSOCIATE',
  BUSINESS_PARTNER = 'BUSINESS_PARTNER',
  RECEIVED_GIFT = 'RECEIVED_GIFT',
  OTHER = 'OTHER'
}

export enum COIStatus {
  PENDING = 'PENDING',
  APPROVED = 'APPROVED',
  REJECTED = 'REJECTED',
  RESOLVED = 'RESOLVED',
  EXPIRED = 'EXPIRED'
}

export interface COIFilter {
  userId?: string;
  entityType?: string;
  entityId?: string;
  status?: COIStatus | COIStatus[];
  declarationType?: COIDeclarationType;
  relationship?: COIRelationship;
  startDate?: Date;
  endDate?: Date;
  reviewedBy?: string;
  organizationId?: string;
}

export interface ImmutableAuditLog {
  id?: string;
  auditLogId: string;
  hash: string;
  previousHash?: string;
  timestamp: Date;
  verified?: boolean;
  verificationDate?: Date;
}

export interface AuditChain {
  entityType: string;
  entityId: string;
  logs: ImmutableAuditLog[];
  chainIntegrity: boolean;
  firstLogHash?: string;
  lastLogHash?: string;
}

export interface AuditLogFilter {
  startDate?: Date;
  endDate?: Date;
  userId?: string;
  entityType?: string;
  entityId?: string;
  search?: string;   
 
}