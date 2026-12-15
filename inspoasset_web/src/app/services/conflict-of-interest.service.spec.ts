import { TestBed } from '@angular/core/testing';
import { ConflictOfInterestService } from './conflict-of-interest.service';
import { AuthService } from './auth.service';
import { AuditService } from './audit.service';
import { COIDeclarationType, COIRelationship, COIStatus } from '../models/audit-log.model';

describe('ConflictOfInterestService', () => {
  let service: ConflictOfInterestService;
  let authServiceSpy: jasmine.SpyObj<AuthService>;
  let auditServiceSpy: jasmine.SpyObj<AuditService>;

  beforeEach(() => {
    const authSpy = jasmine.createSpyObj('AuthService', [
      'createService',
      'queryService'
    ]);
    const auditSpy = jasmine.createSpyObj('AuditService', ['logAction']);

    TestBed.configureTestingModule({
      providers: [
        ConflictOfInterestService,
        { provide: AuthService, useValue: authSpy },
        { provide: AuditService, useValue: auditSpy }
      ]
    });
    service = TestBed.inject(ConflictOfInterestService);
    authServiceSpy = TestBed.inject(AuthService) as jasmine.SpyObj<AuthService>;
    auditServiceSpy = TestBed.inject(AuditService) as jasmine.SpyObj<AuditService>;
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  describe('declareConflict', () => {
    it('should declare conflict successfully', async () => {
      const mockCOI = {
        id: 'coi-1',
        userId: 'user-123',
        declarationType: COIDeclarationType.FINANCIAL,
        entityType: 'VENDOR',
        entityId: 'vendor-123',
        relationship: COIRelationship.OWNER,
        description: 'Test description',
        status: COIStatus.PENDING
      };

      authServiceSpy.createService.and.returnValue(Promise.resolve({
        code: '0000',
        data: mockCOI
      }));

      const result = await service.declareConflict({
        declarationType: COIDeclarationType.FINANCIAL,
        entityType: 'VENDOR',
        entityId: 'vendor-123',
        relationship: COIRelationship.OWNER,
        description: 'Test description'
      });

      expect(result).toEqual(mockCOI);
      expect(authServiceSpy.createService).toHaveBeenCalled();
    });
  });

  describe('checkConflict', () => {
    it('should check for conflicts', async () => {
      const mockResult = {
        hasConflict: true,
        conflicts: [{
          id: 'coi-1',
          userId: 'user-123',
          entityType: 'VENDOR',
          entityId: 'vendor-123'
        }]
      };

      authServiceSpy.queryService.and.returnValue(Promise.resolve(mockResult));

      const result = await service.checkConflict(
        'user-123',
        'VENDOR',
        'vendor-123'
      );

      expect(result.hasConflict).toBe(true);
      expect(result.conflicts.length).toBeGreaterThan(0);
    });

    it('should return no conflict when none exists', async () => {
      authServiceSpy.queryService.and.returnValue(Promise.resolve({
        hasConflict: false,
        conflicts: []
      }));

      const result = await service.checkConflict(
        'user-123',
        'VENDOR',
        'vendor-123'
      );

      expect(result.hasConflict).toBe(false);
    });
  });

  describe('getUserConflicts', () => {
    it('should get user conflicts', async () => {
      const mockConflicts = [
        {
          id: 'coi-1',
          userId: 'user-123',
          status: COIStatus.PENDING
        }
      ];

      authServiceSpy.queryService.and.returnValue(Promise.resolve(mockConflicts));

      const conflicts = await service.getUserConflicts('user-123');

      expect(conflicts).toEqual(mockConflicts);
    });
  });

  describe('reviewConflict', () => {
    it('should review conflict successfully', async () => {
      const mockReviewedCOI = {
        id: 'coi-1',
        status: COIStatus.APPROVED,
        reviewedBy: 'admin-123'
      };

      authServiceSpy.createService.and.returnValue(Promise.resolve({
        code: '0000',
        data: mockReviewedCOI
      }));

      const result = await service.reviewConflict(
        'coi-1',
        COIStatus.APPROVED,
        'Approved'
      );

      expect(result).toEqual(mockReviewedCOI);
      expect(authServiceSpy.createService).toHaveBeenCalled();
    });
  });
});
