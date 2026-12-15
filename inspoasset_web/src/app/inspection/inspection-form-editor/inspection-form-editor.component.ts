import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { formValidAndTouched as formValidAndTouchedUtil } from '../../utils/form.utils';
import { LangService } from '../../lang.service';
import { InspectionService } from '../../services/inspection.service';
import {
  InspectionForm,
  InspectionFormItem,
  InspectionFormItemType,
  InspectionFormStatus
} from '../../models/inspection.model';
import { AtsValidatorService } from '../../services/ats-validator.service';
import { NotifierService } from 'angular-notifier';

const ITEM_TYPES: { value: InspectionFormItemType; label: string }[] = [
  { value: 'YES_NO', label: 'Yes/No' },
  { value: 'PASS_FAIL', label: 'Pass/Fail' },
  { value: 'TEXT', label: 'Text' },
  { value: 'NUMBER', label: 'Number' },
  { value: 'DATE', label: 'Date' },
  { value: 'IMAGE', label: 'Image' },
  { value: 'PHOTO', label: 'Photo' },
  { value: 'VIDEO', label: 'Video' },
  { value: 'AUDIO', label: 'Audio' }
];

@Component({
  selector: 'app-inspection-form-editor',
  templateUrl: './inspection-form-editor.component.html',
  styleUrls: ['./inspection-form-editor.component.scss']
})
export class InspectionFormEditorComponent implements OnInit {

  formId: string | null = null;
  isNewForm = false;
  formGroup!: FormGroup;
  formData: InspectionForm | null = null;
  items: InspectionFormItem[] = [];
  loading = false;
  savingForm = false;
  savingItems = false;
  readonly formStatuses: InspectionFormStatus[] = ['ACTIVE', 'INACTIVE'];
  readonly itemTypes = ITEM_TYPES;

  /** Phase 2: false = Inspector (view only, cannot edit form or checklist) */
  get canManageInspectionForms(): boolean {
    try {
      const r = localStorage.getItem('asatrax_role');
      if (!r) return true;
      const role = JSON.parse(r);
      if (role?.roleName === 'Admin') return true;
      if (role?.roleName === 'Inspector') return false;
      const screens = role?.screens || [];
      const formScreen = screens.find((s: any) =>
        (String(s.screenName || '').toLowerCase().includes('inspection form')) &&
        (s.create === true || s.create === 'true' || s.edit === true)
      );
      return !!formScreen || true;
    } catch {
      return true;
    }
  }

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private fb: FormBuilder,
    private lang: LangService,
    private inspectionService: InspectionService,
    private notify: NotifierService
  ) {}

  ngOnInit(): void {
    this.route.params.subscribe((params: any) => {
      const l = params['language'];
      if (l) this.lang.changeLang(l);
      this.formId = params['formId'] ?? null;
      this.isNewForm = this.formId === 'new' || !this.formId;
      this.initForm();
      if (this.isNewForm) {
        this.formGroup.reset({ status: 'ACTIVE' });
      } else if (this.formId) {
        this.loadForm();
        this.loadItems();
      }
    });
  }

  initForm(): void {
    this.formGroup = this.fb.group({
      formId: [null],
      name: ['', Validators.required],
      description: [''],
      status: ['ACTIVE', Validators.required]
    }, { validators: AtsValidatorService.whiteSpaceValidator() });
  }

  loadForm(): void {
    if (!this.formId) return;
    this.loading = true;
    this.inspectionService.getForm(this.formId).then((data: any) => {
      this.formData = data?.formId ? data : null;
      const payload: Partial<InspectionForm> = this.formData ?? {};
      this.formGroup.patchValue({
        formId: payload.formId,
        name: payload.name ?? '',
        description: payload.description ?? '',
        status: payload.status === 'INACTIVE' ? 'INACTIVE' : 'ACTIVE'
      });
    }).catch((err) => {
      console.error(err);
      this.notify.notify('error', err?.message || 'Failed to load form');
    }).finally(() => this.loading = false);
  }

  loadItems(): void {
    if (!this.formId) return;
    this.inspectionService.getFormItems(this.formId).then((data) => {
      this.items = Array.isArray(data) ? [...data] : [];
      this.normalizeSequences();
    }).catch((err) => {
      console.error(err);
      this.items = [];
    });
  }

  /** Ensure sequence 1, 2, 3, ... for display and save */
  normalizeSequences(): void {
    this.items.sort((a, b) => (a.sequence ?? 0) - (b.sequence ?? 0));
    this.items.forEach((it, i) => { it.sequence = i + 1; });
  }

  formValidAndTouched(control: string): boolean {
    return formValidAndTouchedUtil(this.formGroup, control);
  }

  createForm(): void {
    if (!this.formGroup.valid) {
      this.formGroup.markAllAsTouched();
      return;
    }
    const payload = this.formGroup.getRawValue();
    delete (payload as any).formId;
    this.savingForm = true;
    this.inspectionService.createForm(payload).then((res: any) => {
      const id = res?.formId ?? res?.data?.formId;
      if (id) {
        this.notify.notify('success', 'Form created');
        const lang = this.lang.getLanguage();
        this.router.navigate([`/${lang}/home/inspection-form/${id}`]);
      } else {
        this.notify.notify('error', 'Invalid response: no formId');
      }
    }).catch((err) => {
      this.notify.notify('error', err?.message || 'Failed to create form');
    }).finally(() => this.savingForm = false);
  }

  saveForm(): void {
    if (!this.formId || !this.formGroup.valid) {
      this.formGroup.markAllAsTouched();
      return;
    }
    const payload = { ...this.formData, ...this.formGroup.getRawValue() };
    this.savingForm = true;
    this.inspectionService.updateForm(payload).then(() => {
      this.notify.notify('success', 'Form updated');
      this.formData = { ...this.formData, ...payload } as InspectionForm;
    }).catch((err) => {
      this.notify.notify('error', err?.message || 'Failed to update form');
    }).finally(() => this.savingForm = false);
  }

  addItem(): void {
    this.items.push({
      sequence: this.items.length + 1,
      label: '',
      itemType: 'TEXT',
      required: false,
      options: []
    });
  }

  removeItem(index: number): void {
    this.items.splice(index, 1);
    this.normalizeSequences();
  }

  moveUp(index: number): void {
    if (index <= 0) return;
    [this.items[index - 1], this.items[index]] = [this.items[index], this.items[index - 1]];
    this.normalizeSequences();
  }

  moveDown(index: number): void {
    if (index >= this.items.length - 1) return;
    [this.items[index], this.items[index + 1]] = [this.items[index + 1], this.items[index]];
    this.normalizeSequences();
  }

  trackByIndex(index: number): number {
    return index;
  }

  saveItems(): void {
    if (!this.formId) return;
    if (this.items.length === 0) {
      this.notify.notify('warning', 'Add at least one checklist item');
      return;
    }
    const invalid = this.items.some(it => !it.label?.trim());
    if (invalid) {
      this.notify.notify('warning', 'Every item must have a label');
      return;
    }
    this.normalizeSequences();
    const payload = this.items.map(it => ({
      formItemId: it.formItemId,
      formId: it.formId,
      sequence: it.sequence,
      label: it.label,
      itemType: it.itemType,
      required: !!it.required,
      options: it.itemType === 'SINGLE_CHOICE' ? (it.options || []) : undefined
    }));
    this.savingItems = true;
    this.inspectionService.saveFormItems(this.formId, payload).then(() => {
      this.notify.notify('success', 'Checklist saved');
      this.loadItems();
    }).catch((err) => {
      this.notify.notify('error', err?.message || 'Failed to save checklist');
    }).finally(() => this.savingItems = false);
  }

  backToList(): void {
    const lang = this.lang.getLanguage();
    this.router.navigate([`/${lang}/home/inspection-forms`]);
  }
}
