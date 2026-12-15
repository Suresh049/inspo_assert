import { ActivatedRoute } from '@angular/router';
import { LangService } from './../../lang.service';
import { ChangeDetectorRef, Component, OnInit } from '@angular/core';

import { FormGroup, FormBuilder, Validators } from '@angular/forms';
import { NotifierService } from 'angular-notifier';
import { CurdlayoutComponent, SingleSpaceValidator } from '../curdlayout/curdlayout.component';
import { Router } from '@angular/router';
import { MasterScreen } from '../../data/MasterScreen';
import { Permission } from '../../data/Permission';
import { User } from '../../data/user';
import { AuthService } from '../../services/auth.service';
import { CommonService } from '../../services/common.service';
import { ColumnConfig } from '../../data/ColumnConfig';
import { AppValidators } from '../../shared/validators/app.validators';
import { VALIDATION } from '../../shared/validators/validation.config';
import { getFormError } from '../../shared/utils/form-error.util';

@Component({
  selector: 'app-country',
  templateUrl: './country.component.html',
  styleUrls: ['./country.component.css']
})
export class CountryComponent implements OnInit {

  public masterScreen: MasterScreen;
  public permission: Permission;
  public columnConfig: ColumnConfig[] = [];
  public rowData: any[] = [];
  public CountryForm!: FormGroup;
  public user = new User();
  public useDropdownActions = true;
  public username!: string;
  private readonly notifier: NotifierService;

  superClass!: CurdlayoutComponent;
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
    notifierService: NotifierService,
    private lang: LangService,
    private route: ActivatedRoute,
    private auth: AuthService,
    private commonService: CommonService,
    private routes: Router,
    private cdr: ChangeDetectorRef
  ) {
    this.notifier = notifierService;
    this.route.params.subscribe((params: any) => {
      let l = params['language'];
      lang.changeLang(l);
    });

    this.masterScreen = new MasterScreen();
    this.permission   = new Permission();
    this.columnConfig = [
      { columnName: 'Country Id',             columnKey: 'id',          dataType: 'String' },
      { columnName: 'COUNTRY.C-100',  columnKey: 'countryCode', dataType: 'String' },
      { columnName: 'COUNTRY.C-103',  columnKey: 'countryName', dataType: 'String' },
    ];

    this.permission.create       = true;
    this.permission.edit         = true;
    this.permission.view         = true;
    this.permission.delete       = true;
    this.permission.uploadFile   = true;
    this.permission.downloadFile = true;

    this.masterScreen.id           = 'Country';
    this.masterScreen.name         = 'COUNTRY.C-109';
    this.masterScreen.description  = 'Country';
    this.masterScreen.permission   = this.permission;
    this.masterScreen.columnConfig = this.columnConfig;
    this.masterScreen.header       = ['*COUNTRY CODE', '*COUNTRY NAME'];
  }

  roleId = null;

  ngOnInit(): void {
    this.fromValidation();
    if (this.auth.get_loginstatus()) {
      const d = localStorage.getItem('user');
      if (d !== null) {
        const user = JSON.parse(d);
        this.username = user['email'];
        this.roleId   = user['roleId'];
      }
    }
  }

  // ── Validation constants ─────────────────────────────────────────────────────

  /** Max length for country code (validators: 2–5 uppercase letters). */
  readonly countryCodeMaxLength = 5;
  /** Max length for country name from validation sheet. */
  readonly countryNameMaxLength = VALIDATION.LEN_100;

  public fromValidation(): void {
    this.CountryForm = this.formBuilder.group({
      countryCode: [
        '',
        [
          Validators.required,
          Validators.minLength(2),
          Validators.maxLength(5),
          Validators.pattern(/^[A-Z]+$/),
          SingleSpaceValidator.cannotContainSpace
        ]
      ],
      countryName: [
        '',
        [
          AppValidators.required(),
          AppValidators.minLength(VALIDATION.LEN_2),
          AppValidators.maxLength(VALIDATION.LEN_100),
          AppValidators.pattern(
            VALIDATION.PATTERN_ALPHA_NUM_SPACE_HYPHEN,
            VALIDATION.PATTERN_KEYS.ALPHA_NUM_SPACE_HYPHEN
          )
        ]
      ]
    });
  }

  // ── Server-side pagination core ─────────────────────────────────────────────

  /**
   * Calls POST /country/page with 0-based page index (Spring convention).
   * Updates rowData and totalRecords from the Page<Country> response.
   */
  public loadPage(page: number, size: number, search: string): void {
    const payload = { page: page - 1, size, search: search ?? '' };
    this.auth.createService('country/page', payload)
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

  // ── Helpers ──────────────────────────────────────────────────────────────────

  getError(controlName: string, label: string): string {
    const control = this.CountryForm.get(controlName);
    if (
      controlName === 'countryName' &&
      control?.errors?.['pattern'] &&
      (control.dirty || control.touched)
    ) {
      return `${label || 'Country Name'} may only contain letters, digits, spaces, hyphens, and underscores.`;
    }
    return getFormError(control, label);
  }

  /** Force country code to uppercase while typing. */
  onCountryCodeInput(): void {
    const control = this.CountryForm.get('countryCode');
    if (control && typeof control.value === 'string') {
      const upper = control.value.toUpperCase();
      if (upper !== control.value) {
        control.setValue(upper, { emitEvent: false });
      }
    }
  }

  // ── CRUD ─────────────────────────────────────────────────────────────────────

  public save(form: any, e: any): void {
    if (form == null) return;
    if (form.valid) {
      const value = form.value;
      const pro   = { ...value };
      pro.countryName = (value['countryName'] ?? '').toString().trim();
      pro['createdBy']   = this.username;
      pro['countryCode'] = (value['countryCode'] ?? '').toString().toUpperCase();

      this.auth.createService('country', pro).then((data: any) => {
        if (data && (data.code === '0000' || data.code === undefined)) {
          this.notifier.notify('success', data?.message || 'Country created successfully.');
          this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
          e.closeModal(data);
        } else {
          this.notifier.notify('error', data?.message || 'Unable to create country.');
        }
      }).catch((err) => {
        console.log(err);
        this.notifier.notify('error', 'Failed to create country.');
      });
    } else {
      form.markAllAsTouched();
      this.cdr.detectChanges();
    }
  }

  public update(row: any, form: any, e: any): void {
    if (form == null) return;
    if (form.valid) {
      row.countryName  = (form.value['countryName'] ?? '').toString().trim();
      row.modifiedBy   = this.username;
      form.value['modifiedBy'] = this.username;

      this.auth.updateService('country', row).then((data: any) => {
        if (data && (data.code === '0000' || data.code === undefined)) {
          this.notifier.notify('success', data?.message || 'Country updated successfully.');
          const responseRow = data?.data ?? {};
          const rowId = responseRow?.id ?? row?.id;
          this.patchCountryRowFromResponse(rowId, responseRow, row);
          e.closeModal(data);
        } else {
          this.notifier.notify('error', data?.message || 'Unable to update country.');
        }
      }).catch((err) => {
        console.log(err);
        this.notifier.notify('error', 'Failed to update country.');
      });
    } else {
      form.markAllAsTouched();
      this.cdr.detectChanges();
    }
  }

  public delete(row: any): void {
    this.auth.deleteService('country', row.id).then((data: any) => {
      const d = data;
      if (d && (d.code === '0000' || d.code === undefined)) {
        this.notifier.notify('success', d?.message || 'Country deleted successfully.');
        this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
      } else if (d.code === '2222') {
        this.notifier.notify('error', 'Unable to delete this Country which is used active State or Region list');
      } else {
        this.notifier.notify('error', 'Unable to delete this Country, Please contact Support Team');
      }
    }).catch((err) => {
      console.log(err);
      this.notifier.notify('error', 'Failed to delete country.');
    });
  }

  // Arrow function preserves component context when invoked as callback from layout.
  public uploadFile = async (file: File): Promise<void> => {
    this.auth.openSpinner();
    const supportedTypes = ['application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'];
    if (!supportedTypes.includes(file.type)) {
      this.notify.notify('error', 'upload only .xlsx file!');
      this.auth.closeSpinner();
      return;
    }
    try {
      const formData = new FormData();
      formData.append('file', file);
      const res: any = await this.auth.uploadAsset('country/fileReader/0', formData);
      if (res?.code === '0000') {
        this.notify.notify('success', res?.message || 'File uploaded successfully.');
        this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
      } else {
        this.notify.notify('error', res?.message || 'Failed to upload file.');
      }
    } catch (err) {
      console.log(err);
      this.notify.notify('error', 'Failed to upload file.');
    } finally {
      this.auth.closeSpinner();
    }
  }

  // ── View / mode helpers ───────────────────────────────────────────────────────

  /** Whether the modal is in view-only mode (show label-value, no inputs). */
  isViewMode(): boolean {
    return this.commonService?.getScreenMode?.() === 'VIEW';
  }

  public setData(row: any, form: any): void {
    this.viewRow = null;
    form.patchValue(row);
    form.get('countryCode').disable();
  }

  view(row: any, form: any): void {
    this.viewRow = row;
    form.patchValue(row);
  }

  new(form: any): void {
    this.viewRow = null;
  }

  // ── Optimistic patch ──────────────────────────────────────────────────────────

  private patchCountryRowFromResponse(
    countryId: any,
    serverData: Record<string, unknown> | null | undefined,
    fallbackRow?: Record<string, unknown>
  ): void {
    if (countryId == null) return;
    const id  = String(countryId);
    const idx = this.rowData.findIndex((c: any) => String(c?.id) === id);
    if (idx === -1) return;
    const safeServerData =
      (serverData && typeof serverData === 'object') ? serverData : {};
    const safeFallbackRow =
      (fallbackRow && typeof fallbackRow === 'object') ? fallbackRow : {};

    // Update only the edited row in memory and avoid re-calling list API.
    this.rowData[idx] = {
      ...this.rowData[idx],
      ...safeFallbackRow,
      ...safeServerData
    };
    this.rowData = [...this.rowData];
  }
}
