import { Injectable } from '@angular/core';
import {
  HttpInterceptor,
  HttpRequest,
  HttpHandler,
  HttpEvent
} from '@angular/common/http';
import { Observable } from 'rxjs';

/**
 * Auth Interceptor
 * Automatically adds Bearer token to all HTTP requests
 */
@Injectable()
export class AuthInterceptor implements HttpInterceptor {

  intercept(req: HttpRequest<any>, next: HttpHandler): Observable<HttpEvent<any>> {
    // Get token from localStorage
    const token = localStorage.getItem('asatrax_token');

     if (req.body instanceof FormData) {
      const clonedRequest = req.clone({
        setHeaders: {
          'Authorization': `Bearer ${token || ''}`,
          'channel': 'WEB'
         
        }
      });
      return next.handle(clonedRequest);
    }
    
    // If token exists, clone the request and add Authorization header
    if (token) {
      const clonedRequest = req.clone({
        setHeaders: {
          'Authorization': `Bearer ${token}`,
          'Content-Type': 'application/json',
          'channel': 'WEB'
        }
      });
      return next.handle(clonedRequest);
    }
    
    // If no token, just add default headers
    const clonedRequest = req.clone({
      setHeaders: {
        'Content-Type': 'application/json',
        'channel': 'WEB'
      }
    });
    
    return next.handle(clonedRequest);
  }
}
