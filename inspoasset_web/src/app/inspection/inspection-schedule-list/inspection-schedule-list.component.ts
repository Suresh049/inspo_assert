import { Component, NgZone, OnDestroy, OnInit } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { AbstractControl, FormBuilder, FormGroup, ValidationErrors, Validators } from '@angular/forms';
import { NgbModal, NgbModalRef } from '@ng-bootstrap/ng-bootstrap';
import { markAllTouched } from '../../utils/form.utils';
import { getFormError } from '../../shared/utils/form-error.util';
import { LangService } from '../../lang.service';
import { InspectionService } from '../../services/inspection.service';
import { AuthService } from '../../services/auth.service';
import {
  InspectionSchedule,
  InspectionScheduleFrequency
} from '../../models/inspection.model';
import { InspectionForm } from '../../models/inspection.model';
import { NotifierService } from 'angular-notifier';
import { Subscription } from 'rxjs';

const FREQUENCIES: { value: InspectionScheduleFrequency; label: string }[] = [
  { value: 'DAILY', label: 'Daily' },
  { value: 'WEEKLY', label: 'Weekly' },
  { value: 'MONTHLY', label: 'Monthly' }
];

const SCHEDULE_FREQUENCY_VALUES: readonly InspectionScheduleFrequency[] = ['DAILY', 'WEEKLY', 'MONTHLY'];

function scheduleFrequencyAllowedValidator(control: AbstractControl): ValidationErrors | null {
  const v = control.value as InspectionScheduleFrequency | string | null | undefined;
  if (v == null || v === '') return null;
  return SCHEDULE_FREQUENCY_VALUES.includes(v as InspectionScheduleFrequency) ? null : { invalidFrequency: true };
}

@Component({
  selector: 'app-inspection-schedule-list',
  templateUrl: './inspection-schedule-list.component.html',
  styleUrls: ['./inspection-schedule-list.component.scss']
})
export class InspectionScheduleListComponent implements OnInit, OnDestroy {

  rowData: InspectionSchedule[] = [];
  forms: InspectionForm[] = [];
  /** Active sites only (for new selections); raw rows kept for validators and edit fallback labels. */
  sites: { siteId: string; siteName: string }[] = [];
  private siteListRaw: any[] = [];
  /** Same source as inspection-list create modal (schedule modal requires assets / inspector). */
  assets: any[] = [];
  assetsLoading = false;
  users: any[] = [];
  private readonly subs = new Subscription();
  filterForm!: FormGroup;
  loading = false;
  currentPage = 1;
  pageSize = 10;
  totalItems = 0;
  totalPages = 1;
  editingSchedule: InspectionSchedule | null = null;
  /** create | edit | view — modal modes (same pattern as inspection-form-list). */
  scheduleModalMode: 'create' | 'edit' | 'view' = 'create';
  /** Read-only row for view modal. */
  viewRow: Partial<InspectionSchedule> | null = null;
  scheduleModalSaving = false;
  /** Delete acknowledgment modal: warns that future inspections stop for this schedule. */
  rowToDelete: InspectionSchedule | null = null;
  deleting = false;
  readonly frequencies = FREQUENCIES;
  readonly todayMinDateForInput = this.buildTodayDateInputValue();
  langRoute = 'en';

  get isViewMode(): boolean {
    return this.scheduleModalMode === 'view';
  }

  /**
   * Inspection forms with status ACTIVE only, plus the currently selected form in the modal
   * when it is inactive (edit) so the user can see the value and pick an active form.
   */
  get formsForScheduleModal(): InspectionForm[] {
    const active = this.forms.filter((f) => f.status === 'ACTIVE');
    const selectedId = this.filterForm?.get('formId')?.value as string | null | undefined;
    if (selectedId != null && selectedId !== '' && !active.some((f) => f.formId === selectedId)) {
      const cur = this.forms.find((f) => f.formId === selectedId);
      if (cur) return [...active, cur];
    }
    return active;
  }

  /**
   * Active sites for the dropdown; if editing a schedule tied to a site no longer in the active list,
   * include that site so the select can display it until the user changes it.
   */
  /**
   * Active assets (site selection does not restrict asset choices).
   */
  get assetsForScheduleModal(): any[] {
    return this.assets.filter((a) => this.isAssetRecordActive(a));
  }

  /** Options for multi-select: filtered list plus any selected assets not in filter (edit / stale site). */
  get assetsForScheduleModalOptions(): any[] {
    const base = this.assetsForScheduleModal;
    const selected: string[] = this.filterForm?.get('assetIds')?.value || [];
    const extra: any[] = [];
    for (const id of selected) {
      const idStr = String(id);
      if (!idStr) continue;
      if (base.some((a) => String(a.assetId ?? a.id) === idStr)) continue;
      const a = this.assets.find((x: any) => String(x.assetId ?? x.id) === idStr);
      if (a) extra.push(a);
    }
    return [...base, ...extra];
  }

  /** Active users; includes current inspector if not in the active list (edit). */
  get usersForScheduleModal(): any[] {
    const base = this.users.filter((u) => this.isUserRecordActive(u));
    const id = this.filterForm?.get('inspectorId')?.value;
    if (id == null || id === '') return base;
    const idStr = String(id);
    if (base.some((u) => String(u.userId ?? u.id) === idStr)) return base;
    const cur = this.users.find((u) => String(u.userId ?? u.id) === idStr);
    return cur ? [...base, cur] : base;
  }

  get sitesForScheduleModal(): { siteId: string; siteName: string }[] {
    const sid = this.filterForm?.get('siteId')?.value as string | null | undefined;
    if (sid == null || sid === '') return this.sites;
    const sidStr = String(sid);
    if (this.sites.some((s) => String(s.siteId) === sidStr)) return this.sites;
    const raw = this.siteListRaw.find(
      (x: any) => String(x.branchId ?? x.siteId ?? x.id) === sidStr
    );
    if (!raw) return this.sites;
    return [
      ...this.sites,
      {
        siteId: sidStr,
        siteName: raw.branchName ?? raw.siteName ?? raw.name ?? sidStr
      }
    ];
  }

  constructor(
    private route: ActivatedRoute,
    private fb: FormBuilder,
    private lang: LangService,
    private inspectionService: InspectionService,
    private auth: AuthService,
    private ngZone: NgZone,
    private notify: NotifierService,
    private modal: NgbModal
  ) {}

  ngOnInit(): void {
    this.langRoute = this.lang.getLanguage() || 'en';
    this.route.params.subscribe((params: any) => {
      const l = params['language'];
      if (l) this.lang.changeLang(l);
      if (l) this.langRoute = l;
    });
    this.filterForm = this.fb.group({
      formId: [null, [Validators.required, this.activeInspectionFormValidator.bind(this)]],
      startDate: ['', [Validators.required]],
      siteId: [null, this.activeSiteIfSetValidator.bind(this)],
      assetIds: [[] as string[], [this.scheduleAssetIdsValidator.bind(this)]],
      inspectorId: [null, [Validators.required, this.activeUserIfSetValidator.bind(this)]],
      frequency: ['WEEKLY', [Validators.required, scheduleFrequencyAllowedValidator]],
      active: [true]
    });
    this.subs.add(
      this.filterForm.get('siteId')!.valueChanges.subscribe(() => {
        this.filterForm.get('assetIds')?.updateValueAndValidity({ emitEvent: false });
      })
    );
    this.loadForms();
    this.loadSites();
    this.loadAssets();
    this.loadUsers();
    this.query();
  }

  ngOnDestroy(): void {
    this.subs.unsubscribe();
  }

  /** Attribute-definitions style: show message when control invalid and touched/dirty (or after save marks all touched). */
  getScheduleFormError(controlName: string, fieldLabel: string): string {
    return getFormError(this.filterForm.get(controlName), fieldLabel);
  }

  /** validation.md: Schedule form must be an active inspection form only. */
  private activeInspectionFormValidator(control: AbstractControl): ValidationErrors | null {
    const id = control.value as string | null | undefined;
    if (id == null || id === '') return null;
    const f = this.forms.find((x) => x.formId === id);
    if (!f) return { unknownForm: true };
    if (f.status !== 'ACTIVE') return { inactiveForm: true };
    return null;
  }

  /** At least one asset; each selected asset must be active. */
  private scheduleAssetIdsValidator(control: AbstractControl): ValidationErrors | null {
    const ids = control.value as string[] | null | undefined;
    if (!ids || ids.length === 0) return { required: true };
    for (const id of ids) {
      const idStr = String(id);
      if (!idStr) continue;
      const a = this.assets.find((x: any) => String(x.assetId ?? x.id) === idStr);
      if (!a) return { unknownAsset: true };
      if (!this.isAssetRecordActive(a)) return { inactiveAsset: true };
    }
    return null;
  }

  /** If set, must be an active user (combined with Validators.required on inspectorId in the modal). */
  private activeUserIfSetValidator(control: AbstractControl): ValidationErrors | null {
    const id = control.value as string | null | undefined;
    if (id == null || id === '') return null;
    const idStr = String(id);
    const u = this.users.find((x: any) => String(x.userId ?? x.id) === idStr);
    if (!u) return { unknownUser: true };
    if (!this.isUserRecordActive(u)) return { inactiveUser: true };
    return null;
  }

  /** validation.md: optional site; if set, must exist and be an active site. */
  private activeSiteIfSetValidator(control: AbstractControl): ValidationErrors | null {
    const id = control.value as string | null | undefined;
    if (id == null || id === '') return null;
    const sidStr = String(id);
    const raw = this.siteListRaw.find(
      (x: any) => String(x.branchId ?? x.siteId ?? x.id) === sidStr
    );
    if (!raw) return { unknownSite: true };
    if (!this.isBranchRecordActive(raw)) return { inactiveSite: true };
    return null;
  }

  private isAssetRecordActive(x: any): boolean {
    if (x == null) return false;
    const status = (x.status ?? x.assetStatus ?? '').toString().toLowerCase();
    if (x.active === false || x.active === 'false') return false;
    if (status === 'inactive' || status === 'disposed' || status === 'retired' || status === 'deleted') {
      return false;
    }
    if (x.active === true || x.active === 'true') return true;
    return !status || status === 'active';
  }

  private isUserRecordActive(u: any): boolean {
    if (u == null) return false;
    if (u.enabled === false || u.isActive === false) return false;
    const status = (u.status ?? '').toString().toLowerCase();
    if (status === 'inactive' || status === 'disabled') return false;
    return true;
  }

  /** True when asset is assigned to the given site (branchId / siteId). */
  private assetBelongsToSite(asset: any, siteId: string): boolean {
    const aSite = asset?.branchId ?? asset?.siteId ?? asset?.branch_id ?? asset?.site_id;
    if (aSite == null || aSite === '') return false;
    return String(aSite) === String(siteId);
  }

  private isBranchRecordActive(x: any): boolean {
    if (x == null) return false;
    const status = (x.status ?? x.activeStatus ?? '').toString().trim().toLowerCase();
    if (x.active === false || x.active === 'false') return false;
    if (status === 'inactive' || status === 'disabled' || status === 'i') return false;
    if (x.active === true || x.active === 'true') return true;
    if (status === 'active' || status === 'a') return true;
    return !status;
  }

  /** Normalizes list responses across API envelope shapes. */
  private toList(data: any): any[] {
    if (Array.isArray(data)) return data;
    if (Array.isArray(data?.data)) return data.data;
    if (Array.isArray(data?.list)) return data.list;
    if (Array.isArray(data?.content)) return data.content;
    if (Array.isArray(data?.records)) return data.records;
    if (Array.isArray(data?.result)) return data.result;
    if (Array.isArray(data?.payload)) return data.payload;
    return [];
  }

  loadSites(): void {
    this.auth.queryService('sites-list', {}).then((data: any) => {
      this.ngZone.run(() => {
        const list = this.toList(data);
        this.siteListRaw = list;
        this.sites = list
          .filter((x: any) => this.isBranchRecordActive(x))
          .map((x: any) => ({
            siteId: String(x.branchId ?? x.siteId ?? x.id),
            siteName: x.branchName ?? x.siteName ?? x.name
          }));
        this.filterForm?.get('siteId')?.updateValueAndValidity({ emitEvent: false });
      });
    }).catch(() => {
      this.ngZone.run(() => {
        this.siteListRaw = [];
        this.sites = [];
      });
    });
  }

  loadAssets(): void {
    this.assetsLoading = true;
    this.auth.queryService('assets', {}).then((data: any) => {
      this.ngZone.run(() => {
        this.assets = this.toList(data);
        this.filterForm?.get('assetIds')?.updateValueAndValidity({ emitEvent: false });
      });
    }).catch(() => {
      this.ngZone.run(() => {
        this.assets = [];
      });
    }).finally(() => {
      this.ngZone.run(() => {
        this.assetsLoading = false;
      });
    });
  }

  loadUsers(): void {
    this.auth.queryService('users/active', {}).then((data: any) => {
      this.users = this.toList(data);
      this.filterForm?.get('inspectorId')?.updateValueAndValidity({ emitEvent: false });
    }).catch(() => {
      this.users = [];
    });
  }

  loadForms(): void {
    this.inspectionService.getActiveForms().then((data) => {
      this.forms = data || [];
      this.filterForm?.get('formId')?.updateValueAndValidity({ emitEvent: false });
    }).catch(() => this.forms = []);
  }

  query(): void {
    this.loadSchedulesPage(this.currentPage);
  }

  onPageChange(page: number): void {
    if (page < 1) return;
    if (this.totalPages > 0 && page > this.totalPages) return;
    if (page === this.currentPage) return;
    this.loadSchedulesPage(page);
  }

  get paginationRangeText(): string {
    if (this.totalItems === 0) return 'Showing 0-0 of 0';
    const start = (this.currentPage - 1) * this.pageSize + 1;
    const end = Math.min(this.currentPage * this.pageSize, this.totalItems);
    return `Showing ${start}-${end} of ${this.totalItems}`;
  }

  get visiblePageItems(): Array<number | '...'> {
    return this.buildVisiblePageItems(this.currentPage, this.totalPages);
  }

  private buildVisiblePageItems(currentPage: number, totalPages: number): Array<number | '...'> {
    if (totalPages <= 7) {
      return Array.from({ length: totalPages }, (_, i) => i + 1);
    }
    if (currentPage <= 4) {
      return [1, 2, 3, 4, 5, '...', totalPages];
    }
    if (currentPage >= totalPages - 3) {
      return [1, '...', totalPages - 4, totalPages - 3, totalPages - 2, totalPages - 1, totalPages];
    }
    return [1, '...', currentPage - 1, currentPage, currentPage + 1, '...', totalPages];
  }

  private loadSchedulesPage(page: number): void {
    this.loading = true;
    this.inspectionService.getSchedules({
      page: Math.max(page - 1, 0),
      size: this.pageSize,
      search: '',
      status: '',
      startDate: '',
      endDate: ''
    }).then((data) => {
      this.rowData = data?.content || [];
      this.totalItems = Number(data?.totalElements ?? 0);
      this.totalPages = Math.max(Number(data?.totalPages ?? 1), 1);
      this.currentPage = Number(data?.number ?? 0) + 1;
      this.pageSize = Number(data?.size ?? this.pageSize);
    }).catch((err) => {
      this.rowData = [];
      this.totalItems = 0;
      this.totalPages = 1;
      this.notify.notify('error', err?.message || 'Failed to load schedules');
    }).finally(() => this.loading = false);
  }

  /** Reload schedules from the server (header overflow menu). */
  refreshPage(): void {
    this.query();
  }

  openCreateScheduleModal(content: unknown): void {
    this.scheduleModalMode = 'create';
    this.viewRow = null;
    this.editingSchedule = null;
    this.filterForm.reset({
      formId: null,
      startDate: '',
      siteId: null,
      assetIds: [],
      inspectorId: null,
      frequency: 'WEEKLY',
      active: true
    });
    this.filterForm.enable({ emitEvent: false });
    this.filterForm.get('startDate')?.enable({ emitEvent: false });
    const ref = this.modal.open(content, { size: 'lg', backdrop: 'static' });
    this.attachScheduleModalCleanup(ref);
  }

  openEditScheduleModal(row: InspectionSchedule, content: unknown): void {
    this.scheduleModalMode = 'edit';
    this.viewRow = null;
    this.editingSchedule = row;
    this.filterForm.enable({ emitEvent: false });
    const assetIds = this.scheduleAssetIdsFromRow(row);
    this.filterForm.patchValue({
      formId: row.formId,
      startDate: this.toDateInputValue(row.startDate),
      siteId: row.siteId != null && row.siteId !== '' ? String(row.siteId) : null,
      assetIds,
      inspectorId: row.inspectorId != null && row.inspectorId !== '' ? String(row.inspectorId) : null,
      frequency: row.frequency,
      active: row.active !== false
    });
    // Keep existing start date immutable in edit mode (even when historical).
    this.filterForm.get('startDate')?.disable({ emitEvent: false });
    this.filterForm.get('formId')?.updateValueAndValidity({ emitEvent: false });
    this.filterForm.get('siteId')?.updateValueAndValidity({ emitEvent: false });
    this.filterForm.get('assetIds')?.updateValueAndValidity({ emitEvent: false });
    this.filterForm.get('inspectorId')?.updateValueAndValidity({ emitEvent: false });
    const ref = this.modal.open(content, { size: 'lg', backdrop: 'static' });
    this.attachScheduleModalCleanup(ref);
  }

  openViewScheduleModal(row: InspectionSchedule, content: unknown): void {
    this.scheduleModalMode = 'view';
    this.viewRow = { ...row };
    this.editingSchedule = null;
    const ref = this.modal.open(content, { size: 'lg', backdrop: 'static' });
    this.attachScheduleModalCleanup(ref);
  }

  private attachScheduleModalCleanup(ref: NgbModalRef): void {
    ref.result.then(
      () => undefined,
      () => undefined
    ).finally(() => this.resetScheduleModalState());
  }

  private resetScheduleModalState(): void {
    this.scheduleModalMode = 'create';
    this.viewRow = null;
    this.editingSchedule = null;
    this.scheduleModalSaving = false;
    this.filterForm.reset({
      formId: null,
      startDate: '',
      siteId: null,
      assetIds: [],
      inspectorId: null,
      frequency: 'WEEKLY',
      active: true
    });
    this.filterForm.enable({ emitEvent: false });
    this.filterForm.get('startDate')?.enable({ emitEvent: false });
  }

 saveSchedule(modal: { dismiss: () => void }): void {
    if (this.isViewMode) return;
    if (!this.filterForm.valid) {
      markAllTouched(this.filterForm);
      return;
    }
    const v = this.filterForm.getRawValue();
    const assetIds: string[] = Array.isArray(v.assetIds)
      ? v.assetIds.map((x: string) => String(x)).filter((id: string) => id !== '')
      : [];
    const payload: Partial<InspectionSchedule> = {
      formId: v.formId,
      startDate: v.startDate || undefined,
      siteId: v.siteId || undefined,
      frequency: v.frequency,
      active: v.active
    };
    if (v.inspectorId) payload.inspectorId = String(v.inspectorId);
    this.scheduleModalSaving = true;
    if (this.editingSchedule?.scheduleId) {
      payload.scheduleId = this.editingSchedule.scheduleId;
      payload.assetIds = assetIds;
      this.inspectionService.updateSchedule(payload).then((res: any) => {

        if(res?.code === '0000'){
           this.notify.notify('success', 'Schedule updated');
        modal.dismiss();
        this.query();
        }else if(res?.code === '1111'){
          this.notify.notify('error', `Failed to update schedule: ${res?.message || 'Unknown error'}`);
          this.scheduleModalSaving = false;
          return;
        }else{
          this.notify.notify('error', `Failed to update schedule: ${res?.message || 'Unknown error'}`);
          this.scheduleModalSaving = false;
          return;
        }
      }).catch((err) => this.notify.notify('error', err?.message || 'Failed to update'))
        .finally(() => { this.scheduleModalSaving = false; });
    } else {
      if (assetIds.length) payload.assetIds = assetIds;
      this.inspectionService.createSchedule(payload).then((res: any) => {
        if(res?.code === '0000'){
         this.notify.notify('success', 'Schedule created');
        modal.dismiss();
        this.query();
        }else if(res?.code === '1111'){
          this.notify.notify('error', `Failed to create schedule: ${res?.message || 'Unknown error'}`);
          this.scheduleModalSaving = false;
          return;
        }else{
          this.notify.notify('error', `Failed to create schedule: ${res?.message || 'Unknown error'}`);
          this.scheduleModalSaving = false;
          return;
        }

      }).catch((err) => this.notify.notify('error', err?.message || 'Failed to create'))
        .finally(() => { this.scheduleModalSaving = false; });
    }
  }

  /** Table / view: assets column from API names or ids. */
  scheduleAssetsDisplay(row: Partial<InspectionSchedule>): string {
    const names = row.assetNames;
    if (names) return names;
    const ids = row.assetIds;
    if (ids?.length) {
      return ids.length === 1 ? ids[0] : `${ids.length} selected`;
    }
    return '—';
  }

  assetOptionLabel(a: any): string {
    return (a?.assetName ?? a?.name ?? a?.assetId ?? a?.id ?? '') as string;
  }

  assetOptionValue(a: any): string {
    return String(a?.assetId ?? a?.id ?? '');
  }

  private scheduleAssetIdsFromRow(row: InspectionSchedule): string[] {
    if (Array.isArray(row.assetIds) && row.assetIds.length) {
      return row.assetIds.map((x) => String(x));
    }
    const legacy = (row as any).assetId;
    if (legacy != null && legacy !== '') return [String(legacy)];
    return [];
  }

  scheduleFrequencyLabel(freq: InspectionScheduleFrequency | undefined): string {
    if (!freq) return '—';
    const f = FREQUENCIES.find((x) => x.value === freq);
    return f ? f.label : freq;
  }

  private toDateInputValue(value: string | undefined): string {
    if (!value) return '';
    return value.length >= 10 ? value.slice(0, 10) : value;
  }

  private buildTodayDateInputValue(): string {
    const now = new Date();
    const local = new Date(now.getTime() - now.getTimezoneOffset() * 60000);
    return local.toISOString().slice(0, 10);
  }

  get isTechnician(): boolean {
    return this.auth.isTechnician();
  }
  openDelete(row: InspectionSchedule, content: unknown): void {
    if (!row.scheduleId) return;
    this.deleting = false;
    this.rowToDelete = row;
    this.modal.open(content, { ariaLabelledBy: 'modal-basic-title', backdrop: 'static' });
  }

  deleteScheduleRow(): void {
    const id = this.rowToDelete?.scheduleId;
    if (!id) return;
    this.deleting = true;
    this.inspectionService.deleteSchedule(id).then(() => {
      this.deleting = false;
      this.notify.notify('success', 'Schedule deleted');
      this.rowToDelete = null;
      this.modal.dismissAll();
      this.query();
    }).catch((err) => {
      this.deleting = false;
      this.notify.notify('error', err?.message || 'Failed to delete');
      this.modal.dismissAll();
    });
  }

  trackBySchedule(_index: number, row: InspectionSchedule): string {
    return row.scheduleId ?? _index.toString();
  }
}
