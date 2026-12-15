import { Injectable, Injector, Optional } from '@angular/core';
import { AuthService } from './auth.service';
import { AuditService } from './audit.service';
import { AuditAction, AuditResult } from '../models/audit-log.model';

/**
 * WorkflowService - Handles asset state transitions and approval workflows
 * 
 * ⚠️ IMPORTANT: The StateTransitionService/Workflow API endpoints are NOT YET IMPLEMENTED on the backend.
 * 
 * Required API Endpoints (to be implemented):
 * 
 * 1. POST /rest/api/v1/workflow/validateTransition
 *    Body: { assetId: string, fromStateId: string, toStateId: string }
 *    Returns: boolean (true if transition requires approval, false if direct transition allowed)
 * 
 * 2. GET /rest/api/v1/workflow/allowedTransitions/{assetId}
 *    Returns: Array of allowed state transitions for the asset
 * 
 * 3. POST /rest/api/v1/workflow/requestApproval
 *    Body: { assetId: string, toStateId: string, requestData: string (JSON) }
 *    Returns: Approval request object with requestId
 * 
 * 4. GET /rest/api/v1/workflow/pendingApprovals
 *    Returns: Array of pending approval requests
 * 
 * 5. POST /rest/api/v1/workflow/approve/{requestId}
 *    Body: { comments: string }
 *    Returns: Approval result
 * 
 * 6. POST /rest/api/v1/workflow/reject/{requestId}
 *    Body: { comments: string }
 *    Returns: Rejection result
 * 
 * 7. GET /rest/api/v1/workflow/approvalHistory/{assetId}
 *    Returns: Array of approval history records for the asset
 * 
 * 8. POST /rest/api/v1/assetLifecycleStatus
 *    Body: { assetId: string, toStatus: string, reason: string, documentId: string }
 *    Returns: Status change result
 * 
 * 9. GET /rest/api/v1/assetLifecycleStatus/asset/{assetId}
 *    Returns: Array of lifecycle status history for the asset
 */
@Injectable({
  providedIn: 'root'
})
export class WorkflowService {
  private auditService: AuditService | null = null;

  constructor(
    private auth: AuthService,
    @Optional() private injector?: Injector
  ) {
    // Lazy load AuditService to avoid circular dependencies
    if (this.injector) {
      try {
        this.auditService = this.injector.get(AuditService);
      } catch (error) {
        // AuditService might not be available
      }
    }
  }

  validateTransition(assetId: string, toStateId: string): Promise<boolean> {
    // Get current state from asset first
    return this.auth.queryService(`assets/${assetId}`).then((asset: any) => {
      const fromStateId = asset.assetState || null;
      return this.auth.createService('workflow/validateTransition', {
        assetId: assetId,
        fromStateId: fromStateId,
        toStateId: toStateId
      }).then((result: any) => {
        return result;
      }).catch((err: any) => {
        console.error('Workflow API not available - validateTransition endpoint missing:', err);
        // Return false to allow direct transition when API is not available
        // TODO: Remove this fallback once API is implemented
        return false;
      });
    });
  }

  getAllowedTransitions(assetId: string): Promise<any[]> {
    return this.auth.queryService(`workflow/allowedTransitions/${assetId}`).then((data: any) => {
      return data || [];
    }).catch((err: any) => {
      console.error('Workflow API not available - allowedTransitions endpoint missing:', err);
      // TODO: Remove this fallback once API is implemented
      return [];
    });
  }

  requestApproval(assetId: string, toStateId: string, requestData?: any): Promise<any> {
    return this.auth.createService('workflow/requestApproval', {
      assetId: assetId,
      toStateId: toStateId,
      requestData: requestData ? JSON.stringify(requestData) : '{}'
    }).then((result: any) => {
      // Log approval request
      if (this.auditService) {
        this.auditService.logWorkflowAction(
          AuditAction.STATE_CHANGE,
          'ASSET',
          assetId,
          undefined,
          undefined,
          `Approval requested for state transition to ${toStateId}`,
          AuditResult.SUCCESS,
          {
            toStateId,
            requestData
          }
        );
      }
      return result;
    }).catch((err: any) => {
      console.error('Workflow API not available - requestApproval endpoint missing:', err);
      // Log failed approval request
      if (this.auditService) {
        this.auditService.logWorkflowAction(
          AuditAction.STATE_CHANGE,
          'ASSET',
          assetId,
          undefined,
          undefined,
          `Approval request failed: ${err.message}`,
          AuditResult.FAILURE,
          {
            toStateId,
            error: err.message
          }
        );
      }
      throw err; // Re-throw to let caller handle the error
    });
  }

  getPendingApprovals(): Promise<any[]> {
    return this.auth.queryService('workflow/pendingApprovals').then((data: any) => {
      return data || [];
    }).catch((err: any) => {
      console.error('Workflow API not available - pendingApprovals endpoint missing:', err);
      // TODO: Remove this fallback once API is implemented
      return [];
    });
  }

  approveRequest(requestId: string, comments?: string): Promise<any> {
    return this.auth.createService(`workflow/approve/${requestId}`, {
      comments: comments || ''
    }).then((result: any) => {
      // Log approval action
      if (this.auditService && result) {
        const assetId = result.assetId || result.entityId;
        this.auditService.logWorkflowAction(
          AuditAction.APPROVE,
          result.entityType || 'ASSET',
          assetId,
          result.entityName,
          undefined,
          comments,
          AuditResult.SUCCESS,
          {
            requestId,
            approvedState: result.toStateId || result.toStatus
          }
        );
      }
      return result;
    });
  }

  rejectRequest(requestId: string, comments?: string): Promise<any> {
    return this.auth.createService(`workflow/reject/${requestId}`, {
      comments: comments || ''
    }).then((result: any) => {
      // Log rejection action
      if (this.auditService && result) {
        const assetId = result.assetId || result.entityId;
        this.auditService.logWorkflowAction(
          AuditAction.REJECT,
          result.entityType || 'ASSET',
          assetId,
          result.entityName,
          undefined,
          comments,
          AuditResult.SUCCESS,
          {
            requestId,
            rejectedState: result.toStateId || result.toStatus
          }
        );
      }
      return result;
    });
  }

  getApprovalHistory(assetId: string): Promise<any[]> {
    return this.auth.queryService(`workflow/approvalHistory/${assetId}`).then((data: any) => {
      return data || [];
    }).catch((err: any) => {
      console.error('Workflow API not available - approvalHistory endpoint missing:', err);
      // TODO: Remove this fallback once API is implemented
      return [];
    });
  }

  /**
   * Log state transition (for use in components)
   */
  logStateTransition(
    entityType: string,
    entityId: string,
    fromState: string,
    toState: string,
    reason?: string,
    result: AuditResult = AuditResult.SUCCESS
  ): void {
    if (this.auditService) {
      this.auditService.logWorkflowAction(
        AuditAction.STATE_CHANGE,
        entityType,
        entityId,
        undefined,
        undefined,
        reason || `State changed from ${fromState} to ${toState}`,
        result,
        {
          fromState,
          toState
        }
      );
    }
  }

}
