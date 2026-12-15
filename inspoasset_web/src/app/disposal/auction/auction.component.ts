import { ActivatedRoute, Router } from '@angular/router';
import { LangService } from 'src/app/lang.service';
import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormControl, FormGroup, Validators, AbstractControl, ValidationErrors } from '@angular/forms';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { AuthService } from '../../services/auth.service';
import { NotifierService } from 'angular-notifier';
import { AppValidators } from '../../shared/validators/app.validators';

@Component({
  selector: 'app-auction',
  templateUrl: './auction.component.html',
  styleUrls: ['./auction.component.scss']
})
export class AuctionComponent implements OnInit {
  rowData: any[] = [];
  auctionForm!: FormGroup;
  showModal = false;
  editMode = false;
  selectedRow: any = null;

filteredData: any[] = [];
searchText = '';
currentPage = 1;
pageSize = 10;
totalItems = 0;
  rowToDelete: any = null;
  auctionStatuses = [
    { value: 'SCHEDULED', label: 'Scheduled' },
    { value: 'IN_PROGRESS', label: 'In Progress' },
    { value: 'COMPLETED', label: 'Completed' },
    { value: 'CANCELLED', label: 'Cancelled' }
  ];

  readonly createAuctionStatuses = [
    { value: 'SCHEDULED', label: 'Scheduled' }
  ];

  readonly editScheduledAuctionStatuses = [
    { value: 'SCHEDULED', label: 'Scheduled' },
    { value: 'CANCELLED', label: 'Cancelled' }
  ];

  readonly editNonScheduledAuctionStatuses = [
    { value: 'COMPLETED', label: 'Completed' },
    { value: 'CANCELLED', label: 'Cancelled' }
  ];

  private readonly editableDetailFields = [
    'auctionName',
    'scheduledDate',
    'startTime',
    'endTime',
    'location'
  ];

  constructor(
    private formBuilder: FormBuilder,
    private auth: AuthService,
    private notify: NotifierService,
    private lang: LangService,
    private route: ActivatedRoute,
    private router: Router,
    private modal: NgbModal
  ) {}

  ngOnInit(): void {
    this.buildForm();
    this.loadData();
  }

  buildForm(): void {
    this.auctionForm = this.formBuilder.group({
      auctionId: [null],
      auctionNumber: [''],
      auctionName: ['', [Validators.required]],
      scheduledDate: ['', [Validators.required]],
      startTime: ['', [Validators.required, this.timeNotInPastValidator.bind(this)]],
      endTime: ['', [Validators.required, this.endTimeAfterStartValidator.bind(this), this.timeNotInPastValidator.bind(this)]],
      location: ['', [Validators.required]],
      status: ['SCHEDULED', [Validators.required, this.editStatusValidator.bind(this)]],
      notes: ['']
    });

    this.auctionForm.get('scheduledDate')?.valueChanges.subscribe(() => {
      this.auctionForm.get('startTime')?.updateValueAndValidity({ emitEvent: false });
      this.auctionForm.get('endTime')?.updateValueAndValidity({ emitEvent: false });
    });
    this.auctionForm.get('startTime')?.valueChanges.subscribe(() => {
      this.auctionForm.get('endTime')?.updateValueAndValidity({ emitEvent: false });
    });
  }

  get todayMinDateForInput(): string {
    const d = new Date();
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
  }

  get isScheduledDateToday(): boolean {
    const dateVal = this.auctionForm?.get('scheduledDate')?.value;
    if (!dateVal) return false;
    const date = new Date(dateVal);
    if (isNaN(date.getTime())) return false;
    const today = new Date();
    return date.getFullYear() === today.getFullYear()
      && date.getMonth() === today.getMonth()
      && date.getDate() === today.getDate();
  }

  get currentMinTimeForInput(): string | null {
    if (!this.isScheduledDateToday) return null;
    const d = new Date();
    return `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`;
  }

  private shouldValidateFutureSchedule(): boolean {
    return !this.editMode || this.canEditAuctionDetailsInEditMode();
  }

  private scheduledDateNotPastValidator(control: AbstractControl): ValidationErrors | null {
    if (!this.shouldValidateFutureSchedule()) return null;
    return AppValidators.todayOrFutureDate()(control);
  }

  private timeNotInPastValidator(control: AbstractControl): ValidationErrors | null {
    if (!this.shouldValidateFutureSchedule()) return null;
    const parent = control.parent;
    if (!parent) return null;
    const dateVal = parent.get('scheduledDate')?.value;
    const timeVal = control.value;
    if (!dateVal || !timeVal) return null;

    const date = new Date(dateVal);
    if (isNaN(date.getTime())) return null;

    const now = new Date();
    const dateOnly = new Date(date.getFullYear(), date.getMonth(), date.getDate());
    const todayOnly = new Date(now.getFullYear(), now.getMonth(), now.getDate());
    if (dateOnly > todayOnly) return null;
    if (dateOnly < todayOnly) return { pastDateTime: true };

    const parts = String(timeVal).split(':');
    const hours = parseInt(parts[0], 10);
    const minutes = parseInt(parts[1] || '0', 10);
    if (isNaN(hours) || isNaN(minutes)) return null;

    const timeMinutes = hours * 60 + minutes;
    const nowMinutes = now.getHours() * 60 + now.getMinutes();
    return timeMinutes < nowMinutes ? { pastDateTime: true } : null;
  }

  private endTimeAfterStartValidator(control: AbstractControl): ValidationErrors | null {
    const parent = control.parent;
    if (!parent) return null;
    const startTime = parent.get('startTime')?.value;
    const endTime = control.value;
    if (!startTime || !endTime) return null;
    return endTime <= startTime ? { endAfterStartTime: true } : null;
  }

  private editStatusValidator(control: AbstractControl): ValidationErrors | null {
    if (!this.editMode) return null;
    const status = control.value;
    const allowedStatuses = this.canEditAuctionDetailsInEditMode()
      ? ['SCHEDULED', 'CANCELLED']
      : ['COMPLETED', 'CANCELLED'];
    return allowedStatuses.includes(status) ? null : { invalidStatus: true };
  }

  private updateStatusControlState(): void {
    const statusControl = this.auctionForm.get('status');
    if (!statusControl) return;

    if (this.editMode) {
      statusControl.enable({ emitEvent: false });
    } else {
      statusControl.setValue('SCHEDULED', { emitEvent: false });
      statusControl.disable({ emitEvent: false });
    }
    statusControl.updateValueAndValidity({ emitEvent: false });
  }

  private canEditAuctionDetailsInEditMode(): boolean {
    return this.selectedRow?.status === 'SCHEDULED';
  }

  private updateEditFieldStates(): void {
    const allowDetailEdit = !this.editMode || this.canEditAuctionDetailsInEditMode();

    this.editableDetailFields.forEach((field) => {
      const control = this.auctionForm.get(field);
      if (!control) return;
      if (allowDetailEdit) {
        control.enable({ emitEvent: false });
      } else {
        control.disable({ emitEvent: false });
      }
    });

    this.auctionForm.get('notes')?.enable({ emitEvent: false });
    this.updateStatusControlState();
  }

  private resetFormControlStates(): void {
    [...this.editableDetailFields, 'status', 'notes'].forEach((field) => {
      this.auctionForm.get(field)?.enable({ emitEvent: false });
    });
  }

  get modalStatusOptions(): { value: string; label: string }[] {
    if (!this.editMode) return this.createAuctionStatuses;
    return this.canEditAuctionDetailsInEditMode()
      ? this.editScheduledAuctionStatuses
      : this.editNonScheduledAuctionStatuses;
  }

  private updateScheduledDateValidators(): void {
    const control = this.auctionForm.get('scheduledDate');
    control?.setValidators([Validators.required, this.scheduledDateNotPastValidator.bind(this)]);
    control?.updateValueAndValidity({ emitEvent: false });
    this.auctionForm.get('startTime')?.updateValueAndValidity({ emitEvent: false });
    this.auctionForm.get('endTime')?.updateValueAndValidity({ emitEvent: false });
  }

  getFieldError(controlName: string, label: string): string {
    const control = this.auctionForm.get(controlName);
    if (!control?.invalid || !(control.dirty || control.touched)) return '';

    if (control.errors?.['required']) {
      return `${label} is required`;
    }
    if (control.errors?.['todayOrFutureDate']) {
      return `${label} must not be in the past.`;
    }
    if (control.errors?.['pastDateTime']) {
      return `${label} must not be in the past.`;
    }
    if (control.errors?.['endAfterStartTime']) {
      return 'End time must be after start time.';
    }
    if (control.errors?.['invalidStatus']) {
      return this.canEditAuctionDetailsInEditMode()
        ? 'Status must be Scheduled or Cancelled.'
        : 'Status must be Completed or Cancelled.';
    }
    return '';
  }

  // loadData(): void {
  //   this.auth.queryService('auction', {}).then((response: any) => {
  //     if (response && response.code === '0000' && response.data) {
  //       this.rowData = Array.isArray(response.data) ? response.data : [];
  //     } else if (Array.isArray(response)) {
  //       this.rowData = response;
  //     } else {
  //       this.rowData = [];
  //     }
  //     this.applyFilters();
  //   }).catch(() => {
  //     this.rowData = [];
  //     this.applyFilters();
  //   });
  // }
loadData(): void {
  const payload = {
    page: this.currentPage - 1, // Spring is 0-based
    size: this.pageSize,
    search: this.searchText || ''
  };

  this.auth.createService('auction/page', payload).then((data: any) => {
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
    this.updateScheduledDateValidators();
    const { startTime, endTime } = this.getDefaultCreateTimes();
    this.auctionForm.reset({
      auctionId: null,
      auctionNumber: '',
      auctionName: '',
      scheduledDate: this.toDateInputValue(new Date()),
      startTime,
      endTime,
      location: '',
      status: 'SCHEDULED',
      notes: ''
    });
    this.updateEditFieldStates();
    this.showModal = true;
    this.toggleModalBody(true);
  }

  /** Default create times rounded up to the next half-hour slot. */
  private getDefaultCreateTimes(): { startTime: string; endTime: string } {
    const now = new Date();
    const currentMinutes = now.getHours() * 60 + now.getMinutes();
    // Round up to next :00 or :30 (e.g. 18:10 → 18:30, 18:30 → 18:30, 18:31 → 19:00)
    let startMinutes = Math.ceil(currentMinutes / 30) * 30;
    if (startMinutes >= 24 * 60) {
      startMinutes = 23 * 60 + 30; // last half-hour slot of the day
    }
    const endMinutes = Math.min(startMinutes + 8 * 60, 23 * 60 + 30);
    return {
      startTime: this.formatMinutesAsTime(startMinutes),
      endTime: this.formatMinutesAsTime(Math.max(endMinutes, startMinutes + 30))
    };
  }

  private formatMinutesAsTime(totalMinutes: number): string {
    const hours = Math.floor(totalMinutes / 60);
    const minutes = totalMinutes % 60;
    return `${String(hours).padStart(2, '0')}:${String(minutes).padStart(2, '0')}`;
  }

  openEdit(row: any): void {
    this.editMode = true;
    this.selectedRow = row;
    this.updateScheduledDateValidators();
    const editableStatus = row?.status === 'IN_PROGRESS' ? null : (row?.status ?? null);
    this.auctionForm.patchValue({
      ...row,
      scheduledDate: this.toDateInputValue(row.scheduledDate),
      status: editableStatus
    });
    this.updateEditFieldStates();
    this.showModal = true;
    this.toggleModalBody(true);
  }

  closeModal(): void {
    this.showModal = false;
    this.editMode = false;
    this.selectedRow = null;
    this.resetFormControlStates();
    this.toggleModalBody(false);
  }

  private toggleModalBody(show: boolean): void {
    const el = document.getElementById('auctionModal');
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
    if (this.auctionForm.invalid) {
      Object.keys(this.auctionForm.controls).forEach(key => {
        const c = this.auctionForm.get(key);
        if (c instanceof FormControl) c.markAsTouched();
      });
      return;
    }
    const payload = { ...this.auctionForm.getRawValue() };
    if (this.editMode && this.selectedRow?.auctionId) {
      payload.auctionId = this.selectedRow.auctionId;
      this.auth.updateService('auction', payload).then((data: any) => {
        if (this.isAuctionApiSuccess(data)) {
          this.notify.notify('success', 'Auction updated');
          this.closeModal();
          this.loadData();
        } else {
          this.notify.notify('error', this.getAuctionErrorMessage(data, 'Update failed'));
        }
      }).catch(() => this.notify.notify('error', 'Error updating auction'));
    } else {
      this.auth.createService('auction', payload).then((data: any) => {
        if (this.isAuctionApiSuccess(data)) {
          this.notify.notify('success', 'Auction created');
          this.closeModal();
          this.loadData();
        } else {
          this.notify.notify('error', this.getAuctionErrorMessage(data, 'Create failed'));
        }
      }).catch(() => this.notify.notify('error', 'Error creating auction'));
    }
  }

  openDelete(row: any, content: any): void {
    if (!row || row.auctionId == null) return;
    this.rowToDelete = row;
    this.modal.open(content, { ariaLabelledBy: 'modal-basic-title', size: 'sm', backdrop: 'static' });
  }

  deleteRow(): void {
    if (!this.rowToDelete || this.rowToDelete.auctionId == null) return;
    this.auth.deleteService('auction', this.rowToDelete.auctionId).then((data: any) => {
      if (this.isAuctionDeleteSuccess(data)) {
        this.notify.notify('success', data?.message || 'Auction deleted');
        this.rowToDelete = null;
        this.modal.dismissAll();
        if (this.rowData.length === 1 && this.currentPage > 1) {
          this.currentPage--;
        }
        this.loadData();
      } else {
        this.notify.notify('error', this.getAuctionErrorMessage(data, 'Delete failed'));
      }
    }).catch(() => this.notify.notify('error', 'Error deleting auction'));
  }

  view(row: any): void {
    const lang = this.route.snapshot.params['language'] || this.lang.getLanguage?.() || 'en';
    this.router.navigate(['/', lang, 'home', 'auction', row.auctionId]);
  }

  trackByAuction(_: number, row: any): any {
    return row?.auctionId ?? row;
  }

  getStatusClass(status: string): string {
    if (status === 'COMPLETED') return 'auction-badge-success';
    if (status === 'IN_PROGRESS') return 'auction-badge-warning';
    if (status === 'SCHEDULED') return 'auction-badge-info';
    if (status === 'CANCELLED') return 'auction-badge-danger';
    return '';
  }

  getStatusLabel(status: string): string {
    const s = this.auctionStatuses.find(x => x.value === status);
    return s ? s.label : (status || '-');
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
      (r.auctionName && r.auctionName.toString().toLowerCase().includes(q)) ||
      (r.auctionNumber && r.auctionNumber.toString().toLowerCase().includes(q)) ||
      (r.location && r.location.toString().toLowerCase().includes(q)) ||
      (r.scheduledDate && r.scheduledDate.toString().toLowerCase().includes(q)) ||
      (this.getStatusLabel(r.status).toLowerCase().includes(q))
    );
  }
  this.filteredData = result;
  this.totalItems = result.length;
}

// onSearch(): void {
//   this.applyFilters();
//   this.currentPage = 1;
// }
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

exportAuctions(): void {
  const rows = Array.isArray(this.rowData) ? this.rowData : [];
  if (!rows.length) {
    this.notify.notify('warning', 'No auctions to export');
    return;
  }

  const headers = ['Auction Number', 'Name', 'Scheduled Date', 'Location', 'Status'];
  const csvRows = rows.map((row: any) => ([
    row?.auctionNumber ?? '',
    row?.auctionName ?? '',
    row?.scheduledDate ? this.toDateInputValue(row.scheduledDate) : '',
    row?.location ?? '',
    this.getStatusLabel(row?.status)
  ]));

  const csv = [headers, ...csvRows]
    .map(cols => cols.map(v => `"${String(v ?? '').replace(/"/g, '""')}"`).join(','))
    .join('\n');

  const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement('a');
  anchor.href = url;
  anchor.download = `auctions-${new Date().toISOString().slice(0, 10)}.csv`;
  anchor.click();
  URL.revokeObjectURL(url);
}

refreshPage(): void {
  this.loadData();
}

  private isAuctionApiSuccess(response: any): boolean {
    if (response == null) return false;
    const code = response?.code;
    if (code !== undefined && code !== null) {
      return code === '0000' || code === 0 || code === '200' || code === 200;
    }
    if (response?.success === true) return true;
    if (response?.error || response?.errors) return false;
    const body = response?.data ?? response;
    return !!(body?.auctionId || body?.id);
  }

  private isAuctionDeleteSuccess(response: any): boolean {
    if (response == null || response === '') return true;
    if (typeof response === 'object' && !Object.keys(response).length) return true;
    if (this.isAuctionApiSuccess(response)) return true;
    return false;
  }

  private getAuctionErrorMessage(response: any, fallback: string): string {
    if (!response) return fallback;
    return response?.message || response?.error || response?.details || fallback;
  }
}
