import { Injectable } from '@angular/core';
import { DisposalRecordService } from './disposal-record.service';
import { DisposalEligibilityService } from './disposal-eligibility.service';
import { WorkflowService } from './workflow.service';
import { AuthService } from './auth.service';
import { DisposalRecord, DisposalEligibilityResult, DisposalOutcomeRequest, CertificateGenerationRequest } from '../models/disposal.model';
import { NotifierService } from 'angular-notifier';

/**
 * DisposalWorkflowService - Orchestrates disposal workflow
 * 
 * This service provides high-level methods to orchestrate the complete disposal process,
 * including eligibility checks, approval workflows (if required), auction scheduling,
 * outcome recording, and certificate generation.
 */
@Injectable({
  providedIn: 'root'
})
export class DisposalWorkflowService {

  constructor(
    private disposalRecordService: DisposalRecordService,
    private disposalEligibilityService: DisposalEligibilityService,
    private workflowService: WorkflowService,
    private auth: AuthService,
    private notify: NotifierService
  ) { }

  /**
   * Initiate disposal process
   * Checks eligibility, creates disposal record, and triggers approval workflow if required
   */
  async initiateDisposal(
    assetId: string,
    disposalMethodId: string,
    disposalRecord: Partial<DisposalRecord>
  ): Promise<DisposalRecord> {
    try {
      // Step 1: Check eligibility
      const eligibility = await this.disposalEligibilityService.checkEligibility(assetId, disposalMethodId);
      if (!eligibility.eligible) {
        throw new Error(`Asset is not eligible for disposal: ${eligibility.reason}`);
      }

      // Step 2: Get disposal method to check if approval is required
      const disposalMethods: any = await this.auth.queryService('disposalMethod', {});
      const method = Array.isArray(disposalMethods) 
        ? disposalMethods.find((m: any) => m.disposalMethodId === disposalMethodId)
        : null;

      // Step 3: Create disposal record
      const record: DisposalRecord = {
        assetId: assetId,
        disposalMethodId: disposalMethodId,
        disposalDate: disposalRecord.disposalDate || new Date(),
        disposalStatus: 'PENDING',
        disposedTo: disposalRecord.disposedTo,
        estimatedValue: disposalRecord.estimatedValue,
        notes: disposalRecord.notes,
        auctionId: disposalRecord.auctionId,
        lotId: disposalRecord.lotId,
        transferTo: disposalRecord.transferTo,
        transferReason: disposalRecord.transferReason,
        destructionMethod: disposalRecord.destructionMethod,
        destructionWitness: disposalRecord.destructionWitness,
      };

      const created = await this.disposalRecordService.createDisposalRecord(record);

      // Step 4: If approval is required, trigger approval workflow
      if (method && method.requiresApproval) {
        try {
          await this.workflowService.requestApproval({
            assetId: assetId,
            toStateId: 'DISPOSAL_APPROVED',
            requestData: JSON.stringify({
              disposalId: created.disposalId,
              disposalMethodId: disposalMethodId,
              disposalMethodName: method.methodName
            })
          });
          this.notify.notify('info', 'Disposal request submitted for approval');
        } catch (error) {
          console.warn('Approval workflow not available, proceeding without approval');
        }
      }

      return created;
    } catch (error: any) {
      console.error('Error initiating disposal:', error);
      throw error;
    }
  }

  /**
   * Check disposal eligibility
   * Wrapper around DisposalEligibilityService
   */
  async checkEligibility(assetId: string, disposalMethodId: string): Promise<DisposalEligibilityResult> {
    return await this.disposalEligibilityService.checkEligibility(assetId, disposalMethodId);
  }

  /**
   * Schedule auction for disposal
   * Creates auction and links disposal record to auction lot
   */
  async scheduleAuction(
    disposalId: string,
    auctionData: any,
    lotData: any
  ): Promise<any> {
    try {
      // Create auction
      const auctionResponse: any = await this.auth.createService('auction', auctionData);
      if (!auctionResponse || auctionResponse.code !== '0000') {
        throw new Error('Failed to create auction');
      }
      const auction = auctionResponse.data;

      // Add lot to auction
      const lotResponse: any = await this.auth.createService(`auction/${auction.auctionId}/lot`, lotData);
      if (!lotResponse || lotResponse.code !== '0000') {
        throw new Error('Failed to add lot to auction');
      }
      const lot = lotResponse.data;

      // Update disposal record with auction and lot IDs
      const disposalRecord = await this.disposalRecordService.getDisposalRecordById(disposalId);
      if (disposalRecord) {
        disposalRecord.auctionId = auction.auctionId;
        disposalRecord.lotId = lot.lotId;
        await this.disposalRecordService.updateDisposalRecord(disposalRecord);
      }

      return { auction, lot };
    } catch (error: any) {
      console.error('Error scheduling auction:', error);
      throw error;
    }
  }

  /**
   * Record disposal outcome
   * Records the final outcome and generates certificate if required
   */
  async recordOutcome(
    disposalId: string,
    outcome: DisposalOutcomeRequest,
    generateCertificate: boolean = true
  ): Promise<{ record: DisposalRecord; certificate?: any }> {
    try {
      // Record outcome
      const record = await this.disposalRecordService.recordDisposalOutcome(disposalId, outcome);

      // Generate certificate if required
      let certificate = null;
      if (generateCertificate) {
        try {
          // Get disposal method to check if certification is required
          const disposalRecord = await this.disposalRecordService.getDisposalRecordById(disposalId);
          if (disposalRecord) {
            const disposalMethods: any = await this.auth.queryService('disposalMethod', {});
            const method = Array.isArray(disposalMethods)
              ? disposalMethods.find((m: any) => m.disposalMethodId === disposalRecord.disposalMethodId)
              : null;

            if (method && method.requiresCertification) {
              certificate = await this.disposalRecordService.generateCertificate(disposalId, {
                certificateType: 'DISPOSAL'
              });
            }
          }
        } catch (error) {
          console.warn('Certificate generation failed:', error);
        }
      }

      return { record, certificate };
    } catch (error: any) {
      console.error('Error recording disposal outcome:', error);
      throw error;
    }
  }

  /**
   * Generate certificate for disposal record
   */
  async generateCertificate(
    disposalId: string,
    request?: CertificateGenerationRequest
  ): Promise<any> {
    return await this.disposalRecordService.generateCertificate(disposalId, request);
  }

  /**
   * Complete disposal workflow
   * Marks disposal as completed and updates asset status
   */
  async completeDisposal(disposalId: string): Promise<DisposalRecord> {
    try {
      const record = await this.disposalRecordService.completeDisposal(disposalId);
      this.notify.notify('success', 'Disposal completed successfully');
      return record;
    } catch (error: any) {
      console.error('Error completing disposal:', error);
      throw error;
    }
  }

  /**
   * Get disposal history for an asset
   */
  async getAssetDisposalHistory(assetId: string): Promise<DisposalRecord[]> {
    return await this.disposalRecordService.getAssetDisposalHistory(assetId);
  }

  /**
   * Get disposal record by ID
   */
  async getDisposalRecord(disposalId: string): Promise<DisposalRecord | null> {
    return await this.disposalRecordService.getDisposalRecordById(disposalId);
  }

}
