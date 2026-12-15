import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { LangService } from '../../lang.service';
import { NotifierService } from 'angular-notifier';
import { FeatureConfigService } from '../../services/feature-config.service';

@Component({
  selector: 'app-feature-config',
  templateUrl: './feature-config.component.html',
  styleUrls: ['./feature-config.component.scss']
})
export class FeatureConfigComponent implements OnInit {

  featureConfigs: any[] = [];
  featureConfigForm!: FormGroup;
  industryPresets = [
    { value: 'LAW_ENFORCEMENT', label: 'Law Enforcement / Forfeiture' },
    { value: 'GOVERNMENT', label: 'Government Agency' },
    { value: 'CORPORATE', label: 'Corporate' },
    { value: 'SMALL_BUSINESS', label: 'Small Business' }
  ];
  selectedIndustry: string = '';

  private readonly notify: NotifierService;

  constructor(
    private auth: AuthService,
    private fb: FormBuilder,
    private router: Router,
    private lang: LangService,
    private notifierService: NotifierService,
    private route: ActivatedRoute,
    private featureConfigService: FeatureConfigService
  ) {
    this.notify = notifierService;
    this.route.params.subscribe((params: any) => {
      let l = params["language"];
      lang.changeLang(l);
    });
  }

  ngOnInit(): void {
    this.queryFeatureConfigs();
    this.initForm();
  }

  initForm(): void {
    this.featureConfigForm = this.fb.group({
      industry: ['']
    });
  }

  queryFeatureConfigs(): void {
    const orgId = this.getOrgId();
    if (!orgId) {
      this.notify.notify('error', 'Organization ID not found');
      return;
    }

    this.auth.queryService(`featureConfig/org/${orgId}`).then((data: any) => {
      if (data && Array.isArray(data)) {
        this.featureConfigs = data;
      } else {
        this.featureConfigs = [];
      }
    }).catch((err) => {
      console.log('Error loading feature configs:', err);
      this.notify.notify('error', 'Error loading feature configurations');
    });
  }

  toggleFeature(featureCode: string, currentValue: boolean): void {
    this.auth.openSpinner();
    if (currentValue) {
      this.featureConfigService.disableFeature(featureCode).then((data: any) => {
        this.auth.closeSpinner();
        if (data.code === '0000') {
          this.queryFeatureConfigs();
          this.notify.notify('success', 'Feature disabled successfully');
        } else {
          this.notify.notify('error', data.message || 'Error disabling feature');
        }
      }).catch((err: any) => {
        this.auth.closeSpinner();
        this.notify.notify('error', 'Error disabling feature');
        console.log(err);
      });
    } else {
      this.featureConfigService.enableFeature(featureCode).then((data: any) => {
        this.auth.closeSpinner();
        if (data.code === '0000') {
          this.queryFeatureConfigs();
          this.notify.notify('success', 'Feature enabled successfully');
        } else {
          this.notify.notify('error', data.message || 'Error enabling feature');
        }
      }).catch((err: any) => {
        this.auth.closeSpinner();
        this.notify.notify('error', 'Error enabling feature');
        console.log(err);
      });
    }
  }

  applyIndustryPreset(): void {
    if (!this.selectedIndustry) {
      this.notify.notify('error', 'Please select an industry preset');
      return;
    }

    this.auth.openSpinner();
    this.featureConfigService.applyIndustryPreset(this.selectedIndustry).then((data: any) => {
      this.auth.closeSpinner();
      if (data.code === '0000') {
        this.queryFeatureConfigs();
        this.notify.notify('success', 'Industry preset applied successfully');
      } else {
        this.notify.notify('error', data.message || 'Error applying preset');
      }
    }).catch((err: any) => {
      this.auth.closeSpinner();
      this.notify.notify('error', 'Error applying industry preset');
      console.log(err);
    });
  }

  getFeatureLabel(featureCode: string): string {
    const labels: any = {
      'CONDITION_ASSESSMENT': 'Condition Assessment',
      'VALUATION_HISTORY': 'Valuation History',
      'LIFECYCLE_STATUS': 'Lifecycle Status Workflow',
      'CHAIN_OF_CUSTODY': 'Chain of Custody',
      'OWNERSHIP_HISTORY': 'Ownership History',
      'CASE_LINKAGE': 'Case & Legal Linkage'
    };
    return labels[featureCode] || featureCode;
  }

  getFeatureDescription(featureCode: string): string {
    const descriptions: any = {
      'CONDITION_ASSESSMENT': 'Track asset condition assessments over time',
      'VALUATION_HISTORY': 'Maintain valuation history with multiple valuation types',
      'LIFECYCLE_STATUS': 'Manage asset lifecycle workflow (Seized → Forfeited → Disposal)',
      'CHAIN_OF_CUSTODY': 'Comprehensive chain-of-custody tracking with transfers',
      'OWNERSHIP_HISTORY': 'Track ownership changes and legal status',
      'CASE_LINKAGE': 'Link assets to cases and legal matters'
    };
    return descriptions[featureCode] || '';
  }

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
