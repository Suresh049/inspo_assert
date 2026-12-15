import { ChangeDetectorRef, Component, HostListener, OnDestroy, OnInit } from '@angular/core';
import { Location } from '@angular/common';
import { ActivatedRoute, Router } from '@angular/router';
import { LangService } from '../../lang.service';
import { AuthService } from '../../services/auth.service';
import { InspectionService } from '../../services/inspection.service';
import {
  Inspection,
  InspectionCheckListGroup,
  InspectionCheckListPartGroup,
  InspectionFormItem,
  InspectionSuggestionPartEntry
} from '../../models/inspection.model';
import { NotifierService } from 'angular-notifier';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';

/** Result from POST /files/multi/upload (FileResponse). */
interface InspectionFileUploadResult {
  url: string;
  fileId?: string;
}

/** Per-item response value for binding (value, passFail, photoUrl) */
export interface ResponseValue {
  value?: string | number;
  passFail?: boolean;
  url?: string[];
  mediaUrl?: string;
  evidenceUrls?: string[];
  photoUrl?: string;
  /** Multiple inspection photos (PHOTO item type); persisted as JSON in `value` on save */
  photoUrls?: string[];
  videoUrl?: string;
  /** Multiple videos (VIDEO item type); persisted as JSON in `value` on save */
  videoUrls?: string[];
  audioUrl?: string;
  /** Multiple audio clips (AUDIO item type); persisted as JSON in `value` on save */
  audioUrls?: string[];
  reason?: string;
  availableSpare?: string;
  serviceType?: string | string[];
}

/** One row in the suggestion parts table (part + quantity). */
export interface SuggestionPartRow {
  rowId: string;
  spareId: string;
  qty: number;
}

@Component({
  selector: 'app-inspection-detail',
  templateUrl: './inspection-detail.component.html',
  styleUrls: ['./inspection-detail.component.scss']
})
export class InspectionDetailComponent implements OnInit, OnDestroy {

  inspectionId: string | null = null;
  inspection: Inspection | null = null;
  private rawInspectionApiPayload: any = null;
  items: InspectionFormItem[] = [];
  /** Checklist grouped by form (`checkListItems`); one card per group in the template. */
  checkListGroups: InspectionCheckListGroup[] = [];
  responseMap: Record<string, ResponseValue> = {}; // formItemId -> response value
  availableSpares: any[] = [];
  serviceTypes: any[] = [];
  /** Editable rows: each row maps to one `{ partId, quantity }` in the save/submit/complete `parts` array. */
  suggestionPartRows: SuggestionPartRow[] = [];
  private suggestionPartRowSeq = 0;
  commonServiceTypeIds: string[] = [];
  serviceTypeDropdownOpen = false;
  commonSpareName?: string;
  commonServiceTypeName?: string;
  loading = false;
  saving = false;
  submitting = false;
  completing = false;
  cancelling = false;
  isReadOnly = false;
  rolename = '';
  /** Optional `?incidentId=` when opened from incident list / details. */
  private routeIncidentId: string | null = null;
  incidentFormIds: string[] = [];
  creatingInspectionFromIncident = false;
  /** True when opened from inspection list "View" (router state) or legacy `?view=1`: browse-only checklist. */
  private listBrowseView = false;

  /** Exposed for template — list / incident "View inspection" browse flow. */
  get isBrowseView(): boolean {
    return this.listBrowseView;
  }

  /** Toolbar back button label (asset detail / incident flow vs inspection list). */
  get backButtonTitle(): string {
    if (this.isReturnToAssetDetailFlow()) {
      return 'Back to asset';
    }
    if (this.routeIncidentId || this.route.snapshot.queryParamMap.has('incidentId')) {
      return 'Back to incident';
    }
    return 'Back to list';
  }

  /** In browse mode, checklist is only meaningful after submit or completion. */
  get showChecklistSection(): boolean {
    if (!this.listBrowseView) return true;
    const status = this.normalizeStatus(this.inspection?.status);
    return status === 'SUBMITTED' || status === 'COMPLETED';
  }
  showRequiredErrors = false;
  showReasonErrors = false;
  showMediaErrors = false;
  /** formItemId -> upload in progress (photos, videos, or audio) */
  mediaUploading: Record<string, boolean> = {};
  readonly photoAcceptAttr = '.jpg,.jpeg,.png,.webp,image/jpeg,image/png,image/webp';
  readonly videoAcceptAttr = '.mp4,.webm,.ogg,.ogv,.mov,.avi,.mkv,.m4v,video/mp4,video/webm,video/ogg,video/quicktime,video/x-msvideo,video/x-matroska';
  readonly audioAcceptAttr = '.mp3,.wav,.ogg,.oga,.m4a,.aac,.flac,.opus,.webm,audio/mpeg,audio/wav,audio/ogg,audio/mp4,audio/aac,audio/flac,audio/opus,audio/webm';
  readonly checklistEvidenceAcceptAttr = `${this.photoAcceptAttr},${this.videoAcceptAttr},${this.audioAcceptAttr}`;

  private static readonly MEDIA_UPLOAD_MAX_IMAGE_BYTES = 20 * 1024 * 1024;
  private static readonly MEDIA_UPLOAD_MAX_VIDEO_BYTES = 100 * 1024 * 1024;
  private static readonly MEDIA_UPLOAD_MAX_AUDIO_BYTES = 20 * 1024 * 1024;

  /** Server image URL -> object URL from bearer-authenticated GET (see asset-list). */
  private photoPreviewBlobUrls: Record<string, string> = {};
  private photoBlobLoadSeq = 0;
  /** Display URL from upload response -> fileId for save payloads. */
  private mediaFileIdByUrl: Record<string, string> = {};
  /** Server video URL -> object URL loaded with bearer token. */
  private videoPreviewBlobUrls: Record<string, string> = {};
  private videoBlobLoadSeq = 0;
  /** Server audio URL -> object URL loaded with bearer token. */
  private audioPreviewBlobUrls: Record<string, string> = {};
  private audioBlobLoadSeq = 0;
  /** Server/local video URL -> generated thumbnail data URL */
  private videoThumbnailUrls: Record<string, string> = {};
  /** Runtime mapping for checklist mixed-media uploads (YES_NO / PASS_FAIL). */
  private checklistEvidenceTypeByUrl: Record<string, 'PHOTO' | 'VIDEO' | 'AUDIO'> = {};

  previewOpen = false;
  previewType: 'PHOTO' | 'VIDEO' | 'AUDIO' | null = null;
  previewUrl = '';

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private lang: LangService,
    private auth: AuthService,
    private inspectionService: InspectionService,
    private notify: NotifierService,
    private modal: NgbModal,
    private cdr: ChangeDetectorRef,
    private location: Location
  ) {
    this.loadRoleFromStorage();
    this.logRoleDebug('constructor');
  }

  /** Read role from login storage (`asatrax_rolename`, `asatrax_role`, then `astarax_user`). */
  private loadRoleFromStorage(): void {
    let name = String(localStorage.getItem('asatrax_rolename') ?? '').trim();
    const roleRaw = localStorage.getItem('asatrax_role');
    if (!name && roleRaw) {
      try {
        const role = JSON.parse(roleRaw);
        name = String(role?.roleName ?? role?.name ?? '').trim();
      } catch {
        name = '';
      }
    }
    if (!name) {
      const userRaw = localStorage.getItem('astarax_user');
      if (userRaw) {
        try {
          const user = JSON.parse(userRaw);
          name = String(user?.roleName ?? '').trim();
        } catch {
          name = '';
        }
      }
    }
    this.rolename = this.normalizeRoleName(name);
  }

  private normalizeRoleName(value: unknown): string {
    let name = String(value ?? '').trim();
    if (name.toUpperCase().startsWith('ROLE_')) {
      name = name.slice(5).trim();
    }
    return name;
  }

  private logRoleDebug(source: string): void {
    const roleRaw = localStorage.getItem('asatrax_role');
    const userRaw = localStorage.getItem('astarax_user');
    console.log('[InspectionDetail] roleName:', this.rolename, source, {
      roleName: this.rolename || '(empty)',
      isTechnician: this.isTechnician,
      isManager: this.isManager,
      displayIncidentId: this.displayIncidentId,
      incidentFormIds: this.incidentFormIds,
      inspectionId: this.inspectionId,
      hasRoleInStorage: !!roleRaw,
      hasUserInStorage: !!userRaw
    });
  }

  ngOnDestroy(): void {
    this.clearPhotoPreviewBlobUrls();
    this.clearVideoPreviewBlobUrls();
    this.clearAudioPreviewBlobUrls();
  }

  /** Merges entity + API wrapper for audit fields (`createdOn`, `createdBy`, etc.). */
  private getInspectionAuditSource(): Record<string, unknown> {
    const inv = (this.inspection ?? {}) as Record<string, unknown>;
    const raw: any = this.rawInspectionApiPayload ?? {};
    const wrapped = raw?.data ?? raw?.inspection ?? raw;
    const nested =
      wrapped && typeof wrapped === 'object' && !Array.isArray(wrapped)
        ? (wrapped as Record<string, unknown>)
        : {};
    return { ...nested, ...inv };
  }

  private readAuditString(...keys: string[]): string | null {
    const src = this.getInspectionAuditSource();
    for (const key of keys) {
      const v = src[key];
      if (v == null) continue;
      const text = String(v).trim();
      if (text && text !== 'undefined' && text !== 'null') return text;
    }
    return null;
  }

  get displayInspectionId(): string | null {
    return this.readAuditString('inspectionId', 'id') ?? this.inspectionId;
  }

  get displayCreatedOn(): string | null {
    return this.readAuditString('createdOn', 'created_on');
  }

  get displayCreatedBy(): string | null {
    return this.readAuditString(
      'createdByName',
      'created_by_name',
      'creatorName',
      'createdBy',
      'created_by',
      'CreatedById',
      'createdById'
    );
  }

  get displayOverdueDate(): string | null {
    return this.readAuditString('overdueDate', 'overdue_date', 'overDueDate', 'over_due_date');
  }

  /** Form label in meta: all form names when multiple checklists are present. */
  get displayFormLabel(): string {
    if (this.checkListGroups.length > 0) {
      const names = this.checkListGroups
        .map((g) => (g.formName || g.formId || '').trim())
        .filter((n) => n && n !== 'undefined' && n !== 'null');
      if (names.length) return names.join(', ');
    }
    const inv = this.inspection;
    return (inv?.formName || inv?.formId || '—').toString();
  }

  get hasChecklistItems(): boolean {
    return this.items.length > 0;
  }

  /** Linked ticket / incident id from API (`incidentId`), wrapper, or route query. */
  get displayIncidentId(): string | null {
    const fromAudit = this.readAuditString('incidentId', 'incident_id', 'ticketId', 'ticket_id');
    if (fromAudit) return fromAudit;
    return this.routeIncidentId;
  }

  ngOnInit(): void {
    this.loadRoleFromStorage();
    this.logRoleDebug('ngOnInit');
    this.route.queryParamMap.subscribe((qp) => {
      const id = qp.get('incidentId');
      const s = id != null ? String(id).trim() : '';
      this.routeIncidentId =
        s && s !== 'undefined' && s !== 'null' ? s : null;
      if (this.routeIncidentId && this.inspection) {
        void this.loadLinkedIncidentFormIds();
      }
    });
    this.route.params.subscribe((params: any) => {
      const l = params['language'];
      if (l) this.lang.changeLang(l);
      this.loadRoleFromStorage();
      this.inspectionId = params['inspectionId'] ?? null;
      this.logRoleDebug('route.params');
      if (this.inspectionId) this.load();
    });
  }

  get isTechnician(): boolean {
    return this.normalizeRoleName(this.rolename).toUpperCase() === 'TECHNICIAN';
  }

  get isManager(): boolean {
    return this.normalizeRoleName(this.rolename).toUpperCase() === 'MANAGER';
  }

  private isAdminRole(): boolean {
    const role = this.normalizeRoleName(this.rolename).toUpperCase();
    return role === 'ADMIN' || role === 'SUPERADMIN' || role === 'SUPER_ADMIN';
  }

  /** Manager workflow also applies to Admin and SuperAdmin on inspection detail actions. */
  private isManagerOrAdminRole(): boolean {
    return this.isManager || this.isAdminRole();
  }

  /** Technician may fill checklist and submit (list chevron uses same statuses). */
  private isTechnicianWorkflowStatus(status: string): boolean {
    return status === 'SCHEDULED' || status === 'IN_PROGRESS' || status === 'OVERDUE';
  }

  get canCreateInspectionFromIncident(): boolean {
    const existingInspectionId =
      this.inspectionId ?? this.route.snapshot.paramMap.get('inspectionId');
    if (existingInspectionId) {
      return false;
    }
    return this.isTechnician && !!this.displayIncidentId && this.incidentFormIds.length > 0;
  }

  /** True when list "View" passed `state.inspectionListBrowse` (see `openView`); survives one navigation. */
  private readListBrowseFromNavigationState(): boolean {
    try {
      const s = window.history?.state as Record<string, unknown> | null | undefined;
      return s?.['inspectionListBrowse'] === true;
    } catch {
      return false;
    }
  }

  private isReturnToAssetDetailFlow(): boolean {
    try {
      const state = window.history?.state as Record<string, unknown> | null | undefined;
      return state?.['returnToAssetDetail'] === true;
    } catch {
      return false;
    }
  }

  load(): void {
    if (!this.inspectionId) return;
    const legacyViewQuery = this.route.snapshot.queryParamMap.get('view') === '1';
    const browseFromListNav = this.readListBrowseFromNavigationState();
    this.listBrowseView = legacyViewQuery || browseFromListNav;
    if (legacyViewQuery) {
      const qp = { ...this.route.snapshot.queryParams };
      delete qp['view'];
      this.router.navigate([], {
        relativeTo: this.route,
        queryParams: qp,
        queryParamsHandling: '',
        replaceUrl: true,
        state: { inspectionListBrowse: true }
      });
    }

    this.loading = true;
    this.inspectionService.getInspection(this.inspectionId)
      .then((data: any) => {
        this.rawInspectionApiPayload = data;
        this.inspection = this.extractInspectionPayload(data);
        if (!this.inspection) return Promise.resolve();
        const normalizedStatus = this.normalizeStatus(this.inspection.status);
        this.isReadOnly = this.resolveReadOnlyForStatus(normalizedStatus);
        const resolved = this.resolveChecklistFromInspection(this.inspection);
        this.checkListGroups = resolved.groups;
        this.items = resolved.flatItems;
        const primaryFormId =
          this.inspection.formId ??
          (Array.isArray(this.inspection.formIds) && this.inspection.formIds.length
            ? this.inspection.formIds[0]
            : undefined);
        const loadItems =
          this.items.length === 0 && primaryFormId
            ? this.inspectionService.getFormItems(primaryFormId).then((items) => {
                const arr = Array.isArray(items) ? items : [];
                const normalized = arr
                  .map((it) => this.normalizeFormItem(it))
                  .sort((a, b) => (a.sequence ?? 0) - (b.sequence ?? 0));
                this.items = normalized;
                const spares = Array.isArray((this.inspection as any)?.spares)
                  ? (this.inspection as any).spares
                  : [];
                this.checkListGroups = [
                  {
                    formId: primaryFormId,
                    formName: this.inspection!.formName || primaryFormId,
                    items: normalized,
                    partGroups: this.groupChecklistItemsByPartName(normalized, spares)
                  }
                ];
              })
            : Promise.resolve();
        return loadItems.then(() => {
          const hasResponses = this.inspection!.responses && this.inspection!.responses!.length > 0;
          return !hasResponses
            ? this.inspectionService.getResponses(this.inspectionId!).then((list) => {
                this.inspection!.responses = list;
              }).catch(() => {
                // Keep loading dropdown/common suggestion data even if responses API fails.
                this.inspection!.responses = [];
              })
            : Promise.resolve();
        })
        .then(() => this.loadChecklistLookupData(this.inspection?.assetId))
        .then(() => this.buildResponseMap())
        .then(() => this.loadLinkedIncidentFormIds());
      })
      .catch((err) => {
        this.notify.notify('error', err?.message || 'Failed to load inspection');
      })
      .finally(() => {
        this.loading = false;
        this.logRoleDebug('load.finally');
        this.cdr.markForCheck();
      });
  }

  /** API may return the entity or wrap it ({ data }, { inspection }). */
  private extractInspectionPayload(data: any): Inspection | null {
    if (!data || typeof data !== 'object') return null;
    const candidates = [data, data.data, data.inspection].filter((x) => x && typeof x === 'object');
    for (const c of candidates) {
      const id = c.inspectionId ?? c.id;
      if (id != null && String(id) !== '') {
        return { ...c, inspectionId: String(id) } as Inspection;
      }
    }
    return null;
  }

  /**
   * Build grouped checklist cards from API `checkListItems`, or a single group from legacy flat `items`.
   * Within each form, items are further grouped by `partName` for card-by-card display.
   */
  private resolveChecklistFromInspection(inspection: Inspection): {
    groups: InspectionCheckListGroup[];
    flatItems: InspectionFormItem[];
  } {
    const src: any = inspection ?? {};
    const spares = Array.isArray(src.spares) ? src.spares : [];
    const checklistRaw = src.checkListItems ?? src.checklistItems ?? src.check_list_items;
    if (Array.isArray(checklistRaw) && checklistRaw.length > 0) {
      const groups: InspectionCheckListGroup[] = checklistRaw.map((group: any) => {
        const formId = group?.formId != null ? String(group.formId).trim() : undefined;
        const rawItems = Array.isArray(group?.items) ? group.items : [];
        const items = rawItems
          .map((it: any) =>
            this.normalizeFormItem({
              ...it,
              formId: it?.formId ?? formId
            })
          )
          .sort((a: InspectionFormItem, b: InspectionFormItem) => (a.sequence ?? 0) - (b.sequence ?? 0));
        return {
          formId,
          formName: this.resolveFormDisplayName(formId, group?.formName, inspection),
          items,
          partGroups: this.groupChecklistItemsByPartName(items, spares)
        };
      });
      return { groups, flatItems: groups.flatMap((g) => g.items) };
    }

    const legacyItems = Array.isArray(src.items) ? src.items : [];
    const flatItems = legacyItems
      .map((it: any) => this.normalizeFormItem(it))
      .sort((a: InspectionFormItem, b: InspectionFormItem) => (a.sequence ?? 0) - (b.sequence ?? 0));
    if (!flatItems.length) {
      return { groups: [], flatItems: [] };
    }
    const formId =
      inspection.formId ??
      (Array.isArray(inspection.formIds) && inspection.formIds.length ? inspection.formIds[0] : undefined);
    return {
      groups: [
        {
          formId,
          formName: this.resolveFormDisplayName(formId, inspection.formName, inspection),
          items: flatItems,
          partGroups: this.groupChecklistItemsByPartName(flatItems, spares)
        }
      ],
      flatItems
    };
  }

  /** Group checklist items into part-name categories (preserves first-seen part order). */
  private groupChecklistItemsByPartName(
    items: InspectionFormItem[],
    spares: any[] = []
  ): InspectionCheckListPartGroup[] {
    if (!items.length) return [];
    const order: string[] = [];
    const byPart = new Map<string, InspectionFormItem[]>();
    for (const item of items) {
      const partName = this.resolveChecklistItemPartName(item, spares);
      if (!byPart.has(partName)) {
        byPart.set(partName, []);
        order.push(partName);
      }
      byPart.get(partName)!.push(item);
    }
    return order.map((partName) => {
      const partItems = byPart.get(partName) ?? [];
      const spareId = partItems.find((it) => it.spareId)?.spareId;
      return { partName, spareId, items: partItems };
    });
  }

  private resolveChecklistItemPartName(item: InspectionFormItem, spares: any[] = []): string {
    const fromItem = item.partName != null ? String(item.partName).trim() : '';
    if (fromItem && fromItem !== 'undefined' && fromItem !== 'null') {
      return fromItem;
    }
    const spareId = item.spareId != null ? String(item.spareId).trim() : '';
    if (spareId) {
      const match = spares.find((spare) => {
        const key = spare?.partId ?? spare?.spareId ?? spare?.availableSpare ?? spare?.id;
        return key != null && String(key).trim() === spareId;
      });
      const fromSpare = match?.partName != null ? String(match.partName).trim() : '';
      if (fromSpare && fromSpare !== 'undefined' && fromSpare !== 'null') {
        return fromSpare;
      }
    }
    return 'Other';
  }

  private resolveFormDisplayName(
    formId: string | undefined,
    explicitName: unknown,
    inspection: Inspection
  ): string {
    const fromGroup = explicitName != null ? String(explicitName).trim() : '';
    if (fromGroup && fromGroup !== 'undefined' && fromGroup !== 'null') {
      return fromGroup;
    }
    const formData = Array.isArray(inspection.formData) ? inspection.formData : [];
    if (formId) {
      const match = formData.find((f) => String(f?.formId ?? '').trim() === String(formId).trim());
      const name = match?.name != null ? String(match.name).trim() : '';
      if (name && name !== 'undefined' && name !== 'null') return name;
    }
    if (formId) return formId;
    return inspection.formName?.trim() || 'Checklist';
  }

  /** Per-item form id for save / submit / complete response payloads. */
  private resolveResponseFormId(item: InspectionFormItem): string | undefined {
    const fromItem = item.formId != null ? String(item.formId).trim() : '';
    if (fromItem && fromItem !== 'undefined' && fromItem !== 'null') {
      return fromItem;
    }
    for (const group of this.checkListGroups) {
      if (!group.items.some((i) => i.formItemId === item.formItemId)) continue;
      const groupFormId = group.formId != null ? String(group.formId).trim() : '';
      if (groupFormId && groupFormId !== 'undefined' && groupFormId !== 'null') {
        return groupFormId;
      }
    }
    const inspectionFormId =
      this.inspection?.formId != null ? String(this.inspection.formId).trim() : '';
    if (inspectionFormId && inspectionFormId !== 'undefined' && inspectionFormId !== 'null') {
      return inspectionFormId;
    }
    const formIds = this.inspection?.formIds;
    if (Array.isArray(formIds) && formIds.length === 1) {
      const only = String(formIds[0] ?? '').trim();
      if (only && only !== 'undefined' && only !== 'null') return only;
    }
    return undefined;
  }

  /** Align checklist item shape (formItemId / options) with backend variants. */
  private normalizeFormItem(raw: any): InspectionFormItem {
    const formItemId = raw?.formItemId ?? raw?.itemId ?? raw?.id;
    const formIdRaw = raw?.formId ?? raw?.form_id;
    const formId =
      formIdRaw != null && String(formIdRaw).trim() !== '' && String(formIdRaw) !== 'undefined'
        ? String(formIdRaw).trim()
        : undefined;
    const rawType = String(raw?.itemType ?? 'TEXT').trim().toUpperCase();
    const itemType = (rawType === 'IMAGE' ? 'PHOTO' : rawType) as InspectionFormItem['itemType'];
    let options = raw?.options;
    if (options == null) {
      options = [];
    } else if (typeof options === 'string') {
      try {
        const parsed = JSON.parse(options);
        options = Array.isArray(parsed) ? parsed : [];
      } catch {
        options = options.split(/[,;]/).map((o: string) => o.trim()).filter(Boolean);
      }
    } else if (!Array.isArray(options)) {
      options = [];
    }
    const valueRaw = raw?.value ?? raw?.responseValue ?? raw?.textValue;
    const value =
      valueRaw != null &&
      String(valueRaw).trim() !== '' &&
      String(valueRaw) !== 'undefined' &&
      String(valueRaw) !== 'null'
        ? valueRaw
        : undefined;
    const passFailRaw = raw?.passFail ?? raw?.pass_fail;
    const passFail = passFailRaw === true || passFailRaw === false ? passFailRaw : undefined;

    return {
      ...raw,
      formItemId: formItemId != null ? String(formItemId) : undefined,
      formId,
      sequence: raw.sequence ?? 0,
      label: raw.label ?? '',
      itemType,
      required: !!raw.required,
      options,
      value,
      passFail
    };
  }

  private normalizeResponseRow(r: any): {
    formItemId: string;
    value?: string | number;
    passFail?: boolean;
    url?: string[] | string;
    mediaUrl?: string;
    photoUrl?: string;
    videoUrl?: string;
    audioUrl?: string;
    reason?: string;
    availableSpare?: string;
    serviceType?: string | string[];
  } | null {
    const formItemId = r?.formItemId ?? r?.itemId ?? r?.form_item_id;
    if (formItemId == null || String(formItemId) === '') return null;
    let value = r?.value ?? r?.responseValue ?? r?.textValue;
    if (typeof value === 'string' && (value === 'undefined' || value === 'null')) {
      value = undefined;
    }
    let mediaUrl = r?.mediaUrl ?? r?.media_url;
    if (typeof mediaUrl === 'string' && (mediaUrl === 'undefined' || mediaUrl === 'null')) {
      mediaUrl = undefined;
    }
    let photoUrl = r?.photoUrl ?? r?.photo_url;
    if (typeof photoUrl === 'string' && (photoUrl === 'undefined' || photoUrl === 'null')) {
      photoUrl = undefined;
    }
    let videoUrl = r?.videoUrl ?? r?.video_url;
    if (typeof videoUrl === 'string' && (videoUrl === 'undefined' || videoUrl === 'null')) {
      videoUrl = undefined;
    }
    let audioUrl = r?.audioUrl ?? r?.audio_url;
    if (typeof audioUrl === 'string' && (audioUrl === 'undefined' || audioUrl === 'null')) {
      audioUrl = undefined;
    }
    let reason = r?.reason ?? r?.reasonForFailure ?? r?.reasonForRejection;
    if (typeof reason === 'string' && (reason === 'undefined' || reason === 'null')) {
      reason = undefined;
    }
    const availableSpareRaw = r?.availableSpare ?? r?.spareId ?? r?.spare ?? undefined;
    const availableSpareParsed = this.parseSpareIds(availableSpareRaw);
    const availableSpare = availableSpareParsed.length ? availableSpareParsed[0] : undefined;
    const serviceTypeRaw =
      r?.serviceTypes ?? r?.serviceTypeId ?? r?.serviceId ?? r?.id ?? r?.serviceType ?? undefined;
    const serviceType = Array.isArray(serviceTypeRaw)
      ? serviceTypeRaw
          .map((value) => String(value ?? '').trim())
          .filter((value) => value && value !== 'undefined' && value !== 'null')
      : serviceTypeRaw != null && String(serviceTypeRaw).trim() !== ''
        ? String(serviceTypeRaw).trim()
        : undefined;
    const fileIdUrls = this.mediaRefsToDownloadUrls(r?.fileId ?? r?.file_id);
    const urlField = r?.url;
    return {
      formItemId: String(formItemId),
      value: value as string | number | undefined,
      passFail: r?.passFail ?? r?.pass_fail,
      url: fileIdUrls.length ? fileIdUrls : urlField,
      mediaUrl,
      photoUrl,
      videoUrl,
      audioUrl,
      reason,
      availableSpare: availableSpare != null && String(availableSpare).trim() !== '' ? String(availableSpare).trim() : undefined,
      serviceType
    };
  }

  private buildResponseMap(): void {
    const list: any[] = this.inspection?.responses ?? [];
    const itemTypeById: Record<string, string> = {};
    this.items.forEach((item) => {
      if (!item.formItemId) return;
      itemTypeById[item.formItemId] = item.itemType;
    });
    this.responseMap = {};
    list.forEach((raw) => {
      const r = this.normalizeResponseRow(raw);
      if (!r) return;
      const itemType = itemTypeById[r.formItemId];
      const shouldParseMediaFromValue = itemType === 'PHOTO' || itemType === 'VIDEO' || itemType === 'AUDIO';
      const urls = this.parseStoredMediaUrls(
        shouldParseMediaFromValue ? r.value : undefined,
        r.url,
        r.mediaUrl ?? r.photoUrl,
        r.videoUrl,
        r.audioUrl
      );
      this.responseMap[r.formItemId] = {
        value: r.value,
        passFail: r.passFail,
        url: urls,
        mediaUrl: r.mediaUrl,
        evidenceUrls: urls,
        photoUrl: urls[0],
        photoUrls: urls,
        reason: r.reason,
        availableSpare: r.availableSpare,
        serviceType: r.serviceType
      };
    });
    this.mergeChecklistItemEmbeddedResponses();
    this.items.forEach((it) => {
      const id = it.formItemId;
      if (!id) return;
      if (!this.responseMap[id]) {
        this.responseMap[id] = {};
        return;
      }
      const rv = this.responseMap[id]!;
      if (it.itemType === 'VIDEO') {
        const migrated = rv.photoUrls?.length ? [...rv.photoUrls] : (rv.photoUrl ? [rv.photoUrl] : []);
        rv.videoUrls = migrated;
        rv.videoUrl = migrated[0];
        rv.photoUrls = undefined;
        rv.photoUrl = undefined;
        rv.audioUrls = undefined;
        rv.audioUrl = undefined;
      } else if (it.itemType === 'AUDIO') {
        const migrated = rv.photoUrls?.length ? [...rv.photoUrls] : (rv.photoUrl ? [rv.photoUrl] : []);
        rv.audioUrls = migrated;
        rv.audioUrl = migrated[0];
        rv.photoUrls = undefined;
        rv.photoUrl = undefined;
        rv.videoUrls = undefined;
        rv.videoUrl = undefined;
      } else if (it.itemType === 'PHOTO') {
        rv.videoUrls = undefined;
        rv.videoUrl = undefined;
        rv.audioUrls = undefined;
        rv.audioUrl = undefined;
      } else {
        rv.photoUrls = undefined;
        rv.photoUrl = undefined;
        rv.videoUrls = undefined;
        rv.videoUrl = undefined;
        rv.audioUrls = undefined;
        rv.audioUrl = undefined;
      }
    });
    this.items.forEach((it) => {
      if (it.formItemId && !this.responseMap[it.formItemId]) {
        this.responseMap[it.formItemId] = {};
      }
    });
    const commonFromInspection = this.extractCommonSuggestionsFromInspection();
    const firstBinaryResponse = this.items
      .filter((it) => it.itemType === 'YES_NO' || it.itemType === 'PASS_FAIL')
      .map((it) => (it.formItemId ? this.responseMap[it.formItemId] : undefined))
      .find((row) => !!row && (!!row.availableSpare || !!row.serviceType));
    let nextSpareIds = commonFromInspection.spareIds.length
      ? [...commonFromInspection.spareIds]
      : (firstBinaryResponse?.availableSpare ? [firstBinaryResponse.availableSpare] : []);
    let nextQtys = commonFromInspection.spareIds.length
      ? [...commonFromInspection.partQtys]
      : nextSpareIds.map(() => 1);
    if (nextSpareIds.length && nextQtys.length !== nextSpareIds.length) {
      nextQtys = this.parsePartsQty(nextQtys, nextSpareIds.length);
    }
    if (nextSpareIds.length) {
      this.suggestionPartRows = nextSpareIds.map((id, i) => ({
        rowId: this.newSuggestionPartRowId(),
        spareId: String(id ?? '').trim(),
        qty: nextQtys[i] ?? 1
      }));
    } else {
      this.suggestionPartRows = [this.createEmptySuggestionPartRow()];
    }
    this.commonServiceTypeIds = commonFromInspection.serviceTypeIds.length
      ? [...commonFromInspection.serviceTypeIds]
      : this.resolveServiceTypeIds(firstBinaryResponse?.serviceType);
    this.commonSpareName = commonFromInspection.spareName;
    this.commonServiceTypeName = commonFromInspection.serviceTypeName;
    this.ensureCommonSelectionOptions();
    this.refreshPhotoPreviewBlobs();
    this.refreshVideoPreviewBlobs();
    this.refreshAudioPreviewBlobs();
  }

  private extractCommonSuggestionsFromInspection(): {
    spareIds: string[];
    partQtys: number[];
    serviceTypeIds: string[];
    spareName?: string;
    serviceTypeName?: string;
  } {
    const src: any = this.inspection ?? {};
    const common: any = src?.common ?? src?.commonSuggestion ?? {};
    const rawApi: any = this.rawInspectionApiPayload ?? {};
    const rawRoot: any = rawApi?.data ?? rawApi;
    const rawInspection: any = rawRoot?.inspection ?? rawRoot;
    const partsIdRaw =
      common?.parts ??
      src?.parts ??
      src?.spares ??
      rawInspection?.parts ??
      rawInspection?.spares ??
      rawRoot?.parts ??
      rawRoot?.spares ??
      undefined;
    const partsQtyRaw =
      common?.partsQty ??
      src?.partsQty ??
      rawInspection?.partsQty ??
      rawRoot?.partsQty ??
      undefined;
    const spareIdRaw =
      common?.spareId ??
      common?.spareIds ??
      common?.availableSpare ??
      src?.spareId ??
      src?.spareIds ??
      src?.availableSpare ??
      src?.spare ??
      rawInspection?.spareId ??
      rawInspection?.spareIds ??
      rawInspection?.availableSpare ??
      rawInspection?.spare ??
      rawRoot?.spareId ??
      rawRoot?.spareIds ??
      undefined;
    const serviceTypeIdRaw =
      common?.serviceTypeId ??
      common?.serviceTypes ??
      src?.serviceTypes ??
      src?.serviceTypeId ??
      common?.serviceId ??
      src?.serviceId ??
      src?.serviceType ??
      rawInspection?.serviceTypes ??
      rawInspection?.serviceTypeId ??
      rawInspection?.serviceId ??
      rawInspection?.serviceType ??
      rawRoot?.serviceTypes ??
      rawRoot?.serviceTypeId ??
      undefined;
    const fromObjects = this.parsePartsAsPartIdQuantityObjects(partsIdRaw);
    let spareIds: string[];
    let partQtys: number[];
    if (fromObjects.spareIds.length) {
      spareIds = fromObjects.spareIds;
      partQtys = fromObjects.partQtys;
    } else {
      const fromParts = this.parseSpareIds(partsIdRaw);
      spareIds = fromParts.length ? fromParts : this.parseSpareIds(spareIdRaw);
      partQtys = this.parsePartsQty(partsQtyRaw, spareIds.length);
    }
    const serviceTypeIds = this.resolveServiceTypeIds(serviceTypeIdRaw);
    const spareNameRaw =
      common?.spareName ??
      src?.spareName ??
      rawInspection?.spareName ??
      rawRoot?.spareName ??
      undefined;
    const serviceTypeNameRaw =
      common?.serviceTypeName ??
      src?.serviceTypeName ??
      rawInspection?.serviceTypeName ??
      rawRoot?.serviceTypeName ??
      undefined;
    const spareName = spareNameRaw != null ? String(spareNameRaw).trim() : '';
    const serviceTypeName = serviceTypeNameRaw != null ? String(serviceTypeNameRaw).trim() : '';
    return {
      spareIds,
      partQtys,
      serviceTypeIds,
      spareName: spareName && spareName !== 'undefined' && spareName !== 'null' ? spareName : undefined,
      serviceTypeName:
        serviceTypeName && serviceTypeName !== 'undefined' && serviceTypeName !== 'null'
          ? serviceTypeName
          : undefined
    };
  }

  private parsePartsQty(raw: unknown, len: number): number[] {
    if (len <= 0) return [];
    const one = () => Array.from({ length: len }, () => 1);
    if (raw == null) return one();
    let arr: unknown[] = [];
    if (Array.isArray(raw)) {
      arr = raw;
    } else if (typeof raw === 'string') {
      const t = raw.trim();
      if (t.startsWith('[')) {
        try {
          const parsed = JSON.parse(t);
          if (Array.isArray(parsed)) arr = parsed;
        } catch {
          return one();
        }
      } else {
        return one();
      }
    } else {
      return one();
    }
    return one().map((_, i) => {
      const n = Number(arr[i]);
      return Number.isFinite(n) && n >= 1 ? Math.min(999999, Math.floor(n)) : 1;
    });
  }

  private parseSpareIds(raw: unknown): string[] {
    const normalizePartToken = (value: unknown): string => {
      const token = String(value ?? '').trim();
      if (!token || token === 'undefined' || token === 'null') return '';
      // Backend may send availableSpare entries like "SPR003:1"; keep only partId for dropdown binding.
      const colonIdx = token.indexOf(':');
      if (colonIdx > 0) {
        const left = token.substring(0, colonIdx).trim();
        const right = token.substring(colonIdx + 1).trim();
        if (left && /^\d+$/.test(right)) return left;
      }
      return token;
    };

    if (raw == null) return [];
    if (Array.isArray(raw)) {
      return raw
        .map((value) => normalizePartToken(value))
        .filter((value) => value && value !== 'undefined' && value !== 'null');
    }
    const asText = String(raw).trim();
    if (!asText || asText === 'undefined' || asText === 'null') return [];
    if (asText.startsWith('[')) {
      try {
        const parsed = JSON.parse(asText);
        if (Array.isArray(parsed)) {
          return parsed
            .map((value) => normalizePartToken(value))
            .filter((value) => value && value !== 'undefined' && value !== 'null');
        }
      } catch {
        // keep plain string fallback
      }
    }
    const normalized = normalizePartToken(asText);
    return normalized ? [normalized] : [];
  }

  /**
   * Parses `parts` when the API returns `[{ partId, quantity }, …]`.
   * Returns empty spareIds when `parts` is a legacy id list or other shape.
   */
  private parsePartsAsPartIdQuantityObjects(partsRaw: unknown): {
    spareIds: string[];
    partQtys: number[];
  } {
    if (!Array.isArray(partsRaw) || partsRaw.length === 0) {
      return { spareIds: [], partQtys: [] };
    }
    const first = partsRaw[0];
    if (first == null || typeof first !== 'object' || Array.isArray(first)) {
      return { spareIds: [], partQtys: [] };
    }
    const fo = first as Record<string, unknown>;
    if (fo['partId'] == null && fo['spareId'] == null) {
      return { spareIds: [], partQtys: [] };
    }
    const spareIds: string[] = [];
    const partQtys: number[] = [];
    for (const item of partsRaw) {
      if (item == null || typeof item !== 'object' || Array.isArray(item)) continue;
      const rec = item as Record<string, unknown>;
      const id = String(rec['partId'] ?? rec['spareId'] ?? '').trim();
      if (!id || id === 'undefined' || id === 'null') continue;
      const qRaw = rec['quantity'] ?? rec['qty'] ?? 1;
      const n = typeof qRaw === 'number' ? qRaw : Number(String(qRaw).trim());
      const q = Number.isFinite(n) && n >= 1 ? Math.min(999999, Math.floor(n)) : 1;
      spareIds.push(id);
      partQtys.push(q);
    }
    return { spareIds, partQtys };
  }

  /** Public static file URLs from upload (`/uploads/`) can be shown directly without bearer fetch. */
  private isDirectDisplayMediaUrl(url: string): boolean {
    const u = (url || '').trim();
    if (!u || /^(blob:|data:)/i.test(u)) return false;
    if (!/^https?:\/\//i.test(u)) return false;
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

  /** Encode path segments so filenames with spaces load in `<img src>`. */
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

  private registerUploadedMediaFileId(displayUrl: string, fileId?: string): void {
    const url = String(displayUrl ?? '').trim();
    const id = String(fileId ?? '').trim();
    if (url && id) this.mediaFileIdByUrl[url] = id;
  }

  private resolveMediaFileId(url: string | undefined): string | undefined {
    const u = String(url ?? '').trim();
    if (!u) return undefined;
    const mapped = this.mediaFileIdByUrl[u];
    if (mapped) return mapped;
    return this.extractFileIdFromMediaRef(u);
  }

  /** Thumbnail src for PHOTO checklist (blob URL after bearer fetch, like asset-list). */
  getPhotoThumbnailSrc(serverUrl: string): string {
    const u = (serverUrl || '').trim();
    if (!u) return '';
    if (/^(blob:|data:)/i.test(u)) return u;
    if (this.isDirectDisplayMediaUrl(u)) return this.normalizeMediaDisplayUrl(u);
    return this.photoPreviewBlobUrls[u] ?? '';
  }

  /** True when thumbnail is ready or URL does not need deferred fetch. */
  isPhotoThumbnailReady(serverUrl: string): boolean {
    const u = (serverUrl || '').trim();
    if (!u) return false;
    if (/^(blob:|data:)/i.test(u)) return true;
    if (this.isDirectDisplayMediaUrl(u)) return true;
    return !!this.photoPreviewBlobUrls[u];
  }

  private getAllPhotoServerUrls(): Set<string> {
    const out = new Set<string>();
    this.items.forEach((it) => {
      const urls =
        it.itemType === 'PHOTO'
          ? this.getPhotoUrls(it)
          : (it.itemType === 'YES_NO' || it.itemType === 'PASS_FAIL')
            ? this.getChecklistEvidenceUrls(it).filter((u) => this.getChecklistEvidenceType(u) === 'PHOTO')
            : [];
      urls.forEach((u) => {
        const s = String(u).trim();
        if (s) out.add(s);
      });
    });
    return out;
  }

  private clearPhotoPreviewBlobUrls(): void {
    Object.values(this.photoPreviewBlobUrls).forEach((blobUrl) => URL.revokeObjectURL(blobUrl));
    this.photoPreviewBlobUrls = {};
  }

  private clearVideoPreviewBlobUrls(): void {
    Object.values(this.videoPreviewBlobUrls).forEach((blobUrl) => URL.revokeObjectURL(blobUrl));
    this.videoPreviewBlobUrls = {};
  }

  private clearAudioPreviewBlobUrls(): void {
    Object.values(this.audioPreviewBlobUrls).forEach((blobUrl) => URL.revokeObjectURL(blobUrl));
    this.audioPreviewBlobUrls = {};
  }

  private getAllVideoUrls(): Set<string> {
    const out = new Set<string>();
    this.items.forEach((it) => {
      const urls =
        it.itemType === 'VIDEO'
          ? this.getVideoUrls(it)
          : (it.itemType === 'YES_NO' || it.itemType === 'PASS_FAIL')
            ? this.getChecklistEvidenceUrls(it).filter((u) => this.getChecklistEvidenceType(u) === 'VIDEO')
            : [];
      urls.forEach((u) => {
        const s = String(u).trim();
        if (s) out.add(s);
      });
    });
    return out;
  }

  private getAllAudioUrls(): Set<string> {
    const out = new Set<string>();
    this.items.forEach((it) => {
      const urls =
        it.itemType === 'AUDIO'
          ? this.getAudioUrls(it)
          : (it.itemType === 'YES_NO' || it.itemType === 'PASS_FAIL')
            ? this.getChecklistEvidenceUrls(it).filter((u) => this.getChecklistEvidenceType(u) === 'AUDIO')
            : [];
      urls.forEach((u) => {
        const s = String(u).trim();
        if (s) out.add(s);
      });
    });
    return out;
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

  private refreshVideoPreviewBlobs(): void {
    const active = this.getAllVideoUrls();
    Object.keys(this.videoPreviewBlobUrls).forEach((key) => {
      if (!active.has(key)) {
        URL.revokeObjectURL(this.videoPreviewBlobUrls[key]);
        delete this.videoPreviewBlobUrls[key];
      }
    });
    Object.keys(this.videoThumbnailUrls).forEach((key) => {
      if (!active.has(key)) delete this.videoThumbnailUrls[key];
    });
    const seq = ++this.videoBlobLoadSeq;
    void this.fillVideoPreviewBlobs(seq, active);
  }

  private async fillVideoPreviewBlobs(loadSeq: number, active: Set<string>): Promise<void> {
    for (const url of active) {
      if (loadSeq !== this.videoBlobLoadSeq) return;
      if (this.videoThumbnailUrls[url]) continue;
      const playableUrl = await this.resolveVideoBlobUrl(url, loadSeq);
      if (loadSeq !== this.videoBlobLoadSeq) return;
      if (!playableUrl) continue;
      await this.generateAndStoreVideoThumbnail(url, playableUrl, loadSeq);
    }
  }

  /** Load video bytes as a blob URL so canvas thumbnail capture is not blocked by CORS. */
  private async resolveVideoBlobUrl(serverUrl: string, loadSeq: number): Promise<string | null> {
    const u = (serverUrl || '').trim();
    if (!u) return null;
    if (/^(blob:|data:)/i.test(u)) return u;
    if (this.videoPreviewBlobUrls[u]) return this.videoPreviewBlobUrls[u];

    const fileId = this.resolveMediaFileId(u);
    if (fileId) {
      const downloadUrl = this.auth.resolveFileDownloadUrl(fileId);
      const fromFileId = await this.auth.getMediaBlobUrl(downloadUrl);
      if (loadSeq !== this.videoBlobLoadSeq) {
        if (fromFileId) URL.revokeObjectURL(fromFileId);
        return null;
      }
      if (fromFileId) {
        this.videoPreviewBlobUrls[u] = fromFileId;
        return fromFileId;
      }
    }

    const fromUrl = await this.auth.getMediaBlobUrl(u);
    if (loadSeq !== this.videoBlobLoadSeq) {
      if (fromUrl) URL.revokeObjectURL(fromUrl);
      return null;
    }
    if (fromUrl) {
      this.videoPreviewBlobUrls[u] = fromUrl;
      return fromUrl;
    }

    if (this.isDirectDisplayMediaUrl(u)) {
      try {
        const resp = await fetch(this.normalizeMediaDisplayUrl(u));
        if (resp.ok) {
          const blobUrl = URL.createObjectURL(await resp.blob());
          if (loadSeq !== this.videoBlobLoadSeq) {
            URL.revokeObjectURL(blobUrl);
            return null;
          }
          this.videoPreviewBlobUrls[u] = blobUrl;
          return blobUrl;
        }
      } catch {
        /* public fetch unavailable (CORS) */
      }
    }
    return null;
  }

  private storeVideoThumbnail(serverUrl: string, thumbnail: string | null | undefined): void {
    const key = (serverUrl || '').trim();
    const thumb = (thumbnail || '').trim();
    if (!key || !thumb) return;
    this.videoThumbnailUrls[key] = thumb;
    this.cdr.markForCheck();
  }

  /** Capture a thumbnail from a local File before upload (avoids server/CORS issues). */
  private async createVideoThumbnailFromFile(file: File): Promise<string | null> {
    const localBlobUrl = URL.createObjectURL(file);
    try {
      return await this.generateVideoThumbnail(localBlobUrl);
    } finally {
      URL.revokeObjectURL(localBlobUrl);
    }
  }

  private async uploadInspectionVideoFile(
    file: File
  ): Promise<{ url: string; fileId?: string; thumbnail?: string | null } | null> {
    const rows = await this.uploadInspectionVideoFiles([file]);
    return rows[0] ?? null;
  }

  private async uploadInspectionVideoFiles(
    files: File[]
  ): Promise<Array<{ url: string; fileId?: string; thumbnail?: string | null }>> {
    const uploadResults = await this.uploadInspectionMediaFiles(files);
    const thumbs = await Promise.all(
      files.slice(0, uploadResults.length).map((f) => this.createVideoThumbnailFromFile(f))
    );
    return uploadResults.map((r, i) => ({ ...r, thumbnail: thumbs[i] ?? null }));
  }

  private async generateAndStoreVideoThumbnail(serverUrl: string, playableUrl: string, loadSeq: number): Promise<void> {
    if (!playableUrl) return;
    if (this.videoThumbnailUrls[serverUrl]) return;
    const thumb = await this.generateVideoThumbnail(playableUrl);
    if (loadSeq !== this.videoBlobLoadSeq) return;
    this.storeVideoThumbnail(serverUrl, thumb);
  }

  private refreshAudioPreviewBlobs(): void {
    const active = this.getAllAudioUrls();
    Object.keys(this.audioPreviewBlobUrls).forEach((key) => {
      if (!active.has(key)) {
        URL.revokeObjectURL(this.audioPreviewBlobUrls[key]);
        delete this.audioPreviewBlobUrls[key];
      }
    });
    const seq = ++this.audioBlobLoadSeq;
    void this.fillAudioPreviewBlobs(seq, active);
  }

  private async fillAudioPreviewBlobs(loadSeq: number, active: Set<string>): Promise<void> {
    for (const url of active) {
      if (loadSeq !== this.audioBlobLoadSeq) return;
      if (/^(blob:|data:)/i.test(url)) continue;
      if (this.isDirectDisplayMediaUrl(url)) continue;
      if (this.audioPreviewBlobUrls[url]) continue;
      const blobUrl = await this.auth.getMediaBlobUrl(url);
      if (loadSeq !== this.audioBlobLoadSeq) {
        if (blobUrl) URL.revokeObjectURL(blobUrl);
        return;
      }
      if (blobUrl) {
        this.audioPreviewBlobUrls[url] = blobUrl;
        this.cdr.markForCheck();
      }
    }
  }

  private generateVideoThumbnail(url: string, seekSeconds = 0.1): Promise<string | null> {
    return new Promise((resolve) => {
      const video = document.createElement('video');
      video.preload = 'auto';
      video.muted = true;
      video.playsInline = true;
      video.setAttribute('playsinline', 'true');
      if (/^https?:\/\//i.test(url)) {
        video.crossOrigin = 'anonymous';
      }

      let settled = false;
      let seekStarted = false;
      let captureScheduled = false;
      const timeoutId = window.setTimeout(() => done(null), 20000);

      const done = (value: string | null) => {
        if (settled) return;
        settled = true;
        window.clearTimeout(timeoutId);
        video.pause();
        video.removeAttribute('src');
        video.load();
        resolve(value);
      };

      const captureFrame = () => {
        if (captureScheduled) return;
        captureScheduled = true;
        window.setTimeout(() => {
          try {
            const width = video.videoWidth;
            const height = video.videoHeight;
            if (!width || !height) return done(null);
            const canvas = document.createElement('canvas');
            canvas.width = width;
            canvas.height = height;
            const ctx = canvas.getContext('2d');
            if (!ctx) return done(null);
            ctx.drawImage(video, 0, 0, width, height);
            done(canvas.toDataURL('image/jpeg', 0.85));
          } catch {
            done(null);
          }
        }, 50);
      };

      const seekToFrame = () => {
        if (seekStarted) return;
        seekStarted = true;
        const duration = Number.isFinite(video.duration) && video.duration > 0 ? video.duration : null;
        const target = duration == null ? seekSeconds : Math.min(seekSeconds, Math.max(0, duration - 0.01));
        const onSeeked = () => {
          video.removeEventListener('seeked', onSeeked);
          captureFrame();
        };
        video.addEventListener('seeked', onSeeked);
        window.setTimeout(() => {
          if (!settled) captureFrame();
        }, 1200);
        try {
          if (Math.abs(video.currentTime - target) < 0.001) {
            captureFrame();
          } else {
            video.currentTime = target;
          }
        } catch {
          captureFrame();
        }
      };

      video.addEventListener('error', () => done(null), { once: true });
      video.addEventListener('loadeddata', () => seekToFrame(), { once: true });
      video.addEventListener('loadedmetadata', () => {
        if (video.readyState >= HTMLMediaElement.HAVE_CURRENT_DATA) {
          seekToFrame();
        }
      }, { once: true });

      video.src = url;
      video.load();
    });
  }

  getVideoThumbnailSrc(url: string): string {
    const key = (url || '').trim();
    if (!key) return '';
    return this.videoThumbnailUrls[key] ?? '';
  }

  /** Seek inline video preview to 0.1s when canvas thumbnail is unavailable. */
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

  openMediaPreview(type: 'PHOTO' | 'VIDEO' | 'AUDIO', url: string): void {
    const raw = (url || '').trim();
    if (!raw) return;
    const resolved =
      type === 'PHOTO'
        ? (this.getPhotoThumbnailSrc(raw) || raw)
        : type === 'VIDEO'
          ? this.getVideoPlayableSrc(raw)
          : this.getAudioPlayableSrc(raw);
    if ((type === 'VIDEO' || type === 'AUDIO') && !resolved) {
      this.notify.notify('warning', `${type === 'VIDEO' ? 'Video' : 'Audio'} is still loading.`);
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

  downloadMedia(typeUrl: string, mediaType: 'PHOTO' | 'VIDEO' | 'AUDIO', event?: Event): void {
    event?.stopPropagation();
    const sourceUrl = String(typeUrl ?? '').trim();
    if (!sourceUrl) return;
    const fallbackFileName = this.getMediaDownloadFallbackName(mediaType);
    if (/^blob:|^data:/i.test(sourceUrl)) {
      this.triggerDownload(sourceUrl, this.getFileNameFromUrl(sourceUrl, fallbackFileName));
      return;
    }
    if (this.isDirectDisplayMediaUrl(sourceUrl)) {
      this.triggerDownload(this.normalizeMediaDisplayUrl(sourceUrl), this.getFileNameFromUrl(sourceUrl, fallbackFileName));
      return;
    }
    this.auth.getMediaBlobUrl(sourceUrl).then((blobUrl) => {
      if (!blobUrl) {
        this.notify.notify('error', 'Unable to download attachment.');
        return;
      }
      this.triggerDownload(blobUrl, this.getFileNameFromUrl(sourceUrl, fallbackFileName));
      setTimeout(() => URL.revokeObjectURL(blobUrl), 15000);
    }).catch(() => this.notify.notify('error', 'Unable to download attachment.'));
  }

  private triggerDownload(href: string, fileName: string): void {
    const anchor = document.createElement('a');
    anchor.href = href;
    anchor.download = fileName;
    anchor.rel = 'noopener';
    document.body.appendChild(anchor);
    anchor.click();
    document.body.removeChild(anchor);
  }

  private getMediaDownloadFallbackName(mediaType: 'PHOTO' | 'VIDEO' | 'AUDIO'): string {
    if (mediaType === 'VIDEO') return 'video';
    if (mediaType === 'AUDIO') return 'audio';
    return 'image';
  }

  private getFileNameFromUrl(url: string, fallback: string): string {
    const source = String(url ?? '').trim();
    if (!source) return fallback;
    try {
      const cleanPath = source.split('?')[0].split('#')[0];
      const segments = cleanPath.split('/').filter(Boolean);
      const lastSegment = segments.length ? decodeURIComponent(segments[segments.length - 1]).trim() : '';
      if (!lastSegment || lastSegment.toLowerCase() === 'download') return fallback;
      return lastSegment;
    } catch {
      return fallback;
    }
  }

  /**
   * Drop blob URLs no longer referenced, then fetch missing thumbnails with auth headers
   * (same approach as asset-list protected row images).
   */
  private refreshPhotoPreviewBlobs(): void {
    const active = this.getAllPhotoServerUrls();
    Object.keys(this.photoPreviewBlobUrls).forEach((key) => {
      if (!active.has(key)) {
        URL.revokeObjectURL(this.photoPreviewBlobUrls[key]);
        delete this.photoPreviewBlobUrls[key];
      }
    });
    const seq = ++this.photoBlobLoadSeq;
    void this.fillPhotoPreviewBlobs(seq, active);
  }

  private async fillPhotoPreviewBlobs(loadSeq: number, active: Set<string>): Promise<void> {
    for (const url of active) {
      if (loadSeq !== this.photoBlobLoadSeq) return;
      if (/^(blob:|data:)/i.test(url)) continue;
      if (this.isDirectDisplayMediaUrl(url)) continue;
      if (this.photoPreviewBlobUrls[url]) continue;
      const blobUrl = await this.auth.getImageBlobUrl(url);
      if (loadSeq !== this.photoBlobLoadSeq) {
        if (blobUrl) URL.revokeObjectURL(blobUrl);
        return;
      }
      if (blobUrl) {
        this.photoPreviewBlobUrls[url] = blobUrl;
        this.cdr.markForCheck();
      }
    }
  }

  getResponse(item: InspectionFormItem): ResponseValue {
    const id = item.formItemId;
    if (!id) return {};
    return this.responseMap[id] ?? {};
  }

  /** Avoid literal "undefined" in native input [value] bindings. */
  displayTextValue(item: InspectionFormItem): string {
    const v = this.getResponse(item).value;
    if (v == null) return '';
    const s = String(v).trim();
    if (s === 'undefined' || s === 'null') return '';
    return s;
  }

  displayNumberInputValue(item: InspectionFormItem): string {
    const v = this.getResponse(item).value;
    if (v == null || v === '') return '';
    const n = typeof v === 'number' ? v : Number(v);
    return Number.isNaN(n) ? '' : String(n);
  }

  /** HTML date input expects yyyy-MM-dd. */
  displayDateInputValue(item: InspectionFormItem): string {
    const v = this.getResponse(item).value;
    if (v == null || v === '') return '';
    const s = String(v).trim();
    if (s === 'undefined' || s === 'null') return '';
    if (/^\d{4}-\d{2}-\d{2}/.test(s)) return s.substring(0, 10);
    const d = new Date(s);
    if (Number.isNaN(d.getTime())) return '';
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${y}-${m}-${day}`;
  }

  /** Map API `fileId` / uuid refs to bearer-friendly download URLs. */
  private mediaRefsToDownloadUrls(raw: unknown): string[] {
    return this.tryParseUrlList(raw)
      .map((ref) => this.toDownloadUrlFromMediaRef(ref))
      .filter((u): u is string => !!u);
  }

  private toDownloadUrlFromMediaRef(ref: string): string {
    const s = String(ref ?? '').trim();
    if (!s || s === 'undefined' || s === 'null') return '';
    if (/^(blob:|data:)/i.test(s)) return s;
    return this.auth.resolveFileDownloadUrl(s);
  }

  /**
   * Prefill answers from `checkListItems[].items[].value` when not already in `responses`.
   */
  private mergeChecklistItemEmbeddedResponses(): void {
    this.items.forEach((item) => {
      const id = item.formItemId;
      if (!id) return;
      const existing = this.responseMap[id];
      const hasExisting =
        !!existing &&
        (existing.passFail !== undefined ||
          (existing.value != null && String(existing.value).trim() !== '') ||
          (existing.photoUrls?.length ?? 0) > 0 ||
          (existing.videoUrls?.length ?? 0) > 0 ||
          (existing.audioUrls?.length ?? 0) > 0 ||
          (existing.evidenceUrls?.length ?? 0) > 0);
      if (hasExisting) return;

      const embeddedValue = item.value;
      const embeddedPassFail = item.passFail;
      if (
        (embeddedValue == null || String(embeddedValue).trim() === '') &&
        embeddedPassFail === undefined
      ) {
        return;
      }

      const itemType = item.itemType;
      const shouldParseMediaFromValue = itemType === 'PHOTO' || itemType === 'VIDEO' || itemType === 'AUDIO';
      const urls = this.parseStoredMediaUrls(
        shouldParseMediaFromValue ? embeddedValue : undefined,
        undefined,
        undefined,
        undefined,
        undefined
      );
      this.responseMap[id] = {
        value:
          itemType === 'PHOTO' || itemType === 'VIDEO' || itemType === 'AUDIO'
            ? undefined
            : embeddedValue ?? undefined,
        passFail: embeddedPassFail,
        url: urls,
        evidenceUrls: urls,
        photoUrl: urls[0],
        photoUrls: itemType === 'PHOTO' ? urls : undefined,
        videoUrls: itemType === 'VIDEO' ? urls : undefined,
        audioUrls: itemType === 'AUDIO' ? urls : undefined
      };
    });
  }

  /**
   * Parse media URL list from API (`value` may be a JSON array string; typed URL fields hold the first file).
   */
  private parseStoredMediaUrls(
    value: unknown,
    url: unknown,
    photoUrl: string | undefined,
    videoUrl?: string | undefined,
    audioUrl?: string | undefined,
    fileId?: unknown
  ): string[] {
    const fromFileId = this.mediaRefsToDownloadUrls(fileId);
    if (fromFileId.length) return fromFileId;
    const fromUrl = this.tryParseUrlList(url).map((u) => this.toDownloadUrlFromMediaRef(u));
    if (fromUrl.length) return fromUrl;
    const fromVal = this.tryParseUrlList(value).map((u) => this.toDownloadUrlFromMediaRef(u));
    if (fromVal.length) return fromVal;
    const fromVideo = this.tryParseUrlList(videoUrl).map((u) => this.toDownloadUrlFromMediaRef(u));
    if (fromVideo.length) return fromVideo;
    const fromAudio = this.tryParseUrlList(audioUrl).map((u) => this.toDownloadUrlFromMediaRef(u));
    if (fromAudio.length) return fromAudio;
    const fromPhoto = this.tryParseUrlList(photoUrl).map((u) => this.toDownloadUrlFromMediaRef(u));
    if (fromPhoto.length) return fromPhoto;
    return [];
  }

  /** Convert full download URL (or raw id) to fileId for API payloads. */
  private extractFileIdFromMediaRef(raw: unknown): string | undefined {
    if (raw == null) return undefined;
    const input = String(raw).trim();
    if (!input || input === 'undefined' || input === 'null') return undefined;
    if (!input.includes('/')) return input;
    const clean = input.split('?')[0].replace(/\/+$/, '');
    const fileId = clean.substring(clean.lastIndexOf('/') + 1).trim();
    return fileId || undefined;
  }

  private tryParseUrlList(raw: unknown): string[] {
    if (raw == null || raw === '') return [];
    if (Array.isArray(raw)) {
      return raw.map((x) => String(x).trim()).filter((s) => s.length > 0);
    }
    const s = String(raw).trim();
    if (!s || s === 'undefined' || s === 'null') return [];
    if (s.startsWith('[')) {
      try {
        const parsed = JSON.parse(s);
        if (Array.isArray(parsed)) {
          return parsed.map((x) => String(x).trim()).filter((t) => t.length > 0);
        }
      } catch {
        /* not JSON */
      }
    }
    return [s];
  }

  getPhotoUrls(item: InspectionFormItem): string[] {
    const id = item.formItemId;
    if (!id) return [];
    const r = this.responseMap[id] ?? {};
    if (r.photoUrls && r.photoUrls.length) return r.photoUrls;
    const single = r.photoUrl?.trim();
    if (single && single !== 'undefined' && single !== 'null') return [single];
    return [];
  }

  setPhotoUrls(item: InspectionFormItem, urls: string[]): void {
    const id = item.formItemId;
    if (!id) return;
    if (!this.responseMap[id]) this.responseMap[id] = {};
    const cleaned = urls.map((u) => String(u).trim()).filter((u) => u.length > 0);
    this.responseMap[id].photoUrls = cleaned;
    this.responseMap[id].photoUrl = cleaned[0];
    this.responseMap[id].mediaUrl = cleaned[0];
    this.refreshPhotoPreviewBlobs();
  }

  removePhotoAt(item: InspectionFormItem, index: number): void {
    if (this.isReadOnly) return;
    const urls = [...this.getPhotoUrls(item)];
    if (index < 0 || index >= urls.length) return;
    urls.splice(index, 1);
    this.setPhotoUrls(item, urls);
  }

  getVideoUrls(item: InspectionFormItem): string[] {
    const id = item.formItemId;
    if (!id) return [];
    const r = this.responseMap[id] ?? {};
    if (r.videoUrls && r.videoUrls.length) return r.videoUrls;
    const single = r.videoUrl?.trim();
    if (single && single !== 'undefined' && single !== 'null') return [single];
    return [];
  }

  setVideoUrls(item: InspectionFormItem, urls: string[]): void {
    const id = item.formItemId;
    if (!id) return;
    if (!this.responseMap[id]) this.responseMap[id] = {};
    const cleaned = urls.map((u) => String(u).trim()).filter((u) => u.length > 0);
    this.responseMap[id].videoUrls = cleaned;
    this.responseMap[id].videoUrl = cleaned[0];
    this.responseMap[id].mediaUrl = cleaned[0];
    this.refreshVideoPreviewBlobs();
  }

  removeVideoAt(item: InspectionFormItem, index: number): void {
    if (this.isReadOnly) return;
    const urls = [...this.getVideoUrls(item)];
    if (index < 0 || index >= urls.length) return;
    urls.splice(index, 1);
    this.setVideoUrls(item, urls);
  }

  getAudioUrls(item: InspectionFormItem): string[] {
    const id = item.formItemId;
    if (!id) return [];
    const r = this.responseMap[id] ?? {};
    if (r.audioUrls && r.audioUrls.length) return r.audioUrls;
    const single = r.audioUrl?.trim();
    if (single && single !== 'undefined' && single !== 'null') return [single];
    return [];
  }

  setAudioUrls(item: InspectionFormItem, urls: string[]): void {
    const id = item.formItemId;
    if (!id) return;
    if (!this.responseMap[id]) this.responseMap[id] = {};
    const cleaned = urls.map((u) => String(u).trim()).filter((u) => u.length > 0);
    this.responseMap[id].audioUrls = cleaned;
    this.responseMap[id].audioUrl = cleaned[0];
    this.responseMap[id].mediaUrl = cleaned[0];
    this.refreshAudioPreviewBlobs();
  }

  removeAudioAt(item: InspectionFormItem, index: number): void {
    if (this.isReadOnly) return;
    const urls = [...this.getAudioUrls(item)];
    if (index < 0 || index >= urls.length) return;
    urls.splice(index, 1);
    this.setAudioUrls(item, urls);
  }

  private readonly videoFilenamePattern = /\.(mp4|webm|ogg|ogv|mov|avi|mkv|m4v)$/i;
  private readonly audioFilenamePattern = /\.(mp3|wav|ogg|oga|m4a|aac|flac|opus|webm)$/i;
  private readonly imageFilenamePattern = /\.(png|jpe?g|gif|bmp|webp|svg)$/i;

  isImageFile(file: File): boolean {
    return !!file?.type && file.type.startsWith('image/');
  }

  looksLikeImageUrl(url: string): boolean {
    const u = (url || '').trim();
    return this.imageFilenamePattern.test(u);
  }

  looksLikeVideoUrl(url: string): boolean {
    return this.videoFilenamePattern.test((url || '').trim());
  }

  looksLikeAudioUrl(url: string): boolean {
    return this.audioFilenamePattern.test((url || '').trim());
  }

  isVideoFile(file: File): boolean {
    if (!file) return false;
    if (file.type && file.type.startsWith('video/')) return true;
    return this.videoFilenamePattern.test(file.name || '');
  }

  isAudioFile(file: File): boolean {
    if (!file) return false;
    if (file.type && file.type.startsWith('audio/')) return true;
    return this.audioFilenamePattern.test(file.name || '');
  }

  /** Max bytes for this file; video before audio before image matches mixed-evidence classification. */
  private getMediaUploadMaxBytesForFile(file: File): number {
    if (this.isVideoFile(file)) return InspectionDetailComponent.MEDIA_UPLOAD_MAX_VIDEO_BYTES;
    if (this.isAudioFile(file)) return InspectionDetailComponent.MEDIA_UPLOAD_MAX_AUDIO_BYTES;
    if (this.isImageFile(file)) return InspectionDetailComponent.MEDIA_UPLOAD_MAX_IMAGE_BYTES;
    return InspectionDetailComponent.MEDIA_UPLOAD_MAX_IMAGE_BYTES;
  }

  /** Returns true when over limit (and shows a toast). */
  private notifyIfMediaFileTooLarge(file: File): boolean {
    const maxBytes = this.getMediaUploadMaxBytesForFile(file);
    if (file.size <= maxBytes) return false;
    const maxMb = Math.round(maxBytes / (1024 * 1024));
    this.notify.notify(
      'error',
      `"${file.name}" is larger than ${maxMb} MB. Each file must be ${maxMb} MB or smaller.`
    );
    return true;
  }

  onInspectionPhotosSelected(item: InspectionFormItem, event: Event): void {
    if (this.isReadOnly || !item.formItemId) return;
    const input = event.target as HTMLInputElement;
    const files = input.files;
    if (!files?.length) return;

    const allowed: File[] = [];
    for (let i = 0; i < files.length; i++) {
      const f = files[i];
      if (!this.isImageFile(f)) {
        this.notify.notify('error', `"${f.name}" is not an image. Only image files are allowed.`);
        continue;
      }
      if (this.notifyIfMediaFileTooLarge(f)) continue;
      allowed.push(f);
    }
    input.value = '';
    if (!allowed.length) return;

    const id = item.formItemId;
    this.mediaUploading[id] = true;
    this.auth.openSpinner();
    this.uploadInspectionMediaFiles(allowed)
      .then((ok) => {
        if (ok.length < allowed.length) {
          this.notify.notify('error', 'Some photos failed to upload.');
        }
        ok.forEach((r) => this.registerUploadedMediaFileId(r.url, r.fileId));
        const merged = [...this.getPhotoUrls(item), ...ok.map((r) => r.url)];
        this.setPhotoUrls(item, merged);
      })
      .catch(() => {
        this.notify.notify('error', 'Photo upload failed.');
      })
      .finally(() => {
        this.auth.closeSpinner();
        this.mediaUploading[id] = false;
      });
  }

  onInspectionVideosSelected(item: InspectionFormItem, event: Event): void {
    if (this.isReadOnly || !item.formItemId) return;
    const input = event.target as HTMLInputElement;
    const files = input.files;
    if (!files?.length) return;

    const allowed: File[] = [];
    for (let i = 0; i < files.length; i++) {
      const f = files[i];
      if (!this.isVideoFile(f)) {
        this.notify.notify('error', `"${f.name}" is not a video. Only video files are allowed.`);
        continue;
      }
      if (this.notifyIfMediaFileTooLarge(f)) continue;
      allowed.push(f);
    }
    input.value = '';
    if (!allowed.length) return;

    const id = item.formItemId;
    this.mediaUploading[id] = true;
    this.auth.openSpinner();
    this.uploadInspectionVideoFiles(allowed)
      .then((ok) => {
        if (ok.length < allowed.length) {
          this.notify.notify('error', 'Some videos failed to upload.');
        }
        ok.forEach((r) => {
          this.registerUploadedMediaFileId(r.url, r.fileId);
          this.storeVideoThumbnail(r.url, r.thumbnail);
        });
        const merged = [...this.getVideoUrls(item), ...ok.map((r) => r.url)];
        this.setVideoUrls(item, merged);
      })
      .catch(() => {
        this.notify.notify('error', 'Video upload failed.');
      })
      .finally(() => {
        this.auth.closeSpinner();
        this.mediaUploading[id] = false;
      });
  }

  onInspectionAudiosSelected(item: InspectionFormItem, event: Event): void {
    if (this.isReadOnly || !item.formItemId) return;
    const input = event.target as HTMLInputElement;
    const files = input.files;
    if (!files?.length) return;

    const allowed: File[] = [];
    for (let i = 0; i < files.length; i++) {
      const f = files[i];
      if (!this.isAudioFile(f)) {
        this.notify.notify('error', `"${f.name}" is not an audio file. Only audio files are allowed.`);
        continue;
      }
      if (this.notifyIfMediaFileTooLarge(f)) continue;
      allowed.push(f);
    }
    input.value = '';
    if (!allowed.length) return;

    const id = item.formItemId;
    this.mediaUploading[id] = true;
    this.auth.openSpinner();
    this.uploadInspectionMediaFiles(allowed)
      .then((ok) => {
        if (ok.length < allowed.length) {
          this.notify.notify('error', 'Some audio files failed to upload.');
        }
        ok.forEach((r) => this.registerUploadedMediaFileId(r.url, r.fileId));
        const merged = [...this.getAudioUrls(item), ...ok.map((r) => r.url)];
        this.setAudioUrls(item, merged);
      })
      .catch(() => {
        this.notify.notify('error', 'Audio upload failed.');
      })
      .finally(() => {
        this.auth.closeSpinner();
        this.mediaUploading[id] = false;
      });
  }

  private mapUploadResponseItem(payload: any): InspectionFileUploadResult | null {
    const fileIdRaw = payload?.fileId ?? payload?.fileid;
    const fileId = fileIdRaw != null && String(fileIdRaw).trim() !== ''
      ? String(fileIdRaw).trim()
      : undefined;
    const directUrl = payload?.url ?? payload?.fileUrl;
    if (directUrl != null && String(directUrl).trim() !== '') {
      return { url: this.auth.resolveFileDownloadUrl(String(directUrl).trim()), fileId };
    }
    if (fileId) {
      return { url: this.auth.resolveFileDownloadUrl(fileId), fileId };
    }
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
    return Array.isArray(res?.data) && res.data.length > 0;
  }

  /**
   * Upload one or more files in a single POST /files/multi/upload request.
   * FormData key must be "file" per file; response data order matches input order.
   */
  private uploadInspectionMediaFiles(files: File[]): Promise<InspectionFileUploadResult[]> {
    if (!files.length) return Promise.resolve([]);

    const formData = new FormData();
    files.forEach((f) => formData.append('file', f));

    return this.auth.UPLOAD('files/multi/upload', formData)
      .then((res: any) => {
        if (!this.isUploadApiSuccess(res)) {
          this.notify.notify('error', res?.message || 'Upload failed.');
          return [];
        }
        const uploaded = Array.isArray(res?.data) ? res.data : [];
        if (!uploaded.length) {
          this.notify.notify('error', 'Upload failed — server returned no file records.');
          return [];
        }
        return uploaded
          .map((u: any) => this.mapUploadResponseItem(u))
          .filter((r: InspectionFileUploadResult | null): r is InspectionFileUploadResult => !!r?.url);
      })
      .catch((err) => {
        const status = err?.status ?? err?.error?.status;
        if (status === 413 && files.length === 1) {
          const maxMb = Math.round(this.getMediaUploadMaxBytesForFile(files[0]) / (1024 * 1024));
          this.notify.notify('error', `Upload failed: file is too large for server limit (${maxMb} MB).`);
        }
        throw err;
      });
  }

  private uploadInspectionMediaFile(file: File): Promise<InspectionFileUploadResult | null> {
    return this.uploadInspectionMediaFiles([file]).then((rows) => rows[0] ?? null);
  }

  getMediaError(item: InspectionFormItem): string | null {
    if (!this.showMediaErrors || !item.required) return null;
    if (item.itemType === 'PHOTO') {
      return this.getPhotoUrls(item).length === 0 ? 'At least one photo is required.' : null;
    }
    if (item.itemType === 'VIDEO') {
      return this.getVideoUrls(item).length === 0 ? 'At least one video is required.' : null;
    }
    if (item.itemType === 'AUDIO') {
      return this.getAudioUrls(item).length === 0 ? 'At least one audio recording is required.' : null;
    }
    return null;
  }

  private validateRequiredMedia(showToast: boolean): boolean {
    for (const it of this.items) {
      if (!it.required || !it.formItemId) continue;
      if (it.itemType === 'PHOTO') {
        if (this.getPhotoUrls(it).length > 0) continue;
        if (showToast) {
          this.notify.notify('error', 'Please check all fields and fix validation errors.');
        }
        return false;
      }
      if (it.itemType === 'VIDEO') {
        if (this.getVideoUrls(it).length > 0) continue;
        if (showToast) {
          this.notify.notify('error', 'Please check all fields and fix validation errors.');
        }
        return false;
      }
      if (it.itemType === 'AUDIO') {
        if (this.getAudioUrls(it).length > 0) continue;
        if (showToast) {
          this.notify.notify('error', 'Please check all fields and fix validation errors.');
        }
        return false;
      }
    }
    return true;
  }

  private isMissingRequiredResponse(item: InspectionFormItem): boolean {
    if (!item.required) return false;
    const response = this.getResponse(item);
    const hasValue = response.value != null && String(response.value).trim() !== '';
    const hasPassFail = response.passFail !== undefined;
    const hasMedia =
      this.getPhotoUrls(item).length > 0 ||
      this.getVideoUrls(item).length > 0 ||
      this.getAudioUrls(item).length > 0 ||
      this.getChecklistEvidenceUrls(item).length > 0 ||
      !!this.extractFileIdFromMediaRef(response.mediaUrl ?? response.photoUrl ?? response.videoUrl ?? response.audioUrl);
    return !hasValue && !hasPassFail && !hasMedia;
  }

  getRequiredFieldError(item: InspectionFormItem): string | null {
    if (!this.showRequiredErrors || !item.required) return null;
    if (item.itemType === 'PHOTO' || item.itemType === 'VIDEO' || item.itemType === 'AUDIO') return null;
    return this.isMissingRequiredResponse(item) ? 'This field is required.' : null;
  }

  private validateRequiredFields(showToast: boolean): boolean {
    for (const item of this.items) {
      if (!this.isMissingRequiredResponse(item)) continue;
      if (showToast) {
        this.notify.notify('error', 'Please check all fields and fix validation errors.');
      }
      return false;
    }
    return true;
  }

  setValue(item: InspectionFormItem, value: string | number | undefined): void {
    const id = item.formItemId;
    if (!id) return;
    if (!this.responseMap[id]) this.responseMap[id] = {};
    this.responseMap[id].value = value;
  }

  setPassFail(item: InspectionFormItem, passFail: boolean | undefined): void {
    const id = item.formItemId;
    if (!id) return;
    if (!this.responseMap[id]) this.responseMap[id] = {};
    this.responseMap[id].passFail = passFail;
  }

  setReason(item: InspectionFormItem, reason: string | undefined): void {
    const id = item.formItemId;
    if (!id) return;
    if (!this.responseMap[id]) this.responseMap[id] = {};
    this.responseMap[id].reason = reason;
  }

  private newSuggestionPartRowId(): string {
    this.suggestionPartRowSeq += 1;
    return `spr_${this.suggestionPartRowSeq}`;
  }

  private createEmptySuggestionPartRow(): SuggestionPartRow {
    return { rowId: this.newSuggestionPartRowId(), spareId: '', qty: 1 };
  }

  private normalizeSuggestionQty(raw: string | number | null | undefined): number {
    const n = typeof raw === 'number' ? raw : Number(String(raw ?? '').trim());
    return Number.isFinite(n) && n >= 0 ? Math.min(999999, Math.floor(n)) : 0;
  }

  private getSuggestionRowAvailableQty(spareId: string): number | null {
    const available = this.getSuggestionPartAvailableQtyById(spareId);
    if (available == null) return null;
    return available >= 0 ? available : null;
  }

  private clampSuggestionRowQtyForSpare(
    qty: number,
    spareId: string
  ): number {
    const normalizedQty = qty != null && qty >= 0 ? Math.min(999999, Math.floor(qty)) : 0;
    return normalizedQty;
  }

  addSuggestionPartRow(): void {
    if (this.isReadOnly && !this.canCompleteInspection()) return;
    this.suggestionPartRows = [...this.suggestionPartRows, this.createEmptySuggestionPartRow()];
  }

  removeSuggestionPartRow(rowId: string): void {
    if (this.isReadOnly && !this.canCompleteInspection()) return;
    if (this.suggestionPartRows.length <= 1) {
      this.suggestionPartRows = [this.createEmptySuggestionPartRow()];
      return;
    }
    this.suggestionPartRows = this.suggestionPartRows.filter((r) => r.rowId !== rowId);
  }

  setSuggestionRowSpare(rowId: string, spareId: string | undefined): void {
    if (this.isReadOnly && !this.canCompleteInspection()) return;
    const v = spareId != null ? String(spareId).trim() : '';
    const cleaned = v === 'undefined' || v === 'null' ? '' : v;
    this.suggestionPartRows = this.suggestionPartRows.map((r) =>
      r.rowId === rowId
        ? { ...r, spareId: cleaned, qty: this.clampSuggestionRowQtyForSpare(r.qty, cleaned) }
        : r
    );
  }

  setSuggestionRowQty(rowId: string, raw: string | number | null | undefined): void {
    if (this.isReadOnly && !this.canCompleteInspection()) return;
    this.suggestionPartRows = this.suggestionPartRows.map((r) => {
      if (r.rowId !== rowId) return r;
      const normalizedQty = this.normalizeSuggestionQty(raw);
      return { ...r, qty: this.clampSuggestionRowQtyForSpare(normalizedQty, r.spareId) };
    });
  }

  trackBySuggestionPartRow(_index: number, row: SuggestionPartRow): string {
    return row.rowId;
  }

  getSuggestionPartLabelById(partId: string): string {
    const normalizedSelected = this.normalizeLookupKey(partId);
    const match = this.availableSpares.find(
      (s) => this.normalizeLookupKey(this.getSpareKey(s)) === normalizedSelected
    );
    return match ? this.getSpareLabel(match) : partId;
  }

  getSuggestionPartAvailableQtyById(partId: string): number | null {
    const normalizedSelected = this.normalizeLookupKey(partId);
    if (!normalizedSelected) return null;
    const match = this.availableSpares.find(
      (s) => this.normalizeLookupKey(this.getSpareKey(s)) === normalizedSelected
    );
    if (!match) return null;
    const rawQty = match?.partQuantity ?? match?.availableQty ?? match?.quantity;
    const parsed = Number(rawQty);
    return Number.isFinite(parsed) && parsed >= 0 ? Math.floor(parsed) : null;
  }

  getSuggestionPartQtyInputMax(partId: string): number | null {
    const available = this.getSuggestionPartAvailableQtyById(partId);
    if (available == null) return null;
    return Math.max(0, available);
  }

  getSuggestionPartQtyInputMin(partId: string): number {
    const available = this.getSuggestionPartAvailableQtyById(partId);
    if (available == null) return 1;
    return 0;
  }

  hasSuggestionPartQtyValidationError(): boolean {
    return this.suggestionPartRows.some((row) => this.isSuggestionPartQtyInvalid(row));
  }

  isSuggestionPartQtyInvalid(row: SuggestionPartRow): boolean {
    const spareId = String(row?.spareId ?? '').trim();
    if (!spareId || spareId === 'undefined' || spareId === 'null') return false;
    const available = this.getSuggestionRowAvailableQty(spareId);
    if (available == null) return false;
    const normalizedQty = row.qty != null && row.qty >= 0 ? Math.min(999999, Math.floor(row.qty)) : 0;
    return normalizedQty > available;
  }

  getSuggestionPartQtyError(row: SuggestionPartRow): string | null {
    if (!this.isSuggestionPartQtyInvalid(row)) return null;
    const spareId = String(row?.spareId ?? '').trim();
    const available = this.getSuggestionRowAvailableQty(spareId);
    if (available == null) return null;
    return `Qty cannot exceed available parts (${available}).`;
  }

  getServiceTypeLabelById(serviceTypeId: string): string {
    const normalizedSelected = this.normalizeLookupKey(serviceTypeId);
    const match = this.serviceTypes.find(
      (s) => this.normalizeLookupKey(this.getServiceTypeKey(s)) === normalizedSelected
    );
    return match ? this.getServiceTypeLabel(match) : serviceTypeId;
  }

  setCommonServiceType(serviceTypeIds: string[]): void {
    this.commonServiceTypeIds = this.resolveServiceTypeIds(serviceTypeIds);
  }

  onCommonServiceTypeChange(event: Event): void {
    if (this.isReadOnly && !this.canCompleteInspection()) return;
    const select = event.target as HTMLSelectElement;
    const selectedIds = Array.from(select.selectedOptions || [])
      .map((opt) => String(opt.value ?? '').trim())
      .filter((value) => value.length > 0);
    this.setCommonServiceType(selectedIds);
  }

  toggleServiceTypeDropdown(): void {
    if (this.isReadOnly && !this.canCompleteInspection()) return;
    this.serviceTypeDropdownOpen = !this.serviceTypeDropdownOpen;
  }

  closeServiceTypeDropdown(): void {
    this.serviceTypeDropdownOpen = false;
  }

  onCommonServiceTypeOptionChange(serviceTypeId: string, checked: boolean): void {
    const normalized = String(serviceTypeId ?? '').trim();
    if (!normalized) return;
    const selected = [...this.commonServiceTypeIds];
    const selectedIndex = selected.findIndex((id) => this.normalizeLookupKey(id) === this.normalizeLookupKey(normalized));
    if (checked && selectedIndex < 0) {
      selected.push(normalized);
    } else if (!checked && selectedIndex >= 0) {
      selected.splice(selectedIndex, 1);
    }
    this.setCommonServiceType(selected);
  }

  getCommonServiceTypeDisplayText(): string {
    if (!this.commonServiceTypeIds.length) return 'Select suggestion service type';
    return this.getSelectedCommonServiceTypeLabel();
  }

  removeCommonServiceType(serviceTypeId: string, event?: Event): void {
    event?.stopPropagation();
    if (this.isReadOnly && !this.canCompleteInspection()) return;
    const normalized = this.normalizeLookupKey(serviceTypeId);
    if (!normalized) return;
    const next = this.commonServiceTypeIds.filter((id) => this.normalizeLookupKey(id) !== normalized);
    this.setCommonServiceType(next);
  }

  isCommonServiceTypeIdSelected(serviceTypeId: string): boolean {
    const candidate = this.normalizeLookupKey(serviceTypeId);
    if (!candidate) return false;
    return this.commonServiceTypeIds.some((id) => this.normalizeLookupKey(id) === candidate);
  }

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: Event): void {
    const target = event.target as HTMLElement | null;
    if (!target?.closest('.inspection-detail-service-type-multiselect')) {
      this.closeServiceTypeDropdown();
    }
  }

  /** Ordered part id + qty for rows with a selected part (payload order). */
  private getSuggestionPartsPairsFromRows(): { spareId: string; qty: number }[] {
    return this.suggestionPartRows
      .map((r) => {
        const spareId = String(r.spareId ?? '').trim();
        if (!spareId || spareId === 'undefined' || spareId === 'null') return null;
        const available = this.getSuggestionRowAvailableQty(spareId);
        const normalizedQty = r.qty != null && r.qty >= 0 ? Math.min(999999, Math.floor(r.qty)) : 0;
        const qty = available == null ? Math.max(1, normalizedQty) : Math.min(normalizedQty, Math.max(0, available));
        return { spareId, qty };
      })
      .filter((p): p is { spareId: string; qty: number } => !!p);
  }

  private validateSuggestionPartQtyLimits(showToast: boolean): boolean {
    for (const row of this.suggestionPartRows) {
      const spareId = String(row.spareId ?? '').trim();
      if (!spareId || spareId === 'undefined' || spareId === 'null') continue;
      const available = this.getSuggestionRowAvailableQty(spareId);
      if (available == null) continue;
      const normalizedQty = row.qty != null && row.qty >= 0 ? Math.min(999999, Math.floor(row.qty)) : 0;
      if (normalizedQty <= available) continue;
      if (showToast) {
        this.notify.notify('error', 'Please check all fields and fix validation errors.');
      }
      return false;
    }
    return true;
  }

  isCommonServiceTypeSelected(serviceType: any): boolean {
    const selected = this.commonServiceTypeIds;
    if (!selected.length) return false;
    const candidate = this.normalizeLookupKey(this.getServiceTypeKey(serviceType));
    return selected.some((id) => this.normalizeLookupKey(id) === candidate);
  }

  displayReasonInputValue(item: InspectionFormItem): string {
    const reason = this.getResponse(item).reason;
    if (reason == null) return '';
    const s = String(reason);
    if (s === 'undefined' || s === 'null') return '';
    return s;
  }

  reasonLength(item: InspectionFormItem): number {
    return this.displayReasonInputValue(item).trim().length;
  }

  shouldShowReasonInput(item: InspectionFormItem): boolean {
    const r = this.getResponse(item);
    if (item.itemType === 'PASS_FAIL') return r.passFail === false;
    if (item.itemType === 'YES_NO') {
      const selected = typeof r.value === 'string' ? r.value.trim().toUpperCase() : '';
      return selected === 'NO';
    }
    return false;
  }

  private getBinarySelection(item: InspectionFormItem): 'YES' | 'NO' | 'PASS' | 'FAIL' | '' {
    const r = this.getResponse(item);
    if (item.itemType === 'PASS_FAIL') {
      if (r.passFail === true) return 'PASS';
      if (r.passFail === false) return 'FAIL';
      return '';
    }
    if (item.itemType === 'YES_NO') {
      const selected = typeof r.value === 'string' ? r.value.trim().toUpperCase() : '';
      if (selected === 'YES' || selected === 'NO') return selected;
    }
    return '';
  }

  shouldShowChecklistFilePicker(item: InspectionFormItem): boolean {
    const selected = this.getBinarySelection(item);
    return selected === 'NO' || selected === 'FAIL';
  }

  getSpareLabel(spare: any): string {
    return spare?.partName ?? spare?.spareName ?? spare?.name ?? spare?.partNumber ?? 'Spare';
  }

  private getSpareKey(spare: any): string {
    const key = spare?.partId ?? spare?.spareId ?? spare?.availableSpare ?? spare?.id ?? spare?.partNumber ?? spare?.partName;
    return key != null ? String(key).trim() : '';
  }

  private normalizeLookupKey(value: unknown): string {
    const raw = value != null ? String(value).trim() : '';
    if (!raw || raw === 'undefined' || raw === 'null') return '';
    return raw.toUpperCase();
  }

  getSpareOptionValue(spare: any): string {
    return this.getSpareKey(spare);
  }

  getServiceTypeLabel(serviceType: any): string {
    return serviceType?.serviceName ?? serviceType?.serviceType ?? serviceType?.serviceTypeName ?? serviceType?.description ?? serviceType?.name ?? serviceType?.serviceId ?? 'Service type';
  }

  private getServiceTypeKey(serviceType: any): string {
    const key = serviceType?.serviceTypeId ?? serviceType?.serviceId ?? serviceType?.id ?? serviceType?.serviceType;
    return key != null ? String(key).trim() : '';
  }

  getServiceTypeOptionValue(serviceType: any): string {
    return this.getServiceTypeKey(serviceType);
  }

  getServiceTypeOptionsForSuggestion(): any[] {
    const inspectionAny: any = this.inspection ?? {};
    const inspectionServiceTypes = Array.isArray(inspectionAny.serviceTypes) ? inspectionAny.serviceTypes : [];
    return this.dedupeByKey(
      [...this.serviceTypes, ...inspectionServiceTypes],
      (row) => this.getServiceTypeKey(row)
    );
  }

  getSpareOptionsForSuggestion(): any[] {
    const inspectionAny: any = this.inspection ?? {};
    const inspectionSpares = Array.isArray(inspectionAny.spares) ? inspectionAny.spares : [];
    return this.dedupeByKey(
      [...this.availableSpares, ...inspectionSpares],
      (row) => this.getSpareKey(row)
    );
  }

  /**
   * Spare options for suggestion rows: a part chosen in another row is hidden here.
   * This row's current value stays visible; clearing/changing a row or removing it frees the part elsewhere.
   */
  shouldShowSpareInSuggestionRow(rowId: string, spare: any): boolean {
    const spareKey = this.getSpareOptionValue(spare);
    if (!spareKey || spareKey === 'undefined' || spareKey === 'null') return false;
    const normalized = this.normalizeLookupKey(spareKey);
    if (!normalized) return false;
    const row = this.suggestionPartRows.find((r) => r.rowId === rowId);
    const selectedHere = this.normalizeLookupKey(row?.spareId ?? '');
    if (selectedHere === normalized) return true;
    return !this.suggestionPartRows.some(
      (r) =>
        r.rowId !== rowId &&
        this.normalizeLookupKey(String(r.spareId ?? '').trim()) === normalized
    );
  }

  private resolveServiceTypeId(value: unknown): string | undefined {
    const raw =
      value != null && typeof value === 'object' && !Array.isArray(value)
        ? String(
            (value as any).serviceTypeId ??
            (value as any).serviceId ??
            (value as any).id ??
            (value as any).serviceType ??
            ''
          ).trim()
        : value != null
          ? String(value).trim()
          : '';
    if (!raw || raw === 'undefined' || raw === 'null') return undefined;
    const normalizedRaw = this.normalizeLookupKey(raw);
    const byId = this.serviceTypes.find((s) => this.normalizeLookupKey(this.getServiceTypeKey(s)) === normalizedRaw);
    if (byId) return this.getServiceTypeKey(byId);
    const byLegacyTypeKey = this.serviceTypes.find(
      (s) => this.normalizeLookupKey(String(s?.serviceType ?? '').trim()) === normalizedRaw
    );
    if (byLegacyTypeKey) return this.getServiceTypeKey(byLegacyTypeKey);
    const byLabel = this.serviceTypes.find(
      (s) => this.normalizeLookupKey(this.getServiceTypeLabel(s)) === normalizedRaw
    );
    if (byLabel) return this.getServiceTypeKey(byLabel);
    return raw;
  }

  private resolveServiceTypeIds(value: unknown): string[] {
    if (value == null) return [];
    let values: unknown[] = [];
    if (Array.isArray(value)) {
      values = value;
    } else if (typeof value === 'string') {
      const raw = value.trim();
      if (!raw || raw === 'undefined' || raw === 'null') return [];
      if (raw.startsWith('[')) {
        try {
          const parsed = JSON.parse(raw);
          values = Array.isArray(parsed) ? parsed : [raw];
        } catch {
          values = raw.split(',').map((part) => part.trim()).filter((part) => !!part);
        }
      } else {
        values = raw.split(',').map((part) => part.trim()).filter((part) => !!part);
      }
    } else {
      values = [value];
    }
    const out: string[] = [];
    const seen = new Set<string>();
    values.forEach((entry) => {
      const resolved = this.resolveServiceTypeId(entry);
      if (!resolved) return;
      const key = this.normalizeLookupKey(resolved);
      if (!key || seen.has(key)) return;
      seen.add(key);
      out.push(resolved);
    });
    return out;
  }

  private dedupeByKey<T>(rows: T[], getKey: (row: T) => string): T[] {
    const seen = new Set<string>();
    const out: T[] = [];
    rows.forEach((row) => {
      const key = getKey(row);
      if (!key) return;
      if (seen.has(key)) return;
      seen.add(key);
      out.push(row);
    });
    return out;
  }

  private ensureCommonSelectionOptions(): void {
    const spareIds = this.getSuggestionPartsPairsFromRows().map((p) => p.spareId);
    spareIds.forEach((spareId) => {
      const normalizedSpareId = this.normalizeLookupKey(spareId);
      if (!this.availableSpares.some((s) => this.normalizeLookupKey(this.getSpareKey(s)) === normalizedSpareId)) {
        this.availableSpares = [
          ...this.availableSpares,
          {
            spareId,
            partName: this.commonSpareName || spareId
          }
        ];
      }
    });
    this.commonServiceTypeIds.forEach((serviceTypeId) => {
      const normalizedServiceTypeId = this.normalizeLookupKey(serviceTypeId);
      if (
        serviceTypeId &&
        !this.serviceTypes.some((s) => this.normalizeLookupKey(this.getServiceTypeKey(s)) === normalizedServiceTypeId)
      ) {
        this.serviceTypes = [
          ...this.serviceTypes,
          {
            serviceTypeId,
            serviceName: this.commonServiceTypeName || serviceTypeId
          }
        ];
      }
    });
  }

  /** Rows with a selected part for read-only suggestion parts table. */
  getReadOnlySuggestionPartRows(): SuggestionPartRow[] {
    return this.suggestionPartRows.filter((row) => {
      const spareId = String(row.spareId ?? '').trim();
      return spareId && spareId !== 'undefined' && spareId !== 'null';
    });
  }

  getSelectedCommonSpareLabel(): string {
    const pairs = this.getSuggestionPartsPairsFromRows();
    if (!pairs.length) return this.commonSpareName || '—';
    const labels = pairs.map(({ spareId, qty }) => {
      const label = this.getSuggestionPartLabelById(spareId);
      const q = qty != null && qty >= 1 ? Math.floor(qty) : 1;
      return q > 1 ? `${label} ${q} qty` : label;
    });
    return labels.join(', ');
  }

  getSelectedCommonServiceTypeLabel(): string {
    const selected = this.commonServiceTypeIds;
    if (!selected.length) return this.commonServiceTypeName || '—';
    const labels = selected.map((selectedId) => {
      const normalizedSelected = this.normalizeLookupKey(selectedId);
      const match = this.serviceTypes.find(
        (s) => this.normalizeLookupKey(this.getServiceTypeKey(s)) === normalizedSelected
      );
      return match ? this.getServiceTypeLabel(match) : (this.commonServiceTypeName || selectedId);
    });
    return labels.join(', ');
  }

  getChecklistEvidenceUrls(item: InspectionFormItem): string[] {
    const id = item.formItemId;
    if (!id) return [];
    const r = this.responseMap[id] ?? {};
    if (r.evidenceUrls && r.evidenceUrls.length) return r.evidenceUrls;
    const single = r.mediaUrl?.trim();
    if (single && single !== 'undefined' && single !== 'null') return [single];
    return [];
  }

  getChecklistEvidenceType(url: string): 'PHOTO' | 'VIDEO' | 'AUDIO' {
    const key = (url || '').trim();
    if (!key) return 'PHOTO';
    const mapped = this.checklistEvidenceTypeByUrl[key];
    if (mapped) return mapped;
    if (this.looksLikeVideoUrl(key)) return 'VIDEO';
    if (this.looksLikeAudioUrl(key)) return 'AUDIO';
    if (this.looksLikeImageUrl(key)) return 'PHOTO';
    return 'PHOTO';
  }

  setChecklistEvidenceUrls(item: InspectionFormItem, urls: string[]): void {
    const id = item.formItemId;
    if (!id) return;
    if (!this.responseMap[id]) this.responseMap[id] = {};
    const cleaned = urls.map((u) => String(u).trim()).filter((u) => u.length > 0);
    this.responseMap[id].evidenceUrls = cleaned;
    this.responseMap[id].mediaUrl = cleaned[0];
    const active = new Set(cleaned);
    Object.keys(this.checklistEvidenceTypeByUrl).forEach((url) => {
      if (!active.has(url)) delete this.checklistEvidenceTypeByUrl[url];
    });
    this.refreshPhotoPreviewBlobs();
    this.refreshVideoPreviewBlobs();
    this.refreshAudioPreviewBlobs();
  }

  onChecklistEvidenceSelected(item: InspectionFormItem, event: Event): void {
    if (this.isReadOnly || !item.formItemId) return;
    const input = event.target as HTMLInputElement;
    const files = input.files;
    if (!files?.length) return;
    const allowed: File[] = [];
    for (let i = 0; i < files.length; i++) {
      const f = files[i];
      const isAllowedType = this.isImageFile(f) || this.isVideoFile(f) || this.isAudioFile(f);
      if (!isAllowedType) {
        this.notify.notify('error', `"${f.name}" is not a supported file. Use image, video, or audio.`);
        continue;
      }
      if (this.notifyIfMediaFileTooLarge(f)) continue;
      allowed.push(f);
    }
    input.value = '';
    if (!allowed.length) return;
    const id = item.formItemId;
    this.mediaUploading[id] = true;
    this.auth.openSpinner();
    this.uploadInspectionMediaFiles(allowed)
      .then(async (results) => {
        const ok: string[] = [];
        for (let i = 0; i < results.length; i++) {
          const result = results[i];
          const file = allowed[i];
          if (!result?.url || !file) continue;
          this.registerUploadedMediaFileId(result.url, result.fileId);
          if (this.isVideoFile(file)) {
            const thumbnail = await this.createVideoThumbnailFromFile(file);
            this.storeVideoThumbnail(result.url, thumbnail);
          }
          ok.push(result.url);
          const mediaType: 'PHOTO' | 'VIDEO' | 'AUDIO' =
            this.isVideoFile(file) ? 'VIDEO' : this.isAudioFile(file) ? 'AUDIO' : 'PHOTO';
          this.checklistEvidenceTypeByUrl[result.url] = mediaType;
        }
        if (ok.length < allowed.length) this.notify.notify('error', 'Some files failed to upload.');
        const merged = [...this.getChecklistEvidenceUrls(item), ...ok];
        this.setChecklistEvidenceUrls(item, merged);
      })
      .catch(() => this.notify.notify('error', 'Evidence upload failed.'))
      .finally(() => {
        this.auth.closeSpinner();
        this.mediaUploading[id] = false;
      });
  }

  removeChecklistEvidenceAt(item: InspectionFormItem, index: number): void {
    if (this.isReadOnly) return;
    const urls = [...this.getChecklistEvidenceUrls(item)];
    if (index < 0 || index >= urls.length) return;
    urls.splice(index, 1);
    this.setChecklistEvidenceUrls(item, urls);
  }

  getReasonLabel(item: InspectionFormItem): string {
    if (item.itemType === 'PASS_FAIL') return 'Reason for failure';
    if (item.itemType === 'YES_NO') return 'Reason for rejection';
    return 'Reason';
  }

  getReasonError(item: InspectionFormItem): string | null {
    if (!this.showReasonErrors || !this.shouldShowReasonInput(item)) return null;
    return this.validateReason(this.getResponse(item).reason);
  }

  private validateReason(reason: string | undefined): string | null {
    if (reason == null) return 'Reason is required.';
    const trimmed = reason.trim();
    if (trimmed.length === 0) return 'Reason is required.';
    return null;
  }

  private validateRequiredReasons(showToast: boolean): boolean {
    for (const item of this.items) {
      if (!this.shouldShowReasonInput(item)) continue;
      const error = this.validateReason(this.getResponse(item).reason);
      if (!error) continue;
      if (showToast) this.notify.notify('error', 'Please check all fields and fix validation errors.');
      return false;
    }
    return true;
  }

  /** Mutually exclusive Yes/No checkboxes */
  onYesNoCheckbox(item: InspectionFormItem, choice: 'YES' | 'NO', checked: boolean): void {
    if (checked) {
      this.setValue(item, choice);
      if (choice === 'YES') this.setReason(item, undefined);
    } else if (this.getResponse(item).value === choice) {
      this.setValue(item, undefined);
      this.setReason(item, undefined);
    }
  }

  /** Mutually exclusive Pass/Fail checkboxes */
  onPassFailCheckbox(item: InspectionFormItem, pass: boolean, checked: boolean): void {
    if (checked) {
      this.setPassFail(item, pass);
      if (pass) this.setReason(item, undefined);
    } else if (this.getResponse(item).passFail === pass) {
      this.setPassFail(item, undefined);
      this.setReason(item, undefined);
    }
  }

  setPhotoUrl(item: InspectionFormItem, photoUrl: string | undefined): void {
    const id = item.formItemId;
    if (!id) return;
    if (!this.responseMap[id]) this.responseMap[id] = {};
    const s = photoUrl?.trim();
    this.responseMap[id].photoUrls = s ? [s] : [];
    this.responseMap[id].photoUrl = s || undefined;
  }

  saveResponses(): void {
    const inspectionId = this.inspectionId;
    if (!inspectionId || this.isReadOnly) return;
    this.showRequiredErrors = false;
    this.showReasonErrors = false;
    this.showMediaErrors = false;
    if (!this.validateSuggestionPartQtyLimits(true)) return;
    this.saving = true;
    const common = {
      ...this.buildSuggestionPartsPayload(),
      serviceTypeId: this.commonServiceTypeIds
    };
    const responses: any[] = this.items
      .filter((it) => it.formItemId)
      .map((it) => {
        const r = this.responseMap[it.formItemId!] ?? {};
        const photoUrls = it.itemType === 'PHOTO' ? this.getPhotoUrls(it) : [];
        const videoUrls = it.itemType === 'VIDEO' ? this.getVideoUrls(it) : [];
        const audioUrls = it.itemType === 'AUDIO' ? this.getAudioUrls(it) : [];
        const photoFileIds = photoUrls
          .map((u) => this.resolveMediaFileId(u))
          .filter((u): u is string => !!u);
        const videoFileIds = videoUrls
          .map((u) => this.resolveMediaFileId(u))
          .filter((u): u is string => !!u);
        const audioFileIds = audioUrls
          .map((u) => this.resolveMediaFileId(u))
          .filter((u): u is string => !!u);
        const evidenceFileIds = this.getChecklistEvidenceUrls(it)
          .map((u) => this.resolveMediaFileId(u))
          .filter((u): u is string => !!u);
        const fallbackFileId = this.resolveMediaFileId(r.mediaUrl ?? r.photoUrl ?? r.videoUrl ?? r.audioUrl);
        const mediaFileIds = [
          ...(it.itemType === 'PHOTO' ? photoFileIds : []),
          ...(it.itemType === 'VIDEO' ? videoFileIds : []),
          ...(it.itemType === 'AUDIO' ? audioFileIds : []),
          ...((it.itemType === 'YES_NO' || it.itemType === 'PASS_FAIL') ? evidenceFileIds : []),
          ...(fallbackFileId ? [fallbackFileId] : [])
        ].filter((id, idx, arr) => arr.indexOf(id) === idx);
        const itemFormId = this.resolveResponseFormId(it);
        const payloadRow: any = {
          inspectionId,
          formItemId: it.formItemId!,
          passFail: r.passFail,
          reason: r.reason?.trim()
        };
        if (itemFormId) payloadRow.formId = itemFormId;
        if (it.itemType === 'PHOTO' || it.itemType === 'VIDEO' || it.itemType === 'AUDIO') {
          if (mediaFileIds.length) payloadRow.fileId = mediaFileIds;
        } else {
          payloadRow.value = r.value;
          if (mediaFileIds.length) payloadRow.fileId = mediaFileIds;
        }
        return payloadRow;
      });
    this.inspectionService.saveResponses(inspectionId, responses, common).then(() => {
      this.notify.notify('success', 'Responses saved');
      this.load();
    }).catch((err) => {
      this.notify.notify('error', err?.message || 'Failed to save responses');
    }).finally(() => this.saving = false);
  }

  openCompleteConfirm(content: unknown): void {
    if (!this.inspectionId || this.isInspectionClosed() || !this.canCompleteInspection()) return;
    this.showRequiredErrors = true;
    this.showReasonErrors = true;
    this.showMediaErrors = true;
    if (!this.validateSuggestionPartQtyLimits(true)) return;
    if (!this.validateRequiredFields(true)) return;
    if (!this.validateRequiredReasons(true)) return;
    if (!this.validateRequiredMedia(true)) return;
    this.completing = false;
    this.modal.open(content, {
      ariaLabelledBy: 'inspection-complete-modal-title',
      size: 'sm',
      backdrop: 'static'
    });
  }

  openSubmitConfirm(content: unknown): void {
    if (!this.inspectionId || this.isReadOnly || !this.canSubmitInspection()) return;
    this.showRequiredErrors = true;
    this.showReasonErrors = true;
    this.showMediaErrors = true;
    if (!this.validateSuggestionPartQtyLimits(true)) return;
    if (!this.validateRequiredFields(true)) return;
    if (!this.validateRequiredReasons(true)) return;
    if (!this.validateRequiredMedia(true)) return;
    this.submitting = false;
    this.modal.open(content, {
      ariaLabelledBy: 'inspection-submit-modal-title',
      size: 'sm',
      backdrop: 'static'
    });
  }

  confirmSubmitInspection(): void {
    if (!this.inspectionId || this.isReadOnly || !this.canSubmitInspection()) return;
    this.showRequiredErrors = true;
    this.showReasonErrors = true;
    this.showMediaErrors = true;
    if (!this.validateRequiredFields(true)) return;
    if (!this.validateRequiredReasons(true)) return;
    if (!this.validateRequiredMedia(true)) return;
    if (!this.validateSuggestionPartQtyLimits(true)) return;
    this.submitting = true;
    const payload = this.buildCompletePayload();
    this.inspectionService.submitInspection(this.inspectionId, payload).then(() => {
      this.submitting = false;
      this.notify.notify('success', 'Inspection submitted');
      this.modal.dismissAll();
      this.back();
    }).catch((err) => {
      this.submitting = false;
      this.notify.notify('error', err?.message || 'Failed to submit');
      this.modal.dismissAll();
    });
  }

  confirmCompleteInspection(): void {
    if (!this.inspectionId || this.isInspectionClosed() || !this.canCompleteInspection()) return;
    this.showRequiredErrors = true;
    this.showReasonErrors = true;
    this.showMediaErrors = true;
    if (!this.validateRequiredFields(true)) return;
    if (!this.validateRequiredReasons(true)) return;
    if (!this.validateRequiredMedia(true)) return;
    if (!this.validateSuggestionPartQtyLimits(true)) return;
    this.completing = true;
    const payload = this.buildCompletePayload();
    this.inspectionService.completeInspection(this.inspectionId, payload).then((res: any) => {
      this.completing = false;
      if (res?.code === '1111' || (res?.code != null && res.code !== '0000')) {
        this.notify.notify('error', res?.message || 'Failed to complete inspection');
        return;
      }
      this.notify.notify('success', 'Inspection completed');
      this.modal.dismissAll();
      this.back();
    }).catch((err) => {
      this.completing = false;
      this.notify.notify('error', err?.message || 'Failed to complete');
      this.modal.dismissAll();
    });
  }

  private resolveReadOnlyForStatus(normalizedStatus: string): boolean {
    if (this.listBrowseView) {
      return true;
    }
    if (normalizedStatus === 'COMPLETED' || normalizedStatus === 'CANCELLED') {
      return true;
    }
    if (this.isTechnician) {
      return !this.isTechnicianWorkflowStatus(normalizedStatus);
    }
    if (this.isManagerOrAdminRole()) {
      return true;
    }
    return normalizedStatus === 'SUBMITTED';
  }

  canSubmitInspection(): boolean {
    if (this.listBrowseView || this.isReadOnly) return false;
    const status = this.normalizeStatus(this.inspection?.status);
    if (!this.isTechnicianWorkflowStatus(status)) return false;
    return this.isTechnician;
  }

  canCompleteInspection(): boolean {
    if (this.listBrowseView) return false;
    const status = this.normalizeStatus(this.inspection?.status);
    if (status !== 'SUBMITTED') return false;
    return this.isManagerOrAdminRole();
  }

  canEditCommonSuggestions(): boolean {
    if (this.listBrowseView) return false;
    if (!this.isReadOnly) return true;
    return this.canCompleteInspection();
  }

  canCancelInspection(): boolean {
    const status = this.normalizeStatus(this.inspection?.status);
    return status === 'DRAFT' || status === 'SCHEDULED' || status === 'IN_PROGRESS';
  }

  openCancelConfirm(content: unknown): void {
    if (!this.inspectionId || !this.canCancelInspection()) return;
    this.cancelling = false;
    this.modal.open(content, {
      ariaLabelledBy: 'inspection-cancel-modal-title',
      size: 'sm',
      backdrop: 'static'
    });
  }

  confirmCancelInspection(): void {
    if (!this.inspectionId || !this.canCancelInspection()) return;
    this.cancelling = true;
    this.inspectionService.cancelInspection(this.inspectionId).then(() => {
      this.cancelling = false;
      this.notify.notify('success', 'Inspection cancelled');
      this.modal.dismissAll();
      this.back();
    }).catch((err) => {
      this.cancelling = false;
      this.notify.notify('error', err?.message || 'Failed to cancel');
      this.modal.dismissAll();
    });
  }

  private normalizeStatus(status: string | undefined): string {
    const raw = (status ?? '').toUpperCase().replace(/\s+/g, '').replace(/-/g, '');
    if (raw === 'INPROGRESS') return 'IN_PROGRESS';
    if (raw === 'SUBMIT') return 'SUBMITTED';
    if (raw === 'SUBMITTED') return 'SUBMITTED';
    return raw;
  }

  /** Terminal states: no further workflow actions (distinct from submitted, which can still be completed). */
  private isInspectionClosed(): boolean {
    const s = this.normalizeStatus(this.inspection?.status);
    return s === 'COMPLETED' || s === 'CANCELLED';
  }

  private hasFilledResponse(item: InspectionFormItem, r: ResponseValue): boolean {
    if (item.itemType === 'PHOTO') {
      return this.getPhotoUrls(item).length > 0;
    }
    if (item.itemType === 'VIDEO') {
      return this.getVideoUrls(item).length > 0;
    }
    if (item.itemType === 'AUDIO') {
      return this.getAudioUrls(item).length > 0;
    }
    const value = r.value;
    const hasValue = value !== undefined && value !== null && String(value).trim() !== '';
    const hasPassFail = r.passFail !== undefined;
    const hasPhotoUrl = r.photoUrl !== undefined && r.photoUrl !== null && r.photoUrl.trim() !== '';
    const hasReason = r.reason !== undefined && r.reason !== null && r.reason.trim() !== '';
    return hasValue || hasPassFail || hasPhotoUrl || hasReason;
  }

  private buildSuggestionPartsPayload(): { spares?: InspectionSuggestionPartEntry[] } {
    const pairs = this.getSuggestionPartsPairsFromRows();
    if (!pairs.length) return {};
    return {
      spares: pairs.map((p) => ({ partId: p.spareId, quantity: p.qty }))
    };
  }

  private buildCompletePayload(): {
    inspectionId: string;
    formId?: string;
    spares?: InspectionSuggestionPartEntry[];
    serviceTypeId?: string[];
    responses: any[];
  } {
    const inspectionId = this.inspectionId!;
    const common = {
      ...this.buildSuggestionPartsPayload(),
      serviceTypeId: this.commonServiceTypeIds
    };
    const responses = this.items
      .filter((item) => item.formItemId)
      .map((item) => {
        const r = this.responseMap[item.formItemId!] ?? {};
        if (!this.hasFilledResponse(item, r)) return null;

        const itemFormId = this.resolveResponseFormId(item);
        const payloadRow: any = {
          inspectionId,
          formItemId: item.formItemId!,
          itemType: item.itemType
        };
        if (itemFormId) payloadRow.formId = itemFormId;

        if (item.itemType === 'PASS_FAIL') {
          if (r.passFail === true) payloadRow.optionSelected = 'PASS';
          else if (r.passFail === false) payloadRow.optionSelected = 'FAIL';
          payloadRow.passFail = r.passFail;
        } else if (item.itemType === 'YES_NO') {
          const selected = typeof r.value === 'string' ? r.value.trim().toUpperCase() : '';
          if (selected === 'YES' || selected === 'NO') {
            payloadRow.optionSelected = selected;
            payloadRow.value = selected;
          }
        } else if (item.itemType === 'PHOTO') {
          const urls = this.getPhotoUrls(item);
          const fileIds = urls
            .map((u) => this.resolveMediaFileId(u))
            .filter((u): u is string => !!u);
          if (fileIds.length) payloadRow.fileId = fileIds;
        } else if (item.itemType === 'VIDEO') {
          const urls = this.getVideoUrls(item);
          const fileIds = urls
            .map((u) => this.resolveMediaFileId(u))
            .filter((u): u is string => !!u);
          if (fileIds.length) payloadRow.fileId = fileIds;
        } else if (item.itemType === 'AUDIO') {
          const urls = this.getAudioUrls(item);
          const fileIds = urls
            .map((u) => this.resolveMediaFileId(u))
            .filter((u): u is string => !!u);
          if (fileIds.length) payloadRow.fileId = fileIds;
        } else if (r.value !== undefined && r.value !== null && String(r.value).trim() !== '') {
          payloadRow.value = r.value;
        }

        if (this.shouldShowReasonInput(item)) {
          const reasonError = this.validateReason(r.reason);
          if (!reasonError) payloadRow.reason = r.reason!.trim();
        }

        if (item.itemType === 'YES_NO' || item.itemType === 'PASS_FAIL') {
          const evidence = this.getChecklistEvidenceUrls(item);
          const evidenceFileIds = evidence
            .map((u) => this.resolveMediaFileId(u))
            .filter((u): u is string => !!u);
          if (evidenceFileIds.length) payloadRow.fileId = evidenceFileIds;
        }
        return payloadRow;
      })
      .filter((row): row is any => !!row);

    const payload: {
      inspectionId: string;
      formId?: string;
      spares?: InspectionSuggestionPartEntry[];
      serviceTypeId?: string[];
      responses: any[];
    } = { inspectionId, responses };
    if ((common.spares && common.spares.length > 0) || (common.serviceTypeId && common.serviceTypeId.length > 0)) {
      if (common.spares && common.spares.length > 0) {
        payload.spares = common.spares;
      }
      payload.serviceTypeId = common.serviceTypeId;
    }
    return payload;
  }

  createInspectionFromIncident(): void {
    const incidentId = this.displayIncidentId;
    if (!incidentId || this.creatingInspectionFromIncident) {
      return;
    }
    if (!this.incidentFormIds.length) {
      this.notify.notify('error', 'No inspection forms are linked to this incident.');
      return;
    }
    this.creatingInspectionFromIncident = true;
    this.inspectionService
      .createInspectionsFromIncident({
        incidentId,
        formIds: [...this.incidentFormIds]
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
        if (firstId && firstId !== this.inspectionId) {
          const lang = this.lang.getLanguage() || 'en';
          this.router.navigate([`/${lang}/home/inspection/${firstId}`]);
        } else if (firstId) {
          this.load();
        }
      })
      .catch((err) => {
        this.notify.notify('error', err?.message || 'Failed to create inspection.');
      })
      .finally(() => {
        this.creatingInspectionFromIncident = false;
      });
  }

  private loadLinkedIncidentFormIds(): Promise<void> {
    const incidentId = this.displayIncidentId;
    if (!incidentId) {
      this.incidentFormIds = [];
      return Promise.resolve();
    }
    return this.inspectionService
      .resolveIncidentFormIds(incidentId, this.inspection?.assetId)
      .then((ids) => {
        this.incidentFormIds = ids;
        this.logRoleDebug('loadLinkedIncidentFormIds');
        this.cdr.markForCheck();
      })
      .catch(() => {
        this.incidentFormIds = [];
      });
  }

  back(): void {
    if (this.previewOpen) {
      this.closeMediaPreview();
      return;
    }
    const lang = this.lang.getLanguage() || 'en';
    const incidentFromRoute =
      this.routeIncidentId ?? this.route.snapshot.queryParamMap.get('incidentId');
    if (incidentFromRoute) {
      this.router.navigate([`/${lang}/home/incident-details`], {
        queryParams: { incidentId: incidentFromRoute }
      });
      return;
    }
    if (this.isReturnToAssetDetailFlow()) {
      this.location.back();
      return;
    }
    this.router.navigate([`/${lang}/home/inspections`]);
  }

  trackByItemId(_index: number, item: InspectionFormItem): string {
    return item.formItemId ?? String(item.sequence);
  }

  trackByFormGroupId(_index: number, group: InspectionCheckListGroup): string {
    return group.formId ?? group.formName ?? String(_index);
  }

  /** Single form card title: e.g. "Help11 - Checklist". */
  getFormGroupTitle(group: InspectionCheckListGroup): string {
    const name = (group.formName || group.formId || '').trim();
    if (name && name !== 'undefined' && name !== 'null') {
      return `${this.capitalizeFirstLetter(name)} - Checklist`;
    }
    return 'Checklist';
  }

  private capitalizeFirstLetter(value: string): string {
    const trimmed = value.trim();
    if (!trimmed) return trimmed;
    return trimmed.charAt(0).toUpperCase() + trimmed.slice(1);
  }

  trackByPartGroupId(_index: number, partGroup: InspectionCheckListPartGroup): string {
    return partGroup.spareId ?? partGroup.partName ?? String(_index);
  }

  /** Part-name sections for a form group; falls back to a single bucket when API omits `partName`. */
  getPartGroupsForForm(group: InspectionCheckListGroup): InspectionCheckListPartGroup[] {
    if (group.partGroups?.length) return group.partGroups;
    if (!group.items.length) return [];
    return [{ partName: 'Checklist', items: group.items }];
  }

  private loadChecklistLookupData(assetId?: string): Promise<void> {
    const loadSpares = assetId
      ? this.inspectionService.getAssetSpares(assetId).then((rows) => {
          const list = Array.isArray(rows) ? rows : [];
          this.availableSpares = this.dedupeByKey(list, (row) => this.getSpareKey(row));
        }).catch(() => {
          this.availableSpares = [];
        })
      : Promise.resolve().then(() => {
          this.availableSpares = [];
        });
    const loadServiceTypes = assetId
      ? this.inspectionService.getVendorServicesByAsset(assetId).then((rows) => {
          const list = Array.isArray(rows) ? rows : [];
          this.serviceTypes = this.dedupeByKey(list, (row) => this.getServiceTypeKey(row));
        }).catch(() => {
          this.serviceTypes = [];
        })
      : Promise.resolve().then(() => {
          this.serviceTypes = [];
        });
    return Promise.all([loadSpares, loadServiceTypes]).then(() => {
      const inspectionAny: any = this.inspection ?? {};
      const inspectionSpares = Array.isArray(inspectionAny?.spares) ? inspectionAny.spares : [];
      const inspectionServiceTypes = Array.isArray(inspectionAny?.serviceTypes) ? inspectionAny.serviceTypes : [];

      if (!this.availableSpares.length && inspectionSpares.length) {
        this.availableSpares = this.dedupeByKey(inspectionSpares, (row) => this.getSpareKey(row));
      }
      if (!this.serviceTypes.length && inspectionServiceTypes.length) {
        this.serviceTypes = this.dedupeByKey(inspectionServiceTypes, (row) => this.getServiceTypeKey(row));
      }
      return undefined;
    });
  }
}
