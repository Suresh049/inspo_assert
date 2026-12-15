import { Injectable } from '@angular/core';
import { AuthService } from './auth.service';

export interface DisposalEligibilityResult {
  eligible: boolean;
  reason: string;
  requiredActions: string[];
  assetLegalStatus?: string;
  assetLifecycleStatus?: string;
  disposalMethodName?: string;
}

export interface EligibilityCheckRequest {
  assetId: string;
  disposalMethodId: string;
}

@Injectable({
  providedIn: 'root'
})
export class DisposalEligibilityService {

  constructor(private auth: AuthService) { }

  /**
   * Check disposal eligibility for an asset
   */
  async checkEligibility(assetId: string, disposalMethodId: string): Promise<DisposalEligibilityResult> {
    try {
      const request: EligibilityCheckRequest = {
        assetId: assetId,
        disposalMethodId: disposalMethodId
      };

      const response: any = await this.auth.createService('disposal/checkEligibility', request);
      
      if (response && response.code === '0000' && response.data) {
        return {
          eligible: response.data.isEligible || false,
          reason: response.data.reason || 'Unknown reason',
          requiredActions: response.data.requiredActions || [],
          assetLegalStatus: response.data.assetLegalStatus,
          assetLifecycleStatus: response.data.assetLifecycleStatus,
          disposalMethodName: response.data.disposalMethodName
        };
      } else {
        return {
          eligible: false,
          reason: response?.message || 'Error checking eligibility',
          requiredActions: []
        };
      }
    } catch (error: any) {
      console.error('Error checking disposal eligibility:', error);
      return {
        eligible: false,
        reason: error?.message || 'Error checking eligibility',
        requiredActions: []
      };
    }
  }
}
