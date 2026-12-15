import { Injectable } from '@angular/core';
import { AuthService } from './auth.service';

@Injectable({
  providedIn: 'root'
})
export class FeatureConfigService {

  private featureConfigCache: Map<string, boolean> = new Map();
  private cacheTimestamp: number = 0;
  private readonly CACHE_DURATION = 5 * 60 * 1000; // 5 minutes

  constructor(private auth: AuthService) { }

  /**
   * Load all feature configurations for the current organization
   */
  loadFeatureConfigs(): Promise<any[]> {
    const orgId = this.getOrgId();
    if (!orgId) {
      return Promise.resolve([]);
    }

    return this.auth.queryService(`featureConfig/org/${orgId}`).then((data: any) => {
      if (data && Array.isArray(data)) {
        // Update cache
        this.featureConfigCache.clear();
        data.forEach((config: any) => {
          if (config.featureCode) {
            this.featureConfigCache.set(config.featureCode, config.isEnabled === true);
          }
        });
        this.cacheTimestamp = Date.now();
        return data;
      }
      return [];
    }).catch((err) => {
      console.log('Error loading feature configs:', err);
      return [];
    });
  }

  /**
   * Check if a feature is enabled for the current organization
   */
  isFeatureEnabled(featureCode: string): Promise<boolean> {
    // Check cache first
    if (this.featureConfigCache.has(featureCode) && (Date.now() - this.cacheTimestamp) < this.CACHE_DURATION) {
      return Promise.resolve(this.featureConfigCache.get(featureCode) || false);
    }

    // If cache is stale or missing, reload configs
    return this.loadFeatureConfigs().then(() => {
      return this.featureConfigCache.get(featureCode) || false;
    });
  }

  /**
   * Get feature configuration for a specific feature
   */
  getFeatureConfig(featureCode: string): Promise<any> {
    const orgId = this.getOrgId();
    if (!orgId) {
      return Promise.resolve(null);
    }

    return this.auth.queryService(`featureConfig/isEnabled/${orgId}/${featureCode}`).then((data: any) => {
      // Update cache
      if (data !== null && data !== undefined) {
        this.featureConfigCache.set(featureCode, data === true);
      }
      return data;
    }).catch((err) => {
      console.log('Error getting feature config:', err);
      return null;
    });
  }

  /**
   * Enable a feature for the current organization
   */
  enableFeature(featureCode: string): Promise<any> {
    const orgId = this.getOrgId();
    if (!orgId) {
      return Promise.reject('Organization ID not found');
    }

    return this.auth.createService('featureConfig/enable', {
      orgId: orgId,
      featureCode: featureCode
    }).then((result: any) => {
      // Update cache
      this.featureConfigCache.set(featureCode, true);
      return result;
    });
  }

  /**
   * Disable a feature for the current organization
   */
  disableFeature(featureCode: string): Promise<any> {
    const orgId = this.getOrgId();
    if (!orgId) {
      return Promise.reject('Organization ID not found');
    }

    return this.auth.createService('featureConfig/disable', {
      orgId: orgId,
      featureCode: featureCode
    }).then((result: any) => {
      // Update cache
      this.featureConfigCache.set(featureCode, false);
      return result;
    });
  }

  /**
   * Apply an industry preset to the current organization
   */
  applyIndustryPreset(industry: string): Promise<any> {
    const orgId = this.getOrgId();
    if (!orgId) {
      return Promise.reject('Organization ID not found');
    }

    return this.auth.createService('featureConfig/applyPreset', {
      orgId: orgId,
      industry: industry
    }).then((result: any) => {
      // Clear cache to force reload
      this.featureConfigCache.clear();
      this.cacheTimestamp = 0;
      return result;
    });
  }

  /**
   * Get the current organization ID from local storage
   */
  private getOrgId(): string | null {
    try {
      const userStr = localStorage.getItem('astarax_user');
      if (userStr) {
        const user = JSON.parse(userStr);
        return user.orgId || null;
      }
    } catch (e) {
      console.log('Error getting orgId:', e);
    }
    return null;
  }

}
