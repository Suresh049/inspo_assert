import { Injectable } from '@angular/core';
import { AuthService } from './auth.service';
import { DisposalRecord, DisposalCertificate, DisposalOutcomeRequest, CertificateGenerationRequest } from '../models/disposal.model';

@Injectable({
  providedIn: 'root'
})
export class DisposalRecordService {

  constructor(private auth: AuthService) { }

  /**
   * Create a new disposal record
   */
  async createDisposalRecord(disposalRecord: DisposalRecord): Promise<DisposalRecord> {
    try {
      const response: any = await this.auth.createService('disposal', disposalRecord);
      if (response && response.code === '0000' && response.data) {
        return response.data;
      } else {
        throw new Error(response?.message || 'Failed to create disposal record');
      }
    } catch (error: any) {
      console.error('Error creating disposal record:', error);
      throw error;
    }
  }

  /**
   * Get all disposal records
   */
  async getAllDisposalRecords(): Promise<DisposalRecord[]> {
    try {
      const response: any = await this.auth.queryService('disposal', {});
      if (response && response.code === '0000' && response.data) {
        return Array.isArray(response.data) ? response.data : [];
      } else {
        return [];
      }
    } catch (error: any) {
      console.error('Error retrieving disposal records:', error);
      return [];
    }
  }

  /**
   * Get disposal record by ID
   */
  async getDisposalRecordById(disposalId: string): Promise<DisposalRecord | null> {
    try {
      const response: any = await this.auth.queryService(`disposal/${disposalId}`, {});
      if (response && response.code === '0000' && response.data) {
        return response.data;
      } else {
        return null;
      }
    } catch (error: any) {
      console.error('Error retrieving disposal record:', error);
      return null;
    }
  }

  /**
   * Get disposal history for an asset
   */
  async getAssetDisposalHistory(assetId: string): Promise<DisposalRecord[]> {
    try {
      const response: any = await this.auth.queryService(`disposal/asset/${assetId}`, {});
      if (response && response.code === '0000' && response.data) {
        return Array.isArray(response.data) ? response.data : [];
      } else {
        return [];
      }
    } catch (error: any) {
      console.error('Error retrieving asset disposal history:', error);
      return [];
    }
  }

  /**
   * Update disposal record
   */
  async updateDisposalRecord(disposalRecord: DisposalRecord): Promise<DisposalRecord> {
    try {
      const response: any = await this.auth.updateService('disposal', disposalRecord);
      if (response && response.code === '0000' && response.data) {
        return response.data;
      } else {
        throw new Error(response?.message || 'Failed to update disposal record');
      }
    } catch (error: any) {
      console.error('Error updating disposal record:', error);
      throw error;
    }
  }

  /**
   * Update disposal status
   */
  async updateDisposalStatus(disposalId: string, status: string): Promise<DisposalRecord> {
    try {
      const response: any = await this.auth.updateService(`disposal/${disposalId}/status`, { status });
      if (response && response.code === '0000' && response.data) {
        return response.data;
      } else {
        throw new Error(response?.message || 'Failed to update disposal status');
      }
    } catch (error: any) {
      console.error('Error updating disposal status:', error);
      throw error;
    }
  }

  /**
   * Complete disposal
   */
  async completeDisposal(disposalId: string): Promise<DisposalRecord> {
    try {
      const response: any = await this.auth.createService(`disposal/${disposalId}/complete`, {});
      if (response && response.code === '0000' && response.data) {
        return response.data;
      } else {
        throw new Error(response?.message || 'Failed to complete disposal');
      }
    } catch (error: any) {
      console.error('Error completing disposal:', error);
      throw error;
    }
  }

  /**
   * Record disposal outcome
   */
  async recordDisposalOutcome(disposalId: string, outcome: DisposalOutcomeRequest): Promise<DisposalRecord> {
    try {
      const response: any = await this.auth.createService(`disposal/${disposalId}/outcome`, outcome);
      if (response && response.code === '0000' && response.data) {
        return response.data;
      } else {
        throw new Error(response?.message || 'Failed to record disposal outcome');
      }
    } catch (error: any) {
      console.error('Error recording disposal outcome:', error);
      throw error;
    }
  }

  /**
   * Generate certificate for disposal record
   */
  async generateCertificate(disposalId: string, request?: CertificateGenerationRequest): Promise<DisposalCertificate> {
    try {
      const response: any = await this.auth.createService(`disposal/${disposalId}/certificate`, request || {});
      if (response && response.code === '0000' && response.data) {
        return response.data;
      } else {
        throw new Error(response?.message || 'Failed to generate certificate');
      }
    } catch (error: any) {
      console.error('Error generating certificate:', error);
      throw error;
    }
  }

  /**
   * Get certificate for disposal record
   */
  async getCertificate(disposalId: string): Promise<DisposalCertificate | null> {
    try {
      const response: any = await this.auth.queryService(`disposal/${disposalId}/certificate`, {});
      if (response && response.code === '0000' && response.data) {
        return response.data;
      } else {
        return null;
      }
    } catch (error: any) {
      console.error('Error retrieving certificate:', error);
      return null;
    }
  }

}
