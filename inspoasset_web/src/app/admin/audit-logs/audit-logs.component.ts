import { Component, OnDestroy, OnInit, ChangeDetectorRef, NgZone } from '@angular/core';
import { AbstractControl, FormBuilder, FormGroup, ValidationErrors, ValidatorFn, Validators } from '@angular/forms';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { AuditService } from '../../services/audit.service';
import { NotifierService } from 'angular-notifier';
import { LangService } from '../../lang.service';
import { AuditLog, AuditLogFilter, AuditAction, AuditResult } from '../../models/audit-log.model';

export interface UserOption {
  userId: string;
  username: string;
}
@Component({
  selector: 'app-audit-logs',
  templateUrl: './audit-logs.component.html',
  styleUrls: ['./audit-logs.component.scss']
})
export class AuditLogsComponent implements OnInit, OnDestroy {
  auditLogs: AuditLog[] = [];
  filteredLogs: AuditLog[] = [];
  selectedLog: AuditLog | null = null;
  filterForm!: FormGroup;
  searchText: string = '';

  // Pagination
  // p: number = 1;
  // itemsPerPage: number = 10;
  p: number = 1;
itemsPerPage: number = 10;
totalItems: number = 0;
totalPages: number = 0;

  // Actions and results for filters
  actions = Object.values(AuditAction);
  results = Object.values(AuditResult);

  // Entity types (can be loaded dynamically)
  entityTypes: string[] = ['ASSET', 'CONTRACT', 'VENDOR', 'USER', 'ROLE', 'DEPARTMENT', 'ORGANIZATION'];

  /** True while audit logs are being fetched from the API. */
  loading = false;
  langRoute: string = 'en';

  maxSelectableDate = this.toDateInputValue(new Date());
  private filterDebounceTimer: ReturnType<typeof setTimeout> | null = null;
  private searchDebounceTimer: ReturnType<typeof setTimeout> | null = null;

  users: UserOption[] = [];

  constructor(
    private fb: FormBuilder,
    private auditService: AuditService,
    private notifier: NotifierService,
    private modalService: NgbModal,
    private cdr: ChangeDetectorRef,
    private ngZone: NgZone,
    private lang: LangService
  ) {
    this.initializeFilterForm();
  }

  ngOnInit(): void {
    this.langRoute = this.lang.getLanguage() || 'en';
    this.loadAuditLogs();
    this.getUsersList().then(users => {
      this.users = users;
    });
  }

  ngOnDestroy(): void {
    if (this.filterDebounceTimer) {
      clearTimeout(this.filterDebounceTimer);
      this.filterDebounceTimer = null;
    }
    if (this.searchDebounceTimer) {
      clearTimeout(this.searchDebounceTimer);
      this.searchDebounceTimer = null;
    }
  }

  /**
   * Validator: end date must be on or after start date.
   */
  private endDateNotBeforeStartDateValidator(): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      const startVal = this.filterForm?.get('startDate')?.value;
      const endVal = control.value;
      if (!startVal || !endVal) return null;
      const start = this.parseDateValue(startVal);
      const end = this.parseDateValue(endVal);
      if (isNaN(start.getTime()) || isNaN(end.getTime())) return null;
      if (end < start) return { endDateBeforeStart: true };
      return null;
    };
  }

  /**
   * Validator: date must be valid DD-MM-YYYY or ISO date (yyyy-mm-dd).
   */
  private validDateFormatValidator(): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      const val = control.value;
      if (!val) return null;
      const parsed = this.parseDateValue(val);
      if (isNaN(parsed.getTime())) return { invalidDateFormat: true };
      return null;
    };
  }

  /**
   * Validator: start date must not be in the future.
   */
  private startDateNotFutureValidator(): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      const val = control.value;
      if (!val) return null;
      const start = this.parseDateValue(val);
      if (isNaN(start.getTime())) return null;
      const today = new Date();
      const todayOnly = new Date(today.getFullYear(), today.getMonth(), today.getDate());
      if (start > todayOnly) return { startDateFuture: true };
      return null;
    };
  }

  /**
   * Validator: end date must not be in the future.
   */
  private endDateNotFutureValidator(): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      const val = control.value;
      if (!val) return null;
      const end = this.parseDateValue(val);
      if (isNaN(end.getTime())) return null;
      const today = new Date();
      const todayOnly = new Date(today.getFullYear(), today.getMonth(), today.getDate());
      if (end > todayOnly) return { endDateFuture: true };
      return null;
    };
  }

  private toDateInputValue(d: Date): string {
    return d.toISOString().slice(0, 10);
  }

  isStartDateValid(): boolean {
    const control = this.filterForm?.get('startDate');
    if (!control) return false;
    return !!control.value && !control.errors;
  }

  /**
   * Parse DD-MM-YYYY or yyyy-mm-dd into a date-only object.
   */
  private parseDateValue(value: string | Date): Date {
    if (value instanceof Date) {
      return new Date(value.getFullYear(), value.getMonth(), value.getDate());
    }
    if (typeof value === 'string') {
      const v = value.trim();
      if (/^\d{2}-\d{2}-\d{4}$/.test(v)) {
        const [dd, mm, yyyy] = v.split('-').map(Number);
        const d = new Date(yyyy, mm - 1, dd);
        if (d.getFullYear() === yyyy && d.getMonth() === mm - 1 && d.getDate() === dd) {
          return d;
        }
        return new Date(NaN);
      }
      if (/^\d{4}-\d{2}-\d{2}$/.test(v)) {
        const [yyyy, mm, dd] = v.split('-').map(Number);
        const d = new Date(yyyy, mm - 1, dd);
        if (d.getFullYear() === yyyy && d.getMonth() === mm - 1 && d.getDate() === dd) {
          return d;
        }
      }
    }
    const d = new Date(value as any);
    return new Date(d.getFullYear(), d.getMonth(), d.getDate());
  }

  /**
   * Initialize filter form. When server-side filter fields change, refetch from API (debounced).
   * End date is validated to be >= start date; end date picker min is bound to start date.
   */
  initializeFilterForm(): void {
    const today = new Date();
    const lastWeek = new Date(today.getTime() - 7 * 24 * 60 * 60 * 1000);

    this.filterForm = this.fb.group({
      startDate: [this.toDateInputValue(lastWeek), [Validators.required, this.validDateFormatValidator(), this.startDateNotFutureValidator()]],
      endDate: [this.toDateInputValue(today), [Validators.required, this.validDateFormatValidator(), this.endDateNotBeforeStartDateValidator(), this.endDateNotFutureValidator()]],
      userId: [''],
      action: [''],
      entityType: [''],
      entityId: [''],
      result: ['']
    });

    this.filterForm.get('startDate')?.valueChanges.subscribe((startVal: string) => {
      const endControl = this.filterForm.get('endDate');
      const start = this.parseDateValue(startVal);
      const hasValidStartDate = !isNaN(start.getTime()) && startVal !== '';

      if (!hasValidStartDate) {
        if (endControl?.enabled) {
          endControl?.disable({ emitEvent: false });
        }
        return;
      }

      if (endControl?.disabled) {
        endControl.enable({ emitEvent: false });
      }

      if (!endControl?.value) {
        endControl?.setValue(this.toDateInputValue(start), { emitEvent: false });
      } else {
        const end = this.parseDateValue(endControl.value);
        if (!isNaN(end.getTime()) && end < start) {
          endControl.setValue(this.toDateInputValue(start), { emitEvent: false });
        }
      }
      endControl?.updateValueAndValidity();
    });

    if (!this.isStartDateValid()) {
      this.filterForm.get('endDate')?.disable({ emitEvent: false });
    }

    this.filterForm.valueChanges.subscribe(() => {
      if (this.filterDebounceTimer) {
        clearTimeout(this.filterDebounceTimer);
      }
      this.filterDebounceTimer = setTimeout(() => {
        if (this.filterForm.invalid) return;
        this.p = 1;
        this.loadAuditLogs();
      }, 300);
    });

  }

  trackByLog(_index: number, log: AuditLog): string {
    return log.id ?? log.timestamp?.toString() ?? _index.toString();
  }

  /**
   * Load audit logs
   */
  // loadAuditLogs(): void {
  //   if (!this.filterForm) return;
  //   const filter = this.buildFilter();
  //   this.loading = true;
  //   this.cdr.detectChanges();

  //   this.auditService.queryAuditLogs(filter).then(logs => {
  //     const list = Array.isArray(logs) ? [...logs] : [];
  //     this.ngZone.run(() => {
  //       this.auditLogs = list;
  //       this.applyFilters();
  //       this.loading = false;
  //       this.cdr.detectChanges();
  //     });
  //   }).catch(error => {
  //     this.ngZone.run(() => {
  //       this.notifier.notify('error', 'Error loading audit logs');
  //       console.error('Error:', error);
  //       this.auditLogs = [];
  //       this.filteredLogs = [];
  //       this.loading = false;
  //       this.cdr.detectChanges();
  //     });
  //   });
  // }
loadAuditLogs(): void {
  if (!this.filterForm) return;
  const filter = this.buildFilter();
  this.loading = true;
  this.cdr.detectChanges();

  this.auditService.queryAuditLogs(filter).then((pageResponse: any) => {
    this.ngZone.run(() => {
      this.auditLogs = pageResponse?.content || [];
      this.totalItems = pageResponse?.totalElements || 0;
      this.totalPages = pageResponse?.totalPages || 0;
      this.applyFilters();
      this.loading = false;
      this.cdr.detectChanges();
    });
  }).catch(error => {
    this.ngZone.run(() => {
      this.notifier.notify('error', 'Error loading audit logs');
      console.error('Error:', error);
      this.auditLogs = [];
      this.filteredLogs = [];
      this.totalItems = 0;
      this.totalPages = 0;
      this.loading = false;
      this.cdr.detectChanges();
    });
  });
}
changePage(newPage: number): void {
  if (newPage < 1 || newPage > this.totalPages || newPage === this.p) {
    return;
  }
  this.p = newPage;
  this.loadAuditLogs();
}

get paginationRangeText(): string {
  if (this.totalItems === 0) {
    return 'No results';
  }
  const start = (this.p - 1) * this.itemsPerPage + 1;
  const end = Math.min(this.p * this.itemsPerPage, this.totalItems);
  return `Showing ${start}–${end} of ${this.totalItems}`;
}
  /**
   * Build filter from form
   */
  // buildFilter(): AuditLogFilter {
  //   const formValue = this.filterForm.value;
  //   const toDate = (v: string | Date) => (typeof v === 'string' ? new Date(v) : v);
  //   return {
  //     startDate: formValue.startDate ? toDate(formValue.startDate) : undefined,
  //     endDate: formValue.endDate ? toDate(formValue.endDate) : undefined,
  //     userId: formValue.userId || undefined,
  //     action: formValue.action || undefined,
  //     entityType: formValue.entityType || undefined,
  //     entityId: formValue.entityId || undefined,
  //     result: formValue.result || undefined,
  //     search: this.searchText?.trim() || undefined,
  //     page: this.p,
  //     pageSize: this.itemsPerPage
  //   };
  // }

  buildFilter(): AuditLogFilter {
  const formValue = this.filterForm.value;

  // Normalize date-only strings ("yyyy-mm-dd") to explicit UTC start/end of day.
  // `new Date("yyyy-mm-dd")` alone parses to 00:00:00.000Z, which silently
  // excludes same-day records when used as the *end* of a range.
  const toStartOfDay = (v: string | Date): Date =>
    typeof v === 'string' ? new Date(`${v}T00:00:00.000Z`) : v;
  const toEndOfDay = (v: string | Date): Date =>
    typeof v === 'string' ? new Date(`${v}T23:59:59.999Z`) : v;

  return {
    startDate: formValue.startDate ? toStartOfDay(formValue.startDate) : undefined,
    endDate: formValue.endDate ? toEndOfDay(formValue.endDate) : undefined,
    userId: formValue.userId || undefined,
    action: formValue.action || undefined,
    entityType: formValue.entityType || undefined,
    entityId: formValue.entityId || undefined,
    result: formValue.result || undefined,
    search: this.searchText?.trim() || undefined,
    page: this.p,
    pageSize: this.itemsPerPage
  };
}

  /**
   * Apply filters and search
   */
  applyFilters(): void {
    let filtered = [...(this.auditLogs || [])];

    if (this.searchText && this.searchText.trim()) {
      const search = this.searchText.trim().toLowerCase();
      filtered = filtered.filter(log =>
        (log.userName && log.userName.toLowerCase().includes(search)) ||
        (log.userEmail && log.userEmail.toLowerCase().includes(search)) ||
        (log.entityName && log.entityName.toLowerCase().includes(search)) ||
        (log.entityId && String(log.entityId).toLowerCase().includes(search)) ||
        (log.action && String(log.action).toLowerCase().includes(search))
      );
    }

    this.filteredLogs = filtered;
  }

  onSearchTextChange(value: string): void {
    this.searchText = value ?? '';
    if (this.searchDebounceTimer) {
      clearTimeout(this.searchDebounceTimer);
    }
    this.searchDebounceTimer = setTimeout(() => {
      this.p = 1;
      this.loadAuditLogs();
    }, 300);
  }

  /**
   * View log details
   */
  viewLogDetails(log: AuditLog, template: any): void {
    this.selectedLog = log;
    this.modalService.open(template, { size: 'lg' });
  }

  /**
   * Export logs
   */
  exportLogs(format: 'csv' | 'excel'): void {
    const filter = this.buildFilter();

    this.auditService.exportAuditLogs(filter, format).then(() => {
      this.notifier.notify('success', `Audit logs exported as ${format.toUpperCase()}`);
    }).catch(error => {
      this.notifier.notify('error', 'Error exporting audit logs');
      console.error('Error:', error);
    });
  }

  /**
   * Get action badge class
   */
  getActionClass(action: AuditAction | string | undefined): string {
    if (!action) return 'badge-secondary';
    if (action === AuditAction.CREATE) return 'badge-success';
    if (action === AuditAction.UPDATE) return 'badge-warning';
    if (action === AuditAction.DELETE) return 'badge-danger';
    if (action === AuditAction.APPROVE) return 'badge-info';
    if (action === AuditAction.REJECT) return 'badge-danger';
    return 'badge-secondary';
  }

  /**
   * Get result badge class
   */
  getResultClass(result: AuditResult | string | undefined): string {
    if (!result) return 'badge-warning';
    if (result === AuditResult.SUCCESS) return 'badge-success';
    if (result === AuditResult.FAILURE) return 'badge-danger';
    return 'badge-warning';
  }

  /**
   * Reset filters and refetch with default date range and no action/entity/result filter.
   */
  resetFilters(): void {
    const today = new Date();
    const lastWeek = new Date(today.getTime() - 7 * 24 * 60 * 60 * 1000);
    this.searchText = '';
    this.filterForm.reset({
      startDate: this.toDateInputValue(lastWeek),
      endDate: this.toDateInputValue(today),
      userId: '',
      action: '',
      entityType: '',
      entityId: '',
      result: ''
    }, { emitEvent: false });
    this.p = 1;
    this.loadAuditLogs();
  }

  /**
   * Apply current filter and refetch from API (e.g. after changing dates/dropdowns).
   */
  applyFilterAndLoad(): void {
    this.p = 1;
    this.loadAuditLogs();
  }

  /**
   * Format a value for display in the detail modal (pretty-print JSON when possible).
   */
  formatJsonForDisplay(value: any): string {
    if (value == null || value === '') return '—';
    if (typeof value === 'string') {
      try {
        const parsed = JSON.parse(value);
        return JSON.stringify(parsed, null, 2);
      } catch {
        return value;
      }
    }
    try {
      return JSON.stringify(value, null, 2);
    } catch {
      return String(value);
    }
  }

  /**
   * User display string for the detail modal (handles missing name/email).
   */
  getDisplayUser(log: AuditLog | null): string {
    if (!log) return '—';
    const name = log.userName?.trim() || 'unknown';
    const email = log.userEmail?.trim() || 'unknown';
    return `${name} (${email})`;
  }

  /**
   * Copy JSON block to clipboard and show a short notification.
   */
  copyToClipboard(text: string): void {
    if (!text || text === '—') return;
    navigator.clipboard.writeText(text).then(() => {
      this.notifier.notify('success', 'Copied to clipboard');
    }).catch(() => {
      this.notifier.notify('error', 'Failed to copy');
    });
  }
   getUsersList(): Promise<UserOption[]> {
    return this.auditService.getUserList()
      .then((res: any) => {
        const arr = Array.isArray(res) ? res : (res?.data ?? []);
        return arr.map((u: any) => ({
          userId: u.userId,
          username: u.username
        }));
      })
      .catch(() => []);
  }
}
