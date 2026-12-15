import { ActivatedRoute, Router } from '@angular/router';
import { LangService } from 'src/app/lang.service';
import { Component, ElementRef, OnInit } from '@angular/core';
import { FormBuilder, FormControl, FormGroup } from '@angular/forms';
import { ColumnConfig } from '../../data/ColumnConfig';
import { MasterScreen } from '../../data/MasterScreen';
import { Permission } from '../../data/Permission';
import { User } from '../../data/user';
import { AuthService } from '../../services/auth.service';
import { CommonService } from '../../services/common.service';
import { CurdlayoutComponent } from '../curdlayout/curdlayout.component';
import { NotifierService } from 'angular-notifier';
import { AppValidators } from '../../shared/validators/app.validators';
import { getFormError } from '../../shared/utils/form-error.util';
import { VALIDATION } from '../../shared/validators/validation.config';

@Component({
  selector: 'app-disposal-method',
  templateUrl: './disposal-method.component.html',
  styleUrls: ['./disposal-method.component.scss']
})
export class DisposalMethodComponent implements OnInit {
  public masterScreen: MasterScreen;
  public permission: Permission;
  public columnConfig: ColumnConfig[];
  public rowData = [];
  public useDropdownActions = true;
  public disposalMethodForm!: FormGroup;
  public user = new User();
  public username!: string;
  superClass!: CurdlayoutComponent;
  roleId = null;
  readonly methodNameMaxLength = VALIDATION.LEN_100;
  readonly descriptionMaxLength = VALIDATION.LEN_500;

  legalStatusOptions = [
    { value: 'CLEAR', label: 'Clear' },
    { value: 'UNDER_INVESTIGATION', label: 'Under Investigation' },
    { value: 'FORFEITURE_PENDING', label: 'Forfeiture Pending' },
    { value: 'FORFEITED', label: 'Forfeited' },
    { value: 'DISPOSAL_PENDING', label: 'Disposal Pending' }
  ];

  selectedLegalStatuses: string[] = [];
  /** Current row when in view mode (for label-value display). */
  viewRow: any = null;
      // ── Server-side pagination state ────────────────────────────────────────────
  public totalRecords = 0;
  public currentPage  = 1;
  public pageSize     = 10;
  public searchTerm   = '';
  // ───────────────────────────────────────────────────────────────────────────

  constructor(
    private formBuilder: FormBuilder,
    private notify: NotifierService,
    private auth: AuthService,
    private commonService: CommonService,
    private lang: LangService,
    private route: ActivatedRoute,
    private routes: Router,
    elementRef: ElementRef
  ) {
    this.masterScreen = new MasterScreen();
    this.permission = new Permission();
    this.route.params.subscribe((params: any) => {
      let l = params["language"];
      lang.changeLang(l);
    });

    this.columnConfig = [
      { columnName: 'Method ID', columnKey: 'methodCode', dataType: 'String' },
      { columnName: 'Method Name', columnKey: 'methodName', dataType: 'String' },
      { columnName: 'Active', columnKey: 'isActiveDisplay', dataType: 'String' },
      { columnName: 'Requires Approval', columnKey: 'requiresApprovalDisplay', dataType: 'String' },
      { columnName: 'Requires Certification', columnKey: 'requiresCertificationDisplay', dataType: 'String' },
      { columnName: 'Status', columnKey: 'status', dataType: 'String' },
    ];

    this.permission.create = true;
    this.permission.edit = true;
    this.permission.view = true;
    this.permission.delete = true;
    this.permission.uploadFile = true;
    this.permission.downloadFile = true;

    this.masterScreen.id = 'disposal-method';
    this.masterScreen.name = 'Disposal Method';
    this.masterScreen.description = 'Manage disposal methods for assets.';
    this.masterScreen.size = 'md';
    this.masterScreen.permission = this.permission;
    this.masterScreen.columnConfig = this.columnConfig;
    this.masterScreen.header = ["*METHOD NAME", "DESCRIPTION", "ACTIVE", "REQUIRES APPROVAL", "REQUIRES CERTIFICATION", "ALLOWED LEGAL STATUSES", "*STATUS"];
  }

  ngOnInit(): void {
    this.fromValidation();
    if (this.auth.get_loginstatus()) {
      let d = localStorage.getItem('user');
      if (d != null) {
        var user = JSON.parse(d);
        this.username = user['email'];
        this.roleId = user['roleId'];
      }
    }
  }

  public fromValidation(): void {
    this.disposalMethodForm = this.formBuilder.group({
      disposalMethodId: [null],
      methodCode: [
        '',
        [
          AppValidators.maxLength(20),
          AppValidators.pattern(/^(?!\d+$)[A-Za-z0-9_-]+$/, 'METHOD_CODE'),
        ],
      ],
      methodName: [
        '',
        [
          AppValidators.required(),
          AppValidators.minLength(VALIDATION.LEN_2),
          AppValidators.maxLength(VALIDATION.LEN_100),
          AppValidators.pattern(/^(?!\d+$)[A-Za-z0-9 _-]+$/, VALIDATION.PATTERN_KEYS.ALPHA_NUM_SPACE_HYPHEN)
        ]
      ],
      description: ['', [AppValidators.maxLength(VALIDATION.LEN_500)]],
      isActive: [true],
      requiresApproval: [false],
      requiresCertification: [false],
      allowedLegalStatuses: [''],
      status: ['ACTIVE', [AppValidators.required()]],
    });
  }


  // ── Server-side pagination core ─────────────────────────────────────────────

  /**
   * Calls POST /country/page with 0-based page index (Spring convention).
   * Updates rowData and totalRecords from the Page<Country> response.
   */
  public loadPage(page: number, size: number, search: string): void {
    const payload = { page: page - 1, size, search: search ?? '' };
    this.auth.createService('disposal-method/page', payload)
      .then((data: any) => {
        this.rowData      = data.content       ?? [];
        this.totalRecords = data.totalElements ?? 0;
        // Push the total into curdlayout so pagination-controls renders correctly
        if (this.superClass) {
          this.superClass.config.totalItems = this.totalRecords;
        }
      })
      .catch((err: any) => {
        console.log(err);
      });
  }

  /** Called by curdlayout on init (via [query] binding). */
  public query(superClass?: any): void {
    if (superClass) this.superClass = superClass;
    this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
  }

  /** Called when the user changes pages in curdlayout (pageChanged output). */
  public onPageChange(page: number): void {
    this.currentPage = page;
    this.loadPage(page, this.pageSize, this.searchTerm);
  }

  /** Called when the user types in the search box (searchChanged output, already debounced). */
  public onSearch(term: string): void {
    this.searchTerm  = term;
    this.currentPage = 1;
    this.loadPage(1, this.pageSize, term);
  }

  // ── Handler wrappers ─────────────────────────────────────────────────────────

  /** Wrappers so curdlayout invokes with country component as "this". */
  saveHandler   = (form: any, e: any)              => this.save(form, e);
  updateHandler = (row: any, form: any, e: any)    => this.update(row, form, e);
  queryHandler  = (superClass: any)                => this.query(superClass);

  /**
   * Query disposal methods
   */
  // public query(superClass?: any): void {
  //   this.superClass = superClass;
  //   this.auth.queryService("disposalMethod", {}).then((data: any) => {
  //     // this.rowData = data;
  //      this.rowData = data.map((row: any) => ({
  //     ...row,
  //     isActiveDisplay: this.boolToDisplay(row.isActive),
  //     requiresApprovalDisplay: this.boolToDisplay(row.requiresApproval),
  //     requiresCertificationDisplay: this.boolToDisplay(row.requiresCertification),
  //   }));
  //     this.superClass.reload();
  //   }).catch((err) => {
  //     console.log(err);
  //   });
  // }

  public uploadFile = async (file: File): Promise<void> => {
    this.auth.openSpinner();
    const supportedTypes: string[] = ['application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'];
    if (!supportedTypes.includes(file.type)) {
      this.notify.notify('error', 'upload only .xlsx file!');
      this.auth.closeSpinner();
      return;
    }
    try {
      const formData = new FormData();
      formData.append('file', file);
      const res: any = await this.auth.uploadAsset('disposalMethod/fileReader/0', formData);
      if (res?.code === '0000') {
        this.notify.notify('success', res?.message || 'File uploaded successfully.');
       // this.query(this.superClass);
        this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
      } else {
        this.notify.notify('error', res?.message || 'Failed to upload file.');
      }
    } catch (err: any) {
      console.log(err);
      this.notify.notify('error', 'Failed to upload file.');
    } finally {
      this.auth.closeSpinner();
    }
  }

  /**
   * Save new disposal method
   */
  public save(form: any, e: any): void {
    const pro = form.value;
    pro.methodCode = (form.value['methodCode'] ?? '').toString().trim();
    pro.methodName = (form.value['methodName'] ?? '').toString().trim();
    pro.description = (form.value['description'] ?? '').toString().trim();
    if (this.selectedLegalStatuses && this.selectedLegalStatuses.length > 0) {
      pro.allowedLegalStatuses = JSON.stringify(this.selectedLegalStatuses);
    } else {
      pro.allowedLegalStatuses = '[]';
    }
    if (form != null && form.valid) {
      this.auth.createService("disposalMethod", pro).then((data: any) => {
        if (data && (data.code === '0000' || data.code === undefined)) {
          this.notify.notify('success', data?.message || 'Disposal method created successfully.');
         // this.query(this.superClass);
          this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
          e.closeModal(data);
        } else {
          this.notify.notify('error', data?.message || 'Unable to create disposal method.');
        }
      }).catch((err) => {
        console.log(err);
        this.notify.notify('error', 'Failed to create disposal method.');
      });
    } else if (form != null) {
      Object.keys(form.controls).forEach(field => {
        const control = form.get(field);
        if (control instanceof FormControl) {
          control.markAsTouched({ onlySelf: true });
        }
      });
    }
  }

  /**
   * Update disposal method
   */
  public update(row: any, form: any, e: any): void {
    const pro = form.getRawValue ? form.getRawValue() : { ...form.value };
    pro.disposalMethodId = row.disposalMethodId;
    pro.methodCode = (pro.methodCode ?? row.methodCode ?? '').toString().trim();
    pro.methodName = (pro.methodName ?? '').toString().trim();
    pro.description = (pro.description ?? '').toString().trim();
    if (this.selectedLegalStatuses && this.selectedLegalStatuses.length > 0) {
      pro.allowedLegalStatuses = JSON.stringify(this.selectedLegalStatuses);
    } else {
      pro.allowedLegalStatuses = row.allowedLegalStatuses || '[]';
    }
    if (form != null && form.valid) {
      this.auth.updateService("disposalMethod", pro).then((data: any) => {
        if (data && (data.code === '0000' || data.code === undefined)) {
          this.notify.notify('success', data?.message || 'Disposal method updated successfully.');
          if (data?.code === '0000' && data?.data != null) {
            this.patchDisposalMethodRowFromResponse(pro?.disposalMethodId, data.data);
          } else {
           // this.query(this.superClass);
            this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
          }
          e.closeModal(data);
        } else {
          this.notify.notify('error', data?.message || 'Unable to update disposal method.');
        }
      }).catch((err) => {
        console.log(err);
        this.notify.notify('error', 'Failed to update disposal method.');
      });
    } else if (form != null) {
      Object.keys(form.controls).forEach(field => {
        const control = form.get(field);
        if (control instanceof FormControl) {
          control.markAsTouched({ onlySelf: true });
        }
      });
    }
  }

  /**
   * Delete disposal method
   */
  public delete(row: any): void {
    this.auth.deleteService("disposalMethod", row.disposalMethodId).then((data: any) => {
      if (data && (data.code === '0000' || data.code === undefined)) {
        this.notify.notify('success', data?.message || 'Disposal method deleted successfully.');
       // this.query(this.superClass);
        this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
      } else {
        this.notify.notify('error', data?.message || 'Unable to delete disposal method.');
      }
    }).catch((err) => {
      console.log(err);
      this.notify.notify('error', 'Failed to delete disposal method.');
    });
  }

  /** Whether the modal is in view-only mode (show label-value, no inputs). */
  isViewMode(): boolean {
    return this.commonService?.getScreenMode?.() === 'VIEW';
  }

  /** Comma-separated labels for selected legal statuses (for view mode). */
  getLegalStatusLabels(): string {
    if (!this.selectedLegalStatuses?.length) return 'None';
    return this.selectedLegalStatuses
      .map(v => this.legalStatusOptions.find(o => o.value === v)?.label ?? v)
      .join(', ');
  }

  /** Display value for a boolean in view mode. */
  boolLabel(value: boolean): string {
    return value ? 'Yes' : 'No';
  }

  /**
   * Set form data for edit
   */
  public setData(row: any, form: any): void {
    this.viewRow = null;
    form.patchValue(row);

    // Parse allowed legal statuses from JSON string
    if (row.allowedLegalStatuses) {
      try {
        this.selectedLegalStatuses = JSON.parse(row.allowedLegalStatuses);
      } catch (e) {
        this.selectedLegalStatuses = [];
      }
    } else {
      this.selectedLegalStatuses = [];
    }
  }

  /**
   * View disposal method (sets viewRow for label-value display in template).
   */
  view(row: any, form: any) {
    this.viewRow = row;
    form.patchValue(row);
    if (row.allowedLegalStatuses) {
      try {
        this.selectedLegalStatuses = JSON.parse(row.allowedLegalStatuses);
      } catch (e) {
        this.selectedLegalStatuses = [];
      }
    } else {
      this.selectedLegalStatuses = [];
    }
  }

  /**
   * New form
   */
  new(form: any) {
    this.viewRow = null;
    this.selectedLegalStatuses = [];
  }

  /**
   * Toggle legal status selection
   */
  toggleLegalStatus(status: string): void {
    const index = this.selectedLegalStatuses.indexOf(status);
    if (index > -1) {
      this.selectedLegalStatuses.splice(index, 1);
    } else {
      this.selectedLegalStatuses.push(status);
    }
  }

  /**
   * Check if legal status is selected
   */
  isLegalStatusSelected(status: string): boolean {
    return this.selectedLegalStatuses.indexOf(status) > -1;
  }

  getError(controlName: string, label?: string): string {
    const control = this.disposalMethodForm.get(controlName);
    if (controlName === 'methodName' && control?.errors?.['pattern'] && (control.dirty || control.touched)) {
      return `${label || 'Method Name'} may only contain letters, digits, spaces, hyphens, and underscores.`;
    }
    return getFormError(control, label);
  }

  private boolToDisplay(value: any): string {
  if (value === true) return 'Yes';
  if (value === false) return 'No';
  return '—';
}

  private patchDisposalMethodRowFromResponse(disposalMethodId: any, serverData: Record<string, unknown>): void {
    if (disposalMethodId == null || !serverData || typeof serverData !== 'object') {
      return;
    }
    const id = String(disposalMethodId);
    const idx = this.rowData.findIndex((r: any) => String(r?.disposalMethodId) === id);
    if (idx === -1) {
      return;
    }
    Object.assign(this.rowData[idx], serverData);
    const row = this.rowData[idx] as any;
    row.isActiveDisplay = this.boolToDisplay(row.isActive);
    row.requiresApprovalDisplay = this.boolToDisplay(row.requiresApproval);
    row.requiresCertificationDisplay = this.boolToDisplay(row.requiresCertification);
    this.superClass?.reload?.();
  }

}
