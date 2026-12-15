import { Component, NgZone, OnInit } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { ActivatedRoute, Router } from '@angular/router';
import { AbstractControl, FormBuilder, FormGroup, ValidationErrors, ValidatorFn, Validators } from '@angular/forms';
import { NgbModal, NgbModalRef } from '@ng-bootstrap/ng-bootstrap';
import { markAllTouched } from '../../utils/form.utils';
import { getFormError } from '../../shared/utils/form-error.util';
import { MasterScreen } from '../../data/MasterScreen';
import { Permission } from '../../data/Permission';
import { ColumnConfig } from '../../data/ColumnConfig';
import { LangService } from '../../lang.service';
import { InspectionService } from '../../services/inspection.service';
import { AuthService } from '../../services/auth.service';
import {
  InspectionForm,
  InspectionFormItem,
  InspectionFormItemType,
  InspectionFormStatus
} from '../../models/inspection.model';
import { NotifierService } from 'angular-notifier';

// ─── Validator ────────────────────────────────────────────────────────────────

const INSPECTION_FORM_NAME_CHARS = /^[\p{L}\p{N} _-]+$/u;

function inspectionFormNameValidator(): ValidatorFn {
  return (control: AbstractControl): ValidationErrors | null => {
    const raw = control.value;
    if (raw == null || raw === '') return null;
    if (typeof raw !== 'string') return { invalidName: true };
    const trimmed = raw.trim();
    if (trimmed.length === 0) return { whitespace: true };
    if (trimmed.length < 2) return { minlength: { requiredLength: 2, actualLength: trimmed.length } };
    if (trimmed.length > 100) return { maxlength: { requiredLength: 100, actualLength: trimmed.length } };
    if (!INSPECTION_FORM_NAME_CHARS.test(trimmed)) return { invalidCharacters: true };
    return null;
  };
}

// ─── Constants ────────────────────────────────────────────────────────────────

const CREATE_MODAL_ITEM_TYPES: { value: InspectionFormItemType; label: string }[] = [
  { value: 'YES_NO',    label: 'Yes/No'    },
  { value: 'PASS_FAIL', label: 'Pass/Fail' },
  { value: 'TEXT',      label: 'Text'      },
  { value: 'NUMBER',    label: 'Number'    },
  { value: 'DATE',      label: 'Date'      },
  { value: 'PHOTO',     label: 'Photo'     },
  { value: 'VIDEO',     label: 'Video'     },
  { value: 'AUDIO',     label: 'Audio'     }
];

const LEGACY_CHECKLIST_ITEM_TYPES: readonly InspectionFormItemType[] = ['SINGLE_CHOICE'];

// ─── Summary model ────────────────────────────────────────────────────────────

export interface InspectionFormSummary {
  total:    number;
  active:   number;
  draft:    number;
  inactive: number;
}

// ─── Component ────────────────────────────────────────────────────────────────

@Component({
  selector: 'app-inspection-form-list',
  templateUrl: './inspection-form-list.component.html',
  styleUrls: ['./inspection-form-list.component.scss']
})
export class InspectionFormListComponent implements OnInit {

  // ── Meta ─────────────────────────────────────────────────────────────────
  masterScreen: MasterScreen;
  permission: Permission;
  columnConfig: ColumnConfig[];
  langRoute = 'en';

  // ── Table data ───────────────────────────────────────────────────────────
  rowData: InspectionForm[] = [];
  loading = false;

  // ── Summary cards ────────────────────────────────────────────────────────
  summary: InspectionFormSummary = { total: 0, active: 0, draft: 0, inactive: 0 };
  summaryLoading = false;

  // ── Search + pagination ──────────────────────────────────────────────────
  searchText = '';
  currentPage = 1;
  pageSize = 10;
  totalItems = 0;
  totalPages = 1;
  private searchDebounceHandle: ReturnType<typeof setTimeout> | null = null;

  // ── Status filter ─────────────────────────────────────────────────────────
  /** '' = all, 'ACTIVE' | 'DRAFT' | 'INACTIVE' */
  statusFilter: InspectionFormStatus | '' = '';
  readonly statusFilterOptions: { label: string; value: InspectionFormStatus | '' }[] = [
    { label: 'All',      value: ''         },
    { label: 'Active',   value: 'ACTIVE'   },
    { label: 'Draft',    value: 'DRAFT'    },
    { label: 'Inactive', value: 'INACTIVE' }
  ];

  // ── Modal: create / edit / view ──────────────────────────────────────────
  formGroup!: FormGroup;
  readonly createModalItemTypes   = CREATE_MODAL_ITEM_TYPES;
  readonly formNameMaxLength      = 100;
  readonly formDescriptionMaxLength = 600;
  readonly checklistQuestionMaxLength = 300;
  readonly checklistColumnAnswerType  = 'Answer Type';

  draftChecklistItems: InspectionFormItem[] = [];
  inspectionModalSaving = false;
  inspectionModalMode: 'create' | 'edit' | 'view' = 'create';
  viewRow: Partial<InspectionForm> | null = null;
  editingFormMeta: Partial<InspectionForm> | null = null;
  editModalLoading = false;

  checklistDragFromIndex: number | null = null;
  checklistDropTargetIndex: number | null = null;
  checklistRowErrors: Record<number, { label?: string; itemType?: string }> = {};

  // ── Assets dropdown ──────────────────────────────────────────────────────
  assets: any[] = [];
  assetsLoading = false;

  // ── Delete modal ─────────────────────────────────────────────────────────
  rowToDelete: InspectionForm | null = null;
  deleting = false;

  // ── Status toggle ─────────────────────────────────────────────────────────
  togglingStatusByFormId: Record<string, boolean> = {};

  // ─── Getters ───────────────────────────────────────────────────────────────

  get isViewMode(): boolean { return this.inspectionModalMode === 'view'; }

  get filteredRows(): InspectionForm[] { return this.rowData; }

  get assetsForFormModal(): any[] {
    return this.assets.filter(a => this.isAssetRecordActive(a));
  }

  get assetsForFormModalOptions(): any[] {
    const base = this.assetsForFormModal;
    const selected: string[] = this.formGroup?.get('assetIds')?.value || [];
    const extra: any[] = [];
    for (const id of selected) {
      const idStr = String(id);
      if (!idStr) continue;
      if (base.some(a => String(a.assetId ?? a.id) === idStr)) continue;
      const a = this.assets.find((x: any) => String(x.assetId ?? x.id) === idStr);
      if (a) extra.push(a);
    }
    return [...base, ...extra];
  }

  get isTechnician(): boolean {
    return this.getCurrentRoleName().toUpperCase() === 'TECHNICIAN';
  }

  get canManageInspectionForms(): boolean {
    if (this.isTechnician) return false;
    try {
      const r = localStorage.getItem('asatrax_role');
      if (!r) return true;
      const role = JSON.parse(r);
      if (role?.roleName === 'Admin') return true;
      if (role?.roleName === 'Inspector') return false;
      const screens = role?.screens || [];
      const formScreen = screens.find((s: any) =>
        String(s.screenName || '').toLowerCase().includes('inspection form') &&
        (s.create === true || s.create === 'true' || s.edit === true)
      );
      return !!formScreen || true;
    } catch { return true; }
  }

  get isEditingPublishedForm(): boolean {
    const status = this.normalizeFormStatus(this.editingFormMeta?.status);
    return status === 'ACTIVE' || status === 'INACTIVE';
  }

  // ─── Constructor ───────────────────────────────────────────────────────────

  constructor(
    private fb:                FormBuilder,
    private route:             ActivatedRoute,
    private router:            Router,
    private lang:              LangService,
    private inspectionService: InspectionService,
    private auth:              AuthService,
    private ngZone:            NgZone,
    private notify:            NotifierService,
    private modal:             NgbModal
  ) {
    this.masterScreen = new MasterScreen();
    this.permission   = new Permission();
    this.columnConfig = [
      { columnName: '#Id',     columnKey: 'formId',    dataType: 'String' },
      { columnName: 'Name',    columnKey: 'name',      dataType: 'String' },
      { columnName: 'Version', columnKey: 'version',   dataType: 'Number' },
      { columnName: 'Status',  columnKey: 'status',    dataType: 'String' },
      { columnName: 'Items',   columnKey: 'itemCount', dataType: 'Number' }
    ];
    this.masterScreen.id          = 'InspectionForm';
    this.masterScreen.name        = 'Inspection Forms';
    this.masterScreen.description = 'Define inspection types (forms) and their checklists.';
    this.route.params.subscribe((params: any) => this.lang.changeLang(params['language']));
  }

  // ─── Lifecycle ─────────────────────────────────────────────────────────────

  ngOnInit(): void {
    this.langRoute = this.lang.getLanguage() || 'en';
    this.permission.create = this.canManageInspectionForms;
    this.permission.edit   = this.canManageInspectionForms;
    this.permission.delete = this.canManageInspectionForms;
    this.permission.view   = true;
    this.initForm();
    this.loadAssets();
    this.loadSummary();
    this.query();
  }

  // ─── Summary ────────────────────────────────────────────────────────────────

  /**
   * Loads aggregate counts for the summary cards.
   * Falls back to computing from the current page if the API has no dedicated endpoint.
   */
  loadSummary(): void {
    this.summaryLoading = true;
    this.inspectionService.getFormsPage({ page: 0, size: 1, search: '', status: '', startDate: '', endDate: '' })
      .then(data => {
        // If backend provides counts per status, map them here.
        // Otherwise we derive from totalElements + a second pass.
        const total = Number(data?.totalElements ?? 0);

        // Attempt to read from response summary block (optional backend field)
        // const s = data?.summary ?? data?.statusCounts ?? null;
        // if (s) {
        //   this.summary = {
        //     total,
        //     active:   Number(s.active   ?? s.ACTIVE   ?? 0),
        //     draft:    Number(s.draft     ?? s.DRAFT     ?? 0),
        //     inactive: Number(s.inactive  ?? s.INACTIVE  ?? 0)
        //   };
        //   return;
        // }

        // No dedicated summary endpoint: fetch all three status counts in parallel
        const countFor = (status: string) =>
          this.inspectionService
            .getFormsPage({ page: 0, size: 1, search: '', status, startDate: '', endDate: '' })
            .then(d => Number(d?.totalElements ?? 0))
            .catch(() => 0);

        Promise.all([countFor('ACTIVE'), countFor('DRAFT'), countFor('INACTIVE')])
          .then(([active, draft, inactive]) => {
            this.ngZone.run(() => {
              this.summary = { total, active, draft, inactive };
            });
          });
      })
      .catch(() => {
        this.ngZone.run(() => {
          this.summary = { total: 0, active: 0, draft: 0, inactive: 0 };
        });
      })
      .finally(() => {
        this.ngZone.run(() => { this.summaryLoading = false; });
      });
  }

  // ─── Navigation to create page ─────────────────────────────────────────────

  goToCreateForm(): void {
    this.router.navigate(['/', this.langRoute, 'home', 'inspection-forms', 'create']);
  }

  goToEditForm(row: InspectionForm): void {
    if (!row.formId) return;
    if (!this.isDraftForm(row)) {
      this.notify.notify('warning', 'Only draft forms can be edited');
      return;
    }
    this.router.navigate(['/', this.langRoute, 'home', 'inspection-forms', 'edit', row.formId]);
  }

  // ─── Status filter ─────────────────────────────────────────────────────────

  onStatusFilterChange(value: InspectionFormStatus | ''): void {
    this.statusFilter = value;
    this.currentPage = 1;
    this.loadFormsPage(1);
  }

  // ─── Form init ─────────────────────────────────────────────────────────────

  initForm(): void {
    this.formGroup = this.fb.group({
      formId:      [null],
      name:        ['', [Validators.required, inspectionFormNameValidator()]],
      description: ['', [Validators.maxLength(600)]],
      assetIds:    [[] as string[], [this.formAssetIdsValidator.bind(this)]]
    });
  }

  // ─── Assets ────────────────────────────────────────────────────────────────

  private toList(data: any): any[] {
    if (Array.isArray(data))            return data;
    if (Array.isArray(data?.data))      return data.data;
    if (Array.isArray(data?.list))      return data.list;
    if (Array.isArray(data?.content))   return data.content;
    if (Array.isArray(data?.records))   return data.records;
    if (Array.isArray(data?.result))    return data.result;
    if (Array.isArray(data?.payload))   return data.payload;
    return [];
  }

  loadAssets(): void {
    this.assetsLoading = true;
    this.auth.queryService('assets', {})
      .then((data: any) => this.ngZone.run(() => {
        this.assets = this.toList(data);
        this.formGroup?.get('assetIds')?.updateValueAndValidity({ emitEvent: false });
      }))
      .catch(() => this.ngZone.run(() => { this.assets = []; }))
      .finally(() => this.ngZone.run(() => { this.assetsLoading = false; }));
  }

  private formAssetIdsValidator(control: AbstractControl): ValidationErrors | null {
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

  private isAssetRecordActive(x: any): boolean {
    if (x == null) return false;
    const status = (x.status ?? x.assetStatus ?? '').toString().toLowerCase();
    if (x.active === false || x.active === 'false') return false;
    if (['inactive', 'disposed', 'retired', 'deleted'].includes(status)) return false;
    if (x.active === true  || x.active === 'true')  return true;
    return !status || status === 'active';
  }

  assetOptionLabel(a: any): string { return (a?.assetName ?? a?.name ?? a?.assetId ?? a?.id ?? '') as string; }
  assetOptionValue(a: any): string { return String(a?.assetId ?? a?.id ?? ''); }

  formAssetsDisplay(row: Partial<InspectionForm>): string {
    const names = row.assetNames;
    if (names) return names;
    const ids = row.assetIds;
    if (ids?.length) return ids.length === 1 ? ids[0] : `${ids.length} selected`;
    return '—';
  }

  private formAssetIdsFromRow(row: InspectionForm): string[] {
    if (Array.isArray(row.assetIds) && row.assetIds.length) return row.assetIds.map(x => String(x));
    return [];
  }

  private assetIdsFromFormValue(raw: { assetIds?: string[] | null }): string[] {
    return Array.isArray(raw.assetIds)
      ? raw.assetIds.map(x => String(x)).filter(id => id !== '')
      : [];
  }

  // ─── API helpers ───────────────────────────────────────────────────────────

  private unwrapInspectionForm(data: any, fallback: InspectionForm): InspectionForm {
    const raw = data?.data ?? data;
    if (raw && typeof raw === 'object' && raw.formId != null) return { ...fallback, ...raw } as InspectionForm;
    return fallback;
  }

  private buildPublishedFormUpdatePayload(
    formId: string,
    raw: { name?: string; description?: string; assetIds?: string[] },
    status: InspectionFormStatus
  ): Pick<InspectionForm, 'formId' | 'name' | 'description' | 'status' | 'assetIds'> {
    return {
      formId,
      name:        String(raw.name        ?? '').trim(),
      description: String(raw.description ?? '').trim(),
      status,
      assetIds: this.assetIdsFromFormValue(raw)
    };
  }

  private apiResponseMessage(body: any): string | null {
    if (body == null) return null;
    if (typeof body === 'string') return body.trim() || null;
    if (typeof body !== 'object') return null;
    const direct = body.message ?? body.errorMessage ?? body.msg ?? body.detail;
    if (typeof direct === 'string' && direct.trim()) return direct.trim();
    if (typeof body.error === 'string' && body.error.trim()) return body.error.trim();
    if (body.error && typeof body.error === 'object') {
      const nested = body.error.message ?? body.error.error;
      if (typeof nested === 'string' && nested.trim()) return nested.trim();
    }
    return null;
  }

  private assertApiSuccess(res: any, fallback: string): void {
    const code = res?.code;
    if (code != null && code !== '0000' && code !== 0) {
      throw Object.assign(new Error(this.apiResponseMessage(res) || fallback), { apiResponse: res });
    }
  }

  private getApiErrorMessage(err: any, fallback: string): string {
    if (err?.apiResponse) return this.apiResponseMessage(err.apiResponse) || fallback;
    if (err instanceof HttpErrorResponse || err?.error !== undefined) {
      const raw = err.error;
      if (typeof raw === 'string') {
        try { return this.apiResponseMessage(JSON.parse(raw)) || raw.trim() || fallback; }
        catch { return raw.trim() || fallback; }
      }
      return this.apiResponseMessage(raw) || fallback;
    }
    const fromBody = this.apiResponseMessage(err);
    if (fromBody) return fromBody;
    const m = typeof err?.message === 'string' ? err.message.trim() : '';
    if (m && !/^Http failure response/i.test(m)) return m;
    return fallback;
  }

  getModalFieldError(controlName: string, fieldLabel: string): string {
    return getFormError(this.formGroup.get(controlName), fieldLabel);
  }

  // ─── Pagination + search ───────────────────────────────────────────────────

  query(): void { this.loadFormsPage(this.currentPage); }

  refreshPage(): void {
    this.loadSummary();
    this.query();
  }

  onSearchInput(): void {
    if (this.searchDebounceHandle) clearTimeout(this.searchDebounceHandle);
    this.searchDebounceHandle = setTimeout(() => {
      this.currentPage = 1;
      this.loadFormsPage(1);
    }, 400);
  }

  onPageChange(page: number): void {
    if (page < 1 || (this.totalPages > 0 && page > this.totalPages) || page === this.currentPage) return;
    this.loadFormsPage(page);
  }

  get paginationRangeText(): string {
    if (this.totalItems === 0) return 'Showing 0–0 of 0';
    const start = (this.currentPage - 1) * this.pageSize + 1;
    const end   = Math.min(this.currentPage * this.pageSize, this.totalItems);
    return `Showing ${start}–${end} of ${this.totalItems}`;
  }

  get visiblePageItems(): Array<number | '...'> {
    return this.buildVisiblePageItems(this.currentPage, this.totalPages);
  }

  private buildVisiblePageItems(cur: number, total: number): Array<number | '...'> {
    if (total <= 7) return Array.from({ length: total }, (_, i) => i + 1);
    if (cur <= 4)   return [1, 2, 3, 4, 5, '...', total];
    if (cur >= total - 3) return [1, '...', total - 4, total - 3, total - 2, total - 1, total];
    return [1, '...', cur - 1, cur, cur + 1, '...', total];
  }

  private loadFormsPage(page: number): void {
    this.loading = true;
    this.inspectionService.getFormsPage({
      page:      Math.max(page - 1, 0),
      size:      this.pageSize,
      search:    this.searchText?.trim() || '',
      status:    this.statusFilter,
      startDate: '',
      endDate:   ''
    }).then(data => {
      this.rowData     = data?.content        || [];
      this.totalItems  = Number(data?.totalElements ?? 0);
      this.totalPages  = Math.max(Number(data?.totalPages ?? 1), 1);
      this.currentPage = Number(data?.number  ?? 0) + 1;
      this.pageSize    = Number(data?.size    ?? this.pageSize);
    }).catch(err => {
      this.rowData = []; this.totalItems = 0; this.totalPages = 1;
      console.error(err);
    }).finally(() => { this.loading = false; });
  }

  // ─── Status helpers ────────────────────────────────────────────────────────

  private normalizeFormStatus(status: InspectionFormStatus | string | null | undefined): InspectionFormStatus | null {
    if (status === 'DRAFT' || status === 'ACTIVE' || status === 'INACTIVE') return status;
    return null;
  }

  isDraftForm(row: InspectionForm): boolean {
    return this.normalizeFormStatus(row?.status) === 'DRAFT';
  }

  isEditableForm(row: InspectionForm): boolean {
    return this.isDraftForm(row);
  }

  isToggleableForm(row: InspectionForm): boolean {
    const s = this.normalizeFormStatus(row?.status);
    return s === 'ACTIVE' || s === 'INACTIVE';
  }

  isDeletableForm(row: InspectionForm): boolean {
    const s = this.normalizeFormStatus(row?.status);
    return s === 'DRAFT' || s === 'ACTIVE' || s === 'INACTIVE';
  }

  isTogglingStatus(row: InspectionForm): boolean {
    return !!row?.formId && !!this.togglingStatusByFormId[row.formId];
  }

  toggleStatusButtonLabel(row: InspectionForm): string {
    return this.normalizeFormStatus(row?.status) === 'ACTIVE' ? 'Set inactive' : 'Set active';
  }

  toggleFormStatus(row: InspectionForm): void {
    const id      = row?.formId;
    const current = this.normalizeFormStatus(row?.status);
    if (!id || (current !== 'ACTIVE' && current !== 'INACTIVE') || this.isTogglingStatus(row)) return;
    this.togglingStatusByFormId[id] = true;

    this.inspectionService.toggleFormStatus(id)
      .then((res: any) => {
        this.assertApiSuccess(res, 'Failed to toggle form status');
        const updated = res?.data ?? res;
        const next = this.normalizeFormStatus(updated?.status);
        if (!next) throw Object.assign(new Error('Failed to toggle form status'), { apiResponse: res });
        const target = this.rowData.find(x => x.formId === id);
        if (target) target.status = next;
        row.status = next;
        // Refresh summary counters after toggle
        this.loadSummary();
        this.notify.notify('success', next === 'ACTIVE' ? 'Form activated' : 'Form deactivated');
      })
      .catch(err => this.notify.notify('error', this.getApiErrorMessage(err, 'Failed to toggle form status')))
      .finally(() => { this.togglingStatusByFormId[id] = false; });
  }

  // ─── Delete ────────────────────────────────────────────────────────────────

  openDelete(row: InspectionForm, content: unknown): void {
    if (!row?.formId) return;
    this.deleting    = false;
    this.rowToDelete = row;
    this.modal.open(content, { ariaLabelledBy: 'modal-basic-title', size: 'sm', backdrop: 'static' });
  }

  deleteRow(): void {
    const row = this.rowToDelete;
    if (!row?.formId) return;
    if (!this.isDeletableForm(row)) {
      this.notify.notify('error', 'This form cannot be deleted');
      this.rowToDelete = null;
      this.modal.dismissAll();
      return;
    }
    this.deleting = true;
    this.inspectionService.deleteForm(row.formId)
      .then((res: any) => {
        this.assertApiSuccess(res, 'Failed to delete form');
        this.notify.notify('success', 'Form deleted');
        this.rowToDelete = null;
        this.modal.dismissAll();
        this.loadSummary();
        this.query();
      })
      .catch(err => this.notify.notify('error', this.getApiErrorMessage(err, 'Failed to delete form')))
      .finally(() => {
        this.deleting = false;
        this.modal.dismissAll();
      });
  }

  // ─── Create / edit / view modal ────────────────────────────────────────────

  openCreateInspectionModal(content: unknown): void {
    this.inspectionModalMode = 'create';
    this.viewRow             = null;
    this.editModalLoading    = false;
    this.editingFormMeta     = null;
    this.checklistRowErrors  = {};
    this.draftChecklistItems = [];
    this.formGroup.enable({ emitEvent: false });
    this.formGroup.reset({ formId: null, name: '', description: '', assetIds: [] });
    const ref = this.modal.open(content, { size: 'lg', backdrop: 'static' });
    this.attachModalCleanup(ref);
  }

  openRowInspectionModal(row: InspectionForm, mode: 'edit' | 'view', content: unknown): void {
    if (!row.formId) return;
    if (mode === 'edit' && !this.isDraftForm(row)) {
      this.notify.notify('warning', 'Only draft forms can be edited');
      return;
    }
    this.inspectionModalMode = mode;
    this.viewRow             = null;
    this.editModalLoading    = true;
    this.editingFormMeta     = null;
    this.checklistRowErrors  = {};
    this.draftChecklistItems = [];
    this.formGroup.reset();
    this.formGroup.enable({ emitEvent: false });
    const ref = this.modal.open(content, { size: 'lg', backdrop: 'static' });
    this.attachModalCleanup(ref);

    Promise.all([
      this.inspectionService.getForm(row.formId),
      this.inspectionService.getFormItems(row.formId)
    ]).then(([formData, items]) => {
      const f    = this.unwrapInspectionForm(formData, row);
      const list = Array.isArray(items) ? items : [];
      this.draftChecklistItems = list.map(it => ({
        formItemId: it.formItemId,
        formId:     it.formId ?? f.formId,
        sequence:   it.sequence ?? 0,
        label:      it.label    ?? '',
        itemType:   it.itemType,
        required:   !!it.required,
        options:    [...(it.options || [])],
        partName:   it.partName ?? ''
      }));
      this.normalizeChecklistSequences();
      const assetIds = this.formAssetIdsFromRow(f);
      if (mode === 'view') {
        this.viewRow         = { ...f, assetIds: assetIds.length ? assetIds : f.assetIds };
        this.editingFormMeta = null;
      } else {
        this.editingFormMeta = { ...f };
        this.formGroup.patchValue({ formId: f.formId ?? null, name: f.name ?? '', description: f.description ?? '', assetIds });
        this.formGroup.get('assetIds')?.updateValueAndValidity({ emitEvent: false });
      }
    }).catch(err => {
      this.notify.notify('error', this.getApiErrorMessage(err, 'Failed to load form'));
      ref.dismiss();
    }).finally(() => {
      this.editModalLoading = false;
      if (mode !== 'view' && this.draftChecklistItems.length > 0) this.queueResizeChecklistLabelTextareas();
    });
  }

  private attachModalCleanup(ref: NgbModalRef): void {
    ref.result.then(() => undefined, () => undefined).finally(() => this.resetInspectionModalState());
  }

  private resetInspectionModalState(): void {
    this.formGroup.enable({ emitEvent: false });
    this.inspectionModalMode  = 'create';
    this.viewRow              = null;
    this.editModalLoading     = false;
    this.editingFormMeta      = null;
    this.inspectionModalSaving = false;
    this.checklistRowErrors   = {};
    this.draftChecklistItems  = [];
    this.formGroup.reset({ formId: null, name: '', description: '', assetIds: [] });
    this.checklistDragFromIndex   = null;
    this.checklistDropTargetIndex = null;
  }

  submitInspectionModal(modal: { dismiss: () => void }, status?: InspectionFormStatus): void {
    if (this.isViewMode) return;
    if (this.inspectionModalMode === 'edit') {
      this.isEditingPublishedForm
        ? this.submitPublishedFormEdit(modal)
        : this.submitEditInspectionModal(modal, status ?? 'DRAFT');
    } else {
      this.submitCreateInspectionModal(modal, status ?? 'ACTIVE');
    }
  }

  // ─── Checklist management ──────────────────────────────────────────────────

  addChecklistRow(): void {
    this.draftChecklistItems.push({ sequence: this.draftChecklistItems.length + 1, label: '', itemType: 'TEXT', required: false, options: [] });
    this.queueResizeChecklistLabelTextareas();
  }

  removeChecklistRow(index: number): void {
    this.draftChecklistItems.splice(index, 1);
    this.normalizeChecklistSequences();
    this.checklistRowErrors = {};
  }

  private validateDraftChecklist(): boolean {
    const allowedTypes = new Set<InspectionFormItemType>([
      ...CREATE_MODAL_ITEM_TYPES.map(t => t.value),
      ...LEGACY_CHECKLIST_ITEM_TYPES
    ]);
    const next: Record<number, { label?: string; itemType?: string }> = {};
    let ok = true;
    this.draftChecklistItems.forEach((it, i) => {
      const rowErr: { label?: string; itemType?: string } = {};
      const label = (it.label ?? '').trim();
      if (label.length === 0) return;
      if (label.length < 2) { rowErr.label = 'Question text must be at least 2 characters.'; ok = false; }
      else if (label.length > 300) { rowErr.label = 'Question text must be at most 300 characters.'; ok = false; }
      if (label.length >= 2 && !allowedTypes.has(it.itemType)) { rowErr.itemType = 'Select a valid answer type.'; ok = false; }
      if (Object.keys(rowErr).length) next[i] = rowErr;
    });
    this.checklistRowErrors = next;
    return ok;
  }

  private validateCreateChecklistForStatus(status: InspectionFormStatus): boolean {
    if (!this.validateDraftChecklist()) return false;
    if (status !== 'ACTIVE') return true;
    const hasValid = this.draftChecklistItems.some(it => (it.label ?? '').trim().length >= 2);
    if (hasValid) return true;
    if (this.draftChecklistItems.length === 0) { this.notify.notify('warning', 'Add a checklist with a label first.'); return false; }
    const next = { ...this.checklistRowErrors };
    this.draftChecklistItems.forEach((it, i) => {
      const label = (it.label ?? '').trim();
      if (label.length >= 2) return;
      const prev = next[i];
      next[i] = { ...prev, label: prev?.label || (label.length === 0 ? 'Add a label.' : 'Use at least 2 characters.') };
    });
    this.checklistRowErrors = next;
    this.notify.notify('warning', 'Use at least 2 characters in a label.');
    return false;
  }

  private buildChecklistItemsPayload(formId?: string): InspectionFormItem[] {
    return this.draftChecklistItems
      .filter(it => (it.label ?? '').trim().length >= 2)
      .map((it, i) => ({
        formItemId: it.formItemId,
        formId:     formId ?? it.formId,
        sequence:   i + 1,
        label:      (it.label ?? '').trim(),
        itemType:   it.itemType,
        required:   !!it.required,
        options:    it.itemType === 'SINGLE_CHOICE' ? (it.options || []) : undefined,
        partName:   it.partName ?? ''
      }));
  }

  private normalizeChecklistSequences(): void {
    this.draftChecklistItems.forEach((it, i) => { it.sequence = i + 1; });
  }

  // ─── Drag reorder ──────────────────────────────────────────────────────────

  onChecklistHandleDragStart(event: DragEvent, index: number): void {
    this.checklistDragFromIndex   = index;
    this.checklistDropTargetIndex = null;
    event.dataTransfer?.setData('text/plain', String(index));
    if (event.dataTransfer) event.dataTransfer.effectAllowed = 'move';
  }

  onChecklistHandleDragEnd(): void {
    this.checklistDragFromIndex   = null;
    this.checklistDropTargetIndex = null;
  }

  handleChecklistRowDragOver(event: DragEvent, index: number): void {
    if (this.isViewMode) return;
    if (this.checklistDragFromIndex === null) return;
    event.preventDefault();
    if (event.dataTransfer) event.dataTransfer.dropEffect = 'move';
    this.checklistDropTargetIndex = index;
  }

  handleChecklistRowDrop(event: DragEvent, dropIndex: number): void {
    if (this.isViewMode) return;
    event.preventDefault();
    const raw = this.checklistDragFromIndex ?? parseInt(event.dataTransfer?.getData('text/plain') ?? '', 10);
    if (Number.isNaN(raw) || raw === dropIndex) { this.onChecklistHandleDragEnd(); return; }
    const arr = this.draftChecklistItems;
    const n   = arr.length;
    const from = Math.max(0, Math.min(raw, n - 1));
    const to   = Math.max(0, Math.min(dropIndex, n - 1));
    if (from !== to) {
      const target = arr[from];
      const delta  = to < from ? -1 : 1;
      for (let i = from; i !== to; i += delta) arr[i] = arr[i + delta];
      arr[to] = target;
      this.normalizeChecklistSequences();
    }
    this.onChecklistHandleDragEnd();
  }

  trackChecklistByIndex(index: number): number { return index; }

  // ─── Textarea auto-resize ──────────────────────────────────────────────────

  private readonly checklistLabelTextareaMaxPx = 192;

  resizeChecklistLabelTextarea(ta: HTMLTextAreaElement | null): void {
    if (!ta) return;
    const max   = this.checklistLabelTextareaMaxPx;
    ta.style.height = 'auto';
    const next  = Math.min(Math.max(ta.scrollHeight, ta.offsetHeight), max);
    ta.style.height   = `${next}px`;
    ta.style.overflowY = ta.scrollHeight > max ? 'auto' : 'hidden';
  }

  private queueResizeChecklistLabelTextareas(): void {
    setTimeout(() => {
      document.querySelectorAll<HTMLTextAreaElement>('.inspection-forms-checklist-label-textarea')
        .forEach(el => this.resizeChecklistLabelTextarea(el));
    }, 0);
  }

  checklistItemTypeLabel(type: InspectionFormItemType | undefined): string {
    if (!type) return '—';
    const found = CREATE_MODAL_ITEM_TYPES.find(x => x.value === type);
    if (found) return found.label;
    if (type === 'SINGLE_CHOICE') return 'Single choice';
    return type;
  }

  // ─── Create form (modal) ───────────────────────────────────────────────────

  submitCreateInspectionModal(modal: { dismiss: () => void }, status: InspectionFormStatus): void {
    if (!this.formGroup.valid) { markAllTouched(this.formGroup); return; }
    if (!this.validateCreateChecklistForStatus(status)) { markAllTouched(this.formGroup); return; }
    this.normalizeChecklistSequences();
    const raw      = this.formGroup.getRawValue();
    const assetIds = this.assetIdsFromFormValue(raw);
    const payload  = { name: String(raw.name ?? '').trim(), description: String(raw.description ?? '').trim(), status, assetIds };

    this.inspectionModalSaving = true;
    this.inspectionService.createForm(payload)
      .then((res: any) => {
        const formId = res?.formId ?? res?.data?.formId;
        const ok     = res?.code === '0000' || res?.code === undefined;
        if (!formId || !ok) throw Object.assign(new Error(this.apiResponseMessage(res) || 'Failed to create form'), { apiResponse: res });
        const itemsPayload = this.buildChecklistItemsPayload(formId);
        if (itemsPayload.length === 0) {
          if (status === 'ACTIVE') throw new Error('Add a checklist with a label first.');
          return Promise.resolve({ withItems: false });
        }
        return this.inspectionService.saveFormItems(formId, itemsPayload,formId).then(() => ({ withItems: true }));
      })
      .then((meta: { withItems: boolean } | void) => {
        if (!meta) return;
        this.notify.notify('success', meta.withItems ? 'Form and checklist created' : 'Form created');
        modal.dismiss();
        this.loadSummary();
        this.query();
      })
      .catch((err: any) => this.notify.notify('error', this.getApiErrorMessage(err, 'Failed to create form or checklist')))
      .finally(() => { this.inspectionModalSaving = false; });
  }

  // ─── Edit published form (modal) ───────────────────────────────────────────

  submitPublishedFormEdit(modal: { dismiss: () => void }): void {
    if (!this.formGroup.valid || !this.editingFormMeta?.formId) { markAllTouched(this.formGroup); return; }
    const formId = this.editingFormMeta.formId;
    const status = this.normalizeFormStatus(this.editingFormMeta.status);
    if (status !== 'ACTIVE' && status !== 'INACTIVE') return;
    const raw     = this.formGroup.getRawValue();
    const payload = this.buildPublishedFormUpdatePayload(formId, raw, status);

    this.inspectionModalSaving = true;
    this.inspectionService.updateForm(payload)
      .then((res: any) => {
        this.assertApiSuccess(res, 'Failed to update form');
        const returnedIds = res?.data?.assetIds ?? res?.assetIds;
        if (Array.isArray(returnedIds) && returnedIds.length < payload.assetIds!.length) {
          this.notify.notify('warning', 'Some assets could not be linked and were removed from this form.');
        }
        this.notify.notify('success', res?.message || 'Form updated');
        modal.dismiss();
        this.query();
      })
      .catch((err: any) => this.notify.notify('error', this.getApiErrorMessage(err, 'Failed to update form')))
      .finally(() => { this.inspectionModalSaving = false; });
  }

  // ─── Edit draft form (modal) ───────────────────────────────────────────────

  submitEditInspectionModal(modal: { dismiss: () => void }, status: InspectionFormStatus = 'DRAFT'): void {
    if (!this.formGroup.valid || !this.editingFormMeta?.formId) { markAllTouched(this.formGroup); return; }
    if (status === 'ACTIVE') {
      if (!this.validateCreateChecklistForStatus('ACTIVE')) { markAllTouched(this.formGroup); return; }
    } else if (!this.validateDraftChecklist()) { markAllTouched(this.formGroup); return; }

    const formId   = this.editingFormMeta.formId;
    this.normalizeChecklistSequences();
    const raw      = this.formGroup.getRawValue();
    const assetIds = this.assetIdsFromFormValue(raw);
    const payload  = { ...this.editingFormMeta, name: String(raw.name ?? '').trim(), description: String(raw.description ?? '').trim(), status, assetIds };

    this.inspectionModalSaving = true;
    this.inspectionService.updateForm(payload)
      .then((res: any) => {
        this.assertApiSuccess(res, 'Failed to update form');
        const itemsPayload = this.buildChecklistItemsPayload(formId);
        if (itemsPayload.length === 0) {
          if (status === 'ACTIVE') throw new Error('Add a checklist with a label first.');
          return Promise.resolve(null);
        }
        return this.inspectionService.saveFormItems(formId, itemsPayload,formId);
      })
      .then((itemsRes: any) => {
        if (itemsRes != null) this.assertApiSuccess(itemsRes, 'Failed to update checklist');
        this.notify.notify('success', status === 'ACTIVE' ? 'Form published as active' : 'Form updated');
        modal.dismiss();
        this.loadSummary();
        this.query();
      })
      .catch((err: any) => this.notify.notify('error', this.getApiErrorMessage(err, 'Failed to update form or checklist')))
      .finally(() => { this.inspectionModalSaving = false; });
  }

  // ─── Role helpers (private) ────────────────────────────────────────────────

  private getCurrentRoleName(): string {
    const fromKey = localStorage.getItem('asatrax_rolename');
    if (fromKey?.trim()) return this.normalizeRoleName(fromKey);
    try {
      const r = localStorage.getItem('asatrax_role');
      if (r) { const role = JSON.parse(r); return this.normalizeRoleName(role?.roleName ?? role?.name); }
    } catch { /* ignore */ }
    try {
      const u = localStorage.getItem('astarax_user');
      if (u) { const user = JSON.parse(u); return this.normalizeRoleName(user?.roleName); }
    } catch { /* ignore */ }
    return '';
  }

  private normalizeRoleName(value: unknown): string {
    let name = String(value ?? '').trim();
    if (name.toUpperCase().startsWith('ROLE_')) name = name.slice(5).trim();
    return name;
  }
}
