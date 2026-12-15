import { Injectable } from '@angular/core';
import { AuthService } from './auth.service';
import { AuditLog, AuditLogFilter, AuditAction, AuditResult } from '../models/audit-log.model';


/**
 * Audit Service
 * Core service for logging all system actions and operations
 */
@Injectable({
  providedIn: 'root'
})
export class AuditService {
  private readonly AUDIT_ENDPOINT = 'audit/log';
  // private readonly AUDIT_LOGS_ENDPOINT = 'audit/logs';
  private readonly AUDIT_LOGS_ENDPOINT = 'audit/logs/page';
  private readonly AUDIT_EXPORT_ENDPOINT = 'audit/export';
   private readonly USER_LIST_ENDPOINT = 'users/list';
rowData: any[] = [];
  masterData: any = {};
  showModal = false;
  editMode = false;
  selectedRow: any = null;
  viewRow: any = null;
  filteredData: any[] = [];
  searchText = '';
  currentPage = 1;
  pageSize = 10;
  totalItems = 0;
  rowToDelete: any = null;
  deleting = false;
  formSubmitAttempted = false;

  constructor(private authService: AuthService) {}

  /**
   * Core method to log any action
   * @param auditLog Audit log data
   * @returns Promise with audit log result
   */
  async logAction(auditLog: Partial<AuditLog>): Promise<any> {
    try {
      // Get user context from localStorage
      const user = this.getUserContext();
      const sessionId = this.getSessionId();

      const fullAuditLog: AuditLog = {
        userId: auditLog.userId || user?.userId || 'unknown',
        userName: auditLog.userName || user?.userName || 'unknown',
        userEmail: auditLog.userEmail || user?.userEmail || 'unknown',
        action: auditLog.action || AuditAction.VIEW,
        entityType: auditLog.entityType || 'unknown',
        entityId: auditLog.entityId,
        entityName: auditLog.entityName,
        timestamp: auditLog.timestamp || new Date(),
        ipAddress: auditLog.ipAddress,
        userAgent: auditLog.userAgent || navigator.userAgent,
        sessionId: auditLog.sessionId || sessionId,
        beforeValue: auditLog.beforeValue,
        afterValue: auditLog.afterValue,
        result: auditLog.result || AuditResult.SUCCESS,
        errorMessage: auditLog.errorMessage,
        metadata: auditLog.metadata,
        organizationId: auditLog.organizationId || user?.organizationId,
        departmentId: auditLog.departmentId || user?.departmentId
      };

      // Log asynchronously - don't block the main operation
      this.authService.createService(this.AUDIT_ENDPOINT, fullAuditLog)
        .then(() => {
          // Successfully logged
        })
        .catch((error) => {
          // Log error but don't throw - audit failures shouldn't break operations
          console.error('Audit logging failed:', error);
        });

      return Promise.resolve(fullAuditLog);
    } catch (error) {
      // Silently fail - audit logging should never break operations
      console.error('Audit logging error:', error);
      return Promise.resolve(null);
    }
  }

  /**
   * Specialized method for asset operations
   * @param action Action type
   * @param entityId Asset ID
   * @param entityName Asset name
   * @param beforeValue Previous value
   * @param afterValue New value
   * @param result Operation result
   * @param metadata Additional metadata
   */
  async logAssetOperation(
    action: AuditAction,
    entityId: string,
    entityName?: string,
    beforeValue?: any,
    afterValue?: any,
    result: AuditResult = AuditResult.SUCCESS,
    metadata?: any
  ): Promise<void> {
    await this.logAction({
      action,
      entityType: 'ASSET',
      entityId,
      entityName,
      beforeValue,
      afterValue,
      result,
      metadata
    });
  }

  /**
   * Log user-related actions
   * @param action Action type
   * @param entityId User ID
   * @param entityName User name
   * @param beforeValue Previous value
   * @param afterValue New value
   * @param result Operation result
   * @param metadata Additional metadata
   */
  async logUserAction(
    action: AuditAction,
    entityId: string,
    entityName?: string,
    beforeValue?: any,
    afterValue?: any,
    result: AuditResult = AuditResult.SUCCESS,
    metadata?: any
  ): Promise<void> {
    await this.logAction({
      action,
      entityType: 'USER',
      entityId,
      entityName,
      beforeValue,
      afterValue,
      result,
      metadata
    });
  }

  /**
   * Log workflow/approval actions
   * @param action Action type (APPROVE, REJECT, etc.)
   * @param entityType Entity type
   * @param entityId Entity ID
   * @param entityName Entity name
   * @param approverId Approver user ID
   * @param comments Approval comments
   * @param result Operation result
   * @param metadata Additional metadata
   */
  async logWorkflowAction(
    action: AuditAction,
    entityType: string,
    entityId: string,
    entityName?: string,
    approverId?: string,
    comments?: string,
    result: AuditResult = AuditResult.SUCCESS,
    metadata?: any
  ): Promise<void> {
    await this.logAction({
      action,
      entityType,
      entityId,
      entityName,
      result,
      metadata: {
        ...metadata,
        approverId,
        comments
      }
    });
  }

  /**
   * Query audit logs with filters
   * @param filter Filter criteria
   * @returns Promise with audit logs array
   */
  // async queryAuditLogs(filter: AuditLogFilter): Promise<AuditLog[]> {
  //   try {
  //     const queryParams = this.buildQueryParams(filter);
  //     const endpoint = `${this.AUDIT_LOGS_ENDPOINT}?${queryParams}`;

  //     const response = await this.authService.queryService(endpoint);
  //     const raw = this.normalizeAuditLogsResponse(response);
  //     return this.normalizeAuditLogTimestamps(raw);
  //   } catch (error) {
  //     console.error('Error querying audit logs:', error);
  //     return [];
  //   }
  // }




async queryAuditLogs(filter: AuditLogFilter): Promise<any> {
  try {
    const payload = {
      startDate: filter.startDate ? new Date(filter.startDate).toISOString() : null,
      endDate: filter.endDate ? new Date(filter.endDate).toISOString() : null,
      userId: filter.userId || null,
      action: filter.action || null,
      entityType: filter.entityType || null,
      entityId: filter.entityId || null,
      search: filter.search || null,
      page: filter.page ?? 1,
      pageSize: filter.pageSize ?? 10
    };

    const response = await this.authService.createService('audit/logs/page', payload);
    return response; // whole page object: content, totalElements, totalPages, etc.
  } catch (error) {
    console.error('Error querying audit logs:', error);
    return { content: [], totalElements: 0, totalPages: 0 };
  }
}
  /**
   * Extract audit logs array from API response (handles { data: [...] }, { content: [...] }, or raw array)
   */
  private normalizeAuditLogsResponse(response: any): AuditLog[] {
    if (!response) return [];
    if (Array.isArray(response)) return response;
    if (response.data != null && Array.isArray(response.data)) return response.data;
    if (response.content != null && Array.isArray(response.content)) return response.content;
    if (response.logs != null && Array.isArray(response.logs)) return response.logs;
    if (response.auditLogs != null && Array.isArray(response.auditLogs)) return response.auditLogs;
    return [];
  }

  /**
   * Ensure timestamp is a Date for each log (API may return ISO string)
   */
  private normalizeAuditLogTimestamps(logs: any[]): AuditLog[] {
    return (logs || []).map(log => {
      if (log && log.timestamp && !(log.timestamp instanceof Date)) {
        const d = new Date(log.timestamp);
        return { ...log, timestamp: isNaN(d.getTime()) ? log.timestamp : d };
      }
      return log;
    });
  }

  /**
   * Get single audit log by ID
   * @param logId Audit log ID
   * @returns Promise with audit log
   */
  // async getAuditLog(logId: string): Promise<AuditLog | null> {
  //   try {
  //     const endpoint = `${this.AUDIT_LOGS_ENDPOINT}/${logId}`;
  //     const response = await this.authService.queryService(endpoint);
  //     return response as AuditLog;
  //   } catch (error) {
  //     console.error('Error getting audit log:', error);
  //     return null;
  //   }
  // }
loadData(): void {
  const payload = {
    page: this.currentPage - 1,
    size: this.pageSize,
    search: this.searchText || ''
  };

  this.authService.createService('audit/logs/page', payload).then((data: any) => {
    if (data) {
      this.rowData = data.content || [];
      this.filteredData = this.rowData;
      this.totalItems = data.totalElements || 0;
    } else {
      this.rowData = [];
      this.filteredData = [];
      this.totalItems = 0;
    }
  }).catch(() => {
    this.rowData = [];
    this.filteredData = [];
    this.totalItems = 0;
  });
}
  /**
   * Export audit logs to CSV/Excel
   * @param filter Filter criteria
   * @param format Export format ('csv' or 'excel')
   * @returns Promise with export data
   */
  async exportAuditLogs(filter: AuditLogFilter, format: 'csv' | 'excel' = 'excel'): Promise<any> {
    try {
      const exportData = {
        filter,
        format
      };
      const response = await this.authService.createService(this.AUDIT_EXPORT_ENDPOINT, exportData);
      return response;
    } catch (error) {
      console.error('Error exporting audit logs:', error);
      throw error;
    }
  }

  /**
   * Get user context from localStorage
   * @returns User context object
   */
  private getUserContext(): any {
    try {
      const userStr = localStorage.getItem('astarax_user') || localStorage.getItem('asatrax_user');
      if (userStr) {
        return JSON.parse(userStr);
      }
    } catch (error) {
      console.error('Error parsing user context:', error);
    }
    return null;
  }

  /**
   * Get session ID from localStorage or generate one
   * @returns Session ID
   */
  private getSessionId(): string {
    let sessionId = sessionStorage.getItem('audit_session_id');
    if (!sessionId) {
      sessionId = this.generateSessionId();
      sessionStorage.setItem('audit_session_id', sessionId);
    }
    return sessionId;
  }

  /**
   * Generate a unique session ID
   * @returns Session ID string
   */
  private generateSessionId(): string {
    return `session_${Date.now()}_${Math.random().toString(36).substr(2, 9)}`;
  }

  /**
   * Build query parameters from filter
   * @param filter Filter object
   * @returns Query string
   */
  private buildQueryParams(filter: AuditLogFilter): string {
    const params: string[] = [];

    if (filter.startDate) {
      params.push(`startDate=${encodeURIComponent(filter.startDate.toISOString())}`);
    }
    if (filter.endDate) {
      params.push(`endDate=${encodeURIComponent(filter.endDate.toISOString())}`);
    }
    if (filter.userId) {
      params.push(`userId=${encodeURIComponent(filter.userId)}`);
    }
    if (filter.userEmail) {
      params.push(`userEmail=${encodeURIComponent(filter.userEmail)}`);
    }
    if (filter.action) {
      const actions = Array.isArray(filter.action) ? filter.action : [filter.action];
      params.push(`action=${encodeURIComponent(actions.join(','))}`);
    }
    if (filter.entityType) {
      params.push(`entityType=${encodeURIComponent(filter.entityType)}`);
    }
    if (filter.entityId) {
      params.push(`entityId=${encodeURIComponent(filter.entityId)}`);
    }
    if (filter.result) {
      params.push(`result=${encodeURIComponent(filter.result)}`);
    }
    if (filter.ipAddress) {
      params.push(`ipAddress=${encodeURIComponent(filter.ipAddress)}`);
    }
    if (filter.sessionId) {
      params.push(`sessionId=${encodeURIComponent(filter.sessionId)}`);
    }
    if (filter.organizationId) {
      params.push(`organizationId=${encodeURIComponent(filter.organizationId)}`);
    }
    if (filter.departmentId) {
      params.push(`departmentId=${encodeURIComponent(filter.departmentId)}`);
    }
    if (filter.searchText) {
      params.push(`searchText=${encodeURIComponent(filter.searchText)}`);
    }
    if (filter.page !== undefined) {
      params.push(`page=${filter.page}`);
    }
    if (filter.pageSize !== undefined) {
      params.push(`pageSize=${filter.pageSize}`);
    }
    if (filter.sortBy) {
      params.push(`sortBy=${encodeURIComponent(filter.sortBy)}`);
    }
    if (filter.sortOrder) {
      params.push(`sortOrder=${encodeURIComponent(filter.sortOrder)}`);
    }

    return params.join('&');
  }

   async getUserList(): Promise<any> {
    try {

      const response = await this.authService.queryService(this.USER_LIST_ENDPOINT);
      return response;
    } catch (error) {
      console.error('Error exporting audit logs:', error);
      throw error;
    }
  }
}
