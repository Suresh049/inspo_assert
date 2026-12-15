import { TestBed } from '@angular/core/testing';
import { AuditService } from './audit.service';
import { AuthService } from './auth.service';
import { AuditAction, AuditResult } from '../models/audit-log.model';

describe('AuditService', () => {
  let service: AuditService;
  let authServiceSpy: jasmine.SpyObj<AuthService>;

  beforeEach(() => {
    const spy = jasmine.createSpyObj('AuthService', [
      'createService',
      'queryService'
    ]);

    TestBed.configureTestingModule({
      providers: [
        AuditService,
        { provide: AuthService, useValue: spy }
      ]
    });
    service = TestBed.inject(AuditService);
    authServiceSpy = TestBed.inject(AuthService) as jasmine.SpyObj<AuthService>;
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  describe('logAction', () => {
    it('should log an action successfully', async () => {
      authServiceSpy.createService.and.returnValue(Promise.resolve({ code: '0000' }));

      const auditLog = {
        userId: 'user-123',
        userName: 'Test User',
        userEmail: 'test@example.com',
        action: AuditAction.CREATE,
        entityType: 'ASSET',
        entityId: 'asset-123',
        result: AuditResult.SUCCESS
      };

      await service.logAction(auditLog);

      expect(authServiceSpy.createService).toHaveBeenCalledWith(
        'audit/log',
        jasmine.objectContaining({
          action: AuditAction.CREATE,
          entityType: 'ASSET'
        })
      );
    });

    it('should not throw error on audit failure', async () => {
      authServiceSpy.createService.and.returnValue(Promise.reject(new Error('Network error')));

      const auditLog = {
        userId: 'user-123',
        action: AuditAction.CREATE,
        entityType: 'ASSET',
        result: AuditResult.SUCCESS
      };

      await expectAsync(service.logAction(auditLog)).toBeResolved();
    });
  });

  describe('logAssetOperation', () => {
    it('should log asset operation', async () => {
      authServiceSpy.createService.and.returnValue(Promise.resolve({ code: '0000' }));

      await service.logAssetOperation(
        AuditAction.UPDATE,
        'asset-123',
        'Test Asset',
        { name: 'Old Name' },
        { name: 'New Name' },
        AuditResult.SUCCESS
      );

      expect(authServiceSpy.createService).toHaveBeenCalled();
    });
  });

  describe('queryAuditLogs', () => {
    it('should query audit logs with filters', async () => {
      const mockLogs = [
        {
          id: 'log-1',
          userId: 'user-123',
          action: AuditAction.CREATE,
          entityType: 'ASSET',
          result: AuditResult.SUCCESS
        }
      ];

      authServiceSpy.queryService.and.returnValue(Promise.resolve(mockLogs));

      const filter = {
        startDate: new Date('2025-01-01'),
        endDate: new Date(),
        entityType: 'ASSET'
      };

      const logs = await service.queryAuditLogs(filter);

      expect(logs).toEqual(mockLogs);
      expect(authServiceSpy.queryService).toHaveBeenCalled();
    });

    it('should return empty array on error', async () => {
      authServiceSpy.queryService.and.returnValue(Promise.reject(new Error('Error')));

      const logs = await service.queryAuditLogs({});

      expect(logs).toEqual([]);
    });
  });

  describe('getAuditLog', () => {
    it('should get single audit log', async () => {
      const mockLog = {
        id: 'log-1',
        userId: 'user-123',
        action: AuditAction.CREATE
      };

      authServiceSpy.queryService.and.returnValue(Promise.resolve(mockLog));

      const log = await service.getAuditLog('log-1');

      expect(log).toEqual(mockLog);
    });

    it('should return null on error', async () => {
      authServiceSpy.queryService.and.returnValue(Promise.reject(new Error('Error')));

      const log = await service.getAuditLog('log-1');

      expect(log).toBeNull();
    });
  });
});
