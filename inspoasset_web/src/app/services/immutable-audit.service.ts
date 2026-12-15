import { Injectable } from '@angular/core';
import { AuthService } from './auth.service';
import { AuditService } from './audit.service';
import { AuditLog, ImmutableAuditLog, AuditChain } from '../models/audit-log.model';

/**
 * Immutable Audit Service
 * Handles creation and verification of immutable audit logs with cryptographic hashing
 */
@Injectable({
  providedIn: 'root'
})
export class ImmutableAuditService {
  private readonly IMMUTABLE_ENDPOINT = 'audit/immutable';
  private readonly VERIFY_ENDPOINT = 'audit/verify';
  private readonly CHAIN_ENDPOINT = 'audit/chain';

  constructor(
    private authService: AuthService,
    private auditService: AuditService
  ) {}

  /**
   * Create an immutable audit log with cryptographic hash
   * This creates a write-once log entry that cannot be modified
   * @param auditLog Audit log to make immutable
   * @returns Promise with immutable audit log
   */
  async createImmutableLog(auditLog: AuditLog): Promise<ImmutableAuditLog | null> {
    try {
      // First create the regular audit log
      const regularLog = await this.auditService.logAction(auditLog);
      
      if (!regularLog || !regularLog.id) {
        console.error('Failed to create regular audit log');
        return null;
      }

      // Then create the immutable version with hash
      const immutableData = {
        auditLogId: regularLog.id,
        timestamp: new Date()
      };

      const response = await this.authService.createService(this.IMMUTABLE_ENDPOINT, immutableData);
      
      if (response && response.code === '0000') {
        return response.data || response;
      }
      
      return null;
    } catch (error) {
      console.error('Error creating immutable audit log:', error);
      return null;
    }
  }

  /**
   * Verify the integrity of an immutable audit log
   * Checks if the log has been tampered with by verifying the hash
   * @param logId Immutable audit log ID
   * @returns Promise with verification result
   */
  async verifyLogIntegrity(logId: string): Promise<{ verified: boolean; message?: string }> {
    try {
      const endpoint = `${this.VERIFY_ENDPOINT}/${logId}`;
      const response = await this.authService.queryService(endpoint);
      
      if (response) {
        return {
          verified: response.verified === true,
          message: response.message
        };
      }
      
      return { verified: false, message: 'Verification failed' };
    } catch (error) {
      console.error('Error verifying log integrity:', error);
      return { verified: false, message: 'Verification error occurred' };
    }
  }

  /**
   * Get the audit chain for an entity
   * Returns all immutable logs in sequence with integrity verification
   * @param entityType Type of entity (e.g., 'ASSET', 'CONTRACT')
   * @param entityId Entity ID
   * @returns Promise with audit chain
   */
  async getAuditChain(entityType: string, entityId: string): Promise<AuditChain | null> {
    try {
      const endpoint = `${this.CHAIN_ENDPOINT}/${entityType}/${entityId}`;
      const response = await this.authService.queryService(endpoint);
      
      if (response) {
        return {
          entityType,
          entityId,
          logs: response.logs || [],
          chainIntegrity: response.chainIntegrity === true,
          firstLogHash: response.firstLogHash,
          lastLogHash: response.lastLogHash
        };
      }
      
      return {
        entityType,
        entityId,
        logs: [],
        chainIntegrity: false
      };
    } catch (error) {
      console.error('Error getting audit chain:', error);
      return {
        entityType,
        entityId,
        logs: [],
        chainIntegrity: false
      };
    }
  }

  /**
   * Create immutable log for a critical operation
   * Use this for operations that require tamper-proof logging
   * @param auditLog Audit log data
   * @param critical Whether this is a critical operation
   * @returns Promise with immutable log
   */
  async logCriticalOperation(
    auditLog: Partial<AuditLog>,
    critical: boolean = true
  ): Promise<ImmutableAuditLog | null> {
    if (!critical) {
      // For non-critical operations, use regular audit logging
      await this.auditService.logAction(auditLog);
      return null;
    }

    // For critical operations, create immutable log
    const fullAuditLog: AuditLog = {
      userId: auditLog.userId || 'unknown',
      userName: auditLog.userName || 'unknown',
      userEmail: auditLog.userEmail || 'unknown',
      action: auditLog.action!,
      entityType: auditLog.entityType || 'unknown',
      entityId: auditLog.entityId,
      entityName: auditLog.entityName,
      timestamp: auditLog.timestamp || new Date(),
      ipAddress: auditLog.ipAddress,
      userAgent: auditLog.userAgent,
      sessionId: auditLog.sessionId,
      beforeValue: auditLog.beforeValue,
      afterValue: auditLog.afterValue,
      result: auditLog.result!,
      errorMessage: auditLog.errorMessage,
      metadata: {
        ...auditLog.metadata,
        critical: true
      }
    };

    return await this.createImmutableLog(fullAuditLog);
  }

  /**
   * Verify the entire audit chain for an entity
   * @param entityType Type of entity
   * @param entityId Entity ID
   * @returns Promise with verification result
   */
  async verifyAuditChain(entityType: string, entityId: string): Promise<{
    verified: boolean;
    chainIntegrity: boolean;
    totalLogs: number;
    verifiedLogs: number;
    message?: string;
  }> {
    try {
      const chain = await this.getAuditChain(entityType, entityId);
      
      if (!chain || chain.logs.length === 0) {
        return {
          verified: false,
          chainIntegrity: false,
          totalLogs: 0,
          verifiedLogs: 0,
          message: 'No audit chain found'
        };
      }

      // Verify each log in the chain
      let verifiedCount = 0;
      for (const log of chain.logs) {
        if (log.id) {
          const verification = await this.verifyLogIntegrity(log.id);
          if (verification.verified) {
            verifiedCount++;
          }
        }
      }

      const allVerified = verifiedCount === chain.logs.length;
      const chainIntact = chain.chainIntegrity && allVerified;

      return {
        verified: chainIntact,
        chainIntegrity: chainIntact,
        totalLogs: chain.logs.length,
        verifiedLogs: verifiedCount,
        message: chainIntact 
          ? 'All logs verified and chain integrity confirmed'
          : `Only ${verifiedCount} of ${chain.logs.length} logs verified`
      };
    } catch (error) {
      console.error('Error verifying audit chain:', error);
      return {
        verified: false,
        chainIntegrity: false,
        totalLogs: 0,
        verifiedLogs: 0,
        message: 'Error during verification'
      };
    }
  }
}
