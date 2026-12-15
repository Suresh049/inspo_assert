import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { formValidAndTouched as formValidAndTouchedUtil } from '../../utils/form.utils';
import { LangService } from '../../lang.service';
import { InspectionService } from '../../services/inspection.service';
import { AuthService } from '../../services/auth.service';
import { InspectionForm } from '../../models/inspection.model';
import { NotifierService } from 'angular-notifier';

@Component({
  selector: 'app-inspection-create',
  templateUrl: './inspection-create.component.html',
  styleUrls: ['./inspection-create.component.scss']
})
export class InspectionCreateComponent implements OnInit {

  formGroup!: FormGroup;
  forms: InspectionForm[] = [];
  assets: any[] = [];
  sites: any[] = [];
  users: any[] = [];
  audits: any[] = [];
  loading = false;
  submitting = false;

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private fb: FormBuilder,
    private lang: LangService,
    private inspectionService: InspectionService,
    private auth: AuthService,
    private notify: NotifierService
  ) {}

  ngOnInit(): void {
    this.route.params.subscribe((params: any) => {
      const l = params['language'];
      if (l) this.lang.changeLang(l);
    });
    this.formGroup = this.fb.group({
      formId: [null, Validators.required],
      scheduledDate: ['', Validators.required],
      assetId: [null],
      siteId: [null],
      inspectorId: [null],
      auditId: [null]
    });
    this.loadForms();
    this.loadAssets();
    this.loadSites();
    this.loadUsers();
    this.loadAudits();
    this.setDefaultInspector();
    this.route.queryParams.subscribe((qp) => {
      if (qp['auditId']) this.formGroup.patchValue({ auditId: qp['auditId'] });
    });
  }

  loadAudits(): void {
    this.auth.queryService('assetAudits', {}).then((data: any) => {
      this.audits = Array.isArray(data) ? data : (data?.data ?? data?.list ?? []);
    }).catch(() => this.audits = []);
  }

  private setDefaultInspector(): void {
    try {
      const d = localStorage.getItem('user');
      if (d) {
        const user = JSON.parse(d);
        const id = user?.userId ?? user?.id;
        if (id) this.formGroup.patchValue({ inspectorId: id });
      }
    } catch (_) {}
  }

  loadForms(): void {
    this.inspectionService.getForms().then((data: InspectionForm[] | { data?: InspectionForm[]; list?: InspectionForm[] }) => {
      this.forms = Array.isArray(data) ? data : (data?.data ?? data?.list ?? []);
    }).catch(() => this.forms = []);
  }

  loadAssets(): void {
    this.auth.queryService('assets', {}).then((data: any) => {
      this.assets = Array.isArray(data) ? data : (data?.data ?? data?.list ?? []);
    }).catch(() => this.assets = []);
  }

  loadSites(): void {
    this.auth.queryService('branchs', {}).then((data: any) => {
      const list = Array.isArray(data) ? data : (data?.data ?? data?.list ?? []);
      this.sites = list.map((x: any) => ({
        siteId: x.branchId ?? x.siteId ?? x.id,
        siteName: x.branchName ?? x.siteName ?? x.name
      }));
    }).catch(() => this.sites = []);
  }

  loadUsers(): void {
    this.auth.queryService('users', {}).then((data: any) => {
      this.users = Array.isArray(data) ? data : (data?.data ?? data?.list ?? []);
    }).catch(() => this.users = []);
  }

  formValidAndTouched(control: string): boolean {
    return formValidAndTouchedUtil(this.formGroup, control);
  }

  submit(): void {
    if (!this.formGroup.valid) {
      this.formGroup.markAllAsTouched();
      return;
    }
    const v = this.formGroup.getRawValue();
    const payload: any = {
      formId: v.formId,
      scheduledDate: this.formatScheduledDate(v.scheduledDate),
      status: 'DRAFT'
    };
    const selectedForm = this.forms.find(f => f.formId === v.formId);
    if (selectedForm?.version != null) payload.formVersion = selectedForm.version;
    if (v.inspectorId) payload.inspectorId = v.inspectorId;
    if (v.assetId) payload.assetId = v.assetId;
    if (v.siteId) payload.siteId = v.siteId;
    if (v.auditId) payload.auditId = v.auditId;
    this.submitting = true;
    this.inspectionService.createInspection(payload).then((res: any) => {
      const id = res?.inspectionId ?? res?.data?.inspectionId;
      const code = res?.code ;
      if (code === '0000') {
        this.notify.notify('success', 'Inspection created');
        const lang = this.lang.getLanguage();
        this.router.navigate([`/${lang}/home/inspection/${id}`]);
      } else if (code === '1111') {
        this.notify.notify('error', `Invalid response: ${res?.message || 'Unknown error'}`);
      }else{
        this.notify.notify('error', `Failed to create inspection: ${res?.message || 'Unknown error'}`);
      }

    }).catch((err) => {
      this.notify.notify('error', err?.message || 'Failed to create inspection');
    }).finally(() => this.submitting = false);
  }

  back(): void {
    const lang = this.lang.getLanguage();
    this.router.navigate([`/${lang}/home/inspections`]);
  }

private formatScheduledDate(value: string): string {
  if (!value) return value;



  // For date-only input, append current local time
  const now = new Date();

  const hh = String(now.getHours()).padStart(2, '0');
  const mm = String(now.getMinutes()).padStart(2, '0');
  const ss = String(now.getSeconds()).padStart(2, '0');

  return `${value} ${hh}:${mm}:${ss}`;
}
}
