import { Injectable } from '@angular/core';
import { AuthService } from './auth.service';
import { AuditService } from './audit.service';
import {
  ConflictOfInterest,
  COIFilter,
  COIDeclarationType,
  COIRelationship,
  COIStatus
} from '../models/audit-log.model';
import { AuditAction, AuditResult } from '../models/audit-log.model';

/**
 * Conflict of Interest Service
 * Handles COI declarations, reviews, and conflict checking
 */
@Injectable({
  providedIn: 'root'
})
export class ConflictOfInterestService {
  private readonly COI_DECLARE_ENDPOINT = 'conflict-of-interest/declare';
  private readonly COI_USER_ENDPOINT = 'conflict-of-interest/user';
  private readonly COI_CHECK_ENDPOINT = 'conflict-of-interest/check';
  private readonly COI_REVIEW_ENDPOINT = 'conflict-of-interest/review';
  private readonly COI_PENDING_ENDPOINT = 'conflict-of-interest/pending';
  private readonly COI_HISTORY_ENDPOINT = 'conflict-of-interest/history';

  constructor(
    private authService: AuthService,
    private auditService: AuditService
  ) {}

  /**
   * Submit a COI declaration.
   * @param declaration COI declaration data
   * @returns Promise with declaration result or null
   */

  async declareConflict(declaration: Partial<ConflictOfInterest>): Promise<ConflictOfInterest | null> {
    try {
      const user = this.getUserContext();
      const descriptionTrimmed = (declaration.description ?? '').toString().trim();

      const fullDeclaration: Partial<ConflictOfInterest> = {
        userId: declaration.userId || user?.userId || 'unknown',
        userName: declaration.userName || user?.userName || 'unknown',
        userEmail: declaration.userEmail || user?.userEmail || 'unknown',
        declarationType: declaration.declarationType!,
        entityType: declaration.entityType!,
        entityId: declaration.entityId!,
        entityName: declaration.entityName,
        relationship: declaration.relationship!,
        description: descriptionTrimmed,
        status: COIStatus.PENDING,
        declaredDate: new Date(),
        notes: declaration.notes,
        organizationId: declaration.organizationId || user?.organizationId
      };

      const response = await this.authService.createService(this.COI_DECLARE_ENDPOINT, fullDeclaration);

      if (response != null) {
        const coi = (typeof response === 'object' && response !== null ? response : {}) as ConflictOfInterest;
        
        // Log audit
        await this.auditService.logAction({
          action: AuditAction.CREATE,
          entityType: 'CONFLICT_OF_INTEREST',
          entityId: coi['id'],
          entityName: `${declaration.entityType} - ${declaration.entityName}`,
          result: AuditResult.SUCCESS,
          metadata: {
            declarationType: declaration.declarationType,
            relationship: declaration.relationship,
            entityType: declaration.entityType,
            entityId: declaration.entityId
          }
        });

        return coi;
      }
      
      return null;
    } catch (error) {
      console.error('Error declaring conflict of interest:', error);
      throw error;
    }
  }

  /**
   * Get all conflicts for a user
   * @param userId User ID
   * @returns Promise with conflicts array
   */
  async getUserConflicts(userId: string): Promise<ConflictOfInterest[]> {
    try {
      const endpoint = `${this.COI_USER_ENDPOINT}/${userId}`;
      const response = await this.authService.queryService(endpoint);
      return Array.isArray(response) ? response : [];
    } catch (error) {
      console.error('Error getting user conflicts:', error);
      return [];
    }
  }

  /**
   * Check if user has a conflict with an entity
   * @param userId User ID
   * @param entityType Entity type
   * @param entityId Entity ID
   * @returns Promise with conflict check result
   */
  async checkConflict(
    userId: string,
    entityType: string,
    entityId: string
  ): Promise<{ hasConflict: boolean; conflicts: ConflictOfInterest[] }> {
    try {
      const response = await this.authService.queryService(
        `${this.COI_CHECK_ENDPOINT}?userId=${userId}&entityType=${entityType}&entityId=${entityId}`
      );
      
      // if (response) {
      //   return {
      //     hasConflict: response.hasConflict === true,
      //     conflicts: Array.isArray(response.conflicts) ? response.conflicts : []
      //   };
      // }
      
      return { hasConflict: false, conflicts: [] };
    } catch (error) {
      console.error('Error checking conflict:', error);
      return { hasConflict: false, conflicts: [] };
    }
  }

  /**
   * Review a COI declaration (admin only)
   * @param coiId COI declaration ID
   * @param status Review status (APPROVED, REJECTED, RESOLVED)
   * @param reviewComments Review comments
   * @returns Promise with review result
   */
  async reviewConflict(
    coiId: string,
    status: COIStatus,
    reviewComments?: string
  ): Promise<ConflictOfInterest | null> {
    try {
      const user = this.getUserContext();
      
      const reviewData = {
        status,
        reviewedBy: user?.userId || 'unknown',
        reviewedDate: new Date(),
        reviewComments
      };

      const endpoint = `${this.COI_REVIEW_ENDPOINT}/${coiId}`;
      const response = await this.authService.createService(endpoint, reviewData);
      
      if (response) {
        const coi = response;
        
        // Log audit
        await this.auditService.logAction({
          action: AuditAction.UPDATE,
          entityType: 'CONFLICT_OF_INTEREST',
          entityId: coiId,
          result: AuditResult.SUCCESS,                      
          metadata: {
            reviewStatus: status,
            reviewedBy: user?.userId,
            reviewComments
          }
        });

        return coi as ConflictOfInterest;
      }
      
      return null;
    } catch (error) {
      console.error('Error reviewing conflict:', error);
      throw error;
    }
  }

  /**
   * Get pending COI reviews (admin only)
   * @returns Promise with pending reviews array
   */
  async getPendingReviews(): Promise<ConflictOfInterest[]> {
    try {
      const response = await this.authService.queryService(this.COI_PENDING_ENDPOINT);
      return Array.isArray(response) ? response : [];
    } catch (error) {
      console.error('Error getting pending reviews:', error);
      return [];
    }
  }

  /**
   * Get COI history for a user or entity
   * @param filter Filter criteria
   * @returns Promise with COI history array
   */
  async getConflictHistory(filter: COIFilter): Promise<ConflictOfInterest[]> {
    try {
      const queryParams = this.buildQueryParams(filter);
      const endpoint = `${this.COI_HISTORY_ENDPOINT}?${queryParams}`;
      const response = await this.authService.queryService(endpoint);
      return Array.isArray(response) ? response : [];
    } catch (error) {
      console.error('Error getting conflict history:', error);
      return [];
    }
  }

  /**
   * Check if current user has conflict with entity (convenience method)
   * @param entityType Entity type
   * @param entityId Entity ID
   * @returns Promise with conflict check result
   */
  async checkCurrentUserConflict(
    entityType: string,
    entityId: string
  ): Promise<{ hasConflict: boolean; conflicts: ConflictOfInterest[] }> {
    const user = this.getUserContext();
    if (!user || !user.userId) {
      return { hasConflict: false, conflicts: [] };
    }
    
    return await this.checkConflict(user.userId, entityType, entityId);
  }

  /**
   * Get active conflicts (not resolved or expired)
   * @param userId User ID
   * @returns Promise with active conflicts array
   */
  async getActiveConflicts(userId: string): Promise<ConflictOfInterest[]> {
    const allConflicts = await this.getUserConflicts(userId);
    return allConflicts.filter(
      coi => coi.status === COIStatus.PENDING || coi.status === COIStatus.APPROVED
    );
  }

  /**
   * Get user context from localStorage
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
   * Build query parameters from filter
   */
  private buildQueryParams(filter: COIFilter): string {
    const params: string[] = [];

    if (filter.userId) {
      params.push(`userId=${encodeURIComponent(filter.userId)}`);
    }
    if (filter.entityType) {
      params.push(`entityType=${encodeURIComponent(filter.entityType)}`);
    }
    if (filter.entityId) {
      params.push(`entityId=${encodeURIComponent(filter.entityId)}`);
    }
    if (filter.status) {
      const statuses = Array.isArray(filter.status) ? filter.status : [filter.status];
      params.push(`status=${encodeURIComponent(statuses.join(','))}`);
    }
    if (filter.declarationType) {
      params.push(`declarationType=${encodeURIComponent(filter.declarationType)}`);
    }
    if (filter.relationship) {
      params.push(`relationship=${encodeURIComponent(filter.relationship)}`);
    }
    if (filter.startDate) {
      params.push(`startDate=${encodeURIComponent(filter.startDate.toISOString())}`);
    }
    if (filter.endDate) {
      params.push(`endDate=${encodeURIComponent(filter.endDate.toISOString())}`);
    }
    if (filter.reviewedBy) {
      params.push(`reviewedBy=${encodeURIComponent(filter.reviewedBy)}`);
    }
    if (filter.organizationId) {
      params.push(`organizationId=${encodeURIComponent(filter.organizationId)}`);
    }

    return params.join('&');
  }
}
