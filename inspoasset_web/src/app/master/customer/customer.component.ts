import { Component, OnInit } from '@angular/core';
import { AbstractControl, FormBuilder, FormControl, FormGroup, ValidationErrors, Validators } from '@angular/forms';
import { Router, ActivatedRoute } from '@angular/router';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { NotifierService } from 'angular-notifier';
import { LangService } from 'src/app/lang.service';
import { AuthService } from 'src/app/services/auth.service';

export type CustomerStatus = 'ACTIVE' | 'INACTIVE' | 'BLOCKED';

export interface CustomerDto {
  id?: number;
  cardName ?: string ;
  cardCode : string;
}

@Component({
  selector: 'app-customer',
  templateUrl: './customer.component.html',
  styleUrls: ['./customer.component.scss']
})
export class CustomerComponent implements OnInit {

  // ── Auth / role ──────────────────────────────────────────────
  userData: any = JSON.parse(localStorage.getItem('astarax_user') || '{}');
  rolename: string = this.userData?.roleName || '';
  langRoute = 'en';

  // ── Form ─────────────────────────────────────────────────────
  public customerForm!: FormGroup;
  editMode = false;
  selectedData: any = {};

  // ── Data ─────────────────────────────────────────────────────
  customers: CustomerDto[] = [];
  count: any = null;
exportData: any = [];
  // ── Filters ───────────────────────────────────────────────────
  searchText = '';
  statusFilter: CustomerStatus | '' = '';
  startDate = this.getDateStringDaysAgo(30);
  endDate = this.getTodayString();

  // ── Pagination ────────────────────────────────────────────────
  currentPage = 1;
  pageSize = 10;
  totalItems = 0;

  // ── Delete ────────────────────────────────────────────────────
  rowToDelete: any = null;
  deleting = false;

  // ── Constants ─────────────────────────────────────────────────
  readonly firstNameMaxLength = 100;
  readonly lastNameMaxLength  = 100;
  readonly addressMaxLength   = 255;
  readonly statusOptions: CustomerStatus[] = ['ACTIVE', 'INACTIVE', 'BLOCKED'];

  constructor(
    private fb: FormBuilder,
    private auth: AuthService,
    private router: Router,
    private route: ActivatedRoute,
    private lang: LangService,
    private notify: NotifierService,
    private modal: NgbModal
  ) {}

  // ── Lifecycle ─────────────────────────────────────────────────

  ngOnInit(): void {
    this.route.params.subscribe((params: any) => {
      const l = params['language'];
      if (l) this.langRoute = l;
      this.lang.changeLang(l);
      this.langRoute = this.lang.getLanguage();
    });

    this.buildForm();
    this.loadCustomers();
    this.loadCustomerCount();
  }

  // ── Form ──────────────────────────────────────────────────────

  private buildForm(): void {
    this.customerForm = this.fb.group({
      firstName: ['', [Validators.required, Validators.maxLength(this.firstNameMaxLength)]],
      lastName:  ['', [Validators.required, Validators.maxLength(this.lastNameMaxLength)]],
      email:     ['', [Validators.required, Validators.email]],
      phone:     ['', [Validators.pattern(/^[+]?[0-9]{10,15}$/)]],
      address:   ['', [Validators.maxLength(this.addressMaxLength)]],
      city:      [''],
      state:     [''],
      pinCode:   ['', [Validators.pattern(/^[0-9]{6}$/)]],
      country:   [''],
      status:    ['ACTIVE', [Validators.required]]
    });
  }

  formValidAndTouched(controlName: string): boolean {
    return this.formValidAndTouchedUtil(this.customerForm, controlName);
  }
    formValidAndTouchedUtil(form: FormGroup, controlName: string): boolean {
  if (!form) return false;
  const control = form.get(controlName);
  if (!control) return false;
  return control.invalid && (control.touched || control.dirty);
}

  getFieldError(controlName: string, label: string): string {
    const c = this.customerForm?.get(controlName);
    if (!c || !(c.touched || c.dirty) || !c.errors) return '';
    if (c.errors['required'])   return `${label} is required.`;
    if (c.errors['email'])      return `${label} is not a valid email.`;
    if (c.errors['pattern'])    return `${label} format is invalid.`;
    if (c.errors['maxlength'])  return `${label} cannot exceed ${c.errors['maxlength'].requiredLength} characters.`;
    return '';
  }

  // ── Modal open / close ────────────────────────────────────────

  openNew(): void {
    this.editMode = false;
    this.selectedData = {};
    this.customerForm.reset({ status: 'ACTIVE' });
    Object.keys(this.customerForm.controls).forEach(k => this.customerForm.get(k)?.enable());
    this.showModal();
  }



  closeModal(): void {
    this.editMode = false;
    this.selectedData = {};
    this.customerForm.reset({ status: 'ACTIVE' });
    this.hideModal();
  }

  private showModal(): void {
    const mdW = document.getElementById('customerModal');
    const body = document.getElementsByTagName('body')[0];
    body.classList.add('modal-open');
    mdW?.classList.remove('hide');
    mdW?.classList.add('show');
  }

  private hideModal(): void {
    const mdW = document.getElementById('customerModal');
    const body = document.getElementsByTagName('body')[0];
    body.classList.remove('modal-open');
    mdW?.classList.remove('show');
    mdW?.classList.add('hide');
  }

  // ── Save ─────────────────────────────────────────────────────

  callSapApi(): void {
    this.auth.queryService('qc/customers', {})
      .then((res: any) => {
        if (res?.code === '0000') {
          this.notify.notify('success', res?.message || 'Product sync successful');
          this.loadCustomers();
          this.loadCustomerCount();
        } else {
          this.notify.notify('error', res?.message || 'Product sync failed');
        }
      })
      .catch((err: any) => {
        this.notify.notify('error', err?.error?.message || err?.message || 'Error syncing products');
      });
  }

  // ── Load ─────────────────────────────────────────────────────

  loadCustomers(): void {
    const payload = {
      page:      this.currentPage - 1,
      size:      this.pageSize,
      search:    this.searchText  || '',
      startDate: this.startDate   || '',
      endDate:   this.endDate     || '',
      status:    this.statusFilter || ''
    };
    this.auth.createService('customer/page', payload).then((data: any) => {
      if (data) {
        this.customers   = (data.content || []).map((c: any) => this.normalizeCustomer(c));
        this.totalItems  = data.totalElements || 0;
      } else {
        this.customers  = [];
        this.totalItems = 0;
      }
    }).catch(() => {
      this.customers  = [];
      this.totalItems = 0;
    });
  }

  loadCustomerCount(): void {
    this.auth.queryService('customer-count', {}).then((data: any) => {
      this.count = data;
    }).catch(() => { this.count = null; });
  }

  // ── Filters ───────────────────────────────────────────────────

  onSearch(): void {
    this.currentPage = 1;
    this.loadCustomers();
  }

  onDateOrStatusChange(): void {
    this.currentPage = 1;
    this.loadCustomers();
  }

  /** Header stat card click – filter list by status (same as complaint page). */
  onStatusCardClick(status: CustomerStatus | ''): void {
    this.statusFilter = status;
    this.onDateOrStatusChange();
  }

  clearFilters(): void {
    this.searchText   = '';
    this.statusFilter = '';
    this.startDate    = this.getDateStringDaysAgo(30);
    this.endDate      = this.getTodayString();
    this.currentPage  = 1;
    this.loadCustomers();
  }

  get hasActiveFilters(): boolean {
    return !!(this.searchText || this.statusFilter || this.startDate || this.endDate);
  }

  // ── Pagination ────────────────────────────────────────────────

  get totalPages(): number {
    return Math.ceil(this.totalItems / this.pageSize) || 1;
  }

  get paginationRangeText(): string {
    const start = this.totalItems === 0 ? 0 : (this.currentPage - 1) * this.pageSize + 1;
    const end   = Math.min(this.currentPage * this.pageSize, this.totalItems);
    return `Showing ${start}–${end} of ${this.totalItems}`;
  }

  changePage(page: number): void {
    if (page < 1 || page > this.totalPages) return;
    this.currentPage = page;
    this.loadCustomers();
  }

  // ── Delete ────────────────────────────────────────────────────



  private normalizeCustomer(raw: any): CustomerDto {
    return {
      ...raw,
      id: raw.id,
      customerId: raw.customerId ?? raw.id,
      createdAt: raw.createdAt ?? raw.createdOn,
      updatedAt: raw.updatedAt ?? raw.modifiedOn ?? undefined,
    };
  }




  // ── Export ────────────────────────────────────────────────────

  exportCustomers(): void {
  this.auth.queryService('customer', {})
    .then((data: any) => {

      const rows = Array.isArray(data) ? data : [];

      if (!rows.length) {
        this.notify.notify('warning', 'No data available for export');
        return;
      }

      const headers = [
        'ID',
        'Customer Code',
        'Customer Name'
      ];

      const csvRows = rows.map((r: any) => [
        r.id ?? '',
        r.cardCode ?? '',
        r.cardName ?? ''
      ]);

      const csv = [headers, ...csvRows]
        .map(cols =>
          cols.map(v => `"${String(v ?? '').replace(/"/g, '""')}"`).join(',')
        )
        .join('\n');

      const blob = new Blob(
        [csv],
        { type: 'text/csv;charset=utf-8;' }
      );

      const url = URL.createObjectURL(blob);

      const anchor = document.createElement('a');
      anchor.href = url;
      anchor.download =
        `customers-${new Date().toISOString().slice(0, 10)}.csv`;

      anchor.click();

      URL.revokeObjectURL(url);

    })
    .catch((err: any) => {
      this.notify.notify(
        'error',
        err?.error?.message || 'Failed to export customers'
      );
    });
}

  refreshPage(): void {
    this.loadCustomers();
    this.loadCustomerCount();
  }

  // ── Helpers ───────────────────────────────────────────────────

  statusBadgeClass(status: string): string {
    return ({
      ACTIVE:   'customer-badge-active',
      INACTIVE: 'customer-badge-inactive',
      BLOCKED:  'customer-badge-blocked'
    } as Record<string, string>)[status] ?? '';
  }

  private isApiSuccess(res: any): boolean {
    if (res == null) return false;
    const code = res?.code;
    if (code !== undefined && code !== null) {
      return code === '0000' || code === 0 || code === '200' || code === 200;
    }
    if (res?.success === true) return true;
    if (res?.error || res?.errors) return false;
    return !!(res?.customerId || res?.id);
  }

  private isDeleteSuccess(res: any): boolean {
    if (res == null || res === '') return true;
    if (typeof res === 'object' && !Object.keys(res).length) return true;
    return false;
  }

  private getErrorMessage(res: any, fallback: string): string {
    return res?.message || res?.error || res?.details || fallback;
  }

  public getTodayString(): string {
    return new Date().toISOString().split('T')[0];
  }

  private getDateStringDaysAgo(days: number): string {
    const d = new Date();
    d.setDate(d.getDate() - days);
    return d.toISOString().split('T')[0];
  }


}
