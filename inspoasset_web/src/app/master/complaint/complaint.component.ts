import { ChangeDetectorRef, Component, ElementRef, OnDestroy, OnInit, TemplateRef, ViewChild } from '@angular/core';
import { FormBuilder, FormControl, FormGroup, Validators } from '@angular/forms';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { NotifierService } from 'angular-notifier';
import { AuthService } from 'src/app/services/auth.service';
import * as XLSX from 'xlsx';

export type ComplaintAttachmentKind = 'image' | 'video' | 'audio' | 'pdf' | 'text' | 'spreadsheet' | 'file';
export type ComplaintStatus   = 'OPEN' | 'IN_PROGRESS' | 'RESOLVED' | 'CLOSED' | 'REJECTED' | 'RETURNED';
export type ComplaintPriority = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
export type ComplaintMode     = 'PHONE_CALL' | 'EMAIL' | 'IN_PERSON' | 'ONLINE' | 'OTHER';

export interface CustomerDto {
  customerId: string | number;
  customerName: string;
  cardCode?: string;
  cardName?: string;
  address?: string;
}
export interface DeliveryDto {
  docEntry: number;
  docNum?: number;
  cardCode?: string;
  cardName?: string;
  docDate?: string;
  label?: string;
}
export interface ComplaintProductDto {
  id?: number | null;
  productCode: string;
  productName: string;
  quantity?: number | null;
  label?: string;
  uom?: string;
  manBtchNum?: string;
  manSerNum?: string;
}
export interface GrNumberDto { docNum: number; cardName: string; label: string; }

/** A product row in the complaint — has quantity now */
export interface ComplaintProductDto {
  id?: number | null;
  productCode: string;
  productName: string;
  quantity?: number | null;
  label?: string;
}
export interface EngineerDto { engineerId: string; engineerName: string; }
export interface ComplaintImageDto { id?: number; url: string; name?: string; }

export interface ComplaintAttachmentDto {
  id?: number;
  fileId?: string;
  fileName?: string;
  fileUrl?: string;
  fileType?: string;
  fileSize?: number;
  uploading?: boolean;
  uploadError?: string;
}

export interface FileResponse {
  fileId: string; fileName: string; fileType?: string;
  url?: string; fileUrl?: string; size?: number;
  key?: string; icon?: string; path?: string; mappingId?: string;
}

export interface FollowupDto {
  id?: number;
  followupDate: string;
  description: string;
  status: string;
  closedRemark?: string;
}

export interface ComplaintDto {
  id?: number;
  code: string;
  customerId?: string;
  customerName: string;
  customerAddress?: string;
  serviceEngineerId?: string;
  serviceEngineerName?: string;
  complaintType?: string;
  complaintMode?: ComplaintMode;
  rootCause?: string;
  solutionProvided?: string;
  complaintDetails?: string;
  complaintStatus?: ComplaintStatus;
  closedRemark?: string;
  priority?: ComplaintPriority;
  complaintDate?: string;
  grNumber?: string;
  correctiveAction?: string;
  preventiveAction?: string;
  productList?: ComplaintProductDto[];
  images?: ComplaintImageDto[];
  attachments?: ComplaintAttachmentDto[];
  followups?: FollowupDto[];
}

@Component({
  selector: 'app-complaint',
  templateUrl: './complaint.component.html',
  styleUrls: ['./complaint.component.scss']
})
export class ComplaintComponent implements OnInit, OnDestroy {

  @ViewChild('deleteModal') deleteModalRef!: TemplateRef<any>;
  @ViewChild('attachmentInput') attachmentInput?: ElementRef<HTMLInputElement>;

  userData: any = JSON.parse(localStorage.getItem('astarax_user') || '{}');
  roleName: string = this.userData?.roleName || '';

  editingOriginalStatus: ComplaintStatus | null = null;

  get isAdminUser(): boolean { return this.auth.isAdmin(); }
  get isSalesUser(): boolean { return this.auth.isSalesUser(); }
  get isQualityUser(): boolean { return this.auth.isQualityUser(); }

  /** Default status for a new followup row — Quality can't pick OPEN (see followupStatusOptions). */
  get defaultFollowupStatus(): ComplaintStatus { return this.isQualityUser ? 'IN_PROGRESS' : 'OPEN'; }

  /** Followup status dropdown options — Quality only ever moves a followup forward. */
  get followupStatusOptions(): ComplaintStatus[] {
    return this.isQualityUser ? ['IN_PROGRESS', 'RESOLVED'] : this.statusOptions;
  }

  /** Can the status dropdown be shown/edited in the current modal session? */
  get canEditStatus(): boolean {
    if (!this.editMode || !this.editingOriginalStatus) return false;
    if (this.editingOriginalStatus === 'OPEN' || this.editingOriginalStatus === 'IN_PROGRESS') return this.isQualityUser;
    if (this.editingOriginalStatus === 'RESOLVED') return this.isSalesUser;
    return false; // CLOSED / REJECTED / RETURNED — terminal, no further transition
  }

  /** Legal target statuses from the record's original status. */
  get statusTransitionOptions(): ComplaintStatus[] {
    switch (this.editingOriginalStatus) {
      case 'OPEN':         return ['OPEN', 'IN_PROGRESS', 'RESOLVED'];
      case 'IN_PROGRESS':  return ['IN_PROGRESS', 'RESOLVED'];
      case 'RESOLVED':     return ['RESOLVED', 'CLOSED', 'REJECTED'];
      default:              return this.editingOriginalStatus ? [this.editingOriginalStatus] : [];
    }
  }

  // get selectedStatusRequiresQualityFields(): boolean {
  //   const v = this.complaintForm.get('complaintStatus')?.value;
  //   return this.isQualityUser || v === 'IN_PROGRESS' || v === 'RESOLVED';
  // }
 get selectedStatusRequiresQualityFields(): boolean {

    return this.isQualityUser;
  }

  get selectedStatusRequiresClosedRemark(): boolean {
    const v = this.complaintForm.get('complaintStatus')?.value;
    return v === 'CLOSED' || v === 'REJECTED';
  }

  /** Whether the Edit action/entry point should be shown for this row. */
  // canShowEditButton(item: ComplaintDto): boolean {
  //   const status = item.complaintStatus;
  //   if (status === 'RETURNED' || status === 'CLOSED') return false; // Additional Rule
  //   if (this.isAdminUser) return true;
  //   if (!this.isSalesUser && !this.isQualityUser) return true; // unrecognized role — unchanged legacy behavior
  //   const salesOk   = this.isSalesUser   && (status === 'OPEN' || status === 'RESOLVED');
  //   const qualityOk = this.isQualityUser && (status === 'OPEN' || status === 'IN_PROGRESS');
  //   return salesOk || qualityOk;
  // }

  canShowEditButton(item: ComplaintDto): boolean {
  const status = item.complaintStatus;
  if (status === 'CLOSED') return false; // Additional Rule
  if (this.isAdminUser) return true;
  if (!this.isSalesUser && !this.isQualityUser) return true; // unrecognized role — unchanged legacy behavior
  const salesOk   = this.isSalesUser; // CLOSED already excluded above, so any remaining status is editable
  const qualityOk = this.isQualityUser && (status === 'OPEN' || status === 'IN_PROGRESS'); // Quality can only edit OPEN complaints
  return salesOk || qualityOk;
}
  activeTab: 'details' | 'followups' | 'attachment' | 'capa' = 'details';

  complaintForm!: FormGroup;
  followupForm!: FormGroup;
  editMode  = false;
  showModal = false;
  selectedId: number | null = null;

  customers: CustomerDto[] = [];
  engineers: EngineerDto[] = [];

  newImages: File[] = [];
  existingImages: ComplaintImageDto[] = [];
  readonly attachmentAccept = 'image/png,image/jpeg,image/jpg,image/webp,image/gif';
  private readonly imageMaxBytes = 20 * 1024 * 1024;

  attachments: ComplaintAttachmentDto[] = [];

  // ── Product rows (with quantity) ──────────────────────────────────────────
  /** Products added to this complaint — each has code, name, optional qty */
  selectedProducts: ComplaintProductDto[] = [];

  previewOpen = false;
  previewType: 'PHOTO' | 'VIDEO' | 'AUDIO' | 'PDF' | 'TEXT' | 'TABLE' | 'FILE' | null = null;
  previewUrl = '';
  previewPdfSrc: string | Uint8Array | null = null;
  previewPdfIframeUrl: SafeResourceUrl | null = null;
  previewTextContent = '';
  previewTableHeaders: string[] = [];
  previewTableRows: string[][] = [];
  previewFileName = '';
  previewUnsupported = false;
  previewLoading = false;

  private photoPreviewBlobUrls: Record<string, string> = {};
  private photoBlobLoadSeq = 0;
  private videoPreviewBlobUrls: Record<string, string> = {};
  private videoBlobLoadSeq = 0;
  private videoThumbnailUrls: Record<string, string> = {};
  private audioPreviewBlobUrls: Record<string, string> = {};
  private audioBlobLoadSeq = 0;
  private pdfPreviewDataCache: Record<string, Uint8Array> = {};
  private pdfBlobLoadSeq = 0;

  private readonly imageExtPattern      = /\.(png|jpe?g|gif|bmp|webp|svg)$/i;
  private readonly videoExtPattern      = /\.(mp4|webm|ogg|ogv|mov|avi|mkv|m4v)$/i;
  private readonly audioExtPattern      = /\.(mp3|wav|ogg|oga|m4a|aac|flac|opus|webm)$/i;
  private readonly pdfExtPattern        = /\.pdf$/i;
  private readonly textExtPattern       = /\.(txt|json|xml|md|markdown|log|yaml|yml|ini|cfg|conf|properties|sql|js|mjs|cjs|ts|tsx|jsx|html?|css|scss|less|env|sh|bat|ps1|rtf)$/i;
  private readonly spreadsheetExtPattern = /\.(csv|tsv|xls|xlsx)$/i;
  private readonly textPreviewMaxBytes  = 2 * 1024 * 1024;

  followups: FollowupDto[] = [];
  editingFollowupIndex: number | null = null;

  complaints: ComplaintDto[] = [];
  count: any = null;
  loading = false;

  searchText    = '';
  statusFilter: ComplaintStatus | '' = '';
  startDate     = this.daysAgo(30);
  endDate       = this.today();

  currentPage = 1;
  pageSize    = 10;
  totalItems  = 0;

  rowToDelete: ComplaintDto | null = null;
  deleting = false;

  viewRow: ComplaintDto | null = null;
  viewActiveTab: 'details' | 'followups' | 'attachment' | 'capa' = 'details';
  viewAttachments: ComplaintAttachmentDto[] = [];
  viewFollowups: FollowupDto[] = [];
  viewAttachmentsLoading = false;
  attachmentsLoading = false;

  grNumbers: GrNumberDto[] = [];
  grNumbersLoading = false;
  deliveryProducts: ComplaintProductDto[] = [];
  productsLoading = false;

  private _searchDebounce: any;

  readonly statusOptions: ComplaintStatus[]     = ['OPEN','IN_PROGRESS','RESOLVED','CLOSED','REJECTED'];
  readonly priorityOptions: ComplaintPriority[] = ['LOW','MEDIUM','HIGH','CRITICAL'];
  readonly modeOptions: { value: ComplaintMode; label: string }[] = [
    { value: 'PHONE_CALL', label: 'Phone Call From Customer' },
    { value: 'EMAIL',      label: 'Email'                   },
    { value: 'IN_PERSON',  label: 'In Person'               },
    { value: 'ONLINE',     label: 'Online'                  },
    { value: 'OTHER',      label: 'Other'                   }
  ];
  readonly complaintTypeOptions: string[] = [
    'Product Defect','Delivery Issue','Quality Issue',
    'Service Complaint','Billing Issue','Packaging Damage',
    'Wrong Item','Others'
  ];
selectedCustomerId: string  = '';
selectedDocNum: number | null = null;
selectedDocName: string  = '';
// remove: grNumbers, grNumbersLoading
deliveries: DeliveryDto[] = [];
deliveriesLoading = false;
selectedCustomerCode = '';   // CardCode used for the delivery-list lookup

customerFilter: string | number | '' = '';
customerFilterOptions: { id: string | number; label: string }[] = [];
customerFilterLoading = false;
  constructor(
    private fb: FormBuilder,
    private auth: AuthService,
    private modal: NgbModal,
    private notify: NotifierService,
    private cdr: ChangeDetectorRef,
    private sanitizer: DomSanitizer
  ) {}

  // ── Lifecycle ──────────────────────────────────────────────────────────────

  ngOnDestroy(): void {
    this.closeMediaPreview();
    this.clearAttachmentPreviewCache();
  }

  ngOnInit(): void {
    this.buildForms();
    this.loadDropdowns();
    this.loadCustomerFilterOptions();
    this.loadComplaints();
    this.loadCount();
  }

  // ── Forms ──────────────────────────────────────────────────────────────────

  private buildForms(): void {
    this.complaintForm = this.fb.group({
      code:              [{ value: '', disabled: true }, [Validators.required, Validators.maxLength(50)]],
      customerId:        [null, Validators.required],
      serviceEngineerId: [null],
      complaintType:     ['', Validators.required],
      complaintMode:     ['', Validators.required],
      rootCause:         [''],
      solutionProvided:  [''],
      complaintDetails:  ['', this.isSalesUser ? [Validators.required] : []],
      complaintStatus:   ['OPEN', Validators.required],
      closedRemark:      ['', Validators.maxLength(1000)],
      priority:          ['MEDIUM', Validators.required],
      complaintDate:     [this.today(), Validators.required],
      grNumber:          [null],
      correctiveAction:  [''],
      preventiveAction:  [''],
      // productList removed — selectedProducts[] is the source of truth now
    });

    this.followupForm = this.fb.group({
      followupDate: [this.today(), Validators.required],
      description:  ['', [Validators.required, Validators.maxLength(1000)]],
      status:       [this.defaultFollowupStatus, Validators.required],
      closedRemark: ['', Validators.maxLength(1000)]
    });
  }

  isInvalid(name: string): boolean {
    const c = this.complaintForm.get(name);
    return !!(c && c.invalid && (c.touched || c.dirty));
  }

  fieldError(name: string, label: string): string {
    const c = this.complaintForm.get(name);
    if (!c || !(c.touched || c.dirty) || !c.errors) return '';
    if (c.errors['required'])  return `${label} is required.`;
    if (c.errors['maxlength']) return `${label} cannot exceed ${c.errors['maxlength'].requiredLength} characters.`;
    return '';
  }

  /** True when the followup status dropdown is CLOSED — shows closedRemark in footer */
  get isFollowupStatusClosed(): boolean {
    return this.followupForm.get('status')?.value === 'CLOSED';
  }

  // ── Dropdowns ─────────────────────────────────────────────────────────────

  private loadDropdowns(): void {
    this.auth.createService('customer/page', { page: 0, size: 10000, search: '', status: 'ACTIVE' })
      .then((d: any) => {
        this.customers = (d?.content ?? []).map((c: any) => this.normalizeCustomerOption(c));
      })
      .catch(() => this.customers = []);
  }


  get selectedCustomerAddress(): string {
    const id = this.complaintForm.get('customerId')?.value;
    return this.customers.find(c => c.customerId === id)?.address ?? '';
  }

onCustomerChange(customer: CustomerDto | null): void {
  this.deliveries        = [];
  this.deliveryProducts  = [];
  this.selectedProducts  = [];
  this.complaintForm.get('grNumber')?.setValue(null);

  if (!customer) return;

  this.selectedCustomerId   = String(customer.customerId);
  this.selectedCustomerCode = customer.cardCode || '';
  this.loadDeliveries();
}


private loadDeliveries(): Promise<void> {
  if (!this.selectedCustomerCode) return Promise.resolve();

  this.deliveriesLoading = true;
  return this.auth.queryService(`complaint/delivery/${this.selectedCustomerCode}`, {})
    .then((res: any) => {
      if (!this.isResultSuccess(res)) {
        this.deliveries = [];
        this.notify.notify('error', res?.message || 'Failed to load deliveries.');
        return;
      }
      const arr = Array.isArray(res) ? res : (res?.data ?? []);
      this.deliveries = arr.map((d: any) => this.normalizeDeliveryOption(d));
      if (!this.deliveries.length && res?.message && res?.code) {
        // Optional: surface "no records" type messages too, if your backend sends them
      }
    })
    .catch(() => {
      this.deliveries = [];
      this.notify.notify('error', 'Failed to load deliveries.');
    })
    .finally(() => this.deliveriesLoading = false);
}

/** SAP may be unreachable — don't let that blank out an already-saved Delivery Number. */
private ensureDeliveryFallback(grNumber: string | number | null | undefined): void {
  if (grNumber == null || grNumber === '') return;
  const exists = this.deliveries.some(d => String(d.docEntry) === String(grNumber));
  if (!exists) {
    this.deliveries = [...this.deliveries, {
      docEntry: Number(grNumber), docNum: Number(grNumber), cardName: '',
      label: `${grNumber} (unable to load details — SAP unreachable)`
    }];
  }
}
private normalizeDeliveryOption(raw: any): DeliveryDto {
  const docEntry = raw?.docEntry ?? raw?.DocEntry;
  const docNum   = raw?.docNum   ?? raw?.DocNum;
  const cardName = raw?.cardName ?? raw?.CardName ?? '';
  const docDate  = raw?.docDate  ?? raw?.DocDate  ?? '';
  const label = docNum != null
    ? `${docNum} - ${cardName}${docDate ? ' (' + docDate + ')' : ''}`
    : cardName;
  return { docEntry, docNum, cardName, docDate, label };
}
onDeliverySelect(value: any): void {
  // ng-select's (change) can emit either the bound scalar or the full option object
  const docEntry = typeof value === 'object' && value !== null ? value.docEntry : value;
  const docNum   = typeof value === 'object' && value !== null ? value.docNum   : null;
 this.selectedDocNum = docNum ?? null;
 this.selectedDocName = typeof value === 'object' && value !== null ? value.cardName : '';
  this.deliveryProducts = [];
  this.selectedProducts = [];
  if (docEntry == null) return;

  this.loadDeliveryItems(docEntry);
}
private isResultSuccess(res: any): boolean {
  if (!res) return false;
  const code = res?.code;
  if (code === undefined) return true; // not a Result-wrapped response, assume raw array/data
  return code === '0000' || code === 0 || code === '200' || code === 200;
}
private loadDeliveryItems(docEntry: number): void {
  this.productsLoading = true;
  this.auth.queryService(`complaint/delivery/item/${docEntry}`, {})
    .then((res: any) => {
      if (!this.isResultSuccess(res)) {
        this.deliveryProducts = [];
        this.selectedProducts = [];
        this.notify.notify('error', res?.message || 'Failed to load delivery items.');
        return;
      }
      const arr = Array.isArray(res) ? res : (res?.data ?? []);
      const mapped: ComplaintProductDto[] = arr.map((i: any) => this.normalizeDeliveryItem(i));
      this.deliveryProducts = mapped;
      this.selectedProducts = mapped.map((p: ComplaintProductDto) => ({ ...p }));
    })
    .catch(() => {
      this.deliveryProducts = [];
      this.selectedProducts = [];
      this.notify.notify('error', 'Failed to load delivery items.');
    })
    .finally(() => this.productsLoading = false);
}

private normalizeDeliveryItem(raw: any): ComplaintProductDto {
  const itemCode    = raw?.itemCode    ?? raw?.ItemCode    ?? '';
  const description = raw?.description ?? raw?.Description ?? '';
  const quantity    = raw?.quantity    ?? raw?.Quantity    ?? null;
  const uom         = raw?.uom         ?? raw?.UOM         ?? '';
  const manBtchNum  = raw?.manBtchNum  ?? raw?.ManBtchNum  ?? 'N';
  const manSerNum   = raw?.manSerNum   ?? raw?.ManSerNum   ?? 'N';

  return {
    id: null,
    productCode: itemCode,
    productName: description,
    quantity,
    uom,
    manBtchNum,
    manSerNum,
    label: itemCode && description ? `${itemCode} - ${description}` : (description || itemCode)
  };
}
  // ── Product management ────────────────────────────────────────────────────

  /** Called when user picks from the GR products dropdown */
  addProductFromDropdown(productCode: string | null): void {
    if (!productCode) return;
    const already = this.selectedProducts.find(p => p.productCode === productCode);
    if (already) {
      this.notify.notify('warning', 'Product already added.');
      return;
    }
    const match = this.deliveryProducts.find(p => p.productCode === productCode);
    if (!match) return;
    this.selectedProducts = [...this.selectedProducts, { ...match, quantity: null }];
    // Reset the picker back to placeholder
    this.complaintForm.get('productPicker')?.setValue(null, { emitEvent: false });
  }

  removeProduct(index: number): void {
    this.selectedProducts = this.selectedProducts.filter((_, i) => i !== index);
  }

  updateProductQty(index: number, value: string): void {
    const qty = value === '' ? null : parseFloat(value);
    this.selectedProducts = this.selectedProducts.map((p, i) =>
      i === index ? { ...p, quantity: qty } : p
    );
  }

  // ── Modal ──────────────────────────────────────────────────────────────────

  /** CAPA (Corrective/Preventive Action) is Quality's field to fill — Sales can view but not edit it. */
  private applyCapaFieldAccess(): void {
    if (this.isSalesUser) {
      this.complaintForm.get('correctiveAction')?.disable();
      this.complaintForm.get('preventiveAction')?.disable();
    } else {
      this.complaintForm.get('correctiveAction')?.enable();
      this.complaintForm.get('preventiveAction')?.enable();
    }
  }

  openNew(): void {
    this.complaintForm.get('customerId')?.enable();
    this.complaintForm.get('grNumber')?.enable();
    this.editMode   = false;
    this.selectedId = null;
    this.activeTab  = 'details';
    this.editingOriginalStatus = 'OPEN';
    this.resetState();
    this.complaintForm.reset({ complaintStatus: 'OPEN', priority: 'MEDIUM', complaintDate: this.today() });
    this.complaintForm.get('complaintStatus')?.disable();
    this.applyCapaFieldAccess();

    this.auth.queryServiceText('complaint/complaint-number')
      .then((num: string) => { if (num) this.complaintForm.patchValue({ code: num }); })
      .catch(err => console.error('Error fetching complaint number', err));

    this.complaintForm.markAsPristine();
    this.complaintForm.markAsUntouched();
    this.showModal = true;
    this.toggleModalDOM(true);
  }

  openEdit(item: ComplaintDto): void {
    this.editMode   = true;
    this.selectedId = item.id ?? null;
    this.activeTab  = 'details';
    this.editingOriginalStatus = item.complaintStatus ?? 'OPEN';
    this.resetState();

    this.selectedCustomerId = String(item.customerId ?? '');

    this.existingImages = Array.isArray(item.images) ? [...item.images] : [];

    this.followups = (item.followups ?? []).map(f => ({
      id: f.id, followupDate: f.followupDate, description: f.description, status: f.status, closedRemark: f.closedRemark ?? ''
    }));
    this.selectedProducts = (item.productList ?? []).map(p => ({
      id: p.id ?? null,
      productCode: p.productCode,
      productName: p.productName,
      quantity: p.quantity ?? null,
      label: p.productCode && p.productName ? `${p.productCode} - ${p.productName}` : (p.productName || p.productCode)
    }));

    this.attachments = this.normalizeAttachments(item.attachments ?? (item as any).attachementFile ?? []);
    // if (item.id != null) {
    //   this.loadEditAttachments(item.id);
    // } else {
    //   this.refreshAttachmentPreviewBlobs();
    // }

    const cust = this.customers.find(c =>
      (item.customerId != null && String(c.customerId) === String(item.customerId)) ||
      c.customerName === item.customerName || c.cardName === item.customerName
    );
    const eng = this.engineers.find(e => e.engineerName === item.serviceEngineerName);

    // Load this customer's deliveries so the (disabled) Delivery Number
    // ng-select has the option list needed to display the saved label.
    this.selectedCustomerCode = cust?.cardCode ?? '';
    this.loadDeliveries().then(() => this.ensureDeliveryFallback(item.grNumber));

    this.complaintForm.reset();
    this.complaintForm.patchValue({
      code:              item.code,
      customerId:        cust?.customerId        ?? item.customerId        ?? null,
      serviceEngineerId: eng?.engineerId         ?? item.serviceEngineerId ?? null,
      complaintType:     item.complaintType      ?? '',
      complaintMode:     item.complaintMode      ?? '',
      rootCause:         item.rootCause          ?? '',
      solutionProvided:  item.solutionProvided   ?? '',
      complaintDetails:  item.complaintDetails   ?? '',
      complaintStatus:   item.complaintStatus    ?? 'OPEN',
      closedRemark:      item.closedRemark        ?? '',
      priority:          item.priority            ?? 'MEDIUM',
      complaintDate:     item.complaintDate       ?? this.today(),
      grNumber:          this.resolveGrNumberValue(item.grNumber),
      correctiveAction:  item.correctiveAction     ?? '',
      preventiveAction:  item.preventiveAction     ?? '',
    });

    this.complaintForm.get('customerId')?.disable();
    this.complaintForm.get('grNumber')?.disable();
    this.complaintForm.get('complaintStatus')?.disable();
    if(this.isQualityUser) {
      this.complaintForm.get('complaintDetails')?.disable();
    }
    this.applyCapaFieldAccess();

    const grNum = this.resolveGrNumberValue(item.grNumber);
    if (grNum != null) {
      this.loadProductsByDocNum(grNum);
    }

    this.showModal = true;
    this.toggleModalDOM(true);
  }

  openView(item: ComplaintDto, content: TemplateRef<any>): void {
    if (!item) return;
    this.viewRow       = item;
    this.viewActiveTab = 'details';
    this.viewFollowups = (item.followups ?? []).map(f => ({
      id: f.id, followupDate: f.followupDate, description: f.description, status: f.status, closedRemark: f.closedRemark ?? ''
    }));
  this.viewAttachments        = this.normalizeAttachments(item.attachments ?? (item as any).attachementFile ?? []);
    this.viewAttachmentsLoading = false;
    this.modal.open(content, { size: 'xl', backdrop: 'static', scrollable: true });
  }

  setViewTab(tab: 'details' | 'followups' | 'attachment' | 'capa'): void {
    this.viewActiveTab = tab;
    if (tab === 'attachment' && this.viewRow?.id) {
      this.loadViewAttachments(this.viewRow.id);
    }
  }

  private loadEditAttachments(id: number): void {
    this.attachmentsLoading = true;
    this.auth.queryService(`complaint/${id}`, {})
      .then((d: any) => {
        const raw = d?.attachments ?? d?.attachementFile ?? d?.attachmentFiles ?? [];
        this.attachments = this.normalizeAttachments(raw);
        this.refreshAttachmentPreviewBlobs();
      })
      .catch(() => this.notify.notify('error', 'Could not load attachments.'))
      .finally(() => { this.attachmentsLoading = false; });
  }

loadViewAttachments(id: number): void {
  this.viewAttachmentsLoading = true;
  this.auth.queryService(`complaint/${id}`, {})
    .then((res: any) => {
      const d = res?.data ?? res; // handle Result<T>-wrapped or raw response
      const raw = d?.attachments ?? d?.attachementFile ?? d?.attachmentFiles ?? [];
      this.viewAttachments = this.normalizeAttachments(raw);
      this.refreshAttachmentPreviewBlobs();
    })
    .catch(() => { this.viewAttachments = []; })
    .finally(() => { this.viewAttachmentsLoading = false; });
}

  get viewCustomerAddress(): string {
    if (!this.viewRow) return '';
    if (this.viewRow.customerAddress) return this.viewRow.customerAddress;
    const id = this.viewRow.customerId;
    return this.customers.find(c => c.customerId === id)?.address
      ?? this.customers.find(c => c.customerName === this.viewRow?.customerName)?.address ?? '';
  }

  closeModal(): void {
    this.showModal  = false;
    this.editMode   = false;
    this.selectedId = null;
    this.editingOriginalStatus = null;
    this.resetState();
    this.toggleModalDOM(false);
    this.complaintForm.reset({ complaintStatus: 'OPEN', priority: 'MEDIUM' });
  }

  private toggleModalDOM(open: boolean): void {
    const el   = document.getElementById('complaintModal');
    const body = document.body;
    if (open) {
      el?.classList.remove('hide'); el?.classList.add('show');
      body.classList.add('modal-open');
    } else {
      el?.classList.remove('show'); el?.classList.add('hide');
      body.classList.remove('modal-open');
    }
  }

  setTab(tab: 'details' | 'followups' | 'attachment' | 'capa'): void {
    this.activeTab = tab;
  }

  private resetState(): void {
    this.newImages            = [];
    this.existingImages       = [];
    this.attachments          = [];
    this.attachmentsLoading   = false;
    this.followups            = [];
    this.editingFollowupIndex = null;
    this.deliveryProducts     = [];
    this.selectedProducts     = [];
    this.selectedDocNum      = null;
    this.selectedDocName     = '';
    this.closeMediaPreview();
    this.clearAttachmentPreviewCache();
  }

  // ── Image helpers ──────────────────────────────────────────────────────────

  onImagesSelected(event: Event): void {
    const files = (event.target as HTMLInputElement)?.files;
    if (!files?.length) return;
    const seen = new Set(this.newImages.map(f => this.fileKey(f)));
    for (const file of Array.from(files)) {
      const err = this.validateImage(file);
      if (err) { this.notify.notify('error', err); continue; }
      const key = this.fileKey(file);
      if (seen.has(key)) continue;
      seen.add(key);
      this.newImages = [...this.newImages, file];
    }
    (event.target as HTMLInputElement).value = '';
  }

  removeNewImage(i: number):      void { this.newImages      = this.newImages.filter((_,idx) => idx !== i); }
  removeExistingImage(i: number): void { this.existingImages = this.existingImages.filter((_,idx) => idx !== i); }
  private fileKey(f: File): string { return `${f.name}|${f.size}|${f.lastModified}`; }

  private validateImage(f: File): string | null {
    if (!f.type.startsWith('image/')) return `"${f.name}" is not an image file.`;
    if (f.size > this.imageMaxBytes)   return `"${f.name}" exceeds 20 MB.`;
    return null;
  }

  get imagePreviewUrls(): string[] { return this.newImages.map(f => URL.createObjectURL(f)); }

  get hasUploadingInProgress(): boolean {
    return this.attachments.some(a => a.uploading);
  }

  // ── Attachment Upload ──────────────────────────────────────────────────────

  triggerAttachmentPicker(): void {
    const input = this.attachmentInput?.nativeElement;
    if (input) { input.value = ''; input.click(); }
  }

  onAttachmentSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const files = Array.from(input?.files ?? []);
    input.value = '';
    if (!files.length) return;
    this.uploadFilesNow(files);
  }

  onAttachmentDragOver(event: DragEvent): void {
    event.preventDefault(); event.stopPropagation();
  }

  onAttachmentDrop(event: DragEvent): void {
    event.preventDefault(); event.stopPropagation();
    if (this.hasUploadingInProgress) return;
    const files = Array.from(event.dataTransfer?.files ?? []);
    if (!files.length) return;
    this.uploadFilesNow(files);
  }

  private uploadFilesNow(files: File[]): void {
    const placeholders: ComplaintAttachmentDto[] = files.map(f => ({ fileName: f.name, uploading: true }));
    this.attachments = [...this.attachments, ...placeholders];
    const fd = new FormData();
    files.forEach(f => fd.append('file', f));
    this.auth.UPLOAD('files/multi/upload', fd)
      .then((res: any) => {
        this.attachments = this.attachments.filter(a => !placeholders.includes(a));
        if (!this.isSuccess(res)) { this.notify.notify('error', res?.message || 'Upload failed.'); return; }
        const uploaded: FileResponse[] = Array.isArray(res?.data) ? res.data : [];
        if (!uploaded.length) { this.notify.notify('error', 'Upload failed — server returned no file records.'); return; }
        const newEntries: ComplaintAttachmentDto[] = uploaded.map(u => ({
          fileId: u.fileId, fileName: u.fileName,
          fileUrl: u.url ?? u.fileUrl ?? undefined, fileType: u.fileType, fileSize: u.size
        }));
        this.attachments = [...this.attachments, ...newEntries];
        this.refreshAttachmentPreviewBlobs();
        const count = newEntries.length;
        this.notify.notify('success', count === 1 ? `"${newEntries[0].fileName}" uploaded successfully.` : `${count} files uploaded successfully.`);
      })
      .catch(() => {
        this.attachments = this.attachments.filter(a => !placeholders.includes(a));
        this.notify.notify('error', `Failed to upload ${files.length > 1 ? files.length + ' files' : '"' + files[0].name + '"'}.`);
      });
  }

  deleteAttachment(att: ComplaintAttachmentDto): void {
    if (att.uploading) return;
    if (att.id != null && !att.fileId) {
      this.attachments = this.attachments.filter(a => a !== att);
      this.refreshAttachmentPreviewBlobs(); return;
    }
    if (att.fileId) {
      this.auth.deleteService('file', att.fileId)
        .then((res: any) => {
          if (this.isSuccess(res) || this.isDeleteOk(res)) {
            this.attachments = this.attachments.filter(a => a !== att);
            this.refreshAttachmentPreviewBlobs();
            this.notify.notify('success', 'Attachment deleted.');
          } else { this.notify.notify('error', res?.message || 'Delete failed.'); }
        })
        .catch(() => this.notify.notify('error', 'Error deleting attachment.'));
      return;
    }
    this.attachments = this.attachments.filter(a => a !== att);
    this.refreshAttachmentPreviewBlobs();
  }

  private normalizeAttachments(data: any): ComplaintAttachmentDto[] {
    if (!data) return [];
    const arr: any[] = Array.isArray(data) ? data
      : Array.isArray(data?.data) ? data.data
      : Array.isArray(data?.content) ? data.content : [];
    return arr.map(a => {
      const rawUrl = a?.fileUrl ?? a?.url ?? a?.file?.url ?? undefined;
      const fileId = a?.fileId ?? a?.file?.fileId ?? undefined;
      return {
        id: a?.id ?? undefined, fileId,
        fileName: a?.fileName ?? a?.name ?? a?.file?.fileName ?? '',
        fileUrl: rawUrl ? this.normalizeAttachmentUrl(String(rawUrl)) : undefined,
        fileType: a?.fileType ?? a?.file?.fileType ?? undefined,
        fileSize: a?.fileSize ?? a?.size ?? a?.file?.size ?? undefined
      };
    });
  }

  // ── Attachment preview / download ─────────────────────────────────────────

  getAttachmentUrl(att: ComplaintAttachmentDto): string {
    const fileUrl = String(att?.fileUrl ?? '').trim();
    const fileId  = String(att?.fileId  ?? '').trim();
    if (fileUrl) return this.normalizeAttachmentUrl(fileUrl);
    if (fileId)  return this.auth.resolveFileDownloadUrl(fileId);
    return '';
  }

  getAttachmentKind(att: ComplaintAttachmentDto): ComplaintAttachmentKind {
    if (att?.uploading) return 'file';
    return this.getAttachmentKindFromLabel(att?.fileName || att?.fileUrl || att?.fileId || '');
  }

  getAttachmentKindFromLabel(label: string): ComplaintAttachmentKind {
    const s = String(label ?? '').trim();
    if (this.pdfExtPattern.test(s))         return 'pdf';
    if (this.videoExtPattern.test(s))       return 'video';
    if (this.audioExtPattern.test(s))       return 'audio';
    if (this.imageExtPattern.test(s))       return 'image';
    if (this.spreadsheetExtPattern.test(s)) return 'spreadsheet';
    if (this.textExtPattern.test(s))        return 'text';
    return 'file';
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
    } catch { }
  }

  openAttachmentPreview(att: ComplaintAttachmentDto): void {
    if (att.uploading) return;
    const url = this.getAttachmentUrl(att);
    if (!url) return;
    const kind = this.getAttachmentKind(att);
    if (kind === 'image') { this.openMediaPreview('PHOTO', url); return; }
    if (kind === 'video') { this.openMediaPreview('VIDEO', url); return; }
    if (kind === 'audio') { this.openMediaPreview('AUDIO', url); return; }
    if (kind === 'pdf')   { this.openMediaPreview('PDF',   url); return; }
    const fileName = String(att?.fileName ?? '').trim() || this.fileNameFromUrl(url);
    void this.openFileContentPreview(url, fileName);
  }

  downloadAttachment(att: ComplaintAttachmentDto, event?: Event): void {
    event?.stopPropagation();
    if (att.uploading) return;
    const sourceUrl = this.getAttachmentUrl(att);
    if (!sourceUrl) return;
    const fileName = String(att?.fileName ?? '').trim() || this.fileNameFromUrl(sourceUrl);
    if (/^(blob:|data:)/i.test(sourceUrl)) { this.triggerFileDownload(sourceUrl, fileName); return; }
    this.auth.getMediaBlobUrl(sourceUrl).then((blobUrl) => {
      if (!blobUrl) { this.notify.notify('error', 'Unable to download attachment.'); return; }
      this.triggerFileDownload(blobUrl, fileName);
      setTimeout(() => URL.revokeObjectURL(blobUrl), 15000);
    }).catch(() => this.notify.notify('error', 'Unable to download attachment.'));
  }

  // ── FIXED openMediaPreview — on-demand fetch for large audio/video ─────────
  openMediaPreview(type: 'PHOTO' | 'VIDEO' | 'AUDIO' | 'PDF', url: string): void {
    const raw = (url || '').trim();
    if (!raw) return;
    if (type === 'PDF') { void this.openPdfPreview(raw); return; }

    this.previewPdfSrc       = null;
    this.previewPdfIframeUrl = null;
    this.previewTextContent  = '';
    this.previewFileName     = '';
    this.previewUnsupported  = false;
    this.previewType         = type;
    this.previewUrl          = '';
    this.previewOpen         = true;
    this.previewLoading      = true;
    this.cdr.markForCheck();

    if (type === 'PHOTO') {
      this.previewUrl     = this.getPhotoThumbnailSrc(raw) || raw;
      this.previewLoading = false;
      this.cdr.markForCheck();
      return;
    }

    if (type === 'VIDEO') {
      const resolved = this.getVideoPlayableSrc(raw);
      if (resolved) { this.previewUrl = resolved; this.previewLoading = false; this.cdr.markForCheck(); return; }
      this.auth.getMediaBlobUrl(raw).then(blobUrl => {
        if (blobUrl) { this.videoPreviewBlobUrls[raw] = blobUrl; this.previewUrl = blobUrl; }
        else { this.previewUrl = raw; }
        this.previewLoading = false; this.cdr.markForCheck();
      }).catch(() => { this.previewUrl = raw; this.previewLoading = false; this.cdr.markForCheck(); });
      return;
    }

    if (type === 'AUDIO') {
      const resolved = this.getAudioPlayableSrc(raw);
      if (resolved) { this.previewUrl = resolved; this.previewLoading = false; this.cdr.markForCheck(); return; }
      this.auth.getMediaBlobUrl(raw).then(blobUrl => {
        if (blobUrl) { this.audioPreviewBlobUrls[raw] = blobUrl; this.previewUrl = blobUrl; }
        else if (this.isDirectDisplayMediaUrl(raw)) { this.previewUrl = this.normalizeMediaDisplayUrl(raw); }
        else { this.previewUrl = raw; }
        this.previewLoading = false; this.cdr.markForCheck();
      }).catch(() => { this.previewUrl = raw; this.previewLoading = false; this.cdr.markForCheck(); });
      return;
    }
  }

  closeMediaPreview(): void {
    this.previewOpen = false;
    this.resetPreviewState();
  }

  private async openPdfPreview(raw: string): Promise<void> {
    this.previewOpen = true; this.previewType = 'PDF'; this.previewUrl = '';
    this.previewTextContent = ''; this.previewFileName = ''; this.previewUnsupported = false;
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
    if (cached) { this.previewPdfSrc = cached; this.previewLoading = false; this.cdr.markForCheck(); return; }
    const data = await this.fetchPdfAsUint8Array(raw);
    if (!data) {
      this.previewOpen = false; this.previewType = null; this.previewLoading = false;
      this.notify.notify('error', 'Unable to load PDF preview.'); this.cdr.markForCheck(); return;
    }
    this.pdfPreviewDataCache[raw] = data; this.previewPdfSrc = data;
    this.previewLoading = false; this.cdr.markForCheck();
  }

  private async openFileContentPreview(sourceUrl: string, fileName: string): Promise<void> {
    this.resetPreviewState(); this.previewOpen = true;
    this.previewFileName = fileName; this.previewLoading = true; this.cdr.markForCheck();
    if (/^(blob:|data:)/i.test(sourceUrl)) {
      try {
        const resp = await fetch(sourceUrl); const buf = await resp.arrayBuffer();
        if (!buf.byteLength || buf.byteLength > this.textPreviewMaxBytes) { this.showUnsupportedPreview(fileName); return; }
        if (this.isSpreadsheetFile(fileName)) {
          if (this.showSpreadsheetPreview(buf, fileName)) return;
          if (this.showTextPreviewFromBuffer(buf, fileName)) return;
          this.showUnsupportedPreview(fileName); return;
        }
        if (this.getAttachmentKindFromLabel(fileName) === 'text' || !this.looksBinary(buf)) {
          if (this.showTextPreviewFromBuffer(buf, fileName)) return;
        }
        this.showUnsupportedPreview(fileName);
      } catch { this.showUnsupportedPreview(fileName); }
      return;
    }
    const buf = await this.fetchAttachmentBytes(sourceUrl);
    if (!buf || buf.byteLength > this.textPreviewMaxBytes) { this.showUnsupportedPreview(fileName); return; }
    if (this.isSpreadsheetFile(fileName)) {
      if (this.showSpreadsheetPreview(buf, fileName)) return;
      if (this.showTextPreviewFromBuffer(buf, fileName)) return;
      this.showUnsupportedPreview(fileName); return;
    }
    if (this.getAttachmentKindFromLabel(fileName) === 'text' || !this.looksBinary(buf)) {
      if (this.showTextPreviewFromBuffer(buf, fileName)) return;
    }
    this.showUnsupportedPreview(fileName);
  }

  private showSpreadsheetPreview(buf: ArrayBuffer, fileName: string): boolean {
    const table = this.parseSpreadsheetToTable(buf, fileName);
    if (!table) return false;
    this.previewType = 'TABLE'; this.previewTableHeaders = table.headers;
    this.previewTableRows = table.rows; this.previewLoading = false; this.cdr.markForCheck(); return true;
  }

  private showTextPreviewFromBuffer(buf: ArrayBuffer, fileName: string): boolean {
    const text = new TextDecoder('utf-8', { fatal: false }).decode(buf);
    if (!text.trim()) return false;
    this.previewType = 'TEXT'; this.previewTextContent = this.formatTextPreviewContent(text, fileName);
    this.previewLoading = false; this.cdr.markForCheck(); return true;
  }

  private isSpreadsheetFile(fileName: string): boolean {
    return this.spreadsheetExtPattern.test(String(fileName ?? '').trim());
  }

  private parseSpreadsheetToTable(buf: ArrayBuffer, _fileName: string): { headers: string[]; rows: string[][] } | null {
    try {
      const wb = XLSX.read(buf, { type: 'array', raw: false });
      const sheetName = wb.SheetNames[0];
      if (!sheetName) return null;
      const data = XLSX.utils.sheet_to_json<(string | number | boolean | null)[]>(wb.Sheets[sheetName], { header: 1, defval: '', blankrows: false });
      if (!data.length) return { headers: [], rows: [] };
      const normalized = data.map(row => (Array.isArray(row) ? row : []).map(cell => String(cell ?? '').trim()));
      const colCount = normalized.reduce((max, row) => Math.max(max, row.length), 0);
      if (!colCount) return { headers: [], rows: [] };
      const pad = (row: string[]) => { const out = [...row]; while (out.length < colCount) out.push(''); return out.slice(0, colCount); };
      return { headers: pad(normalized[0]), rows: normalized.slice(1).map(pad) };
    } catch { return null; }
  }

  private async fetchAttachmentBytes(serverUrl: string): Promise<ArrayBuffer | null> {
    const u = (serverUrl || '').trim();
    if (!u) return null;
    if (/^(blob:|data:)/i.test(u)) {
      try { const resp = await fetch(u); const buf = await resp.arrayBuffer(); return buf.byteLength ? buf : null; }
      catch { return null; }
    }
    const blobUrl = await this.auth.getMediaBlobUrl(u);
    if (!blobUrl) return null;
    try { const resp = await fetch(blobUrl); const buf = await resp.arrayBuffer(); return buf.byteLength ? buf : null; }
    catch { return null; }
    finally { if (blobUrl !== u) URL.revokeObjectURL(blobUrl); }
  }

  private showUnsupportedPreview(fileName: string): void {
    this.previewType = 'FILE'; this.previewUnsupported = true;
    this.previewFileName = fileName; this.previewTextContent = '';
    this.previewLoading = false; this.cdr.markForCheck();
  }

  private resetPreviewState(): void {
    this.previewType = null; this.previewUrl = ''; this.previewPdfSrc = null;
    this.previewPdfIframeUrl = null; this.previewTextContent = ''; this.previewTableHeaders = [];
    this.previewTableRows = []; this.previewFileName = ''; this.previewUnsupported = false; this.previewLoading = false;
  }

  private formatTextPreviewContent(content: string, fileName: string): string {
    const ext = (fileName.split('.').pop() || '').toLowerCase();
    if (ext === 'json') { try { return JSON.stringify(JSON.parse(content), null, 2); } catch { } }
    return content;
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

  private looksBinary(buf: ArrayBuffer): boolean {
    const view = new Uint8Array(buf); const sample = Math.min(view.length, 8192);
    for (let i = 0; i < sample; i++) { if (view[i] === 0) return true; } return false;
  }

  private triggerFileDownload(href: string, fileName: string): void {
    const anchor = document.createElement('a'); anchor.href = href;
    anchor.download = fileName; anchor.rel = 'noopener';
    document.body.appendChild(anchor); anchor.click(); document.body.removeChild(anchor);
  }

  private fileNameFromUrl(url: string): string {
    const u = String(url ?? '').trim();
    if (!u) return 'attachment';
    try { const noQuery = u.split('?')[0].split('#')[0]; const seg = noQuery.split('/').filter(Boolean).pop(); if (seg) return decodeURIComponent(seg); }
    catch { }
    return 'attachment';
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
    try { const parsed = new URL(u); const apiBase = new URL(this.auth.BASE_URL); return parsed.origin !== apiBase.origin; }
    catch { return false; }
  }

  private normalizeMediaDisplayUrl(url: string): string {
    const u = (url || '').trim();
    if (!u) return '';
    try {
      const parsed = new URL(u);
      parsed.pathname = parsed.pathname.split('/').map(seg => {
        if (!seg) return seg;
        try { return encodeURIComponent(decodeURIComponent(seg)); } catch { return encodeURIComponent(seg); }
      }).join('/');
      return parsed.toString();
    } catch { return u; }
  }

  private getAllAttachmentUrlsByKind(kind: ComplaintAttachmentKind): Set<string> {
    const out = new Set<string>();
    [...this.attachments, ...this.viewAttachments].forEach(att => {
      if (att.uploading) return;
      if (this.getAttachmentKind(att) !== kind) return;
      const url = this.getAttachmentUrl(att);
      if (url) out.add(url);
    });
    return out;
  }

  private refreshAttachmentPreviewBlobs(): void {
    this.refreshPhotoPreviewBlobs(); this.refreshVideoPreviewBlobs();
    this.refreshAudioPreviewBlobs(); this.refreshPdfPreviewBlobs();
  }

  private clearAttachmentPreviewCache(): void {
    Object.values(this.photoPreviewBlobUrls).forEach(b => URL.revokeObjectURL(b)); this.photoPreviewBlobUrls = {};
    Object.values(this.videoPreviewBlobUrls).forEach(b => URL.revokeObjectURL(b)); this.videoPreviewBlobUrls = {};
    this.videoThumbnailUrls = {};
    Object.values(this.audioPreviewBlobUrls).forEach(b => URL.revokeObjectURL(b)); this.audioPreviewBlobUrls = {};
    this.pdfPreviewDataCache = {};
  }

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
    Object.keys(this.videoPreviewBlobUrls).forEach(k => { if (!active.has(k)) { URL.revokeObjectURL(this.videoPreviewBlobUrls[k]); delete this.videoPreviewBlobUrls[k]; } });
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
      } catch { }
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
    Object.keys(this.audioPreviewBlobUrls).forEach(k => { if (!active.has(k)) { URL.revokeObjectURL(this.audioPreviewBlobUrls[k]); delete this.audioPreviewBlobUrls[k]; } });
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
        if (settled) return; settled = true; window.clearTimeout(timeoutId);
        video.pause(); video.removeAttribute('src'); video.load(); resolve(value);
      };
      const captureFrame = () => {
        if (captureScheduled) return; captureScheduled = true;
        window.setTimeout(() => {
          try {
            const w = video.videoWidth, h = video.videoHeight;
            if (!w || !h) return done(null);
            const canvas = document.createElement('canvas'); canvas.width = w; canvas.height = h;
            const ctx = canvas.getContext('2d');
            if (!ctx) return done(null);
            ctx.drawImage(video, 0, 0, w, h); done(canvas.toDataURL('image/jpeg', 0.85));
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
        try { if (Math.abs(video.currentTime - target) < 0.001) captureFrame(); else video.currentTime = target; }
        catch { captureFrame(); }
      };
      video.addEventListener('error', () => done(null), { once: true });
      video.addEventListener('loadeddata', () => seekToFrame(), { once: true });
      video.addEventListener('loadedmetadata', () => { if (video.readyState >= HTMLMediaElement.HAVE_CURRENT_DATA) seekToFrame(); }, { once: true });
      video.src = url; video.load();
    });
  }

  // ── Followups ─────────────────────────────────────────────────────────────

  addFollowup(): void {
    if (this.followupForm.invalid) { this.followupForm.markAllAsTouched(); return; }
    const val = this.followupForm.getRawValue() as FollowupDto;
    if (this.editingFollowupIndex !== null) {
      this.followups[this.editingFollowupIndex] = val; this.editingFollowupIndex = null;
    } else { this.followups = [...this.followups, val]; }
    this.followupForm.reset({ followupDate: this.today(), status: this.defaultFollowupStatus, closedRemark: '' });
  }

  editFollowup(i: number): void { this.editingFollowupIndex = i; this.followupForm.patchValue(this.followups[i]); }

  removeFollowup(i: number): void {
    this.followups = this.followups.filter((_, idx) => idx !== i);
    if (this.editingFollowupIndex === i) { this.editingFollowupIndex = null; this.followupForm.reset({ followupDate: this.today(), status: this.defaultFollowupStatus, closedRemark: '' }); }
  }

  // ── Save ───────────────────────────────────────────────────────────────────

  saveForm(): void {
    if (this.complaintForm.invalid) {
      Object.keys(this.complaintForm.controls).forEach(k => (this.complaintForm.get(k) as FormControl).markAsTouched({ onlySelf: true }));
      this.activeTab = 'details'; return;
    }

    const targetStatus = this.complaintForm.get('complaintStatus')?.value;
    if (this.selectedStatusRequiresQualityFields) {
      const rootCause        = (this.complaintForm.get('rootCause')?.value || '').trim();
      const solutionProvided = (this.complaintForm.get('solutionProvided')?.value || '').trim();
      const correctiveAction = (this.complaintForm.get('correctiveAction')?.value || '').trim();
      const preventiveAction = (this.complaintForm.get('preventiveAction')?.value || '').trim();
      if (!rootCause || !solutionProvided || !correctiveAction || !preventiveAction) {
        this.notify.notify('warning', 'Root Cause, Solution Provided, and CAPA (Corrective & Preventive Action) are required.');
        this.activeTab = 'details';
        return;
      }
    }
    if (targetStatus === 'CLOSED' || targetStatus === 'REJECTED') {
      const closedRemark = (this.complaintForm.get('closedRemark')?.value || '').trim();
      if (!closedRemark) {
        this.notify.notify('warning', `Please provide a closing remark before marking this complaint as ${this.fmtStatus(targetStatus)}.`);
        return;
      }
    }

     if (!this.selectedProducts || this.selectedProducts.length === 0) {
    this.notify.notify('warning', 'Please add at least one product.');
    this.activeTab = 'details';
    return;
  }

  // Quantity validation
  const invalidProduct = this.selectedProducts.find(
    p => p.quantity == null ||  Number(p.quantity) <= 0
  );

  if (invalidProduct) {
    this.notify.notify('warning', 'Please enter a valid quantity for all products.');
    this.activeTab = 'details';
    return;
  }

    if (this.attachments.some(a => a.uploading)) {
      this.notify.notify('warning', 'Please wait — file upload in progress.'); return;
    }
    const raw  = this.complaintForm.getRawValue();
    const cust = this.customers.find(c => c.customerId === raw.customerId);
    const eng  = this.engineers.find(e => e.engineerId === raw.serviceEngineerId);

    const payload: any = {
      ...raw,
      customerName:        cust?.customerName     ?? raw.customerId        ?? '',
      serviceEngineerName: eng?.engineerName      ?? raw.serviceEngineerId ?? '',
      documentNumber:      this.selectedDocNum,
      documentName:        this.selectedDocName,
      productList:         this.selectedProducts.map(p => ({
        id:             p.id ?? null,
        productCode:    p.productCode,
        productName:    p.productName,
        quantity:       p.quantity ?? null
      })),
      followups:        this.followups,
      existingImageIds: this.existingImages.map((i: ComplaintImageDto) => i.id).filter(Boolean),
      attachments: this.attachments
        .filter(a => !a.uploading && (a.id != null || a.fileId != null))
        .map(a => ({ id: a.id, fileId: a.fileId, fileName: a.fileName, fileUrl: a.fileUrl, fileType: a.fileType, fileSize: a.fileSize }))
    };

    if (this.editMode) payload.id = this.selectedId;

    const fd = new FormData();
    fd.append('complaint', new Blob([JSON.stringify(payload)], { type: 'application/json' }));

    const endpoint = this.editMode ? 'complaint/update' : 'complaint/create';
    this.auth.UPLOAD(endpoint, fd).then((res: any) => {
      if (!this.isSuccess(res)) { this.notify.notify('error', res?.message || (this.editMode ? 'Update failed' : 'Create failed')); return; }
      this.notify.notify('success', this.editMode ? 'Complaint updated' : 'Complaint created');
      this.closeModal(); this.loadComplaints(); this.loadCount();
    }).catch(() => this.notify.notify('error', 'Error saving complaint'));
  }

  // ── Load ───────────────────────────────────────────────────────────────────

  loadComplaints(): void {
    this.loading = true;
    const payload = { page: this.currentPage - 1, size: this.pageSize, search: this.searchText || '', startDate: this.startDate || '', endDate: this.endDate || '', status: this.statusFilter || '' ,  customerId: this.customerFilter || '' };
    this.auth.createService('complaint/page', payload)
      .then((d: any) => { this.complaints = d?.content || []; this.totalItems = d?.totalElements || 0; this.loading = false; })
      .catch(() => { this.complaints = []; this.totalItems = 0; this.loading = false; });
  }

  loadCount(): void {
    this.auth.queryService('complaint/count', {}).then((d: any) => this.count = d).catch(() => this.count = null);
  }

  // ── Filter / Pagination ────────────────────────────────────────────────────

  onSearch(): void {
    if (this._searchDebounce) clearTimeout(this._searchDebounce);
    this._searchDebounce = setTimeout(() => { this.currentPage = 1; this.loadComplaints(); }, 400);
  }

  onFilter(): void { this.currentPage = 1; this.loadComplaints(); }
  onStatusCardClick(status: ComplaintStatus | ''): void { this.statusFilter = status; this.onFilter(); }

  clearFilters(): void {
    this.searchText = '';  this.customerFilter = '';  this.statusFilter = ''; this.startDate = this.daysAgo(30); this.endDate = this.today(); this.currentPage = 1; this.loadComplaints();
  }

  get totalPages(): number { return Math.ceil(this.totalItems / this.pageSize) || 1; }
  get pageRangeText(): string {
    if (this.totalItems === 0) return 'No complaints found';
    const s = (this.currentPage - 1) * this.pageSize + 1;
    const e = Math.min(this.currentPage * this.pageSize, this.totalItems);
    return `Showing ${s}–${e} of ${this.totalItems} complaints`;
  }
  changePage(p: number): void { if (p < 1 || p > this.totalPages) return; this.currentPage = p; this.loadComplaints(); }

  // ── Delete ─────────────────────────────────────────────────────────────────

  openDelete(item: ComplaintDto): void {
    if (item.id == null) return; this.rowToDelete = item; this.deleting = false;
    this.modal.open(this.deleteModalRef, { size: 'sm', backdrop: 'static' });
  }

  deleteRow(): void {
    if (this.rowToDelete?.id == null) return; this.deleting = true;
    this.auth.deleteService('complaint', this.rowToDelete.id).then((res: any) => {
      this.deleting = false;
      if (this.isSuccess(res) || this.isDeleteOk(res)) {
        this.notify.notify('success', 'Complaint deleted'); this.rowToDelete = null; this.modal.dismissAll();
        if (this.complaints.length === 1 && this.currentPage > 1) this.currentPage--;
        this.loadComplaints(); this.loadCount();
      } else { this.notify.notify('error', res?.message || 'Delete failed'); this.modal.dismissAll(); }
    }).catch(() => { this.deleting = false; this.modal.dismissAll(); });
  }

  // ── Export ─────────────────────────────────────────────────────────────────

  // exportCsv(): void {
  //   if (!this.complaints.length) return;
  //   const headers = ['Code','Customer','Engineer','Type','Mode','Priority','Status','Date'];
  //   const rows = this.complaints.map(r => [r.code, r.customerName, r.serviceEngineerName, r.complaintType, r.complaintMode, r.priority, r.complaintStatus, r.complaintDate]);
  //   const csv = [headers, ...rows].map(cols => cols.map((v: any) => `"${String(v ?? '').replace(/"/g, '""')}"`).join(',')).join('\n');
  //   const url = URL.createObjectURL(new Blob([csv], { type: 'text/csv;charset=utf-8;' }));
  //   const a = document.createElement('a'); a.href = url; a.download = `complaints-${this.today()}.csv`; a.click(); URL.revokeObjectURL(url);
  // }

exportCsv(): void {
  const payload = {
    search: this.searchText || '',
    status: this.statusFilter || '',
    startDate: this.startDate || '',
    endDate: this.endDate || '',
    customerId: this.customerFilter || ''
  };

  this.auth
    .exportService(
      `complaint/export`,payload)
    .then((blob: Blob) => {
      const objectUrl = window.URL.createObjectURL(blob);

      const link = document.createElement('a');
      link.href = objectUrl;
      link.download = `complaints-${this.today()}.xlsx`;

      document.body.appendChild(link);
      link.click();

      document.body.removeChild(link);
      window.URL.revokeObjectURL(objectUrl);
    })
    .catch((err) => {
      console.error(err);
      this.notify.notify('error', 'Export failed. Please try again.');
    });
}



  // ── Badge helpers ──────────────────────────────────────────────────────────

  statusClass(s: string): string {
    return ({ OPEN: 'badge-open', IN_PROGRESS: 'badge-inprogress', RESOLVED: 'badge-resolved', CLOSED: 'badge-closed', REJECTED: 'badge-rejected' } as any)[s] ?? '';
  }
  priorityClass(p: string): string {
    return ({ LOW: 'badge-low', MEDIUM: 'badge-medium', HIGH: 'badge-high', CRITICAL: 'badge-critical' } as any)[p] ?? '';
  }
  fmtStatus(v: string): string   { return v ? v.replace(/_/g, ' ') : '—'; }
  fmtPriority(v: string): string { return v ? v.charAt(0) + v.slice(1).toLowerCase() : '—'; }
  fmtMode(v: string): string     { return this.modeOptions.find(m => m.value === v)?.label ?? v ?? '—'; }
  fmtFileSize(bytes?: number): string {
    if (bytes == null) return '';
    if (bytes < 1024) return `${bytes} B`;
    if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
    return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
  }

  today(): string { return new Date().toISOString().split('T')[0]; }
  daysAgo(n: number): string { const d = new Date(); d.setDate(d.getDate() - n); return d.toISOString().split('T')[0]; }

  private isSuccess(res: any): boolean {
    if (!res) return false;
    const code = res?.code;
    if (code !== undefined) return code === '0000' || code === 0 || code === '200' || code === 200;
    if (res?.success === true) return true;
    if (res?.error || res?.errors) return false;
    return !!(res?.id);
  }
  private isDeleteOk(res: any): boolean {
    if (res == null || res === '') return true;
    if (typeof res === 'object' && !Object.keys(res).length) return true;
    return false;
  }

  // ── GR Numbers ────────────────────────────────────────────────────────────

  // private loadGrNumbers(): void {
  //   this.grNumbersLoading = true;

  //   this.auth.queryService(`quality-inspections/complaints/gr-numbers/${this.selectedCustomerId}`, {})
  //     .then((data: any) => { this.grNumbers = (Array.isArray(data) ? data : []).map((g: any) => this.normalizeGrNumberOption(g)); })
  //     .catch(() => this.grNumbers = [])
  //     .finally(() => this.grNumbersLoading = false);
  // }
private loadGrNumbers(): void {
  if (!this.selectedCustomerId) return;   // ← guard

  this.grNumbersLoading = true;
  this.auth.queryService(
    `quality-inspections/complaints/gr-numbers/${this.selectedCustomerId}`, {}
  )
  .then((data: any) => {
    this.grNumbers = (Array.isArray(data) ? data : [])
      .map((g: any) => this.normalizeGrNumberOption(g));
  })
  .catch(() => this.grNumbers = [])
  .finally(() => this.grNumbersLoading = false);
}
  onGrNumberChange(docNum: number | null): void {
    this.deliveryProducts = []; this.selectedProducts = [];
    if (docNum == null) return;
    this.loadProductsByDocNum(docNum);
  }

  private loadProductsByDocNum(docNumObj: any): void {
    this.productsLoading = true;
    const docNum = typeof docNumObj === 'object' ? docNumObj?.docNum : docNumObj;
    this.auth.queryService(`complaint/products/${docNum}`, {})
      .then((data: any) => {
        this.deliveryProducts = (Array.isArray(data) ? data : []).map((p: any) => this.normalizeProductOption(p));
      })
      .catch(() => this.deliveryProducts = [])
      .finally(() => this.productsLoading = false);
  }

  private normalizeProductOption(raw: any): ComplaintProductDto {
    const productCode = raw?.productCode ?? ''; const productName = raw?.productName ?? '';
    return { id: raw?.id ?? null, productCode, productName, label: productCode && productName ? `${productCode} - ${productName}` : (productName || productCode) };
  }

  private normalizeCustomerOption(raw: any): CustomerDto {
    const cardCode = raw?.cardCode ?? ''; const cardName = raw?.cardName ?? '';
    const customerName = cardCode && cardName ? `${cardCode} - ${cardName}` : (cardName || cardCode);
    return { customerId: raw?.id ?? raw?.customerId, customerName, cardCode, cardName };
  }

  private normalizeGrNumberOption(raw: any): GrNumberDto {
    const docNum = raw?.docNum; const cardName = raw?.cardName ?? '';
    return { docNum, cardName, label: docNum != null ? `${docNum} - ${cardName}` : cardName };
  }

 private resolveGrNumberValue(grNumber: string | number | null | undefined): number | null {
  if (grNumber == null || grNumber === '') return null;
  const match = this.deliveries.find(d => String(d.docEntry) === String(grNumber));
  if (match) return match.docEntry;
  const parsed = Number(grNumber);
  return Number.isFinite(parsed) ? parsed : null;
}

get grNumberDisplayValue(): string {
  const v = this.complaintForm?.get('grNumber')?.value;
  if (v == null || v === '') return '';
  return this.deliveries.find(d => String(d.docEntry) === String(v))?.label ?? String(v);
}

get viewGrNumberDisplayValue(): string {
  if (!this.viewRow?.grNumber) return '—';
  return this.deliveries.find(d => String(d.docEntry) === String(this.viewRow?.grNumber))?.label
    ?? String(this.viewRow.grNumber);
}

  get viewProductListDisplayValue(): string {
    const products = this.viewRow?.productList;
    if (!Array.isArray(products) || !products.length) return '—';
    return products.map(p => p.productCode && p.productName ? `${p.productCode} - ${p.productName}` : (p.productName || p.productCode)).join(', ');
  }

  formValidAndTouched(controlName: string): boolean {
    if (!this.complaintForm) return false;
    const control = this.complaintForm.get(controlName);
    return !!(control && control.invalid && (control.touched || control.dirty));
  }

  getFieldError(controlName: string, label: string): string {
    const c = this.complaintForm?.get(controlName);
    if (!c || !(c.touched || c.dirty) || !c.errors) return '';
    if (c.errors['required'])  return `${label} is required.`;
    if (c.errors['maxlength']) return `${label} cannot exceed ${c.errors['maxlength'].requiredLength} characters.`;
    return '';
  }
  /** A status can't be picked again if a *different* followup already has it. */
isStatusOptionDisabled(status: string): boolean {
  return this.followups.some((f, idx) => f.status === status && idx !== this.editingFollowupIndex);
}

private loadCustomerFilterOptions(): void {
  this.customerFilterLoading = true;
  this.auth.queryService('complaint/complaints/customers', {})
    .then((res: any) => {
      const arr = Array.isArray(res) ? res : (res?.data ?? []);
      this.customerFilterOptions = arr.map((c: any) => this.normalizeCustomerFilterOption(c));
    })
    .catch(() => { this.customerFilterOptions = []; })
    .finally(() => { this.customerFilterLoading = false; });
}
private normalizeCustomerFilterOption(raw: any): { id: string | number; label: string } {
  const id = raw?.id ?? raw?.customerId;
  const cardCode = raw?.cardCode ?? '';
  const cardName = raw?.cardName ?? '';
  const label = cardCode && cardName ? `${cardCode} - ${cardName}` : (cardName || cardCode || String(id));
  return { id, label };
}
}
