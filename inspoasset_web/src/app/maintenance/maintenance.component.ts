import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormControl, FormGroup, Validators } from '@angular/forms';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { AuthService } from '../services/auth.service';
import { NotifierService } from 'angular-notifier';
import { ProjectExcelService } from '../services/projectexcel.service';

@Component({
  selector: 'app-maintenance',
  templateUrl: './maintenance.component.html',
  styleUrls: ['./maintenance.component.scss']
})
export class MaintenanceComponent implements OnInit {
  rowData: any[] = [];
  assets: any[] = [];
  currentPage = 1;
  pageSize = 10;
  totalItems = 0;
  maintenanceForm!: FormGroup;
  showModal = false;
  editMode = false;
  selectedRow: any = null;
  rowToDelete: any = null;
  /** Row shown in View popup (read-only). */
  viewRow: any = null;

  statusOptions = [
    { value: 'Open', label: 'Open' },
    { value: 'Scheduled', label: 'Scheduled' },
    { value: 'In-progress', label: 'In-progress' },
    { value: 'Completed', label: 'Completed' }
  ];
  activeOptions = [
    { value: 'Yes', label: 'Yes' },
    { value: 'No', label: 'No' }
  ];

  frequencyOptions = [
    { value: 'Daily', label: 'Daily' },
    { value: 'Weekly', label: 'Weekly' },
    { value: 'Monthly', label: 'Monthly' }
  ];

  constructor(
    private formBuilder: FormBuilder,
    private auth: AuthService,
    private notify: NotifierService,
    private excel: ProjectExcelService,
    private modal: NgbModal
  ) {}

  ngOnInit(): void {
    this.buildForm();
    this.loadAssets();
    this.loadData();
  }

  buildForm(): void {
    this.maintenanceForm = this.formBuilder.group({
      serviceId: [null],
      assetId: [null, Validators.required],
      frequency: [null, Validators.required],
      startDate: [null, Validators.required],
      status: ['Open', Validators.required],
      active: [null]
    });
  }

  loadAssets(): void {
    this.auth.queryService('assets', {}).then((data: any) => {
      this.assets = Array.isArray(data) ? data : (data?.data || []);
    }).catch(() => { this.assets = []; });
  }

  loadData(): void {
    this.auth.queryService('assetService', {}).then((data: any) => {
      if (data && (data.code === '0000' || data.code === 0) && data.data) {
        this.rowData = Array.isArray(data.data) ? data.data : [];
      } else if (Array.isArray(data)) {
        this.rowData = data;
      } else {
        this.rowData = [];
      }
      this.totalItems = this.rowData.length;
      if (this.currentPage > this.totalPages) this.currentPage = this.totalPages;
    }).catch(() => {
      this.rowData = [];
      this.totalItems = 0;
      this.currentPage = 1;
    });
  }

  refreshPage(): void {
    this.currentPage = 1;
    this.loadAssets();
    this.loadData();
  }

  downloadExcel(): void {
    const headers = [
      'serviceId',
      'assetId',
      'assetName',
      'frequency',
      'startDate',
      'status',
      'nextDueDate',
      'active'
    ];
    const exportRows = this.rowData.map((row: any) => ({
      serviceId: row.serviceId ?? '',
      assetId: row.assetId ?? '',
      assetName: this.getAssetName(row.assetId),
      frequency: this.getFrequencyLabel(row.serviceTypeId ?? row.frequency),
      startDate: row.startDate ?? row.serviceDate ?? '',
      status: row.status ?? '',
      nextDueDate: row.nextDueDate ?? '',
      active: this.getActiveLabel(row.active ?? row.isActive)
    }));
    this.excel.downloadAsExcel('maintenance', 'Maintenance records', headers, exportRows);
  }

  openNew(): void {
    this.editMode = false;
    this.selectedRow = null;
    this.maintenanceForm.reset({
      serviceId: null,
      assetId: null,
      frequency: null,
      startDate: this.toDateInputValue(new Date()),
      status: 'Open',
      active: null
    });
    this.showModal = true;
    this.toggleModalBody(true);
  }

  openView(row: any, content: any): void {
    if (!row) return;
    this.viewRow = row;
    this.modal.open(content, { size: 'lg', backdrop: 'static' });
  }

  openEdit(row: any): void {
    this.editMode = true;
    this.selectedRow = row;
    this.maintenanceForm.patchValue({
      serviceId: row.serviceId,
      assetId: row.assetId,
      frequency: this.normalizeFrequency(row.frequency ?? row.serviceTypeId),
      startDate: this.toDateInputValue(row.startDate ?? row.serviceDate),
      status: this.normalizeStatus(row.status),
      active: this.normalizeActive(row.active ?? row.isActive)
    });
    this.showModal = true;
    this.toggleModalBody(true);
  }

  closeModal(): void {
    this.showModal = false;
    this.editMode = false;
    this.selectedRow = null;
    this.toggleModalBody(false);
  }

  toggleModalBody(show: boolean): void {
    const el = document.getElementById('maintenanceModal');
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
    if (this.maintenanceForm.invalid) {
      Object.keys(this.maintenanceForm.controls).forEach(key => {
        const c = this.maintenanceForm.get(key);
        if (c instanceof FormControl) c.markAsTouched();
      });
      return;
    }
    const raw = { ...this.maintenanceForm.getRawValue() };
    const basePayload = {
      assetId: raw.assetId,
      serviceTypeId: raw.frequency,
      serviceDate: raw.startDate,
      status: raw.status,
      active: this.toActiveValue(raw.active)
    };
    if (this.editMode && this.selectedRow?.serviceId != null) {
      const updatePayload = { ...basePayload, serviceId: this.selectedRow.serviceId };
      this.auth.updateService('assetService', updatePayload).then((data: any) => {
        if (this.isApiSuccess(data, 'update')) {
          this.upsertMaintenanceRow(data, updatePayload);
          this.closeModal();
          setTimeout(() => this.notify.notify('success', 'Service record updated'), 0);
        } else {
          this.notify.notify('error', this.getApiErrorMessage(data, 'Update failed'));
        }
      }).catch(() => this.notify.notify('error', 'Error updating record'));
    } else {
      this.auth.createService('assetService', basePayload).then((data: any) => {
        if (this.isApiSuccess(data, 'create')) {
          this.upsertMaintenanceRow(data, basePayload, true);
          this.closeModal();
          setTimeout(() => this.notify.notify('success', 'Service record created'), 0);
        } else {
          this.notify.notify('error', this.getApiErrorMessage(data, 'Create failed'));
        }
      }).catch(() => this.notify.notify('error', 'Error creating record'));
    }
  }

  openDelete(row: any, content: any): void {
    if (!row || row.serviceId == null) return;
    this.rowToDelete = row;
    this.modal.open(content, { ariaLabelledBy: 'modal-basic-title', size: 'sm', backdrop: 'static' });
  }

  deleteRow(): void {
    if (!this.rowToDelete || this.rowToDelete.serviceId == null) return;
    const serviceId = this.rowToDelete.serviceId;
    this.auth.deleteService('assetService', serviceId).then((data: any) => {
      if (this.isApiSuccess(data, 'delete')) {
        this.removeMaintenanceRow(serviceId);
        this.notify.notify('success', data?.message || 'Service record deleted');
        this.rowToDelete = null;
        this.modal.dismissAll();
      } else {
        this.notify.notify('error', this.getApiErrorMessage(data, 'Delete failed'));
      }
    }).catch(() => this.notify.notify('error', 'Error deleting record'));
  }

  trackByMaintenance(_: number, row: any): any {
    return row?.serviceId ?? row;
  }

  get paginatedRows(): any[] {
    const start = (this.currentPage - 1) * this.pageSize;
    return this.rowData.slice(start, start + this.pageSize);
  }

  get totalPages(): number {
    return Math.ceil(this.totalItems / this.pageSize) || 1;
  }

  get paginationRangeText(): string {
    const start = this.totalItems === 0 ? 0 : (this.currentPage - 1) * this.pageSize + 1;
    const end = Math.min(this.currentPage * this.pageSize, this.totalItems);
    return `Showing ${start}-${end} of ${this.totalItems}`;
  }

  changePage(page: number): void {
    if (page < 1 || page > this.totalPages) return;
    this.currentPage = page;
  }

  getAssetName(assetId: any): string {
    if (assetId == null) return '-';
    const a = this.assets.find((x: any) => x.assetId == assetId || x.id == assetId);
    return a?.assetName ?? String(assetId);
  }

  getFrequencyLabel(raw: any): string {
    if (raw == null || raw === '') return '-';
    const normalized = this.normalizeFrequency(raw);
    if (normalized) return normalized;
    return String(raw);
  }

  /** Map API / free-text values to a frequency option accepted by the dropdown. */
  private normalizeFrequency(raw: any): string | null {
    if (raw == null || raw === '') return null;
    const s = String(raw).trim();
    if (this.frequencyOptions.some((o) => o.value === s)) return s;
    const lower = s.toLowerCase();
    if (lower === 'daily') return 'Daily';
    if (lower === 'weekly') return 'Weekly';
    if (lower === 'monthly') return 'Monthly';
    return null;
  }

  getStatusLabel(status: string): string {
    const o = this.statusOptions.find(x => x.value === status);
    return o ? o.label : (status || '-');
  }

  getActiveLabel(active: any): string {
    if (active === true || active === 'Yes') return 'Yes';
    if (active === false || active === 'No') return 'No';
    return '—';
  }

  toDateInputValue(val: any): string {
    if (!val) return '';
    const d = new Date(val);
    if (isNaN(d.getTime())) return '';
    return d.toISOString().slice(0, 10);
  }

  private normalizeStatus(raw: any): string {
    const s = String(raw ?? '').trim();
    if (this.statusOptions.some((o) => o.value === s)) return s;
    const lower = s.toLowerCase();
    if (lower === 'in progress') return 'In-progress';
    if (lower === 'open') return 'Open';
    if (lower === 'scheduled') return 'Scheduled';
    if (lower === 'completed') return 'Completed';
    return 'Open';
  }

  private normalizeActive(raw: any): 'Yes' | 'No' | null {
    if (raw === true) return 'Yes';
    if (raw === false) return 'No';
    const s = String(raw ?? '').trim().toLowerCase();
    if (s === 'yes' || s === 'y' || s === 'true' || s === '1' || s === 'active') return 'Yes';
    if (s === 'no' || s === 'n' || s === 'false' || s === '0' || s === 'inactive') return 'No';
    return null;
  }

  private toActiveValue(value: any): boolean | null {
    if (value === 'Yes' || value === true) return true;
    if (value === 'No' || value === false) return false;
    return null;
  }

  private isApiSuccess(response: any, operation: 'create' | 'update' | 'delete'): boolean {
    if (response == null) return operation === 'delete';

    const code = response?.code;
    if (code !== undefined && code !== null) {
      return code === '0000' || code === 0 || code === '200' || code === 200;
    }

    if (response?.success === true || response?.status === true) return true;
    if (typeof response?.status === 'string') {
      const status = response.status.toLowerCase();
      if (status === 'success' || status === 'ok' || status === 'deleted') return true;
    }

    if (response?.error || response?.errors) return false;

    // Some endpoints return the entity directly (without wrapper code/message)
    if (operation === 'create' || operation === 'update') {
      return !!(response?.serviceId || response?.id || response?.assetId || response?.data?.serviceId);
    }

    // Delete endpoints can return plain text, empty body, or minimal objects.
    return true;
  }

  private getApiErrorMessage(response: any, fallback: string): string {
    if (!response) return fallback;
    return response?.message || response?.error || response?.details || fallback;
  }

  private upsertMaintenanceRow(responseData: any, fallbackPayload: any, prepend: boolean = false): void {
    const incoming = responseData?.data ?? responseData;
    const row = (incoming && typeof incoming === 'object') ? incoming : {};
    const merged = { ...fallbackPayload, ...row };
    const serviceId = merged?.serviceId;

    if (!serviceId) {
      if (prepend) this.rowData = [merged, ...this.rowData];
      this.totalItems = this.rowData.length;
      if (this.currentPage > this.totalPages) this.currentPage = this.totalPages;
      return;
    }

    const idx = this.rowData.findIndex((x: any) => x?.serviceId === serviceId);
    if (idx > -1) {
      const updated = [...this.rowData];
      updated[idx] = { ...updated[idx], ...merged };
      this.rowData = updated;
    } else if (prepend) {
      this.rowData = [merged, ...this.rowData];
    } else {
      this.rowData = [...this.rowData, merged];
    }

    this.totalItems = this.rowData.length;
    if (this.currentPage > this.totalPages) this.currentPage = this.totalPages;
  }

  private removeMaintenanceRow(serviceId: any): void {
    if (!serviceId) return;
    this.rowData = this.rowData.filter((x: any) => x?.serviceId !== serviceId);
    this.totalItems = this.rowData.length;
    if (this.currentPage > this.totalPages) this.currentPage = this.totalPages;
  }
}
