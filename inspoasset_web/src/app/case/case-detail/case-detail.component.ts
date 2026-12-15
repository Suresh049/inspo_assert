import { ChangeDetectorRef, Component, OnDestroy, OnInit, TemplateRef } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { FormBuilder, FormControl, FormGroup, Validators } from '@angular/forms';
import { DatePipe } from '@angular/common';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { AuthService } from 'src/app/services/auth.service';
import { LangService } from 'src/app/lang.service';
import { NotifierService } from 'angular-notifier';

@Component({
  selector: 'app-case-detail',
  templateUrl: './case-detail.component.html',
  styleUrls: ['./case-detail.component.scss']
})
export class CaseDetailComponent implements OnInit, OnDestroy {  caseIdValue: any;
  caseData: any;
  legalBasisList: any = [];
  milestonesList: any = [];
  judgmentsList: any = [];
  caseAssets: any = [];
  caseDocuments: any = [];
  availableAssets: any = [];

  viewDocumentRow: any = null;
  viewDocumentPreviewUrl = '';
  viewDocumentPreviewSourceUrl = '';
  viewDocumentPreviewLoading = false;
  private viewDocumentPreviewObjectUrl: string | null = null;

  documentMediaPreviewOpen = false;
  documentMediaPreviewType: 'PHOTO' | 'VIDEO' | 'AUDIO' | 'PDF' | null = null;
  documentMediaPreviewUrl = '';
  documentMediaPreviewPdfSrc: string | Uint8Array | null = null;
  documentMediaPreviewPdfIframeUrl: SafeResourceUrl | null = null;
  documentMediaPreviewLoading = false;
  downloadingDocumentFileId: string | null = null;
  private pdfPreviewDataCache: Record<string, Uint8Array> = {};
  private readonly documentMediaPreviewBodyClass = 'case-document-media-preview-active';

  public legalBasisForm: FormGroup | any;  public milestoneForm: FormGroup | any;
  public judgmentForm: FormGroup | any;
  public assetLinkForm: FormGroup | any;
  public documentsForm: FormGroup | any;

  basisTypes = [
    { value: 'WARRANT', label: 'Warrant' },
    { value: 'COURT_ORDER', label: 'Court Order' },
    { value: 'FORFEITURE_RULING', label: 'Forfeiture Ruling' },
    { value: 'SEIZURE_ORDER', label: 'Seizure Order' },
    { value: 'CUSTOM', label: 'Custom' }
  ];

  milestoneTypes = [
    { value: 'HEARING', label: 'Hearing' },
    { value: 'TRIAL', label: 'Trial' },
    { value: 'MOTION', label: 'Motion' },
    { value: 'SETTLEMENT', label: 'Settlement' },
    { value: 'APPEAL', label: 'Appeal' },
    { value: 'JUDGMENT', label: 'Judgment' }
  ];

  outcomeTypes = [
    { value: 'PENDING', label: 'Pending' },
    { value: 'APPROVED', label: 'Approved' },
    { value: 'DENIED', label: 'Denied' },
    { value: 'DISMISSED', label: 'Dismissed' }
  ];

  judgmentTypes = [
    { value: 'FORFEITURE', label: 'Forfeiture' },
    { value: 'RETURN', label: 'Return' },
    { value: 'DISMISSAL', label: 'Dismissal' },
    { value: 'SETTLEMENT', label: 'Settlement' }
  ];

  assetStatuses = [
    { value: 'ACTIVE', label: 'Active' },
    { value: 'RELEASED', label: 'Released' },
    { value: 'FORFEITED', label: 'Forfeited' }
  ];

  private readonly notifier: NotifierService;

  constructor(
    private auth: AuthService,
    private fb: FormBuilder,
    private notifierService: NotifierService,
    private router: Router,
    private lang: LangService,
    private route: ActivatedRoute,
    private datePipe: DatePipe,
    private modalService: NgbModal,
    private sanitizer: DomSanitizer,
    private cdr: ChangeDetectorRef
  ) {    this.notifier = notifierService;
    this.route.params.subscribe((params: any) => {
      let l = params["language"];
      this.caseIdValue = params["caseId"];
      lang.changeLang(l);
    });
  }

  ngOnInit(): void {
    this.initForms();
    this.queryById(this.caseIdValue);
    this.queryAssets();
  }

  ngOnDestroy(): void {
    this.closeDocumentMediaPreview();
    this.releaseViewDocumentPreviewUrl();
  }

  backToList(): void {    const lang = this.lang.getLanguage();
    this.router.navigate(['/', lang, 'home', 'cases']);
  }

  getStatusClass(status: string): string {
    if (status === 'OPEN') return 'case-badge-open';
    if (status === 'CLOSED') return 'case-badge-closed';
    if (status === 'PENDING') return 'case-badge-pending';
    return 'case-badge-default';
  }

  getBasisTypeLabel(value: string): string {
    const t = this.basisTypes.find(x => x.value === value);
    return t ? t.label : value || '—';
  }

  getMilestoneTypeLabel(value: string): string {
    const t = this.milestoneTypes.find(x => x.value === value);
    return t ? t.label : value || '—';
  }

  getOutcomeLabel(value: string): string {
    const t = this.outcomeTypes.find(x => x.value === value);
    return t ? t.label : value || '—';
  }

  getJudgmentTypeLabel(value: string): string {
    const t = this.judgmentTypes.find(x => x.value === value);
    return t ? t.label : value || '—';
  }

  private toggleModalBody(show: boolean): void {
    const body = document.getElementsByTagName('body')[0];
    if (show) body.classList.add('modal-open');
    else body.classList.remove('modal-open');
  }

  initForms(): void {
    this.legalBasisForm = this.fb.group({
      basisType: ['', Validators.required],
      basisTypeCustom: [''],
      documentNumber: ['', Validators.required],
      issuedDate: ['', Validators.required],
      issuedBy: ['', Validators.required],
      expiryDate: [''],
      description: [''],
      isActive: [true]
    });

    this.milestoneForm = this.fb.group({
      milestoneType: ['', Validators.required],
      milestoneDate: ['', Validators.required],
      description: [''],
      outcome: ['PENDING'],
      notes: ['']
    });

    this.judgmentForm = this.fb.group({
      judgmentType: ['', Validators.required],
      judgmentDate: ['', Validators.required],
      judgmentAmount: [''],
      description: [''],
      notes: [''],
      isFinal: [false]
    });

    this.assetLinkForm = this.fb.group({
      assetId: ['', Validators.required],
      linkReason: ['', Validators.required],
      status: ['ACTIVE']
    });

    this.documentsForm = this.fb.group({
      file: [''],
      description: ['']
    });
  }

  public queryById(id: any): void {
    this.auth.openSpinner();
    this.auth.queryService('case/' + id).then((data: any) => {
      this.auth.closeSpinner();
      this.caseData = data;
      this.queryLegalBasis();
      this.queryMilestones();
      this.queryJudgments();
      this.queryCaseAssets();
      this.queryCaseDocuments();
    }).catch((err) => {
      this.auth.closeSpinner();
      console.log(err);
    });
  }

  queryLegalBasis(): void {
    this.auth.queryService('legalBasis/case/' + this.caseIdValue).then((data: any) => {
      this.legalBasisList = data || [];
    }).catch((err) => {
      console.log(err);
    });
  }

  queryMilestones(): void {
    this.auth.queryService('courtMilestone/case/' + this.caseIdValue).then((data: any) => {
      this.milestonesList = data || [];
    }).catch((err) => {
      console.log(err);
    });
  }

  queryJudgments(): void {
    this.auth.queryService('judgment/case/' + this.caseIdValue).then((data: any) => {
      this.judgmentsList = data || [];
    }).catch((err) => {
      console.log(err);
    });
  }

  queryCaseAssets(): void {
    this.auth.queryService('caseAssetMapping/case/' + this.caseIdValue).then((data: any) => {
      this.caseAssets = data || [];
    }).catch((err) => {
      console.log(err);
    });
  }

  queryCaseDocuments(): void {
    if (!this.caseIdValue) {
      this.caseDocuments = [];
      return;
    }
    this.auth.queryService(`caseDocuments/${this.caseIdValue}`).then((res: any) => {
      const rows = Array.isArray(res?.data) ? res.data : (Array.isArray(res) ? res : []);
      this.caseDocuments = rows.map((doc: any) => this.normalizeCaseDocument(doc));
    }).catch((err) => {
      console.log(err);
      this.caseDocuments = [];
    });
  }

  private normalizeCaseDocument(doc: any): any {
    const fileRef = doc?.fileUrl || doc?.url || doc?.fileId || '';
    const downloadUrl = this.auth.resolveFileDownloadUrl(fileRef) || doc?.url || '';
    return {
      ...doc,
      url: downloadUrl,
      downloadUrl
    };
  }

  queryAssets(): void {
    this.auth.queryService("assets", {}).then((data: any) => {
      this.availableAssets = data || [];
    }).catch((err) => {
      console.log(err);
    });
  }

  // Legal Basis Methods
  openLegalBasisForm(): void {
    const el = document.getElementById("legalBasisForm");
    el?.classList.remove("hide");
    el?.classList.add("show");
    this.toggleModalBody(true);
  }

  closeLegalBasisForm(): void {
    const el = document.getElementById("legalBasisForm");
    el?.classList.remove("show");
    el?.classList.add("hide");
    this.toggleModalBody(false);
    this.legalBasisForm.reset({ isActive: true });
  }

  submitLegalBasis(): void {
    if (this.legalBasisForm.valid) {
      this.auth.openSpinner();
      const formData = { ...this.legalBasisForm.value, caseId: this.caseIdValue };
      this.auth.createService("legalBasis", formData).then((data: any) => {
        this.auth.closeSpinner();
        this.closeLegalBasisForm();
        this.queryLegalBasis();
        this.notifier.notify("success", "Legal basis added successfully");
      }).catch((err) => {
        this.auth.closeSpinner();
        this.notifier.notify("error", "Error adding legal basis");
        console.log(err);
      });
    }
  }

  deleteLegalBasis(legalBasisId: string): void {
    this.auth.openSpinner();
    this.auth.deleteService("legalBasis", legalBasisId).then((data: any) => {
      this.auth.closeSpinner();
      this.queryLegalBasis();
      this.notifier.notify("success", "Legal basis deleted successfully");
    }).catch((err) => {
      this.auth.closeSpinner();
      console.log(err);
    });
  }

  // Milestone Methods
  openMilestoneForm(): void {
    const el = document.getElementById("milestoneForm");
    el?.classList.remove("hide");
    el?.classList.add("show");
    this.toggleModalBody(true);
  }

  closeMilestoneForm(): void {
    const el = document.getElementById("milestoneForm");
    el?.classList.remove("show");
    el?.classList.add("hide");
    this.toggleModalBody(false);
    this.milestoneForm.reset({ outcome: 'PENDING' });
  }

  submitMilestone(): void {
    if (this.milestoneForm.valid) {
      this.auth.openSpinner();
      const formData = { ...this.milestoneForm.value, caseId: this.caseIdValue };
      this.auth.createService("courtMilestone", formData).then((data: any) => {
        this.auth.closeSpinner();
        this.closeMilestoneForm();
        this.queryMilestones();
        this.notifier.notify("success", "Milestone added successfully");
      }).catch((err) => {
        this.auth.closeSpinner();
        this.notifier.notify("error", "Error adding milestone");
        console.log(err);
      });
    }
  }

  deleteMilestone(milestoneId: string): void {
    this.auth.openSpinner();
    this.auth.deleteService("courtMilestone", milestoneId).then((data: any) => {
      this.auth.closeSpinner();
      this.queryMilestones();
      this.notifier.notify("success", "Milestone deleted successfully");
    }).catch((err) => {
      this.auth.closeSpinner();
      console.log(err);
    });
  }

  // Judgment Methods
  openJudgmentForm(): void {
    const el = document.getElementById("judgmentForm");
    el?.classList.remove("hide");
    el?.classList.add("show");
    this.toggleModalBody(true);
  }

  closeJudgmentForm(): void {
    const el = document.getElementById("judgmentForm");
    el?.classList.remove("show");
    el?.classList.add("hide");
    this.toggleModalBody(false);
    this.judgmentForm.reset({ isFinal: false });
  }

  submitJudgment(): void {
    if (this.judgmentForm.valid) {
      this.auth.openSpinner();
      const formData = { ...this.judgmentForm.value, caseId: this.caseIdValue };
      this.auth.createService("judgment", formData).then((data: any) => {
        this.auth.closeSpinner();
        this.closeJudgmentForm();
        this.queryJudgments();
        this.notifier.notify("success", "Judgment added successfully");
      }).catch((err) => {
        this.auth.closeSpinner();
        this.notifier.notify("error", "Error adding judgment");
        console.log(err);
      });
    }
  }

  deleteJudgment(judgmentId: string): void {
    this.auth.openSpinner();
    this.auth.deleteService("judgment", judgmentId).then((data: any) => {
      this.auth.closeSpinner();
      this.queryJudgments();
      this.notifier.notify("success", "Judgment deleted successfully");
    }).catch((err) => {
      this.auth.closeSpinner();
      console.log(err);
    });
  }

  // Asset Linking Methods
  openLinkAssetForm(): void {
    const el = document.getElementById("linkAssetForm");
    el?.classList.remove("hide");
    el?.classList.add("show");
    this.toggleModalBody(true);
  }

  closeLinkAssetForm(): void {
    const el = document.getElementById("linkAssetForm");
    el?.classList.remove("show");
    el?.classList.add("hide");
    this.toggleModalBody(false);
    this.assetLinkForm.reset({ status: 'ACTIVE' });
  }

  submitLinkAsset(): void {
    if (this.assetLinkForm.valid) {
      this.auth.openSpinner();
      const formData = {
        caseId: this.caseIdValue,
        assetId: this.assetLinkForm.value.assetId,
        linkReason: this.assetLinkForm.value.linkReason,
        status: this.assetLinkForm.value.status
      };
      this.auth.createService("caseAssetMapping", formData).then((data: any) => {
        this.auth.closeSpinner();
        this.closeLinkAssetForm();
        this.queryCaseAssets();
        this.notifier.notify("success", "Asset linked successfully");
      }).catch((err) => {
        this.auth.closeSpinner();
        this.notifier.notify("error", "Error linking asset");
        console.log(err);
      });
    }
  }

  unlinkAsset(mappingId: string): void {
    this.auth.openSpinner();
    this.auth.deleteService("caseAssetMapping", mappingId).then((data: any) => {
      this.auth.closeSpinner();
      this.queryCaseAssets();
      this.notifier.notify("success", "Asset unlinked successfully");
    }).catch((err) => {
      this.auth.closeSpinner();
      console.log(err);
    });
  }

  viewAsset(assetId: string): void {
    const lang = this.lang.getLanguage();
    this.router.navigate(['/', lang, 'home', 'asset-detail', assetId]);
  }

  // Document Methods
  openDocumentForm(): void {
    const el = document.getElementById("documentForm");
    el?.classList.remove("hide");
    el?.classList.add("show");
    this.toggleModalBody(true);
  }

  closeDocumentForm(): void {
    const el = document.getElementById("documentForm");
    el?.classList.remove("show");
    el?.classList.add("hide");
    this.toggleModalBody(false);
    this.documentsForm.reset();
  }

  onFileSelect(event: any): void {
    if (event?.target?.files?.length > 0) {
      const file = event.target.files[0];
      this.documentsForm.get('file')?.setValue(file);
      this.documentsForm.get('file')?.markAsTouched();
    }
  }

  onFileSubmit(): void {
    const file = this.documentsForm.get('file')?.value;
    if (!this.caseIdValue || !file) {
      this.documentsForm.get('file')?.markAsTouched({ onlySelf: true });
      this.notifier.notify('error', 'Please select a file to upload.');
      return;
    }

    const formData = new FormData();
    formData.append('file', file);
    formData.append('description', this.documentsForm.get('description')?.value ?? '');

    this.auth.openSpinner();
    this.auth.uploadCaseDocuments(this.caseIdValue, formData).then((data: any) => {
      this.auth.closeSpinner();
      if (data?.code && data.code !== '0000') {
        this.notifier.notify('error', data?.message || 'Failed to upload document');
        return;
      }
      this.closeDocumentForm();
      this.queryCaseDocuments();
      this.notifier.notify('success', data?.message || 'Document uploaded successfully');
    }).catch((err: any) => {
      this.auth.closeSpinner();
      this.notifier.notify('error', err?.error?.message || err?.message || 'Error uploading document');
      console.log(err);
    });
  }

  downloadCaseDocument(doc: any, event?: Event): void {
    event?.stopPropagation();
    const normalized = this.normalizeCaseDocument(doc);
    const sourceUrl = normalized.downloadUrl;
    const fileId = this.getDocumentDownloadKey(doc);
    if (!sourceUrl || !fileId || this.downloadingDocumentFileId) {
      return;
    }
    const fileName = String(doc?.fileName ?? '').trim() || 'document';
    this.downloadingDocumentFileId = fileId;
    this.cdr.markForCheck();
    this.auth.getMediaBlobUrl(sourceUrl).then((blobUrl) => {
      if (!blobUrl) {
        this.notifier.notify('error', 'Unable to download document.');
        return;
      }
      const anchor = document.createElement('a');
      anchor.href = blobUrl;
      anchor.download = fileName;
      anchor.rel = 'noopener';
      document.body.appendChild(anchor);
      anchor.click();
      document.body.removeChild(anchor);
      setTimeout(() => URL.revokeObjectURL(blobUrl), 15000);
    }).catch(() => {
      this.notifier.notify('error', 'Unable to download document.');
    }).finally(() => {
      this.downloadingDocumentFileId = null;
      this.cdr.markForCheck();
    });
  }

  isCaseDocumentDownloading(doc: any): boolean {
    const fileId = this.getDocumentDownloadKey(doc);
    return !!fileId && this.downloadingDocumentFileId === fileId;
  }

  private getDocumentDownloadKey(doc: any): string {
    return String(doc?.fileId || doc?.docId || doc?.id || '').trim();
  }

  getDocumentMediaType(doc: any): 'PHOTO' | 'VIDEO' | 'AUDIO' | 'PDF' | null {
    const type = String(doc?.fileType ?? '').toLowerCase();
    const name = String(doc?.fileName ?? '').toLowerCase();
    if (type.startsWith('image/')) return 'PHOTO';
    if (type.startsWith('video/')) return 'VIDEO';
    if (type.startsWith('audio/')) return 'AUDIO';
    if (type === 'application/pdf' || name.endsWith('.pdf')) return 'PDF';
    const imageExts = ['.jpg', '.jpeg', '.png', '.gif', '.webp', '.bmp', '.svg'];
    const videoExts = ['.mp4', '.webm', '.mov', '.avi', '.mkv', '.m4v'];
    const audioExts = ['.mp3', '.wav', '.ogg', '.oga', '.m4a', '.aac', '.flac', '.opus'];
    if (imageExts.some((ext) => name.endsWith(ext))) return 'PHOTO';
    if (videoExts.some((ext) => name.endsWith(ext))) return 'VIDEO';
    if (audioExts.some((ext) => name.endsWith(ext))) return 'AUDIO';
    return null;
  }

  isDocumentPreviewable(doc: any): boolean {
    return this.getDocumentMediaType(doc) != null;
  }

  formatDocumentFileSize(bytes: number | null | undefined): string {
    if (bytes == null || Number.isNaN(Number(bytes))) return '—';
    const size = Number(bytes);
    if (size < 1024) return `${size} B`;
    if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`;
    return `${(size / (1024 * 1024)).toFixed(1)} MB`;
  }

  openCaseDocumentView(doc: any, content: TemplateRef<any>): void {
    if (!doc) return;
    this.viewDocumentRow = this.normalizeCaseDocument(doc);
    this.viewDocumentPreviewUrl = '';
    this.viewDocumentPreviewSourceUrl = '';
    this.viewDocumentPreviewLoading = this.isDocumentPreviewable(this.viewDocumentRow);
    const modalRef = this.modalService.open(content, { size: 'lg', backdrop: 'static' });
    modalRef.result.finally(() => {
      this.closeDocumentMediaPreview();
      this.releaseViewDocumentPreviewUrl();
      this.viewDocumentRow = null;
      this.viewDocumentPreviewLoading = false;
      this.viewDocumentPreviewSourceUrl = '';
    });
    if (this.isDocumentPreviewable(this.viewDocumentRow)) {
      void this.loadDocumentPreview(this.viewDocumentRow);
    }
  }

  closeCaseDocumentView(modal: any): void {
    this.closeDocumentMediaPreview();
    modal.dismiss();
  }

  openDocumentFullPreview(): void {
    if (!this.viewDocumentRow) return;
    const type = this.getDocumentMediaType(this.viewDocumentRow);
    if (!type) {
      this.notifier.notify('warning', 'Preview is not available for this file type.');
      return;
    }
    if (type === 'PDF') {
      const sourceUrl = this.getDocumentPreviewUrl(this.viewDocumentRow);
      if (!sourceUrl) {
        this.notifier.notify('warning', 'Preview is not ready yet.');
        return;
      }
      void this.openPdfPreview(sourceUrl);
      return;
    }
    if (!this.viewDocumentPreviewUrl) {
      this.notifier.notify('warning', 'Preview is still loading.');
      return;
    }
    this.documentMediaPreviewType = type;
    this.documentMediaPreviewUrl = this.viewDocumentPreviewUrl;
    this.documentMediaPreviewPdfSrc = null;
    this.documentMediaPreviewPdfIframeUrl = null;
    this.documentMediaPreviewLoading = false;
    this.documentMediaPreviewOpen = true;
    document.body.classList.add(this.documentMediaPreviewBodyClass);
    this.cdr.markForCheck();
  }

  closeDocumentMediaPreview(): void {
    this.documentMediaPreviewOpen = false;
    this.documentMediaPreviewType = null;
    this.documentMediaPreviewUrl = '';
    this.documentMediaPreviewPdfSrc = null;
    this.documentMediaPreviewPdfIframeUrl = null;
    this.documentMediaPreviewLoading = false;
    document.body.classList.remove(this.documentMediaPreviewBodyClass);
    this.cdr.markForCheck();
  }

  private getDocumentPreviewUrl(doc: any): string {
    const fileUrl = String(doc?.fileUrl ?? '').trim();
    const fileId = String(doc?.fileId ?? '').trim();
    if (fileUrl) {
      return this.normalizeCaseDocument({ fileUrl, fileId }).downloadUrl;
    }
    if (fileId) {
      return this.auth.resolveFileDownloadUrl(fileId);
    }
    return doc?.downloadUrl || this.viewDocumentPreviewSourceUrl || '';
  }

  private async openPdfPreview(raw: string): Promise<void> {
    this.documentMediaPreviewOpen = true;
    this.documentMediaPreviewType = 'PDF';
    this.documentMediaPreviewUrl = '';
    this.documentMediaPreviewPdfSrc = null;
    this.documentMediaPreviewPdfIframeUrl = null;
    this.documentMediaPreviewLoading = true;
    document.body.classList.add(this.documentMediaPreviewBodyClass);
    this.cdr.markForCheck();

    if (/^(blob:|data:)/i.test(raw)) {
      this.documentMediaPreviewPdfSrc = raw;
      this.documentMediaPreviewLoading = false;
      this.cdr.markForCheck();
      return;
    }
    if (this.isDirectDisplayMediaUrl(raw)) {
      this.documentMediaPreviewPdfIframeUrl = this.sanitizer.bypassSecurityTrustResourceUrl(this.normalizeMediaDisplayUrl(raw));
      this.documentMediaPreviewLoading = false;
      this.cdr.markForCheck();
      return;
    }

    const cached = this.pdfPreviewDataCache[raw];
    if (cached) {
      this.documentMediaPreviewPdfSrc = cached;
      this.documentMediaPreviewLoading = false;
      this.cdr.markForCheck();
      return;
    }

    const data = await this.fetchPdfAsUint8Array(raw);
    if (!data) {
      this.closeDocumentMediaPreview();
      this.notifier.notify('error', 'Unable to load PDF preview.');
      this.cdr.markForCheck();
      return;
    }
    this.pdfPreviewDataCache[raw] = data;
    this.documentMediaPreviewPdfSrc = data;
    this.documentMediaPreviewLoading = false;
    this.cdr.markForCheck();
  }

  private async fetchPdfAsUint8Array(serverUrl: string): Promise<Uint8Array | null> {
    const u = (serverUrl || '').trim();
    if (!u || /^(blob:|data:)/i.test(u) || this.isDirectDisplayMediaUrl(u)) {
      return null;
    }
    const normalized = this.auth.resolveFileDownloadUrl(u);
    if (!normalized) return null;
    const token = localStorage.getItem('asatrax_token') ?? '';
    try {
      const resp = await fetch(normalized, {
        headers: { channel: 'WEB', Authorization: `Bearer ${token}` }
      });
      if (!resp.ok) return null;
      const buf = await resp.arrayBuffer();
      return buf.byteLength ? new Uint8Array(buf) : null;
    } catch {
      return null;
    }
  }

  private isDirectDisplayMediaUrl(url: string): boolean {
    const u = (url || '').trim();
    if (!u || /^(blob:|data:)/i.test(u) || !/^https?:\/\//i.test(u)) {
      return false;
    }
    if (u.includes('/uploads/')) return true;
    const filesDownloadPrefix = `${this.auth.BASE_URL}/files/download/`;
    const legacyDownloadPrefix = `${this.auth.BASE_URL}/download/`;
    if (u.startsWith(filesDownloadPrefix) || u.startsWith(legacyDownloadPrefix)) {
      return false;
    }
    if (/^\/?download\//i.test(u)) return false;
    try {
      const parsed = new URL(u);
      const apiBase = new URL(this.auth.BASE_URL);
      return parsed.origin !== apiBase.origin;
    } catch {
      return false;
    }
  }

  private normalizeMediaDisplayUrl(url: string): string {
    const u = (url || '').trim();
    if (!u) return '';
    try {
      const parsed = new URL(u);
      parsed.pathname = parsed.pathname
        .split('/')
        .map((segment) => {
          if (!segment) return segment;
          try {
            return encodeURIComponent(decodeURIComponent(segment));
          } catch {
            return encodeURIComponent(segment);
          }
        })
        .join('/');
      return parsed.toString();
    } catch {
      return encodeURI(u);
    }
  }

  private async loadDocumentPreview(doc: any): Promise<void> {
    this.releaseViewDocumentPreviewUrl();
    this.viewDocumentPreviewLoading = true;
    const sourceUrl = doc?.downloadUrl || this.auth.resolveFileDownloadUrl(doc?.fileUrl || doc?.fileId || '');
    this.viewDocumentPreviewSourceUrl = sourceUrl;
    const mediaType = this.getDocumentMediaType(doc);
    if (mediaType === 'PDF') {
      this.viewDocumentPreviewLoading = false;
      this.cdr.markForCheck();
      return;
    }
    try {
      const blobUrl = await this.auth.getMediaBlobUrl(sourceUrl);
      if (blobUrl) {
        this.viewDocumentPreviewObjectUrl = blobUrl;
        this.viewDocumentPreviewUrl = blobUrl;
      }
    } catch {
      this.notifier.notify('error', 'Unable to load preview.');
    } finally {
      this.viewDocumentPreviewLoading = false;
      this.cdr.markForCheck();
    }
  }

  private releaseViewDocumentPreviewUrl(): void {
    if (this.viewDocumentPreviewObjectUrl) {
      URL.revokeObjectURL(this.viewDocumentPreviewObjectUrl);
      this.viewDocumentPreviewObjectUrl = null;
    }
    this.viewDocumentPreviewUrl = '';
  }

  deleteDocument(fileId: string): void {    if (!fileId) {
      return;
    }
    this.auth.openSpinner();
    this.auth.deleteCaseDocument(fileId).then((data: any) => {
      this.auth.closeSpinner();
      if (data?.code && data.code !== '0000') {
        this.notifier.notify('error', data?.message || 'Failed to delete document');
        return;
      }
      this.caseDocuments = this.caseDocuments.filter(
        (doc: any) => (doc?.fileId || doc?.docId || doc?.id) !== fileId
      );
      this.queryCaseDocuments();
      this.notifier.notify('success', data?.message || 'Document deleted successfully');
    }).catch((err: any) => {
      this.auth.closeSpinner();
      this.notifier.notify('error', err?.error?.message || err?.message || 'Error deleting document');
      console.log(err);
    });
  }

}
