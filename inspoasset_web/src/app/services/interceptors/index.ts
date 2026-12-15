/* "Barrel" of Http Interceptors */
import { HTTP_INTERCEPTORS } from '@angular/common/http';
import { AuthInterceptor } from './auth.interceptor';
import { LoggingInterceptor } from './logging.interceptor';
import { AuditInterceptor } from './audit.interceptor';

/** Http interceptor providers in outside-in order */
export const httpInterceptorProviders = [
  /**
   * Order matters: Since interceptors pass request through in the order they're provided,
   * (requests will flow in A->B->C and responses will flow out C->B->A)
   * 1. AuthInterceptor - Adds Bearer token to all requests (must be first)
   * 2. LoggingInterceptor - Logs requests and handles errors
   * 3. AuditInterceptor - Captures audit data for all operations
   */
  { provide: HTTP_INTERCEPTORS, useClass: AuthInterceptor, multi: true },
  { provide: HTTP_INTERCEPTORS, useClass: LoggingInterceptor, multi: true },
  { provide: HTTP_INTERCEPTORS, useClass: AuditInterceptor, multi: true },
];
