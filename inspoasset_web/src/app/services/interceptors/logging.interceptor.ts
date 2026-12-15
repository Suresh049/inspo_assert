import { HttpErrorResponse } from '@angular/common/http';
import { finalize, tap, catchError } from 'rxjs/operators';
import { Injectable, Injector } from '@angular/core';
import { HttpInterceptor, HttpRequest, HttpHandler, HttpResponse } from '@angular/common/http';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { Router } from '@angular/router';
import Swal from 'sweetalert2';
import { LogService } from '../logging.service';
import { AuthService } from '../auth.service';
import { AuditService } from '../audit.service';
import { AuditAction, AuditResult } from '../../models/audit-log.model';
import { throwError } from 'rxjs';
@Injectable({
  providedIn:'root'
})
export class LoggingInterceptor implements HttpInterceptor {
  private auditService: AuditService | null = null;
  private isSessionExpiryHandling = false;

  constructor(
    private log: LogService,
    private modalService: NgbModal,
    private injector: Injector
  ) {}

  intercept(req: HttpRequest<any>, next: HttpHandler) {
    const started = Date.now();
    let status: string;

    // Lazy load AuditService to avoid circular dependencies
    if (!this.auditService) {
      try {
        this.auditService = this.injector.get(AuditService);
      } catch (error) {
        // AuditService might not be available, continue without audit logging
      }
    }

    // Capture request details for audit logging
    const requestMethod = req.method;
    const requestUrl = req.url;
    const requestBody = req.body;
    const userAgent = navigator.userAgent;
    const shouldAudit = this.shouldAuditRequest(requestUrl, requestMethod);

    // extend server response observable with logging
    return next.handle(req).pipe(
      tap(
        // Succeeds when there is a response; ignore other events
        event => {

         if(event instanceof HttpResponse){
            // console.log(event.status);
            // console.log(event.statusText);

            // Log audit for non-GET operations
            if (shouldAudit && this.auditService && requestMethod !== 'GET') {
              this.logAuditRequest(req, event, requestBody, AuditResult.SUCCESS);
            }
         }



        }
      ),
      catchError((error: HttpErrorResponse) => {
        if(error instanceof HttpErrorResponse){
          // console.log(error.status);
          // Only dismiss modals for auth/session failures — not expected errors like 404
          if (error.status === 401 || error.status === 403 || error.status === 504) {
            this.modalService.dismissAll();
          }

          // Handle 401/403 - session invalid or forbidden (skip when user is signing out)
          const isLogoutRequest = req.url.includes('signout') || req.url.includes('logout');
          const authService = this.injector.get(AuthService);
          const signOutInProgress = authService?.isSignOutInProgress?.() ?? false;
          const hasSession = !!localStorage.getItem('asatrax_token');
          const isPublicAuthRequest = this.isPublicAuthEndpoint(requestUrl);

          if (
            (error.status === 401 || error.status === 403) &&
            !isLogoutRequest &&
            !signOutInProgress
          ) {
            const router = this.injector.get(Router);
            const language = localStorage.getItem('asatrax_user_language') || 'en';
            const isPublicRoute = this.isPublicAuthRoute(router.url);

            // Public password/registration flows handle their own errors (e.g. invalid activation token).
            if (isPublicAuthRequest || (isPublicRoute && !hasSession)) {
              return throwError(() => error);
            }

            this.handleSessionExpired({
              authService,
              shouldCallLogout: hasSession && !isPublicRoute,
              onRedirect: () => {
                localStorage.clear();
                router.navigate([`/${language}/login`]);
              }
            });
          }
          // Handle 504 Gateway Timeout
          else if(error.status == 504){
            const router = this.injector.get(Router);
            const language = localStorage.getItem('asatrax_user_language') || 'en';
            this.handleSessionExpired({
              shouldCallLogout: false,
              icon: 'info',
              onRedirect: () => {
                localStorage.clear();
                router.navigate([`/${language}/login`]);
              }
            });
          }
        }
        return throwError(() => error);
      }),
      // Log when response observable either completes or errors
      finalize(() => {
        const elapsed = Date.now() - started;
        const url = req.urlWithParams.replace(new RegExp('^//|^.*?:(//)?', 'gi'), '');
        // this.log.add({ url, status, elapsed, fullUrl: req.urlWithParams });
      })
    );
  }

  /**
   * Unauthenticated registration / password-setup APIs may return 401/403 for invalid tokens.
   * Those responses must not trigger server signout.
   */
  private isPublicAuthEndpoint(url: string): boolean {
    const publicPatterns = [
      '/login',
      '/register',
      '/resetPassword',
      '/savePassword',
      '/userConfirm',
      '/validateToken/',
      '/validate_user_actiation_token',
      '/validate_reset_password_token',
      '/resendRegistrationToken',
      '/generate-otp',
      '/validate-otp',
    ];

    return publicPatterns.some((pattern) => url.includes(pattern));
  }

  /**
   * Routes that are used before login; session-expiry handling should not call signout.
   */
  private isPublicAuthRoute(url: string): boolean {
    const publicRoutePatterns = [
      '/createPassword',
      '/reset-password',
      '/forgot-password',
      '/resendActivationLink',
      '/resendActivation',
      '/password-setup',
      '/register',
      '/login',
    ];

    return publicRoutePatterns.some((pattern) => url.includes(pattern));
  }

  /**
   * Check if request should be audited
   */
  private shouldAuditRequest(url: string, method: string): boolean {
    // Skip audit for login/logout, health checks, and static assets
    const skipPatterns = [
      '/login',
      '/logout',
      '/signout',
      '/register',
      '/resetPassword',
      '/audit/',
      '/health',
      '/assets/',
      '.js',
      '.css',
      '.png',
      '.jpg',
      '.gif',
      '.svg',
      '.ico'
    ];

    if (skipPatterns.some(pattern => url.includes(pattern))) {
      return false;
    }

    // Only audit non-GET operations (GET is handled separately if needed)
    return method !== 'GET' || url.includes('/audit/');
  }

  /**
   * Log audit request
   */
  private logAuditRequest(
    req: HttpRequest<any>,
    response: HttpResponse<any>,
    requestBody: any,
    result: AuditResult
  ): void {
    if (!this.auditService) return;

    try {
      const method = req.method;
      const url = req.url;
      const action = this.mapMethodToAction(method);
      const entityInfo = this.extractEntityInfo(url);

      this.auditService.logAction({
        action,
        entityType: entityInfo.type,
        entityId: entityInfo.id,
        entityName: entityInfo.name,
        beforeValue: method === 'PUT' || method === 'PATCH' ? requestBody : undefined,
        afterValue: response.body,
        result,
        ipAddress: undefined, // Will be captured by backend
        userAgent: navigator.userAgent,
        metadata: {
          method,
          url,
          statusCode: response.status,
          statusText: response.statusText
        }
      });
    } catch (error) {
      // Silently fail - audit logging should never break operations
      console.error('Error in audit logging:', error);
    }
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
  private extractEntityInfo(url: string): {
    type: string;
    id?: string;
    name?: string;
  } {
    const urlParts = url.split('/');
    const apiIndex = urlParts.findIndex(part => part === 'api');

    if (apiIndex >= 0 && urlParts.length > apiIndex + 2) {
      const entityType = urlParts[apiIndex + 2];
      const entityId = urlParts[apiIndex + 3];

      return {
        type: this.normalizeEntityType(entityType),
        id: entityId && !isNaN(Number(entityId)) ? entityId : undefined
      };
    }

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

    const normalized = type.toUpperCase().replace(/S$/, '');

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

  private handleSessionExpired({
    authService,
    shouldCallLogout,
    onRedirect,
    icon = 'warning'
  }: {
    authService?: AuthService;
    shouldCallLogout: boolean;
    onRedirect: () => void;
    icon?: 'warning' | 'info';
  }): void {
    // Prevent duplicate "session expired" dialogs from concurrent failing requests.
    if (this.isSessionExpiryHandling || Swal.isVisible()) {
      return;
    }

    this.isSessionExpiryHandling = true;

    const openAlert = () => {
      Swal.fire({
        position: "center",
        icon,
        title:"Your session has expired",
        text:"You are redirected to login page",
        showConfirmButton:true,
        allowOutsideClick:false,
        allowEscapeKey:false,
      }).then(() => {
        onRedirect();
      }).finally(() => {
        this.isSessionExpiryHandling = false;
      });
    };

    if (authService) {
      authService.set_loginstatus(false);
    }

    if (authService && shouldCallLogout && !authService.isSignOutInProgress()) {
      authService
        .logout()
        .finally(() => {
          openAlert();
        });
      return;
    }

    openAlert();
  }
}
