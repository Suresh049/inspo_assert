import { ActivatedRoute, Router } from '@angular/router';
import { Component, OnDestroy, OnInit } from '@angular/core';
import { AbstractControl, FormBuilder, FormControl, FormGroup, ValidationErrors, ValidatorFn, Validators } from '@angular/forms';
import { Subscription } from 'rxjs';
import { formValidAndTouched as formValidAndTouchedUtil } from '../utils/form.utils';
import { LangService } from '../lang.service';
import { AuthService } from '../services/auth.service';
import { NotifierService } from 'angular-notifier';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';

@Component({
  selector: 'app-insurance',
  templateUrl: './insurance.component.html',
  styleUrls: ['./insurance.component.scss']
})
export class InsuranceComponent implements OnInit, OnDestroy {

  rowData: any[] = [];
  insuranceForm!: FormGroup;
  showModal = false;
  editMode = false;
  selectedRow: any = null;
  filterForm!: FormGroup;

  filteredData: any[] = [];
  searchText = '';
  currentPage = 1;
  pageSize = 10;
  totalItems = 0;
  rowToDelete: any = null;
  deleting = false;
  /** Max renewal reminder days allowed by current effective/expiry span (null until both dates valid). */
  maxRenewalReminderDays: number | null = null;

  readonly insuranceTypes = ['Property', 'Liability', 'Equipment', 'General'];
  readonly policyStatuses = ['ACTIVE', 'PENDING_ACTIVATION', 'PENDING_RENEWAL', 'EXPIRED', 'CANCELLED'];
  readonly currencyOptions = ['USD', 'EUR', 'GBP', 'INR', 'Other'];
  readonly maxLen100 = 100;
  readonly maxLen50 = 50;
  readonly maxLen20 = 20;
  readonly maxLen150 = 150;
  readonly maxLen500 = 500;

  private dateSub?: Subscription;

  constructor(
    private formBuilder: FormBuilder,
    private lang: LangService,
    private route: ActivatedRoute,
    private router: Router,
    private auth: AuthService,
    private notify: NotifierService,
    private fb: FormBuilder,
    private modal: NgbModal,
  ) {
    this.route.params.subscribe((params: any) => {
      const l = params['language'];
      this.lang.changeLang(l);
    });
  }

  ngOnInit(): void {
    this.buildForm();
    this.loadData();
    this.buildFilterForm();
  }

  ngOnDestroy(): void {
    this.dateSub?.unsubscribe();
  }
buildFilterForm(): void {
  this.filterForm = this.fb.group({
    status: [''],
    startDate: [''],
    endDate: ['']
  });

  this.filterForm.valueChanges.subscribe(() => {
    this.currentPage = 1;
    this.loadData();
  });
}
  private static trimRequiredValidator(): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      const value = (control.value ?? '').toString();
      if (value.trim() === '') return { required: true };
      return null;
    };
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

  private parseDateValue(value: string | Date): Date {
    if (value instanceof Date) return new Date(value.getFullYear(), value.getMonth(), value.getDate());
    if (typeof value === 'string') {
      const v = value.trim();
      if (/^\d{2}-\d{2}-\d{4}$/.test(v)) {
        const [dd, mm, yyyy] = v.split('-').map(Number);
        const d = new Date(yyyy, mm - 1, dd);
        if (d.getFullYear() === yyyy && d.getMonth() === mm - 1 && d.getDate() === dd) return d;
        return new Date(NaN);
      }
      if (/^\d{4}-\d{2}-\d{2}$/.test(v)) {
        const [yyyy, mm, dd] = v.split('-').map(Number);
        const d = new Date(yyyy, mm - 1, dd);
        if (d.getFullYear() === yyyy && d.getMonth() === mm - 1 && d.getDate() === dd) return d;
        return new Date(NaN);
      }
    }
    const d = new Date(value as any);
    return new Date(d.getFullYear(), d.getMonth(), d.getDate());
  }

  private validDateFormatValidator(): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      const value = control.value;
      if (!value) return null;
      const parsed = this.parseDateValue(value);
      return isNaN(parsed.getTime()) ? { invalidDateFormat: true } : null;
    };
  }

  private pastOrTodayValidator(): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      const value = control.value;
      if (!value) return null;
      const d = this.parseDateValue(value);
      if (isNaN(d.getTime())) return null;
      const today = new Date();
      const todayOnly = new Date(today.getFullYear(), today.getMonth(), today.getDate());
      return d > todayOnly ? { pastOrTodayDate: true } : null;
    };
  }

  private expiryAfterEffectiveValidator(): ValidatorFn {
    return (group: AbstractControl): ValidationErrors | null => {
      const startVal = group.get('startDate')?.value;
      const endVal = group.get('endDate')?.value;
      if (!startVal || !endVal) return null;
      const start = this.parseDateValue(startVal);
      const end = this.parseDateValue(endVal);
      if (isNaN(start.getTime()) || isNaN(end.getTime())) return null;
      return end > start ? null : { expiryNotAfterEffective: true };
    };
  }

  /** Days between effective and expiry; null if dates missing/invalid or expiry not after effective. */
  private getPolicySpanDays(): number | null {
    const startVal = this.insuranceForm?.get('startDate')?.value;
    const endVal = this.insuranceForm?.get('endDate')?.value;
    if (!startVal || !endVal) return null;
    const start = this.parseDateValue(startVal);
    const end = this.parseDateValue(endVal);
    if (isNaN(start.getTime()) || isNaN(end.getTime())) return null;
    const days = Math.round((end.getTime() - start.getTime()) / (1000 * 60 * 60 * 24));
    return days > 0 ? days : null;
  }

  /**
   * Constrains renewal reminder to 1..spanDays and optionally patches to the max when both dates are set.
   */
  private syncRenewalReminderFromDates(autoPatchMax: boolean): void {
    const ctrl = this.insuranceForm?.get('renewalReminderDays');
    if (!ctrl) return;

    const spanDays = this.getPolicySpanDays();
    this.maxRenewalReminderDays = spanDays;

    if (spanDays == null) {
      ctrl.setValidators([InsuranceComponent.optionalPositiveIntRange(1, 365)]);
      ctrl.updateValueAndValidity({ emitEvent: false });
      return;
    }

    ctrl.setValidators([InsuranceComponent.optionalPositiveIntRange(1, spanDays)]);

    const raw = ctrl.value;
    const current = raw == null || raw === '' ? null : parseInt(String(raw).trim(), 10);
    const outOfRange = current == null || isNaN(current) || current > spanDays || current < 1;

    if (autoPatchMax || outOfRange) {
      ctrl.setValue(spanDays, { emitEvent: false });
    }
    ctrl.updateValueAndValidity({ emitEvent: false });
  }

  private bindDateChangeHandlers(): void {
    this.dateSub?.unsubscribe();
    this.dateSub = new Subscription();
    this.dateSub.add(
      this.insuranceForm.get('startDate')!.valueChanges.subscribe(() => {
        this.syncRenewalReminderFromDates(true);
      })
    );
    this.dateSub.add(
      this.insuranceForm.get('endDate')!.valueChanges.subscribe(() => {
        this.syncRenewalReminderFromDates(true);
      })
    );
  }

  /** Min selectable expiry date (day after effective), for the date input. */
  get minExpiryDate(): string {
    const startVal = this.insuranceForm?.get('startDate')?.value;
    if (!startVal) return '';
    const start = this.parseDateValue(startVal);
    if (isNaN(start.getTime())) return '';
    const next = new Date(start.getFullYear(), start.getMonth(), start.getDate() + 1);
    const yyyy = next.getFullYear();
    const mm = String(next.getMonth() + 1).padStart(2, '0');
    const dd = String(next.getDate()).padStart(2, '0');
    return `${yyyy}-${mm}-${dd}`;
  }

  private deductibleNotExceedLimitValidator(): ValidatorFn {
    return (group: AbstractControl): ValidationErrors | null => {
      const limitRaw = group.get('limits')?.value;
      const deductibleRaw = group.get('deductible')?.value;
      if (limitRaw == null || limitRaw === '' || deductibleRaw == null || deductibleRaw === '') return null;
      const limit = parseFloat(String(limitRaw));
      const deductible = parseFloat(String(deductibleRaw));
      if (isNaN(limit) || isNaN(deductible)) return null;
      return deductible <= limit ? null : { deductibleExceedsLimit: true };
    };
  }

  private minPhoneDigitsValidator(minDigits: number): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      const value = (control.value ?? '').toString();
      if (!value) return null;
      const digits = value.replace(/\D/g, '');
      return digits.length >= minDigits ? null : { minPhoneDigits: { requiredDigits: minDigits, actualDigits: digits.length } };
    };
  }

  buildForm(): void {
    this.insuranceForm = this.formBuilder.group({
      insuranceId: [null],
      insuranceCompany: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(this.maxLen100), Validators.pattern(/^[A-Za-z0-9& -]+$/)]],
      insuranceType: ['', [Validators.required, Validators.pattern(/^(Property|Liability|Equipment|General)$/)]],
      description: ['', [InsuranceComponent.trimRequiredValidator(), Validators.maxLength(this.maxLen500)]],
      policyNo: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(50), Validators.pattern(/^[A-Za-z0-9_\/-]+$/)]],
      status: ['ACTIVE', [Validators.required, Validators.pattern(/^(ACTIVE|PENDING_ACTIVATION|PENDING_RENEWAL|EXPIRED|CANCELLED)$/)]],
      premium: ['', [Validators.required, Validators.pattern(/^\d+(\.\d{1,2})?$/), Validators.min(0.01)]],
      coverage: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(this.maxLen100), Validators.pattern(/^[A-Za-z0-9 -]+$/)]],
      limits: ['', [Validators.required, Validators.pattern(/^\d+(\.\d{1,2})?$/), Validators.min(0.01)]],
      deductible: ['', [Validators.required, Validators.pattern(/^\d+(\.\d{1,2})?$/), Validators.min(0)]],
      currency: ['USD', [Validators.required, Validators.pattern(/^(USD|EUR|GBP|INR|Other)$/)]],
      startDate: ['', [Validators.required, this.validDateFormatValidator(), this.pastOrTodayValidator()]],
      endDate: ['', [Validators.required, this.validDateFormatValidator()]],
      renewalReminderDays: [30, [InsuranceComponent.optionalPositiveIntRange(1, 365)]],
      name: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(this.maxLen100), Validators.pattern(/^[A-Za-z' -]+$/)]],
      phoneNo: ['', [Validators.required, Validators.maxLength(20), Validators.pattern(/^[0-9+\-() ]+$/), this.minPhoneDigitsValidator(7)]],
      email: ['', [Validators.required, Validators.minLength(5), Validators.maxLength(this.maxLen150), Validators.email, Validators.pattern(/^\S+@\S+\.\S+$/)]],
      notes: ['', [Validators.maxLength(this.maxLen500)]]
    }, { validators: [this.expiryAfterEffectiveValidator(), this.deductibleNotExceedLimitValidator()] });
    this.bindDateChangeHandlers();
  }

  formValidAndTouched(control: string): boolean {
    return formValidAndTouchedUtil(this.insuranceForm, control);
  }

  getFieldError(controlName: string, label: string): string {
    const c = this.insuranceForm.get(controlName);
    if (!c || !(c.touched || c.dirty) || !c.errors) return '';
    if (c.errors['required']) return `${label} is required.`;
    if (c.errors['minlength']) return `${label} must be at least ${c.errors['minlength'].requiredLength} characters.`;
    if (c.errors['maxlength']) return `${label} cannot exceed ${c.errors['maxlength'].requiredLength} characters.`;
    if (c.errors['email']) return 'Enter a valid email.';
    if (c.errors['pattern']) return `${label} format is invalid.`;
    if (c.errors['min']) return `${label} must be at least ${c.errors['min'].min}.`;
    if (c.errors['pastOrTodayDate']) return `${label} cannot be a future date.`;
    if (c.errors['positiveInteger']) return `${label} must be a whole number.`;
    if (c.errors['range']) {
      if (controlName === 'renewalReminderDays') {
        return `${label} must be a whole number between ${c.errors['range'].min} and ${c.errors['range'].max} (days between effective and expiry).`;
      }
      return `${label} must be between ${c.errors['range'].min} and ${c.errors['range'].max}.`;
    }
    if (c.errors['minPhoneDigits']) return `${label} must contain at least ${c.errors['minPhoneDigits'].requiredDigits} digits.`;
    if (c.errors['invalidDateFormat']) return `Enter a valid date for ${label}.`;
    return `${label} is invalid.`;
  }

  getFormError(errorKey: string): string {
    const fg = this.insuranceForm;
    if (!fg || !fg.errors) return '';
    const touched = Object.values(fg.controls).some((c: any) => c?.touched || c?.dirty);
    if (!touched) return '';
    if (errorKey === 'expiryNotAfterEffective' && fg.errors['expiryNotAfterEffective']) {
      return 'Expiry date must be after effective date.';
    }
    if (errorKey === 'deductibleExceedsLimit' && fg.errors['deductibleExceedsLimit']) {
      return 'Deductible must not exceed coverage limit.';
    }
    return '';
  }

  // loadData(): void {
  //   this.auth.queryService('insurances', {}).then((data: any) => {
  //     if (data && data.code === '0000' && data.data != null) {
  //       this.rowData = Array.isArray(data.data) ? data.data : [];
  //     } else if (Array.isArray(data)) {
  //       this.rowData = data;
  //     } else {
  //       this.rowData = [];
  //     }
  //     this.applyFilters();
  //   }).catch(() => {
  //     this.rowData = [];
  //   });
  // }
loadData(): void {
  const filters = this.filterForm?.value || {};
  const payload = {
    page: this.currentPage - 1, // Spring is 0-based
    size: this.pageSize,
    search: this.searchText || '',
    status: filters.status || '',         
    startDate: filters.startDate || '',  
    endDate: filters.endDate || ''  
  };

  this.auth.createService('insurance/page', payload).then((data: any) => {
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

refreshPage(): void {
  this.currentPage = 1;
  this.loadData();
}

exportInsurance(): void {
  const headers = [
    'insuranceId', 'insuranceCompany', 'policyNo', 'insuranceType', 'status',
    'startDate', 'endDate', 'premium', 'limits', 'deductible', 'currency'
  ];

  const escapeCsv = (value: any): string => {
    const text = (value ?? '').toString().replace(/"/g, '""');
    return /[",\n]/.test(text) ? `"${text}"` : text;
  };

  const rows = this.rowData.map((row: any) => [
    row.insuranceId,
    row.insuranceCompany,
    row.policyNo,
    row.insuranceType,
    row.status,
    row.startDate,
    row.endDate,
    row.premium,
    row.limits,
    row.deductible,
    row.currency
  ]);

  const csv = [headers, ...rows]
    .map((line) => line.map(escapeCsv).join(','))
    .join('\n');

  const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = 'insurance.csv';
  link.click();
  URL.revokeObjectURL(url);
}
  openNew(): void {
    this.editMode = false;
    this.selectedRow = null;
    this.maxRenewalReminderDays = null;
    this.buildForm();
    this.insuranceForm.reset({
      insuranceId: null,
      insuranceCompany: '',
      insuranceType: '',
      description: '',
      policyNo: '',
      status: 'ACTIVE',
      premium: '',
      coverage: '',
      limits: '',
      deductible: '',
      currency: 'USD',
      startDate: '',
      endDate: '',
      renewalReminderDays: 30,
      name: '',
      phoneNo: '',
      email: '',
      notes: ''
    }, { emitEvent: false });
    this.syncRenewalReminderFromDates(false);
    this.showModal = true;
    this.toggleModalBody(true);
  }

  openEdit(row: any): void {
    this.editMode = true;
    this.selectedRow = row;
    const normalizedStatus = this.policyStatuses.includes(row?.status) ? row.status : '';
    const normalizedInsuranceType = this.insuranceTypes.includes(row?.insuranceType) ? row.insuranceType : '';
    const normalizedCurrency = this.currencyOptions.includes(row?.currency) ? row.currency : '';
    this.insuranceForm.patchValue({
      ...row,
      status: normalizedStatus,
      insuranceType: normalizedInsuranceType,
      currency: normalizedCurrency,
      startDate: this.toDateInputValue(row.startDate),
      endDate: this.toDateInputValue(row.endDate),
      renewalReminderDays: row.renewalReminderDays ?? 30
    }, { emitEvent: false });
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
    const el = document.getElementById('insuranceModal');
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
    if (this.insuranceForm.invalid) {
      this.insuranceForm.markAllAsTouched();
      this.notify.notify('error', 'Please correct the highlighted fields.');
      return;
    }
    const payload = this.insuranceForm.getRawValue();
    payload.insuranceCompany = (payload.insuranceCompany ?? '').toString().trim();
    payload.description = (payload.description ?? '').toString().trim();
    payload.policyNo = (payload.policyNo ?? '').toString().trim();
    payload.coverage = (payload.coverage ?? '').toString().trim();
    payload.name = (payload.name ?? '').toString().trim();
    payload.email = (payload.email ?? '').toString().trim();
    payload.phoneNo = (payload.phoneNo ?? '').toString().trim();
    payload.notes = (payload.notes ?? '').toString().trim();
    if (this.editMode && this.selectedRow?.insuranceId) {
      payload.insuranceId = this.selectedRow.insuranceId;
      this.auth.updateService('insurance', payload).then((data: any) => {
        if (data?.code === '0000') {
          this.notify.notify('success', 'Insurance updated');
          this.closeModal();
          this.loadData();
        } else {
          this.notify.notify('error', data?.message || 'Update failed');
        }
      }).catch(() => this.notify.notify('error', 'Error updating insurance'));
    } else {
      delete payload.insuranceId;
      this.auth.createService('insurance', payload).then((data: any) => {
        if (data?.code === '0000') {
          this.notify.notify('success', 'Insurance created');
          this.closeModal();
          this.loadData();
        } else {
          this.notify.notify('error', data?.message || 'Create failed');
        }
      }).catch(() => this.notify.notify('error', 'Error creating insurance'));
    }
  }

  openDelete(row: any, content: any): void {
    if (!row?.insuranceId) return;
    this.rowToDelete = row;
    this.modal.open(content, { ariaLabelledBy: 'modal-basic-title', size: 'sm', backdrop: 'static' });
  }

  deleteRow(): void {
    if (!this.rowToDelete?.insuranceId) return;
    this.deleting = true;
    this.auth.deleteService('insurance', this.rowToDelete.insuranceId).then((res: any) => {
      this.deleting = false;
      if (res && (res.code === '0000' || res.code === undefined)) {
        this.notify.notify('success', res?.message || 'Insurance deleted');
        this.rowToDelete = null;
        this.modal.dismissAll();
        this.loadData();
      } else {
        this.notify.notify('error', res?.message || 'Delete failed');
      }
    }).catch(() => {
      this.deleting = false;
      this.notify.notify('error', 'Error deleting insurance');
    });
  }

  view(row: any): void {
    const lang = this.route.snapshot.params['language'] || this.lang.getLanguage?.() || 'en';
    this.router.navigate(['/', lang, 'home', 'insurancedetails', row.insuranceId]);
  }

  trackByInsurance(_: number, row: any): any {
    return row?.insuranceId ?? row;
  }

  getStatusClass(status: string): string {
    if (status === 'ACTIVE') return 'insurance-badge-success';
    if (status === 'PENDING_ACTIVATION' || status === 'PENDING_RENEWAL') return 'insurance-badge-warning';
    if (status === 'EXPIRED' || status === 'CANCELLED') return 'insurance-badge-danger';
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
      (r.insuranceCompany && r.insuranceCompany.toString().toLowerCase().includes(q)) ||
      (r.policyNo && r.policyNo.toString().toLowerCase().includes(q)) ||
      (r.insuranceType && r.insuranceType.toString().toLowerCase().includes(q)) ||
      (r.status && r.status.toString().toLowerCase().includes(q)) ||
      (r.coverage && r.coverage.toString().toLowerCase().includes(q))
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

resetFilter(): void {
  this.filterForm.reset({ status: '', startDate: '', endDate: '' }, { emitEvent: false });
  this.searchText = '';
  this.currentPage = 1;
  this.loadData();
}
}
