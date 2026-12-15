import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit } from '@angular/core';
import { AbstractControl, FormBuilder, FormGroup, ValidationErrors, Validators } from '@angular/forms';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { AuthService } from 'src/app/services/auth.service';
import { NotifierService } from 'angular-notifier';
import { AppValidators } from 'src/app/shared/validators/app.validators';
import { VALIDATION } from 'src/app/shared/validators/validation.config';
import { getFormError } from 'src/app/shared/utils/form-error.util';

function isActiveRecord(item: any): boolean {
  const status = (item?.status ?? item?.activeStatus ?? '').toString().toLowerCase();
  const activeFlag = item?.active;
  if (typeof activeFlag === 'boolean') {
    return activeFlag;
  }
  if (typeof activeFlag === 'string') {
    return activeFlag.toLowerCase() === 'true';
  }
  if (status === 'inactive' || status === 'disabled' || status === 'i') {
    return false;
  }
  if (status === 'active' || status === 'a') {
    return true;
  }
  return !status;
}

@Component({
  selector: 'app-spare',
  templateUrl: './spare.component.html',
  styleUrls: ['./spare.component.scss']
})
export class SpareComponent implements OnInit {
  rowData: any[] = [];
  masterData: any = {};
  spareForm!: FormGroup;
  showModal = false;
  editMode = false;
  selectedRow: any = null;
  viewRow: any = null;
  filteredData: any[] = [];
  searchText = '';
  currentPage = 1;
  pageSize = 10;
  totalItems = 0;
  rowToDelete: any = null;
  deleting = false;
  formSubmitAttempted = false;

  readonly partNameMinLength = 2;
  readonly partNameMaxLength = 100;
  readonly partNumberMinLength = 2;
  readonly partNumberMaxLength = 50;
  readonly descriptionMaxLength = VALIDATION.LEN_500;

  constructor(
    private formBuilder: FormBuilder,
    private auth: AuthService,
    private notify: NotifierService,
    private modal: NgbModal
  ) { }

  ngOnInit(): void {
    this.buildForm();
    this.queryMasterData();
    this.loadData();
  }

  queryMasterData(): void {
    this.auth.queryService('listValues', {}).then((data: any) => {
      this.masterData = data || {};
      this.spareForm?.get('site')?.updateValueAndValidity({ emitEvent: false });
      this.spareForm?.get('vendor')?.updateValueAndValidity({ emitEvent: false });
    }).catch((err) => console.log(err));
  }

  buildForm(): void {
    this.spareForm = this.formBuilder.group({
      spareId: [null],
      partName: [
        '',
        [
          AppValidators.required(),
          AppValidators.noLeadingTrailingSpaces(),
          AppValidators.minLength(this.partNameMinLength),
          AppValidators.maxLength(this.partNameMaxLength),
          AppValidators.pattern(
            VALIDATION.PATTERN_ALPHA_NUM_SPACE_HYPHEN,
            VALIDATION.PATTERN_KEYS.ALPHA_NUM_SPACE_HYPHEN
          )
        ]
      ],
      partNumber: [
        '',
        [
          AppValidators.required(),
          AppValidators.noLeadingTrailingSpaces(),
          AppValidators.minLength(this.partNumberMinLength),
          AppValidators.maxLength(this.partNumberMaxLength),
          AppValidators.pattern(VALIDATION.PATTERN_SERIAL, VALIDATION.PATTERN_KEYS.SERIAL)
        ]
      ],
      partPrice: ['', [AppValidators.required(), AppValidators.partPrice()]],
      partQuantity: ['', [AppValidators.required(), AppValidators.partQuantity()]],
      site: [null, [Validators.required, this.activeSiteValidator.bind(this)]],
      vendor: [null, [Validators.required, this.activeVendorValidator.bind(this)]],
      description: [
        '',
        [AppValidators.maxLength(this.descriptionMaxLength), AppValidators.noLeadingTrailingSpaces()]
      ]
    });
  }

  /** Active sites for dropdown; keeps current value when editing an inactive site. */
  get sitesForForm(): any[] {
    const all = Array.isArray(this.masterData?.site) ? this.masterData.site : [];
    const active = all.filter(isActiveRecord);
    const sid = this.spareForm?.get('site')?.value;
    if (sid == null || sid === '') {
      return active;
    }
    if (active.some((s: any) => s?.siteId == sid || s?.id == sid)) {
      return active;
    }
    const current = all.find((s: any) => s?.siteId == sid || s?.id == sid);
    return current ? [...active, current] : active;
  }

  /** Active vendors for dropdown; keeps current value when editing an inactive vendor. */
  get vendorsForForm(): any[] {
    const all = Array.isArray(this.masterData?.vendor) ? this.masterData.vendor : [];
    const active = all.filter(isActiveRecord);
    const vid = this.spareForm?.get('vendor')?.value;
    if (vid == null || vid === '') {
      return active;
    }
    if (active.some((v: any) => v?.vendorId == vid || v?.id == vid)) {
      return active;
    }
    const current = all.find((v: any) => v?.vendorId == vid || v?.id == vid);
    return current ? [...active, current] : active;
  }

  getError(controlName: string, label?: string): string {
    return getFormError(this.spareForm.get(controlName), label, this.formSubmitAttempted);
  }

  preventNegativeKey(event: KeyboardEvent): void {
    if (event.key === '-' || event.key === 'e' || event.key === 'E') {
      event.preventDefault();
    }
  }

  private activeSiteValidator(control: AbstractControl): ValidationErrors | null {
    const id = control.value;
    if (id == null || id === '') {
      return null;
    }
    const all = Array.isArray(this.masterData?.site) ? this.masterData.site : [];
    const raw = all.find((x: any) => x?.siteId == id || x?.id == id);
    if (!raw) {
      return { unknownSite: true };
    }
    if (!isActiveRecord(raw)) {
      return { inactiveSite: true };
    }
    return null;
  }

  private activeVendorValidator(control: AbstractControl): ValidationErrors | null {
    const id = control.value;
    if (id == null || id === '') {
      return null;
    }
    const all = Array.isArray(this.masterData?.vendor) ? this.masterData.vendor : [];
    const raw = all.find((x: any) => x?.vendorId == id || x?.id == id);
    if (!raw) {
      return { unknownVendor: true };
    }
    if (!isActiveRecord(raw)) {
      return { inactiveVendor: true };
    }
    return null;
  }

  // loadData(): void {
  //   this.auth.queryService('spareList', {}).then((data: any) => {
  //     if (data && (data.code === '0000' || data.code === 0) && data.data) {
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
  const payload = {
    page: this.currentPage - 1, // Spring uses 0-based index
    size: this.pageSize,
    search: this.searchText || ''
  };

  this.auth.createService('spare/page', payload).then((data: any) => {
    if (data) {
      this.rowData = data.content || [];
      this.filteredData = this.rowData;
      this.totalItems = data.totalElements || 0;
    } else {
      this.rowData = [];
      this.filteredData = [];
      this.totalItems = 0;
    }
  }).catch(() => {
    this.rowData = [];
    this.filteredData = [];
    this.totalItems = 0;
  });
}
  openNew(): void {
    this.formSubmitAttempted = false;
    this.editMode = false;
    this.selectedRow = null;
    this.spareForm.reset({
      spareId: null,
      partName: '',
      partNumber: '',
      partPrice: '',
      partQuantity: '',
      site: null,
      vendor: null,
      description: ''
    });
    this.showModal = true;
    this.toggleModalBody(true);
  }

  openEdit(row: any): void {
    this.formSubmitAttempted = false;
    this.editMode = true;
    this.selectedRow = row;
    this.spareForm.patchValue({
      spareId: row.spareId,
      partName: row.partName,
      partNumber: row.partNumber,
      partPrice: row.partPrice,
      partQuantity: row.partQuantity,
      site: row.site,
      vendor: row.vendor,
      description: row.description
    });
    this.showModal = true;
    this.toggleModalBody(true);
  }

  openView(row: any, content: any): void {
    if (!row) return;
    this.viewRow = row;
    this.modal.open(content, { size: 'lg', backdrop: 'static' });
  }

  closeModal(): void {
    this.formSubmitAttempted = false;
    this.showModal = false;
    this.editMode = false;
    this.selectedRow = null;
    this.toggleModalBody(false);
  }

  toggleModalBody(show: boolean): void {
    const el = document.getElementById('spareModal');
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
    this.formSubmitAttempted = true;
    if (this.spareForm.invalid) {
      this.spareForm.markAllAsTouched();
      return;
    }
    const payload = { ...this.spareForm.value };
    payload.partName = (payload.partName ?? '').toString().trim();
    payload.partNumber = (payload.partNumber ?? '').toString().trim();
    payload.partPrice = (payload.partPrice ?? '').toString().trim();
    payload.partQuantity = (payload.partQuantity ?? '').toString().trim();
    payload.description = (payload.description ?? '').toString().trim();
    if (this.editMode && this.selectedRow?.spareId != null) {
      payload.spareId = this.selectedRow.spareId;
      this.auth.updateService('spare', payload).then((data: any) => {
        if (data && data.code === '0000') {
          this.notify.notify('success', 'Spare updated');
          this.closeModal();
          this.loadData();
        } else {
          this.notify.notify('error', data?.message || 'Update failed');
        }
      }).catch(() => this.notify.notify('error', 'Error updating spare'));
    } else {
      delete payload.spareId;
      this.auth.createService('spare', payload).then((data: any) => {
        if (data && data.code === '0000') {
          this.notify.notify('success', 'Spare created');
          this.closeModal();
          this.loadData();
        } else {
          this.notify.notify('error', data?.message || 'Create failed');
        }
      }).catch(() => this.notify.notify('error', 'Error creating spare'));
    }
  }

  openDelete(row: any, content: any): void {
    if (!row || row.spareId == null) return;
    this.rowToDelete = row;
    this.modal.open(content, { ariaLabelledBy: 'modal-basic-title', size: 'sm', backdrop: 'static' });
  }

  deleteRow(): void {
    if (!this.rowToDelete || this.rowToDelete.spareId == null) return;
    this.deleting = true;
    this.auth.deleteService('spare', this.rowToDelete.spareId).then((res: any) => {
      this.deleting = false;
      if (res && (res.code === '0000' || res.code === undefined)) {
        this.notify.notify('success', res?.message || 'Spare deleted');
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
      this.notify.notify('error', 'Error deleting spare');
    });
  }

  trackBySpare(_: number, row: any): any {
    return row?.spareId ?? row;
  }

  getSiteName(siteId: any): string {
    if (siteId == null || siteId === '') return '-';
    const list = this.masterData?.site;
    if (!Array.isArray(list)) return String(siteId);
    const s = list.find((x: any) => x?.siteId == siteId || x?.id == siteId);
    return s?.siteName ?? s?.description ?? String(siteId);
  }

  getVendorName(vendorId: any): string {
    if (vendorId == null || vendorId === '') return '-';
    const list = this.masterData?.vendor;
    if (!Array.isArray(list)) return String(vendorId);
    const v = list.find((x: any) => x?.vendorId == vendorId || x?.id == vendorId);
    return v?.description ?? v?.name ?? String(vendorId);
  }

applyFilters(): void {
  this.onSearch();
}

onSearch(): void {
  this.currentPage = 1;
  this.loadData();
}

get paginatedRows(): any[] {
  return this.filteredData;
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

exportSpares(): void {
  const rows = Array.isArray(this.rowData) ? this.rowData : [];
  if (!rows.length) {
    this.notify.notify('warning', 'No spare parts to export');
    return;
  }

  const headers = ['Id', 'Part Name', 'Part Number', 'Part Price', 'Part Quantity', 'Site', 'Vendor', 'Description'];
  const csvRows = rows.map((row: any) => ([
    row?.spareId ?? '',
    row?.partName ?? '',
    row?.partNumber ?? '',
    row?.partPrice ?? '',
    row?.partQuantity ?? '',
    this.getSiteName(row?.site),
    this.getVendorName(row?.vendor),
    row?.description ?? ''
  ]));

  const csv = [headers, ...csvRows]
    .map(cols => cols.map(v => `"${String(v ?? '').replace(/"/g, '""')}"`).join(','))
    .join('\n');

  const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement('a');
  anchor.href = url;
  anchor.download = `spares-${new Date().toISOString().slice(0, 10)}.csv`;
  anchor.click();
  URL.revokeObjectURL(url);
}

refreshPage(): void {
  this.loadData();
}

  /** Prefer server-provided text for toasts (Result bodies, Spring errors, plain strings). */
  private backendToastText(body: any): string | null {
    if (body == null) return null;
    if (typeof body === 'string') {
      const t = body.trim();
      return t ? t : null;
    }
    if (typeof body !== 'object') return null;
    const direct =
      body.message ?? body.errorMessage ?? body.msg ?? body.detail ?? body.description;
    if (typeof direct === 'string' && direct.trim()) return direct.trim();
    if (typeof body.error === 'string' && body.error.trim()) return body.error.trim();
    if (body.error && typeof body.error === 'object') {
      const nested = body.error.message ?? body.error.error;
      if (typeof nested === 'string' && nested.trim()) return nested.trim();
    }
    const d = body.data;
    if (d && typeof d === 'object') {
      const inner = d.message ?? d.errorMessage;
      if (typeof inner === 'string' && inner.trim()) return inner.trim();
    }
    const errs = body.errors;
    if (Array.isArray(errs) && errs.length) {
      const first = errs[0];
      if (typeof first === 'string' && first.trim()) return first.trim();
      const fm = first?.defaultMessage ?? first?.message;
      if (typeof fm === 'string' && fm.trim()) return fm.trim();
    }
    return null;
  }

  private httpErrorToastText(err: any, fallback: string): string {
    if (err instanceof HttpErrorResponse || err?.error !== undefined) {
      const raw = err.error;
      if (typeof raw === 'string') {
        try {
          const parsed = JSON.parse(raw);
          return this.backendToastText(parsed) ?? (raw.trim() || fallback);
        } catch {
          const t = raw.trim();
          return t || fallback;
        }
      }
      return this.backendToastText(raw) ?? fallback;
    }
    const m = typeof err?.message === 'string' ? err.message.trim() : '';
    return m || fallback;
  }

  async uploadFile(event: Event): Promise<void> {
    const input = event?.target as HTMLInputElement;
    const file = input?.files?.[0];
    if (!file) return;
    if (!['application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'].includes(file.type)) {
      this.notify.notify('error', 'Upload only .xlsx files.');
      input.value = '';
      return;
    }
    const formData = new FormData();
    formData.append('file', file);
    this.auth.openSpinner();
    const okDefault = 'File uploaded successfully.';
    const errDefault = 'Failed to upload file.';
    try {
      const res: any = await this.auth.uploadAsset('spare/fileReader/0', formData);
      const serverText = this.backendToastText(res) ?? (typeof res === 'string' ? res.trim() : null);
      const okCode = res?.code === '0000' || res?.code === 0;
      const listOk = Array.isArray(res);
      const textOk = typeof res === 'string';
      const flagOk = res?.success === true || res?.status === true || res?.status === 'SUCCESS';
      if (okCode || listOk || textOk || flagOk) {
        this.notify.notify('success', serverText ?? okDefault);
        this.currentPage = 1;
        this.loadData();
      } else {
        this.notify.notify('error', serverText ?? errDefault);
      }
    } catch (e) {
      this.notify.notify('error', this.httpErrorToastText(e, errDefault));
    } finally {
      this.auth.closeSpinner();
      if (input) input.value = '';
    }
  }
  partSync(): void {
    this.auth.openSpinner();
    this.auth.queryService('spare/sync', {}).then((res: any) => {
      const serverText = this.backendToastText(res.message);
    if (res?.code === '0000') {
        this.notify.notify('success', res.message);
        this.currentPage = 1;
        this.loadData();
      } else {
        this.notify.notify('error', res.message);
      } }).catch((e) => {
        this.notify.notify('error', this.httpErrorToastText(e,  'Failed to sync parts.'));
      }).finally(() => {
        this.auth.closeSpinner();
      } );
  }
}
