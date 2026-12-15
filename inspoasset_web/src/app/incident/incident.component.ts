import { Component, HostListener, OnInit } from '@angular/core';
import { AuthService } from '../services/auth.service';
import { AbstractControl, FormBuilder, Validators, FormControl, FormGroup, ValidationErrors } from '@angular/forms';
import { formValidAndTouched as formValidAndTouchedUtil } from '../utils/form.utils';
import { Router, ActivatedRoute } from '@angular/router';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { LangService } from '../lang.service';
import { NotifierService } from 'angular-notifier';
import { InspectionService } from '../services/inspection.service';
import {
  INCIDENT_TYPE_OPTIONS,
  INCIDENT_TYPE_SCHEDULED,
  formatIncidentTypeLabel,
  mapIncidentStatusSummaryToCount,
  // canCreateInspectionForIncident,
  isNonScheduledIncidentType,
  isScheduledIncidentType,
  normalizeIncidentType
} from './incident-type.util';
import cronstrue from 'cronstrue';
type IncidentAttachmentCategory = 'video' | 'audio' | 'image' | 'file';

export interface IncidentFormAttachment {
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
export interface UserDto {
  userId: string;
  username: string;
}
@Component({
  selector: 'app-incident',
  templateUrl: './incident.component.html',
  styleUrls: ['./incident.component.scss']
})
export class IncidentComponent implements OnInit {
  roleId = null;
  role: any;
  user: any;
  public incidentform!: FormGroup;
 userData: any = JSON.parse(localStorage.getItem('astarax_user') || '{}');

rolename: string = this.userData?.roleName || '';
  /** Same source as inspection-list create-ticket popup (`listValues` → assignedTo). */
 public technicians: UserDto[] = [];
  attachments: IncidentFormAttachment[] = [];
  attachmentUploading = false;
  Incident: any[] = [];
  count: any = null;
  editMode = false;
  selectedData: any = {};
  langRoute = 'en';
  assets: any[] = [];
  incidentPartRows: Array<{ rowId: string; spareId: string; qty: number }> = [];
  incidentPartRowSeq = 0;
  incidentAvailableSpares: any[] = [];
  incidentServiceTypes: any[] = [];
  incidentServiceTypeIds: string[] = [];
  incidentServiceTypeDropdownOpen = false;
  incidentFormsByAsset: Array<{ formId: string; name: string }> = [];
  incidentFormsLoading = false;
  readonly incidentTypeOptions = INCIDENT_TYPE_OPTIONS;
  readonly frequencyOptions = [
    { value: 'DAILY', label: 'Daily' },
    { value: 'WEEKLY', label: 'Weekly' },
    { value: 'MONTHLY', label: 'Monthly' },
    { value: 'QUARTERLY', label: 'Quarterly' },
    { value: 'YEARLY', label: 'Yearly' }
  ];
  /** Min date for preventive start date on create (same as inspection-schedule-list). */
  readonly todayMinDateForIncidentInput = this.buildTodayDateInputValue();
  readonly attachmentAccept =
    'image/*,video/*,audio/*,.pdf,.doc,.docx,.xls,.xlsx,.ppt,.pptx,.txt,.csv,.zip,.rar,.7z';
  readonly attachmentHint =
    'Images & files: 20 MB max. Audio: 20 MB max. Video: 100 MB max.';
  private readonly attachmentMaxBytesByCategory: Record<IncidentAttachmentCategory, number> = {
    video: 100 * 1024 * 1024,
    audio: 20 * 1024 * 1024,
    image: 20 * 1024 * 1024,
    file: 20 * 1024 * 1024
  };
  private readonly attachmentExtensionsByCategory: Record<IncidentAttachmentCategory, readonly string[]> = {
    video: ['mp4', 'mov', 'avi', 'wmv', 'webm', 'mkv', 'm4v', 'mpeg', 'mpg', '3gp'],
    audio: ['mp3', 'wav', 'm4a', 'aac', 'ogg', 'flac', 'wma', 'opus', 'amr'],
    image: ['png', 'jpg', 'jpeg', 'gif', 'webp', 'bmp', 'heic', 'heif', 'tif', 'tiff', 'svg'],
    file: ['pdf', 'doc', 'docx', 'xls', 'xlsx', 'ppt', 'pptx', 'txt', 'csv', 'zip', 'rar', '7z', 'rtf', 'odt', 'ods']
  };

filteredData: any[] = [];
/** List filter: From = 30 days ago, To = today. */
startDate = this.getDateStringDaysAgo(30);
endDate = this.getTodayString();
statusFilter: string = '';
searchText = '';
currentPage = 1;
pageSize = 10;
totalItems = 0;
  rowToDelete: any = null;
  deleting = false;
  /** Status value before a blocked Closed selection (edit popup). */
  private incidentStatusSnapshot: string | null = null;
  /** Incident id while `inspection/from-incident` is in flight (list row button). */
  // creatingInspectionRowId: string | null = null;

  readonly issueMaxLength = 500;
  readonly noteMaxLength = 300;


// Add to class properties (replace frequencyOptions with these):
readonly cronPresets = [
  { label: 'Every day',        expr: '0 0 0 * * *'   },
  { label: 'Every week',       expr: '0 0 0 * * MON' },
  { label: 'Every month',      expr: '0 0 0 1 * *'   },
  { label: 'Every quarterly',  expr: '0 0 0 1 */3 *' },
  { label: 'Every year',       expr: '0 0 0 1 1 *'   },
  { label: 'Custom',           expr: ''              }
];

selectedCronPreset = '';
cronDescription   = '';
cronError         = '';

// Cron part fields (minute, hour, dayMonth, month, dayWeek)
cronParts = { second: '0', minute: '0', hour: '0', dayMonth: '*', month: '*', dayWeek: '*' };
  constructor(
    private formBuilder: FormBuilder,
    private auth: AuthService,
    private inspectionService: InspectionService,
    private router: Router,
    private route: ActivatedRoute,
    private lang: LangService,
    private notify: NotifierService,
    private modal: NgbModal
  ) {}

  ngOnInit(): void {
    this.route.params.subscribe((params: any) => {
      const l = params['language'];
      if (l) this.langRoute = l;
      this.lang.changeLang(l);
      this.langRoute = this.lang.getLanguage();
    });

    this.incidentform = this.formBuilder.group({
      incidentType: [null, [Validators.required]],
      assetId: [null, [Validators.required]],
      frequency: [null],
      startDate: [''],
      cronExpression:   [''],
      formIds: [[] as string[]],
      assignTo: [null, [Validators.required]],
      priority: ['medium', [Validators.required]],
      issue: ['', [Validators.required, Validators.maxLength(this.issueMaxLength)]],
      note: ['', [Validators.maxLength(this.noteMaxLength)]],
      status: [null]
    });
    this.resetIncidentPartsAndServices();
    this.incidentform.get('incidentType')?.valueChanges.subscribe(() => {
      if (this.editMode) return;
      this.onIncidentTypeChanged();
    });
    this.incidentform.get('assetId')?.valueChanges.subscribe((assetId) => {
      if (this.editMode) return;
      this.onIncidentAssetChanged(assetId);
    });

    if (this.auth.get_loginstatus()) {
      const d = localStorage.getItem('astarax_user');
      const r = localStorage.getItem('asatrax_role');
      if (d !== null && r !== null) {
        this.user = JSON.parse(d);
        this.role = JSON.parse(r);
        this.rolename =
          localStorage.getItem('asatrax_rolename')?.trim() ||
          this.role?.roleName ||
          this.user?.roleName ||
          this.rolename;
      }
    }

    this.loadIncidentMasterData();
    this.queryIncident();
    this.queryasset();
  }

  get showPreventiveFields(): boolean {
    return isScheduledIncidentType(this.incidentform?.get('incidentType')?.value);
  }

  formatIncidentTypeLabel = formatIncidentTypeLabel;
  isScheduledIncidentType = isScheduledIncidentType;
  isNonScheduledIncidentType = isNonScheduledIncidentType;

  /** Date column: non-scheduled uses `createdOn`; scheduled uses `startDate`. */
  displayIncidentDate(item: any): string {
    const raw = isNonScheduledIncidentType(item?.incidentType)
      ? item?.createdOn
      : (item?.startDate ?? item?.scheduleDetails?.startDate);
    const formatted = this.toIncidentDateInputValue(raw);
    return formatted || '—';
  }

  get isTechnician(): boolean {
    return this.normalizeRoleName(this.rolename).toUpperCase() === 'TECHNICIAN';
  }

  /** Technician edit popup: only status may be changed. */
  get isTechnicianStatusOnlyEdit(): boolean {
    return this.editMode && this.isTechnician;
  }

  private loadIncidentMasterData(): void {
    this.auth.queryService('technician/list', {}).then((data: any) => {
      this.technicians = data;
    })
  }

  public saveForm(): void {
    this.updatePreventiveFieldValidators();
    if (!this.incidentform?.valid) {
      Object.keys(this.incidentform.controls).forEach(field => {
        const control = this.incidentform.get(field);
        if (control instanceof FormControl) {
          control.markAsTouched({ onlySelf: true });
        }
      });
      return;
    }
    if (this.hasAttachmentUploadingInProgress) {
      this.notify.notify('warning', 'Please wait — file upload in progress.');
      return;
    }
    if (this.incidentform.valid) {
      const formData = new FormData();
      const data =  this.incidentform.getRawValue();
      const assignee = this.technicians?.find((v: any) => v.userId === data.assignTo);
      data.assignedName = assignee ? `${assignee.username || ''} `.trim() : '';
      data.incidentType = this.normalizeIncidentType(data.incidentType);
      data.formIds = Array.isArray(data.formIds)
        ? data.formIds.map((id: string) => this.cleanLookupValue(id)).filter((id: string) => !!id)
        : [];
      delete data.frequency;
      if (data.incidentType !== INCIDENT_TYPE_SCHEDULED) {
        data.startDate = null;
        data.cronExpression = null;
      } else {
        data.startDate = this.toIncidentDateInputValue(data.startDate) || null;
      }
      if (!data.status) {
        data.status = 'NEW';
      }
      data.source = 'MANUAL';
      if (!this.editMode) {
        data.parts = [];
      }
      if (data.startDate) {
        data.startDate = this.getTodayDateTimeString(data.startDate);
      }

      if (!this.editMode) {
        data.images = this.buildAttachmentPayload();
          data.files=this.buildAttachmentPayload();
        console.log('UploadIncident payload (incident):', data);
        formData.append('incident', new Blob([JSON.stringify(data)], { type: 'application/json' }));
        this.auth.UPLOAD('UploadIncident', formData).then((res: any) => {
          const apiMessage = this.getIncidentErrorMessage(res, 'Create failed');
          if (this.isIncidentApiSuccess(res)) {
            this.notify.notify('success', apiMessage || 'Incident created');
            this.closeModal();
            this.queryIncident();
          } else {
            this.notify.notify('error', apiMessage);
            this.incidentform.reset();
            this.closeModal();
          }
        }).catch(() => this.notify.notify('error', 'Error creating incident'));
      } else {
        const pendingStatus = this.incidentform.getRawValue().status;
        if (
          String(pendingStatus ?? '').trim().toLowerCase() === 'closed' &&
          !this.canSelectIncidentClosedStatus()
        ) {
          this.notify.notify('warning', 'Inspection is not Completed');
          return;
        }
        let datas: any;
        if (this.isTechnician) {
          datas = {
            ...this.selectedData,
            incidentId: this.selectedData.incidentId,
            status: this.incidentform.getRawValue().status
          };
        } else {
          datas = this.incidentform.getRawValue();
          datas.incidentId = this.selectedData.incidentId;
          datas.images = this.buildAttachmentPayload();
          datas.files=this.buildAttachmentPayload();
          delete datas.frequency;
          if (this.isIncidentSourceInspection(this.selectedData?.source)) {
            const partPairs = this.getIncidentPartsPairsFromRows();
            datas.parts = partPairs.map((p) => ({ partId: p.spareId, quantity: p.qty }));
            const serviceTypeIds = this.displayIncidentServiceTypeIds();
            if (serviceTypeIds.length) {
              datas.serviceTypeId = serviceTypeIds;
            }
          }
        }
        if (datas.startDate) {
          datas.startDate = this.getTodayDateTimeString(datas.startDate);
        }
        this.auth.updateService('incident', datas).then((res: any) => {
          if (res.code === '1111') {
            this.notify.notify('error', res.message);
            this.incidentform.reset();
            this.closeModal();
          }
          if (this.isIncidentApiSuccess(res)) {
            this.notify.notify('success', 'Incident updated');
            this.closeModal();
            this.queryIncident();
          } else {
            this.notify.notify('error', this.getIncidentErrorMessage(res, 'Update failed'));
            this.incidentform.reset();
            this.closeModal();
          }
        }).catch(() => this.notify.notify('error', 'Error updating incident'));
      }
    }
  }
public getTodayDateTimeString(date: string): string {
  const inputDate = new Date(date);

  const now = new Date();

  const pad = (n: number) => n.toString().padStart(2, '0');

  return `${inputDate.getFullYear()}-${pad(inputDate.getMonth() + 1)}-${pad(inputDate.getDate())} ${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`;
}

  // public queryIncident(): void {
  //   this.auth.queryService('incident-list', {}).then((data: any) => {
  //     this.Incident = Array.isArray(data) ? data : [];
  //     this.applyFilters();
  //   }).catch(() => {
  //     this.Incident = [];
  //     this.applyFilters();
  //   });
  // }
// public queryIncident(): void {
//   const payload = {
//     page: this.currentPage - 1, // Spring = 0-based
//     size: this.pageSize,
//     search: this.searchText || ''
//   };

//   this.auth.createService('incident/page', payload).then((data: any) => {
//     if (data) {
//       this.Incident = data.content || [];
//       this.totalItems = data.totalElements || 0;
//     } else {
//       this.Incident = [];
//       this.totalItems = 0;
//     }
//   }).catch(() => {
//     this.Incident = [];
//     this.totalItems = 0;
//   });
// }
public queryIncident(): void {
  const payload = {
    page: this.currentPage - 1,
    size: this.pageSize,
    search: this.searchText || '',
    startDate: this.startDate || '',
    endDate: this.endDate || '',
    status: this.statusFilter || ''
  };

  this.auth.createService('incident/page', payload).then((data: any) => {
    if (data) {
      this.Incident = data.content || [];
      this.totalItems = data.totalElements || 0;
      this.applyIncidentStatusSummary(data);
    } else {
      this.Incident = [];
      this.totalItems = 0;
      this.queryIncidentcount();
    }
  }).catch(() => {
    this.Incident = [];
    this.totalItems = 0;
    this.queryIncidentcount();
  });
}

  private applyIncidentStatusSummary(data: any): void {
    const mapped = mapIncidentStatusSummaryToCount(data?.statusSummary, data?.totalElements);
    if (mapped) {
      this.count = mapped;
      return;
    }
    this.queryIncidentcount();
  }

  public queryIncidentcount(): void {
    this.auth.queryService('incident-count', {}).then((data: any) => {
      this.count = data;
    }).catch(() => {
      this.count = null;
    });
  }

    openReqApt(){
      this.editMode = false;
      Object.keys(this.incidentform.controls).forEach(k => this.incidentform.get(k)?.enable());
      this.incidentform.get('status')?.clearValidators();
      this.incidentform.get('status')?.updateValueAndValidity();
      this.incidentform.reset({
        incidentType: null,
        assetId: null,
        frequency: null,
        startDate: '',
        formIds: [],
        assignTo: null,
        priority: 'medium',
        issue: '',
        note: '',
        status: null
      });
      this.incidentFormsByAsset = [];
      this.attachments = [];
      this.resetIncidentPartsAndServices();
      this.updatePreventiveFieldValidators();
      this.syncIncidentFormsSelectEnabled();
      this.incidentServiceTypeDropdownOpen = false;
      const mdW = document.getElementById("incidentform");
      const body = document.getElementsByTagName('body')[0];
      body.classList.add('modal-open');
      mdW?.classList.remove("hide");
      mdW?.classList.add("show");
       this.resetCronState();
    }

    closeModal(): void {
    this.incidentStatusSnapshot = null;
    this.editMode = false;
    Object.keys(this.incidentform.controls).forEach(k => this.incidentform.get(k)?.enable());
    this.incidentform.get('status')?.clearValidators();
    this.incidentform.get('status')?.updateValueAndValidity();
    this.incidentform.reset();
    this.incidentFormsByAsset = [];
    this.resetIncidentPartsAndServices();
    this.incidentServiceTypeDropdownOpen = false;
    this.attachments = [];
    const mdW = document.getElementById('incidentform');
    const body = document.getElementsByTagName('body')[0];
    body.classList.remove('modal-open');
    mdW?.classList.remove('show');
    mdW?.classList.add('hide');
    this.resetCronState();
  }

  incidentDetailPage(incId: any, astId: any, inspectionId?: string | null): void {
    const lang = this.lang.getLanguage();
    const queryParams: Record<string, string> = {
      incidentId: String(incId ?? ''),
      assetId: String(astId ?? '')
    };
    const insp = inspectionId != null ? String(inspectionId).trim() : '';
    if (insp && insp !== 'undefined' && insp !== 'null') {
      queryParams['inspectionId'] = insp;
    }
    this.router.navigate(['/', lang, 'home', 'incident-details'], { queryParams });
  }

  public queryasset(): void {
    this.auth.queryService('assets', {}).then((data: any) => {
      this.assets = Array.isArray(data) ? data : [];
    }).catch(() => {
      this.assets = [];
    });
  }
  openEdit(data: any): void {
     const status = (data?.status ?? '').toString().toLowerCase();
  if (status === 'closed' || status === 'cancelled') {
    this.notify.notify('warning', 'This incident is closed or cancelled and cannot be edited.');
    return;
  }
    this.openReqApt();
    this.editMode = true;
    this.selectedData = data;
    this.incidentStatusSnapshot = data?.status ?? null;
    const priorityNorm = this.normalizePriority(data?.priority);
    const incidentType = this.normalizeIncidentType(data?.incidentType);
    this.incidentform.patchValue({
      ...data,
      priority: priorityNorm,
      incidentType,
      frequency: null,
      startDate: this.resolveIncidentStartDateForForm(data),
      formIds: Array.isArray(data?.formIds) ? data.formIds : []
    });

      const savedCron = data?.cronExpression ?? data?.scheduleDetails?.cronExpression ?? '';
  if (isScheduledIncidentType(incidentType) && savedCron) {
    this.applyCronExpr(savedCron);       // syncs cronParts + cronDescription
    this.resolveCronPreset(savedCron);   // highlights the matching preset button
  }
    this.updatePreventiveFieldValidators();
    if (data?.assetId) {
      this.loadIncidentFormsByAsset(data.assetId, true);
    }
    if (this.isTechnician) {
      this.disableFieldsExceptStatus();
    } else {
      this.disableFields(['assetId', 'incidentType', 'frequency', 'startDate', 'formIds']);
    }
    this.resetIncidentPartsAndServices();
    if (this.isIncidentSourceInspection(data?.source)) {
      this.hydrateIncidentPartsAndServiceFromData(data);
      const selectedAssetId = this.cleanLookupValue(data?.assetId);
      if (selectedAssetId) {
        this.loadIncidentLookups(selectedAssetId);
      }
    }
    if (data.files && data.files.length) {
      this.attachments = this.normalizeExistingAttachments(data.files);
    }
  }

  disableFields(arr: string[]): void {
    arr.forEach(k => {
      this.incidentform.get(k)?.disable();
      this.incidentform.get(k)?.updateValueAndValidity();
    });
    this.incidentform.get('status')?.setValidators([Validators.required]);
    this.incidentform.get('status')?.updateValueAndValidity();
  }

  /**
   * Closed is allowed when `inspectionData` is missing or has no status;
   * otherwise inspection must be COMPLETED.
   */
  canSelectIncidentClosedStatus(): boolean {
    const inspectionData = this.selectedData?.inspectionData;
    if (inspectionData == null || typeof inspectionData !== 'object') {
      return true;
    }
    const status = inspectionData.status;
    if (status == null || String(status).trim() === '') {
      return true;
    }
    return String(status).trim().toUpperCase() === 'COMPLETED';
  }

  get isIncidentClosedStatusDisabled(): boolean {
    return !this.canSelectIncidentClosedStatus();
  }

  onIncidentStatusChange(value: string | null): void {
    if (value !== 'Closed' || this.canSelectIncidentClosedStatus()) {
      this.incidentStatusSnapshot = value;
      return;
    }
    this.notify.notify('warning', 'Inspection is not Completed');
    this.incidentform.patchValue(
      { status: this.incidentStatusSnapshot },
      { emitEvent: false }
    );
  }

  onIncidentStatusDropdownOpen(): void {
    if (!this.isIncidentClosedStatusDisabled) {
      return;
    }
    setTimeout(() => this.bindClosedStatusDisabledOptionClick(), 0);
  }

  private bindClosedStatusDisabledOptionClick(): void {
    document.querySelectorAll('.ng-dropdown-panel').forEach((panel) => {
      const host = panel as HTMLElement;
      if (host.dataset['incidentClosedGuard'] === '1') {
        return;
      }
      host.dataset['incidentClosedGuard'] = '1';
      host.addEventListener(
        'mousedown',
        (event) => {
          const target = event.target as HTMLElement | null;
          const option = target?.closest?.('.ng-option.ng-option-disabled');
          if (!option || (option.textContent ?? '').trim() !== 'Closed') {
            return;
          }
          event.preventDefault();
          event.stopPropagation();
          this.notify.notify('warning', 'Inspection is not Completed');
        },
        true
      );
    });
  }

  /** Technician edit: lock every field except status. */
  private disableFieldsExceptStatus(): void {
    const statusKey = 'status';
    Object.keys(this.incidentform.controls).forEach((key) => {
      const control = this.incidentform.get(key);
      if (!control) return;
      if (key === statusKey) {
        control.enable();
      } else {
        control.disable();
      }
      control.updateValueAndValidity();
    });
    this.incidentform.get(statusKey)?.setValidators([Validators.required]);
    this.incidentform.get(statusKey)?.updateValueAndValidity();
  }

  openDelete(item: any, content: any): void {
    if (!item || item.incidentId == null) return;
    this.deleting = false;
    this.rowToDelete = item;
    this.modal.open(content, { ariaLabelledBy: 'modal-basic-title', size: 'sm', backdrop: 'static' });
  }

  deleteRow(): void {
    const id = this.rowToDelete?.incidentId;
    if (id == null) return;
    this.deleting = true;
    this.auth.deleteService('incident', id).then((res: any) => {
      this.deleting = false;
      if (this.isIncidentApiSuccess(res) || this.isIncidentDeleteSuccess(res)) {
        this.notify.notify('success', 'Incident deleted');
        this.rowToDelete = null;
        this.modal.dismissAll();
        if (this.Incident.length === 1 && this.currentPage > 1) {
          this.currentPage--;
        }
        this.queryIncident();
        this.closeModal();
      } else {
        this.notify.notify('error', this.getIncidentErrorMessage(res, 'Delete failed'));
        this.incidentform.reset();
        this.rowToDelete = null;
        this.modal.dismissAll();
        this.closeModal();
      }
    }).catch(() => {
      this.deleting = false;
      this.rowToDelete = null;
      this.notify.notify('error', 'Error deleting incident');
      this.modal.dismissAll();
    });
  }

  get hasAttachmentUploadingInProgress(): boolean {
    return this.attachments.some(a => a.uploading) || this.attachmentUploading;
  }

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement | null;
    const files = input?.files;
    if (!files?.length) return;
    const incoming = Array.from(files);
    const allowed: File[] = [];
    for (const file of incoming) {
      const validationError = this.validateIncidentAttachment(file);
      if (validationError) {
        this.notify.notify('error', validationError);
        continue;
      }
      allowed.push(file);
    }
    if (input) input.value = '';
    if (!allowed.length) return;
    this.uploadAttachmentsNow(allowed);
  }

  private uploadAttachmentsNow(files: File[]): void {
    const placeholders: IncidentFormAttachment[] = files.map(f => ({
      fileName: f.name,
      uploading: true
    }));
    this.attachments = [...this.attachments, ...placeholders];
    this.attachmentUploading = true;

    const fd = new FormData();
    files.forEach(f => fd.append('file', f));

    this.auth.UPLOAD('files/multi/upload', fd)
      .then((res: any) => {
        this.attachments = this.attachments.filter(a => !placeholders.includes(a));
        if (!this.isUploadApiSuccess(res)) {
          this.notify.notify('error', res?.message || 'Upload failed.');
          return;
        }
        const uploaded: FileUploadResponse[] = Array.isArray(res?.data) ? res.data : [];
        if (!uploaded.length) {
          this.notify.notify('error', 'Upload failed — server returned no file records.');
          return;
        }
        const newEntries: IncidentFormAttachment[] = uploaded.map(u => ({
          fileId:   u.fileId,
          fileName: u.fileName,
          fileUrl:  u.url ?? u.fileUrl ?? undefined
        }));
        this.attachments = [...this.attachments, ...newEntries];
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
      })
      .finally(() => { this.attachmentUploading = false; });
  }

  removeAttachment(index: number): void {
    const att = this.attachments[index];
    if (!att || att.uploading) return;
    if (att.fileId) {
      this.auth.deleteService('file', att.fileId)
        .then((res: any) => {
          if (this.isIncidentApiSuccess(res) || this.isIncidentDeleteSuccess(res)) {
            this.attachments = this.attachments.filter((_, i) => i !== index);
            this.notify.notify('success', 'Attachment removed.');
          } else {
            this.notify.notify('error', res?.message || 'Delete failed.');
          }
        })
        .catch(() => this.notify.notify('error', 'Error deleting attachment.'));
      return;
    }
    this.attachments = this.attachments.filter((_, i) => i !== index);
  }

  getAttachmentUrl(att: IncidentFormAttachment): string {
    const fileUrl = String(att?.fileUrl ?? '').trim();
    const fileId  = String(att?.fileId  ?? '').trim();
    if (fileUrl) return this.auth.resolveFileDownloadUrl(fileUrl);
    if (fileId)  return this.auth.resolveFileDownloadUrl(fileId);
    return '';
  }

  downloadAttachment(att: IncidentFormAttachment, event?: Event): void {
    event?.stopPropagation();
    if (att?.uploading) return;
    const sourceUrl = this.getAttachmentUrl(att);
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

  viewAttachment(att: IncidentFormAttachment, event?: Event): void {
    event?.stopPropagation();
    if (att?.uploading) return;
    const sourceUrl = this.getAttachmentUrl(att);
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

  private buildAttachmentPayload(): Array<Record<string, unknown>> {
    return this.attachments
      .filter(a => !a.uploading && !!a.fileId)
      .map(a => ({
        fileId:   a.fileId,
        fileName: a.fileName,
        fileUrl:  a.fileUrl,
        name:     a.fileName,
        url:      a.fileUrl ?? this.getAttachmentUrl(a)
      }));
  }

  private normalizeExistingAttachments(data: any[]): IncidentFormAttachment[] {
    if (!Array.isArray(data)) return [];
    return data.map(x => ({
      id:       x?.id,
      fileId:   x?.fileId,
      fileName: x?.fileName ?? x?.name ?? '',
      fileUrl:  x?.fileUrl ?? x?.url
    })).filter(a => a.fileId || a.fileName);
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

  applyFilters(): void {
  let result = [...this.Incident];
  if (this.searchText?.trim()) {
    const q = this.searchText.trim().toLowerCase();
    result = result.filter((r: any) =>
      (r.issue && r.issue.toString().toLowerCase().includes(q)) ||
      (r.assetId && r.assetId.toString().toLowerCase().includes(q)) ||
      (r.assignTo && r.assignTo.toString().toLowerCase().includes(q)) ||
      (r.status && r.status.toString().toLowerCase().includes(q)) ||
      (r.assignedName && r.assignedName.toString().toLowerCase().includes(q))
    );
  }
  this.filteredData = result;
  this.totalItems = result.length;
}


onSearch(): void {
  this.currentPage = 1;
  this.queryIncident();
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
  this.queryIncident();
}

exportIncidents(): void {
  const rows = Array.isArray(this.Incident) ? this.Incident : [];
  if (!rows.length) return;

  const headers = ['ID', 'Opened By', 'Subject','Asset', 'InspectionId','Source', 'Priority', 'Status', 'Assigned To', 'Date'];
  const csvRows = rows.map((row: any) => ([
    row?.incidentId ?? '',
    row?.openedBy ?? '',
    row?.issue ?? '',
    row?.assetName ?? '',
    row?.inspectionId ?? '',
    row?.source ?? '',
    this.formatPriorityLabel(row?.priority),
    row?.status ?? '',
    row?.assignedName ?? '',
    row?.date ? new Date(row.date).toISOString().slice(0, 10) : ''
  ]));

  const csv = [headers, ...csvRows]
    .map(cols => cols.map(v => `"${String(v ?? '').replace(/"/g, '""')}"`).join(','))
    .join('\n');

  const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement('a');
  anchor.href = url;
  anchor.download = `incidents-${new Date().toISOString().slice(0, 10)}.csv`;
  anchor.click();
  URL.revokeObjectURL(url);
}

refreshPage(): void {
  this.queryIncident();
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

  /** DELETE may return empty body or no wrapper code. */
  private isIncidentDeleteSuccess(response: any): boolean {
    if (response == null || response === '') return true;
    if (typeof response === 'object' && !Object.keys(response).length) return true;
    return false;
  }

  private getIncidentErrorMessage(response: any, fallback: string): string {
    if (!response) return fallback;
    return response?.message || response?.error || response?.details || fallback;
  }

  formValidAndTouched(controlName: string): boolean {
    return formValidAndTouchedUtil(this.incidentform, controlName);
  }

  getFieldError(controlName: string, label: string): string {
    const c = this.incidentform?.get(controlName);
    if (!c || !(c.touched || c.dirty) || !c.errors) return '';
    if (c.errors['required']) return `${label} is required.`;
    if (c.errors['minArrayLength']) {
      return `Select at least ${c.errors['minArrayLength'].requiredLength} inspection form(s).`;
    }
    if (c.errors['maxlength']) {
      return `${label} cannot exceed ${c.errors['maxlength'].requiredLength} characters.`;
    }
    return '';
  }

  /** API expects lowercase: low | medium | high | critical */
  normalizePriority(value: string | null | undefined): string {
    const v = (value ?? '').toString().trim().toLowerCase();
    if (['low', 'medium', 'high', 'critical'].includes(v)) return v;
    return 'medium';
  }

  formatPriorityLabel(value: string | null | undefined): string {
    const key = this.normalizePriority(value);
    const map: Record<string, string> = {
      low: 'Low',
      medium: 'Medium',
      high: 'High',
      critical: 'Critical'
    };
    return map[key] ?? '';
  }

  onDateOrStatusChange(): void {
  this.currentPage = 1;
  this.queryIncident();
}

  /** Header stat card click – filter list by status (asset-list style cards). */
  onStatusCardClick(status: string): void {
    this.statusFilter = status;
    this.onDateOrStatusChange();
  }

clearFilters(): void {
  this.searchText = '';
  this.startDate = this.getDateStringDaysAgo(30);
  this.endDate = this.getTodayString();
  this.statusFilter = '';
  this.currentPage = 1;
  this.queryIncident();
}

public getTodayString(): string {
  return new Date().toISOString().split('T')[0];
}

/** `YYYY-MM-DD` for a date N calendar days before today (used for filter From). */
private getDateStringDaysAgo(days: number): string {
  const date = new Date();
  date.setDate(date.getDate() - days);
  return date.toISOString().split('T')[0];
}
get hasActiveFilters(): boolean {
  return !!(this.searchText || this.startDate || this.endDate || this.statusFilter);
}

  addIncidentPartRow(): void {
    this.incidentPartRows = [...this.incidentPartRows, this.createEmptyIncidentPartRow()];
  }

  removeIncidentPartRow(rowId: string): void {
    if (this.incidentPartRows.length <= 1) {
      this.incidentPartRows = [this.createEmptyIncidentPartRow()];
      return;
    }
    this.incidentPartRows = this.incidentPartRows.filter((r) => r.rowId !== rowId);
  }

  setIncidentRowSpare(rowId: string, spareId: string | undefined): void {
    const cleaned = this.cleanLookupValue(spareId);
    this.incidentPartRows = this.incidentPartRows.map((r) =>
      r.rowId === rowId ? { ...r, spareId: cleaned } : r
    );
  }

  setIncidentRowQty(rowId: string, raw: string | number | null | undefined): void {
    const n = typeof raw === 'number' ? raw : Number(String(raw ?? '').trim());
    const qty = Number.isFinite(n) && n >= 1 ? Math.min(999999, Math.floor(n)) : 1;
    this.incidentPartRows = this.incidentPartRows.map((r) =>
      r.rowId === rowId ? { ...r, qty } : r
    );
  }

  trackByIncidentPartRow(_index: number, row: { rowId: string }): string {
    return row.rowId;
  }

  setIncidentServiceTypes(serviceTypeIds: unknown): void {
    const values = Array.isArray(serviceTypeIds) ? serviceTypeIds : [serviceTypeIds];
    const out: string[] = [];
    values.forEach((id) => {
      const cleaned = this.resolveIncidentServiceTypeId(id)?.trim() ?? '';
      if (!cleaned) return;
      const key = this.normalizeIncidentLookupKey(cleaned);
      if (!out.some((x) => this.normalizeIncidentLookupKey(x) === key)) {
        out.push(cleaned);
      }
    });
    this.incidentServiceTypeIds = out;
  }

  displayIncidentServiceTypeIds(): string[] {
    return this.incidentServiceTypeIds
      .map((id) => this.cleanLookupValue(id))
      .filter((id) => !!id);
  }

  getIncidentSpareLabel(spare: any): string {
    return (
      this.cleanLookupValue(spare?.partName) ||
      this.cleanLookupValue(spare?.spareName) ||
      this.cleanLookupValue(spare?.name) ||
      this.cleanLookupValue(spare?.partNumber) ||
      'Part'
    );
  }

  getIncidentSpareOptionValue(spare: any): string {
    return this.getIncidentSpareKey(spare);
  }

  getIncidentServiceTypeLabel(serviceType: any): string {
    return (
      this.cleanLookupValue(serviceType?.serviceName) ||
      this.cleanLookupValue(serviceType?.serviceType) ||
      this.cleanLookupValue(serviceType?.serviceTypeName) ||
      this.cleanLookupValue(serviceType?.description) ||
      this.cleanLookupValue(serviceType?.name) ||
      this.cleanLookupValue(serviceType?.serviceId) ||
      'Service'
    );
  }

  getIncidentServiceTypeOptionValue(serviceType: any): string {
    return this.getIncidentServiceTypeKey(serviceType);
  }

  getIncidentServiceTypeLabelById(serviceTypeId: string): string {
    const normalizedSelected = this.normalizeIncidentLookupKey(serviceTypeId);
    const match = this.incidentServiceTypes.find(
      (s) => this.normalizeIncidentLookupKey(this.getIncidentServiceTypeKey(s)) === normalizedSelected
    );
    return match ? this.getIncidentServiceTypeLabel(match) : serviceTypeId;
  }

  toggleIncidentServiceTypeDropdown(): void {
    if (this.areIncidentPartsAndServicesDisabled || this.isTechnicianStatusOnlyEdit) return;
    this.incidentServiceTypeDropdownOpen = !this.incidentServiceTypeDropdownOpen;
  }

  closeIncidentServiceTypeDropdown(): void {
    this.incidentServiceTypeDropdownOpen = false;
  }

  onIncidentServiceTypeOptionChange(serviceTypeId: string, checked: boolean): void {
    if (this.areIncidentPartsAndServicesDisabled) return;
    const normalized = this.cleanLookupValue(serviceTypeId);
    if (!normalized) return;
    const selected = [...this.incidentServiceTypeIds];
    const selectedIndex = selected.findIndex(
      (id) => this.normalizeIncidentLookupKey(id) === this.normalizeIncidentLookupKey(normalized)
    );
    if (checked && selectedIndex < 0) {
      selected.push(normalized);
    } else if (!checked && selectedIndex >= 0) {
      selected.splice(selectedIndex, 1);
    }
    this.setIncidentServiceTypes(selected);
  }

  removeIncidentServiceType(serviceTypeId: string, event?: Event): void {
    event?.stopPropagation();
    if (this.areIncidentPartsAndServicesDisabled) return;
    const normalized = this.normalizeIncidentLookupKey(serviceTypeId);
    if (!normalized) return;
    const next = this.incidentServiceTypeIds.filter((id) => this.normalizeIncidentLookupKey(id) !== normalized);
    this.setIncidentServiceTypes(next);
  }

  isIncidentServiceTypeIdSelected(serviceTypeId: string): boolean {
    const candidate = this.normalizeIncidentLookupKey(serviceTypeId);
    if (!candidate) return false;
    return this.incidentServiceTypeIds.some((id) => this.normalizeIncidentLookupKey(id) === candidate);
  }

  @HostListener('document:click', ['$event'])
  onIncidentDocumentClick(event: Event): void {
    const target = event.target as HTMLElement | null;
    if (!target?.closest('.inspection-ticket-service-type-multiselect')) {
      this.closeIncidentServiceTypeDropdown();
    }
  }

  /** Service / parts: edit + INSPECTION only; hidden for new incident and MANUAL-sourced tickets. */
  get showIncidentServiceAndPartsSection(): boolean {
    if (!this.editMode) return false;
    return this.isIncidentSourceInspection(this.selectedData?.source);
  }

  private isIncidentSourceInspection(source: unknown): boolean {
    const s = (source ?? '').toString().trim().toUpperCase();
    return s === 'INSPECTION';
  }

  get areIncidentPartsAndServicesDisabled(): boolean {
    if (this.isTechnicianStatusOnlyEdit) return true;
    return !this.hasSelectedIncidentAsset;
  }

  get hasSelectedIncidentAsset(): boolean {
    return !!this.cleanLookupValue(this.incidentform?.get('assetId')?.value);
  }

  /** Inspection forms are only selectable after an asset is chosen (create mode). */
  get canSelectIncidentForms(): boolean {
    return this.hasSelectedIncidentAsset && !this.editMode;
  }

  private syncIncidentFormsSelectEnabled(): void {
    const formIds = this.incidentform.get('formIds');
    if (!formIds || this.editMode) return;
    if (this.hasSelectedIncidentAsset) {
      if (formIds.disabled) {
        formIds.enable({ emitEvent: false });
      }
    } else if (formIds.enabled) {
      formIds.disable({ emitEvent: false });
    }
  }

  private onIncidentAssetChanged(assetId: unknown): void {
    const aid = this.cleanLookupValue(assetId);
    this.incidentAvailableSpares = [];
    this.incidentServiceTypes = [];
    this.incidentPartRows = [this.createEmptyIncidentPartRow()];
    this.incidentServiceTypeIds = [];
    this.incidentform.patchValue({ formIds: [] }, { emitEvent: false });
    if (!aid) {
      this.incidentFormsByAsset = [];
      this.syncIncidentFormsSelectEnabled();
      return;
    }
    this.syncIncidentFormsSelectEnabled();
    this.loadIncidentFormsByAsset(aid);
  }

  private onIncidentTypeChanged(): void {
    const type = this.incidentform.get('incidentType')?.value;
    this.incidentform.patchValue({ frequency: null }, { emitEvent: false });
    if (!isScheduledIncidentType(type)) {
      this.incidentform.patchValue({ startDate: '' }, { emitEvent: false });
    }
    const assetId = this.cleanLookupValue(this.incidentform.get('assetId')?.value);
    if (assetId) {
      this.loadIncidentFormsByAsset(assetId);
    }
    this.updatePreventiveFieldValidators();
  }

  private updatePreventiveFieldValidators(): void {
    const cronExpression = this.incidentform.get('cronExpression');
    const frequency = this.incidentform.get('frequency');
    const startDate = this.incidentform.get('startDate');
    const formIds = this.incidentform.get('formIds');
    frequency?.clearValidators();
    if (this.showPreventiveFields) {
      cronExpression?.setValidators([Validators.required]);
      startDate?.setValidators([Validators.required]);
      formIds?.setValidators([this.minArrayLengthValidator(1)]);
    } else {
      cronExpression?.clearValidators();
      startDate?.clearValidators();
      formIds?.clearValidators();
    }
    cronExpression?.updateValueAndValidity({ emitEvent: false });
    frequency?.updateValueAndValidity({ emitEvent: false });
    startDate?.updateValueAndValidity({ emitEvent: false });
    formIds?.updateValueAndValidity({ emitEvent: false });
  }

  private buildTodayDateInputValue(): string {
    const now = new Date();
    const local = new Date(now.getTime() - now.getTimezoneOffset() * 60000);
    return local.toISOString().slice(0, 10);
  }

  private toIncidentDateInputValue(value: unknown): string {
    if (value == null || value === '') return '';
    const raw = String(value).trim();
    if (!raw) return '';
    return raw.length >= 10 ? raw.slice(0, 10) : raw;
  }

  /** Root `frequency` or nested `scheduleDetails.frequency` (edit / list API). */
  private resolveIncidentFrequency(data: any): string | null {
    const raw = data?.frequency ?? data?.scheduleDetails?.frequency;
    if (raw == null || String(raw).trim() === '') {
      return null;
    }
    const normalized = String(raw).trim().toUpperCase();
    const match = this.frequencyOptions.find((f) => f.value === normalized);
    return match?.value ?? normalized;
  }

  /** Root `startDate` or nested `scheduleDetails.startDate` for date input. */
  private resolveIncidentStartDateForForm(data: any): string {
    const raw = data?.startDate ?? data?.scheduleDetails?.startDate;
    return this.toIncidentDateInputValue(raw);
  }

  private minArrayLengthValidator(min: number) {
    return (control: AbstractControl): ValidationErrors | null => {
      const value = control.value;
      if (!Array.isArray(value) || value.filter((id) => !!this.cleanLookupValue(id)).length < min) {
        return { minArrayLength: { requiredLength: min } };
      }
      return null;
    };
  }

  private loadIncidentFormsByAsset(assetId: string, preserveSelection = false): void {
    const aid = this.cleanLookupValue(assetId);
    if (!aid) {
      this.incidentFormsByAsset = [];
      return;
    }
    this.incidentFormsLoading = true;
    this.inspectionService.getFormsByAsset(aid).then((rows) => {
      this.incidentFormsByAsset = (rows || [])
        .map((f: any) => ({
          formId: this.cleanLookupValue(f?.formId ?? f?.id),
          name: this.cleanLookupValue(f?.name) || this.cleanLookupValue(f?.formId)
        }))
        .filter((f) => !!f.formId);
      if (!preserveSelection) {
        const selected: string[] = this.incidentform.get('formIds')?.value || [];
        const allowed = new Set(this.incidentFormsByAsset.map((f) => f.formId));
        const next = selected.filter((id) => allowed.has(id));
        this.incidentform.patchValue({ formIds: next }, { emitEvent: false });
      }
    }).catch(() => {
      this.incidentFormsByAsset = [];
      this.notify.notify('error', 'Failed to load inspection forms for this asset.');
    }).finally(() => {
      this.incidentFormsLoading = false;
    });
  }

  private normalizeIncidentType = normalizeIncidentType;

  formatFrequencyLabel(value: unknown): string {
    const raw = (value ?? '').toString().trim().toUpperCase();
    const match = this.frequencyOptions.find((f) => f.value === raw);
    return match?.label ?? ((value ?? '').toString() || '—');
  }

  private validateIncidentAttachment(file: File): string | null {
    const category = this.getIncidentAttachmentCategory(file);
    if (!category) {
      return `"${file.name}" is not allowed. ${this.attachmentHint}`;
    }
    const maxBytes = this.attachmentMaxBytesByCategory[category];
    if (file.size > maxBytes) {
      const limitMb = Math.round(maxBytes / (1024 * 1024));
      const label = category === 'video' ? 'Video' : category === 'audio' ? 'Audio' : 'File';
      return `"${file.name}" exceeds ${limitMb} MB (${label} limit).`;
    }
    return null;
  }

  private getIncidentAttachmentCategory(file: File): IncidentAttachmentCategory | null {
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

    const categories: IncidentAttachmentCategory[] = ['video', 'audio', 'image', 'file'];
    for (const category of categories) {
      if (this.attachmentExtensionsByCategory[category].includes(ext)) {
        return category;
      }
    }
    return null;
  }

  private loadIncidentLookups(assetId: string): void {
    Promise.all([
      this.inspectionService.getAvailableSpares(assetId).then((rows) => {
        const list = Array.isArray(rows) ? rows : [];
        this.incidentAvailableSpares = this.dedupeIncidentByKey(list, (r) => this.getIncidentSpareKey(r));
      }).catch(() => {
        this.incidentAvailableSpares = [];
      }),
      this.inspectionService.getVendorServicesByAsset(assetId).then((rows) => {
        const list = Array.isArray(rows) ? rows : [];
        this.incidentServiceTypes = this.dedupeIncidentByKey(list, (r) => this.getIncidentServiceTypeKey(r));
      }).catch(() => {
        this.incidentServiceTypes = [];
      })
    ]).then(() => this.ensureIncidentSelectionOptions());
  }

  private resetIncidentPartsAndServices(): void {
    this.incidentPartRowSeq = 0;
    this.incidentPartRows = [this.createEmptyIncidentPartRow()];
    this.incidentAvailableSpares = [];
    this.incidentServiceTypes = [];
    this.incidentServiceTypeIds = [];
  }

  private newIncidentPartRowId(): string {
    this.incidentPartRowSeq += 1;
    return `ipr_${this.incidentPartRowSeq}`;
  }

  private createEmptyIncidentPartRow(): { rowId: string; spareId: string; qty: number } {
    return { rowId: this.newIncidentPartRowId(), spareId: '', qty: 1 };
  }

  private getIncidentSpareKey(spare: any): string {
    return this.cleanLookupValue(spare?.spareId ?? spare?.availableSpare ?? spare?.id ?? spare?.partNumber ?? spare?.partName);
  }

  private getIncidentServiceTypeKey(serviceType: any): string {
    return this.cleanLookupValue(serviceType?.serviceTypeId ?? serviceType?.serviceId ?? serviceType?.id ?? serviceType?.serviceType);
  }

  private cleanLookupValue(value: unknown): string {
    const raw = value != null ? String(value).trim() : '';
    if (!raw || raw === 'undefined' || raw === 'null') return '';
    return raw;
  }

  private normalizeIncidentLookupKey(value: unknown): string {
    return this.cleanLookupValue(value).toUpperCase();
  }

  private resolveIncidentServiceTypeId(value: unknown): string | undefined {
    const raw = this.cleanLookupValue(value);
    if (!raw) return undefined;
    const normalizedRaw = this.normalizeIncidentLookupKey(raw);
    const byId = this.incidentServiceTypes.find(
      (s) => this.normalizeIncidentLookupKey(this.getIncidentServiceTypeKey(s)) === normalizedRaw
    );
    if (byId) return this.getIncidentServiceTypeKey(byId);
    const byLegacyTypeKey = this.incidentServiceTypes.find(
      (s) => this.normalizeIncidentLookupKey(String(s?.serviceType ?? '').trim()) === normalizedRaw
    );
    if (byLegacyTypeKey) return this.getIncidentServiceTypeKey(byLegacyTypeKey);
    const byLabel = this.incidentServiceTypes.find(
      (s) => this.normalizeIncidentLookupKey(this.getIncidentServiceTypeLabel(s)) === normalizedRaw
    );
    if (byLabel) return this.getIncidentServiceTypeKey(byLabel);
    return raw;
  }

  private dedupeIncidentByKey<T>(rows: T[], getKey: (row: T) => string): T[] {
    const seen = new Set<string>();
    const out: T[] = [];
    rows.forEach((row) => {
      const key = getKey(row);
      if (!key || seen.has(key)) return;
      seen.add(key);
      out.push(row);
    });
    return out;
  }

  getIncidentSpareOptions(): any[] {
    return this.incidentAvailableSpares.filter((spare) => !!this.getIncidentSpareOptionValue(spare));
  }

  getIncidentPartAvailableQtyById(partId: string): number | null {
    const normalizedSelected = this.normalizeIncidentLookupKey(partId);
    if (!normalizedSelected) return null;
    const match = this.incidentAvailableSpares.find(
      (s) => this.normalizeIncidentLookupKey(this.getIncidentSpareKey(s)) === normalizedSelected
    );
    if (!match) return null;
    const rawQty = match?.partQuantity ?? match?.availableQty ?? match?.quantity;
    const parsed = Number(rawQty);
    return Number.isFinite(parsed) && parsed >= 0 ? Math.floor(parsed) : null;
  }

  private getIncidentPartsPairsFromRows(): { spareId: string; qty: number }[] {
    return this.incidentPartRows
      .map((r) => {
        const spareId = this.cleanLookupValue(r.spareId);
        if (!spareId) return null;
        const qty = r.qty != null && r.qty >= 1 ? Math.min(999999, Math.floor(r.qty)) : 1;
        return { spareId, qty };
      })
      .filter((p): p is { spareId: string; qty: number } => !!p);
  }

  private ensureIncidentSelectionOptions(): void {
    const pairs = this.getIncidentPartsPairsFromRows();
    pairs.forEach(({ spareId }) => {
      const normalizedSpareId = this.normalizeIncidentLookupKey(spareId);
      if (
        !this.incidentAvailableSpares.some(
          (s) => this.normalizeIncidentLookupKey(this.getIncidentSpareKey(s)) === normalizedSpareId
        )
      ) {
        this.incidentAvailableSpares = [...this.incidentAvailableSpares, { spareId, partName: spareId }];
      }
    });
    this.displayIncidentServiceTypeIds().forEach((serviceTypeId) => {
      const normalizedServiceTypeId = this.normalizeIncidentLookupKey(serviceTypeId);
      if (
        !this.incidentServiceTypes.some(
          (s) => this.normalizeIncidentLookupKey(this.getIncidentServiceTypeKey(s)) === normalizedServiceTypeId
        )
      ) {
        this.incidentServiceTypes = [...this.incidentServiceTypes, { serviceTypeId, serviceName: serviceTypeId }];
      }
    });
  }

  private hydrateIncidentPartsAndServiceFromData(data: any): void {
    const parts = Array.isArray(data?.parts) ? data.parts : [];
    const partRows = parts
      .map((part: any) => {
        const spareId = this.cleanLookupValue(part?.partId ?? part?.spareId);
        if (!spareId) return null;
        const q = Number(part?.quantity ?? part?.qty ?? 1);
        const qty = Number.isFinite(q) && q >= 1 ? Math.min(999999, Math.floor(q)) : 1;
        return { rowId: this.newIncidentPartRowId(), spareId, qty };
      })
      .filter((p: any) => !!p);
    this.incidentPartRows = partRows.length ? partRows : [this.createEmptyIncidentPartRow()];
    const serviceRaw = data?.serviceTypeId ?? data?.serviceId;
    this.setIncidentServiceTypes(serviceRaw);
    this.ensureIncidentSelectionOptions();
  }
  /** Hidden — restore commented block to show list Create inspection button again. */
  canShowCreateInspectionButton(_item: any): boolean {
    return false;
  }

  /*
  canShowCreateInspectionButton(item: any): boolean {
    if (this.normalizeRoleName(this.rolename).toUpperCase() !== 'TECHNICIAN') {
      return false;
    }
    return canCreateInspectionForIncident({
      incidentType: item?.incidentType,
      inspectionStatus: item?.inspectionStatus,
      inspectionId: item?.inspectionId ?? item?.InspectionId
    });
  }

  isCreatingInspectionForRow(item: any): boolean {
    const id = String(item?.incidentId ?? '').trim();
    return !!id && this.creatingInspectionRowId === id;
  }

  createInspection(item: any): void {
    const incidentId = String(item?.incidentId ?? '').trim();
    const assetId = String(item?.assetId ?? '').trim();
    if (!incidentId || this.creatingInspectionRowId) {
      return;
    }

    this.creatingInspectionRowId = incidentId;
    this.inspectionService
      .resolveIncidentFormIds(incidentId, assetId, {
        formIds: this.resolveFormIdsFromIncidentRow(item)
      })
      .then((formIds) => {
        if (!formIds.length) {
          throw new Error('No inspection forms are linked to this incident.');
        }
        return this.inspectionService.createInspectionsFromIncident({
          incidentId,
          formIds: [...formIds]
        });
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
        if (firstId) {
          this.navigateToInspectionAfterCreate(firstId, incidentId);
        }
        this.queryIncident();
        this.queryIncidentcount();
      })
      .catch((err) => {
        this.notify.notify('error', err?.message || 'Failed to create inspection.');
      })
      .finally(() => {
        this.creatingInspectionRowId = null;
      });
  }

  private resolveFormIdsFromIncidentRow(item: any): string[] | null {
    if (Array.isArray(item?.formIds) && item.formIds.length) {
      return item.formIds;
    }
    if (Array.isArray(item?.formData) && item.formData.length) {
      return item.formData
        .map((f: any) => (f?.formId ?? '').toString().trim())
        .filter((id: string) => !!id);
    }
    return null;
  }

  private navigateToInspectionAfterCreate(inspectionId: string, incidentId: string): void {
    const lang = this.lang.getLanguage() || 'en';
    const queryParams: Record<string, string> = {};
    if (incidentId) {
      queryParams['incidentId'] = incidentId;
    }
    this.router.navigate([`/${lang}/home/inspection/${inspectionId}`], { queryParams });
  }
  */

  private normalizeRoleName(value: unknown): string {
    let name = String(value ?? '').trim();
    if (name.toUpperCase().startsWith('ROLE_')) {
      name = name.slice(5).trim();
    }
    return name;
  }

  get showCronPanel(): boolean {
  return isScheduledIncidentType(this.incidentform?.get('incidentType')?.value);
}

selectCronPreset(preset: { label: string; expr: string }): void {
  this.selectedCronPreset = preset.label;
  if (preset.expr) {
    this.applyCronExpr(preset.expr);
  } else {
    // Custom — clear to let user type
    this.incidentform.patchValue({ cronExpression: '' });
    this.cronDescription = '';
    this.cronError = '';
  }
}


onCronPartChange(): void {
  const expr = [
    this.cronParts.second,
    this.cronParts.minute,
    this.cronParts.hour,
    this.cronParts.dayMonth,
    this.cronParts.month,
    this.cronParts.dayWeek
  ].join(' ');
  this.incidentform.patchValue({ cronExpression: expr });
  this.selectedCronPreset = 'Custom';
  this.updateCronDescription(expr);
}

applyCronExpr(expr: string): void {
  const parts = expr.trim().split(/\s+/);
  if (parts.length === 6) {
    this.cronParts = {
      second:   parts[0],
      minute:   parts[1],
      hour:     parts[2],
      dayMonth: parts[3],
      month:    parts[4],
      dayWeek:  parts[5]
    };
  }
  this.incidentform.patchValue({ cronExpression: expr });
  this.updateCronDescription(expr);
}

onCronExpressionInput(expr: string): void {
  this.updateCronDescription(expr);
  const parts = expr.trim().split(/\s+/);
  if (parts.length === 6) {
    this.cronParts = {
      second:   parts[0],
      minute:   parts[1],
      hour:     parts[2],
      dayMonth: parts[3],
      month:    parts[4],
      dayWeek:  parts[5]
    };
  }
}

private resetCronState(): void {
  this.selectedCronPreset = '';
  this.cronDescription = '';
  this.cronError = '';
  this.cronParts = { second: '0', minute: '0', hour: '0', dayMonth: '*', month: '*', dayWeek: '*' };
}



private updateCronDescription(expr: string): void {
  try {
    this.cronDescription = cronstrue.toString(expr, { locale: 'ta' }); // Tamil
    this.cronError = '';
  } catch {
    this.cronDescription = '';
    this.cronError = 'Invalid cron expression';
  }
}
private resolveCronPreset(expr: string): void {
  if (!expr?.trim()) {
    this.selectedCronPreset = '';
    return;
  }
  // Normalize whitespace for comparison
  const normalized = expr.trim().replace(/\s+/g, ' ');
  const match = this.cronPresets.find(
    p => p.expr && p.expr.trim().replace(/\s+/g, ' ') === normalized
  );
  this.selectedCronPreset = match ? match.label : 'Custom';
}

}

