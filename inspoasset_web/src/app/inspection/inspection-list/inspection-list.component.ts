import { Component, HostListener, OnDestroy, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { AbstractControl, FormBuilder, FormGroup, ValidationErrors, Validators } from '@angular/forms';
import { markAllTouched } from '../../utils/form.utils';
import { getFormError } from '../../shared/utils/form-error.util';
import { merge, Subscription } from 'rxjs';
import { debounceTime, distinctUntilChanged, tap } from 'rxjs/operators';
import { LangService } from '../../lang.service';
import { InspectionService } from '../../services/inspection.service';
import { AuthService } from '../../services/auth.service';
import { Inspection, InspectionStatus, InspectionSuggestionPartEntry } from '../../models/inspection.model';
import { InspectionForm } from '../../models/inspection.model';
import { NotifierService } from 'angular-notifier';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';

/** Scheduled date from HTML date input (yyyy-MM-dd): today or future in local calendar. */
function scheduledDateTodayOrFutureValidator(control: AbstractControl): ValidationErrors | null {
  const v = control.value;
  if (v == null || v === '') return null;
  if (typeof v !== 'string') return { invalidDate: true };
  const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(v.trim());
  if (!m) return { invalidDate: true };
  const y = +m[1];
  const mo = +m[2] - 1;
  const d = +m[3];
  const chosen = new Date(y, mo, d);
  if (chosen.getFullYear() !== y || chosen.getMonth() !== mo || chosen.getDate() !== d) {
    return { invalidDate: true };
  }
  const now = new Date();
  const todayStart = new Date(now.getFullYear(), now.getMonth(), now.getDate()).getTime();
  if (chosen.getTime() < todayStart) return { pastDate: true };
  return null;
}

/** One row in the create-ticket parts table (part + quantity). */
interface IncidentTicketPartRow {
  rowId: string;
  spareId: string;
  qty: number;
}

type IncidentTicketAttachmentCategory = 'video' | 'audio' | 'image' | 'file';

interface IncidentTicketAttachment {
  id?: number;
  fileId?: string;
  fileName?: string;
  fileUrl?: string;
  uploading?: boolean;
}

interface FileUploadResponse {
  fileId: string;
  fileName: string;
  url?: string;
  fileUrl?: string;
}

@Component({
  selector: 'app-inspection-list',
  templateUrl: './inspection-list.component.html',
  styleUrls: ['./inspection-list.component.scss']
})
export class InspectionListComponent implements OnInit, OnDestroy {

  rowData: Inspection[] = [];
  forms: InspectionForm[] = [];
  audits: any[] = [];
  filterForm!: FormGroup;
  loading = false;
  currentPage = 1;
  pageSize = 10;
  totalItems = 0;
  totalPages = 1;
  readonly statuses: InspectionStatus[] = ['SCHEDULED', 'DRAFT', 'IN_PROGRESS', 'OVERDUE', 'SUBMITTED', 'COMPLETED', 'CANCELLED'];
  private startInProgressInspectionId: string | null = null;

  rowToCancel: Inspection | null = null;
  cancelling = false;

  rowToDelete: Inspection | null = null;
  deleting = false;

  /** Create inspection modal (same fields / API as inspection-create). */
  createInspectionForm!: FormGroup;
  createSubmitting = false;
  createModalMode: 'create' | 'edit' = 'create';
  editingInspectionId: string | null = null;
  assets: any[] = [];
  private siteListRaw: any[] = [];
  sites: { siteId: string; siteName: string }[] = [];
  users: any[] = [];
  incidentForm!: FormGroup;
  incidentAttachments: IncidentTicketAttachment[] = [];
  incidentAttachmentUploading = false;
  incidentSubmitting = false;
  readonly incidentAttachmentAccept =
    'image/*,video/*,audio/*,.pdf,.doc,.docx,.xls,.xlsx,.ppt,.pptx,.txt,.csv,.zip,.rar,.7z';
  readonly incidentAttachmentHint =
    'Images & files: 20 MB max. Audio: 20 MB max. Video: 100 MB max.';
  private readonly incidentAttachmentMaxBytesByCategory: Record<IncidentTicketAttachmentCategory, number> = {
    video: 100 * 1024 * 1024,
    audio: 20 * 1024 * 1024,
    image: 20 * 1024 * 1024,
    file: 20 * 1024 * 1024
  };
  private readonly incidentAttachmentExtensionsByCategory: Record<IncidentTicketAttachmentCategory, readonly string[]> = {
    video: ['mp4', 'mov', 'avi', 'wmv', 'webm', 'mkv', 'm4v', 'mpeg', 'mpg', '3gp'],
    audio: ['mp3', 'wav', 'm4a', 'aac', 'ogg', 'flac', 'wma', 'opus', 'amr'],
    image: ['png', 'jpg', 'jpeg', 'gif', 'webp', 'bmp', 'heic', 'heif', 'tif', 'tiff', 'svg'],
    file: ['pdf', 'doc', 'docx', 'xls', 'xlsx', 'ppt', 'pptx', 'txt', 'csv', 'zip', 'rar', '7z', 'rtf', 'odt', 'ods']
  };
  incidentForRow: Inspection | null = null;
  /** Read-only ticket from GET incident/inspection/{id} (when list row has isIncidentPresent). */
  viewTicketForRow: Inspection | null = null;
  viewTicketData: any = null;
  viewTicketLoading = false;
  incidentMasterData: any;
  /** Create ticket: parts + service (same payload shape as inspection suggestions; UI labels: Part / Service). */
  incidentTicketPartRows: IncidentTicketPartRow[] = [];
  private incidentTicketPartRowSeq = 0;
  incidentTicketServiceTypeIds: string[] = [];
  incidentTicketAvailableSpares: any[] = [];
  incidentTicketInspectionSpares: any[] = [];
  incidentTicketServiceTypes: any[] = [];
  incidentTicketInspectionServiceTypes: any[] = [];
  incidentTicketServiceTypeDropdownOpen = false;
  incidentTicketPartsLoading = false;
  incidentTicketServicesLoading = false;
  private incidentTicketCommonSpareName?: string;
  private incidentTicketCommonServiceTypeName?: string;
  readonly issueMaxLength = 500;
  readonly noteMaxLength = 300;

  private readonly subs = new Subscription();
private readonly shortDateFormatter = new Intl.DateTimeFormat(undefined, {
  year: 'numeric',
  month: 'numeric',
  day: 'numeric',
  hour: 'numeric',
  minute: '2-digit',
  hour12: true
});

private readonly mediumDateFormatter = new Intl.DateTimeFormat(undefined, {
  year: 'numeric',
  month: 'short',
  day: 'numeric',
  hour: 'numeric',
  minute: '2-digit',
  hour12: true
});
  /** Same as inspection-schedule-list: language segment for `routerLink` and route sync. */
  langRoute = 'en';
  rolename = '';

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private fb: FormBuilder,
    private lang: LangService,
    private inspectionService: InspectionService,
    private auth: AuthService,
    private notify: NotifierService,
    private modal: NgbModal
  ) {}

  ngOnInit(): void {
    this.langRoute = this.lang.getLanguage() || 'en';
    this.loadRoleFromStorage();
    this.route.params.subscribe((params: any) => {
      const l = params['language'];
      if (l) this.lang.changeLang(l);
      if (l) this.langRoute = l;
    });
    // this.filterForm = this.fb.group({
    //   formId: [null],
    //   status: [null],
    //   auditId: [null],
    //   dateFrom: [this.getTodayDate()],
    //   dateTo: [this.getThirtyDaysBeforeDate()],
    //   due: [false]
    // });
    this.filterForm = this.fb.group({
  formId: [null],
  status: [null],
  search: [null],
  dateFrom: [this.getTodayDate()],
  dateTo: [this.getThirtyDaysBeforeDate()],
  due: [false]
});
    this.subs.add(
      merge(
        this.filterForm.valueChanges.pipe(
          debounceTime(300),
          distinctUntilChanged(
            (a, b) => JSON.stringify(a) === JSON.stringify(b)
          )
        ),
        this.route.queryParams.pipe(
          distinctUntilChanged(
            (a, b) => (a?.['auditId'] ?? '') === (b?.['auditId'] ?? '')
          ),
          tap((qp) => {
            const raw = qp['auditId'];
            const auditId = raw != null && raw !== '' ? raw : null;
            this.filterForm.patchValue({ auditId }, { emitEvent: false });
          })
        )
      ).subscribe(() => {
        this.currentPage = 1;
        this.query();
      })
    );
    this.createInspectionForm = this.fb.group({
      formId: [null, [Validators.required, this.activeInspectionFormValidator.bind(this)]],
      scheduledDate: ['', [Validators.required, scheduledDateTodayOrFutureValidator]],
      assetId: [null, [Validators.required, this.activeAssetIfSetValidator.bind(this)]],
      siteId: [null, this.activeSiteIfSetValidator.bind(this)],
      inspectorId: [null, [Validators.required, this.activeUserIfSetValidator.bind(this)]],
      auditId: [null, this.activeAuditIfSetValidator.bind(this)]
    });
    this.incidentForm = this.fb.group({
      assetId: [null, [Validators.required]],
      assignTo: [null, [Validators.required]],
      priority: ['medium', [Validators.required]],
      issue: ['', [Validators.required, Validators.maxLength(this.issueMaxLength)]],
      note: ['', [Validators.required, Validators.maxLength(this.noteMaxLength)]],
      status: [null]
    });
    this.loadForms();
    this.loadAudits();
    this.loadAssets();
    this.loadSitesForCreate();
    this.loadUsers();
    this.loadIncidentMasterData();
  }

  ngOnDestroy(): void {
    this.subs.unsubscribe();
  }

  /** Min date for create modal date input (yyyy-MM-dd, local). */
  get todayMinDateForInput(): string {
    const d = new Date();
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
  }

  /** Active inspection forms only (validation.md: Inspection form). */
  get formsForCreateModal(): InspectionForm[] {
    return this.forms.filter((f) => f.status === 'ACTIVE');
  }

  /** Active assets for create dropdown. */
  get assetsForCreateModal(): any[] {
    return this.assets.filter((a) => this.isAssetRecordActive(a));
  }

  /** Active sites; includes current selection if inactive (e.g. deep-linked state). */
  get sitesForCreateModal(): { siteId: string; siteName: string }[] {
    const sid = this.createInspectionForm?.get('siteId')?.value as string | null | undefined;
    if (sid == null || sid === '') return this.sites;
    const sidStr = String(sid);
    if (this.sites.some((s) => String(s.siteId) === sidStr)) return this.sites;
    const raw = this.siteListRaw.find(
      (x: any) => String(x.branchId ?? x.siteId ?? x.id) === sidStr
    );
    if (!raw) return this.sites;
    return [
      ...this.sites,
      {
        siteId: sidStr,
        siteName: raw.branchName ?? raw.siteName ?? raw.name ?? sidStr
      }
    ];
  }

  /** Active users; includes selected inspector if not in active list. */
  get usersForCreateModal(): any[] {
    const base = this.users.filter((u) => this.isUserRecordActive(u));
    const id = this.createInspectionForm?.get('inspectorId')?.value;
    if (id == null || id === '') return base;
    const idStr = String(id);
    if (base.some((u) => String(u.userId ?? u.id) === idStr)) return base;
    const cur = this.users.find((u) => String(u.userId ?? u.id) === idStr);
    return cur ? [...base, cur] : base;
  }

  /** Active audits; includes selected audit if not in active list (e.g. URL auditId). */
  get auditsForCreateModal(): any[] {
    const base = this.audits.filter((a) => this.isAuditRecordActive(a));
    const id = this.createInspectionForm?.get('auditId')?.value;
    if (id == null || id === '') return base;
    const idStr = String(id);
    if (base.some((a) => String(a.auditId) === idStr)) return base;
    const cur = this.audits.find((a) => String(a.auditId) === idStr);
    return cur ? [...base, cur] : base;
  }

  loadForms(): void {
    this.inspectionService.getActiveForms().then((data) => {
      this.forms = data || [];
      this.createInspectionForm?.get('formId')?.updateValueAndValidity({ emitEvent: false });
    }).catch(() => {
      this.forms = [];
      this.createInspectionForm?.get('formId')?.updateValueAndValidity({ emitEvent: false });
    });
  }

  loadAudits(): void {
    this.auth.queryService('assetAudits', {}).then((data: any) => {
      this.audits = Array.isArray(data) ? data : (data?.data ?? data?.list ?? []);
      this.createInspectionForm?.get('auditId')?.updateValueAndValidity({ emitEvent: false });
    }).catch(() => this.audits = []);
  }

  loadAssets(): void {
    this.auth.queryService('assets', {}).then((data: any) => {
      this.assets = Array.isArray(data) ? data : (data?.data ?? data?.list ?? []);
      this.createInspectionForm?.get('assetId')?.updateValueAndValidity({ emitEvent: false });
    }).catch(() => { this.assets = []; });
  }

  loadSitesForCreate(): void {
    this.auth.queryService('sites-list', {}).then((data: any) => {
      const list = Array.isArray(data) ? data : (data?.data ?? data?.list ?? []);
      this.siteListRaw = list;
      this.sites = list
        .filter((x: any) => this.isBranchRecordActive(x))
        .map((x: any) => ({
          siteId: String(x.branchId ?? x.siteId ?? x.id),
          siteName: x.branchName ?? x.siteName ?? x.name
        }));
      this.createInspectionForm?.get('siteId')?.updateValueAndValidity({ emitEvent: false });
    }).catch(() => {
      this.siteListRaw = [];
      this.sites = [];
    });
  }

  loadUsers(): void {
    this.auth.queryService('users/active', {}).then((data: any) => {
      this.users = Array.isArray(data) ? data : (data?.data ?? data?.list ?? []);
      this.createInspectionForm?.get('inspectorId')?.updateValueAndValidity({ emitEvent: false });
    }).catch(() => { this.users = []; });
  }

  private activeInspectionFormValidator(control: AbstractControl): ValidationErrors | null {
    const id = control.value as string | null | undefined;
    if (id == null || id === '') return null;
    const f = this.forms.find((x) => x.formId === id);
    if (!f) return { unknownForm: true };
    if (f.status !== 'ACTIVE') return { inactiveForm: true };
    return null;
  }

  private activeAssetIfSetValidator(control: AbstractControl): ValidationErrors | null {
    const id = control.value as string | null | undefined;
    if (id == null || id === '') return null;
    const idStr = String(id);
    const a = this.assets.find((x: any) => String(x.assetId ?? x.id) === idStr);
    if (!a) return { unknownAsset: true };
    if (!this.isAssetRecordActive(a)) return { inactiveAsset: true };
    return null;
  }

  private activeSiteIfSetValidator(control: AbstractControl): ValidationErrors | null {
    const id = control.value as string | null | undefined;
    if (id == null || id === '') return null;
    const sidStr = String(id);
    const raw = this.siteListRaw.find(
      (x: any) => String(x.branchId ?? x.siteId ?? x.id) === sidStr
    );
    if (!raw) return { unknownSite: true };
    if (!this.isBranchRecordActive(raw)) return { inactiveSite: true };
    return null;
  }

  private activeUserIfSetValidator(control: AbstractControl): ValidationErrors | null {
    const id = control.value as string | null | undefined;
    if (id == null || id === '') return null;
    const idStr = String(id);
    const u = this.users.find((x: any) => String(x.userId ?? x.id) === idStr);
    if (!u) return { unknownUser: true };
    if (!this.isUserRecordActive(u)) return { inactiveUser: true };
    return null;
  }

  private activeAuditIfSetValidator(control: AbstractControl): ValidationErrors | null {
    const id = control.value as string | null | undefined;
    if (id == null || id === '') return null;
    const idStr = String(id);
    const a = this.audits.find((x: any) => String(x.auditId) === idStr);
    if (!a) return { unknownAudit: true };
    if (!this.isAuditRecordActive(a)) return { inactiveAudit: true };
    return null;
  }

  private isBranchRecordActive(x: any): boolean {
    if (x == null) return false;
    const status = (x.status ?? x.activeStatus ?? '').toString().toLowerCase();
    if (x.active === false || x.active === 'false') return false;
    if (status === 'inactive' || status === 'disabled' || status === 'i') return false;
    if (x.active === true || x.active === 'true') return true;
    if (status === 'active' || status === 'a') return true;
    return !status;
  }

  private isAssetRecordActive(x: any): boolean {
    if (x == null) return false;
    const status = (x.status ?? x.assetStatus ?? '').toString().toLowerCase();
    if (x.active === false || x.active === 'false') return false;
    if (status === 'inactive' || status === 'disposed' || status === 'retired' || status === 'deleted') {
      return false;
    }
    if (x.active === true || x.active === 'true') return true;
    return !status || status === 'active';
  }

  private isUserRecordActive(u: any): boolean {
    if (u == null) return false;
    if (u.enabled === false || u.isActive === false) return false;
    const status = (u.status ?? '').toString().toLowerCase();
    if (status === 'inactive' || status === 'disabled') return false;
    return true;
  }

  private isAuditRecordActive(a: any): boolean {
    if (a == null) return false;
    const status = (a.status ?? a.auditStatus ?? '').toString().toLowerCase();
    if (a.active === false || a.active === 'false') return false;
    if (status === 'inactive' || status === 'closed' || status === 'cancelled') return false;
    if (a.active === true || a.active === 'true') return true;
    return !status || status === 'active' || status === 'open' || status === 'draft' || status === 'in_progress';
  }

  /**
   * Logged-in user id from login response (`astarax_user`, same shape as json.json `user.userId`).
   * Falls back to `user` for older / alternate storage.
   */
  private getCurrentUserId(): string | null {
    try {
      for (const key of ['astarax_user', 'user']) {
        const raw = localStorage.getItem(key);
        if (!raw) continue;
        const u = JSON.parse(raw) as { userId?: string; id?: string };
        const id = u?.userId ?? u?.id;
        if (id != null && String(id).trim() !== '') return String(id).trim();
      }
    } catch {
      /* ignore */
    }
    return null;
  }

  /** True when list row `inspectorId` matches the current user (see api.json inspection objects). */
  private isCurrentUserInspector(row: Inspection): boolean {
    const mine = this.getCurrentUserId();
    const assigned = row?.inspectorId;
    if (!mine || assigned == null || assigned === '') return false;
    return String(assigned).trim() === mine;
  }

  /** True when inspection is awaiting completion after submit (same notion as inspection-detail). */
  private isSubmittedInspection(row: Inspection): boolean {
    return this.normalizeInspectionStatus(row?.status) === 'SUBMITTED';
  }

  private loadRoleFromStorage(): void {
    const fromKey = localStorage.getItem('asatrax_rolename');
    if (fromKey?.trim()) {
      this.rolename = this.normalizeRoleName(fromKey);
      return;
    }
    try {
      const r = localStorage.getItem('asatrax_role');
      if (r) {
        const role = JSON.parse(r);
        this.rolename = this.normalizeRoleName(role?.roleName ?? role?.name);
        return;
      }
    } catch {
      /* ignore */
    }
    try {
      const u = localStorage.getItem('astarax_user');
      if (u) {
        const user = JSON.parse(u);
        this.rolename = this.normalizeRoleName(user?.roleName);
      }
    } catch {
      /* ignore */
    }
  }

  private normalizeRoleName(value: unknown): string {
    let name = String(value ?? '').trim();
    if (name.toUpperCase().startsWith('ROLE_')) {
      name = name.slice(5).trim();
    }
    return name;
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

  /** Manager workflow also applies to Admin and SuperAdmin on inspection list actions. */
  private isManagerOrAdminRole(): boolean {
    return this.isManager || this.isAdminRole();
  }

  /** Technician workflow: continue scheduled / in-progress inspections. */
  private isTechnicianArrowStatus(status: string): boolean {
    return status === 'SCHEDULED' || status === 'IN_PROGRESS' || status === 'OVERDUE';
  }

  /**
   * Chevron / continue by role:
   * - Technician: SCHEDULED, IN_PROGRESS (and OVERDUE)
   * - Manager / Admin / SuperAdmin: SUBMITTED only (replaces prior creator + submitted rule)
   * - Others: legacy assigned-inspector or creator + SUBMITTED
   */
  canShowContinueInspectionArrow(row: Inspection): boolean {
    if (this.isDraftInspection(row)) return false;
    if (!this.canEditInspection(row)) return false;
    const status = this.normalizeInspectionStatus(row?.status);
    if (this.isTechnician) {
      return this.isTechnicianArrowStatus(status);
    }
    if (this.isManagerOrAdminRole()) {
      return status === 'SUBMITTED';
    }
    if (this.isCurrentUserInspector(row)) return true;
    return this.isCurrentUserCreator(row) && status === 'SUBMITTED';
  }

  canShowDraftEditButton(row: Inspection): boolean {
    return this.isDraftInspection(row);
  }

  canShowDraftDeleteButton(row: Inspection): boolean {
    return this.isDraftInspection(row);
  }

  /** List API sets `isIncidentPresent` when a ticket was already created from this inspection. */
  rowHasLinkedIncident(row: Inspection | null | undefined): boolean {
    if (!row) return false;
    const raw = (row as any).isIncidentPresent;
    if (raw === true || raw === 1) return true;
    if (typeof raw === 'string') {
      const t = raw.trim().toLowerCase();
      return t === 'true' || t === '1' || t === 'yes';
    }
    return false;
  }

  canShowCreateTicketButton(_row: Inspection): boolean {
    return false;
  }

  canShowViewTicketButton(row: Inspection): boolean {
    return (
      this.normalizeInspectionStatus(row?.status) === 'COMPLETED' &&
      this.rowHasLinkedIncident(row)
    );
  }

  openViewTicketModal(row: Inspection, content: unknown): void {
    if (!row?.inspectionId) return;
    this.viewTicketForRow = row;
    this.viewTicketData = null;
    this.viewTicketLoading = true;
    let modalClosed = false;
    const ref = this.modal.open(content, {
      size: 'lg',
      backdrop: 'static',
      fullscreen: 'md',
      scrollable: true
    });
    ref.result.finally(() => {
      modalClosed = true;
      this.viewTicketForRow = null;
      this.viewTicketData = null;
      this.viewTicketLoading = false;
    });
    this.inspectionService.getIncidentByInspectionId(row.inspectionId).then((res: any) => {
      if (modalClosed) return;
      const body = res?.data ?? res;
      if (this.isIncidentApiSuccess(res) && body && typeof body === 'object') {
        this.viewTicketData = body;
      } else if (body && typeof body === 'object' && (body.incidentId != null || body.inspectionId != null)) {
        this.viewTicketData = body;
      } else {
        this.notify.notify('error', this.getIncidentErrorMessage(res, 'Failed to load ticket'));
      }
    }).catch((err: any) => {
      if (modalClosed) return;
      this.notify.notify('error', err?.message || 'Failed to load ticket');
    }).finally(() => {
      if (modalClosed) return;
      this.viewTicketLoading = false;
    });
  }

  closeViewTicketModal(modal?: { dismiss: () => void }): void {
    modal?.dismiss();
  }

  formatViewTicketDate(value: unknown): string {
    if (value == null || value === '') return '—';
    return this.displayScheduledDate(String(value), 'medium');
  }

  getViewTicketPartsList(): any[] {
    const parts = this.viewTicketData?.parts;
    return Array.isArray(parts) ? parts : [];
  }

  /** Incident API returns `images[]` with `fileUrl`; legacy payloads may use `atatchments` / `files` string. */
  getViewTicketAttachmentsList(): { fileUrl: string; fileName?: string }[] {
    const d = this.viewTicketData;
    if (!d) return [];
    const images = d.images;
    if (Array.isArray(images) && images.length) {
      return images
        .map((img: { fileUrl?: unknown; fileName?: unknown }) => {
          const fileUrl = String(img?.fileUrl ?? '').trim();
          const fileName = String(img?.fileName ?? '').trim();
          return { fileUrl, fileName: fileName || undefined };
        })
        .filter((x) => x.fileUrl);
    }
    const legacy = d.atatchments ?? d.files;
    if (typeof legacy === 'string' && legacy.trim()) {
      const fileUrl = legacy.trim();
      return [{ fileUrl, fileName: this.attachmentFileNameFromUrl(fileUrl) }];
    }
    return [];
  }

  /** Suggested filename for `<a download>`. */
  viewTicketAttachmentDownloadName(att: { fileUrl: string; fileName?: string }): string {
    const n = att.fileName?.trim();
    if (n) return n;
    return this.attachmentFileNameFromUrl(att.fileUrl);
  }

  /** Short label for small screens (prefer API `fileName`). */
  viewTicketAttachmentDisplayLabel(att: { fileUrl: string; fileName?: string }): string {
    const n = att.fileName?.trim();
    if (n) return n;
    return String(att.fileUrl ?? '').trim();
  }

  viewTicketAttachmentIsImage(att: { fileUrl: string; fileName?: string }): boolean {
    return (
      this.viewTicketUrlLooksLikeImage(att.fileUrl) ||
      (!!att.fileName && this.viewTicketUrlLooksLikeImage(att.fileName))
    );
  }

  private viewTicketUrlLooksLikeImage(pathOrUrl: string): boolean {
    const s = String(pathOrUrl ?? '').split('?')[0].split('#')[0].toLowerCase();
    return /\.(png|jpe?g|gif|webp|bmp|svg)$/.test(s);
  }

  /** Same pattern as `InspectiondetailComponent.downloadMedia` — fetch with auth, then save file. */
  downloadViewTicketAttachment(att: { fileUrl: string; fileName?: string }, event?: Event): void {
    event?.stopPropagation();
    const sourceUrl = String(att?.fileUrl ?? '').trim();
    if (!sourceUrl) return;
    const fileName = this.viewTicketAttachmentDownloadName(att);
    if (/^blob:|^data:/i.test(sourceUrl)) {
      this.viewTicketTriggerDownload(sourceUrl, fileName);
      return;
    }
    this.auth.getMediaBlobUrl(sourceUrl).then((blobUrl) => {
      if (!blobUrl) {
        this.notify.notify('error', 'Unable to download attachment.');
        return;
      }
      this.viewTicketTriggerDownload(blobUrl, fileName);
      setTimeout(() => URL.revokeObjectURL(blobUrl), 15000);
    }).catch(() => this.notify.notify('error', 'Unable to download attachment.'));
  }

  private viewTicketTriggerDownload(href: string, fileName: string): void {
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

  displayViewTicketServiceTypes(): string {
    const d = this.viewTicketData;
    if (!d) return '—';
    const ids = d.serviceTypeId;
    if (Array.isArray(ids) && ids.length) {
      return ids.map((x: unknown) => String(x ?? '').trim()).filter(Boolean).join(', ') || '—';
    }
    const single = d.serviceType ?? d.serviceTypes;
    if (typeof single === 'string' && single.trim()) return single.trim();
    return '—';
  }

  openCreateTicketModal(row: Inspection, content: unknown): void {
    if (!row) return;
    this.incidentSubmitting = false;
    this.incidentForRow = row;
    this.incidentAttachments = [];
    this.incidentForm.reset({
      assetId: row.assetId ?? null,
      assignTo: null,
      priority: 'medium',
      issue: '',
      note: '',
      status: null
    });
    this.incidentForm.get('assetId')?.disable({ emitEvent: false });

    this.incidentTicketPartRowSeq = 0;
    const common = this.extractIncidentTicketCommonFromSource(row);
    const rowSpares = Array.isArray((row as any)?.spares) ? (row as any).spares : [];
    this.incidentTicketInspectionSpares = this.dedupeIncidentTicketByKey(
      [...rowSpares],
      (entry) => this.getIncidentTicketSpareKey(entry)
    );
    const rowServiceTypes = Array.isArray((row as any)?.serviceTypes) ? (row as any).serviceTypes : [];
    this.incidentTicketInspectionServiceTypes = this.dedupeIncidentTicketByKey(
      [...rowServiceTypes],
      (entry) => this.getIncidentTicketServiceTypeKey(entry)
    );
    this.incidentTicketCommonSpareName = common.spareName;
    this.incidentTicketCommonServiceTypeName = common.serviceTypeName;
    if (common.spareIds.length) {
      this.incidentTicketPartRows = common.spareIds.map((id, i) => ({
        rowId: this.newIncidentTicketPartRowId(),
        spareId: String(id ?? '').trim(),
        qty: common.partQtys[i] ?? 1
      }));
    } else {
      this.incidentTicketPartRows = [this.createEmptyIncidentTicketPartRow()];
    }
    this.incidentTicketAvailableSpares = [];
    this.incidentTicketServiceTypes = [];
    /** Keep `incidentTicketInspectionServiceTypes` from row/detail — do not clear here. */
    this.incidentTicketPartsLoading = false;
    this.incidentTicketServicesLoading = false;
    this.incidentTicketServiceTypeIds = [];
    this.incidentTicketServiceTypeDropdownOpen = false;

    this.modal.open(content, { size: 'lg', backdrop: 'static' });

    const applyResolvedDefaults = (resolvedCommon: {
      spareIds: string[];
      partQtys: number[];
      serviceTypeIds: string[];
      spareName?: string;
      serviceTypeName?: string;
    }, resolvedAssetId?: string): void => {
      const patchResolvedSelections = (): void => {
        this.incidentTicketPartRows = this.incidentTicketPartRows.map((row) => ({
          ...row,
          spareId: this.resolveIncidentTicketSpareId(row.spareId) ?? row.spareId
        }));
        this.incidentTicketPartRowSeq = 0;
        this.incidentTicketCommonSpareName = resolvedCommon.spareName;
        this.incidentTicketCommonServiceTypeName = resolvedCommon.serviceTypeName;
        if (resolvedCommon.spareIds.length) {
          this.incidentTicketPartRows = resolvedCommon.spareIds.map((id, i) => ({
            rowId: this.newIncidentTicketPartRowId(),
            spareId: this.resolveIncidentTicketSpareId(id) ?? String(id ?? '').trim(),
            qty: resolvedCommon.partQtys[i] ?? 1
          }));
        } else {
          this.incidentTicketPartRows = [this.createEmptyIncidentTicketPartRow()];
        }
        this.setIncidentTicketServiceTypes(resolvedCommon.serviceTypeIds);
        this.ensureIncidentTicketSelectionOptions();
      };
      if (!resolvedAssetId) {
        patchResolvedSelections();
        return;
      }
      // Keep UI stable while asset lookups load; apply mapped values only after lookup API returns.
      this.incidentTicketPartRows = [this.createEmptyIncidentTicketPartRow()];
      this.loadIncidentTicketLookups(resolvedAssetId).then(() => {
        patchResolvedSelections();
      }).catch(() => {
        patchResolvedSelections();
      });
    };

    const rowAssetId = row.assetId != null ? String(row.assetId).trim() : '';
    const inspectionId = row.inspectionId != null ? String(row.inspectionId).trim() : '';
    if (!inspectionId) {
      applyResolvedDefaults(common, rowAssetId || undefined);
      return;
    }
    this.inspectionService.getInspection(inspectionId).then((data: any) => {
      const detail = this.extractInspectionPayload(data);
      const rawRoot: any = data?.data ?? data;
      const rawInspection: any = rawRoot?.inspection ?? rawRoot;
      const detailSpares = Array.isArray((detail as any)?.spares) ? (detail as any).spares : [];
      const rawSpares = Array.isArray(rawInspection?.spares) ? rawInspection.spares : [];
      this.incidentTicketInspectionSpares = this.dedupeIncidentTicketByKey(
        [...detailSpares, ...rawSpares],
        (row) => this.getIncidentTicketSpareKey(row)
      );
      const detailServiceTypes = Array.isArray((detail as any)?.serviceTypes) ? (detail as any).serviceTypes : [];
      const rawServiceTypes = Array.isArray(rawInspection?.serviceTypes) ? rawInspection.serviceTypes : [];
      this.incidentTicketInspectionServiceTypes = this.dedupeIncidentTicketByKey(
        [...detailServiceTypes, ...rawServiceTypes],
        (entry) => this.getIncidentTicketServiceTypeKey(entry)
      );
      const detailAssetId = detail?.assetId != null ? String(detail.assetId).trim() : '';
      const resolvedCommon = this.extractIncidentTicketCommonFromSource(detail ?? row, data);
      applyResolvedDefaults(resolvedCommon, detailAssetId || rowAssetId || undefined);
    }).catch(() => {
      applyResolvedDefaults(common, rowAssetId || undefined);
    });
  }

  closeCreateTicketModal(modal?: { dismiss: () => void }): void {
    this.incidentSubmitting = false;
    this.incidentAttachments = [];
    this.incidentForRow = null;
    this.incidentForm.get('assetId')?.enable({ emitEvent: false });
    this.incidentForm.reset({
      assetId: null,
      assignTo: null,
      priority: 'medium',
      issue: '',
      note: '',
      status: null
    });
    this.incidentTicketPartRowSeq = 0;
    this.incidentTicketPartRows = [this.createEmptyIncidentTicketPartRow()];
    this.incidentTicketServiceTypeIds = [];
    this.incidentTicketAvailableSpares = [];
    this.incidentTicketInspectionSpares = [];
    this.incidentTicketServiceTypes = [];
    this.incidentTicketInspectionServiceTypes = [];
    this.incidentTicketPartsLoading = false;
    this.incidentTicketServicesLoading = false;
    this.incidentTicketCommonSpareName = undefined;
    this.incidentTicketCommonServiceTypeName = undefined;
    this.incidentTicketServiceTypeDropdownOpen = false;
    modal?.dismiss();
  }

  get hasIncidentAttachmentUploadingInProgress(): boolean {
    return this.incidentAttachments.some(a => a.uploading) || this.incidentAttachmentUploading;
  }

  onIncidentFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement | null;
    const files = input?.files;
    if (!files?.length) return;
    const allowed: File[] = [];
    for (const file of Array.from(files)) {
      const validationError = this.validateIncidentTicketAttachment(file);
      if (validationError) {
        this.notify.notify('error', validationError);
        continue;
      }
      allowed.push(file);
    }
    if (input) input.value = '';
    if (!allowed.length) return;
    this.uploadIncidentAttachmentsNow(allowed);
  }

  private uploadIncidentAttachmentsNow(files: File[]): void {
    const placeholders: IncidentTicketAttachment[] = files.map(f => ({
      fileName: f.name,
      uploading: true
    }));
    this.incidentAttachments = [...this.incidentAttachments, ...placeholders];
    this.incidentAttachmentUploading = true;

    const fd = new FormData();
    files.forEach(f => fd.append('file', f));

    this.auth.UPLOAD('files/multi/upload', fd)
      .then((res: any) => {
        this.incidentAttachments = this.incidentAttachments.filter(a => !placeholders.includes(a));
        if (!this.isUploadApiSuccess(res)) {
          this.notify.notify('error', res?.message || 'Upload failed.');
          return;
        }
        const uploaded: FileUploadResponse[] = Array.isArray(res?.data) ? res.data : [];
        if (!uploaded.length) {
          this.notify.notify('error', 'Upload failed — server returned no file records.');
          return;
        }
        const newEntries: IncidentTicketAttachment[] = uploaded.map(u => ({
          fileId:   u.fileId,
          fileName: u.fileName,
          fileUrl:  u.url ?? u.fileUrl ?? undefined
        }));
        this.incidentAttachments = [...this.incidentAttachments, ...newEntries];
        const count = newEntries.length;
        this.notify.notify('success',
          count === 1
            ? `"${newEntries[0].fileName}" uploaded successfully.`
            : `${count} files uploaded successfully.`
        );
      })
      .catch(() => {
        this.incidentAttachments = this.incidentAttachments.filter(a => !placeholders.includes(a));
        this.notify.notify('error',
          `Failed to upload ${files.length > 1 ? files.length + ' files' : '"' + files[0].name + '"'}.`
        );
      })
      .finally(() => { this.incidentAttachmentUploading = false; });
  }

  removeIncidentAttachment(index: number): void {
    const att = this.incidentAttachments[index];
    if (!att || att.uploading) return;
    if (att.fileId) {
      this.auth.deleteService('file', att.fileId)
        .then((res: any) => {
          if (this.isIncidentApiSuccess(res) || this.isIncidentDeleteSuccess(res)) {
            this.incidentAttachments = this.incidentAttachments.filter((_, i) => i !== index);
            this.notify.notify('success', 'Attachment removed.');
          } else {
            this.notify.notify('error', res?.message || 'Delete failed.');
          }
        })
        .catch(() => this.notify.notify('error', 'Error deleting attachment.'));
      return;
    }
    this.incidentAttachments = this.incidentAttachments.filter((_, i) => i !== index);
  }

  getIncidentAttachmentUrl(att: IncidentTicketAttachment): string {
    const fileUrl = String(att?.fileUrl ?? '').trim();
    const fileId  = String(att?.fileId  ?? '').trim();
    if (fileUrl) return this.auth.resolveFileDownloadUrl(fileUrl);
    if (fileId)  return this.auth.resolveFileDownloadUrl(fileId);
    return '';
  }

  downloadIncidentAttachment(att: IncidentTicketAttachment, event?: Event): void {
    event?.stopPropagation();
    if (att?.uploading) return;
    const sourceUrl = this.getIncidentAttachmentUrl(att);
    if (!sourceUrl) return;
    const fileName = String(att?.fileName ?? '').trim() || 'attachment';
    this.auth.getMediaBlobUrl(sourceUrl).then((blobUrl) => {
      if (!blobUrl) {
        this.notify.notify('error', 'Unable to download attachment.');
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
    }).catch(() => this.notify.notify('error', 'Unable to download attachment.'));
  }

  viewIncidentAttachment(att: IncidentTicketAttachment, event?: Event): void {
    event?.stopPropagation();
    if (att?.uploading) return;
    const sourceUrl = this.getIncidentAttachmentUrl(att);
    if (!sourceUrl) return;
    this.auth.getMediaBlobUrl(sourceUrl).then((blobUrl) => {
      if (!blobUrl) {
        this.notify.notify('error', 'Unable to open attachment.');
        return;
      }
      window.open(blobUrl, '_blank', 'noopener');
      setTimeout(() => URL.revokeObjectURL(blobUrl), 60000);
    }).catch(() => this.notify.notify('error', 'Unable to open attachment.'));
  }

  private buildIncidentAttachmentPayload(): Array<Record<string, unknown>> {
    return this.incidentAttachments
      .filter(a => !a.uploading && !!a.fileId)
      .map(a => ({
        fileId:   a.fileId,
        fileName: a.fileName,
        fileUrl:  a.fileUrl,
        name:     a.fileName,
        url:      a.fileUrl ?? this.getIncidentAttachmentUrl(a)
      }));
  }

  private validateIncidentTicketAttachment(file: File): string | null {
    const category = this.getIncidentTicketAttachmentCategory(file);
    if (!category) {
      return `"${file.name}" is not allowed. ${this.incidentAttachmentHint}`;
    }
    const maxBytes = this.incidentAttachmentMaxBytesByCategory[category];
    if (file.size > maxBytes) {
      const limitMb = Math.round(maxBytes / (1024 * 1024));
      const label = category === 'video' ? 'Video' : category === 'audio' ? 'Audio' : 'File';
      return `"${file.name}" exceeds ${limitMb} MB (${label} limit).`;
    }
    return null;
  }

  private getIncidentTicketAttachmentCategory(file: File): IncidentTicketAttachmentCategory | null {
    const mime = (file?.type ?? '').toLowerCase();
    if (mime.startsWith('video/')) return 'video';
    if (mime.startsWith('audio/')) return 'audio';
    if (mime.startsWith('image/')) return 'image';
    if (
      mime === 'application/pdf' ||
      mime.startsWith('application/vnd.') ||
      mime.startsWith('application/msword') ||
      mime.startsWith('application/zip') ||
      mime.startsWith('application/x-zip') ||
      mime.startsWith('text/plain') ||
      mime.startsWith('text/csv')
    ) {
      return 'file';
    }
    const name = (file?.name ?? '').toLowerCase();
    const ext = name.includes('.') ? (name.split('.').pop() ?? '') : '';
    if (!ext) return null;
    const categories: IncidentTicketAttachmentCategory[] = ['video', 'audio', 'image', 'file'];
    for (const category of categories) {
      if (this.incidentAttachmentExtensionsByCategory[category].includes(ext)) {
        return category;
      }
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

  private isIncidentDeleteSuccess(response: any): boolean {
    if (response == null) return false;
    const code = response?.code;
    return code === '0000' || code === 0 || code === '200' || code === 200 || response?.success === true;
  }

  submitCreateTicket(modal: { dismiss: () => void }): void {
    if (!this.incidentForm.valid) {
      markAllTouched(this.incidentForm);
      return;
    }
    if (this.hasIncidentAttachmentUploadingInProgress) {
      this.notify.notify('warning', 'Please wait — file upload in progress.');
      return;
    }
    if (!this.validateIncidentTicketPartQtyLimits(true)) return;
    const payload = this.incidentForm.getRawValue() as Record<string, unknown>;
    const assignee = this.incidentMasterData?.assignedTo?.find((v: any) => v.userId === payload['assignTo']);
    payload['assignedName'] = assignee ? `${assignee.firstName || ''} ${assignee.lastName || ''}`.trim() : '';

    const partPairs = this.getIncidentTicketPartsPairsFromRows();
    if (partPairs.length) {
      payload['parts'] = partPairs.map(
        (p): InspectionSuggestionPartEntry => ({ partId: p.spareId, quantity: p.qty })
      );
    }
    const serviceTypeIds = this.displayIncidentTicketServiceTypeIds();
    if (serviceTypeIds.length) {
      payload['serviceTypeId'] = serviceTypeIds;
    }
    if (!payload['status']) {
      payload['status'] = 'new';
    }
    payload['source'] = 'INSPECTION';
    payload['inspectionId'] = this.incidentForRow?.inspectionId ?? null;
    payload['files'] = this.buildIncidentAttachmentPayload();
    console.log('UploadIncident payload (inspection):', payload);
    const formData = new FormData();
    formData.append('incident', new Blob([JSON.stringify(payload)], { type: 'application/json' }));

    this.incidentSubmitting = true;
    this.auth.UPLOAD('UploadIncident', formData).then((res: any) => {
      const apiMessage = this.getIncidentErrorMessage(res, 'Create failed');
      if (this.isIncidentApiSuccess(res)) {
        this.notify.notify('success', apiMessage || 'Incident created');
        this.closeCreateTicketModal(modal);
      } else {
        this.notify.notify('error', apiMessage);
      }
    }).catch(() => {
      this.notify.notify('error', 'Error creating incident');
    }).finally(() => {
      this.incidentSubmitting = false;
    });
  }

  getIncidentFormError(controlName: string, label: string): string {
    const c = this.incidentForm?.get(controlName);
    if (!c || !(c.touched || c.dirty) || !c.errors) return '';
    if (c.errors['required']) return `${label} is required.`;
    if (c.errors['maxlength']) return `${label} cannot exceed ${c.errors['maxlength'].requiredLength} characters.`;
    return '';
  }

  formatIncidentPriorityLabel(value: string | null | undefined): string {
    const key = this.normalizeIncidentPriority(value);
    const map: Record<string, string> = {
      low: 'Low',
      medium: 'Medium',
      high: 'High',
      critical: 'Critical'
    };
    return map[key] ?? '';
  }

  private normalizeIncidentPriority(value: string | null | undefined): string {
    const v = (value ?? '').toString().trim().toLowerCase();
    if (['low', 'medium', 'high', 'critical'].includes(v)) return v;
    return 'medium';
  }

  private loadIncidentMasterData(): void {
    this.auth.queryService('listValues', {}).then((data: any) => {
      this.incidentMasterData = data;
    }).catch(() => {
      this.incidentMasterData = null;
    });
  }

  private isIncidentApiSuccess(response: any): boolean {
    if (response == null) return false;
    const code = response?.code;
    if (code !== undefined && code !== null) {
      return code === '0000' || code === 0 || code === '200' || code === 200;
    }
    if (response?.success === true) return true;
    if (response?.error || response?.errors) return false;
    const body = response?.data ?? response;
    return !!(body?.incidentId || body?.id);
  }

  private getIncidentErrorMessage(response: any, fallback: string): string {
    if (!response) return fallback;
    return response?.message || response?.error || response?.details || fallback;
  }

  private setDefaultCreateInspector(): void {
    try {
      const id = this.getCurrentUserId();
      if (id) this.createInspectionForm.patchValue({ inspectorId: id });
    } catch {
      /* ignore */
    }
  }

  query(): void {
    this.loadInspectionsPage(this.currentPage);
  }

  onPageChange(page: number): void {
    if (page < 1) return;
    if (this.totalPages > 0 && page > this.totalPages) return;
    if (page === this.currentPage) return;
    this.loadInspectionsPage(page);
  }

  get paginationRangeText(): string {
    if (this.totalItems === 0) return 'Showing 0-0 of 0';
    const start = (this.currentPage - 1) * this.pageSize + 1;
    const end = Math.min(this.currentPage * this.pageSize, this.totalItems);
    return `Showing ${start}-${end} of ${this.totalItems}`;
  }

  get visiblePageItems(): Array<number | '...'> {
    return this.buildVisiblePageItems(this.currentPage, this.totalPages);
  }

  private buildVisiblePageItems(currentPage: number, totalPages: number): Array<number | '...'> {
    if (totalPages <= 7) {
      return Array.from({ length: totalPages }, (_, i) => i + 1);
    }
    if (currentPage <= 4) {
      return [1, 2, 3, 4, 5, '...', totalPages];
    }
    if (currentPage >= totalPages - 3) {
      return [1, '...', totalPages - 4, totalPages - 3, totalPages - 2, totalPages - 1, totalPages];
    }
    return [1, '...', currentPage - 1, currentPage, currentPage + 1, '...', totalPages];
  }

  private loadInspectionsPage(page: number): void {
    this.loading = true;
    const f = this.filterForm.getRawValue();
    this.inspectionService.getInspectionsPage({
      page: Math.max(page - 1, 0),
      size: this.pageSize,
      search: f.search || '',
      status: f.status || '',
      startDate: f.dateFrom || '',
      endDate: f.dateTo || '',
      formId: f.formId || '',
      auditId: f.auditId || '',
      due: !!f.due
    }).then((data) => {
      this.rowData = data?.content || [];
      this.totalItems = Number(data?.totalElements ?? 0);
      this.totalPages = Math.max(Number(data?.totalPages ?? 1), 1);
      this.currentPage = Number(data?.number ?? 0) + 1;
      this.pageSize = Number(data?.size ?? this.pageSize);
    }).catch((err) => {
      this.rowData = [];
      this.totalItems = 0;
      this.totalPages = 1;
      this.notify.notify('error', err?.message || 'Failed to load inspections');
    }).finally(() => this.loading = false);
  }

  /** Reload inspections from the server (header overflow menu, same as inspection-schedule-list). */
  refreshPage(): void {
    this.query();
  }

  clearFilters(): void {
    this.filterForm.reset({ formId: null, status: null, auditId: null, dateFrom: this.getTodayDate(), dateTo: this.getThirtyDaysBeforeDate(), due: false });
    this.currentPage = 1;
  }

  openCreateInspectionModal(content: unknown): void {
    this.createSubmitting = false;
    this.createModalMode = 'create';
    this.editingInspectionId = null;
    this.createInspectionForm.reset({
      formId: null,
      scheduledDate: '',
      assetId: null,
      siteId: null,
      inspectorId: null,
      auditId: null
    });
    this.setDefaultCreateInspector();
    const auditId = this.route.snapshot.queryParamMap.get('auditId');
    if (auditId) {
      this.createInspectionForm.patchValue({ auditId });
    }
    ['formId', 'scheduledDate', 'assetId', 'siteId', 'inspectorId', 'auditId'].forEach((key) => {
      this.createInspectionForm.get(key)?.updateValueAndValidity({ emitEvent: false });
    });
    this.modal.open(content, { size: 'lg', backdrop: 'static' });
  }

  openEditInspectionModal(row: Inspection, content: unknown): void {
    if (!row?.inspectionId || !this.isDraftInspection(row)) return;
    this.createSubmitting = false;
    this.createModalMode = 'edit';
    this.editingInspectionId = row.inspectionId;
    this.createInspectionForm.reset({
      formId: row.formId ?? null,
      scheduledDate: this.toDateInputValue(row.scheduledDate),
      assetId: row.assetId ?? null,
      siteId: row.siteId ?? null,
      inspectorId: row.inspectorId ?? null,
      auditId: row.auditId ?? null
    });
    ['formId', 'scheduledDate', 'assetId', 'siteId', 'inspectorId', 'auditId'].forEach((key) => {
      this.createInspectionForm.get(key)?.updateValueAndValidity({ emitEvent: false });
    });
    this.modal.open(content, { size: 'lg', backdrop: 'static' });
    this.inspectionService.getInspection(row.inspectionId).then((data: any) => {
      const detail = this.extractInspectionPayload(data);
      if (!detail) return;
      this.createInspectionForm.patchValue({
        formId: detail.formId ?? null,
        scheduledDate: this.toDateInputValue(detail.scheduledDate),
        assetId: detail.assetId ?? null,
        siteId: detail.siteId ?? null,
        inspectorId: detail.inspectorId ?? null,
        auditId: detail.auditId ?? null
      }, { emitEvent: false });
    }).catch(() => {
      /* keep list row snapshot */
    });
  }

  getCreateFormError(controlName: string, fieldLabel: string): string {
    return getFormError(this.createInspectionForm.get(controlName), fieldLabel);
  }

  submitCreateInspection(modal: { dismiss: () => void }, saveAsDraft: boolean = false): void {
    if (!this.createInspectionForm.valid) {
      markAllTouched(this.createInspectionForm);
      return;
    }
    const v = this.createInspectionForm.getRawValue();
    const targetStatus: InspectionStatus = saveAsDraft ? 'DRAFT' : 'SCHEDULED';
    const payload: Record<string, unknown> = {
      formId: v.formId,
      scheduledDate: this.formatScheduledDate(v.scheduledDate),
      status: targetStatus
    };
    const selectedForm = this.forms.find((f) => f.formId === v.formId);
    if (selectedForm?.version != null) payload['formVersion'] = selectedForm.version;
    if (v.inspectorId) payload['inspectorId'] = v.inspectorId;
    if (v.assetId) payload['assetId'] = v.assetId;
    if (v.siteId) payload['siteId'] = v.siteId;
    if (v.auditId) payload['auditId'] = v.auditId;

    this.createSubmitting = true;
    if (this.createModalMode === 'edit' && this.editingInspectionId) {
      payload['inspectionId'] = this.editingInspectionId;
      this.inspectionService.updateInspection(payload as Partial<Inspection>).then(() => {
        this.notify.notify('success', saveAsDraft ? 'Inspection draft updated' : 'Inspection updated');
        modal.dismiss();
        this.query();
      }).catch((err) => {
        this.notify.notify('error', err?.message || 'Failed to update inspection');
      }).finally(() => {
        this.createSubmitting = false;
      });
      return;
    }
    const createRequest = saveAsDraft
      ? this.inspectionService.createInspectionDraft(payload as Partial<Inspection>)
      : this.inspectionService.createInspection(payload as Partial<Inspection>);
    createRequest.then((res: any) => {
      const id = res?.inspectionId ?? res?.data?.inspectionId;
       const code = res?.code;
      if (code === '0000') {
        this.notify.notify('success', saveAsDraft ? 'Inspection draft saved' : 'Inspection created');
        modal.dismiss();
        this.query();
      } else if (code === '1111') {
        this.notify.notify('error', `Invalid response: ${res?.message || 'Unknown error'}`);
      }else{
        this.notify.notify('error', `Failed to create inspection: ${res?.message || 'Unknown error'}`);
      }
    }).catch((err) => {
      this.notify.notify('error', err?.message || 'Failed to create inspection');
    }).finally(() => {
      this.createSubmitting = false;
    });
  }

  /** Open inspection in full page (read-only browse); mode is passed via router state (no `view` query param). */
  openView(row: Inspection): void {
    if (!row?.inspectionId) return;
    const lang = this.lang.getLanguage() || 'en';
    this.router.navigate([`/${lang}/home/inspection/${row.inspectionId}`], {
      state: { inspectionListBrowse: true }
    });
  }

  private extractInspectionPayload(data: any): Inspection | null {
    if (!data || typeof data !== 'object') return null;
    const candidates = [data, data.data, data.inspection].filter((x) => x && typeof x === 'object');
    for (const c of candidates) {
      const id = c.inspectionId ?? c.id;
      if (id != null && String(id) !== '') {
        const normalized = this.normalizeInspectionDates(c);
        return { ...normalized, inspectionId: String(id) } as Inspection;
      }
    }
    return null;
  }

  private normalizeInspectionDates(raw: any): any {
    const scheduledDate = raw?.scheduledDate ?? raw?.scheduled_date ?? raw?.scheduleDate ?? raw?.schedule_date;
    const overdueDate = raw?.overdueDate ?? raw?.overdue_date ?? raw?.overDueDate ?? raw?.over_due_date;
    const completedDate = raw?.completedDate ?? raw?.completed_date ?? raw?.completionDate ?? raw?.completion_date;
    return {
      ...raw,
      scheduledDate: scheduledDate ?? raw?.scheduledDate,
      overdueDate: overdueDate ?? raw?.overdueDate,
      completedDate: completedDate ?? raw?.completedDate
    };
  }

  displayScheduledDate(
    value: string | undefined | null,
    style: 'short' | 'medium' = 'short'
  ): string {
    const parsed = this.parseDate(value);

    if (!parsed) return '—';

    return style === 'medium'
      ? this.mediumDateFormatter.format(parsed)
      : this.shortDateFormatter.format(parsed);
  }

  private parseDate(value: string | undefined | null): Date | null {
    if (!value) return null;

    const raw = value.trim();

    // Handle yyyy-MM-ddTHH:mm:ss as LOCAL time
    const match = raw.match(
      /^(\d{4})-(\d{2})-(\d{2})[T\s](\d{2}):(\d{2})(?::(\d{2}))?/
    );

    if (match) {
      const [, y, mo, d, h, mi, s] = match;

      return new Date(
        Number(y),
        Number(mo) - 1,
        Number(d),
        Number(h),
        Number(mi),
        Number(s || 0)
      );
    }

    // Handle plain yyyy-MM-dd
    const dateOnly = raw.match(/^(\d{4})-(\d{2})-(\d{2})$/);

    if (dateOnly) {
      const [, y, mo, d] = dateOnly;

      return new Date(
        Number(y),
        Number(mo) - 1,
        Number(d)
      );
    }

    const dt = new Date(raw);

    return Number.isNaN(dt.getTime()) ? null : dt;
  }

  auditDisplayName(auditId?: string | null): string {
    if (!auditId) return '—';
    const a = this.audits.find((x: any) => x.auditId === auditId);
    return a?.auditName || auditId;
  }

  getSuggestionPartChips(row: Inspection | null | undefined): string[] {
    if (!row) return [];
    const partsField = row.parts as unknown;
    if (Array.isArray(partsField) && partsField.length) {
      const first = partsField[0];
      if (first != null && typeof first === 'object' && !Array.isArray(first)) {
        const head = first as Record<string, unknown>;
        if (head['partId'] != null || head['spareId'] != null) {
          return partsField
            .filter((x): x is Record<string, unknown> => x != null && typeof x === 'object' && !Array.isArray(x))
            .map((rec) => {
              const id = String(rec['partId'] ?? rec['spareId'] ?? '').trim();
              if (!id) return '';
              const qRaw = rec['quantity'] ?? rec['qty'] ?? 1;
              const n = Number(qRaw);
              const q = Number.isFinite(n) && n >= 1 ? Math.floor(n) : 1;
              return q > 1 ? `${id} (×${q})` : id;
            })
            .filter(Boolean);
        }
      }
    }
    const source = row.spareName ?? row.spareId;
    if (source == null) return [];
    if (Array.isArray(source)) {
      return source
        .map((value) => String(value ?? '').trim())
        .filter(Boolean);
    }
    const raw = String(source).trim();
    if (!raw || raw === 'undefined' || raw === 'null') return [];
    if (raw.startsWith('[')) {
      try {
        const parsed = JSON.parse(raw);
        if (Array.isArray(parsed)) {
          return parsed
            .map((value) => String(value ?? '').trim())
            .filter(Boolean);
        }
      } catch {
        // fall through to comma split
      }
    }
    return raw
      .split(',')
      .map((value) => value.trim())
      .filter(Boolean);
  }

  /** Navigate to full inspection detail page (used by Edit). */
  goToInspectionDetail(row: Inspection): void {
    if (!row?.inspectionId) return;
    const lang = this.lang.getLanguage();
    this.router.navigate([`/${lang}/home/inspection/${row.inspectionId}`]);
  }

  /** Same route as full detail; arrow opens for assigned inspector or creator when status is SUBMITTED. */
  edit(row: Inspection): void {
    if (!row?.inspectionId) return;
    const canOpenFromArrow = this.canShowContinueInspectionArrow(row);
    const canOpenFromDraftButton = this.canShowDraftEditButton(row);
    if (!canOpenFromArrow && !canOpenFromDraftButton) return;
    if (!this.isScheduledInspection(row)) {
      this.goToInspectionDetail(row);
      return;
    }
    if (this.startInProgressInspectionId === row.inspectionId) return;
    this.startInProgressInspectionId = row.inspectionId;
    this.inspectionService.setInspectionInProgress(row.inspectionId).then((res: any) => {
      if (res?.code != null && res.code !== '0000') {
        throw new Error(res?.message || 'Failed to start inspection');
      }
      row.status = 'IN_PROGRESS';
      this.goToInspectionDetail(row);
    }).catch((err: any) => {
      this.notify.notify('error', err?.message || 'Failed to start inspection');
    }).finally(() => {
      this.startInProgressInspectionId = null;
    });
  }

  private isScheduledInspection(row: Inspection): boolean {
    return String(row?.status ?? '').toUpperCase() === 'SCHEDULED';
  }

  private isDraftInspection(row: Inspection): boolean {
    return String(row?.status ?? '').toUpperCase() === 'DRAFT';
  }

  private toDateInputValue(value: string | undefined | null): string {
    if (value == null || value === '') return '';
    const raw = String(value).trim();
    if (!raw) return '';
    if (/^\d{4}-\d{2}-\d{2}/.test(raw)) return raw.substring(0, 10);
    const d = new Date(raw);
    if (Number.isNaN(d.getTime())) return '';
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${y}-${m}-${day}`;
  }

  private parseDateAsLocalCalendarDate(value: string | undefined | null): Date | string | null {
    if (value == null || value === '') return null;
    const raw = String(value).trim();
    if (!raw) return null;
    const m = /^(\d{4})-(\d{2})-(\d{2})(?:$|T|\s)/.exec(raw);
    if (m) {
      const y = +m[1];
      const mo = +m[2] - 1;
      const d = +m[3];
      const local = new Date(y, mo, d);
      if (local.getFullYear() === y && local.getMonth() === mo && local.getDate() === d) {
        return local;
      }
      return raw;
    }
    const dt = new Date(raw);
    if (Number.isNaN(dt.getTime())) return raw;
    return dt;
  }

  canEditInspection(row: Inspection): boolean {
    const s = row?.status;
    return s !== 'COMPLETED' && s !== 'CANCELLED';
  }

  canCancelInspection(row: Inspection): boolean {
    const status = this.normalizeInspectionStatus(row?.status);
    const isCancelableStatus =
      status === 'DRAFT' ||
      status === 'SCHEDULED' ||
      status === 'IN_PROGRESS' ||
      status === 'OVERDUE';
    if (!isCancelableStatus) return false;
    return this.isCurrentUserInspector(row) || this.isCurrentUserCreator(row);
  }

  private isCurrentUserCreator(row: Inspection): boolean {
    const mine = this.getCurrentUserId();
    if (!mine) return false;
    const creatorId = this.getRowCreatorId(row);
    if (creatorId == null || creatorId === '') return false;
    return String(creatorId).trim() === mine;
  }

  openCancel(row: Inspection, content: any): void {
    if (!row?.inspectionId) return;
    if (!this.canCancelInspection(row)) return;
    this.cancelling = false;
    this.rowToCancel = row;
    this.modal.open(content, { ariaLabelledBy: 'modal-basic-title', size: 'sm', backdrop: 'static' });
  }

  cancelRow(): void {
    const id = this.rowToCancel?.inspectionId;
    if (!id) return;
    this.cancelling = true;
    this.inspectionService.cancelInspection(id).then(() => {
      this.cancelling = false;
      this.notify.notify('success', 'Inspection cancelled');
      this.rowToCancel = null;
      this.modal.dismissAll();
      this.query();
    }).catch((err) => {
      this.cancelling = false;
      this.notify.notify('error', err?.message || 'Failed to cancel inspection');
      this.modal.dismissAll();
    });
  }

  openDeleteDraft(row: Inspection, content: unknown): void {
    if (!row?.inspectionId || !this.isDraftInspection(row)) return;
    this.deleting = false;
    this.rowToDelete = row;
    this.modal.open(content, { ariaLabelledBy: 'inspection-delete-modal-title', size: 'sm', backdrop: 'static' });
  }

  deleteDraftRow(): void {
    const row = this.rowToDelete;
    if (!row?.inspectionId) return;
    if (!this.isDraftInspection(row)) {
      this.notify.notify('error', 'Only draft inspections can be deleted');
      this.rowToDelete = null;
      this.modal.dismissAll();
      return;
    }
    const id = row.inspectionId;
    this.deleting = true;
    this.inspectionService.deleteInspection(id).then(() => {
      this.deleting = false;
      this.notify.notify('success', 'Inspection deleted');
      this.rowToDelete = null;
      this.modal.dismissAll();
      this.query();
    }).catch((err) => {
      this.deleting = false;
      this.notify.notify('error', err?.message || 'Failed to delete inspection');
      this.modal.dismissAll();
    });
  }

  trackByInspection(_index: number, row: Inspection): string {
    return row.inspectionId ?? _index.toString();
  }

  getStatusClass(status: string): string {
    if (status === 'COMPLETED') return 'inspection-badge-success';
    if (status === 'CANCELLED') return 'inspection-badge-secondary';
    return 'inspection-badge-primary';
  }

  displayStatus(status: string | undefined | null): string {
    if (status == null || status === '') return '—';
    return String(status).replace(/_/g, ' ');
  }

  /** Comma-separated form names from API `formData`, with legacy fallbacks. */
  displayFormNames(row: Inspection): string {
    const formData = Array.isArray(row.formData) ? row.formData : [];
    const names = formData
      .map((f) => (f?.name ?? '').toString().trim())
      .filter((n) => n && n !== 'undefined' && n !== 'null');
    if (names.length) return names.join(', ');

    const legacyName = (row.formName ?? '').toString().trim();
    if (legacyName && legacyName !== 'undefined' && legacyName !== 'null') return legacyName;

    const formIds = Array.isArray(row.formIds) ? row.formIds : [];
    if (formIds.length) return formIds.join(', ');

    const formId = (row.formId ?? '').toString().trim();
    if (formId) return formId;

    return '—';
  }

  private normalizeInspectionStatus(status: string | undefined | null): string {
    const raw = String(status ?? '')
      .toUpperCase()
      .replace(/\s+/g, '')
      .replace(/-/g, '');
    if (raw === 'INPROGRESS') return 'IN_PROGRESS';
    if (raw === 'CANCELED') return 'CANCELLED';
    if (raw === 'SUBMIT') return 'SUBMITTED';
    return raw;
  }

  private loadIncidentTicketLookups(assetId: string): Promise<void> {
    this.incidentTicketPartsLoading = true;
    this.incidentTicketServicesLoading = true;
    return Promise.all([
      this.inspectionService.getAvailableSpares(assetId).then((rows) => {
        const list = Array.isArray(rows) ? rows : [];
        this.incidentTicketAvailableSpares = this.dedupeIncidentTicketByKey(list, (r) => this.getIncidentTicketSpareKey(r));
      }).catch(() => {
        this.incidentTicketAvailableSpares = [];
      }).finally(() => {
        this.incidentTicketPartsLoading = false;
      }),
      this.inspectionService.getVendorServicesByAsset(assetId).then((rows) => {
        const list = Array.isArray(rows) ? rows : [];
        this.incidentTicketServiceTypes = this.dedupeIncidentTicketByKey(list, (r) => this.getIncidentTicketServiceTypeKey(r));
      }).catch(() => {
        this.incidentTicketServiceTypes = [];
      }).finally(() => {
        this.incidentTicketServicesLoading = false;
      }),
    ]).then(() => undefined);
  }

  private extractIncidentTicketCommonFromSource(source: Inspection | null | undefined, rawApiPayload?: any): {
    spareIds: string[];
    partQtys: number[];
    serviceTypeIds: string[];
    spareName?: string;
    serviceTypeName?: string;
  } {
    const src: any = source ?? {};
    const common: any = src?.common ?? src?.commonSuggestion ?? {};
    const rawApi: any = rawApiPayload ?? {};
    const rawRoot: any = rawApi?.data ?? rawApi;
    const rawInspection: any = rawRoot?.inspection ?? rawRoot;
    const hasMeaningfulValue = (value: unknown): boolean => {
      if (value == null) return false;
      if (Array.isArray(value)) return value.length > 0;
      if (typeof value === 'string') {
        const t = value.trim();
        return !!t && t !== '[]' && t !== 'undefined' && t !== 'null';
      }
      return true;
    };
    const pickFirstMeaningful = (...candidates: unknown[]): unknown => {
      for (const candidate of candidates) {
        if (hasMeaningfulValue(candidate)) return candidate;
      }
      return undefined;
    };
    const partsIdRaw = pickFirstMeaningful(
      common?.parts,
      src?.parts,
      src?.spares,
      rawInspection?.parts,
      rawInspection?.spares,
      rawRoot?.parts,
      rawRoot?.spares
    );
    const partsQtyRaw = pickFirstMeaningful(
      common?.partsQty,
      src?.partsQty,
      rawInspection?.partsQty,
      rawRoot?.partsQty
    );
    const spareIdRaw =
      pickFirstMeaningful(
        common?.spareId,
        common?.spareIds,
        common?.availableSpare,
        src?.spareId,
        src?.spareIds,
        src?.availableSpare,
        src?.spare,
        rawInspection?.spareId,
        rawInspection?.spareIds,
        rawInspection?.availableSpare,
        rawInspection?.spare,
        rawRoot?.spareId,
        rawRoot?.spareIds
      );
    const serviceTypeIdRaw =
      common?.serviceTypeId ??
      common?.serviceId ??
      src?.serviceTypeId ??
      src?.serviceId ??
      src?.serviceType ??
      rawInspection?.serviceTypeId ??
      rawInspection?.serviceId ??
      rawInspection?.serviceType ??
      rawRoot?.serviceTypeId ??
      undefined;
    const fromObjects = this.parseIncidentTicketPartsAsObjects(partsIdRaw);
    let spareIds: string[];
    let partQtys: number[];
    if (fromObjects.spareIds.length) {
      spareIds = fromObjects.spareIds;
      partQtys = fromObjects.partQtys;
    } else {
      const fromParts = this.parseIncidentTicketSpareIds(partsIdRaw);
      spareIds = fromParts.length ? fromParts : this.parseIncidentTicketSpareIds(spareIdRaw);
      partQtys = this.parseIncidentTicketPartsQty(partsQtyRaw, spareIds.length);
    }
    const serviceTypeIds = this.parseIncidentTicketServiceTypeIds(serviceTypeIdRaw);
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

  private parseIncidentTicketPartsQty(raw: unknown, len: number): number[] {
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
          else return one();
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

  private parseIncidentTicketSpareIds(raw: unknown): string[] {
    const normalizePartToken = (value: unknown): string => {
      if (value != null && typeof value === 'object' && !Array.isArray(value)) {
        const rec = value as Record<string, unknown>;
        const objectToken =
          rec['partId'] ??
          rec['spareId'] ??
          rec['availableSpare'] ??
          rec['id'] ??
          rec['partNumber'] ??
          '';
        const objectText = String(objectToken ?? '').trim();
        if (objectText && objectText !== 'undefined' && objectText !== 'null') {
          return objectText;
        }
      }
      const token = String(value ?? '').trim();
      if (!token || token === 'undefined' || token === 'null') return '';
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
        /* plain string */
      }
    }
    if (asText.includes(',')) {
      return asText
        .split(',')
        .map((value) => normalizePartToken(value))
        .filter((value) => value && value !== 'undefined' && value !== 'null');
    }
    const normalized = normalizePartToken(asText);
    return normalized ? [normalized] : [];
  }

  private parseIncidentTicketServiceTypeIds(raw: unknown): string[] {
    if (raw == null) return [];
    if (Array.isArray(raw)) {
      const out: string[] = [];
      for (const entry of raw) {
        const resolved = this.parseIncidentTicketServiceTypeIds(entry);
        resolved.forEach((id) => {
          if (!out.some((x) => this.normalizeIncidentTicketLookupKey(x) === this.normalizeIncidentTicketLookupKey(id))) {
            out.push(id);
          }
        });
      }
      return out;
    }
    if (typeof raw === 'object') {
      const rec = raw as Record<string, unknown>;
      const fromObject =
        rec['serviceTypeId'] ??
        rec['serviceId'] ??
        rec['id'] ??
        rec['serviceType'] ??
        undefined;
      return this.parseIncidentTicketServiceTypeIds(fromObject);
    }
    const text = String(raw).trim();
    if (!text || text === 'undefined' || text === 'null') return [];
    if (text.startsWith('[')) {
      try {
        const parsed = JSON.parse(text);
        return this.parseIncidentTicketServiceTypeIds(parsed);
      } catch {
        // continue with plain fallback
      }
    }
    if (text.includes(',')) {
      return text
        .split(',')
        .map((p) => p.trim())
        .filter((p) => !!p && p !== 'undefined' && p !== 'null');
    }
    return [text];
  }

  private parseIncidentTicketPartsAsObjects(partsRaw: unknown): { spareIds: string[]; partQtys: number[] } {
    if (!Array.isArray(partsRaw) || partsRaw.length === 0) {
      return { spareIds: [], partQtys: [] };
    }
    const first = partsRaw[0];
    if (first == null || typeof first !== 'object' || Array.isArray(first)) {
      return { spareIds: [], partQtys: [] };
    }
    const fo = first as Record<string, unknown>;
    if (
      fo['partId'] == null &&
      fo['spareId'] == null &&
      fo['availableSpare'] == null &&
      fo['id'] == null &&
      fo['partNumber'] == null
    ) {
      return { spareIds: [], partQtys: [] };
    }
    const spareIds: string[] = [];
    const partQtys: number[] = [];
    for (const item of partsRaw) {
      if (item == null || typeof item !== 'object' || Array.isArray(item)) continue;
      const rec = item as Record<string, unknown>;
      const id = String(
        rec['partId'] ??
        rec['spareId'] ??
        rec['availableSpare'] ??
        rec['id'] ??
        rec['partNumber'] ??
        ''
      ).trim();
      if (!id || id === 'undefined' || id === 'null') continue;
      const qRaw = rec['quantity'] ?? rec['qty'] ?? 1;
      const n = Number(qRaw);
      const q = Number.isFinite(n) && n >= 1 ? Math.min(999999, Math.floor(n)) : 1;
      spareIds.push(id);
      partQtys.push(q);
    }
    return { spareIds, partQtys };
  }

  private newIncidentTicketPartRowId(): string {
    this.incidentTicketPartRowSeq += 1;
    return `itr_${this.incidentTicketPartRowSeq}`;
  }

  private createEmptyIncidentTicketPartRow(): IncidentTicketPartRow {
    return { rowId: this.newIncidentTicketPartRowId(), spareId: '', qty: 1 };
  }

  addIncidentTicketPartRow(): void {
    this.incidentTicketPartRows = [...this.incidentTicketPartRows, this.createEmptyIncidentTicketPartRow()];
  }

  removeIncidentTicketPartRow(rowId: string): void {
    if (this.incidentTicketPartRows.length <= 1) {
      this.incidentTicketPartRows = [this.createEmptyIncidentTicketPartRow()];
      return;
    }
    this.incidentTicketPartRows = this.incidentTicketPartRows.filter((r) => r.rowId !== rowId);
  }

  setIncidentTicketRowSpare(rowId: string, spareId: string | undefined): void {
    const resolved = this.resolveIncidentTicketSpareId(spareId);
    const v = resolved != null ? String(resolved).trim() : (spareId != null ? String(spareId).trim() : '');
    const cleaned = v === 'undefined' || v === 'null' ? '' : v;
    this.incidentTicketPartRows = this.incidentTicketPartRows.map((r) =>
      r.rowId === rowId
        ? { ...r, spareId: cleaned, qty: this.clampIncidentTicketRowQtyForSpare(r.qty, cleaned) }
        : r
    );
  }

  setIncidentTicketRowQty(rowId: string, raw: string | number | null | undefined): void {
    const qty = this.normalizeIncidentTicketQty(raw);
    this.incidentTicketPartRows = this.incidentTicketPartRows.map((r) =>
      r.rowId === rowId
        ? { ...r, qty: this.clampIncidentTicketRowQtyForSpare(qty, r.spareId) }
        : r
    );
  }

  trackByIncidentTicketPartRow(_index: number, row: IncidentTicketPartRow): string {
    return row.rowId;
  }

  setIncidentTicketServiceTypes(serviceTypeIds: unknown): void {
    const values = Array.isArray(serviceTypeIds) ? serviceTypeIds : [serviceTypeIds];
    const out: string[] = [];
    values.forEach((id) => {
      const cleaned = this.resolveIncidentTicketServiceTypeId(id)?.trim() ?? '';
      if (!cleaned) return;
      const key = this.normalizeIncidentTicketLookupKey(cleaned);
      if (!out.some((x) => this.normalizeIncidentTicketLookupKey(x) === key)) {
        out.push(cleaned);
      }
    });
    this.incidentTicketServiceTypeIds = out;
  }

  getIncidentTicketServiceTypeLabelById(serviceTypeId: string): string {
    const normalized = this.normalizeIncidentTicketLookupKey(serviceTypeId);
    const match = this.incidentTicketServiceTypes.find(
      (s) => this.normalizeIncidentTicketLookupKey(this.getIncidentTicketServiceTypeKey(s)) === normalized
    );
    return match ? this.getIncidentTicketServiceTypeLabel(match) : serviceTypeId;
  }

  toggleIncidentTicketServiceTypeDropdown(): void {
    this.incidentTicketServiceTypeDropdownOpen = !this.incidentTicketServiceTypeDropdownOpen;
  }

  closeIncidentTicketServiceTypeDropdown(): void {
    this.incidentTicketServiceTypeDropdownOpen = false;
  }

  onIncidentTicketServiceTypeOptionChange(serviceTypeId: string, checked: boolean): void {
    const normalized = this.cleanIncidentTicketLookupValue(serviceTypeId);
    if (!normalized) return;
    const selected = [...this.incidentTicketServiceTypeIds];
    const selectedIndex = selected.findIndex(
      (id) => this.normalizeIncidentTicketLookupKey(id) === this.normalizeIncidentTicketLookupKey(normalized)
    );
    if (checked && selectedIndex < 0) {
      selected.push(normalized);
    } else if (!checked && selectedIndex >= 0) {
      selected.splice(selectedIndex, 1);
    }
    this.setIncidentTicketServiceTypes(selected);
  }

  removeIncidentTicketServiceType(serviceTypeId: string, event?: Event): void {
    event?.stopPropagation();
    const normalized = this.normalizeIncidentTicketLookupKey(serviceTypeId);
    if (!normalized) return;
    const next = this.incidentTicketServiceTypeIds.filter(
      (id) => this.normalizeIncidentTicketLookupKey(id) !== normalized
    );
    this.setIncidentTicketServiceTypes(next);
  }

  isIncidentTicketServiceTypeIdSelected(serviceTypeId: string): boolean {
    const candidate = this.normalizeIncidentTicketLookupKey(serviceTypeId);
    if (!candidate) return false;
    return this.incidentTicketServiceTypeIds.some(
      (id) => this.normalizeIncidentTicketLookupKey(id) === candidate
    );
  }

  @HostListener('document:click', ['$event'])
  onInspectionListDocumentClick(event: Event): void {
    const target = event.target as HTMLElement | null;
    if (!target?.closest('.inspection-ticket-service-type-multiselect')) {
      this.closeIncidentTicketServiceTypeDropdown();
    }
  }

  getIncidentTicketSpareLabel(spare: any): string {
    return (
      this.cleanIncidentTicketLookupValue(spare?.partName) ||
      this.cleanIncidentTicketLookupValue(spare?.spareName) ||
      this.cleanIncidentTicketLookupValue(spare?.name) ||
      this.cleanIncidentTicketLookupValue(spare?.partNumber) ||
      'Part'
    );
  }

  private getIncidentTicketSpareKey(spare: any): string {
    return this.cleanIncidentTicketLookupValue(
      spare?.partId ?? spare?.spareId ?? spare?.availableSpare ?? spare?.id ?? spare?.partNumber ?? spare?.partName
    );
  }

  getIncidentTicketSpareOptionValue(spare: any): string {
    return this.getIncidentTicketSpareKey(spare);
  }

  getIncidentTicketSpareOptionsForSuggestion(): any[] {
    return this.dedupeIncidentTicketByKey(
      [...this.incidentTicketInspectionSpares, ...this.incidentTicketAvailableSpares],
      (row) => this.getIncidentTicketSpareKey(row)
    );
  }

  getIncidentTicketSpareOptions(): any[] {
    return this.getIncidentTicketSpareOptionsForSuggestion()
      .filter((spare) => !!this.getIncidentTicketSpareOptionValue(spare));
  }

  /** True while initial spare/service lookups run for the ticket modal. */
  get isIncidentTicketPartsServicesLoading(): boolean {
    return this.incidentTicketPartsLoading || this.incidentTicketServicesLoading;
  }

  /** Part rows with a spare selected (public for template). */
  getIncidentTicketModalPartPairs(): { spareId: string; qty: number }[] {
    return this.getIncidentTicketPartsPairsFromRows();
  }

  getIncidentTicketSpareLabelForId(spareId: string): string {
    const normalized = this.normalizeIncidentTicketLookupKey(spareId);
    if (!normalized) return spareId;
    const merged = this.getIncidentTicketSpareOptionsForSuggestion();
    const match = merged.find(
      (s) => this.normalizeIncidentTicketLookupKey(this.getIncidentTicketSpareOptionValue(s)) === normalized
    );
    return match ? this.getIncidentTicketSpareLabel(match) : spareId;
  }

  getIncidentTicketServiceTypeLabelForDisplay(serviceTypeId: string): string {
    const normalized = this.normalizeIncidentTicketLookupKey(serviceTypeId);
    if (!normalized) return serviceTypeId;
    const merged = this.getIncidentTicketServiceTypeOptionsForSuggestion();
    const match = merged.find(
      (s) =>
        this.normalizeIncidentTicketLookupKey(this.getIncidentTicketServiceTypeOptionValue(s)) === normalized
    );
    return match ? this.getIncidentTicketServiceTypeLabel(match) : serviceTypeId;
  }

  /**
   * Create-ticket parts rows: hide a spare in other rows when it is already selected.
   * Current row's value stays listed; remove row or change selection frees it elsewhere.
   */
  shouldShowSpareInIncidentTicketRow(rowId: string, spare: any): boolean {
    const spareKey = this.getIncidentTicketSpareOptionValue(spare);
    if (!spareKey) return false;
    const normalized = this.normalizeIncidentTicketLookupKey(spareKey);
    if (!normalized) return false;
    const row = this.incidentTicketPartRows.find((r) => r.rowId === rowId);
    const selectedHere = this.normalizeIncidentTicketLookupKey(row?.spareId);
    if (selectedHere === normalized) return true;
    return !this.incidentTicketPartRows.some(
      (r) =>
        r.rowId !== rowId &&
        this.normalizeIncidentTicketLookupKey(r.spareId) === normalized
    );
  }

  getIncidentTicketServiceTypeLabel(serviceType: any): string {
    return (
      this.cleanIncidentTicketLookupValue(serviceType?.serviceName) ||
      this.cleanIncidentTicketLookupValue(serviceType?.serviceType) ||
      this.cleanIncidentTicketLookupValue(serviceType?.serviceTypeName) ||
      this.cleanIncidentTicketLookupValue(serviceType?.description) ||
      this.cleanIncidentTicketLookupValue(serviceType?.name) ||
      this.cleanIncidentTicketLookupValue(serviceType?.serviceId) ||
      'Service'
    );
  }

  private getIncidentTicketServiceTypeKey(serviceType: any): string {
    return this.cleanIncidentTicketLookupValue(
      serviceType?.serviceTypeId ?? serviceType?.serviceId ?? serviceType?.id ?? serviceType?.serviceType
    );
  }

  getIncidentTicketServiceTypeOptionValue(serviceType: any): string {
    return this.getIncidentTicketServiceTypeKey(serviceType);
  }

  getIncidentTicketServiceTypeOptionsForSuggestion(): any[] {
    return this.dedupeIncidentTicketByKey(
      [...this.incidentTicketInspectionServiceTypes, ...this.incidentTicketServiceTypes],
      (row) => this.getIncidentTicketServiceTypeKey(row)
    );
  }

  private normalizeIncidentTicketLookupKey(value: unknown): string {
    return this.cleanIncidentTicketLookupValue(value).toUpperCase();
  }

  private resolveIncidentTicketSpareId(value: unknown): string | undefined {
    const raw = this.cleanIncidentTicketLookupValue(value);
    if (!raw) return undefined;
    const normalizedRaw = this.normalizeIncidentTicketLookupKey(raw);
    const allSpares = this.getIncidentTicketSpareOptionsForSuggestion();
    const byId = allSpares.find(
      (s) => this.normalizeIncidentTicketLookupKey(this.getIncidentTicketSpareKey(s)) === normalizedRaw
    );
    if (byId) return this.getIncidentTicketSpareKey(byId);
    const byLabel = allSpares.find(
      (s) => this.normalizeIncidentTicketLookupKey(this.getIncidentTicketSpareLabel(s)) === normalizedRaw
    );
    if (byLabel) return this.getIncidentTicketSpareKey(byLabel);
    return raw;
  }

  private resolveIncidentTicketServiceTypeId(value: unknown): string | undefined {
    const raw = this.cleanIncidentTicketLookupValue(value);
    if (!raw) return undefined;
    const normalizedRaw = this.normalizeIncidentTicketLookupKey(raw);
    const byId = this.incidentTicketServiceTypes.find(
      (s) => this.normalizeIncidentTicketLookupKey(this.getIncidentTicketServiceTypeKey(s)) === normalizedRaw
    );
    if (byId) return this.getIncidentTicketServiceTypeKey(byId);
    const byLegacyTypeKey = this.incidentTicketServiceTypes.find(
      (s) => this.normalizeIncidentTicketLookupKey(String(s?.serviceType ?? '').trim()) === normalizedRaw
    );
    if (byLegacyTypeKey) return this.getIncidentTicketServiceTypeKey(byLegacyTypeKey);
    const byLabel = this.incidentTicketServiceTypes.find(
      (s) => this.normalizeIncidentTicketLookupKey(this.getIncidentTicketServiceTypeLabel(s)) === normalizedRaw
    );
    if (byLabel) return this.getIncidentTicketServiceTypeKey(byLabel);
    return raw;
  }

  private dedupeIncidentTicketByKey<T>(rows: T[], getKey: (row: T) => string): T[] {
    const seen = new Set<string>();
    const out: T[] = [];
    rows.forEach((row) => {
      const key = this.cleanIncidentTicketLookupValue(getKey(row));
      if (!key) return;
      if (seen.has(key)) return;
      seen.add(key);
      out.push(row);
    });
    return out;
  }

  private getIncidentTicketPartsPairsFromRows(): { spareId: string; qty: number }[] {
    return this.incidentTicketPartRows
      .map((r) => {
        const spareId = this.cleanIncidentTicketLookupValue(r.spareId);
        if (!spareId) return null;
        const qty = r.qty != null && r.qty >= 1 ? Math.min(999999, Math.floor(r.qty)) : 1;
        return { spareId, qty };
      })
      .filter((p): p is { spareId: string; qty: number } => !!p);
  }

  private displayIncidentTicketServiceTypeIds(): string[] {
    return this.incidentTicketServiceTypeIds
      .map((id) => this.cleanIncidentTicketLookupValue(id))
      .filter((id) => !!id);
  }

  getIncidentTicketPartAvailableQtyById(partId: string): number | null {
    const normalizedSelected = this.normalizeIncidentTicketLookupKey(partId);
    if (!normalizedSelected) return null;
    const match = this.incidentTicketAvailableSpares.find(
      (s) => this.normalizeIncidentTicketLookupKey(this.getIncidentTicketSpareKey(s)) === normalizedSelected
    );
    if (!match) return null;
    const rawQty = match?.partQuantity ?? match?.availableQty ?? match?.quantity;
    const parsed = Number(rawQty);
    return Number.isFinite(parsed) && parsed >= 0 ? Math.floor(parsed) : null;
  }

  getIncidentTicketPartQtyInputMin(partId: string): number {
    const available = this.getIncidentTicketPartAvailableQtyById(partId);
    return available == null ? 1 : 0;
  }

  isIncidentTicketPartQtyInvalid(row: IncidentTicketPartRow): boolean {
    const spareId = String(row?.spareId ?? '').trim();
    if (!spareId || spareId === 'undefined' || spareId === 'null') return false;
    const available = this.getIncidentTicketRowAvailableQty(spareId);
    if (available == null) return false;
    const normalizedQty = row.qty != null && row.qty >= 0 ? Math.min(999999, Math.floor(row.qty)) : 0;
    return normalizedQty > available;
  }

  getIncidentTicketPartQtyError(row: IncidentTicketPartRow): string | null {
    if (!this.isIncidentTicketPartQtyInvalid(row)) return null;
    const spareId = String(row?.spareId ?? '').trim();
    const available = this.getIncidentTicketRowAvailableQty(spareId);
    if (available == null) return null;
    return `Qty cannot exceed available parts (${available}).`;
  }

  private normalizeIncidentTicketQty(raw: string | number | null | undefined): number {
    const n = typeof raw === 'number' ? raw : Number(String(raw ?? '').trim());
    return Number.isFinite(n) && n >= 1 ? Math.min(999999, Math.floor(n)) : 1;
  }

  private getIncidentTicketRowAvailableQty(spareId: string): number | null {
    const available = this.getIncidentTicketPartAvailableQtyById(spareId);
    if (available == null) return null;
    return available >= 0 ? available : null;
  }

  private clampIncidentTicketRowQtyForSpare(qty: number, spareId: string): number {
    const normalizedQty = qty != null && qty >= 1 ? Math.min(999999, Math.floor(qty)) : 1;
    return normalizedQty;
  }

  private validateIncidentTicketPartQtyLimits(showToast: boolean): boolean {
    for (const row of this.incidentTicketPartRows) {
      const spareId = String(row.spareId ?? '').trim();
      if (!spareId || spareId === 'undefined' || spareId === 'null') continue;
      const available = this.getIncidentTicketRowAvailableQty(spareId);
      if (available == null) continue;
      const normalizedQty = row.qty != null && row.qty >= 1 ? Math.min(999999, Math.floor(row.qty)) : 1;
      if (normalizedQty <= available) continue;
      if (showToast) {
        this.notify.notify('error', 'Please check all fields and fix validation errors.');
      }
      return false;
    }
    return true;
  }

  private ensureIncidentTicketSelectionOptions(): void {
    const pairs = this.getIncidentTicketPartsPairsFromRows();
    pairs.forEach(({ spareId }) => {
      const normalizedSpareId = this.normalizeIncidentTicketLookupKey(spareId);
      if (
        !this.incidentTicketAvailableSpares.some(
          (s) => this.normalizeIncidentTicketLookupKey(this.getIncidentTicketSpareKey(s)) === normalizedSpareId
        )
      ) {
        this.incidentTicketAvailableSpares = [
          ...this.incidentTicketAvailableSpares,
          { spareId, partName: spareId }
        ];
      }
    });
    this.incidentTicketServiceTypeIds.forEach((serviceTypeId) => {
      const normalizedServiceTypeId = this.normalizeIncidentTicketLookupKey(serviceTypeId);
      if (
        serviceTypeId &&
        !this.incidentTicketServiceTypes.some(
          (s) => this.normalizeIncidentTicketLookupKey(this.getIncidentTicketServiceTypeKey(s)) === normalizedServiceTypeId
        )
      ) {
        this.incidentTicketServiceTypes = [
          ...this.incidentTicketServiceTypes,
          { serviceTypeId, serviceName: this.incidentTicketCommonServiceTypeName || serviceTypeId }
        ];
      }
    });
  }

  private cleanIncidentTicketLookupValue(value: unknown): string {
    const raw = value != null ? String(value).trim() : '';
    if (!raw || raw === 'undefined' || raw === 'null') return '';
    return raw;
  }

  private getRowCreatorId(row: Inspection): string | null {
    const raw = row as unknown as {
      createdById?: string | number;
      CreatedById?: string | number;
      createdBy?: string | number;
      created_by?: string | number;
    };
    const id = raw.createdById ?? raw.CreatedById ?? raw.createdBy ?? raw.created_by;
    if (id == null) return null;
    const text = String(id).trim();
    return text !== '' ? text : null;
  }
  private getTodayDate(): string {
  return new Date().toISOString().split('T')[0];
  }

  private getThirtyDaysBeforeDate(): string {
  const date = new Date();
  date.setDate(date.getDate() + 30);
  return date.toISOString().split('T')[0];
}

private formatScheduledDate(value: string): string {
  if (!value) return value;

  // For date-only input, append current local time
  const now = new Date();

  const hh = String(now.getHours()).padStart(2, '0');
  const mm = String(now.getMinutes()).padStart(2, '0');
  const ss = String(now.getSeconds()).padStart(2, '0');

  return `${value} ${hh}:${mm}:${ss}`;
}
}
