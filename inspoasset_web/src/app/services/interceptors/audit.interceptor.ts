import { Injectable, Injector } from '@angular/core';
import {
  HttpInterceptor,
  HttpRequest,
  HttpHandler,
  HttpEvent,
  HttpResponse,
  HttpErrorResponse
} from '@angular/common/http';
import { Observable } from 'rxjs';
import { tap, catchError } from 'rxjs/operators';
import { AuditService } from '../audit.service';
import { AuditAction, AuditResult } from '../../models/audit-log.model';

/**
 * Audit Interceptor
 * Dedicated interceptor for comprehensive audit logging
 * Captures before/after values for update operations and handles batch operations
 */
@Injectable()
export class AuditInterceptor implements HttpInterceptor {
  private auditService: AuditService | null = null;
  private readonly SKIP_AUDIT_PATTERNS = [
    '/login',
    '/logout',
    '/signout',
    '/register',
    '/resetPassword',
    '/audit/',
    '/health',
    '/assets/', // Static assets
    '.js',
    '.css',
    '.png',
    '.jpg',
    '.gif',
    '.svg',
    '.ico'
  ];

  constructor(private injector: Injector) {}

  intercept(req: HttpRequest<any>, next: HttpHandler): Observable<HttpEvent<any>> {
    // Skip audit logging for certain endpoints
    if (this.shouldSkipAudit(req.url)) {
      return next.handle(req);
    }

    // Lazy load AuditService to avoid circular dependencies
    if (!this.auditService) {
      this.auditService = this.injector.get(AuditService);
    }

    const method = req.method;
    const url = req.url;
    const body = req.body;
    const beforeValue = this.extractBeforeValue(req, body);

    return next.handle(req).pipe(
      tap((event: HttpEvent<any>) => {
        if (event instanceof HttpResponse) {
          this.logSuccess(req, event, beforeValue);
        }
      }),
      catchError((error: HttpErrorResponse) => {
        this.logError(req, error, beforeValue);
        throw error;
      })
    );
  }

  /**
   * Check if audit logging should be skipped for this request
   */
  private shouldSkipAudit(url: string): boolean {
    return this.SKIP_AUDIT_PATTERNS.some(pattern => url.includes(pattern));
  }

  /**
   * Extract before value for update operations
   */
  private extractBeforeValue(req: HttpRequest<any>, body: any): any {
    // For PUT/PATCH operations, we might need to fetch the current value
    // For now, we'll capture what's in the request body
    if (req.method === 'PUT' || req.method === 'PATCH') {
      return body;
    }
    return null;
  }

  /**
   * Log successful HTTP operations
   */
  private logSuccess(
    req: HttpRequest<any>,
    response: HttpResponse<any>,
    beforeValue: any
  ): void {
    if (!this.auditService) return;

    try {
      const method = req.method;
      const url = req.url;
      const action = this.mapMethodToAction(method);
      const entityInfo = this.extractEntityInfo(url, method);
      const afterValue = response.body;

      // Determine if this is a batch operation
      const isBatch = Array.isArray(req.body) || Array.isArray(response.body);

      if (isBatch) {
        this.logBatchOperation(req, response, action, entityInfo);
      } else {
        this.auditService.logAction({
          action,
          entityType: entityInfo.type,
          entityId: entityInfo.id,
          entityName: entityInfo.name,
          beforeValue: beforeValue,
          afterValue: afterValue,
          result: AuditResult.SUCCESS,
          metadata: {
            method,
            url,
            statusCode: response.status,
            statusText: response.statusText
          }
        });
      }
    } catch (error) {
      // Silently fail - audit logging should never break operations
      console.error('Error in audit interceptor:', error);
    }
  }

  /**
   * Log failed HTTP operations
   */
  private logError(
    req: HttpRequest<any>,
    error: HttpErrorResponse,
    beforeValue: any
  ): void {
    if (!this.auditService) return;

    try {
      const method = req.method;
      const url = req.url;
      const action = this.mapMethodToAction(method);
      const entityInfo = this.extractEntityInfo(url, method);

      this.auditService.logAction({
        action,
        entityType: entityInfo.type,
        entityId: entityInfo.id,
        entityName: entityInfo.name,
        beforeValue: beforeValue,
        result: AuditResult.FAILURE,
        errorMessage: error.message || `HTTP ${error.status}: ${error.statusText}`,
        metadata: {
          method,
          url,
          statusCode: error.status,
          statusText: error.statusText,
          errorBody: error.error
        }
      });
    } catch (err) {
      // Silently fail
      console.error('Error logging audit failure:', err);
    }
  }

  /**
   * Log batch operations
   */
  private logBatchOperation(
    req: HttpRequest<any>,
    response: HttpResponse<any>,
    action: AuditAction,
    entityInfo: { type: string; id?: string; name?: string }
  ): void {
    if (!this.auditService) return;

    const items = Array.isArray(response.body) ? response.body : [];
    const batchSize = items.length;

    // Log batch operation summary
    this.auditService.logAction({
      action,
      entityType: entityInfo.type,
      entityId: entityInfo.id,
      entityName: entityInfo.name,
      result: AuditResult.SUCCESS,
      metadata: {
        batchOperation: true,
        batchSize,
        method: req.method,
        url: req.url
      }
    });

    // Optionally log individual items (can be disabled for performance)
    // For now, we'll just log the summary
  }

  /**
   * Map HTTP method to AuditAction
   */
  private mapMethodToAction(method: string): AuditAction {
    switch (method.toUpperCase()) {
      case 'POST':
        return AuditAction.CREATE;
      case 'PUT':
      case 'PATCH':
        return AuditAction.UPDATE;
      case 'DELETE':
        return AuditAction.DELETE;
      case 'GET':
        return AuditAction.VIEW;
      default:
        return AuditAction.VIEW;
    }
  }

  /**
   * Extract entity information from URL
   */
  private extractEntityInfo(url: string, method: string): {
    type: string;
    id?: string;
    name?: string;
  } {
    // Parse URL to extract entity type and ID
    // Example: /rest/api/v1/assets/123 -> { type: 'ASSET', id: '123' }
    // Example: /rest/api/v1/contracts -> { type: 'CONTRACT' }

    const urlParts = url.split('/');
    const apiIndex = urlParts.findIndex(part => part === 'api');

    if (apiIndex >= 0 && urlParts.length > apiIndex + 2) {
      const version = urlParts[apiIndex + 1]; // v1
      const entityType = urlParts[apiIndex + 2]; // assets, contracts, etc.
      const entityId = urlParts[apiIndex + 3]; // ID if present

      return {
        type: this.normalizeEntityType(entityType),
        id: entityId && !isNaN(Number(entityId)) ? entityId : undefined
      };
    }

    // Fallback: try to extract from URL pattern
    const entityMatch = url.match(/\/(assets|contracts|vendors|users|roles|departments|organizations)(?:\/([^\/\?]+))?/i);
    if (entityMatch) {
      return {
        type: this.normalizeEntityType(entityMatch[1]),
        id: entityMatch[2]
      };
    }

    return { type: 'UNKNOWN' };
  }

  /**
   * Normalize entity type name
   */
  private normalizeEntityType(type: string): string {
    if (!type) return 'UNKNOWN';

    // Convert plural to singular and uppercase
    const normalized = type.toUpperCase().replace(/S$/, '');

    // Map common types
    const typeMap: { [key: string]: string } = {
      'ASSET': 'ASSET',
      'CONTRACT': 'CONTRACT',
      'VENDOR': 'VENDOR',
      'USER': 'USER',
      'ROLE': 'ROLE',
      'DEPARTMENT': 'DEPARTMENT',
      'ORGANIZATION': 'ORGANIZATION',
      'INCIDENT': 'INCIDENT',
      'CASE': 'CASE',
      'AUDIT': 'AUDIT'
    };

    return typeMap[normalized] || normalized;
  }


}
