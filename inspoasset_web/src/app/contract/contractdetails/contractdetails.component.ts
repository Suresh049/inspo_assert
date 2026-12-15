import { ChangeDetectorRef, Component, OnDestroy, OnInit, TemplateRef } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { FormControl, FormBuilder, FormGroup, Validators } from '@angular/forms';
import { DatePipe } from '@angular/common';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { AuthService } from 'src/app/services/auth.service';
import { LangService } from 'src/app/lang.service';
import { NotifierService } from 'angular-notifier';


@Component({
  selector: 'app-contractdetails',
  templateUrl: './contractdetails.component.html',
  styleUrls: ['./contractdetails.component.scss']
})
export class ContractdetailsComponent implements OnInit, OnDestroy {

  documentsForm!: FormGroup;
  linkAssetForm!: FormGroup;
  contractIdValue: string | null = null;
  loading = true;
  loadError: string | null = null;
  contractDataById: any = null;
  contractAssets: any[] = [];
  contractDocument: any[] = [];
  vendorInfo: any = null;
  assets: any[] = [];

  pendingUnlinkAssetId: string | null = null;
  unlinkConfirmTitle = 'Asset';
  unlinkConfirmMessage = 'Are you sure you want to unlink this asset?';
  unlinkingPending = false;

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
  private pdfPreviewDataCache: Record<string, Uint8Array> = {};
  private readonly documentMediaPreviewBodyClass = 'contract-document-media-preview-active';

  private readonly notifier: NotifierService;

  constructor(
    private auth: AuthService,
    private fb: FormBuilder,
    notifierService: NotifierService,
    private router: Router,
    private lang: LangService,
    private route: ActivatedRoute,
    private datePipe: DatePipe,
    private modalService: NgbModal,
    private sanitizer: DomSanitizer,
    private cdr: ChangeDetectorRef
  ) {
    this.notifier = notifierService;
    this.route.params.subscribe((params: any) => {
      const l = params['language'];
      this.contractIdValue = params['contractId'];
      this.lang.changeLang(l);
    });
  }

  ngOnInit(): void {
    this.documentsForm = this.fb.group({
      file: [null, Validators.required],
      description: ['']
    });
    this.linkAssetForm = this.fb.group({ assetId: [null, Validators.required] });

    if (this.contractIdValue) {
      this.queryById(this.contractIdValue);
      this.queryContractAssets(this.contractIdValue);
      this.queryVendor(this.contractIdValue);
      this.loadActiveAssets();
    } else {
      this.loading = false;
      this.loadError = 'Invalid contract ID';
    }
  }

  ngOnDestroy(): void {
    this.closeDocumentMediaPreview();
    this.releaseViewDocumentPreviewUrl();
  }

  get currencyCode(): string {
    return this.contractDataById?.currency || 'USD';
  }

  get isExpired(): boolean {
    if (!this.contractDataById?.toDate) return false;
    return new Date(this.contractDataById.toDate) < new Date();
  }

  get isExpiringSoon(): boolean {
    if (!this.contractDataById?.toDate || this.isExpired) return false;
    const end = new Date(this.contractDataById.toDate);
    const days = Math.ceil((end.getTime() - Date.now()) / (24 * 60 * 60 * 1000));
    return days <= 30;
  }

  getStatusBadgeClass(): string {
    const s = (this.contractDataById?.status || '').toUpperCase();
    if (s === 'ACTIVE') return 'contract-detail-badge-success';
    if (s === 'PENDING_RENEWAL' || s === 'DRAFT') return 'contract-detail-badge-warning';
    if (s === 'EXPIRED' || s === 'TERMINATED') return 'contract-detail-badge-danger';
    return 'contract-detail-badge-secondary';
  }

  get activeAssetsForLink(): any[] {
    const linkedIds = new Set(
      (this.contractAssets || []).map((a: any) => String(a?.assetId ?? a?.assetTag ?? ''))
    );
    return this.assets.filter((a) => {
      if (!this.isAssetRecordActive(a)) return false;
      const id = String(a?.assetId ?? a?.id ?? '');
      return id && !linkedIds.has(id);
    });
  }

  openDocument() {
    const mdW = document.getElementById('documentForm');
    mdW?.classList.remove('hide');
    mdW?.classList.add('show');
  }

  closeDocument() {
    const mdW = document.getElementById('documentForm');
    mdW?.classList.remove('show');
    mdW?.classList.add('hide');
    this.documentsForm.reset();
  }

  openLinkAsset(): void {
    const mdW = document.getElementById('linkAssetForm');
    mdW?.classList.remove('hide');
    mdW?.classList.add('show');
  }

  closeLinkAsset(): void {
    const mdW = document.getElementById('linkAssetForm');
    mdW?.classList.remove('show');
    mdW?.classList.add('hide');
    this.linkAssetForm.reset();
  }

  unlinkAsset(asset: any, content: TemplateRef<any>): void {
    const assetId = String(asset?.assetId ?? asset?.assetTag ?? asset?.id ?? '').trim();
    if (!assetId) {
      this.notifier.notify('error', 'Unable to identify asset');
      return;
    }
    this.pendingUnlinkAssetId = assetId;
    this.unlinkConfirmTitle = 'Asset';
    this.unlinkConfirmMessage = 'Are you sure you want to unlink this asset?';
    this.modalService.open(content, { ariaLabelledBy: 'unlink-confirm-title', size: 'sm', backdrop: 'static' });
  }

  closeUnlinkConfirmModal(): void {
    this.pendingUnlinkAssetId = null;
    this.unlinkingPending = false;
    this.modalService.dismissAll();
  }

  confirmPendingUnlink(): void {
    const assetId = this.pendingUnlinkAssetId;
    const contractId = this.contractIdValue;
    if (!assetId || !contractId || this.unlinkingPending) {
      return;
    }
    this.unlinkingPending = true;
    this.auth.openSpinner();
    this.auth
      .deleteService(`contractMapping/${assetId}`, contractId)
      .then((data: any) => {
        this.auth.closeSpinner();
        this.unlinkingPending = false;
        if (data?.code && data.code !== '0000') {
          this.notifier.notify('error', data?.message || 'Error unlinking asset');
          return;
        }
        this.contractAssets = this.contractAssets.filter(
          (a: any) => String(a?.assetId ?? a?.assetTag ?? a?.id ?? '') !== assetId
        );
        this.notifier.notify('success', data?.message || 'Asset unlinked successfully');
        this.closeUnlinkConfirmModal();
        this.queryContractAssets(contractId);
      })
      .catch((err: any) => {
        this.auth.closeSpinner();
        this.unlinkingPending = false;
        this.notifier.notify('error', err?.error?.message || err?.message || 'Error unlinking asset');
      });
  }

  loadActiveAssets(): void {
    this.auth.queryService('assets', {}).then((data: any) => {
      this.assets = Array.isArray(data) ? data : (data?.data ?? data?.list ?? []);
    }).catch(() => {
      this.assets = [];
    });
  }

  submitLinkAsset(): void {
    if (!this.linkAssetForm.valid) {
      Object.keys(this.linkAssetForm.controls).forEach((field) => {
        const control = this.linkAssetForm.get(field);
        if (control instanceof FormControl) {
          control.markAsTouched({ onlySelf: true });
        }
      });
      return;
    }

    const assetId = this.linkAssetForm.get('assetId')?.value;
    const contractId = this.contractIdValue;
    if (!assetId || !contractId) return;

    this.auth.openSpinner();
    this.auth
      .createService(`contractMapping/${assetId}/${contractId}`, {})
      .then((data: any) => {
        this.auth.closeSpinner();
        if (data?.code === '0000') {
          this.notifier.notify('success', data?.message || 'Asset linked successfully');
          this.closeLinkAsset();
          this.queryContractAssets(contractId);
        } else {
          this.notifier.notify('error', data?.message || 'Failed to link asset');
        }
      })
      .catch((err) => {
        this.auth.closeSpinner();
        this.notifier.notify('error', err?.message || 'Failed to link asset');
      });
  }

  private isAssetRecordActive(x: any): boolean {
    if (x == null) return false;
    const status = (x.status ?? x.assetStatus ?? x.stateName ?? x.assetState ?? '').toString().toLowerCase();
    if (x.active === false || x.active === 'false') return false;
    if (status === 'inactive' || status === 'disposed' || status === 'retired' || status === 'deleted') {
      return false;
    }
    if (x.active === true || x.active === 'true') return true;
    return !status || status === 'active';
  }

  onFileSelect(event: any): void {
    if (event?.target?.files?.length > 0) {
      this.documentsForm.get('file')?.setValue(event.target.files[0]);
      this.documentsForm.get('file')?.markAsTouched();
    }
  }

  onFileSubmit(): void {
    const contractId = this.contractIdValue;
    if (!this.documentsForm?.valid || !contractId) {
      Object.keys(this.documentsForm.controls).forEach((field) => {
        const control = this.documentsForm.get(field);
        if (control instanceof FormControl) {
          control.markAsTouched({ onlySelf: true });
        }
      });
      return;
    }

    const formData = new FormData();
    formData.append('file', this.documentsForm.get('file')?.value);
    formData.append('description', this.documentsForm.get('description')?.value ?? '');

    this.auth.openSpinner();
    this.auth
      .uploadContractDocuments(contractId, formData)
      .then((data: any) => {
        this.auth.closeSpinner();
        if (data?.code && data.code !== '0000') {
          this.notifier.notify('error', data?.message || 'Failed to upload document');
          return;
        }
        const uploaded = Array.isArray(data?.data) ? data.data : [];
        if (uploaded.length) {
          const mapped = uploaded.map((doc: any) => this.normalizeContractDocument(doc));
          const existingIds = new Set(this.contractDocument.map((d: any) => d?.docId || d?.fileId || d?.id));
          mapped.forEach((doc: any) => {
            const key = doc?.docId || doc?.fileId || doc?.id;
            if (!key || !existingIds.has(key)) {
              this.contractDocument = [doc, ...this.contractDocument];
            }
          });
        }
        this.closeDocument();
        this.queryContractDocuments(contractId);
        this.notifier.notify('success', data?.message || 'Document uploaded successfully');
      })
      .catch((err: any) => {
        this.auth.closeSpinner();
        this.notifier.notify('error', err?.error?.message || err?.message || 'Error uploading document');
      });
  }

  public queryById(id: string): void {
    this.loading = true;
    this.loadError = null;
    this.auth
      .queryService('contract-detail/' + id)
      .then((data: any) => {
        this.contractDataById = data.contract ?? null;
        this.queryContractDocuments(id, Array.isArray(data.attachments) ? data.attachments : []);
        this.loading = false;
      })
      .catch((err) => {
        this.loadError = err?.message || 'Failed to load contract details';
        this.loading = false;
      });
  }

  public queryContractDocuments(id: string, fallbackAttachments: any[] = []): void {
    if (!id) {
      this.contractDocument = [];
      return;
    }
    this.auth
      .queryService(`contractDocuments/${id}`)
      .then((res: any) => {
        const rows = Array.isArray(res?.data) ? res.data : (Array.isArray(res) ? res : []);
        if (rows.length) {
          this.contractDocument = rows.map((doc: any) => this.normalizeContractDocument(doc));
        } else if (fallbackAttachments.length) {
          this.contractDocument = fallbackAttachments.map((doc: any) => this.normalizeContractDocument(doc));
        } else {
          this.contractDocument = [];
        }
      })
      .catch(() => {
        this.contractDocument = (fallbackAttachments || []).map((doc: any) => this.normalizeContractDocument(doc));
      });
  }

  private normalizeContractDocument(doc: any): any {
    const fileRef = doc?.fileUrl || doc?.url || doc?.fileId || '';
    const downloadUrl = this.auth.resolveFileDownloadUrl(fileRef) || doc?.url || '';
    return {
      ...doc,
      url: downloadUrl,
      downloadUrl
    };
  }

  public queryContractAssets(id: string): void {
    if (!id) {
      this.contractAssets = [];
      return;
    }
    this.auth
      .queryService(`contractMapping/${id}/assets`)
      .then((res: any) => {
        this.contractAssets = Array.isArray(res?.data) ? res.data : (Array.isArray(res) ? res : []);
      })
      .catch(() => {
        this.contractAssets = [];
      });
  }

  public queryVendor(contractId: string): void {
    this.auth.queryService('vendor-details/' + contractId, {}).then((data: any) => {
      this.vendorInfo = Array.isArray(data) ? data[0] : data;
    }).catch(() => {
      this.vendorInfo = null;
    });
  }

  backToList(): void {
    const l = this.lang.getLanguage();
    this.router.navigate([`/${l}/home/contract`]);
  }

  goToEdit(): void {
    const l = this.lang.getLanguage();
    this.router.navigate([`/${l}/home/contract`], { queryParams: { edit: this.contractIdValue } });
  }

  onPrint(): void {
    window.print();
  }

  onDelete(): void {
    if (!this.contractIdValue || !confirm('Are you sure you want to delete this contract? This action cannot be undone.')) {
      return;
    }
    this.auth.deleteService('contract', this.contractIdValue).then(() => {
      this.notifier.notify('success', 'Contract deleted');
      this.backToList();
    }).catch((err) => {
      this.notifier.notify('error', err?.message || 'Failed to delete');
    });
  }

  public deleteDocument(fileId: string): void {
    if (!fileId) return;
    this.auth.openSpinner();
    this.auth
      .deleteContractDocument(fileId)
      .then((data: any) => {
        this.auth.closeSpinner();
        if (data?.code && data.code !== '0000') {
          this.notifier.notify('error', data?.message || 'Failed to delete document');
          return;
        }
        this.contractDocument = this.contractDocument.filter(
          (doc: any) => (doc?.fileId || doc?.docId || doc?.id) !== fileId
        );
        if (this.contractIdValue) this.queryContractDocuments(this.contractIdValue);
        this.notifier.notify('success', data?.message || 'Document deleted successfully');
      })
      .catch((err: any) => {
        this.auth.closeSpinner();
        this.notifier.notify('error', err?.error?.message || err?.message || 'Error deleting document');
      });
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

  openContractDocumentView(doc: any, content: TemplateRef<any>): void {
    if (!doc) return;
    this.viewDocumentRow = this.normalizeContractDocument(doc);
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

  closeContractDocumentView(modal: any): void {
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
      return this.normalizeContractDocument({ fileUrl, fileId }).downloadUrl;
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

  downloadContractDocument(doc: any, event?: Event): void {
    event?.stopPropagation();
    const normalized = this.normalizeContractDocument(doc);
    const sourceUrl = normalized.downloadUrl;
    if (!sourceUrl) return;
    const fileName = String(doc?.fileName ?? '').trim() || 'document';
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
      setTimeout(() => URL.revokeObjectURL(blobUrl), 60000);
    }).catch(() => {
      this.notifier.notify('error', 'Unable to download document.');
    });
  }
}
