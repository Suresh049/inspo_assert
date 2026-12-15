import { Component, ElementRef, OnInit, ViewChild } from '@angular/core';
import { FormBuilder, FormControl, FormGroup, Validators } from '@angular/forms';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { AuthService } from '../../../app/services/auth.service';
import { NotifierService } from 'angular-notifier';

@Component({
  selector: 'app-vendorservice',
  templateUrl: './vendorservice.component.html',
  styleUrls: ['./vendorservice.component.scss']
})
export class VendorserviceComponent implements OnInit {
  @ViewChild('descriptionTextarea') private descriptionTextarea?: ElementRef<HTMLTextAreaElement>;

  rowData: any[] = [];
  assets: any[] = [];
  serviceTypes: any[] = [];
  vendors: any[] = [];
  vendorServiceForm!: FormGroup;

  statusOptions = [
    { value: 'Active', label: 'Active' },
    { value: 'Inactive', label: 'Inactive' }
  ];
  showModal = false;
  editMode = false;
  selectedRow: any = null;
  /** Read-only row shown in View popup (same idea as attribute-definitions openView). */
  viewRow: any = null;

filteredData: any[] = [];
searchText = '';
currentPage = 1;
pageSize = 10;
totalItems = 0;
  /** True while a row status toggle (DELETE vendorService/{id}) is in flight. */
  statusToggling = false;

  constructor(
    private formBuilder: FormBuilder,
    private auth: AuthService,
    private notify: NotifierService,
    private modal: NgbModal
  ) {}

  ngOnInit(): void {
    this.buildForm();
    this.loadAssets();
    this.loadServiceTypes();
    this.loadVendors();
    this.loadData();
  }

  buildForm(): void {
    this.vendorServiceForm = this.formBuilder.group({
      serviceId: [null],
      assetId: [null, Validators.required],
      serviceTypeId: [null, Validators.required],
      serviceDate: [null],
      status: ['Active', Validators.required],
      vendor: [null, Validators.required],
      cost: [null],
      description: [null, Validators.maxLength(500)]
    });
  }

  readonly descriptionMaxLength = 500;

  get descriptionCharCount(): number {
    const v = this.vendorServiceForm?.get('description')?.value;
    if (v == null || v === '') return 0;
    return String(v).length;
  }

  /** Auto-grow description textarea; keeps at least two lines (see `.vendorservice-description-input`). */
  onDescriptionInput(): void {
    this.resizeDescriptionTextarea();
  }

  private resizeDescriptionTextarea(): void {
    const el = this.descriptionTextarea?.nativeElement;
    if (!el) return;
    el.style.height = 'auto';
    el.style.height = `${el.scrollHeight}px`;
  }

  private scheduleDescriptionTextareaHeight(): void {
    setTimeout(() => this.resizeDescriptionTextarea(), 0);
  }

  loadAssets(): void {
    this.auth.queryService('assets', {}).then((data: any) => {
      this.assets = Array.isArray(data) ? data : (data?.data || []);
    }).catch(() => {
      this.assets = [];
    });
  }

  loadServiceTypes(): void {
    this.auth.queryService('serviceTypes', {}).then((data: any) => {
      if (data && (data.code === '0000' || data.code === 0) && data.data) {
        this.serviceTypes = Array.isArray(data.data) ? data.data : [];
      } else if (Array.isArray(data)) {
        this.serviceTypes = data;
      } else {
        this.serviceTypes = [];
      }
    }).catch(() => {
      this.serviceTypes = [];
    });
  }

  loadVendors(): void {
    this.auth.queryService('listValues', {}).then((data: any) => {
      this.vendors = Array.isArray(data?.vendor) ? data.vendor : [];
    }).catch(() => {
      this.vendors = [];
    });
  }

  // loadData(): void {
  //   this.auth.queryService('vendorServices', {}).then((data: any) => {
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
  //     this.applyFilters();
  //   });
  // }
loadData(): void {
  const payload = {
    page: this.currentPage - 1, // Spring is 0-based
    size: this.pageSize,
    search: this.searchText || ''
  };

  this.auth.createService('vendor-services/page', payload).then((data: any) => {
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
    this.vendorServiceForm.reset({
      serviceId: null,
      assetId: null,
      serviceTypeId: null,
      serviceDate: null,
      status: 'Active',
      vendor: null,
      cost: null,
      description: null
    });
    this.showModal = true;
    this.toggleModalBody(true);
    this.scheduleDescriptionTextareaHeight();
  }

  openView(row: any, content: any): void {
    if (!row) return;
    this.viewRow = row;
    this.modal.open(content, { size: 'lg', backdrop: 'static' });
  }

  openEdit(row: any): void {
    this.editMode = true;
    this.selectedRow = row;
    const typeId = row.serviceTypeId ?? row.serviceName;
    this.vendorServiceForm.patchValue({
      serviceId: row.serviceId,
      assetId: row.assetId,
      serviceTypeId: typeId,
      serviceDate: this.toDateInputValue(row.serviceExpiry ?? row.serviceDate),
      status: this.normalizeVendorServiceStatus(row.status),
      vendor: row.vendor,
      cost: row.cost,
      description: row.description
    });
    this.showModal = true;
    this.toggleModalBody(true);
    this.scheduleDescriptionTextareaHeight();
  }

  closeModal(): void {
    this.showModal = false;
    this.editMode = false;
    this.selectedRow = null;
    this.toggleModalBody(false);
  }

  toggleModalBody(show: boolean): void {
    const el = document.getElementById('vendorserviceModal');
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
    if (this.vendorServiceForm.invalid) {
      Object.keys(this.vendorServiceForm.controls).forEach(key => {
        const c = this.vendorServiceForm.get(key);
        if (c instanceof FormControl) c.markAsTouched();
      });
      return;
    }
    const raw = { ...this.vendorServiceForm.value };
    const payload: Record<string, unknown> = {
      assetId: raw.assetId,
      serviceTypeId: raw.serviceTypeId,
      serviceExpiry: raw.serviceDate || null,
      status: raw.status,
      vendor: raw.vendor,
      cost: raw.cost,
      description: raw.description
    };
    if (this.editMode && this.selectedRow?.serviceId != null) {
      payload['serviceId'] = this.selectedRow.serviceId;
      this.auth.updateService('vendorService', payload).then((data: any) => {
        if (this.isVendorServiceApiSuccess(data)) {
          this.notify.notify('success', 'Service updated');
          this.closeModal();
          this.loadData();
        } else {
          this.notify.notify('error', this.getVendorServiceErrorMessage(data, 'Update failed'));
        }
      }).catch(() => this.notify.notify('error', 'Error updating service'));
    } else {
      delete payload['serviceId'];
      this.auth.createService('vendorService', payload).then((data: any) => {
        if (this.isVendorServiceApiSuccess(data)) {
          this.notify.notify('success', 'Service created');
          this.closeModal();
          this.loadData();
        } else {
          this.notify.notify('error', this.getVendorServiceErrorMessage(data, 'Create failed'));
        }
      }).catch(() => this.notify.notify('error', 'Error creating service'));
    }
  }

  isVendorServiceRowActive(row: any): boolean {
    const s = String(row?.status ?? 'Active').trim().toLowerCase();
    return s !== 'inactive';
  }

  isVendorServiceStatusToggleDisabled(row: any): boolean {
    return this.statusToggling || row?.serviceId == null || row?.serviceId === '';
  }

  /**
   * DELETE vendorService/{serviceId} toggles Active ↔ Inactive on the server.
   * Success only when the API returns code `0000`. Updates this row from `data.data.status` when present;
   * otherwise keeps the optimistic status already applied for the request.
   * Does not call loadData() or any list GET after DELETE (prefetch GET is skipped via skipAuditPrefetch).
   */
  onVendorServiceListStatusToggle(event: Event, row: any): void {
    const input = event.target as HTMLInputElement;
    const wantActive = input.checked;
    const serviceId = row?.serviceId;
    if (serviceId == null || serviceId === '') {
      input.checked = this.isVendorServiceRowActive(row);
      this.notify.notify('error', 'Missing service id');
      return;
    }
    const prevStatus = row?.status ?? 'Active';
    row.status = wantActive ? 'Active' : 'Inactive';
    this.statusToggling = true;
    this.auth
      .deleteService('vendorService', serviceId, undefined, { skipAuditPrefetch: true })
      .then((data: any) => {
        this.statusToggling = false;
        if (!this.isVendorServiceToggleSuccessCode(data)) {
          row.status = prevStatus;
          input.checked = this.isVendorServiceRowActive(row);
          this.notify.notify('error', this.getVendorServiceErrorMessage(data, 'Unable to update status'));
          return;
        }
        const updated = data?.data;
        if (updated && updated.status != null && String(updated.status).trim() !== '') {
          row.status = this.normalizeVendorServiceStatus(updated.status);
        }
        input.checked = this.isVendorServiceRowActive(row);
        this.notify.notify('success', data?.message || 'Service status updated');
      })
      .catch(() => {
        this.statusToggling = false;
        row.status = prevStatus;
        input.checked = this.isVendorServiceRowActive(row);
        this.notify.notify('error', 'Error updating service status');
      });
  }

  /** Status toggle: only `code === '0000'` is treated as success (per vendor-service DELETE contract). */
  private isVendorServiceToggleSuccessCode(response: any): boolean {
    return response != null && String(response.code) === '0000';
  }

  trackByVendorService(_: number, row: any): any {
    return row?.serviceId ?? row;
  }

  getAssetName(assetId: any): string {
    if (assetId == null || assetId === '') return '—';
    const a = this.assets.find((x: any) => x.assetId == assetId || x.id == assetId);
    return a?.assetName ?? String(assetId);
  }

  getServiceTypeLabel(serviceTypeId: any): string {
    if (serviceTypeId == null || serviceTypeId === '') return '—';
    const s = this.serviceTypes.find(
      (x: any) => x.serviceTypeId == serviceTypeId || x.id == serviceTypeId || x.serviceType === serviceTypeId
    );
    return s?.serviceType ?? s?.serviceTypeName ?? String(serviceTypeId);
  }

  getStatusLabel(status: string | null | undefined): string {
    const o = this.statusOptions.find(x => x.value === status);
    return o ? o.label : (status ? String(status) : '—');
  }

  /** Map API / legacy values to a value accepted by the Status ng-select. */
  private normalizeVendorServiceStatus(raw: any): string {
    const s = String(raw ?? '').trim();
    // if (s === 'Open') return 'Open';
    // if (s === 'Scheduled') return 'Scheduled';
    // if (s === 'In-progress') return 'In-progress';
    // if (s === 'Completed') return 'Completed';
    // Keep compatibility with older values.
    if (s === 'Active') return 'Active';
    if (s === 'Inactive') return 'Inactive';
    const lower = s.toLowerCase();
    // if (lower === 'open') return 'Open';
    // if (lower === 'scheduled') return 'Scheduled';
    // if (lower === 'in-progress' || lower === 'in progress') return 'In-progress';
    // if (lower === 'completed' || lower === 'complete') return 'Completed';
    if (lower === 'active') return 'Active';
    if (lower === 'inactive') return 'Inactive';
    return 'Active';
  }

  getVendorDisplay(row: any): string {
    if (row?.vendor == null || row.vendor === '') return '—';
    const v = this.vendors.find((x: any) => x.vendorId == row.vendor || x.id == row.vendor);
    if (v) return (v.description || v.name || '').trim() || String(row.vendor);
    return String(row.vendor);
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
      (r.description && r.description.toString().toLowerCase().includes(q)) ||
      (this.getAssetName(r.assetId).toLowerCase().includes(q)) ||
      (this.getServiceTypeLabel(r.serviceTypeId ?? r.serviceName).toLowerCase().includes(q)) ||
      (this.getStatusLabel(r.status).toLowerCase().includes(q)) ||
      (this.getVendorDisplay(r).toLowerCase().includes(q))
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

  private isVendorServiceApiSuccess(response: any): boolean {
    if (response == null) return false;
    const code = response?.code;
    if (code !== undefined && code !== null) {
      return code === '0000' || code === 0 || code === '200' || code === 200;
    }
    if (response?.success === true) return true;
    if (response?.error || response?.errors) return false;
    const body = response?.data ?? response;
    return !!(body?.serviceId || body?.id);
  }

  private getVendorServiceErrorMessage(response: any, fallback: string): string {
    if (!response) return fallback;
    return response?.message || response?.error || response?.details || fallback;
  }
}

