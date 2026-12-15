import {
  Component,
  NgZone,
  OnDestroy,
  OnInit,
  TemplateRef,
  ViewChildren,
  QueryList,
  ElementRef,
  AfterViewChecked
} from '@angular/core';
import {
  AbstractControl,
  FormBuilder,
  FormGroup,
  ValidationErrors,
  ValidatorFn,
  Validators
} from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { NgbModal, NgbModalRef } from '@ng-bootstrap/ng-bootstrap';
import { NotifierService } from 'angular-notifier';

import { LangService } from '../../lang.service';
import { InspectionService } from '../../services/inspection.service';
import { AuthService } from '../../services/auth.service';
import { markAllTouched } from '../../utils/form.utils';
import { getFormError } from '../../shared/utils/form-error.util';
import {
  InspectionFormItem,
  InspectionFormItemType,
  InspectionFormStatus,
  InspectionForm
} from '../../models/inspection.model';

// ─── Constants ────────────────────────────────────────────────────────────────

const FORM_NAME_RE = /^[\p{L}\p{N} _-]+$/u;

function inspectionFormNameValidator(): ValidatorFn {
  return (ctrl: AbstractControl): ValidationErrors | null => {
    const raw = ctrl.value;
    if (raw == null || raw === '') return null;
    const trimmed = String(raw).trim();
    if (trimmed.length === 0) return { whitespace: true };
    if (trimmed.length < 2) return { minlength: { requiredLength: 2, actualLength: trimmed.length } };
    if (trimmed.length > 100) return { maxlength: { requiredLength: 100, actualLength: trimmed.length } };
    if (!FORM_NAME_RE.test(trimmed)) return { invalidCharacters: true };
    return null;
  };
}

export const CHECKLIST_ITEM_TYPES: { value: InspectionFormItemType; label: string }[] = [
  { value: 'YES_NO',    label: 'Yes / No'   },
  { value: 'PASS_FAIL', label: 'Pass / Fail' },
  { value: 'TEXT',      label: 'Text'        },
  { value: 'NUMBER',    label: 'Number'      },
  { value: 'DATE',      label: 'Date'        },
  { value: 'PHOTO',     label: 'Photo'       },
  { value: 'VIDEO',     label: 'Video'       },
  { value: 'AUDIO',     label: 'Audio'       }
];

// ─── Models ───────────────────────────────────────────────────────────────────

export interface SparePart {
  spareId: string;
  partName: string;
  partNumber: string;
}

export interface DraftChecklistItem {
  /** Assigned after save; undefined for new rows */
  formItemId?: string;
  label: string;
  itemType: InspectionFormItemType;
  required: boolean;
  sequence: number;
}

export interface PartChecklistState {
  part: SparePart;
  items: DraftChecklistItem[];
  /** Errors keyed by row index */
  rowErrors: Record<number, { label?: string }>;
}

// ─── Component ────────────────────────────────────────────────────────────────

@Component({
  selector: 'app-inspection-form-create',
  templateUrl: './inspection-form-create.component.html',
  styleUrls: ['./inspection-form-create.component.scss']
})
export class InspectionFormCreateComponent implements OnInit, OnDestroy, AfterViewChecked {

  // ── Public refs ──────────────────────────────────────────────────────────
  readonly itemTypes = CHECKLIST_ITEM_TYPES;
  readonly formNameMaxLength    = 100;
  readonly formDescMaxLength    = 600;
  readonly checklistLabelMaxLen = 300;

  langRoute = 'en';

  /** True when opened via inspection-forms/edit/:formId */
  isEditMode = false;
  editFormId: string | null = null;
  editingFormMeta: Partial<InspectionForm> | null = null;
  pageLoading = false;

  formGroup!: FormGroup;

  // ── Asset dropdown ───────────────────────────────────────────────────────
  assets: any[]       = [];
  assetsLoading       = false;

  // ── Parts list ───────────────────────────────────────────────────────────
  partsLoading                  = false;
  partStates: PartChecklistState[] = [];

  // ── Active checklist modal ───────────────────────────────────────────────
  activePartState: PartChecklistState | null = null;
  /** Draft row being composed in the modal add-item form */
  draftItem: { label: string; itemType: InspectionFormItemType; required: boolean } = {
    label: '', itemType: 'PASS_FAIL', required: false
  };
  draftItemError = '';
  private checklistModalRef: NgbModalRef | null = null;

  // ── Submit ───────────────────────────────────────────────────────────────
  saving = false;

  // ── Private ──────────────────────────────────────────────────────────────
  private _needResizeTa = false;

  @ViewChildren('clLabelTa') clLabelTas!: QueryList<ElementRef<HTMLTextAreaElement>>;

  constructor(
    private fb:               FormBuilder,
    private route:            ActivatedRoute,
    private router:           Router,
    private lang:             LangService,
    private inspectionService: InspectionService,
    private auth:             AuthService,
    private ngZone:           NgZone,
    private notify:           NotifierService,
    private modal:            NgbModal
  ) {}

  // ─── Lifecycle ─────────────────────────────────────────────────────────────

  ngOnInit(): void {
    this.route.params.subscribe((p: any) => this.lang.changeLang(p['language']));
    this.langRoute = this.lang.getLanguage() || 'en';
    this.initForm();
    this.loadAssets();

    const formId = this.route.snapshot.paramMap.get('formId');
    if (formId) {
      this.isEditMode = true;
      this.editFormId = formId;
      this.loadFormForEdit(formId);
    }
  }

  ngAfterViewChecked(): void {
    if (this._needResizeTa) {
      this._needResizeTa = false;
      this.clLabelTas.forEach(ref => this.resizeTa(ref.nativeElement));
    }
  }

  ngOnDestroy(): void {
    this.checklistModalRef?.dismiss();
  }

  // ─── Form setup ────────────────────────────────────────────────────────────

  private initForm(): void {
    this.formGroup = this.fb.group({
      name:        ['', [Validators.required, inspectionFormNameValidator()]],
      description: ['', [Validators.maxLength(this.formDescMaxLength)]],
      assetId:     ['', [Validators.required]]
    });

    this.formGroup.get('assetId')!.valueChanges.subscribe(val => this.onAssetSelected(val));
  }

  // ─── Field helpers ─────────────────────────────────────────────────────────

  getFieldError(name: string, label: string): string {
    return getFormError(this.formGroup.get(name), label);
  }

  get nameCharCount(): number { return this.formGroup.get('name')?.value?.length ?? 0; }
  get descCharCount(): number { return this.formGroup.get('description')?.value?.length ?? 0; }

  // ─── Assets ────────────────────────────────────────────────────────────────

  private toList(data: any): any[] {
    if (Array.isArray(data))          return data;
    if (Array.isArray(data?.data))    return data.data;
    if (Array.isArray(data?.content)) return data.content;
    if (Array.isArray(data?.list))    return data.list;
    if (Array.isArray(data?.records)) return data.records;
    return [];
  }

  loadAssets(): void {
    this.assetsLoading = true;
    this.auth.queryService('assets', {})
      .then((data: any) => this.ngZone.run(() => {
        this.assets = this.toList(data).filter((a: any) => this.isAssetActive(a));
      }))
      .catch(() => this.ngZone.run(() => { this.assets = []; }))
      .finally(() => this.ngZone.run(() => { this.assetsLoading = false; }));
  }

  private isAssetActive(a: any): boolean {
    if (!a) return false;
    if (a.active === false || a.active === 'false') return false;
    const s = (a.status ?? a.assetStatus ?? '').toString().toLowerCase();
    if (['inactive', 'disposed', 'retired', 'deleted'].includes(s)) return false;
    return true;
  }

  assetLabel(a: any): string { return a?.assetName ?? a?.name ?? a?.assetId ?? a?.id ?? ''; }
  assetValue(a: any): string { return String(a?.assetId ?? a?.id ?? ''); }

  // ─── Parts loading ─────────────────────────────────────────────────────────

  private onAssetSelected(assetId: string): void {
    this.loadPartsForAsset(assetId);
  }

  private loadPartsForAsset(assetId: string, existingItems?: InspectionFormItem[]): void {
    this.partStates = [];
    if (!assetId) return;

    this.partsLoading = true;
    this.auth.queryService(`asset/spare/${assetId}`, {})
      .then((data: any) => this.ngZone.run(() => {
        const parts: SparePart[] = this.toList(data).map((p: any) => ({
          spareId:    p.spareId    ?? p.id ?? '',
          partName:   p.partName   ?? p.name ?? '',
          partNumber: p.partNumber ?? ''
        }));
        this.partStates = parts.map(part => ({
          part,
          items: [],
          rowErrors: {}
        }));
        if (existingItems?.length) {
          this.applyItemsToPartStates(existingItems);
        }
      }))
      .catch(() => this.ngZone.run(() => {
        this.partStates = [];
        this.notify.notify('error', 'Failed to load parts for this asset.');
      }))
      .finally(() => this.ngZone.run(() => { this.partsLoading = false; }));
  }

  private loadFormForEdit(formId: string): void {
    this.pageLoading = true;
    Promise.all([
      this.inspectionService.getForm(formId),
      this.inspectionService.getFormItems(formId)
    ])
      .then(([formData, items]) => this.ngZone.run(() => {
        const f = this.unwrapInspectionForm(formData);
        const status = (f.status ?? '').toString().toUpperCase();
        if (status !== 'DRAFT') {
          this.notify.notify('warning', 'Only draft forms can be edited');
          this.navigateBack();
          return;
        }
        this.editingFormMeta = { ...f };
        this.editFormId = formId;
        const assetIds = Array.isArray(f.assetIds) ? f.assetIds.map(x => String(x)).filter(Boolean) : [];
        const assetId = assetIds[0] ?? '';
        this.formGroup.patchValue({
          name:        f.name ?? '',
          description: f.description ?? '',
          assetId
        }, { emitEvent: false });
        const list = Array.isArray(items) ? items : [];
        if (assetId) {
          this.loadPartsForAsset(assetId, list);
        }
      }))
      .catch((err: any) => this.ngZone.run(() => {
        this.notify.notify('error', this.errMsg(err, 'Failed to load form'));
        this.navigateBack();
      }))
      .finally(() => this.ngZone.run(() => { this.pageLoading = false; }));
  }

  private unwrapInspectionForm(data: any): InspectionForm {
    const raw = data?.data ?? data;
    if (raw && typeof raw === 'object' && raw.formId != null) return raw as InspectionForm;
    return (raw ?? {}) as InspectionForm;
  }

  private applyItemsToPartStates(items: InspectionFormItem[]): void {
    const bySpare = new Map<string, DraftChecklistItem[]>();
    for (const it of items) {
      const sid = String(it.spareId ?? '').trim();
      const draft: DraftChecklistItem = {
        formItemId: it.formItemId,
        label:      it.label ?? '',
        itemType:   it.itemType ?? 'PASS_FAIL',
        required:   !!it.required,
        sequence:   it.sequence ?? 0
      };
      if (!bySpare.has(sid)) bySpare.set(sid, []);
      bySpare.get(sid)!.push(draft);
    }
    for (const ps of this.partStates) {
      const sid = ps.part.spareId;
      const list = (bySpare.get(sid) ?? []).sort((a, b) => a.sequence - b.sequence);
      ps.items = list;
      this.renumberItems(ps);
    }
  }

  // ─── Progress helpers ──────────────────────────────────────────────────────

  get completedPartsCount(): number {
    return this.partStates.filter(ps => ps.items.length > 0).length;
  }

  get totalChecklistItems(): number {
    return this.partStates.reduce((n, ps) => n + ps.items.length, 0);
  }

  get progressPct(): number {
    if (!this.partStates.length) return 0;
    return Math.round((this.completedPartsCount / this.partStates.length) * 100);
  }

  checklistItemTypeLabel(type: InspectionFormItemType | undefined): string {
    if (!type) return '—';
    return this.itemTypes.find(x => x.value === type)?.label ?? type;
  }

  // ─── Checklist modal ───────────────────────────────────────────────────────

  openChecklistModal(ps: PartChecklistState, tpl: TemplateRef<any>): void {
    this.activePartState = ps;
    this.resetDraftItem();
    this.checklistModalRef = this.modal.open(tpl, {
      size: 'lg',
      backdrop: 'static',
      scrollable: true
    });
    this.checklistModalRef.result.finally(() => {
      this.activePartState = null;
      this.resetDraftItem();
    });
  }

  dismissChecklistModal(): void {
    this.checklistModalRef?.dismiss();
    this.checklistModalRef = null;
  }

  private resetDraftItem(): void {
    this.draftItem = { label: '', itemType: 'PASS_FAIL', required: false };
    this.draftItemError = '';
  }

  addDraftItemToModal(): void {
    const label = (this.draftItem.label ?? '').trim();
    if (label.length < 2) {
      this.draftItemError = label.length === 0
        ? 'Question text is required.'
        : 'Must be at least 2 characters.';
      return;
    }
    if (label.length > this.checklistLabelMaxLen) {
      this.draftItemError = `Must be at most ${this.checklistLabelMaxLen} characters.`;
      return;
    }
    this.draftItemError = '';
    if (!this.activePartState) return;
    this.activePartState.items.push({
      label,
      itemType: this.draftItem.itemType,
      required: this.draftItem.required,
      sequence: this.activePartState.items.length + 1
    });
    this.renumberItems(this.activePartState);
    this.resetDraftItem();
    this._needResizeTa = true;
  }

  removeChecklistItem(ps: PartChecklistState, index: number): void {
    ps.items.splice(index, 1);
    this.renumberItems(ps);
    ps.rowErrors = {};
  }

  private renumberItems(ps: PartChecklistState): void {
    ps.items.forEach((it, i) => { it.sequence = i + 1; });
  }

  /** Auto-grow textarea inside modal */
  readonly taMaxPx = 160;

  resizeTa(el: HTMLTextAreaElement | null): void {
    if (!el) return;
    el.style.height = 'auto';
    el.style.height = Math.min(el.scrollHeight, this.taMaxPx) + 'px';
    el.style.overflowY = el.scrollHeight > this.taMaxPx ? 'auto' : 'hidden';
  }

  trackByIndex(i: number): number { return i; }

  // ─── Drag-reorder inside modal ─────────────────────────────────────────────

  dragFromIdx: number | null = null;
  dragOverIdx: number | null = null;

  onDragStart(i: number, event: DragEvent): void {
    this.dragFromIdx = i;
    if (event.dataTransfer) event.dataTransfer.effectAllowed = 'move';
  }

  onDragOver(i: number, event: DragEvent): void {
    if (this.dragFromIdx === null) return;
    event.preventDefault();
    this.dragOverIdx = i;
  }

  onDrop(i: number, event: DragEvent): void {
    event.preventDefault();
    const from = this.dragFromIdx;
    if (from === null || from === i || !this.activePartState) { this.clearDrag(); return; }
    const items = this.activePartState.items;
    const moved = items.splice(from, 1)[0];
    items.splice(i, 0, moved);
    this.renumberItems(this.activePartState);
    this.clearDrag();
  }

  onDragEnd(): void { this.clearDrag(); }

  private clearDrag(): void {
    this.dragFromIdx = null;
    this.dragOverIdx = null;
  }

  // ─── Submit ────────────────────────────────────────────────────────────────

  private apiMsg(body: any): string | null {
    if (!body) return null;
    if (typeof body === 'string') return body.trim() || null;
    const m = body.message ?? body.errorMessage ?? body.msg ?? body.detail;
    if (typeof m === 'string' && m.trim()) return m.trim();
    return null;
  }

  private errMsg(err: any, fallback: string): string {
    if (err?.apiResponse) return this.apiMsg(err.apiResponse) || fallback;
    const raw = err?.error;
    if (raw) {
      if (typeof raw === 'string') {
        try { return this.apiMsg(JSON.parse(raw)) || raw.trim() || fallback; } catch { return raw.trim() || fallback; }
      }
      return this.apiMsg(raw) || fallback;
    }
    const m = typeof err?.message === 'string' ? err.message.trim() : '';
    if (m && !/^Http failure/i.test(m)) return m;
    return fallback;
  }

  /** Build checklist items payload for a specific part */
  private buildItemsPayload(ps: PartChecklistState, formId: string): InspectionFormItem[] {
    return ps.items
      .filter(it => it.label.trim().length >= 2)
      .map((it, i) => ({
        formId,
         spareId:   ps.part.spareId,
        sequence:  i + 1,
        label:     it.label.trim(),
        itemType:  it.itemType,
        required:  it.required
      }));
  }

  /**
   * Validates all parts that have at least one item.
   * Returns true if everything is clean.
   */
  private validateAllChecklists(): boolean {
    let ok = true;
    for (const ps of this.partStates) {
      ps.rowErrors = {};
      ps.items.forEach((it, i) => {
        const label = it.label.trim();
        if (label.length === 0) return;
        if (label.length < 2) {
          ps.rowErrors[i] = { label: 'Must be at least 2 characters.' };
          ok = false;
        }
      });
    }
    return ok;
  }

  submitDraft(): void  { this.doSubmit('DRAFT'); }
  submitActive(): void { this.doSubmit('ACTIVE'); }

  private assertApiSuccess(res: any, fallback: string): void {
    const code = res?.code;
    if (code != null && code !== '0000' && code !== 0) {
      throw Object.assign(new Error(this.apiMsg(res) || fallback), { apiResponse: res });
    }
  }

  private buildAllItemsForSave(formId: string): InspectionFormItem[] {
    return this.partStates
      .filter(ps => ps.items.length > 0)
      .flatMap(ps =>
        ps.items
          .filter(it => it.label.trim().length >= 2)
          .map((it, i) => ({
            formItemId: it.formItemId,
            formId,
            spareId:    ps.part.spareId,
            sequence:   i + 1,
            label:      it.label.trim(),
            itemType:   it.itemType,
            required:   it.required
          }))
      );
  }

  private doSubmitEdit(status: InspectionFormStatus): void {
    markAllTouched(this.formGroup);
    if (!this.formGroup.valid || !this.editFormId || !this.editingFormMeta) return;
    if (!this.validateAllChecklists()) {
      this.notify.notify('warning', 'Fix checklist errors before submitting.');
      return;
    }

    if (status === 'ACTIVE') {
      const hasAnyItem = this.partStates.some(ps => ps.items.length > 0);
      if (!hasAnyItem && this.partStates.length > 0) {
        this.notify.notify('warning', 'Add at least one checklist item to publish.');
        return;
      }
    }

    const raw = this.formGroup.getRawValue();
    const formId = this.editFormId;
    const assetIds = raw.assetId ? [raw.assetId] : [];
    const payload: Partial<InspectionForm> = {
      ...this.editingFormMeta,
      formId,
      name:        String(raw.name ?? '').trim(),
      description: String(raw.description ?? '').trim(),
      status,
      assetIds
    };
    const itemsPayload = this.buildAllItemsForSave(formId);

    this.saving = true;
    this.inspectionService.updateForm(payload)
      .then((res: any) => {
        this.assertApiSuccess(res, 'Failed to update form');
        if (itemsPayload.length === 0) {
          if (status === 'ACTIVE') throw new Error('Add at least one checklist item to publish.');
          return null;
        }
        return this.inspectionService.saveFormItems(formId, itemsPayload, formId);
      })
      .then((itemsRes: any) => {
        if (itemsRes != null) this.assertApiSuccess(itemsRes, 'Failed to update checklist');
        const partsCount = this.partStates.filter(ps => ps.items.length > 0).length;
        const msg = status === 'ACTIVE'
          ? `Form published (${partsCount} part checklist${partsCount !== 1 ? 's' : ''} saved)`
          : 'Form updated';
        this.notify.notify('success', msg);
        this.navigateBack();
      })
      .catch((err: any) => {
        this.notify.notify('error', this.errMsg(err, 'Failed to update form'));
      })
      .finally(() => { this.saving = false; });
  }

private doSubmit(status: InspectionFormStatus): void {
  if (this.isEditMode) {
    this.doSubmitEdit(status);
    return;
  }
  markAllTouched(this.formGroup);
  if (!this.formGroup.valid) return;
  if (!this.validateAllChecklists()) {
    this.notify.notify('warning', 'Fix checklist errors before submitting.');
    return;
  }

  if (status === 'ACTIVE') {
    const hasAnyItem = this.partStates.some(ps => ps.items.length > 0);
    if (!hasAnyItem && this.partStates.length > 0) {
      this.notify.notify('warning', 'Add at least one checklist item to publish.');
      return;
    }
  }

  const raw = this.formGroup.getRawValue();

  // Build all checklist items across all parts (spareId embedded per item)
  const allItems: InspectionFormItem[] = this.partStates
    .filter(ps => ps.items.length > 0)
    .flatMap(ps =>
      ps.items
        .filter(it => it.label.trim().length >= 2)
        .map((it, i) => ({
          spareId:  ps.part.spareId,
          sequence: i + 1,
          label:    it.label.trim(),
          itemType: it.itemType,
          required: it.required
        }))
    );

  const payload: Partial<InspectionForm> = {
    name:        String(raw.name ?? '').trim(),
    description: String(raw.description ?? '').trim(),
    status,
    assetIds:    raw.assetId ? [raw.assetId] : [],
    items:       allItems   // ← send everything in one shot
  };

  this.saving = true;

  this.inspectionService.createForm(payload)
    .then((res: any) => {
      const formId = res?.formId ?? res?.data?.formId;
      if (!formId) throw new Error(this.apiMsg(res) || 'Failed to create form');

      const partsCount = this.partStates.filter(ps => ps.items.length > 0).length;
      return { formId, partsCount };
    })
    .then(({ formId, partsCount }) => {
      const msg = status === 'ACTIVE'
        ? `Form published (${partsCount} part checklist${partsCount !== 1 ? 's' : ''} saved)`
        : 'Form saved as draft';
      this.notify.notify('success', msg);
      this.navigateBack();
    })
    .catch((err: any) => {
      this.notify.notify('error', this.errMsg(err, 'Failed to save form'));
    })
    .finally(() => { this.saving = false; });
}

  // ─── Navigation ────────────────────────────────────────────────────────────

  navigateBack(): void {
    this.router.navigate(['/', this.langRoute, 'home', 'inspection-forms']);
  }
}
