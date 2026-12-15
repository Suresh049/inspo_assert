import { Component, OnDestroy, OnInit, TemplateRef, ViewChild, ChangeDetectorRef } from '@angular/core';
import { Location } from '@angular/common';
import { AuthService } from 'src/app/services/auth.service';
import { InspectionService } from 'src/app/services/inspection.service';
import { ActivatedRoute, Router } from '@angular/router';
import { FormBuilder, FormControl } from '@angular/forms';
import { LangService } from 'src/app/lang.service';
import { NotifierService } from 'angular-notifier';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { ToastrManager } from 'ng6-toastr-notifications';
import { WebsocketService } from 'src/app/services/websocket.service';
import { Subscription } from 'rxjs';
import {
  canCreateInspectionForIncident,
  formatIncidentTypeLabel,
  isNonScheduledIncidentType,
  isScheduledIncidentType
} from '../incident-type.util';

export interface IncidentInspectionFormRow {
  formId: string;
  name: string;
  description: string;
}

export interface IncidentInspectionFormPickRow extends IncidentInspectionFormRow {
  selected: boolean;
}

export type IncidentAttachmentKind = 'image' | 'video' | 'audio' | 'pdf' | 'file';

export interface IncidentAttachment {
  url: string;
  name: string;
  kind: IncidentAttachmentKind;
  fileId?: string;
}

@Component({
  selector: 'app-incidentdetails',
  templateUrl: './incidentdetails.component.html',
  styleUrls: ['./incidentdetails.component.scss']
})
export class IncidentdetailsComponent implements OnInit, OnDestroy {
  @ViewChild('createInspectionModal') createInspectionModal?: TemplateRef<unknown>;

  langRoute: any;
  valueIncidentId: any;
  valueAssetId: any;
  discussionform: any;
  incidentdatas: any;
  /** Normalized from `files` and/or API `images[]` (`fileUrl` / `fileName`) for previews and download. */
  incidentAttachments: IncidentAttachment[] = [];
  discussion: any[] = [];
  assetdatas: any;
  previewOpen = false;
  previewType: 'image' | 'video' | 'audio' | null = null;
  previewUrl = '';
  /** Logged-in user id (`astarax_user.userId`) for discussion bubble alignment. */
  currentUserId: string | null = null;
  rolename = '';
  incidentFormIds: string[] = [];
  creatingInspectionFromIncident = false;
  openingInspection = false;
  /** Forms chosen in the create-inspection modal (subset sent to API). */
  createInspectionPickerRows: IncidentInspectionFormPickRow[] = [];
  createInspectionPickerValidationShown = false;

  private readonly imageExtPattern = /\.(png|jpe?g|gif|bmp|webp|svg)$/i;
  private readonly videoExtPattern = /\.(mp4|webm|ogg|ogv|mov|avi|mkv|m4v)$/i;
  private readonly audioExtPattern = /\.(mp3|wav|ogg|oga|m4a|aac|flac|opus)$/i;
  private readonly pdfExtPattern = /\.pdf$/i;

  private photoPreviewBlobUrls: Record<string, string> = {};
  private photoBlobLoadSeq = 0;
  private videoPreviewBlobUrls: Record<string, string> = {};
  private videoBlobLoadSeq = 0;
  private audioPreviewBlobUrls: Record<string, string> = {};
  private audioBlobLoadSeq = 0;

  private readonly frequencyOptions = [
    { value: 'DAILY', label: 'Daily' },
    { value: 'WEEKLY', label: 'Weekly' },
    { value: 'MONTHLY', label: 'Monthly' },
    { value: 'QUARTERLY', label: 'Quarterly' },
    { value: 'YEARLY', label: 'Yearly' }
  ];
  private wsSub?: Subscription;
  constructor(
    private formBuilder: FormBuilder,
    private auth: AuthService,
    private inspectionService: InspectionService,
    private route: ActivatedRoute,
    private router: Router,
    private lang: LangService,
    private notify: NotifierService,
    private modal: NgbModal,
    private ws: WebsocketService,
    private toastr: ToastrManager,
    private cdr: ChangeDetectorRef,
    private location: Location
  ) {}

  get backButtonLabel(): string {
    return this.isReturnToAssetDetailFlow() ? 'Back to asset' : 'Back to list';
  }

  private isReturnToAssetDetailFlow(): boolean {
    try {
      const state = window.history?.state as Record<string, unknown> | null | undefined;
      return state?.['returnToAssetDetail'] === true;
    } catch {
      return false;
    }
  }

  ngOnInit(): void {
    this.loadRoleFromStorage();
    this.loadCurrentUserFromStorage();
    console.log('Incident details — roleName:', this.rolename, 'isTechnician:', this.isTechnician);

    this.discussionform = this.formBuilder.group({
      incidentId: [''],
      query: ['']
    });

    this.route.params.subscribe((params: any) => {
      const l = params['language'];
      if (l) {
        this.lang.changeLang(l);
        this.langRoute = this.lang.getLanguage();
      }
    });

    this.connectIncidentQuerySocket();

    this.route.queryParamMap.subscribe((qp) => {
      this.valueIncidentId = qp.get('incidentId');
      this.valueAssetId = qp.get('assetId');
      this.loadPageData();
    });
  }

  ngOnDestroy(): void {
    this.wsSub?.unsubscribe();
    this.clearAttachmentPreviewCache();
  }

  /** Subscribe once; backend pushes `IncidentQuery` on `/topic/incident-query` after create. */
  private connectIncidentQuerySocket(): void {
    this.ws.connect();
    this.wsSub?.unsubscribe();
    this.wsSub = this.ws.onMessage('/topic/incident-query').subscribe((msg: any) => {
      this.handleIncidentQueryMessage(msg);
    });
  }

  private handleIncidentQueryMessage(msg: {
    id?: string;
    incidentId?: string;
    userId?: string;
    name?: string;
    query?: string;
    date?: string;
  } | null | undefined): void {
    const activeIncidentId = this.getActiveIncidentId();
    if (!msg?.incidentId || !activeIncidentId) {
      return;
    }
    if (String(msg.incidentId) !== activeIncidentId) {
      return;
    }

    const normalized = this.normalizeIncidentQueryMessage(msg);
    const messageId = normalized.id != null ? String(normalized.id).trim() : '';
    if (messageId && this.discussion.some((d: { id?: string }) => String(d?.id) === messageId)) {
      return;
    }

    this.discussion = [...this.discussion, normalized];

    if (!this.isOwnDiscussionMessage(normalized)) {
      const sender = normalized.name?.trim() || 'Someone';
      this.toastr.infoToastr(
        normalized.query?.trim() || 'New comment',
        `${sender} — Discussion`,
        { positionClass: 'toast-bottom-right' }
      );
    }
  }

  private getActiveIncidentId(): string {
    return String(this.valueIncidentId ?? this.incidentdatas?.incidentId ?? '').trim();
  }

  private normalizeIncidentQueryMessage(msg: {
    id?: string;
    incidentId?: string;
    userId?: string;
    name?: string;
    query?: string;
    date?: string;
  }): {
    id?: string;
    incidentId?: string;
    userId?: string;
    name?: string;
    query?: string;
    date?: string;
  } {
    return {
      ...msg,
      date: this.normalizeDiscussionDate(msg.date)
    };
  }

  /** Java LocalDateTime may include nanoseconds; browsers only parse milliseconds reliably. */
  private normalizeDiscussionDate(value: unknown): string | undefined {
    if (value == null || value === '') {
      return undefined;
    }
    if (typeof value === 'string') {
      return value.replace(/(\.\d{3})\d+/, '$1');
    }
    return String(value);
  }

  private applyDiscussionList(fetched: unknown): void {
    const serverList = Array.isArray(fetched) ? fetched : [];
    const serverIds = new Set(
      serverList.map((d: { id?: string }) => String(d?.id ?? '')).filter(Boolean)
    );
    const liveOnly = this.discussion.filter((d: { id?: string }) => {
      const id = String(d?.id ?? '');
      return id && !serverIds.has(id);
    });
    this.discussion = [...serverList, ...liveOnly].map((d) => this.normalizeIncidentQueryMessage(d));
  }

  private loadPageData(): void {
    if (this.valueIncidentId) {
      this.queryIncidenData(this.valueIncidentId);
      this.querydiscussion(this.valueIncidentId);
    }
    if (this.valueAssetId) {
      this.queryAssetData(this.valueAssetId);
    }
  }

  private normalizeRoleName(value: unknown): string {
    let name = String(value ?? '').trim();
    if (name.toUpperCase().startsWith('ROLE_')) {
      name = name.slice(5).trim();
    }
    return name;
  }

  /** True when the discussion message was sent by the logged-in user (right-aligned bubble). */
  isOwnDiscussionMessage(message: { userId?: string } | null | undefined): boolean {
    const mine = this.currentUserId;
    const authorId = message?.userId;
    if (!mine || authorId == null || String(authorId).trim() === '') {
      return false;
    }
    return String(authorId).trim() === mine;
  }

  private loadCurrentUserFromStorage(): void {
    try {
      for (const key of ['astarax_user', 'user']) {
        const raw = localStorage.getItem(key);
        if (!raw) continue;
        const u = JSON.parse(raw) as { userId?: string; id?: string };
        const id = u?.userId ?? u?.id;
        if (id != null && String(id).trim() !== '') {
          this.currentUserId = String(id).trim();
          return;
        }
      }
    } catch {
      /* ignore */
    }
    this.currentUserId = null;
  }

  private loadRoleFromStorage(): void {
    const stored = localStorage.getItem('asatrax_rolename');
    if (stored?.trim()) {
      this.rolename = this.normalizeRoleName(stored);
      return;
    }
    const roleRaw = localStorage.getItem('asatrax_role');
    if (roleRaw) {
      try {
        const role = JSON.parse(roleRaw);
        this.rolename = this.normalizeRoleName(role?.roleName ?? role?.name);
      } catch {
        this.rolename = '';
      }
    }
    if (!this.rolename) {
      const userRaw = localStorage.getItem('astarax_user');
      if (userRaw) {
        try {
          const user = JSON.parse(userRaw);
          this.rolename = this.normalizeRoleName(user?.roleName);
        } catch {
          this.rolename = '';
        }
      }
    }
  }

  get isTechnician(): boolean {
    return this.normalizeRoleName(this.rolename).toUpperCase() === 'TECHNICIAN';
  }

  get isManager(): boolean {
    return this.normalizeRoleName(this.rolename).toUpperCase() === 'MANAGER';
  }

  /** Manager workflow also applies to Admin and SuperAdmin on incident inspection actions. */
  private isManagerOrAdminRole(): boolean {
    const role = this.normalizeRoleName(this.rolename).toUpperCase();
    return role === 'MANAGER' || role === 'ADMIN' || role === 'SUPERADMIN' || role === 'SUPER_ADMIN';
  }

  /** Linked inspection payload from incident GET (`inspectionData` / legacy `inspection`). */
  get linkedInspectionRecord(): Record<string, unknown> | null {
    const inv: any = this.incidentdatas ?? {};
    const data = inv.inspectionData ?? inv.inspection;
    return data && typeof data === 'object' ? data : null;
  }

  /** Linked inspection workflow status from incident API (`inspectionStatus` / `inspectionData.status`). */
  get linkedInspectionStatus(): string {
    const inv: any = this.incidentdatas ?? {};
    const raw =
      inv.inspectionStatus ??
      this.linkedInspectionRecord?.['status'] ??
      inv.inspection?.status ??
      inv.linkedInspectionStatus;
    return this.normalizeInspectionStatus(raw);
  }

  /** Incident audit `createdBy` from GET `/incident/{id}`. */
  get displayIncidentCreatedBy(): string | null {
    return this.readAuditDisplayValue(this.incidentdatas, 'createdBy', 'created_by', 'createdByName');
  }

  /** Linked inspection audit `createdBy` from `inspectionData`. */
  get displayLinkedInspectionCreatedBy(): string | null {
    return this.readAuditDisplayValue(
      this.linkedInspectionRecord,
      'createdByName',
      'created_by_name',
      'creatorName',
      'createdBy',
      'created_by',
      'createdById',
      'CreatedById'
    );
  }

  /** Whether linked inspection details should appear in their own card. */
  get hasLinkedInspectionCard(): boolean {
    return !!this.linkedInspectionId || !!this.linkedInspectionRecord;
  }

  get displayLinkedInspectionCreatedOn(): string | null {
    return this.readAuditDisplayValue(this.linkedInspectionRecord, 'createdOn', 'created_on');
  }

  get displayLinkedInspectionScheduledDate(): string | null {
    return this.readAuditDisplayValue(this.linkedInspectionRecord, 'scheduledDate', 'scheduled_date');
  }

  get displayLinkedInspectionCompletedDate(): string | null {
    return this.readAuditDisplayValue(this.linkedInspectionRecord, 'completedDate', 'completed_date');
  }

  get displayLinkedInspectionInspector(): string | null {
    return this.readAuditDisplayValue(
      this.linkedInspectionRecord,
      'inspectorName',
      'inspector_name',
      'inspectorId',
      'inspector_id'
    );
  }

  get showInspectionHeaderActions(): boolean {
    return (
      this.canShowCreateInspection ||
      this.canShowOpenInspection ||
      this.canShowViewInspection
    );
  }

  /** Technician + non-scheduled + `inspectionStatus` null (no linked inspection yet). */
  get canShowCreateInspection(): boolean {
    if (!this.isTechnician) {
      return false;
    }
    return canCreateInspectionForIncident({
      incidentType: this.incidentdatas?.incidentType,
      inspectionStatus: this.incidentdatas?.inspectionStatus,
      inspectionId: this.linkedInspectionId
    });
  }

  /** Editable inspection detail (same rules as inspection-list continue arrow). */
  get canShowOpenInspection(): boolean {
    if (!this.linkedInspectionId) {
      return false;
    }
    if (this.isLinkedInspectionDraft()) {
      return false;
    }
    if (!this.canEditLinkedInspection()) {
      return false;
    }
    const status = this.linkedInspectionStatus;
    if (this.isTechnician) {
      return this.isTechnicianArrowStatus(status);
    }
    if (this.isManagerOrAdminRole()) {
      return status === 'SUBMITTED';
    }
    if (this.isCurrentUserLinkedInspector()) {
      return true;
    }
    return this.isCurrentUserLinkedCreator() && status === 'SUBMITTED';
  }

  /** Read-only browse when Open is not shown (manager/admin SUBMITTED → Open only; COMPLETED → View only). */
  get canShowViewInspection(): boolean {
    return !!this.linkedInspectionId && !this.canShowOpenInspection;
  }

  private isTechnicianArrowStatus(status: string): boolean {
    return status === 'SCHEDULED' || status === 'IN_PROGRESS' || status === 'OVERDUE';
  }

  private isLinkedInspectionDraft(): boolean {
    return this.linkedInspectionStatus === 'DRAFT';
  }

  private canEditLinkedInspection(): boolean {
    const status = this.linkedInspectionStatus;
    return status !== 'COMPLETED' && status !== 'CANCELLED';
  }

  private isCurrentUserLinkedInspector(): boolean {
    const mine = this.currentUserId;
    const rec = this.linkedInspectionRecord;
    const assigned = rec?.['inspectorId'];
    if (!mine || assigned == null || assigned === '') {
      return false;
    }
    return String(assigned).trim() === mine;
  }

  private isCurrentUserLinkedCreator(): boolean {
    const mine = this.currentUserId;
    if (!mine) {
      return false;
    }
    const rec = this.linkedInspectionRecord;
    const creatorId =
      rec?.['createdById'] ??
      rec?.['CreatedById'] ??
      rec?.['createdBy'] ??
      rec?.['created_by'];
    if (creatorId == null || creatorId === '') {
      return false;
    }
    return String(creatorId).trim() === mine;
  }

  get isPreventiveIncident(): boolean {
    return isScheduledIncidentType(this.incidentdatas?.incidentType);
  }

  formatIncidentTypeLabel = formatIncidentTypeLabel;

  formatFrequencyLabel(value: unknown): string {
    const raw = (value ?? '').toString().trim().toUpperCase();
    const match = this.frequencyOptions.find((f) => f.value === raw);
    return match?.label ?? ((value ?? '').toString() || '—');
  }

  get displayFormIds(): string[] {
    const fromFormData = this.displayFormData.map((f) => f.formId);
    if (fromFormData.length) return fromFormData;
    const raw = this.incidentdatas?.formIds;
    if (!Array.isArray(raw)) return [];
    return raw.map((id) => String(id ?? '').trim()).filter((id) => !!id);
  }

  get displayFormData(): Array<{ formId: string; name: string; description: string }> {
    const raw = this.incidentdatas?.formData;
    if (Array.isArray(raw) && raw.length) {
      return raw
        .map((f: any) => ({
          formId: String(f?.formId ?? '').trim(),
          name: String(f?.name ?? '').trim() || '—',
          description: String(f?.description ?? '').trim() || '—'
        }))
        .filter((f) => !!f.formId);
    }
    const ids = Array.isArray(this.incidentdatas?.formIds) ? this.incidentdatas.formIds : [];
    return ids
      .map((id: unknown) => String(id ?? '').trim())
      .filter((id: string) => !!id)
      .map((formId: string) => ({ formId, name: formId, description: '—' }));
  }

  formatInspectionStatusLabel(status: unknown): string {
    const normalized = this.normalizeInspectionStatus(status);
    if (!normalized) return '—';
    return normalized.replace(/_/g, ' ');
  }

  queryIncidenData(incId: any): void {
    if (!incId) return;
    this.incidentAttachments = [];
    this.auth.queryService('incident/' + incId).then((data: any) => {
      const payload =
        data?.data != null && typeof data.data === 'object' && !Array.isArray(data.data)
          ? data.data
          : data;
      this.incidentdatas = payload;
      this.incidentAttachments = this.buildIncidentAttachments(payload);
      this.refreshAttachmentPreviewBlobs();
      void this.loadIncidentFormIds();
    }).catch(() => {});
  }

  private loadIncidentFormIds(): Promise<void> {
    const incidentId = String(this.valueIncidentId ?? this.incidentdatas?.incidentId ?? '').trim();
    const assetId = String(this.valueAssetId ?? this.incidentdatas?.assetId ?? '').trim();
    if (!incidentId) {
      this.incidentFormIds = [];
      return Promise.resolve();
    }
    return this.inspectionService
      .resolveIncidentFormIds(incidentId, assetId, {
        formIds: this.incidentdatas?.formIds
      })
      .then((ids) => {
        this.incidentFormIds = ids;
      })
      .catch(() => {
        this.incidentFormIds = [];
      });
  }

  /** Linked forms available when creating an inspection from this incident. */
  get availableFormsForCreateInspection(): IncidentInspectionFormRow[] {
    const fromDisplay = this.displayFormData;
    if (fromDisplay.length) {
      if (!this.incidentFormIds.length) {
        return fromDisplay;
      }
      const allowed = new Set(this.incidentFormIds);
      return fromDisplay.filter((f) => allowed.has(f.formId));
    }
    return this.incidentFormIds.map((formId) => ({
      formId,
      name: formId,
      description: '—'
    }));
  }

  openCreateInspectionModal(): void {
    const forms = this.availableFormsForCreateInspection;
    if (!forms.length) {
      this.notify.notify('error', 'No inspection forms are linked to this incident.');
      return;
    }
    this.createInspectionPickerRows = forms.map((f) => ({ ...f, selected: false }));
    this.createInspectionPickerValidationShown = false;
    const template = this.createInspectionModal;
    if (!template) {
      return;
    }
    this.modal.open(template, {
      ariaLabelledBy: 'create-inspection-modal-title',
      size: 'lg',
      backdrop: 'static',
      centered: true
    });
  }

  get hasSelectedCreateInspectionForms(): boolean {
    return this.createInspectionPickerRows.some((f) => f.selected);
  }

  toggleCreateInspectionFormSelection(formId: string, checked: boolean): void {
    const row = this.createInspectionPickerRows.find((f) => f.formId === formId);
    if (row) {
      row.selected = checked;
    }
    if (this.hasSelectedCreateInspectionForms) {
      this.createInspectionPickerValidationShown = false;
    }
  }

  confirmCreateInspectionFromModal(modal: { close: () => void; dismiss: () => void }): void {
    if (!this.hasSelectedCreateInspectionForms) {
      this.createInspectionPickerValidationShown = true;
      return;
    }
    const formIds = this.createInspectionPickerRows
      .filter((f) => f.selected)
      .map((f) => f.formId);
    modal.close();
    this.createInspectionFromIncident(formIds);
  }

  createInspectionFromIncident(formIds: string[]): void {
    const incidentId = String(this.valueIncidentId ?? this.incidentdatas?.incidentId ?? '').trim();
    if (!incidentId || this.creatingInspectionFromIncident) {
      return;
    }
    const selected = formIds.map((id) => String(id ?? '').trim()).filter((id) => !!id);
    if (!selected.length) {
      this.notify.notify('error', 'Select at least one inspection form.');
      return;
    }
    this.creatingInspectionFromIncident = true;
    this.inspectionService
      .createInspectionsFromIncident({
        incidentId,
        formIds: selected
      })
      .then((res) => {
        const code = res?.code;
        if (code && code !== '0000') {
          throw new Error(res?.message || 'Failed to create inspection.');
        }
        const created = Array.isArray(res?.data) ? res.data : [];
        this.notify.notify(
          'success',
          res?.message || `Created ${created.length} inspection(s).`
        );
        const firstId = (created[0]?.inspectionId ?? '').toString().trim();
        if (firstId && this.incidentdatas) {
          this.incidentdatas.inspectionId = firstId;
          const createdStatus = (created[0]?.status ?? 'SCHEDULED').toString();
          this.incidentdatas.inspectionStatus = createdStatus;
        }
        if (firstId) {
          // Same as inspection-list arrow: PUT .../inprogress when status is SCHEDULED, then open detail.
          this.openInspection();
        } else {
          this.queryIncidenData(incidentId);
        }
      })
      .catch((err) => {
        this.notify.notify('error', err?.message || 'Failed to create inspection.');
      })
      .finally(() => {
        this.creatingInspectionFromIncident = false;
      });
  }

  private normalizeIncidentAttachmentUrl(raw: string): string {
    const u = String(raw ?? '').trim();
    if (!u) return u;
    if (/^(blob:|data:)/i.test(u)) return u;
    if (
      /^\/?download\//i.test(u) ||
      /\/files\/download\//i.test(u) ||
      /^https?:\/\//i.test(u)
    ) {
      return this.auth.resolveFileDownloadUrl(u);
    }
    const idx = u.indexOf('assets');
    if (idx >= 0) return u.substring(idx);
    return this.auth.resolveFileDownloadUrl(u);
  }

  incidentAttachmentKind(att: IncidentAttachment): IncidentAttachmentKind {
    return att?.kind ?? this.detectIncidentAttachmentKind(att?.name || att?.url);
  }

  private detectIncidentAttachmentKind(label: string): IncidentAttachmentKind {
    const s = String(label ?? '').trim();
    if (this.pdfExtPattern.test(s)) return 'pdf';
    if (this.videoExtPattern.test(s)) return 'video';
    if (this.audioExtPattern.test(s)) return 'audio';
    if (this.imageExtPattern.test(s)) return 'image';
    return 'file';
  }

  private buildIncidentAttachments(inv: any): IncidentAttachment[] {
    if (!inv || typeof inv !== 'object') return [];
    const out: IncidentAttachment[] = [];
    const seen = new Set<string>();

    const push = (rawUrl: unknown, rawName: unknown, rawFileId?: unknown) => {
      const fileId = String(rawFileId ?? '').trim() || undefined;
      let original = String(rawUrl ?? '').trim();
      if (!original && fileId) original = fileId;
      if (!original) return;
      const url = this.normalizeIncidentAttachmentUrl(original);
      if (!url || seen.has(url)) return;
      seen.add(url);
      const name = String(rawName ?? '').trim() || this.attachmentFileNameFromUrl(url);
      out.push({
        url,
        name,
        fileId,
        kind: this.detectIncidentAttachmentKind(name)
      });
    };

    const collect = (arr: unknown) => {
      if (!Array.isArray(arr)) return;
      for (const x of arr) {
        push(
          x?.fileUrl ?? x?.url ?? x?.file?.url,
          x?.fileName ?? x?.name ?? x?.file?.fileName,
          x?.fileId ?? x?.file?.fileId
        );
      }
    };

    collect(inv.files);
    collect(inv.images);
    collect(inv.attachments);
    collect(inv.attachementFile);
    collect(inv.attachmentFiles);
    return out;
  }

  getIncidentAttachmentUrl(att: IncidentAttachment): string {
    return String(att?.url ?? '').trim();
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

  isVideoPlayableReady(serverUrl: string): boolean {
    const u = (serverUrl || '').trim();
    if (!u) return false;
    if (/^(blob:|data:)/i.test(u)) return true;
    if (this.isDirectDisplayMediaUrl(u)) return true;
    return !!this.getVideoPlayableSrc(u);
  }

  isAudioPlayableReady(serverUrl: string): boolean {
    const u = (serverUrl || '').trim();
    if (!u) return false;
    if (/^(blob:|data:)/i.test(u)) return true;
    if (this.isDirectDisplayMediaUrl(u)) return true;
    return !!this.audioPreviewBlobUrls[u];
  }

  private isDirectDisplayMediaUrl(url: string): boolean {
    const u = (url || '').trim();
    if (!u || /^(blob:|data:)/i.test(u) || !/^https?:\/\//i.test(u)) return false;
    if (u.includes('/uploads/')) return true;
    const filesDownloadPrefix = `${this.auth.BASE_URL}/files/download/`;
    const legacyDownloadPrefix = `${this.auth.BASE_URL}/download/`;
    if (u.startsWith(filesDownloadPrefix) || u.startsWith(legacyDownloadPrefix)) return false;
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
      parsed.pathname = parsed.pathname.split('/').map(seg => {
        if (!seg) return seg;
        try { return encodeURIComponent(decodeURIComponent(seg)); }
        catch { return encodeURIComponent(seg); }
      }).join('/');
      return parsed.toString();
    } catch {
      return u;
    }
  }

  private getAllAttachmentUrlsByKind(kind: IncidentAttachmentKind): Set<string> {
    const out = new Set<string>();
    this.incidentAttachments.forEach(att => {
      if (this.incidentAttachmentKind(att) !== kind) return;
      const url = this.getIncidentAttachmentUrl(att);
      if (url) out.add(url);
    });
    return out;
  }

  private refreshAttachmentPreviewBlobs(): void {
    this.refreshPhotoPreviewBlobs();
    this.refreshVideoPreviewBlobs();
    this.refreshAudioPreviewBlobs();
  }

  private clearAttachmentPreviewCache(): void {
    Object.values(this.photoPreviewBlobUrls).forEach(b => URL.revokeObjectURL(b));
    this.photoPreviewBlobUrls = {};
    Object.values(this.videoPreviewBlobUrls).forEach(b => URL.revokeObjectURL(b));
    this.videoPreviewBlobUrls = {};
    Object.values(this.audioPreviewBlobUrls).forEach(b => URL.revokeObjectURL(b));
    this.audioPreviewBlobUrls = {};
  }

  private refreshPhotoPreviewBlobs(): void {
    const active = this.getAllAttachmentUrlsByKind('image');
    Object.keys(this.photoPreviewBlobUrls).forEach(k => {
      if (!active.has(k)) {
        URL.revokeObjectURL(this.photoPreviewBlobUrls[k]);
        delete this.photoPreviewBlobUrls[k];
      }
    });
    void this.fillPhotoPreviewBlobs(++this.photoBlobLoadSeq, active);
  }

  private async fillPhotoPreviewBlobs(seq: number, active: Set<string>): Promise<void> {
    for (const url of active) {
      if (seq !== this.photoBlobLoadSeq) return;
      if (/^(blob:|data:)/i.test(url) || this.isDirectDisplayMediaUrl(url) || this.photoPreviewBlobUrls[url]) continue;
      const blobUrl = await this.auth.getImageBlobUrl(url);
      if (seq !== this.photoBlobLoadSeq) {
        if (blobUrl) URL.revokeObjectURL(blobUrl);
        return;
      }
      if (blobUrl) {
        this.photoPreviewBlobUrls[url] = blobUrl;
        this.cdr.markForCheck();
      }
    }
  }

  private refreshVideoPreviewBlobs(): void {
    const active = this.getAllAttachmentUrlsByKind('video');
    Object.keys(this.videoPreviewBlobUrls).forEach(k => {
      if (!active.has(k)) {
        URL.revokeObjectURL(this.videoPreviewBlobUrls[k]);
        delete this.videoPreviewBlobUrls[k];
      }
    });
    void this.fillVideoPreviewBlobs(++this.videoBlobLoadSeq, active);
  }

  private async fillVideoPreviewBlobs(seq: number, active: Set<string>): Promise<void> {
    for (const url of active) {
      if (seq !== this.videoBlobLoadSeq) return;
      if (/^(blob:|data:)/i.test(url) || this.isDirectDisplayMediaUrl(url) || this.videoPreviewBlobUrls[url]) continue;
      const blobUrl = await this.auth.getMediaBlobUrl(url);
      if (seq !== this.videoBlobLoadSeq) {
        if (blobUrl) URL.revokeObjectURL(blobUrl);
        return;
      }
      if (blobUrl) {
        this.videoPreviewBlobUrls[url] = blobUrl;
        this.cdr.markForCheck();
      }
    }
  }

  private refreshAudioPreviewBlobs(): void {
    const active = this.getAllAttachmentUrlsByKind('audio');
    Object.keys(this.audioPreviewBlobUrls).forEach(k => {
      if (!active.has(k)) {
        URL.revokeObjectURL(this.audioPreviewBlobUrls[k]);
        delete this.audioPreviewBlobUrls[k];
      }
    });
    void this.fillAudioPreviewBlobs(++this.audioBlobLoadSeq, active);
  }

  private async fillAudioPreviewBlobs(seq: number, active: Set<string>): Promise<void> {
    for (const url of active) {
      if (seq !== this.audioBlobLoadSeq) return;
      if (/^(blob:|data:)/i.test(url) || this.isDirectDisplayMediaUrl(url) || this.audioPreviewBlobUrls[url]) continue;
      const blobUrl = await this.auth.getMediaBlobUrl(url);
      if (seq !== this.audioBlobLoadSeq) {
        if (blobUrl) URL.revokeObjectURL(blobUrl);
        return;
      }
      if (blobUrl) {
        this.audioPreviewBlobUrls[url] = blobUrl;
        this.cdr.markForCheck();
      }
    }
  }

  querydiscussion(id: any): void {
    if (!id) return;
    this.auth.queryService('queries/' + id).then((data: any) => {
      this.applyDiscussionList(data);
    }).catch(() => {
      this.discussion = [];
    });
  }

  queryAssetData(astId: any): void {
    if (!astId) return;
    this.auth.queryService('asset/' + astId).then((data: any) => {
      this.assetdatas = data;
    }).catch(() => {});
  }

  public saveForm(): void {
    this.discussionform.patchValue({ incidentId: this.valueIncidentId });
    if (!this.discussionform.valid) {
      Object.keys(this.discussionform.controls).forEach(field => {
        const control = this.discussionform.get(field);
        if (control instanceof FormControl) {
          control.markAsTouched({ onlySelf: true });
        }
      });
      return;
    }
    this.auth.createService('query', this.discussionform.value).then((data: any) => {
      if (data?.code === '0000') {
        this.discussionform.reset();
        this.querydiscussion(this.valueIncidentId);
      } else {
        this.discussionform.reset();
      }
    }).catch(() => {});
  }

  seekVideoPreviewFrame(videoEl: EventTarget | null): void {
    const video = videoEl as HTMLVideoElement | null;
    if (!video) return;
    try {
      const duration = Number.isFinite(video.duration) && video.duration > 0 ? video.duration : 0.1;
      video.currentTime = Math.min(0.1, Math.max(0, duration - 0.01));
    } catch {
      /* browser cannot seek yet */
    }
  }

  openMediaPreview(type: 'image' | 'video' | 'audio', url: string): void {
    const raw = String(url ?? '').trim();
    if (!raw) return;
    const resolved =
      type === 'image' ? (this.getPhotoThumbnailSrc(raw) || raw)
      : type === 'video' ? this.getVideoPlayableSrc(raw)
      : this.getAudioPlayableSrc(raw);
    if ((type === 'video' || type === 'audio') && !resolved) {
      this.notify.notify('warning', `${type === 'video' ? 'Video' : 'Audio'} is still loading.`);
      return;
    }
    this.previewType = type;
    this.previewUrl = resolved;
    this.previewOpen = true;
  }

  closeMediaPreview(): void {
    this.previewOpen = false;
    this.previewType = null;
    this.previewUrl = '';
  }

  openIncidentAttachment(att: IncidentAttachment): void {
    const kind = this.incidentAttachmentKind(att);
    if (kind === 'image') {
      this.openMediaPreview('image', att.url);
      return;
    }
    if (kind === 'video') {
      this.openMediaPreview('video', att.url);
      return;
    }
    if (kind === 'audio') {
      this.openMediaPreview('audio', att.url);
      return;
    }
    const sourceUrl = String(att?.url ?? '').trim();
    if (!sourceUrl) return;
    if (/^blob:|^data:/i.test(sourceUrl)) {
      window.open(sourceUrl, '_blank', 'noopener');
      return;
    }
    if (this.isDirectDisplayMediaUrl(sourceUrl)) {
      window.open(this.normalizeMediaDisplayUrl(sourceUrl), '_blank', 'noopener');
      return;
    }
    this.auth.getMediaBlobUrl(sourceUrl).then((blobUrl) => {
      if (!blobUrl) {
        this.notify.notify('error', 'Unable to open attachment.');
        return;
      }
      window.open(blobUrl, '_blank', 'noopener');
      setTimeout(() => URL.revokeObjectURL(blobUrl), 60000);
    }).catch(() => this.notify.notify('error', 'Unable to open attachment.'));
  }

  /** Suggested download filename (API `name` / `fileName` or last URL segment). */
  incidentAttachmentDownloadName(att: IncidentAttachment): string {
    const n = String(att?.name ?? '').trim();
    if (n && n !== att.url) return n;
    return this.attachmentFileNameFromUrl(att.url);
  }

  /** Same pattern as inspection-detail `downloadMedia` — bearer fetch then save. */
  downloadIncidentAttachment(att: IncidentAttachment, event?: Event): void {
    event?.stopPropagation();
    const sourceUrl = String(att?.url ?? '').trim();
    if (!sourceUrl) return;
    const fileName = this.incidentAttachmentDownloadName(att);
    if (/^blob:|^data:/i.test(sourceUrl)) {
      this.incidentAttachmentTriggerDownload(sourceUrl, fileName);
      return;
    }
    if (this.isDirectDisplayMediaUrl(sourceUrl)) {
      this.incidentAttachmentTriggerDownload(this.normalizeMediaDisplayUrl(sourceUrl), fileName);
      return;
    }
    const downloadUrl = this.auth.resolveFileDownloadUrl(sourceUrl);
    this.auth.getMediaBlobUrl(downloadUrl || sourceUrl).then((blobUrl) => {
      if (!blobUrl) {
        this.notify.notify('error', 'Unable to download attachment.');
        return;
      }
      this.incidentAttachmentTriggerDownload(blobUrl, fileName);
      setTimeout(() => URL.revokeObjectURL(blobUrl), 15000);
    }).catch(() => this.notify.notify('error', 'Unable to download attachment.'));
  }

  private incidentAttachmentTriggerDownload(href: string, fileName: string): void {
    const anchor = document.createElement('a');
    anchor.href = href;
    anchor.download = fileName;
    anchor.rel = 'noopener';
    document.body.appendChild(anchor);
    anchor.click();
    document.body.removeChild(anchor);
  }

  private attachmentFileNameFromUrl(url: string): string {
    const u = String(url ?? '').trim();
    if (!u) return 'attachment';
    try {
      const noQuery = u.split('?')[0].split('#')[0];
      const seg = noQuery.split('/').filter(Boolean).pop();
      if (seg) return decodeURIComponent(seg);
    } catch {
      /* ignore */
    }
    return 'attachment';
  }

  /** Inspection linked to this incident (`inspectionData`, top-level id, or query param). */
  get linkedInspectionId(): string | null {
    const fromQuery = this.route.snapshot.queryParamMap.get('inspectionId');
    const q = fromQuery != null ? String(fromQuery).trim() : '';
    if (q && q !== 'undefined' && q !== 'null') return q;
    const inv: any = this.incidentdatas ?? {};
    const raw =
      inv.inspectionId ??
      inv.InspectionId ??
      inv.inspectionData?.inspectionId ??
      inv.inspection?.inspectionId;
    if (raw == null) return null;
    const s = String(raw).trim();
    if (!s || s === 'undefined' || s === 'null') return null;
    return s;
  }

  private readAuditDisplayValue(source: unknown, ...keys: string[]): string | null {
    if (!source || typeof source !== 'object') {
      return null;
    }
    const record = source as Record<string, unknown>;
    for (const key of keys) {
      const value = record[key];
      if (value == null) {
        continue;
      }
      const text = String(value).trim();
      if (text && text !== 'undefined' && text !== 'null') {
        return text;
      }
    }
    return null;
  }

  private normalizeInspectionStatus(status: unknown): string {
    const raw = String(status ?? '')
      .trim()
      .toUpperCase()
      .replace(/\s+/g, '_')
      .replace(/-/g, '_');
    if (raw === 'INPROGRESS') return 'IN_PROGRESS';
    if (raw === 'CANCELED') return 'CANCELLED';
    if (raw === 'SUBMIT') return 'SUBMITTED';
    if (raw === 'OPEN') return 'OPEN';
    return raw;
  }

  private buildInspectionNavigationQueryParams(): Record<string, string> {
    const incidentId = String(this.valueIncidentId ?? this.incidentdatas?.incidentId ?? '').trim();
    if (!incidentId || incidentId === 'undefined' || incidentId === 'null') {
      return {};
    }
    return { incidentId };
  }

  /** Same navigation as inspection-list `edit` / arrow (editable checklist). */
  openInspection(): void {
    const id = this.linkedInspectionId;
    if (!id || this.openingInspection) return;
    if (this.linkedInspectionStatus === 'SCHEDULED') {
      this.openingInspection = true;
      this.inspectionService
        .setInspectionInProgress(id)
        .then((res: any) => {
          if (res?.code != null && res.code !== '0000') {
            throw new Error(res?.message || 'Failed to start inspection');
          }
          if (this.incidentdatas) {
            this.incidentdatas.inspectionStatus = 'IN_PROGRESS';
          }
          this.openInspectionDetail(id, false);
        })
        .catch((err) => {
          this.notify.notify('error', err?.message || 'Failed to start inspection');
        })
        .finally(() => {
          this.openingInspection = false;
        });
      return;
    }
    this.openInspectionDetail(id, false);
  }

  /** Same navigation as inspection-list `openView` (read-only browse). */
  viewInspection(): void {
    const id = this.linkedInspectionId;
    if (!id) return;
    this.openInspectionDetail(id, true);
  }

  private openInspectionDetail(inspectionId: string, browseOnly: boolean): void {
    const lang = this.lang.getLanguage() || 'en';
    const queryParams = this.buildInspectionNavigationQueryParams();
    this.router.navigate([`/${lang}/home/inspection/${inspectionId}`], {
      queryParams,
      ...(browseOnly ? { state: { inspectionListBrowse: true } } : {})
    });
  }

  backToList(): void {
    if (this.isReturnToAssetDetailFlow()) {
      this.location.back();
      return;
    }
    const lang = this.lang.getLanguage() || 'en';
    this.router.navigate([`/${lang}/home/incident`]);
  }
}
