import { ActivatedRoute, Router } from '@angular/router';
import { LangService } from 'src/app/lang.service';
import { Component, OnDestroy, OnInit } from '@angular/core';
import { AbstractControl, FormBuilder, FormControl, FormGroup, ValidationErrors, ValidatorFn, Validators } from '@angular/forms';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { Subscription } from 'rxjs';
import { formValidAndTouched as formValidAndTouchedUtil } from '../utils/form.utils';
import { AuthService } from '../services/auth.service';
import { AtsValidatorService } from '../services/ats-validator.service';
import { NotifierService } from 'angular-notifier';
import { VALIDATION } from '../shared/validators/validation.config';

@Component({
  selector: 'app-contract',
  templateUrl: './contract.component.html',
  styleUrls: ['./contract.component.scss']
})
export class ContractComponent implements OnInit, OnDestroy {

  rowData: any[] = [];
  contractForm!: FormGroup;
  showModal = false;
  editMode = false;
  selectedRow: any = null;

  contracttype: any[] = [];
  vendors: any[] = [];
  assets: any[] = [];
  filteredData: any[] = [];
  searchText = '';
  currentPage = 1;
  pageSize = 10;
  readonly descriptionMaxLength = VALIDATION.LEN_500;
  totalItems = 0;
  rowToDelete: any = null;
  deleting = false;
  /** Max renewal reminder days allowed by current effective/expiry span (null until both dates valid). */
  maxRenewalReminderDays: number | null = null;

  readonly contractStatuses = ['DRAFT', 'ACTIVE', 'PENDING_RENEWAL', 'EXPIRED', 'TERMINATED'];
  readonly currencyOptions = ['USD', 'EUR', 'GBP', 'INR', 'Other'];

  private dateSub?: Subscription;

  constructor(
    private formBuilder: FormBuilder,
    private auth: AuthService,
    private notify: NotifierService,
    private lang: LangService,
    private route: ActivatedRoute,
    private routes: Router,
    private modal: NgbModal
  ) {
    this.route.params.subscribe((params: any) => {
      const l = params['language'];
      this.lang.changeLang(l);
    });
  }

  ngOnInit(): void {
    this.loadContractTypes();
    this.loadVendors();
    this.loadAssets();
    this.buildForm();
    this.loadData();
  }

  ngOnDestroy(): void {
    this.dateSub?.unsubscribe();
  }

  buildForm(): void {
    this.contractForm = this.formBuilder.group({
      id: [null],
      name: ['', Validators.required],
      type: [null, Validators.required],
      status: ['ACTIVE', Validators.required],
      renewed: [false],
      fromDate: ['', Validators.required],
      toDate: ['', Validators.required],
      description: ['', [Validators.required, Validators.maxLength(VALIDATION.LEN_500)]],
      vendor: [null, Validators.required],
      cost: ['', [Validators.required, Validators.pattern(/^\d+(\.\d{1,2})?$/)]],
      currency: ['USD'],
      notes: [''],
      renewalReminderDays: [30, [ContractComponent.optionalPositiveIntRange(1, 365)]],
    }, {
      validators: [
        AtsValidatorService.whiteSpaceValidator(),
        this.expiryAfterEffectiveValidator()
      ]
    });

    this.dateSub = new Subscription();
    this.dateSub.add(
      this.contractForm.get('fromDate')!.valueChanges.subscribe(() => {
        this.syncRenewalReminderFromDates(true);
      })
    );
    this.dateSub.add(
      this.contractForm.get('toDate')!.valueChanges.subscribe(() => {
        this.syncRenewalReminderFromDates(true);
      })
    );
  }

  private parseDateValue(value: string | Date): Date {
    if (value instanceof Date) {
      return new Date(value.getFullYear(), value.getMonth(), value.getDate());
    }
    const v = String(value ?? '').trim();
    if (/^\d{4}-\d{2}-\d{2}$/.test(v)) {
      const [yyyy, mm, dd] = v.split('-').map(Number);
      const d = new Date(yyyy, mm - 1, dd);
      if (d.getFullYear() === yyyy && d.getMonth() === mm - 1 && d.getDate() === dd) return d;
      return new Date(NaN);
    }
    const d = new Date(value as any);
    return new Date(d.getFullYear(), d.getMonth(), d.getDate());
  }

  /** Days between effective and expiry (exclusive of start); null if dates missing/invalid or expiry not after effective. */
  private getContractSpanDays(): number | null {
    const fromVal = this.contractForm?.get('fromDate')?.value;
    const toVal = this.contractForm?.get('toDate')?.value;
    if (!fromVal || !toVal) return null;
    const start = this.parseDateValue(fromVal);
    const end = this.parseDateValue(toVal);
    if (isNaN(start.getTime()) || isNaN(end.getTime())) return null;
    const days = Math.round((end.getTime() - start.getTime()) / (1000 * 60 * 60 * 24));
    return days > 0 ? days : null;
  }

  private expiryAfterEffectiveValidator(): ValidatorFn {
    return (group: AbstractControl): ValidationErrors | null => {
      const fromVal = group.get('fromDate')?.value;
      const toVal = group.get('toDate')?.value;
      if (!fromVal || !toVal) return null;
      const start = this.parseDateValue(fromVal);
      const end = this.parseDateValue(toVal);
      if (isNaN(start.getTime()) || isNaN(end.getTime())) return null;
      return end > start ? null : { expiryNotAfterEffective: true };
    };
  }

  /**
   * Constrains renewal reminder to 1..spanDays and optionally patches to the max when both dates are set.
   * @param autoPatchMax when true, set renewalReminderDays to the max span (and clamp if over max).
   */
  private syncRenewalReminderFromDates(autoPatchMax: boolean): void {
    const ctrl = this.contractForm?.get('renewalReminderDays');
    if (!ctrl) return;

    const spanDays = this.getContractSpanDays();
    this.maxRenewalReminderDays = spanDays;

    if (spanDays == null) {
      ctrl.setValidators([ContractComponent.optionalPositiveIntRange(1, 365)]);
      ctrl.updateValueAndValidity({ emitEvent: false });
      return;
    }

    ctrl.setValidators([ContractComponent.optionalPositiveIntRange(1, spanDays)]);

    const raw = ctrl.value;
    const current = raw == null || raw === '' ? null : parseInt(String(raw).trim(), 10);
    const outOfRange = current == null || isNaN(current) || current > spanDays || current < 1;

    // When both dates are chosen, auto-fill the max span; otherwise only clamp invalid values.
    if (autoPatchMax || outOfRange) {
      ctrl.setValue(spanDays, { emitEvent: false });
    }
    ctrl.updateValueAndValidity({ emitEvent: false });
  }

  getFormError(errorKey: string): string {
    const fg = this.contractForm;
    if (!fg || !fg.errors) return '';
    const touched = Object.values(fg.controls).some((c: any) => c?.touched || c?.dirty);
    if (!touched) return '';
    if (errorKey === 'expiryNotAfterEffective' && fg.errors['expiryNotAfterEffective']) {
      return 'Expiry date must be after effective date.';
    }
    return '';
  }

  /** Min selectable expiry date (day after effective), for the date input. */
  get minExpiryDate(): string {
    const fromVal = this.contractForm?.get('fromDate')?.value;
    if (!fromVal) return '';
    const start = this.parseDateValue(fromVal);
    if (isNaN(start.getTime())) return '';
    const next = new Date(start.getFullYear(), start.getMonth(), start.getDate() + 1);
    const yyyy = next.getFullYear();
    const mm = String(next.getMonth() + 1).padStart(2, '0');
    const dd = String(next.getDate()).padStart(2, '0');
    return `${yyyy}-${mm}-${dd}`;
  }

  formValidAndTouched(control: string): boolean {
    return formValidAndTouchedUtil(this.contractForm, control);
  }

  loadContractTypes(): void {
    this.auth.queryService('contractTypes/active', {}).then((data: any) => {
      this.contracttype = Array.isArray(data) ? data : (data?.data ? data.data : []);
    }).catch(() => { this.contracttype = []; });
  }

  loadVendors(): void {
    this.auth.queryService('vendors', {}).then((data: any) => {
      this.vendors = Array.isArray(data) ? data : (data?.data ? data.data : []);
    }).catch(() => { this.vendors = []; });
  }

  loadAssets(): void {
    this.auth.queryService('assets', {}).then((data: any) => {
      this.assets = Array.isArray(data) ? data : (data?.data ? data.data : []);
    }).catch(() => { this.assets = []; });
  }

  // loadData(): void {
  //   this.auth.queryService('contracts', {}).then((data: any) => {
  //     if (data && data.code === '0000' && data.data != null) {
  //       this.rowData = Array.isArray(data.data) ? data.data : [];
  //     } else if (Array.isArray(data)) {
  //       this.rowData = data;
  //     } else {
  //       this.rowData = [];
  //     }
  //      this.applyFilters();
  //   }).catch(() => { this.rowData = [];
  //     this.applyFilters();
  //    });
  // }
loadData(): void {
  const payload = {
    page: this.currentPage - 1, // Spring is 0-based
    size: this.pageSize,
    search: this.searchText || ''
  };

  this.auth.createService('contract/page', payload).then((data: any) => {
    if (data) {
      this.rowData = data.content || [];
      this.totalItems = data.totalElements || 0;
    } else {
      this.rowData = [];
      this.totalItems = 0;
    }
  }).catch(() => {
    this.rowData = [];
    this.totalItems = 0;
  });
}
  openNew(): void {
    this.editMode = false;
    this.selectedRow = null;
    this.maxRenewalReminderDays = null;
    this.contractForm.reset({
      id: null,
      name: '',
      type: null,
      status: 'ACTIVE',
      renewed: false,
      fromDate: '',
      toDate: '',
      description: '',
      vendor: null,
      assets: [],
      cost: '',
      currency: 'USD',
      notes: '',
      renewalReminderDays: 30
    }, { emitEvent: false });
    this.syncRenewalReminderFromDates(false);
    this.showModal = true;
    this.toggleModalBody(true);
  }

  openEdit(row: any): void {
    this.editMode = true;
    this.selectedRow = row;
    const assets = Array.isArray(row.assets) ? row.assets : (row.assets ? [row.assets] : []);
    const matchedType = this.contracttype?.find(
      (c: any) =>
        c.contractTypeId === row.type ||
        c.contractTypeName === row.type ||
        c.contractTypeId === row.contractTypeId ||
        c.contractTypeName === row.contractTypeName
    )?.contractTypeId ?? row.contractTypeId ?? row.type;
    this.contractForm.patchValue({
      ...row,
      type: matchedType,
      assets,
      fromDate: this.toDateInputValue(row.fromDate),
      toDate: this.toDateInputValue(row.toDate),
      renewalReminderDays: row.renewalReminderDays ?? 30
    }, { emitEvent: false });
    // Clamp to span if needed; do not overwrite a valid saved value with max on open.
    this.syncRenewalReminderFromDates(false);
    this.showModal = true;
    this.toggleModalBody(true);
  }

  closeModal(): void {
    this.showModal = false;
    this.editMode = false;
    this.selectedRow = null;
    this.toggleModalBody(false);
  }

  private toggleModalBody(show: boolean): void {
    const el = document.getElementById('contractModal');
    const body = document.getElementsByTagName('body')[0];
    if (show) {
      body?.classList?.add('modal-open');
      el?.classList?.remove('hide');
      el?.classList?.add('show');
    } else {
      body?.classList?.remove('modal-open');
      el?.classList?.remove('show');
      el?.classList?.add('hide');
    }
  }

  submitForm(): void {
    this.syncRenewalReminderFromDates(false);
    if (this.contractForm.invalid) {
      Object.keys(this.contractForm.controls).forEach(key => {
        const c = this.contractForm.get(key);
        if (c instanceof FormControl) c.markAsTouched();
      });
      return;
    }
    // const payload = this.contractForm.getRawValue();
    const raw = this.contractForm.getRawValue();
    const resolvedType = raw.type?.contractTypeId
      ?? raw.type
      ?? '';


    const payload = {
      ...raw,
      type: resolvedType,
      cost: raw.cost != null ? String(raw.cost) : ''
    };
    if (this.editMode && this.selectedRow?.id != null) {
      this.auth.updateService('contract', { ...this.selectedRow, ...payload }).then((data: any) => {
        this.notify.notify('success', 'Contract updated');
        this.closeModal();
        this.loadData();
      }).catch(() => this.notify.notify('error', 'Error updating contract'));
    } else {
      delete payload.id;
      this.auth.createService('contract', payload).then((data: any) => {
        this.notify.notify('success', 'Contract created');
        this.closeModal();
        this.loadData();
      }).catch(() => this.notify.notify('error', 'Error creating contract'));
    }
  }

  openDelete(row: any, content: any): void {
    if (!row || row.id == null) return;
    this.rowToDelete = row;
    this.modal.open(content, { ariaLabelledBy: 'modal-basic-title', size: 'sm', backdrop: 'static' });
  }

  deleteRow(): void {
    if (!this.rowToDelete || this.rowToDelete.id == null) return;
    this.deleting = true;
    this.auth.deleteService('contract', this.rowToDelete.id).then((res: any) => {
      this.deleting = false;
      if (res && (res.code === '0000' || res.code === undefined)) {
        this.notify.notify('success', res?.message || 'Contract deleted');
        this.rowToDelete = null;
        this.modal.dismissAll();
        if (this.rowData.length === 1 && this.currentPage > 1) {
          this.currentPage--;
        }
        this.loadData();
      } else {
        this.notify.notify('error', res?.message || 'Delete failed.');
      }
    }).catch(() => {
      this.deleting = false;
      this.notify.notify('error', 'Error deleting contract');
    });
  }

  view(row: any): void {
    const l = this.route.snapshot.params['language'] || this.lang.getLanguage?.() || 'en';
    this.routes.navigate(['/', l, 'home', 'contractdetails', row.id]);
  }

  trackByContract(_: number, row: any): any {
    return row?.id ?? row;
  }

  getTypeLabel(typeId: any): string {
    if (typeId == null) return '—';
    const ct = this.contracttype?.find(
      (c: any) =>
        c.contractTypeId === typeId ||
        c.contractTypeId == typeId ||
        c.contractTypeName === typeId
    );
    return ct ? ct.contractTypeName : (typeId + '');
  }

  getVendorName(vendorId: any): string {
    if (vendorId == null) return '—';
    const v = this.vendors?.find((x: any) => x.vendorId === vendorId || x.vendorId == vendorId);
    return v ? v.name : (vendorId + '');
  }

  getStatusClass(status: string): string {
    if (status === 'ACTIVE') return 'contract-badge-success';
    if (status === 'PENDING_RENEWAL' || status === 'DRAFT') return 'contract-badge-warning';
    if (status === 'EXPIRED' || status === 'TERMINATED') return 'contract-badge-danger';
    return '';
  }

  toDateInputValue(val: any): string {
    if (!val) return '';
    const d = new Date(val);
    if (isNaN(d.getTime())) return '';
    return d.toISOString().slice(0, 10);
  }
applyFilters(): void {
  let result = [...this.rowData];
  if (this.searchText?.trim()) {
    const q = this.searchText.trim().toLowerCase();
    result = result.filter((r: any) =>
      (r.name && r.name.toString().toLowerCase().includes(q)) ||
      (r.type && r.type.toString().toLowerCase().includes(q)) ||
      (r.status && r.status.toString().toLowerCase().includes(q)) ||
      (r.vendor && r.vendor.toString().toLowerCase().includes(q)) ||
      (r.description && r.description.toString().toLowerCase().includes(q))
    );
  }
  this.filteredData = result;
  this.totalItems = result.length;
}

onSearch(): void {
  this.currentPage = 1;
  this.loadData();
}
get paginatedRows(): any[] {
  const start = (this.currentPage - 1) * this.pageSize;
  return this.filteredData.slice(start, start + this.pageSize);
}

get totalPages(): number {
  return Math.ceil(this.totalItems / this.pageSize) || 1;
}

get paginationRangeText(): string {
  const start = this.totalItems === 0 ? 0 : (this.currentPage - 1) * this.pageSize + 1;
  const end = Math.min(this.currentPage * this.pageSize, this.totalItems);
  return `Showing ${start}–${end} of ${this.totalItems}`;
}
changePage(page: number): void {
  if (page < 1 || page > this.totalPages) return;
  this.currentPage = page;
  this.loadData();
}

exportContracts(): void {
  const rows = Array.isArray(this.rowData) ? this.rowData : [];
  if (!rows.length) {
    this.notify.notify('warning', 'No contracts to export');
    return;
  }

  const headers = ['Id', 'Contract', 'Type', 'Vendor', 'Effective Date', 'Expiry Date', 'Status'];
  const csvRows = rows.map((row: any) => ([
    row?.id ?? '',
    row?.name ?? '',
    this.getTypeLabel(row?.type),
    this.getVendorName(row?.vendor),
    this.toDateInputValue(row?.fromDate),
    this.toDateInputValue(row?.toDate),
    row?.status ?? ''
  ]));

  const csv = [headers, ...csvRows]
    .map(cols => cols.map(v => `"${String(v ?? '').replace(/"/g, '""')}"`).join(','))
    .join('\n');

  const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement('a');
  anchor.href = url;
  anchor.download = `contracts-${new Date().toISOString().slice(0, 10)}.csv`;
  anchor.click();
  URL.revokeObjectURL(url);
}

refreshPage(): void {
  this.loadData();
}

getFieldError(controlName: string, label: string): string {
  const c = this.contractForm.get(controlName);
  if (!c || !(c.touched || c.dirty) || !c.errors) return '';
  if (c.errors['required'])      return `${label} is required.`;
  if (c.errors['minlength'])     return `${label} must be at least ${c.errors['minlength'].requiredLength} characters.`;
  if (c.errors['maxlength'])     return `${label} cannot exceed ${c.errors['maxlength'].requiredLength} characters.`;
  if (c.errors['pattern'])       return `${label} format is invalid.`;
  if (c.errors['min'])           return `${label} must be at least ${c.errors['min'].min}.`;
  if (c.errors['positiveInteger']) return `${label} must be a whole number.`;
  if (c.errors['range']) {
    if (controlName === 'renewalReminderDays') {
      return `${label} must be a whole number between ${c.errors['range'].min} and ${c.errors['range'].max} (days between effective and expiry).`;
    }
    return `${label} must be between ${c.errors['range'].min} and ${c.errors['range'].max}.`;
  }
  return `${label} is invalid.`;
}
private static optionalPositiveIntRange(min: number, max: number): ValidatorFn {
  return (control: AbstractControl): ValidationErrors | null => {
    const value = control.value;
    if (value == null || value === '') return null;
    const s = String(value).trim();
    if (!/^\d+$/.test(s)) return { positiveInteger: true };
    const n = parseInt(s, 10);
    if (n < min || n > max) return { range: { min, max, actual: n } };
    return null;
  };
}
}
