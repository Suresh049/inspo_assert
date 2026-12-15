import { ChangeDetectorRef, Component, OnDestroy, OnInit, ViewChild } from '@angular/core';
import { FormBuilder, FormControl, FormGroup, Validators } from '@angular/forms';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { Router, ActivatedRoute } from '@angular/router';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { NotifierService } from 'angular-notifier';
import { LangService } from 'src/app/lang.service';
import { AuthService } from 'src/app/services/auth.service';
import * as XLSX from 'xlsx';
import jsPDF from 'jspdf';
import autoTable from 'jspdf-autotable';

export type DocumentType = 'grn' | 'production' | 'customer_return';
export type QualityAttachmentKind = 'image' | 'video' | 'audio' | 'pdf' | 'text' | 'spreadsheet' | 'file';

export interface QcCheckerDto  { userId: string; username: string; }
export interface ProductDto    { productCode: string; productName: string; }

export interface StockTransferLog {
  id?: number;
  docEntry?: number;
  transferContext?: string;   // e.g. "BATCH/Accepted"
  apiUrl?: string;
  requestPayload?: string;
  responsePayload?: string;
  httpStatusCode?: number;
  status?: 'SUCCESS' | 'FAILED' | string;
  errorMessage?: string;
  createdOn?: string;
}
export interface ProductRule {
  id: number;
  productCode: string;
  checkPoint: string;
  inspectionType: string;
  status: string;
  floorValue: number;
  standardValue: number;
  ceilingValue: number;
  unit: string;
  remark: string | null;
  reading?: number | null;
  verdict?: 'Pass' | 'Fail' | null;
}

export interface GrnProductWithRules {
  productCode: string;
  productName: string;
  productRules: ProductRule[];
}

export interface CheckpointRow extends ProductRule {
  reading: number | null;
  verdict: 'Pass' | 'Fail' | null;
  remarks: string;
}

export interface QualityInspectionAttachment {
  id?: number;
  inspectionId?: string;
  qualityCheckingResponseId?: number;
  fileId?: string;
  fileUrl?: string;
  fileName?: string;
  target?: string;
  source?: string;
  uploadedBy?: string;
  uploadedAt?: string;
  uploading?: boolean;
  uploadError?: string;
}

/** Mirrors FileResponse from POST /files/multi/upload */
export interface FileResponse {
  fileId: string;
  fileName: string;
  fileType?: string;
  url?: string;
  fileUrl?: string;
  size?: number;
}

export interface QualityInspection {
  id?: number;
  postingDate?:   string;
  documentDate?:  string;
  documentType?:  DocumentType;
  documentNumber?: string;
  grNumber?:      string;
  products?:      string[];
  qcCheckerId?:   string;
  checkpoints?:   any[];
  attachementFile?: QualityInspectionAttachment[];
  totalAcceptedQty:   string;
  totalRejectedQty:   string;
  totalQuarantineQty: string;
}

export interface InventoryTrackingDetail {
  id?: number;
  qualityCheckingId?: number;
  itemCode: string;
  itemDescription: string;
  trackingNumber: string;
  quantity: number;
  trackingType: 'BATCH' | 'SERIAL' | string;
  baseType?: number;
  baseEntry?: number;
  acceptedQty: number;
  rejectedQty: number;
  quarantineQty: number;
}

@Component({
  selector: 'app-quality-inspection',
  templateUrl: './quality-inspection.component.html',
  styleUrls: ['./quality-inspection.component.scss']
})
export class QualityInspectionComponent implements OnInit, OnDestroy {

  @ViewChild('fileInput') fileInput: any;

  // ── Company Logo (base64) — replace with your actual logo data URI ────────
  // e.g. generate via: base64 -i logo.png | pbcopy   (or any online converter)
  private companyLogoBase64: string | null = null;
  // ── Auth ───────────────────────────────────────────────────────────────────
  userData: any = JSON.parse(localStorage.getItem('astarax_user') || '{}');
  rolename: string = this.userData?.roleName || '';
  langRoute = 'en';

  // ── Form ───────────────────────────────────────────────────────────────────
  public inspectionForm!: FormGroup;
  editMode    = false;
  viewMode    = false;
  selectedData: any = {};
  attachments: QualityInspectionAttachment[] = [];

  // ── Master data ────────────────────────────────────────────────────────────
  qcCheckers: QcCheckerDto[] = [];
  products:   ProductDto[]   = [];
  selectedGrNumber: string = '';
  // ── GRN ────────────────────────────────────────────────────────────────────
  grNumbers: any[]        = [];
  grNumbersLoading        = false;
  grnProducts: ProductDto[] = [];

  // ── Production ─────────────────────────────────────────────────────────────
  productionNumbers: any[]      = [];
  productionNumbersLoading      = false;

  // ── Unmapped products (SAP products with no rule config) ───────────────────
  unmappedProducts: ProductDto[] = [];

  // ── Attachments ────────────────────────────────────────────────────────────

  previewOpen = false;
  previewType: 'PHOTO' | 'VIDEO' | 'AUDIO' | 'PDF' | 'TEXT' | 'TABLE' | 'FILE' | null = null;
  previewUrl  = '';
  previewPdfSrc: string | Uint8Array | null = null;
  previewPdfIframeUrl: SafeResourceUrl | null = null;
  previewTextContent = '';
  previewTableHeaders: string[] = [];
  previewTableRows: string[][] = [];
  previewFileName = '';
  previewUnsupported = false;
  previewLoading = false;

  private photoPreviewBlobUrls: Record<string, string>  = {};
  private photoBlobLoadSeq  = 0;
  private videoPreviewBlobUrls: Record<string, string>  = {};
  private videoBlobLoadSeq  = 0;
  private videoThumbnailUrls: Record<string, string>    = {};
  private audioPreviewBlobUrls: Record<string, string>  = {};
  private audioBlobLoadSeq  = 0;
  private pdfPreviewDataCache: Record<string, Uint8Array> = {};
  private pdfBlobLoadSeq    = 0;

  private readonly imageExtPattern = /\.(png|jpe?g|gif|bmp|webp|svg)$/i;
  private readonly videoExtPattern = /\.(mp4|webm|ogg|ogv|mov|avi|mkv|m4v)$/i;
  private readonly audioExtPattern = /\.(mp3|wav|ogg|oga|m4a|aac|flac|opus|webm)$/i;
  private readonly pdfExtPattern   = /\.pdf$/i;
  private readonly textExtPattern  = /\.(txt|json|xml|md|markdown|log|yaml|yml|ini|cfg|conf|properties|sql|js|mjs|cjs|ts|tsx|jsx|html?|css|scss|less|env|sh|bat|ps1|rtf)$/i;
  private readonly spreadsheetExtPattern = /\.(csv|tsv|xls|xlsx)$/i;
  private readonly textPreviewMaxBytes = 2 * 1024 * 1024;

  // ── Checkpoints ────────────────────────────────────────────────────────────
  checkpointRows: CheckpointRow[] = [];
  checkpointLoading = false;

  // ── Table data ─────────────────────────────────────────────────────────────
  inspections: QualityInspection[] = [];
  count: any = null;
  loading    = false;

  // ── Filters ────────────────────────────────────────────────────────────────
  searchText    = '';
  startDate     = this.getDateStringDaysAgo(30);
  endDate       = this.getTodayString();
  private _searchDebounce: any;


  // ── Pagination ─────────────────────────────────────────────────────────────
  currentPage = 1;
  pageSize    = 10;
  totalItems  = 0;

  // ── Delete ─────────────────────────────────────────────────────────────────
  rowToDelete: any = null;
  deleting         = false;
  docNumber        = '';
  docNumberLoading = false;

  // ── Tabs ───────────────────────────────────────────────────────────────────
  activeTab: string = 'checkpoints';

  // ── Item Summary ───────────────────────────────────────────────────────────
  summaryRows: InventoryTrackingDetail[] = [];
  summaryLoading = false;
  private summaryQtyDrafts = new Map<string, string>();

  // ── Constants ──────────────────────────────────────────────────────────────
  readonly documentNumberMaxLength = 50;
  // Customer Return inspections are created directly by the backend when a
  // complaint is returned (see ComplaintDetailsService#markAsReturned) — not
  // a manually-selectable Document Type in the New Inspection flow (the cards are
  // disabled in edit/view mode, so this only affects manual creation).
  readonly documentTypeOptions: { value: DocumentType; label: string; icon: string }[] = [
    { value: 'grn',             label: 'GRN',        icon: 'fa-truck' },
    { value: 'production',      label: 'Production', icon: 'fa-industry' }
  ];

  isTransferring = false;
transferResultOpen = false;
transferResultCode = '';
transferResultMessage = '';
transferLogs: StockTransferLog[] = [];
expandedLogIndex: number | null = null;

  constructor(
    private fb: FormBuilder,
    private auth: AuthService,
    private router: Router,
    private route: ActivatedRoute,
    private lang: LangService,
    private notify: NotifierService,
    private modal: NgbModal,
    private cdr: ChangeDetectorRef,
    private sanitizer: DomSanitizer
  ) {}

  // ── Lifecycle ──────────────────────────────────────────────────────────────

  ngOnDestroy(): void {
    this.closeMediaPreview();
    this.clearPhotoPreviewBlobUrls();
    this.clearVideoPreviewBlobUrls();
    this.clearAudioPreviewBlobUrls();
    this.clearPdfPreviewDataCache();
  }

ngOnInit(): void {
  this.route.params.subscribe((params: any) => {
    const l = params['language'];
    if (l) this.langRoute = l;
    this.lang.changeLang(l);
    this.langRoute = this.lang.getLanguage();
  });

  this.buildForm();
  this.loadMasterData();
  this.loadGrNumbers();
  this.loadProductionNumbers();
  this.loadInspections();
  this.loadInspectionCount();
  this.loadDocumentNumber();

  // 👇 REPLACED — auto-fetch Document Date when GR / Production Number is selected
  this.inspectionForm.get('grNumber')?.valueChanges.subscribe((selectedValue) => {
    if (this.editMode || this.viewMode) return;

    const documentDateCtrl = this.inspectionForm.get('documentDate');

    if (selectedValue == null || selectedValue === '') {
      // cleared — re-enable so user can pick manually again (or wait for next selection)
      documentDateCtrl?.enable({ emitEvent: false });
      documentDateCtrl?.setValue('', { emitEvent: false });
      return;
    }

    const isProduction = this.inspectionForm.get('documentType')?.value === 'production';
    const selectedGr = this.currentNumberOptions.find((g: any) =>
      isProduction ? String(g.docNum) === String(selectedValue)
                   : String(g.docEntry) === String(selectedValue)
    );

    if (selectedGr?.documentDate) {
      documentDateCtrl?.setValue(this.toDateOnly(selectedGr.documentDate) || selectedGr.documentDate, { emitEvent: false });
      documentDateCtrl?.disable({ emitEvent: false });
    } else {
      documentDateCtrl?.enable({ emitEvent: false });
    }
  });
}

  // ── Form ───────────────────────────────────────────────────────────────────

  private buildForm(): void {
    this.inspectionForm = this.fb.group({
      postingDate:    ['', [Validators.required]],
      documentDate:   ['', [Validators.required]],
      documentType:   ['grn', [Validators.required]],
      documentNumber: [{ value: '', disabled: true },
                       [Validators.required, Validators.maxLength(this.documentNumberMaxLength)]],
      grNumber:       [null],
      products:       [{ value: [], disabled: true }],
      qcCheckerId:    [null]
    });

    this.inspectionForm.get('grNumber')?.valueChanges.subscribe((gr: string) => {
      this.onGrNumberChanged(gr);
    });

  this.inspectionForm.get('documentType')?.valueChanges.subscribe(() => {
  if (this.editMode || this.viewMode) return;
  this.inspectionForm.get('grNumber')?.setValue(null);      // triggers grNumber subscribe → resets/enables documentDate
});
  }

  formValidAndTouched(controlName: string): boolean {
    return this.formValidAndTouchedUtil(this.inspectionForm, controlName);
  }

  formValidAndTouchedUtil(form: FormGroup, controlName: string): boolean {
    if (!form) return false;
    const control = form.get(controlName);
    if (!control) return false;
    return control.invalid && (control.touched || control.dirty);
  }

  getFieldError(controlName: string, label: string): string {
    const c = this.inspectionForm?.get(controlName);
    if (!c || !(c.touched || c.dirty) || !c.errors) return '';
    if (c.errors['required'])  return `${label} is required.`;
    if (c.errors['maxlength']) return `${label} cannot exceed ${c.errors['maxlength'].requiredLength} characters.`;
    return '';
  }

  // ── Master Data ────────────────────────────────────────────────────────────

  private loadMasterData(): void {
    this.auth.queryService('technician/list', {})
      .then((data: any) => { this.qcCheckers = Array.isArray(data) ? data : []; })
      .catch(() => { this.qcCheckers = []; });

    this.auth.queryService('products', {})
      .then((data: any) => { this.products = Array.isArray(data) ? data : []; })
      .catch(() => { this.products = []; });
  }

  private loadGrNumbers(): void {
    this.grNumbersLoading = true;
    this.auth.queryService('quality-inspections/gr-numbers', {})
      .then((data: any) => { this.grNumbers = Array.isArray(data) ? data : []; })
      .catch(() => { this.grNumbers = []; })
      .finally(() => { this.grNumbersLoading = false; });
  }

  private loadProductionNumbers(): void {
    this.productionNumbersLoading = true;
    this.auth.queryService('quality-inspections/production-numbers', {})
      .then((data: any) => { this.productionNumbers = Array.isArray(data) ? data : []; })
      .catch(() => { this.productionNumbers = []; })
      .finally(() => { this.productionNumbersLoading = false; });
  }

  // ── Document Type — number list / label switching ───────────────────────────

  /** The GR/Production number list backing the dropdown for the currently selected Document Type. */
  get currentNumberOptions(): any[] {
    return this.inspectionForm?.get('documentType')?.value === 'production'
      ? this.productionNumbers
      : this.grNumbers;
  }

  get currentNumberOptionsLoading(): boolean {
    return this.inspectionForm?.get('documentType')?.value === 'production'
      ? this.productionNumbersLoading
      : this.grNumbersLoading;
  }

  /** Field label for the number dropdown — "GR Number" for grn, "Production Number" for production. */
  get numberFieldLabel(): string {
    return this.inspectionForm?.get('documentType')?.value === 'production'
      ? 'Production Number'
      : 'GR Number';
  }

  /** Dropdown option label — includes the Production Order number only for documentType="production". */
  formatNumberOption(gr: any): string {
    if('production' === this.inspectionForm?.get('documentType')?.value) {
      if(gr?.productionNo && gr?.cardName) {
        return `${gr?.productionNo} - ${gr?.cardName}`;
      }else{
          return `${gr?.productionNo}`;
      }

    }else{
      if(gr?.docNum && gr?.cardName) {
        return `${gr?.docNum} - ${gr?.cardName}`;
      }else{
        return `${gr?.docNum}`;
      }
    }
    // const suffix = gr?.docNum || gr?.cardName;
    // return this.inspectionForm?.get('documentType')?.value === 'production'
    //   ? `${gr?.productionNo} - ${suffix}`
    //   : `${suffix}`;
  }

  // ── GR Number Changed — single API, split grList / inventoryList ───────────

  private onGrNumberChanged(grNumber: string): void {
    if (this.editMode || this.viewMode) return;

    const gr = grNumber ? String(grNumber).trim() : '';
    const productsControl = this.inspectionForm.get('products');

    // reset all dependent state
    this.grnProducts     = [];
    this.unmappedProducts = [];
    productsControl?.setValue([], { emitEvent: false });
    this.checkpointRows  = [];
    this.summaryRows     = [];
    this.clearSummaryQtyDrafts();
    this.activeTab = 'checkpoints';

    if (!gr) return;

    this.checkpointLoading = true;
    this.summaryLoading    = true;

    this.auth.queryService(`quality-inspections/by-gr-number/${encodeURIComponent(gr)}`, {})
      .then((response: any) => {
        const payload = response?.data ?? {};

        // ── grList → Checkpoints + unmapped detection ────────────────────────
        const rows: GrnProductWithRules[] = Array.isArray(payload.grList) ? payload.grList : [];

        const mapped:   GrnProductWithRules[] = [];
        const unmapped: ProductDto[]           = [];

        // rows.forEach(p => {
        //   const hasRules = Array.isArray(p.productRules) && p.productRules.length > 0;
        //   if (hasRules) {

        //     mapped.push(p);
        //   } else {
        //     unmapped.push({ productCode: p.productCode, productName: p.productName });
        //   }
        // });
const addedProductCodes = new Set<string>();

rows.forEach(p => {
  const productCode = p.productCode?.trim();

  if (!productCode || addedProductCodes.has(productCode)) {
    return;
  }

  addedProductCodes.add(productCode);

  const hasRules =
    Array.isArray(p.productRules) &&
    p.productRules.length > 0;

  if (hasRules) {
    mapped.push(p);
  } else {
    unmapped.push({
      productCode: p.productCode,
      productName: p.productName
    });
  }
});
        this.unmappedProducts = unmapped;

        // all products (mapped + unmapped) shown in chips
        this.grnProducts = rows.map(r => ({ productCode: r.productCode, productName: r.productName }));
        const productCodes = rows.map(r => r.productCode).filter(Boolean);
        productsControl?.setValue(productCodes, { emitEvent: false });

        // only mapped products contribute checkpoint rows
        const merged: CheckpointRow[] = [];
        mapped.forEach(p => {
          (Array.isArray(p.productRules) ? p.productRules : []).forEach(rule => {
            merged.push({
              ...rule,
              reading: rule.reading ?? null,
              verdict: rule.verdict ?? null,
              remarks: rule.remark ?? ''
            });
          });
        });
        this.checkpointRows = merged;

        // ── inventoryList → Item Summary ─────────────────────────────────────
        this.clearSummaryQtyDrafts();
        const inventory = Array.isArray(payload.inventoryList) ? payload.inventoryList : [];
        this.summaryRows = inventory.map((row: any) => ({
          ...row,
          acceptedQty:   row.acceptedQty   ?? 0,
          rejectedQty:   row.rejectedQty   ?? 0,
          quarantineQty: row.quarantineQty ?? 0
        }));
      })
      .catch(() => {
        this.grnProducts      = [];
        this.unmappedProducts = [];
        productsControl?.setValue([], { emitEvent: false });
        this.checkpointRows   = [];
        this.summaryRows      = [];
        this.clearSummaryQtyDrafts();
      })
      .finally(() => {
        this.checkpointLoading = false;
        this.summaryLoading    = false;
      });
  }

  // ── Unmapped helpers ───────────────────────────────────────────────────────

  /** True when the given itemCode has no checkpoint rules in this GR. */
  isProductUnmapped(itemCode: string): boolean {
    return this.unmappedProducts.some(p => p.productCode === itemCode);
  }

  /** True when any product in this GR has no rules — used to block save. */
  hasUnmappedProducts(): boolean {
    return this.unmappedProducts.length > 0;
  }

  navigateToRuleSetup(): void {
    this.closeModal();
    this.router.navigate(['/', this.langRoute, 'home', 'product-rules']);
  }

  // ── Checkpoint helpers ─────────────────────────────────────────────────────

  onProductsChanged(codes: string[]): void {
    if (!codes || codes.length === 0) { this.checkpointRows = []; return; }

    this.checkpointLoading = true;
    const existing = new Map<string, CheckpointRow>();
    this.checkpointRows.forEach(r => existing.set(`${r.productCode}-${r.checkPoint}`, r));

    const fetches = codes.map(code =>
      this.auth.queryService(`product-rules/by-product/${code}`, {})
        .then((data: any) => Array.isArray(data) ? data as ProductRule[] : [])
        .catch(() => [] as ProductRule[])
    );

    Promise.all(fetches).then((results: ProductRule[][]) => {
      const merged: CheckpointRow[] = [];
      results.forEach(rules => {
        rules.forEach(rule => {
          const key  = `${rule.productCode}-${rule.checkPoint}`;
          const prev = existing.get(key);
          merged.push({
            ...rule,
            reading: prev?.reading ?? null,
            verdict: prev?.verdict ?? null,
            remarks: prev?.remarks ?? ''
          });
        });
      });
      this.checkpointRows    = merged;
      this.checkpointLoading = false;
    });
  }

  onReadingChange(row: CheckpointRow, value: string): void {
    const num = parseFloat(value);
    if (isNaN(num) || value === '' || value === null) {
      row.reading = null;
      row.verdict = null;
      return;
    }
    row.reading = num;
    row.verdict = (num >= row.floorValue && num <= row.ceilingValue) ? 'Pass' : 'Fail';
  }

  // ── Checkpoint summary counts ──────────────────────────────────────────────

  get checkpointPassCount(): number {
    return this.checkpointRows.filter(r => r.verdict === 'Pass').length;
  }

  get checkpointFailCount(): number {
    return this.checkpointRows.filter(r => r.verdict === 'Fail').length;
  }

  get checkpointPendingCount(): number {
    return this.checkpointRows.filter(r => r.verdict === null).length;
  }

  // ── Item Summary qty helpers ───────────────────────────────────────────────

  private summaryQtyKey(row: InventoryTrackingDetail, field: string): string {
    return `${row.itemCode}|${row.trackingNumber}|${field}`;
  }

  private clearSummaryQtyDrafts(): void {
    this.summaryQtyDrafts.clear();
  }

  getSummaryQtyDisplay(row: InventoryTrackingDetail,
                       field: 'acceptedQty' | 'rejectedQty' | 'quarantineQty'): string {
    const key = this.summaryQtyKey(row, field);
    if (this.summaryQtyDrafts.has(key)) return this.summaryQtyDrafts.get(key)!;

    const val = row[field];
    // Handle both number and string values
    if (val === null || val === undefined) return '';
    const num = typeof val === 'string' ? parseFloat(val) : val;
    return (num === 0 || isNaN(num)) ? '' : num.toString();
  }

  onSummaryQtyInput(row: InventoryTrackingDetail,
                    field: 'acceptedQty' | 'rejectedQty' | 'quarantineQty',
                    value: string): void {
    const trimmed = (value ?? '').trim();
    const key     = this.summaryQtyKey(row, field);

    if (trimmed === '') {
      this.summaryQtyDrafts.delete(key);
      row[field] = 0;
      return;
    }

    // Allow decimals with one decimal point
    if (!/^\d*\.?\d*$/.test(trimmed)) return;

    this.summaryQtyDrafts.set(key, trimmed);

    const num = parseFloat(trimmed);
    if (!isNaN(num) && num >= 0) {
      row[field] = num;
    }
  }

  onSummaryQtyBlur(row: InventoryTrackingDetail,
                   field: 'acceptedQty' | 'rejectedQty' | 'quarantineQty'): void {
    const key   = this.summaryQtyKey(row, field);
    const draft = this.summaryQtyDrafts.get(key);
    this.summaryQtyDrafts.delete(key);

    let num: number;
    if (draft === undefined || draft === null || draft.trim() === '') {
      num = 0;
    } else {
      num = parseFloat(draft);
      if (isNaN(num)) num = 0;
    }

    // Ensure we store as number, not string
    row[field] = num;

    // Force change detection if needed
    this.cdr.detectChanges();
  }

  getSummaryRowTotal(row: InventoryTrackingDetail): number {
    const accepted = typeof row.acceptedQty === 'string' ? parseFloat(row.acceptedQty) : (row.acceptedQty ?? 0);
    const rejected = typeof row.rejectedQty === 'string' ? parseFloat(row.rejectedQty) : (row.rejectedQty ?? 0);
    const quarantine = typeof row.quarantineQty === 'string' ? parseFloat(row.quarantineQty) : (row.quarantineQty ?? 0);

    return accepted + rejected + quarantine;
  }

  private getInspectionQty(row: InventoryTrackingDetail): number {
    const qty = typeof row.quantity === 'string' ? parseFloat(row.quantity) : row.quantity;
    return isNaN(qty) ? 0 : qty;
  }

  isSummaryRowInvalid(row: InventoryTrackingDetail): boolean {
    return Math.abs(this.getSummaryRowTotal(row) - this.getInspectionQty(row)) > 1e-6;
  }

  hasSummaryValidationErrors(): boolean {
    return this.summaryRows.some(r => this.isSummaryRowInvalid(r));
  }

  getInvalidSummaryRowCount(): number {
    return this.summaryRows.filter(r => this.isSummaryRowInvalid(r)).length;
  }

  getTotalAccepted():   number { return this.summaryRows.reduce((a, r) => a + (r.acceptedQty   ?? 0), 0); }
  getTotalRejected():   number { return this.summaryRows.reduce((a, r) => a + (r.rejectedQty   ?? 0), 0); }
  getTotalQuarantine(): number { return this.summaryRows.reduce((a, r) => a + (r.quarantineQty ?? 0), 0); }

  // ── File / Attachment helpers ──────────────────────────────────────────────

  get hasUploadingInProgress(): boolean {
    return this.attachments.some(a => a.uploading);
  }

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const files = Array.from(input?.files ?? []);
    input.value = '';
    if (!files.length) return;
    this.uploadFilesNow(files);
  }

  /**
   * Upload all chosen files in one request to POST /files/multi/upload.
   * FormData key must be "file" per file.
   */
  private uploadFilesNow(files: File[]): void {
    const placeholders: QualityInspectionAttachment[] = files.map(f => ({
      fileName: f.name,
      uploading: true
    }));
    this.attachments = [...this.attachments, ...placeholders];

    const fd = new FormData();
    files.forEach(f => fd.append('file', f));

    this.auth.UPLOAD('files/multi/upload', fd)
      .then((res: any) => {
        this.attachments = this.attachments.filter(a => !placeholders.includes(a));

        if (!this.isApiSuccess(res)) {
          this.notify.notify('error', res?.message || 'Upload failed.');
          return;
        }

        const uploaded: FileResponse[] = Array.isArray(res?.data) ? res.data : [];
        if (!uploaded.length) {
          this.notify.notify('error', 'Upload failed — server returned no file records.');
          return;
        }

        const newEntries: QualityInspectionAttachment[] = uploaded.map(u => ({
          fileId:   u.fileId,
          fileName: u.fileName,
          fileUrl:  u.url ?? u.fileUrl ?? undefined
        }));

        this.attachments = [...this.attachments, ...newEntries];
        this.refreshAttachmentPreviewBlobs();

        const count = newEntries.length;
        this.notify.notify('success',
          count === 1
            ? `"${newEntries[0].fileName}" uploaded successfully.`
            : `${count} files uploaded successfully.`
        );
      })
      .catch(() => {
        this.attachments = this.attachments.filter(a => !placeholders.includes(a));
        this.notify.notify('error',
          `Failed to upload ${files.length > 1 ? files.length + ' files' : '"' + files[0].name + '"'}.`
        );
      });
  }

  removeAttachment(index: number): void {
    const att = this.attachments[index];
    if (!att || att.uploading) return;

    if (att.id != null && !att.fileId) {
      this.attachments.splice(index, 1);
      this.refreshAttachmentPreviewBlobs();
      return;
    }

    if (att.fileId) {
      this.auth.deleteService('quality-checking-response/delete/file', att.fileId)
        .then((res: any) => {
          if (this.isApiSuccess(res) || this.isDeleteSuccess(res)) {
            this.attachments.splice(index, 1);
            this.refreshAttachmentPreviewBlobs();
            this.notify.notify('success', 'Attachment deleted.');
          } else {
            this.notify.notify('error', res?.message || 'Delete failed.');
          }
        })
        .catch(() => this.notify.notify('error', 'Error deleting attachment.'));
      return;
    }

    this.attachments.splice(index, 1);
    this.refreshAttachmentPreviewBlobs();
  }

  private buildAttachmentPayload(): QualityInspectionAttachment[] {
    return this.attachments
      .filter(a => !a.uploading && (a.id != null || a.fileId != null))
      .map(a => ({
        id:       a.id,
        fileId:   a.fileId,
        fileName: a.fileName,
        fileUrl:  a.fileUrl
      }));
  }

  private normalizeAttachments(data: any): QualityInspectionAttachment[] {
    if (!data) return [];
    const arr: any[] = Array.isArray(data) ? data
      : Array.isArray(data?.data) ? data.data
      : Array.isArray(data?.content) ? data.content
      : [];

    return arr.map(a => {
      const rawUrl = a?.fileUrl ?? a?.url ?? undefined;
      return {
        id:         a?.id ?? undefined,
        fileId:     a?.fileId ?? undefined,
        fileName:   a?.fileName ?? a?.name ?? '',
        fileUrl:    rawUrl ? this.normalizeAttachmentUrl(String(rawUrl)) : undefined,
        target:     a?.target,
        source:     a?.source,
        uploadedBy: a?.uploadedBy,
        uploadedAt: a?.uploadedAt
      };
    });
  }

  getFileIcon(fileName: string = ''): string {
    const ext = (fileName.split('.').pop() || '').toLowerCase();
    const map: Record<string, string> = {
      pdf: 'fa-file-pdf-o', doc: 'fa-file-word-o', docx: 'fa-file-word-o',
      xls: 'fa-file-excel-o', xlsx: 'fa-file-excel-o', ppt: 'fa-file-powerpoint-o',
      pptx: 'fa-file-powerpoint-o', jpg: 'fa-file-image-o', jpeg: 'fa-file-image-o',
      png: 'fa-file-image-o', gif: 'fa-file-image-o', zip: 'fa-file-archive-o',
      rar: 'fa-file-archive-o', txt: 'fa-file-text-o', csv: 'fa-file-text-o',
      json: 'fa-file-code-o', xml: 'fa-file-code-o', md: 'fa-file-text-o'
    };
    return map[ext] || 'fa-file-o';
  }

  formatFileSize(bytes: number): string {
    if (!bytes || bytes === 0) return '0 B';
    const k = 1024;
    const sizes = ['B', 'KB', 'MB', 'GB'];
    const i = Math.floor(Math.log(bytes) / Math.log(k));
    return parseFloat((bytes / Math.pow(k, i)).toFixed(1)) + ' ' + sizes[i];
  }

  getAttachmentUrl(att: QualityInspectionAttachment): string {
    const fileUrl = String(att?.fileUrl ?? '').trim();
    const fileId  = String(att?.fileId  ?? '').trim();
    if (fileUrl) return this.normalizeAttachmentUrl(fileUrl);
    if (fileId)  return this.auth.resolveFileDownloadUrl(fileId);
    return '';
  }

  getAttachmentKind(att: QualityInspectionAttachment): QualityAttachmentKind {
    if (att?.uploading) return 'file';
    return this.getAttachmentKindFromLabel(att?.fileName || att?.fileUrl || att?.fileId || '');
  }

  getAttachmentKindFromLabel(label: string): QualityAttachmentKind {
    const s = String(label ?? '').trim();
    if (this.pdfExtPattern.test(s))   return 'pdf';
    if (this.videoExtPattern.test(s)) return 'video';
    if (this.audioExtPattern.test(s)) return 'audio';
    if (this.imageExtPattern.test(s)) return 'image';
    if (this.spreadsheetExtPattern.test(s)) return 'spreadsheet';
    if (this.textExtPattern.test(s))  return 'text';
    return 'file';
  }

  getPhotoThumbnailSrc(serverUrl: string): string {
    const u = (serverUrl || '').trim();
    if (!u) return '';
    if (/^(blob:|data:)/i.test(u)) return u;
    if (this.isDirectDisplayMediaUrl(u)) return this.normalizeMediaDisplayUrl(u);
    return this.photoPreviewBlobUrls[u] ?? '';
  }

  isPhotoThumbnailReady(serverUrl: string): boolean {
    const u = (serverUrl || '').trim();
    if (!u) return false;
    if (/^(blob:|data:)/i.test(u)) return true;
    if (this.isDirectDisplayMediaUrl(u)) return true;
    return !!this.photoPreviewBlobUrls[u];
  }

  getVideoThumbnailSrc(url: string): string {
    const key = (url || '').trim();
    return key ? (this.videoThumbnailUrls[key] ?? '') : '';
  }

  getVideoPlayableSrc(serverUrl: string): string {
    const u = (serverUrl || '').trim();
    if (!u) return '';
    if (/^(blob:|data:)/i.test(u)) return u;
    if (this.videoPreviewBlobUrls[u]) return this.videoPreviewBlobUrls[u];
    if (this.isDirectDisplayMediaUrl(u)) return this.normalizeMediaDisplayUrl(u);
    return '';
  }

  getAudioPlayableSrc(serverUrl: string): string {
    const u = (serverUrl || '').trim();
    if (!u) return '';
    if (/^(blob:|data:)/i.test(u)) return u;
    if (this.isDirectDisplayMediaUrl(u)) return this.normalizeMediaDisplayUrl(u);
    return this.audioPreviewBlobUrls[u] ?? '';
  }

  seekVideoPreviewFrame(videoEl: EventTarget | null): void {
    const video = videoEl as HTMLVideoElement | null;
    if (!video) return;
    try {
      const duration = Number.isFinite(video.duration) && video.duration > 0 ? video.duration : 0.1;
      video.currentTime = Math.min(0.1, Math.max(0, duration - 0.01));
    } catch { /* browser cannot seek yet */ }
  }

  openAttachmentPreview(att: QualityInspectionAttachment): void {
    if (att?.uploading) return;
    const url  = this.getAttachmentUrl(att);
    if (!url) return;
    const kind = this.getAttachmentKind(att);
    if (kind === 'image') { this.openMediaPreview('PHOTO', url); return; }
    if (kind === 'video') { this.openMediaPreview('VIDEO', url); return; }
    if (kind === 'audio') { this.openMediaPreview('AUDIO', url); return; }
    if (kind === 'pdf')   { this.openMediaPreview('PDF',   url); return; }
    const fileName = String(att?.fileName ?? '').trim() || this.fileNameFromUrl(url);
    void this.openFileContentPreview(url, fileName);
  }

  downloadAttachment(att: QualityInspectionAttachment, event?: Event): void {
    event?.stopPropagation();
    if (att?.uploading) return;
    const sourceUrl = this.getAttachmentUrl(att);
    if (!sourceUrl) return;
    const fileName = String(att?.fileName ?? '').trim() || this.fileNameFromUrl(sourceUrl);
    if (/^(blob:|data:)/i.test(sourceUrl)) {
      this.triggerFileDownload(sourceUrl, fileName);
      return;
    }
    this.auth.getMediaBlobUrl(sourceUrl).then((blobUrl) => {
      if (!blobUrl) {
        this.notify.notify('error', 'Unable to download attachment.');
        return;
      }
      this.triggerFileDownload(blobUrl, fileName);
      setTimeout(() => URL.revokeObjectURL(blobUrl), 15000);
    }).catch(() => this.notify.notify('error', 'Unable to download attachment.'));
  }

  private async openFileContentPreview(sourceUrl: string, fileName: string): Promise<void> {
    this.resetPreviewState();
    this.previewOpen = true;
    this.previewFileName = fileName;
    this.previewLoading = true;
    this.cdr.markForCheck();

    const buf = await this.fetchAttachmentBytes(sourceUrl);
    if (!buf || buf.byteLength > this.textPreviewMaxBytes) {
      this.showUnsupportedPreview(fileName);
      return;
    }

    if (this.isSpreadsheetFile(fileName)) {
      if (this.showSpreadsheetPreview(buf, fileName)) return;
      if (this.showTextPreviewFromBuffer(buf, fileName)) return;
      this.showUnsupportedPreview(fileName);
      return;
    }

    if (this.getAttachmentKindFromLabel(fileName) === 'text' || !this.looksBinary(buf)) {
      if (this.showTextPreviewFromBuffer(buf, fileName)) return;
    }

    this.showUnsupportedPreview(fileName);
  }

  private showSpreadsheetPreview(buf: ArrayBuffer, fileName: string): boolean {
    const table = this.parseSpreadsheetToTable(buf, fileName);
    if (!table) return false;
    this.previewType = 'TABLE';
    this.previewTableHeaders = table.headers;
    this.previewTableRows = table.rows;
    this.previewLoading = false;
    this.cdr.markForCheck();
    return true;
  }

  private showTextPreviewFromBuffer(buf: ArrayBuffer, fileName: string): boolean {
    const text = new TextDecoder('utf-8', { fatal: false }).decode(buf);
    if (!text.trim()) return false;
    this.previewType = 'TEXT';
    this.previewTextContent = this.formatTextPreviewContent(text, fileName);
    this.previewLoading = false;
    this.cdr.markForCheck();
    return true;
  }

  private isSpreadsheetFile(fileName: string): boolean {
    return this.spreadsheetExtPattern.test(String(fileName ?? '').trim());
  }

  private parseSpreadsheetToTable(buf: ArrayBuffer, fileName: string): { headers: string[]; rows: string[][] } | null {
    try {
      const wb = XLSX.read(buf, { type: 'array', raw: false });
      const sheetName = wb.SheetNames[0];
      if (!sheetName) return null;
      const sheet = wb.Sheets[sheetName];
      const data = XLSX.utils.sheet_to_json<(string | number | boolean | null)[]>(sheet, {
        header: 1,
        defval: '',
        blankrows: false
      });
      if (!data.length) return { headers: [], rows: [] };

      const normalized = data.map(row =>
        (Array.isArray(row) ? row : []).map(cell => String(cell ?? '').trim())
      );
      const colCount = normalized.reduce((max, row) => Math.max(max, row.length), 0);
      if (!colCount) return { headers: [], rows: [] };

      const pad = (row: string[]) => {
        const out = [...row];
        while (out.length < colCount) out.push('');
        return out.slice(0, colCount);
      };

      const headers = pad(normalized[0]);
      const rows = normalized.slice(1).map(pad);
      return { headers, rows };
    } catch {
      return null;
    }
  }

  private async fetchAttachmentBytes(serverUrl: string): Promise<ArrayBuffer | null> {
    const u = (serverUrl || '').trim();
    if (!u) return null;

    if (/^(blob:|data:)/i.test(u)) {
      try {
        const resp = await fetch(u);
        const buf = await resp.arrayBuffer();
        return buf.byteLength ? buf : null;
      } catch {
        return null;
      }
    }

    const blobUrl = await this.auth.getMediaBlobUrl(u);
    if (!blobUrl) return null;

    try {
      const resp = await fetch(blobUrl);
      const buf = await resp.arrayBuffer();
      return buf.byteLength ? buf : null;
    } catch {
      return null;
    } finally {
      if (blobUrl !== u) URL.revokeObjectURL(blobUrl);
    }
  }

  private showUnsupportedPreview(fileName: string): void {
    this.previewType = 'FILE';
    this.previewUnsupported = true;
    this.previewFileName = fileName;
    this.previewTextContent = '';
    this.previewLoading = false;
    this.cdr.markForCheck();
  }

  private resetPreviewState(): void {
    this.previewType = null;
    this.previewUrl = '';
    this.previewPdfSrc = null;
    this.previewPdfIframeUrl = null;
    this.previewTextContent = '';
    this.previewTableHeaders = [];
    this.previewTableRows = [];
    this.previewFileName = '';
    this.previewUnsupported = false;
    this.previewLoading = false;
  }

  private formatTextPreviewContent(content: string, fileName: string): string {
    const ext = (fileName.split('.').pop() || '').toLowerCase();
    if (ext === 'json') {
      try { return JSON.stringify(JSON.parse(content), null, 2); } catch { /* keep raw */ }
    }
    return content;
  }

  private looksBinary(buf: ArrayBuffer): boolean {
    const view = new Uint8Array(buf);
    const sample = Math.min(view.length, 8192);
    for (let i = 0; i < sample; i++) {
      if (view[i] === 0) return true;
    }
    return false;
  }

  private triggerFileDownload(href: string, fileName: string): void {
    const anchor = document.createElement('a');
    anchor.href = href;
    anchor.download = fileName;
    anchor.rel = 'noopener';
    document.body.appendChild(anchor);
    anchor.click();
    document.body.removeChild(anchor);
  }

  private fileNameFromUrl(url: string): string {
    const u = String(url ?? '').trim();
    if (!u) return 'attachment';
    try {
      const noQuery = u.split('?')[0].split('#')[0];
      const seg = noQuery.split('/').filter(Boolean).pop();
      if (seg) return decodeURIComponent(seg);
    } catch { /* ignore */ }
    return 'attachment';
  }

  openMediaPreview(type: 'PHOTO' | 'VIDEO' | 'AUDIO' | 'PDF', url: string): void {
    const raw = (url || '').trim();
    if (!raw) return;
    if (type === 'PDF') { void this.openPdfPreview(raw); return; }
    const resolved =
      type === 'PHOTO' ? (this.getPhotoThumbnailSrc(raw) || raw)
      : type === 'VIDEO' ? this.getVideoPlayableSrc(raw)
      : this.getAudioPlayableSrc(raw);
    if ((type === 'VIDEO' || type === 'AUDIO') && !resolved) {
      this.notify.notify('warning', `${type === 'VIDEO' ? 'Video' : 'Audio'} is still loading.`);
      return;
    }
    this.previewPdfSrc = null; this.previewPdfIframeUrl = null;
    this.previewTextContent = ''; this.previewTableHeaders = []; this.previewTableRows = [];
    this.previewFileName = ''; this.previewUnsupported = false;
    this.previewLoading = false;
    this.previewType = type; this.previewUrl = resolved; this.previewOpen = true;
  }

  private async openPdfPreview(raw: string): Promise<void> {
    this.previewOpen = true; this.previewType = 'PDF'; this.previewUrl = '';
    this.previewTextContent = ''; this.previewTableHeaders = []; this.previewTableRows = [];
    this.previewFileName = ''; this.previewUnsupported = false;
    this.previewPdfSrc = null; this.previewPdfIframeUrl = null; this.previewLoading = true;
    this.cdr.markForCheck();

    if (/^(blob:|data:)/i.test(raw)) {
      this.previewPdfSrc = raw; this.previewLoading = false; this.cdr.markForCheck(); return;
    }
    if (this.isDirectDisplayMediaUrl(raw)) {
      this.previewPdfIframeUrl = this.sanitizer.bypassSecurityTrustResourceUrl(this.normalizeMediaDisplayUrl(raw));
      this.previewLoading = false; this.cdr.markForCheck(); return;
    }
    const cached = this.pdfPreviewDataCache[raw];
    if (cached) {
      this.previewPdfSrc = cached; this.previewLoading = false; this.cdr.markForCheck(); return;
    }
    const data = await this.fetchPdfAsUint8Array(raw);
    if (!data) {
      this.previewOpen = false; this.previewType = null; this.previewLoading = false;
      this.notify.notify('error', 'Unable to load PDF preview.'); this.cdr.markForCheck(); return;
    }
    this.pdfPreviewDataCache[raw] = data;
    this.previewPdfSrc = data; this.previewLoading = false; this.cdr.markForCheck();
  }

  private async fetchPdfAsUint8Array(serverUrl: string): Promise<Uint8Array | null> {
    const u = (serverUrl || '').trim();
    if (!u || /^(blob:|data:)/i.test(u) || this.isDirectDisplayMediaUrl(u)) return null;
    const normalized = this.auth.resolveFileDownloadUrl(u);
    if (!normalized) return null;
    const token = localStorage.getItem('asatrax_token') ?? '';
    try {
      const resp = await fetch(normalized, { headers: { channel: 'WEB', Authorization: `Bearer ${token}` } });
      if (!resp.ok) return null;
      const buf = await resp.arrayBuffer();
      return buf.byteLength ? new Uint8Array(buf) : null;
    } catch { return null; }
  }

  closeMediaPreview(): void {
    this.previewOpen = false;
    this.resetPreviewState();
  }

  private normalizeAttachmentUrl(raw: string): string {
    const u = String(raw ?? '').trim();
    if (!u || /^(blob:|data:)/i.test(u)) return u;
    if (this.isDirectDisplayMediaUrl(u)) return this.normalizeMediaDisplayUrl(u);
    return this.auth.resolveFileDownloadUrl(u);
  }

  private isDirectDisplayMediaUrl(url: string): boolean {
    const u = (url || '').trim();
    if (!u || /^(blob:|data:)/i.test(u) || !/^https?:\/\//i.test(u)) return false;
    if (u.includes('/uploads/')) return true;
    const filesDownloadPrefix  = `${this.auth.BASE_URL}/files/download/`;
    const legacyDownloadPrefix = `${this.auth.BASE_URL}/download/`;
    if (u.startsWith(filesDownloadPrefix) || u.startsWith(legacyDownloadPrefix)) return false;
    if (/^\/?download\//i.test(u)) return false;
    try {
      const parsed  = new URL(u);
      const apiBase = new URL(this.auth.BASE_URL);
      return parsed.origin !== apiBase.origin;
    } catch { return false; }
  }

  private normalizeMediaDisplayUrl(url: string): string {
    const u = (url || '').trim();
    if (!u) return '';
    try {
      const parsed = new URL(u);
      parsed.pathname = parsed.pathname.split('/').map(seg => {
        if (!seg) return seg;
        try { return encodeURIComponent(decodeURIComponent(seg)); }
        catch { return encodeURIComponent(seg); }
      }).join('/');
      return parsed.toString();
    } catch { return u; }
  }

  private getAllAttachmentUrlsByKind(kind: QualityAttachmentKind): Set<string> {
    const out = new Set<string>();
    this.attachments.forEach(att => {
      if (att.uploading) return;
      if (this.getAttachmentKind(att) !== kind) return;
      const url = this.getAttachmentUrl(att);
      if (url) out.add(url);
    });
    return out;
  }

  private refreshAttachmentPreviewBlobs(): void {
    this.refreshPhotoPreviewBlobs();
    this.refreshVideoPreviewBlobs();
    this.refreshAudioPreviewBlobs();
    this.refreshPdfPreviewBlobs();
  }

  private clearPhotoPreviewBlobUrls(): void {
    Object.values(this.photoPreviewBlobUrls).forEach(b => URL.revokeObjectURL(b));
    this.photoPreviewBlobUrls = {};
  }
  private clearVideoPreviewBlobUrls(): void {
    Object.values(this.videoPreviewBlobUrls).forEach(b => URL.revokeObjectURL(b));
    this.videoPreviewBlobUrls = {}; this.videoThumbnailUrls = {};
  }
  private clearAudioPreviewBlobUrls(): void {
    Object.values(this.audioPreviewBlobUrls).forEach(b => URL.revokeObjectURL(b));
    this.audioPreviewBlobUrls = {};
  }
  private clearPdfPreviewDataCache(): void  { this.pdfPreviewDataCache = {}; }

  private refreshPhotoPreviewBlobs(): void {
    const active = this.getAllAttachmentUrlsByKind('image');
    Object.keys(this.photoPreviewBlobUrls).forEach(k => {
      if (!active.has(k)) { URL.revokeObjectURL(this.photoPreviewBlobUrls[k]); delete this.photoPreviewBlobUrls[k]; }
    });
    void this.fillPhotoPreviewBlobs(++this.photoBlobLoadSeq, active);
  }

  private async fillPhotoPreviewBlobs(seq: number, active: Set<string>): Promise<void> {
    for (const url of active) {
      if (seq !== this.photoBlobLoadSeq) return;
      if (/^(blob:|data:)/i.test(url) || this.isDirectDisplayMediaUrl(url) || this.photoPreviewBlobUrls[url]) continue;
      const blobUrl = await this.auth.getImageBlobUrl(url);
      if (seq !== this.photoBlobLoadSeq) { if (blobUrl) URL.revokeObjectURL(blobUrl); return; }
      if (blobUrl) { this.photoPreviewBlobUrls[url] = blobUrl; this.cdr.markForCheck(); }
    }
  }

  private refreshVideoPreviewBlobs(): void {
    const active = this.getAllAttachmentUrlsByKind('video');
    Object.keys(this.videoPreviewBlobUrls).forEach(k => {
      if (!active.has(k)) { URL.revokeObjectURL(this.videoPreviewBlobUrls[k]); delete this.videoPreviewBlobUrls[k]; }
    });
    Object.keys(this.videoThumbnailUrls).forEach(k => { if (!active.has(k)) delete this.videoThumbnailUrls[k]; });
    void this.fillVideoPreviewBlobs(++this.videoBlobLoadSeq, active);
  }

  private async fillVideoPreviewBlobs(seq: number, active: Set<string>): Promise<void> {
    for (const url of active) {
      if (seq !== this.videoBlobLoadSeq) return;
      if (this.videoThumbnailUrls[url]) continue;
      const playable = await this.resolveVideoBlobUrl(url, seq);
      if (seq !== this.videoBlobLoadSeq) return;
      if (!playable) continue;
      await this.generateAndStoreVideoThumbnail(url, playable, seq);
    }
  }

  private async resolveVideoBlobUrl(serverUrl: string, seq: number): Promise<string | null> {
    const u = (serverUrl || '').trim();
    if (!u) return null;
    if (/^(blob:|data:)/i.test(u)) return u;
    if (this.videoPreviewBlobUrls[u]) return this.videoPreviewBlobUrls[u];
    const fromUrl = await this.auth.getMediaBlobUrl(u);
    if (seq !== this.videoBlobLoadSeq) { if (fromUrl) URL.revokeObjectURL(fromUrl); return null; }
    if (fromUrl) { this.videoPreviewBlobUrls[u] = fromUrl; return fromUrl; }
    if (this.isDirectDisplayMediaUrl(u)) {
      try {
        const resp = await fetch(this.normalizeMediaDisplayUrl(u));
        if (resp.ok) {
          const blobUrl = URL.createObjectURL(await resp.blob());
          if (seq !== this.videoBlobLoadSeq) { URL.revokeObjectURL(blobUrl); return null; }
          this.videoPreviewBlobUrls[u] = blobUrl; return blobUrl;
        }
      } catch { /* public fetch unavailable */ }
    }
    return null;
  }

  private async generateAndStoreVideoThumbnail(serverUrl: string, playableUrl: string, seq: number): Promise<void> {
    if (!playableUrl || this.videoThumbnailUrls[serverUrl]) return;
    const thumb = await this.generateVideoThumbnail(playableUrl);
    if (seq !== this.videoBlobLoadSeq) return;
    if (thumb) { this.videoThumbnailUrls[serverUrl] = thumb; this.cdr.markForCheck(); }
  }

  private refreshAudioPreviewBlobs(): void {
    const active = this.getAllAttachmentUrlsByKind('audio');
    Object.keys(this.audioPreviewBlobUrls).forEach(k => {
      if (!active.has(k)) { URL.revokeObjectURL(this.audioPreviewBlobUrls[k]); delete this.audioPreviewBlobUrls[k]; }
    });
    void this.fillAudioPreviewBlobs(++this.audioBlobLoadSeq, active);
  }

  private async fillAudioPreviewBlobs(seq: number, active: Set<string>): Promise<void> {
    for (const url of active) {
      if (seq !== this.audioBlobLoadSeq) return;
      if (/^(blob:|data:)/i.test(url) || this.isDirectDisplayMediaUrl(url) || this.audioPreviewBlobUrls[url]) continue;
      const blobUrl = await this.auth.getMediaBlobUrl(url);
      if (seq !== this.audioBlobLoadSeq) { if (blobUrl) URL.revokeObjectURL(blobUrl); return; }
      if (blobUrl) { this.audioPreviewBlobUrls[url] = blobUrl; this.cdr.markForCheck(); }
    }
  }

  private refreshPdfPreviewBlobs(): void {
    const active = this.getAllAttachmentUrlsByKind('pdf');
    Object.keys(this.pdfPreviewDataCache).forEach(k => { if (!active.has(k)) delete this.pdfPreviewDataCache[k]; });
    void this.fillPdfPreviewData(++this.pdfBlobLoadSeq, active);
  }

  private async fillPdfPreviewData(seq: number, active: Set<string>): Promise<void> {
    for (const url of active) {
      if (seq !== this.pdfBlobLoadSeq) return;
      if (/^(blob:|data:)/i.test(url) || this.isDirectDisplayMediaUrl(url) || this.pdfPreviewDataCache[url]) continue;
      const data = await this.fetchPdfAsUint8Array(url);
      if (seq !== this.pdfBlobLoadSeq) return;
      if (data) { this.pdfPreviewDataCache[url] = data; this.cdr.markForCheck(); }
    }
  }

  private generateVideoThumbnail(url: string, seekSeconds = 0.1): Promise<string | null> {
    return new Promise((resolve) => {
      const video = document.createElement('video');
      video.preload = 'auto'; video.muted = true; video.playsInline = true;
      if (/^https?:\/\//i.test(url)) video.crossOrigin = 'anonymous';
      let settled = false, seekStarted = false, captureScheduled = false;
      const timeoutId = window.setTimeout(() => done(null), 20000);
      const done = (value: string | null) => {
        if (settled) return; settled = true;
        window.clearTimeout(timeoutId); video.pause();
        video.removeAttribute('src'); video.load(); resolve(value);
      };
      const captureFrame = () => {
        if (captureScheduled) return; captureScheduled = true;
        window.setTimeout(() => {
          try {
            const w = video.videoWidth, h = video.videoHeight;
            if (!w || !h) return done(null);
            const canvas = document.createElement('canvas');
            canvas.width = w; canvas.height = h;
            const ctx = canvas.getContext('2d');
            if (!ctx) return done(null);
            ctx.drawImage(video, 0, 0, w, h);
            done(canvas.toDataURL('image/jpeg', 0.85));
          } catch { done(null); }
        }, 50);
      };
      const seekToFrame = () => {
        if (seekStarted) return; seekStarted = true;
        const duration = Number.isFinite(video.duration) && video.duration > 0 ? video.duration : null;
        const target = duration == null ? seekSeconds : Math.min(seekSeconds, Math.max(0, duration - 0.01));
        const onSeeked = () => { video.removeEventListener('seeked', onSeeked); captureFrame(); };
        video.addEventListener('seeked', onSeeked);
        window.setTimeout(() => { if (!settled) captureFrame(); }, 1200);
        try {
          if (Math.abs(video.currentTime - target) < 0.001) captureFrame();
          else video.currentTime = target;
        } catch { captureFrame(); }
      };
      video.addEventListener('error', () => done(null), { once: true });
      video.addEventListener('loadeddata', () => seekToFrame(), { once: true });
      video.addEventListener('loadedmetadata', () => {
        if (video.readyState >= HTMLMediaElement.HAVE_CURRENT_DATA) seekToFrame();
      }, { once: true });
      video.src = url; video.load();
    });
  }

  // ── Modal open / close ─────────────────────────────────────────────────────

  openNew(): void {
    this.editMode = false; this.viewMode = false; this.selectedData = {};
    this.checkpointRows = []; this.grnProducts = []; this.unmappedProducts = [];
    this.attachments = []; this.summaryRows = [];
    this.clearSummaryQtyDrafts(); this.activeTab = 'checkpoints';
    if (this.fileInput) this.fileInput.nativeElement.value = '';

    this.inspectionForm.get('postingDate')?.enable({ emitEvent: false });
    this.inspectionForm.get('documentDate')?.enable({ emitEvent: false });

    this.inspectionForm.reset({
      postingDate: this.getNowDateTimeLocal(), documentType: 'grn',
      grNumber: null, products: [], documentNumber: '', qcCheckerId: null
    });
    this.inspectionForm.get('documentNumber')?.disable({ emitEvent: false });
    this.inspectionForm.get('products')?.disable({ emitEvent: false });

    const grCtrl = this.inspectionForm.get('grNumber');
    grCtrl?.enable({ emitEvent: false });
    grCtrl?.setValidators([Validators.required]);
    grCtrl?.updateValueAndValidity({ emitEvent: false });

    this.showModal();
    this.loadDocumentNumber();
    this.loadGrNumbers();
    this.loadProductionNumbers();
  }

  openEdit(item: QualityInspection): void {
    if (!item || item.id == null) return;
    this.beginModalSession('edit', item);
    this.loadInspectionDetailForModal(item);
  }

  openView(item: QualityInspection): void {
    if (!item || item.id == null) return;
    this.beginModalSession('view', item);
    this.loadInspectionDetailForModal(item);
  }

  private beginModalSession(mode: 'view' | 'edit', item: QualityInspection): void {
    this.closeMediaPreview();
    this.clearPhotoPreviewBlobUrls(); this.clearVideoPreviewBlobUrls();
    this.clearAudioPreviewBlobUrls(); this.clearPdfPreviewDataCache();
    this.viewMode = mode === 'view'; this.editMode = mode === 'edit';
    this.selectedData = item;
    this.checkpointRows = []; this.attachments = [];
    this.grnProducts = []; this.unmappedProducts = []; this.summaryRows = [];
    this.clearSummaryQtyDrafts(); this.activeTab = 'checkpoints';
    this.inspectionForm.reset(undefined, { emitEvent: false });
    ['documentNumber','products','postingDate','documentDate'].forEach(c =>
      this.inspectionForm.get(c)?.disable({ emitEvent: false }));
    const grCtrl = this.inspectionForm.get('grNumber');
    grCtrl?.clearValidators(); grCtrl?.disable({ emitEvent: false });
    grCtrl?.updateValueAndValidity({ emitEvent: false });
  }

  private loadInspectionDetailForModal(item: QualityInspection): void {
    const hasListDetail = Array.isArray(item.checkpoints) || Array.isArray(item.attachementFile);
    if (hasListDetail) { this.applyInspectionDetailToModal(item); this.showModal(); return; }

    this.checkpointLoading = true; this.summaryLoading = true;
    this.auth.queryService('quality-checking-response/' + item.id)
      .then((res: any) => {
        if (res) { this.applyInspectionDetailToModal(res); this.showModal(); }
        else this.notify.notify('error', 'Could not load inspection details');
      })
      .catch(() => this.notify.notify('error', 'Error loading inspection details'))
      .finally(() => { this.checkpointLoading = false; this.summaryLoading = false; });
  }

  private mapApiCheckpointRows(checkpoints: any[]): CheckpointRow[] {
    if (!Array.isArray(checkpoints)) return [];
    return checkpoints.map((cp: any) => {
      const reading    = cp.reading != null && cp.reading !== '' ? Number(cp.reading) : null;
      const remarks    = cp.remarks != null ? String(cp.remarks) : '';
      const verdictRaw = cp.verdict != null ? String(cp.verdict) : '';
      const verdict    = verdictRaw === 'Pass' || verdictRaw === 'Fail' ? verdictRaw
                         : verdictRaw.toLowerCase() === 'pass' ? 'Pass'
                         : verdictRaw.toLowerCase() === 'fail' ? 'Fail' : null;
      return {
        id: cp.id, productCode: cp.productCode ?? '', checkPoint: cp.cpCode ?? cp.cpName ?? '',
        inspectionType: cp.inspectionType ?? '', floorValue: cp.floorValue,
        standardValue: cp.standardValue, ceilingValue: cp.ceilingValue, unit: cp.unit ?? '',
        reading: reading != null && !isNaN(reading) ? reading : null,
        verdict: verdict as 'Pass' | 'Fail' | null, remarks, remark: remarks || null, status: 'Active'
      };
    });
  }

  private setGrnProductsFromCheckpoints(rows: CheckpointRow[]): void {
    const codes = [...new Set(rows.map(r => r.productCode).filter(Boolean))];
    this.grnProducts = codes.map(code => ({ productCode: code, productName: this.getProductName(code) }));
    this.inspectionForm.get('products')?.setValue(codes, { emitEvent: false });
  }

  private applyInspectionDetailToModal(res: any): void {
    if (!res) return;
    const rows = this.mapApiCheckpointRows(res.checkpoints);
    this.checkpointRows = rows;
    this.setGrnProductsFromCheckpoints(rows);
    this.attachments = this.normalizeAttachments(res.attachementFile);
    this.refreshAttachmentPreviewBlobs();

    if (Array.isArray(res.inventoryTrackingDetails)) {
      this.clearSummaryQtyDrafts();
      this.summaryRows = res.inventoryTrackingDetails.map((row: any) => ({
        ...row,
        acceptedQty:   typeof row.acceptedQty === 'string' ? parseFloat(row.acceptedQty) : (row.acceptedQty ?? 0),
        rejectedQty:   typeof row.rejectedQty === 'string' ? parseFloat(row.rejectedQty) : (row.rejectedQty ?? 0),
        quarantineQty: typeof row.quarantineQty === 'string' ? parseFloat(row.quarantineQty) : (row.quarantineQty ?? 0)
      }));
    }

    this.inspectionForm.patchValue({
      postingDate:    this.toDateTimeLocal(res.postingDate),
      documentDate:   this.toDateOnly(res.documentDate),
      documentType:   res.documentType ?? 'grn',
      documentNumber: res.documentNumber ?? '',
grNumber:
  res.docNum
    ? `${res.docNum}${res.cardName ? ` - ${res.cardName}` : ''}`
    : (res.cardName || null),      qcCheckerId:    res.qcCheckerId ?? null
    }, { emitEvent: false });
  }

  private deriveProductCodesFromCheckpoints(checkpoints: any[] | undefined): string[] {
    if (!Array.isArray(checkpoints)) return [];
    return [...new Set(checkpoints.map((cp: any) => cp?.productCode).filter((c: string) => !!c))];
  }

  closeModal(): void {
    this.closeMediaPreview();
    this.clearPhotoPreviewBlobUrls(); this.clearVideoPreviewBlobUrls();
    this.clearAudioPreviewBlobUrls(); this.clearPdfPreviewDataCache();
    this.editMode = false; this.viewMode = false; this.selectedData = {};
    this.checkpointRows = []; this.grnProducts = []; this.unmappedProducts = [];
    this.attachments = []; this.summaryRows = [];
    this.clearSummaryQtyDrafts(); this.activeTab = 'checkpoints';
    if (this.fileInput) this.fileInput.nativeElement.value = '';

    this.inspectionForm.reset({ products: [], documentType: 'grn', grNumber: null });
    ['documentNumber','products','postingDate','documentDate'].forEach(c =>
      this.inspectionForm.get(c)?.disable({ emitEvent: false }));
    const grCtrl = this.inspectionForm.get('grNumber');
    grCtrl?.clearValidators(); grCtrl?.updateValueAndValidity({ emitEvent: false });
    this.hideModal();
  }

  private showModal(): void {
    const mdW  = document.getElementById('qualityInspectionModal');
    document.getElementsByTagName('body')[0].classList.add('modal-open');
    mdW?.classList.remove('hide'); mdW?.classList.add('show');
  }

  private hideModal(): void {
    const mdW  = document.getElementById('qualityInspectionModal');
    document.getElementsByTagName('body')[0].classList.remove('modal-open');
    mdW?.classList.remove('show'); mdW?.classList.add('hide');
  }

  // ── Save ───────────────────────────────────────────────────────────────────

  saveForm(): void {
    if (!this.inspectionForm.valid) {
      Object.keys(this.inspectionForm.controls).forEach(field => {
        const ctrl = this.inspectionForm.get(field);
        if (ctrl instanceof FormControl) ctrl.markAsTouched({ onlySelf: true });
      });
      return;
    }

    const raw            = this.inspectionForm.getRawValue();
    const documentType    = raw.documentType || 'grn';
    const documentNumber = this.inspectionForm.get('documentNumber')?.value || this.docNumber || '';

    // ── Guard 1: unmapped products block submit ────────────────────────────
    if (!this.editMode && this.hasUnmappedProducts()) {
      const codes = this.unmappedProducts.map(p => p.productCode).join(', ');
      this.notify.notify('error',
        `Cannot submit: ${this.unmappedProducts.length} product(s) have no checkpoint rules configured (${codes}). ` +
        `Please set up rules before submitting.`
      );
      this.activeTab = 'checkpoints';
      return;
    }

    // ── Guard 2: checkpoint readings required ─────────────────────────────
    if (!this.checkpointRows.length) {
      this.notify.notify('error', 'No checkpoints found for selected GR Number.');
      this.activeTab = 'checkpoints';
      return;
    }
    const invalidCp = this.checkpointRows.find(r => r.reading == null || r.verdict == null);
    if (invalidCp) {
      this.notify.notify('error', 'Please enter a Reading for all checkpoints before submitting.');
      this.activeTab = 'checkpoints';
      return;
    }

    // ── Guard 3: item summary qty must balance ────────────────────────────
    if (this.summaryRows.length > 0 && this.hasSummaryValidationErrors()) {
      this.notify.notify('error',
        'Item Summary: Accepted + Rejected + Quarantine Qty must equal Inspection Qty for each item.'
      );
      this.activeTab = 'item-summary';
      return;
    }

    // ── Guard 4: wait for file uploads ─────────────────────────────────────
    if (this.hasUploadingInProgress) {
      this.notify.notify('warning', 'Please wait — file upload in progress.');
      this.activeTab = 'attachments';
      return;
    }

    const checkpoints = this.checkpointRows.map(r => ({
      productCode: r.productCode, cpCode: r.checkPoint, cpName: r.checkPoint,
      inspectionType: r.inspectionType, floorValue: r.floorValue,
      standardValue: r.standardValue, ceilingValue: r.ceilingValue,
      unit: r.unit, reading: r.reading, verdict: r.verdict, remarks: r.remarks
    }));

    const inventoryTrackingDetails = this.summaryRows.map(r => ({
      id: r.id, itemCode: r.itemCode, trackingNumber: r.trackingNumber,
      trackingType: r.trackingType, quantity: r.quantity,
      acceptedQty: r.acceptedQty, rejectedQty: r.rejectedQty, quarantineQty: r.quarantineQty,
      baseType: r.baseType, baseEntry: r.baseEntry
    }));

    const formData = new FormData();

    if (!this.editMode) {
      const grRaw    = raw.grNumber;
      const grNumber = String(
        (typeof grRaw === 'object' && grRaw !== null) ? grRaw.grNumber ?? '' : grRaw ?? ''
      ).trim();
      if (!grNumber) { this.notify.notify('error', 'GR Number is required.'); return; }

      const payload = {
        postingDate:    this.toApiDateTime(raw.postingDate),
        documentDate:   this.toApiDateTime(raw.documentDate),
        documentType, grNumber, documentNumber,
        checkpoints, inventoryTrackingDetails,
        attachementFile: this.buildAttachmentPayload(),
        totalAcceptedQty:   String(this.getTotalAccepted()),
        totalRejectedQty:   String(this.getTotalRejected()),
        totalQuarantineQty: String(this.getTotalQuarantine())
      };
      formData.append('data', JSON.stringify(payload));

      this.auth.UPLOAD('quality-checking-response/UploadInspection', formData).then((res: any) => {
        if (!this.isApiSuccess(res)) { this.notify.notify('error', this.getErrorMessage(res, 'Create failed')); return; }
        this.notify.notify('success', res?.message || 'Inspection created');
        this.closeModal(); this.loadInspections(); this.loadInspectionCount(); this.loadDocumentNumber();
      }).catch(() => this.notify.notify('error', 'Error creating inspection'));

    } else {
      const payload = {
        id: this.selectedData.id,
        postingDate:    this.toApiDateTime(raw.postingDate),
        documentDate:   this.toApiDateTime(raw.documentDate),
        documentType:   raw.documentType || this.selectedData.documentType || 'grn',
        grNumber: raw.grNumber || '',
        documentNumber: documentNumber || '',
        checkpoints, inventoryTrackingDetails,
        attachementFile: this.buildAttachmentPayload(),
        totalAcceptedQty:   String(this.getTotalAccepted()),
        totalRejectedQty:   String(this.getTotalRejected()),
        totalQuarantineQty: String(this.getTotalQuarantine())
      };
      formData.append('data', JSON.stringify(payload));

      this.auth.UPDATE_UPLOAD('quality-checking-response/UploadInspection/' + this.selectedData.id, formData)
        .then((res: any) => {
          if (this.isApiSuccess(res)) {
            this.notify.notify('success', 'Inspection updated');
            this.closeModal(); this.loadInspections(); this.loadInspectionCount();
          } else {
            this.notify.notify('error', this.getErrorMessage(res, 'Update failed'));
            this.closeModal();
          }
        }).catch(() => this.notify.notify('error', 'Error updating inspection'));
    }
  }

  // ── Load inspections ───────────────────────────────────────────────────────

  loadInspections(): void {
    this.loading = true;
    const payload = {
      page: this.currentPage - 1, size: this.pageSize,
      search: this.searchText || '', startDate: this.startDate || '',
      endDate: this.endDate || ''
      // documentType intentionally omitted — list shows both GRN and Production
    };
    this.auth.createService('quality-checking-response/page', payload).then((data: any) => {
      if (data) {
        this.inspections = (data.content || []).map((row: any) => ({
          ...row,
          documentType: row.documentType ?? 'grn',
          products: row.products?.length
            ? row.products
            : this.deriveProductCodesFromCheckpoints(row.checkpoints)
        }));
        this.totalItems = data.totalElements || 0;
      } else {
        this.inspections = []; this.totalItems = 0;
      }
      this.loading = false;
    }).catch(() => { this.inspections = []; this.totalItems = 0; this.loading = false; });
  }

  loadInspectionCount(): void {
    this.auth.queryService('quality-checking-response/count', {})
      .then((data: any) => { this.count = data; })
      .catch(() => { this.count = null; });
  }

  // ── Filters ────────────────────────────────────────────────────────────────

  onSearch(): void {
    if (this._searchDebounce) clearTimeout(this._searchDebounce);
    this._searchDebounce = setTimeout(() => { this.currentPage = 1; this.loadInspections(); }, 400);
  }

  onFilterChange(): void { this.currentPage = 1; this.loadInspections(); }

  clearFilters(): void {
    this.searchText = ''; this.startDate = this.getDateStringDaysAgo(30);
    this.endDate = this.getTodayString(); this.currentPage = 1; this.loadInspections();
  }

  get hasActiveFilters(): boolean { return !!(this.searchText || this.startDate || this.endDate); }

  // ── Pagination ─────────────────────────────────────────────────────────────

  get totalPages(): number { return Math.ceil(this.totalItems / this.pageSize) || 1; }

  get paginationRangeText(): string {
    const start = this.totalItems === 0 ? 0 : (this.currentPage - 1) * this.pageSize + 1;
    const end   = Math.min(this.currentPage * this.pageSize, this.totalItems);
    return `Showing ${start}–${end} of ${this.totalItems}`;
  }

  changePage(page: number): void {
    if (page < 1 || page > this.totalPages) return;
    this.currentPage = page; this.loadInspections();
  }

  // ── Delete ─────────────────────────────────────────────────────────────────

  openDelete(item: QualityInspection, content: any): void {
    if (!item || item.id == null) return;
    this.deleting = false; this.rowToDelete = item;
    this.modal.open(content, { ariaLabelledBy: 'modal-basic-title', size: 'sm', backdrop: 'static' });
  }

  deleteRow(): void {
    const id = this.rowToDelete?.id;
    if (id == null) return;
    this.deleting = true;
    this.auth.deleteService('quality-checking-response', id).then((res: any) => {
      this.deleting = false;
      if (this.isApiSuccess(res) || this.isDeleteSuccess(res)) {
        this.notify.notify('success', 'Inspection deleted');
        this.rowToDelete = null; this.modal.dismissAll();
        if (this.inspections.length === 1 && this.currentPage > 1) this.currentPage--;
        this.loadInspections(); this.loadInspectionCount();
        this.loadGrNumbers();
      } else {
        this.notify.notify('error', this.getErrorMessage(res, 'Delete failed'));
        this.rowToDelete = null; this.modal.dismissAll();
      }
    }).catch(() => {
      this.deleting = false; this.rowToDelete = null;
      this.notify.notify('error', 'Error deleting inspection'); this.modal.dismissAll();
    });
  }


exportInspections(): void {


  const payload = {
      page: this.currentPage - 1, size: this.pageSize,
      search: this.searchText || '', startDate: this.startDate || '',
      endDate: this.endDate || ''
    };

 this.auth.exportService('quality-checking-response/export', payload)
    .then((blob: Blob) => {
      const today    = new Date().toISOString().slice(0, 10);
      const filename = `Quality_Checking_Report_${today}.xlsx`;
      const url      = URL.createObjectURL(blob);
      const a        = document.createElement('a');
      a.href         = url;
      a.download     = filename;
      document.body.appendChild(a);
      a.click();
      document.body.removeChild(a);
      URL.revokeObjectURL(url);
      this.notify.notify('success', 'Export downloaded successfully.');
    })
    .catch((err: any) => {
      const msg = err?.message || 'Export failed. Please try again.';
      this.notify.notify('error', msg);
    });
}




// ── Component property ────────────────────────────────────────────────────
// isExporting = false;
  refreshPage(): void { this.loadInspections(); this.loadInspectionCount(); }

  // ── Display helpers ────────────────────────────────────────────────────────

  docTypeBadgeClass(type: string | undefined): string {
    if (type === 'production') return 'badge-production';
    if (type === 'customer_return') return 'badge-return';
    return 'badge-grn';
  }

  docTypeIcon(type: string | undefined): string {
    if (type === 'production') return 'fa-industry';
    if (type === 'customer_return') return 'fa-undo';
    return 'fa-truck';
  }

  docTypeLabel(type: string | undefined): string {
    if (type === 'production') return 'Production';
    if (type === 'customer_return') return 'Return';
    return 'GRN';
  }

  getCheckerName(userId: string): string {
    const c = this.qcCheckers.find(q => q.userId === userId);
    return c ? c.username : userId || '—';
  }

  getProductName(code: string): string {
    const p = this.products.find(x => x.productCode === code);
    return p?.productName || code || '—';
  }

  formatDateTime(value: string | null | undefined): string {
    if (!value) return '—';
    try {
      return new Date(value).toLocaleString('en-IN', {
        day: '2-digit', month: 'short', year: 'numeric',
        hour: '2-digit', minute: '2-digit', hour12: true
      });
    } catch { return value; }
  }

  // ── Date helpers ───────────────────────────────────────────────────────────

  private getNowDateTimeLocal(): string {
    const now = new Date(), pad = (n: number) => String(n).padStart(2, '0');
    return `${now.getFullYear()}-${pad(now.getMonth()+1)}-${pad(now.getDate())}T${pad(now.getHours())}:${pad(now.getMinutes())}`;
  }

  private toDateTimeLocal(value: string | null | undefined): string {
    if (!value) return '';
    try {
      const d = new Date(value), pad = (n: number) => String(n).padStart(2, '0');
      return `${d.getFullYear()}-${pad(d.getMonth()+1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
    } catch { return ''; }
  }

  toApiDateTime(value: string | null | undefined): string {
    if (!value) return '';
    try {
      const d = new Date(value), pad = (n: number) => String(n).padStart(2, '0');
      return `${d.getFullYear()}-${pad(d.getMonth()+1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`;
    } catch { return value ?? ''; }
  }

  public getTodayString(): string { return new Date().toISOString().split('T')[0]; }

  private getDateStringDaysAgo(days: number): string {
    const d = new Date(); d.setDate(d.getDate() - days);
    return d.toISOString().split('T')[0];
  }

  // ── Response helpers ───────────────────────────────────────────────────────

  private isApiSuccess(res: any): boolean {
    if (res == null) return false;
    const code = res?.code;
    if (code !== undefined && code !== null)
      return code === '0000' || code === 0 || code === '200' || code === 200;
    if (res?.success === true) return true;
    if (res?.error || res?.errors) return false;
    return !!(res?.id);
  }

  private isDeleteSuccess(res: any): boolean {
    if (res == null || res === '') return true;
    if (typeof res === 'object' && !Object.keys(res).length) return true;
    return false;
  }

  private getErrorMessage(res: any, fallback: string): string {
    return res?.message || res?.error || res?.details || fallback;
  }

  private normalizeDocNumber(res: any): string {
    if (typeof res === 'string') return res;
    return res?.documentNumber ?? res?.docNumber ?? res?.data ?? res?.value ?? '';
  }

  loadDocumentNumber(): Promise<string> {
    const ctrl = this.inspectionForm.get('documentNumber');
    ctrl?.disable({ emitEvent: false });
    this.docNumberLoading = true;
    return this.auth.queryServiceText('quality-checking-response/doc-number')
      .then((res: any) => {
        const next = this.normalizeDocNumber(res);
        this.docNumber = next; ctrl?.setValue(next, { emitEvent: false }); return next;
      })
      .catch(() => this.docNumber || '')
      .finally(() => { this.docNumberLoading = false; ctrl?.disable({ emitEvent: false }); });
  }



  get grNumberDisplayValue(): string {
    const grNumber = this.inspectionForm.get('grNumber')?.value;
    this.selectedGrNumber = grNumber;
    if (!grNumber) return '';
    const combined = [...this.grNumbers, ...this.productionNumbers];
    const gr = combined.find(g => String(g.grNumber) === String(grNumber));
    if('production' === this.inspectionForm.get('documentType')?.value) {
      const prod = this.productionNumbers.find(p => String(p.docNum) === String(grNumber));
      return prod ? `${prod.productionNo} - ${prod.cardName || ''}` : String(grNumber);
    }else{
      const gr = this.grNumbers.find(g => String(g.docNum) === String(grNumber));
      return gr ? `${gr.docNum} - ${gr.cardName || ''}` : String(grNumber);
    }

  }

  private toDateOnly(value: string | null | undefined): string {
    if (!value) return '';
    try {
      const d = new Date(value), pad = (n: number) => String(n).padStart(2, '0');
      return `${d.getFullYear()}-${pad(d.getMonth()+1)}-${pad(d.getDate())}`;
    } catch { return ''; }
  }



openQualityTransfer(): void {
  const docEntry = this.selectedGrNumber;
  if (!docEntry) {
    this.notify.notify('warning', 'No inspection selected for transfer.');
    return;
  }

  this.isTransferring = true;

  this.auth.queryService(`quality-checking-response/qc/transfer/${docEntry}`, {})
    .then((res: any) => {
      this.transferResultCode    = res?.code ?? '';
      this.transferResultMessage = res?.message ?? '';
      this.transferLogs          = Array.isArray(res?.data) ? res.data : [];

      this.openTransferResultPopup();

      if (this.isApiSuccess(res)) {
        this.loadInspections();
        this.loadInspectionCount();
      }
    })
    .catch((err: any) => {
      const msg = err?.error?.message || err?.message || 'An unexpected error occurred during Quality Transfer.';
      this.transferResultCode    = '9999';
      this.transferResultMessage = msg;
      this.transferLogs          = [];
      this.openTransferResultPopup();
    })
    .finally(() => { this.isTransferring = false; });
}

openTransferResultPopup(): void { this.transferResultOpen = true; }

closeTransferResultPopup(): void {
  this.transferResultOpen = false;
  this.expandedLogIndex = null;
  this.closeModal();
}

toggleLogDetail(index: number): void {
  this.expandedLogIndex = this.expandedLogIndex === index ? null : index;
}

get succeededLogs(): StockTransferLog[] { return this.transferLogs.filter(l => l.status === 'SUCCESS'); }
get failedLogs(): StockTransferLog[]    { return this.transferLogs.filter(l => l.status !== 'SUCCESS'); }

formatJson(value: string | undefined): string {
  if (!value) return '—';
  try { return JSON.stringify(JSON.parse(value), null, 2); }
  catch { return value; }
}

/** Flattens a JSON payload's top-level scalar fields into a readable key/value
 *  list — skips null/empty values and nested objects/arrays (shown separately
 *  via formatJsonLines / rendered as their own block) so the SAP StockTransfer
 *  request/response isn't dumped as a giant raw blob. */
formatJsonRows(value: string | undefined): { key: string; value: string }[] {
  if (!value) return [];
  let parsed: any;
  try { parsed = JSON.parse(value); } catch { return []; }
  if (!parsed || typeof parsed !== 'object') return [];

  return Object.keys(parsed)
    .filter(key => {
      const v = parsed[key];
      if (v === null || v === undefined || v === '') return false;
      if (Array.isArray(v)) return false;
      return typeof v !== 'object';
    })
    .map(key => ({ key, value: String(parsed[key]) }));
}

/** Extracts the StockTransferLines array (the actual transacted items) from a
 *  SAP StockTransfer request/response payload, if present. */
formatJsonLines(value: string | undefined): Array<Record<string, any>> {
  if (!value) return [];
  try {
    const parsed = JSON.parse(value);
    return Array.isArray(parsed?.StockTransferLines) ? parsed.StockTransferLines : [];
  } catch { return []; }
}

/** Non-null scalar columns to show for a StockTransferLines table — SAP's line
 *  objects carry ~40 fields (mostly null placeholders), so only surface columns
 *  populated on at least one line, unioned across all lines for a consistent
 *  header/body, rather than dumping every column. */
lineTableColumns(lines: Array<Record<string, any>>): string[] {
  if (!lines?.length) return [];
  const cols = new Set<string>();
  lines.forEach(line => {
    Object.keys(line).forEach(key => {
      const v = line[key];
      if (v === null || v === undefined || v === '') return;
      if (Array.isArray(v)) return;
      if (typeof v === 'object') return;
      cols.add(key);
    });
  });
  return Array.from(cols);
}


// ── PDF Download (row-level, only for Completed status) ────────────────────

// Remove this line:
// private readonly companyLogoBase64: string = '';



private async loadCompanyLogo(): Promise<string | null> {
  if (this.companyLogoBase64) return this.companyLogoBase64; // cache after first load
  try {
    const response = await fetch('assets/al-maha-logo.png');
    const blob = await response.blob();
    return new Promise((resolve) => {
      const reader = new FileReader();
      reader.onloadend = () => {
        this.companyLogoBase64 = reader.result as string;
        resolve(this.companyLogoBase64);
      };
      reader.onerror = () => resolve(null);
      reader.readAsDataURL(blob);
    });
  } catch {
    return null;
  }
}

  downloadInspectionPdf(item: any, event?: Event): void {
     if (!item || item.id == null) return;
      this.generateInspectionPdf(item);
  }


  async generateInspectionPdf(data: any): Promise<void> {
   try {
    const doc = new jsPDF({ orientation: 'landscape', unit: 'pt', format: 'a4' });
    const pageWidth = doc.internal.pageSize.getWidth();

    const GREEN_HEADER: [number, number, number]  = [169, 208, 142];
    const AMBER_HEADER: [number, number, number]  = [255, 192, 0];
    const LABEL_COLOR:  [number, number, number]  = [150, 108, 60]; // warm brown label color

    let cursorY = 30;

    // ── Company Logo (top-left) ─────────────────────────────────────────
    const logo = await this.loadCompanyLogo();
    if (logo) {
      try {
        doc.addImage(logo, 'PNG', 40, cursorY, 90, 41.9);
      } catch { /* ignore malformed/missing logo */ }
    }

    // ── Centered report title ───────────────────────────────────────────
    doc.setFontSize(16);
    doc.setFont('helvetica', 'bold');
    doc.text('CERTIFICATE OF ANALYSIS', pageWidth / 2, cursorY + 20, { align: 'center' });

    // ── "Generated" timestamp — top-right corner of the header ──────────
    doc.setFontSize(9);
    doc.setFont('helvetica', 'normal');
    doc.text(`Generated: ${new Date().toLocaleString('en-IN')}`, pageWidth - 40, cursorY + 4, { align: 'right' });

    cursorY += 60;

    // ── QC Number / GR Number / Posting Date / Document Date / Supplier ──
    // 2-column label/value grid, no border lines — matches the design spec.
    autoTable(doc, {
      startY: cursorY,
      theme: 'plain',
      styles: { fontSize: 10, cellPadding: { top: 4, bottom: 4, left: 0, right: 8 } },
      columnStyles: {
        0: { cellWidth: 110, fontStyle: 'bold', textColor: LABEL_COLOR },
        1: { cellWidth: 200 },
        2: { cellWidth: 110, fontStyle: 'bold', textColor: LABEL_COLOR },
        3: { cellWidth: 200 },
      },
      body: [
        ['QC Number',    data.documentNumber ?? '—',        'GR Number',      data.docNum ?? '—'],
        ['Posting Date', this.formatDateTime(data.postingDate), 'Document Date', this.formatDateTime(data.documentDate)],
        ['Supplier',     data.cardName ?? '—',              '',               ''],
      ],
    });
    cursorY = (doc as any).lastAutoTable.finalY + 24;

      // ══════════════════════════════════════════════════════════════════
      // Section 1 — Item Summary Report
      // ══════════════════════════════════════════════════════════════════
      doc.setFontSize(12);
      doc.setFont('helvetica', 'bold');
      doc.text('Item Summary Report', 40, cursorY);
      cursorY += 8;

      const inventory: any[] = Array.isArray(data.inventoryTrackingDetails) ? data.inventoryTrackingDetails : [];

      autoTable(doc, {
        startY: cursorY,
        head: [['S.No', 'Item Code', 'Item Name', 'Tracking Number', 'Tracking Type',
                'Inspection Qty', 'Accepted Qty', 'Rejected Qty', 'Quarantine Qty']],
        body: inventory.map((r, i) => [
          i + 1, r.itemCode ?? '', r.itemDescription ?? '', r.trackingNumber ?? '',
          r.trackingType ?? '', r.quantity ?? '', r.acceptedQty ?? '', r.rejectedQty ?? '', r.quarantineQty ?? ''
        ]),
        styles: { fontSize: 8, cellPadding: 4 },
        headStyles: { fillColor: GREEN_HEADER, textColor: 20, fontStyle: 'bold' },
        foot: [[
          { content: 'Totals', colSpan: 5, styles: { fontStyle: 'bold', fillColor: AMBER_HEADER } },
          { content: String(data.totalAcceptedQty ?? this.sumField(inventory, 'quantity')), styles: { fillColor: AMBER_HEADER } },
          { content: String(data.totalAcceptedQty ?? this.sumField(inventory, 'acceptedQty')), styles: { fillColor: AMBER_HEADER } },
          { content: String(data.totalRejectedQty ?? this.sumField(inventory, 'rejectedQty')), styles: { fillColor: AMBER_HEADER } },
          { content: String(data.totalQuarantineQty ?? this.sumField(inventory, 'quarantineQty')), styles: { fillColor: AMBER_HEADER } },
        ]],
        footStyles: { fontSize: 8, fontStyle: 'bold' },
      });
      cursorY = (doc as any).lastAutoTable.finalY + 26;

      // ══════════════════════════════════════════════════════════════════
      // Section 2 — Checkpoint Report
      // ══════════════════════════════════════════════════════════════════
      if (cursorY > 480) { doc.addPage(); cursorY = 40; }

      doc.setFontSize(12);
      doc.setFont('helvetica', 'bold');
      doc.text('Checkpoint Report', 40, cursorY);
      cursorY += 8;

      const checkpoints: any[] = Array.isArray(data.checkpoints) ? data.checkpoints : [];

      autoTable(doc, {
        startY: cursorY,
        head: [['S.No', 'Item Code', 'Checkpoint', 'Type', 'Floor', 'Standard', 'Ceiling', 'Reading', 'Unit', 'Verdict']],
        body: checkpoints.map((cp, i) => [
          i + 1, cp.productCode ?? '', cp.cpCode ?? cp.cpName ?? '', cp.inspectionType ?? '',
          cp.floorValue ?? '', cp.standardValue ?? '', cp.ceilingValue ?? '',
          cp.reading ?? '', cp.unit ?? '', cp.verdict ?? '—'
        ]),
        styles: { fontSize: 8, cellPadding: 4 },
        headStyles: { fillColor: GREEN_HEADER, textColor: 20, fontStyle: 'bold' },
        didParseCell: (hookData) => {
          if (hookData.section === 'body' && hookData.column.index === 9) {
            const v = String(hookData.cell.raw);
            if (v === 'Pass') { hookData.cell.styles.textColor = [30, 130, 76]; hookData.cell.styles.fontStyle = 'bold'; }
            if (v === 'Fail') { hookData.cell.styles.textColor = [200, 35, 35]; hookData.cell.styles.fontStyle = 'bold'; }
          }
        }
      });

      const fileName = `${(data.documentType === 'production' ? 'PROD' : 'GRN')}_${(data.documentNumber || data.id || 'inspection')}.pdf`;
      doc.save(fileName);
      this.notify.notify('success', 'PDF downloaded successfully.');
    } catch (e) {
      this.notify.notify('error', 'Failed to generate PDF.');
    }
  }

  // ── Small helpers used only by the PDF export ───────────────────────────
  private sumField(rows: any[], field: string): number {
    return rows.reduce((sum, r) => {
      const v = typeof r[field] === 'string' ? parseFloat(r[field]) : (r[field] ?? 0);
      return sum + (isNaN(v) ? 0 : v);
    }, 0);
  }

  private toDateOnlyDisplay(value: string | null | undefined): string {
    if (!value) return '—';
    try {
      return new Date(value).toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' });
    } catch { return String(value); }
  }
}
