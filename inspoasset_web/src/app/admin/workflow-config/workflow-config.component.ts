import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { LangService } from '../../lang.service';
import { NotifierService } from 'angular-notifier';

@Component({
  selector: 'app-workflow-config',
  templateUrl: './workflow-config.component.html',
  styleUrls: ['./workflow-config.component.scss']
})
export class WorkflowConfigComponent implements OnInit {

  transitionRules: any[] = [];
  workflows: any[] = [];
  assetStates: any[] = [];
  transitionRuleForm!: FormGroup;
  workflowForm!: FormGroup;

  private readonly notify: NotifierService;

  constructor(
    private auth: AuthService,
    private fb: FormBuilder,
    private router: Router,
    private lang: LangService,
    private notifierService: NotifierService,
    private route: ActivatedRoute
  ) {
    this.notify = notifierService;
    this.route.params.subscribe((params: any) => {
      let l = params["language"];
      lang.changeLang(l);
    });
  }

  ngOnInit(): void {
    this.queryTransitionRules();
    this.queryWorkflows();
    this.queryAssetStates();
    this.initForms();
  }

  initForms(): void {
    this.transitionRuleForm = this.fb.group({
      fromStateId: [''],
      toStateId: ['', [Validators.required]],
      requiresApproval: [false],
      approvalWorkflowId: [''],
      isActive: [true],
      priority: [1],
      conditions: [''],
      notes: ['']
    });

    this.workflowForm = this.fb.group({
      workflowName: ['', [Validators.required]],
      workflowType: ['ASSET_STATE_CHANGE'],
      approvalType: ['SEQUENTIAL', [Validators.required]],
      description: ['']
    });
  }

  queryTransitionRules(): void {
    const orgId = this.getOrgId();
    if (!orgId) return;

    this.auth.queryService(`stateTransition/org/${orgId}`).then((data: any) => {
      this.transitionRules = data || [];
    }).catch((err) => {
      console.log('Error loading transition rules:', err);
    });
  }

  queryWorkflows(): void {
    const orgId = this.getOrgId();
    if (!orgId) return;
    this.workflows = [];
  }

  queryAssetStates(): void {
    this.auth.queryService("assetstate").then((data: any) => {
      this.assetStates = data || [];
    }).catch((err) => {
      console.log('Error loading asset states:', err);
    });
  }

  saveTransitionRule(): void {
    if (this.transitionRuleForm.valid) {
      this.auth.openSpinner();
      const formData = {
        ...this.transitionRuleForm.value,
        orgId: this.getOrgId()
      };
      this.auth.createService("stateTransition", formData).then((data: any) => {
        this.auth.closeSpinner();
        if (data.code === '0000') {
          this.queryTransitionRules();
          this.transitionRuleForm.reset();
          this.notify.notify('success', 'Transition rule created successfully');
        } else {
          this.notify.notify('error', data.message || 'Error creating transition rule');
        }
      }).catch((err) => {
        this.auth.closeSpinner();
        this.notify.notify('error', 'Error creating transition rule');
        console.log(err);
      });
    }
  }

  deleteTransitionRule(transitionId: string): void {
    this.auth.openSpinner();
    this.auth.deleteService("stateTransition", transitionId).then((data: any) => {
      this.auth.closeSpinner();
      this.queryTransitionRules();
      this.notify.notify('success', 'Transition rule deleted successfully');
    }).catch((err) => {
      this.auth.closeSpinner();
      this.notify.notify('error', 'Error deleting transition rule');
      console.log(err);
    });
  }

  getStateName(stateId: string): string {
    const state = this.assetStates.find(s => s.assetStateId === stateId);
    return state ? state.assetState : stateId;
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
