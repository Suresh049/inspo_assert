import { TestBed } from '@angular/core/testing';
import { HttpInterceptorFn, HttpRequest, HttpResponse } from '@angular/common/http';
import { of } from 'rxjs';
import { AuditInterceptor } from './audit.interceptor';
import { AuditService } from '../audit.service';

describe('AuditInterceptor', () => {
  let interceptor: AuditInterceptor;
  let auditServiceSpy: jasmine.SpyObj<AuditService>;

  beforeEach(() => {
    const spy = jasmine.createSpyObj('AuditService', ['logAction']);

    TestBed.configureTestingModule({
      providers: [
        AuditInterceptor,
        { provide: AuditService, useValue: spy }
      ]
    });
    interceptor = TestBed.inject(AuditInterceptor);
    auditServiceSpy = TestBed.inject(AuditService) as jasmine.SpyObj<AuditService>;
  });

  it('should be created', () => {
    expect(interceptor).toBeTruthy();
  });

  it('should skip audit for login endpoints', () => {
    const request = new HttpRequest('POST', '/login', {});
    const next = jasmine.createSpy('next').and.returnValue(
      of(new HttpResponse({ status: 200 }))
    );

    interceptor.intercept(request, { handle: next } as any).subscribe();

    expect(auditServiceSpy.logAction).not.toHaveBeenCalled();
  });

  it('should log audit for POST requests', () => {
    const request = new HttpRequest('POST', '/rest/api/v1/assets', { name: 'Test' });
    const response = new HttpResponse({ status: 200, body: { id: '123' } });
    const next = jasmine.createSpy('next').and.returnValue(of(response));

    interceptor.intercept(request, { handle: next } as any).subscribe();

    expect(auditServiceSpy.logAction).toHaveBeenCalled();
  });

  it('should log audit for PUT requests', () => {
    const request = new HttpRequest('PUT', '/rest/api/v1/assets/123', { name: 'Updated' });
    const response = new HttpResponse({ status: 200 });
    const next = jasmine.createSpy('next').and.returnValue(of(response));

    interceptor.intercept(request, { handle: next } as any).subscribe();

    expect(auditServiceSpy.logAction).toHaveBeenCalled();
  });

  it('should log audit for DELETE requests', () => {
    const request = new HttpRequest('DELETE', '/rest/api/v1/assets/123');
    const response = new HttpResponse({ status: 200 });
    const next = jasmine.createSpy('next').and.returnValue(of(response));

    interceptor.intercept(request, { handle: next } as any).subscribe();

    expect(auditServiceSpy.logAction).toHaveBeenCalled();
  });
});
