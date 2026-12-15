import { HttpErrorResponse } from '@angular/common/http';
import { DatePipe } from '@angular/common';
import { Component, OnDestroy, OnInit ,ChangeDetectorRef,  ElementRef,
         TemplateRef, ViewChild} from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { formValidAndTouched as formValidAndTouchedUtil } from '../../utils/form.utils';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { NotifierService } from 'angular-notifier';
import { AuthService } from '../../services/auth.service';
import { LangService } from '../../lang.service';
import { ProjectExcelService } from '../../services/projectexcel.service';
import { MasterScreen } from '../../data/MasterScreen';
import { CurdlayoutComponent } from '../../master/curdlayout/curdlayout.component';
import * as XLSX from 'xlsx';
export interface InvalidAssetRow {
  assetName     : string;
  serialNumber  : string;
  category      : string;
  assetState    : string;
  site          : string;
  cost          : string;
  department    : string;
  fundingSource : string;
  building      : string;
  purchasedOn   : string;
  errorReason   : string;
}
@Component({
  selector: 'app-asset-list',
  templateUrl: './asset-list.component.html',
  styleUrls: ['./asset-list.component.scss']
})
export class AssetListComponent implements OnInit, OnDestroy {


  // ── Data ────────────────────────────────────────────────────────────────────
  masterData: any = {
    vendor: [], category: [], manufacturer: [], building: [], room: [],
    model: [], assignedTo: [], fundingSource: [], site: [], state: [], department: []
  };

  assetForm!: FormGroup;
  uploadForm!: FormGroup;
  ImageURL = '/assets/images/avatar/avatar-1.png';
  uploadedAssetImageUrl: string | null = null;
  uploadingImage = false;
  private imageObjectUrl: string | null = null;

  readonly placeholderImages = [
    '../../../assets/images/assets_images/a1.png',
    '../../../assets/images/assets_images/a2.png',
    '../../../assets/images/assets_images/a3.png',
    '../../../assets/images/assets_images/a4.png',
    '../../../assets/images/assets_images/a5.png',
    '../../../assets/images/assets_images/a6.png',
    '../../../assets/images/assets_images/a7.png',
    '../../../assets/images/assets_images/a8.png',
    '../../../assets/images/assets_images/a9.png',
    '../../../assets/images/assets_images/a11.png',
    '../../../assets/images/assets_images/a12.png'
  ];

  loading = false;
  deleting = false;
  rowToDelete: any = null;
  modalTitle = 'Add Asset';
  isEditMode = false;
  editingRow: any = null;
  langRoute = 'en';
  activeModalRef: any = null;
  imageMap: Record<string, string> = {};
  private rowImageBlobUrls: Record<string, string> = {};
  private imageLoadSequence = 0;
  /** Match asset detail / inspection image size limit. */
  readonly maxAssetImageBytes = 20 * 1024 * 1024;

  // ── Server-side pagination & filter state ───────────────────────────────────
  paginatedRows: any[] = [];   // holds exactly the current page from the server
  searchText    = '';
  filterCategory: any = null;
  filterState: any   = null;
  currentPage   = 1;
  pageSize      = 10;
  totalItems    = 0;

  // Header stat counters returned by the server (or derived from the current page)
  totalCount  = 0;
  activeCount = 0;
  totalValue  = 0;

  // ── Invalid rows modal state ──
@ViewChild('invalidRowsModal') invalidRowsModalRef!: TemplateRef<any>;
@ViewChild('fileInput')        fileInputRef!: ElementRef<HTMLInputElement>;
invalidRowsData : InvalidAssetRow[] = [];

  private _searchDebounce: any;
  // ───────────────────────────────────────────────────────────────────────────

  constructor(
    private fb: FormBuilder,
    private notifier: NotifierService,
    private lang: LangService,
    private route: ActivatedRoute,
    private router: Router,
    private auth: AuthService,
    private datePipe: DatePipe,
    private modal: NgbModal,
    private excel: ProjectExcelService
  ) {
    this.route.params.subscribe((params: any) => {
      const l = params['language'];
      if (l) this.langRoute = l;
      if (l) this.lang.changeLang(l);
    });
  }

  ngOnInit(): void {
    this.buildForm();
    this.buildUploadForm();
    this.loadMasterData();
    this.loadAssets();
  }

  ngOnDestroy(): void {
    this.clearRowImageBlobUrls();
    this.releaseImageObjectUrl();
    clearTimeout(this._searchDebounce);
  }

  // ── Core: server-side paginated load ────────────────────────────────────────

  /**
   * Calls POST /asset/page.
   * Spring uses 0-based page index, so we subtract 1 before sending.
   */
  loadAssets(page: number = this.currentPage): void {
    this.loading = true;
    const payload = {
      page: page - 1,          // Spring Page is 0-based
      size: this.pageSize,
      search: this.searchText?.trim() ?? '',
      categoryId: this.filterCategory ?? null,
      assetStateId: this.filterState ?? null
    };

    this.auth.createService('asset/page', payload)
      .then((data: any) => {
        this.loading = false;
        this.paginatedRows = data.content        ?? [];
        this.totalItems    = data.totalElements  ?? 0;
        this.loadProtectedRowImages();

        // Header stats: prefer dedicated fields if the API returns them,
        // otherwise derive from the full page response.
        this.totalCount  = data.totalCount  ?? data.totalElements ?? 0;
        this.activeCount = data.activeCount ?? this.paginatedRows.filter((r: any) =>
          (r.stateName || r.assetState || '').toLowerCase().includes('active')
        ).length;
        this.totalValue  = data.totalValue  ??
          this.paginatedRows.reduce((s: number, r: any) => s + (Number(r.cost) || 0), 0);
      })
      .catch(() => {
        this.loading = false;
        this.clearRowImageBlobUrls();
        this.notifier.notify('error', 'Failed to load assets.');
      });
  }

  // ── Search & filter ─────────────────────────────────────────────────────────

  /** Fired when the user types in the search box (debounced 300 ms). */
  onSearch(): void {
    this.currentPage = 1;
    clearTimeout(this._searchDebounce);
    this._searchDebounce = setTimeout(() => {
      this.loadAssets(1);
    }, 300);
  }

  /** Called when the user clicks Previous / Next. */
  onPageChange(newPage: number): void {
    this.currentPage = newPage;
    this.loadAssets(newPage);
  }

  // ── Pagination helpers ───────────────────────────────────────────────────────

  get totalPages(): number {
    return Math.ceil(this.totalItems / this.pageSize) || 1;
  }

  get paginationRangeText(): string {
    const start = this.totalItems === 0 ? 0 : (this.currentPage - 1) * this.pageSize + 1;
    const end   = Math.min(this.currentPage * this.pageSize, this.totalItems);
    return `Showing ${start}–${end} of ${this.totalItems}`;
  }

  // ── Master data ──────────────────────────────────────────────────────────────

  loadMasterData(): void {
    this.auth.queryService('listValues', {}).then((data: any) => {
      this.masterData = data;
    }).catch(() => {});
  }

  // ── Form ─────────────────────────────────────────────────────────────────────

  buildForm(): void {
    this.assetForm = this.fb.group({
      assetId:            [null],
      assetName:          ['', [Validators.required]],
      assetImage:         [null],
      lastScannedDate:    [null],
      description:        [''],
      assetState:         ['', [Validators.required]],
      manufacturer:       [''],
      model:              [''],
      serialNumber:       ['', [Validators.required]],
      purchasedOn:        ['', [Validators.required]],
      category:           ['', [Validators.required]],
      site:               ['', [Validators.required]],
      cost:               ['', [Validators.required]],
      vendor:             [''],
      assignedTo:         [''],
      fundingSource:      ['', [Validators.required]],
      department:         ['', [Validators.required]],
      building:           ['', [Validators.required]],
      room:               [''],
      depreciation:       [false],
      assetLife:          [''],
      depreciationMethod: [''],
      salvageValue:       [null],
      dateAcquired:       [''],
      depreciateRate:     ['']
    });
  }

  buildUploadForm(): void {
    this.uploadForm = this.fb.group({ file: [''] });
  }

  // ── Modal helpers ────────────────────────────────────────────────────────────

  openAddModal(content: any): void {
    this.isEditMode  = false;
    this.editingRow  = null;
    this.modalTitle  = 'Add Asset';
    this.assetForm.reset();
    this.assetForm.get('assetId')?.enable();
    this.assetForm.get('depreciation')?.patchValue(false);
    this.ImageURL = '/assets/images/avatar/avatar-1.png';
    this.uploadedAssetImageUrl = null;
    this.releaseImageObjectUrl();
    this.activeModalRef = this.modal.open(content, { size: 'lg', backdrop: 'static', keyboard: false });
  }

  openEditModal(content: any, row: any): void {
    this.isEditMode  = true;
    this.editingRow  = { ...row };
    this.modalTitle  = 'Edit Asset';
    this.assetForm.patchValue(row);
    this.assetForm.get('assetId')?.disable();
    this.uploadedAssetImageUrl = row.assetImage || null;
    void this.setImagePreview(row.assetImage);
    this.activeModalRef = this.modal.open(content, { size: 'lg', backdrop: 'static', keyboard: false });
  }

  closeModal(modalRef?: any): void {
    (modalRef || this.activeModalRef)?.dismiss();
  }

  // ── Save / Delete ────────────────────────────────────────────────────────────

  save(): void {
    if (!this.assetForm.valid) {
      Object.keys(this.assetForm.controls).forEach(key =>
        this.assetForm.get(key)?.markAsTouched({ onlySelf: true })
      );
      return;
    }
    const value = { ...this.assetForm.getRawValue() };
    this.coerceAssetPayloadForApi(value);

    if (this.isEditMode && this.editingRow) {
      Object.assign(this.editingRow, value);
      this.editingRow.assetImage = this.uploadedAssetImageUrl;
      this.auth.updateService('asset', this.editingRow).then(() => {
        this.notifier.notify('success', 'Asset updated successfully.');
        this.loadAssets(this.currentPage);
        this.closeModal();
      }).catch(() => this.notifier.notify('error', 'Failed to update asset.'));
    } else {
      value.assetImage = this.uploadedAssetImageUrl;
      this.auth.createService('asset', value).then((data: any) => {
        if (data?.code === '0000') {
          this.notifier.notify('success', 'Asset created successfully.');
          this.loadAssets(this.currentPage);
          this.closeModal();
        } else {
          this.notifier.notify('error', data?.message || 'Failed to create asset.');
        }
      }).catch(() => this.notifier.notify('error', 'Failed to create asset.'));
    }
  }

  openDelete(row: any, content: any): void {
    if (!row?.assetId) return;
    this.rowToDelete = row;
    this.modal.open(content, { ariaLabelledBy: 'modal-basic-title', size: 'sm', backdrop: 'static' });
  }

  deleteRow(): void {
    if (!this.rowToDelete?.assetId) return;
    this.deleting = true;
    this.auth.deleteService('asset', this.rowToDelete.assetId).then(() => {
      this.deleting = false;
      this.notifier.notify('success', 'Asset deleted.');
      this.rowToDelete = null;
      this.modal.dismissAll();
      this.loadAssets(this.currentPage);
    }).catch(() => {
      this.deleting = false;
      this.notifier.notify('error', 'Failed to delete asset.');
    });
  }

  // ── Navigation ───────────────────────────────────────────────────────────────

  goToDetail(assetId: string): void {
    this.router.navigate([`/${this.langRoute}/home/asset-detail`, assetId]);
  }

  goToCreate(): void {
    this.router.navigate([`/${this.langRoute}/home/asset-create`]);
  }

  goToEdit(assetId: string): void {
    this.router.navigate([`/${this.langRoute}/home/asset-edit`, assetId]);
  }

  trackByAsset(_index: number, row: any): string {
    return row.assetId ?? _index.toString();
  }

  // ── Style helpers ────────────────────────────────────────────────────────────

  getStatusClass(row: any): string {
    const s = (row?.stateName || row?.assetState || '').toString().toLowerCase();
    if (s.includes('active'))                                               return 'asset-list-badge-active';
    if (s.includes('disposed') || s.includes('sold') || s.includes('retired')) return 'asset-list-badge-inactive';
    if (s.includes('pending') || s.includes('maintenance'))                 return 'asset-list-badge-pending';
    return 'asset-list-badge-default';
  }

  getPlaceholderImage(row: any): string {
    const id = (row?.assetId ?? row ?? '').toString();
    let hash = 0;
    for (let i = 0; i < id.length; i++) {
      hash = ((hash << 5) - hash) + id.charCodeAt(i);
      hash |= 0;
    }
    return this.placeholderImages[Math.abs(hash) % this.placeholderImages.length];
  }

  getRowImageSrc(row: any): string | null {
    const assetId = (row?.assetId ?? '').toString();
    if (!assetId) return null;
    return this.rowImageBlobUrls[assetId] || null;
  }

  rowHasAssetImage(row: any): boolean {
    return !!(row?.assetImage && String(row.assetImage).trim());
  }

  // ── Image upload ─────────────────────────────────────────────────────────────

  onFileSelect(event: any, key: string): void {
    const input = event?.target as HTMLInputElement;
    const file = input?.files?.[0];
    if (!file || key !== 'assetImage') return;
    if (file.size > this.maxAssetImageBytes) {
      this.notifier.notify('error', `Image must be at most ${Math.round(this.maxAssetImageBytes / (1024 * 1024))} MB.`);
      input.value = '';
      return;
    }
    const okTypes = ['image/jpeg', 'image/jpg', 'image/png', 'image/webp'];
    const name = (file.name || '').toLowerCase();
    const extOk = /\.(jpe?g|png|webp)$/i.test(name);
    if (!okTypes.includes(file.type) && !extOk) {
      this.notifier.notify('error', 'Use a JPG, PNG, or WEBP file.');
      input.value = '';
      return;
    }
    this.uploadForm.get('file')?.setValue(file);
    this.uploadImage(key);
    input.value = '';
  }

  private extractUploadedAssetImageRef(data: any): string | null {
    const uploaded = Array.isArray(data?.data) ? data.data : [];
    const payload = uploaded[0] ?? data?.data ?? data;
    if (!payload) return null;
    const fileIdRaw = payload?.fileId ?? payload?.fileid;
    const fileId =
      fileIdRaw != null && String(fileIdRaw).trim() !== '' ? String(fileIdRaw).trim() : null;
    const directUrl = payload?.url ?? payload?.fileUrl;
    if (directUrl != null && String(directUrl).trim() !== '') {
      return this.auth.resolveFileDownloadUrl(String(directUrl).trim());
    }
    if (fileId) return fileId;
    return null;
  }

  private isUploadApiSuccess(res: any): boolean {
    if (res == null) return false;
    const code = res?.code;
    if (code !== undefined && code !== null) {
      return code === '0000' || code === 0 || code === '200' || code === 200;
    }
    if (res?.success === true) return true;
    if (res?.error || res?.errors) return false;
    return Array.isArray(res?.data) ? res.data.length > 0 : !!res?.data;
  }

  uploadImage(key: string): void {
    const file = this.uploadForm.get('file')?.value;
    if (!file) return;
    const formData = new FormData();
    formData.append('file', file);
    this.uploadingImage = true;
    this.auth.openSpinner();
    this.auth.UPLOAD('files/multi/upload', formData).then((data: any) => {
      if (!this.isUploadApiSuccess(data)) {
        this.notifier.notify('error', data?.message || 'Upload failed.');
        return;
      }
      const imageRef = this.extractUploadedAssetImageRef(data);
      if (!imageRef || key !== 'assetImage') {
        if (key === 'assetImage') {
          this.notifier.notify('error', 'Upload did not return a file reference.');
        }
        return;
      }
      this.uploadedAssetImageUrl = imageRef;
      void this.setImagePreview(imageRef);
    }).catch(() => {
      this.notifier.notify('error', 'Image upload failed.');
    }).finally(() => {
      this.auth.closeSpinner();
      this.uploadingImage = false;
    });
  }

  private async setImagePreview(sourceUrl: string | null | undefined): Promise<void> {
    if (!sourceUrl) {
      this.releaseImageObjectUrl();
      this.ImageURL = '/assets/images/avatar/avatar-1.png';
      return;
    }
    const normalized = this.auth.resolveFileDownloadUrl(sourceUrl);
    const blobUrl = await this.auth.getImageBlobUrl(normalized || sourceUrl);
    this.releaseImageObjectUrl();
    if (blobUrl) {
      this.imageObjectUrl = blobUrl;
      this.ImageURL = blobUrl;
      return;
    }
    this.ImageURL = normalized || sourceUrl;
  }

  private releaseImageObjectUrl(): void {
    if (this.imageObjectUrl) {
      URL.revokeObjectURL(this.imageObjectUrl);
      this.imageObjectUrl = null;
    }
  }

  private async loadProtectedRowImages(): Promise<void> {
    const currentSequence = ++this.imageLoadSequence;
    this.clearRowImageBlobUrls();
    if (!Array.isArray(this.paginatedRows) || this.paginatedRows.length === 0) return;
    for (const row of this.paginatedRows) {
      if (currentSequence !== this.imageLoadSequence) return;
      const assetId = (row?.assetId ?? '').toString();
      const imageUrl = (row?.assetImage ?? '').toString().trim();
      if (!assetId || !imageUrl) continue;
      const blobUrl = await this.auth.getImageBlobUrl(imageUrl);
      if (currentSequence !== this.imageLoadSequence) {
        if (blobUrl) URL.revokeObjectURL(blobUrl);
        return;
      }
      if (blobUrl) {
        this.rowImageBlobUrls[assetId] = blobUrl;
      }
    }
  }

  private clearRowImageBlobUrls(): void {
    Object.values(this.rowImageBlobUrls).forEach((url) => URL.revokeObjectURL(url));
    this.rowImageBlobUrls = {};
  }

  // ── Location cascade ─────────────────────────────────────────────────────────

  onChangeLocation(content: string, _data?: CurdlayoutComponent): void {
    const id = this.assetForm.get(content)?.value;
    if (!id) return;
    const param = content === 'site' ? 'siteId' : 'locationId';
    this.auth.createService(`getByLocationType/${param}`, [id]).then((res: any) => {
      if (content === 'site') this.masterData.building = res?.buildings || [];
      else                    this.masterData.room      = res?.rooms     || [];
    }).catch(() => this.auth.closeSpinner());
  }

  // ── Depreciation toggles ─────────────────────────────────────────────────────

  setDepreciationYes(): void {
    this.assetForm.get('depreciation')?.patchValue(true);
    ['depreciationMethod', 'assetLife', 'salvageValue', 'dateAcquired'].forEach(k => {
      this.assetForm.get(k)?.setValidators([Validators.required]);
      this.assetForm.get(k)?.updateValueAndValidity();
    });
  }

  setDepreciationNo(): void {
    this.assetForm.get('depreciation')?.patchValue(false);
    ['depreciationMethod', 'assetLife', 'salvageValue', 'dateAcquired', 'depreciateRate'].forEach(k => {
      this.assetForm.get(k)?.setValue(null);
      this.assetForm.get(k)?.clearValidators();
      this.assetForm.get(k)?.updateValueAndValidity();
    });
  }

  formValidAndTouched(controlName: string): boolean {
    return formValidAndTouchedUtil(this.assetForm, controlName);
  }

  // ── Type coercion ────────────────────────────────────────────────────────────

  private coerceAssetPayloadForApi(p: any): void {
    if (p == null) return;
    const toInt   = (v: any) => { const n = parseInt(String(v ?? '').trim(), 10);   return isNaN(n) ? null : n; };
    const toFloat = (v: any) => { const n = parseFloat(String(v ?? '').trim());      return isNaN(n) ? null : n; };
    if (p.cost         != null && p.cost         !== '') p.cost         = toInt(p.cost);
    if (p.salvageValue != null && p.salvageValue !== '') p.salvageValue = toFloat(p.salvageValue);
    if (p.assetLife    != null && p.assetLife    !== '') p.assetLife    = toInt(p.assetLife);
    if (p.depreciateRate != null && p.depreciateRate !== '') p.depreciateRate = toInt(p.depreciateRate);
  }

  // ── Excel helpers ────────────────────────────────────────────────────────────

  private assetMasterScreen(): MasterScreen {
    const m   = new MasterScreen();
    m.id      = 'Asset';
    m.header  = ['assetName', 'assetState', 'description', 'serialNumber', 'model',
                  'manufacturer','assetType', 'category', 'cost', 'vendor', 'department', 'site',
                  'building', 'room', 'assetLife', 'purchasedOn', 'dueDate',
                  'depreciation', 'depreciateRate', 'depreciationMethod',
                  'fundingSource', 'salvageValue', 'assignedTo'];
    return m;
  }

  downloadFormat(): void {
    this.excel.generateExcelFormasters(this.assetMasterScreen());
  }

  // async uploadFile(event: any): Promise<void> {
  //   const file = event?.target?.files?.[0];
  //   if (!file) return;
  //   if (!['application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'].includes(file.type)) {
  //     this.notifier.notify('error', 'Upload only .xlsx files.');
  //     return;
  //   }
  //   const formData = new FormData();
  //   formData.append('file', file);
  //   this.auth.openSpinner();
  //   try {
  //     const res: any = await this.auth.uploadAsset('asset/fileReader/0', formData);
  //     if (res?.code === '0000') {
  //       this.notifier.notify('success', res?.message || 'File uploaded successfully.');
  //       this.loadAssets(this.currentPage);
  //     } else {
  //       this.notifier.notify('error', res?.message || 'Failed to upload file.');
  //     }
  //   } catch {
  //     this.notifier.notify('error', 'Failed to upload file.');
  //   } finally {
  //     this.auth.closeSpinner();
  //   }
  // }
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

  async uploadFile(event: any): Promise<void> {
    const file = event?.target?.files?.[0];
    if (!file) return;
    if (!['application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'].includes(file.type)) {
      this.notifier.notify('error', 'Upload only .xlsx files.');
      const input = event?.target as HTMLInputElement;
      if (input) input.value = '';
      return;
    }
    const formData = new FormData();
    formData.append('file', file);
    this.auth.openSpinner();
    const okDefault = 'File uploaded successfully.';
    const errDefault = 'Failed to upload file.';
    try {
      const res: any = await this.auth.uploadAsset('asset/fileReader/0', formData);
      const serverText = this.backendToastText(res) ?? (typeof res === 'string' ? res.trim() : null);
      const okCode = res?.code === '0000' || res?.code === 0;
      const listOk = Array.isArray(res);
      const textOk = typeof res === 'string';
      const flagOk = res?.success === true || res?.status === true || res?.status === 'SUCCESS';
      if (okCode || listOk || textOk || flagOk) {
        this.notifier.notify('success', serverText ?? okDefault);
        this.currentPage = 1;
        this.loadAssets(1);
      } else {
        this.notifier.notify('error', serverText ?? errDefault);
      }
    } catch (e) {
      this.notifier.notify('error', this.httpErrorToastText(e, errDefault));
    } finally {
      this.auth.closeSpinner();
      const input = event?.target as HTMLInputElement;
      if (input) input.value = '';
    }
  }

  downloadExcel(): void {
    const headers = ['assetId', 'assetName', 'categoryName', 'manfacturerName',
                     'modelName', 'serialNumber', 'purchasedOn', 'cost',
                     'stateName', 'vendorName'];
    this.excel.downloadAsExcel('assets', 'assets', headers, this.paginatedRows);
  }

  // ── Bulk upload (Excel → validate → dedup → /asset/upload) ───────────────────

// uploadFile(event: any): void {
//   const fl: File | undefined = event?.target?.files?.[0];
//   this.resetFileInput();
//   if (!fl) return;

//   const supported = [
//     'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
//   ];
//   if (!supported.includes(fl.type)) {
//     this.notifier.notify('error', 'Upload only .xlsx files.');
//     return;
//   }

//   const reader = new FileReader();

//   reader.onerror = () => {
//     this.notifier.notify('error', 'Error reading file.');
//   };

//   reader.onload = (e: any) => {
//     try {
//       const workbook  = XLSX.read(e.target.result, { type: 'array' });
//       const sheet     = workbook.Sheets[workbook.SheetNames[0]];
//       const rows: any[] = XLSX.utils.sheet_to_json(sheet, { defval: '', raw: false });

//       if (!rows?.length) {
//         this.notifier.notify('error', 'Excel file is empty.');
//         return;
//       }

//       // ── Step 1: map + validate required fields ────────────────────────────
//       const mapped = rows.map((row: any, index: number) => {
//         const assetName     = (row['assetName']     ?? '').toString().trim();
//         const serialNumber  = (row['serialNumber']  ?? '').toString().trim();
//         const category      = (row['category']      ?? '').toString().trim();
//         const assetState    = (row['assetState']    ?? '').toString().trim();
//         const site          = (row['site']          ?? '').toString().trim();
//         const cost          = (row['cost']          ?? '').toString().trim();
//         const department    = (row['department']    ?? '').toString().trim();
//         const fundingSource = (row['fundingSource'] ?? '').toString().trim();
//         const building      = (row['building']      ?? '').toString().trim();
//         const purchasedOn   = (row['purchasedOn']   ?? '').toString().trim();

//         // optional
//         const description        = (row['description']        ?? '').toString().trim();
//         const vendor             = (row['vendor']             ?? '').toString().trim();
//         const manufacturer       = (row['manufacturer']       ?? '').toString().trim();
//         const model              = (row['model']              ?? '').toString().trim();
//         const room               = (row['room']               ?? '').toString().trim();
//         const assignedTo         = (row['assignedTo']         ?? '').toString().trim();
//         const assetLife          = (row['assetLife']          ?? '').toString().trim();
//         const dueDate            = (row['dueDate']            ?? '').toString().trim();
//         const depreciation       = (row['depreciation']       ?? '').toString().trim();
//         const depreciateRate     = (row['depreciateRate']     ?? '').toString().trim();
//         const depreciationMethod = (row['depreciationMethod'] ?? '').toString().trim();
//         const salvageValue       = (row['salvageValue']       ?? '').toString().trim();

//         const missingFields: string[] = [];
//         if (!assetName)     missingFields.push('assetName');
//         if (!serialNumber)  missingFields.push('serialNumber');
//         if (!category)      missingFields.push('category');
//         if (!assetState)    missingFields.push('assetState');
//         if (!site)          missingFields.push('site');
//         if (!cost)          missingFields.push('cost');
//         if (!department)    missingFields.push('department');
//         if (!fundingSource) missingFields.push('fundingSource');
//         if (!building)      missingFields.push('building');
//         if (!purchasedOn)   missingFields.push('purchasedOn');

//         return {
//           rowIndex    : index + 2,
//           valid       : missingFields.length === 0,
//           missingFields,
//           errorReason : missingFields.length
//             ? `Row ${index + 2}: Missing ${missingFields.join(', ')}`
//             : '',
//           assetName, serialNumber, category, assetState, site,
//           cost, department, fundingSource, building, purchasedOn,
//           description, vendor, manufacturer, model, room,
//           assignedTo, assetLife, dueDate, depreciation,
//           depreciateRate, depreciationMethod, salvageValue,
//         };
//       });

//       const invalidRows = mapped.filter(r => !r.valid);
//       const validRows   = mapped
//         .filter(r => r.valid)
//         .map(({ rowIndex, valid, missingFields, errorReason, ...rest }) => rest);

//       // ── Step 2: guard — no valid rows at all ─────────────────────────────
//       if (validRows.length === 0) {
//         this.notifier.notify('error',
//           `No valid rows found. ` +
//           invalidRows.slice(0, 3)
//             .map(r => `Row ${r.rowIndex}: missing ${r.missingFields.join(', ')}`)
//             .join(' | ')
//         );
//         if (invalidRows.length) this.buildAndShowInvalidRows(invalidRows);
//         return;
//       }

//       // ── Step 3: show field-validation failures (don't block upload) ──────
//       if (invalidRows.length) {
//         this.notifier.notify('error',
//           `${invalidRows.length} row(s) skipped — missing required fields.`
//         );
//         this.buildAndShowInvalidRows(invalidRows);
//       }

//       // ── Step 4: duplicate serialNumber check ─────────────────────────────
//       const seen = new Set<string>();
//       const duplicateRows: any[] = [];
//       const uniqueRows: any[]    = [];

//       validRows.forEach((r: any, idx: number) => {
//         const key = (r.serialNumber ?? '').toString().trim().toLowerCase();
//         if (seen.has(key)) {
//           duplicateRows.push({
//             ...r,
//             errorReason: `Duplicate serial number "${r.serialNumber}" at row ${idx + 2}`
//           });
//         } else {
//           seen.add(key);
//           uniqueRows.push(r);
//         }
//       });

//       if (duplicateRows.length) {
//         this.notifier.notify('error',
//           `${duplicateRows.length} duplicate serial number(s) removed.`
//         );
//         this.buildAndShowInvalidRows(duplicateRows);
//       }

//       // ── Step 5: guard — nothing left after dedup ─────────────────────────
//       if (!uniqueRows.length) return;

//       // ── Step 6: POST clean rows to backend ───────────────────────────────
//       this.sendAssetJsonToBackend(uniqueRows);

//     } catch {
//       this.notifier.notify('error', 'Failed to parse Excel file.');
//     }
//   };

//   reader.readAsArrayBuffer(fl);
// }

// ── Reset file input ──────────────────────────────────────────────────────────

private resetFileInput(): void {
  if (this.fileInputRef?.nativeElement) {
    this.fileInputRef.nativeElement.value = '';
  }
}

// ── POST valid rows to backend ────────────────────────────────────────────────

private sendAssetJsonToBackend(payload: any[]): void {
  this.auth.openSpinner();
  this.auth.createService('asset/upload', payload)
    .then((data: any) => {
      this.auth.closeSpinner();

      if (data?.code === '0000') {
        this.resetFileInput();
        this.notifier.notify('success', data.message ?? 'Assets imported successfully.');
        this.loadAssets(this.currentPage);

      } else if (data?.code === '2222') {
        this.notifier.notify('error', 'Excel is empty.');
        this.loadAssets(this.currentPage);

      } else if (data?.code === '5555') {
        // Backend returned per-row errors (e.g. DB-level duplicate serial)
        const backendInvalid: any[] = Array.isArray(data.data) ? data.data : [];
        this.notifier.notify('error',
          data.message ?? `${backendInvalid.length} row(s) rejected by server.`
        );
        if (backendInvalid.length) this.buildAndShowInvalidRows(backendInvalid);

      } else {
        this.resetFileInput();
        this.notifier.notify('error', data?.message || 'Upload failed.');
        this.loadAssets(this.currentPage);
      }
    })
    .catch(() => {
      this.auth.closeSpinner();
      this.resetFileInput();
      this.notifier.notify('error', 'Error uploading file.');
    });
}

// ── Build error rows, download error Excel, open modal ───────────────────────

private buildAndShowInvalidRows(rawInvalid: any[]): void {
  // Map to typed modal rows
  this.invalidRowsData = rawInvalid.map((r: any): InvalidAssetRow => ({
    assetName     : (r.assetName     ?? '').toString().trim(),
    serialNumber  : (r.serialNumber  ?? '').toString().trim(),
    category      : (r.category      ?? '').toString().trim(),
    assetState    : (r.assetState    ?? '').toString().trim(),
    site          : (r.site          ?? '').toString().trim(),
    cost          : (r.cost          ?? '').toString().trim(),
    department    : (r.department    ?? '').toString().trim(),
    fundingSource : (r.fundingSource ?? '').toString().trim(),
    building      : (r.building      ?? '').toString().trim(),
    purchasedOn   : (r.purchasedOn   ?? '').toString().trim(),
    errorReason   : (r.message ?? r.errorReason ?? r.remarks ?? '').toString().trim(),
  }));

  // Build error Excel
  const headers = [
    'assetName', 'serialNumber', 'category', 'assetState',
    'site', 'cost', 'department', 'fundingSource',
    'building', 'purchasedOn', 'Remarks'
  ];

  const sheetRows = [
    headers,
    ...this.invalidRowsData.map(row => [
      row.assetName,
      row.serialNumber,
      row.category,
      row.assetState,
      row.site,
      row.cost,
      row.department,
      row.fundingSource,
      row.building,
      row.purchasedOn,
      row.errorReason,
    ])
  ];

  const ws = XLSX.utils.aoa_to_sheet(sheetRows);

  // Style header row — red background, white bold text
  const headerFill = { patternType: 'solid', fgColor: { rgb: 'C00000' } };
  const boldWhite  = { bold: true, color: { rgb: 'FFFFFF' }, name: 'Arial', sz: 11 };
  const errorFill  = { patternType: 'solid', fgColor: { rgb: 'FFCCCC' } };
  const errorFont  = { bold: true, color: { rgb: 'C00000' }, name: 'Arial', sz: 11 };
  const normalFont = { name: 'Arial', sz: 11 };
  const thinBorder = (() => {
    const s = { style: 'thin', color: { rgb: 'BBBBBB' } };
    return { top: s, bottom: s, left: s, right: s };
  })();

  ws['!cols'] = [
    { wch: 22 }, { wch: 18 }, { wch: 16 }, { wch: 14 },
    { wch: 14 }, { wch: 10 }, { wch: 16 }, { wch: 16 },
    { wch: 14 }, { wch: 14 }, { wch: 45 }
  ];

  for (let R = 0; R < sheetRows.length; R++) {
    for (let C = 0; C < headers.length; C++) {
      const addr = XLSX.utils.encode_cell({ r: R, c: C });
      if (!ws[addr]) ws[addr] = { t: 's', v: '' };
      const isHeader  = R === 0;
      const isRemarks = C === headers.length - 1;
      ws[addr].s = {
        fill      : isHeader ? headerFill : isRemarks ? errorFill : undefined,
        font      : isHeader ? boldWhite  : isRemarks ? errorFont : normalFont,
        alignment : { vertical: 'center', wrapText: isRemarks },
        border    : thinBorder,
      };
    }
  }

  ws['!freeze'] = { xSplit: 0, ySplit: 1 };

  const wb = XLSX.utils.book_new();
  XLSX.utils.book_append_sheet(wb, ws, 'Invalid Assets');

  // Download
  const wbBuffer = XLSX.write(wb, { bookType: 'xlsx', type: 'array' });
  const blob     = new Blob([wbBuffer], {
    type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
  });
  const url = window.URL.createObjectURL(blob);
  const a   = document.createElement('a');
  a.href     = url;
  a.download = `invalid_assets_${new Date().toISOString().slice(0, 10)}.xlsx`;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  window.URL.revokeObjectURL(url);

  // Open modal
  this.modal.open(this.invalidRowsModalRef, {
    ariaLabelledBy : 'invalid-assets-modal-title',
    size           : 'xl',
    scrollable     : true,
  });
}
}
