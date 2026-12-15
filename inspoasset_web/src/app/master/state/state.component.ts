import { ActivatedRoute } from '@angular/router';
import { LangService } from './../../lang.service';
import { ChangeDetectorRef, Component, OnInit } from '@angular/core';
import { Validators, FormBuilder, FormGroup } from '@angular/forms';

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


export class Country {
  countryCode!: string;
  countryName!: string;
}

export class State {
  stateCode!: string;
  stateName!: string;
  countryCode!: string;
}

export class District {
  cityCode!: string;
  cityName!: string;
  stateCode!: string;
  countryCode!: string;
}

@Component({
  selector: 'app-state',
  templateUrl: './state.component.html',
  styleUrls: ['./state.component.css']
})
export class StateComponent implements OnInit {

  public masterScreen: MasterScreen;
  public permission: Permission;
  public columnConfig: ColumnConfig[] = [];
  public rowData: any[] = [];
  public StateFrom!: FormGroup;
  public user = new User();
  public useDropdownActions = true;
  public username!: string;
  public Countries: Country[] = [];
  superClass!: CurdlayoutComponent;
  private readonly notifier: NotifierService;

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
    private lang: LangService,
    private route: ActivatedRoute,
    notifierService: NotifierService,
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
      { columnName: 'State Id',           columnKey: 'id',          dataType: 'String' },
      { columnName: 'STATE.S-100',  columnKey: 'stateCode',   dataType: 'String' },
      { columnName: 'CITY.C-108',   columnKey: 'stateName',   dataType: 'String' },
      { columnName: 'Country Code', columnKey: 'countryCode', dataType: 'String' },
    ];

    this.permission.create       = true;
    this.permission.edit         = true;
    this.permission.view         = true;
    this.permission.delete       = true;
    this.permission.uploadFile   = true;
    this.permission.downloadFile = true;

    this.masterScreen.id           = 'State';
    this.masterScreen.name         = 'STATE.S-103';
    this.masterScreen.description  = 'State';
    this.masterScreen.permission   = this.permission;
    this.masterScreen.columnConfig = this.columnConfig;
    this.masterScreen.header       = ['*STATE CODE', '*STATE NAME', '*COUNTRY CODE', 'COUNTRY NAME'];
  }

  roleId = null;

  ngOnInit(): void {
    this.fromValidation();
    if (this.auth.get_loginstatus()) {
      const d = localStorage.getItem('astarax_user');
      if (d !== null) {
        const user   = JSON.parse(d);
        this.username = user['email'];
        this.roleId   = user['roleId'];
      }
    }
    this.queryCountry();
  }

  // ── Validation constants ─────────────────────────────────────────────────────

  /** Max length for state code (alphanumeric/hyphen, 2–10). */
  readonly stateCodeMaxLength = 10;
  /** Max length for state name from validation sheet. */
  readonly stateNameMaxLength = VALIDATION.LEN_100;

  public fromValidation(): void {
    this.StateFrom = this.formBuilder.group({
      stateCode: [
        '',
        [
          Validators.required,
          Validators.minLength(2),
          Validators.maxLength(this.stateCodeMaxLength),
          Validators.pattern(/^[a-zA-Z0-9-]+$/),
          SingleSpaceValidator.cannotContainSpace
        ]
      ],
      stateName: [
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
      ],
      countryCode: [null, Validators.required],
    });
  }

  // ── Server-side pagination core ─────────────────────────────────────────────

  /**
   * Calls POST /state/page with 0-based page index (Spring convention).
   * Updates rowData and totalRecords from the Page<State> response.
   */
  public loadPage(page: number, size: number, search: string): void {
    const payload = { page: page - 1, size, search: search ?? '' };
    this.auth.createService('state/page', payload)
      .then((data: any) => {
        this.rowData      = data.content       ?? [];
        this.totalRecords = data.totalElements ?? 0;
        // Keep curdlayout's pagination-controls in sync with the real server total
        if (this.superClass) {
          this.superClass.config.totalItems = this.totalRecords;
        }
      })
      .catch((err: any) => {
        console.log(err);
      });
  }

  /**
   * Entry point called by curdlayout on init via [query] binding.
   * Uses queryHandler (arrow fn) so `this` is always the component.
   */
  public query(superClass?: any): void {
    if (superClass) this.superClass = superClass;
    this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
  }

  /** Handles (pageChanged) output from curdlayout. */
  public onPageChange(page: number): void {
    this.currentPage = page;
    this.loadPage(page, this.pageSize, this.searchTerm);
  }

  /** Handles (searchChanged) output from curdlayout (already debounced inside curdlayout). */
  public onSearch(term: string): void {
    this.searchTerm  = term;
    this.currentPage = 1;
    this.loadPage(1, this.pageSize, term);
  }

  // ── Handler arrow functions (preserve `this` when passed as @Input callbacks) ──

  /**
   * WHY arrow functions:
   * Angular passes these as plain function references to curdlayout via @Input.
   * Without arrow functions, `this` inside save/update/query would be the
   * curdlayout instance, not StateComponent, breaking all service calls.
   */
  saveHandler   = (form: any, e: any)           => this.save(form, e);
  updateHandler = (row: any, form: any, e: any) => this.update(row, form, e);
  queryHandler  = (superClass: any)             => this.query(superClass);
  deleteHandler = (row: any)                    => this.delete(row);
  newHandler    = (form: any)                   => this.new(form);
  viewHandler   = (row: any, form: any)         => this.view(row, form);
  setDataHandler= (row: any, form: any)         => this.setData(row, form);

  // ── Helpers ──────────────────────────────────────────────────────────────────

  getError(controlName: string, label: string): string {
    const control = this.StateFrom.get(controlName);
    if (
      controlName === 'stateName' &&
      control?.errors?.['pattern'] &&
      (control.dirty || control.touched)
    ) {
      return `${label || 'State Name'} may only contain letters, digits, spaces, hyphens, and underscores.`;
    }
    return getFormError(control, label);
  }

  onStateCodeInput(): void {
    const control = this.StateFrom.get('stateCode');
    if (control && typeof control.value === 'string') {
      const upper = control.value.toUpperCase();
      if (upper !== control.value) control.setValue(upper, { emitEvent: false });
    }
  }

  // ── Master data ───────────────────────────────────────────────────────────────

  public queryCountry(): void {
    this.auth.queryService('countries', {}).then((data: any) => {
      this.Countries = data;
    }).catch((err: any) => {
      console.log(err);
    });
  }

  // ── File upload ───────────────────────────────────────────────────────────────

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
      const res: any = await this.auth.uploadAsset('state/fileReader/0', formData);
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

  // ── CRUD ──────────────────────────────────────────────────────────────────────

  public save(form: any, e: any): void {
    if (form == null) return;
    if (form.valid) {
      const value = form.value;
      const pro   = { ...value };
      pro.stateName   = (value['stateName']  ?? '').toString().trim();
      pro.stateCode   = (value['stateCode']  ?? '').toString().toUpperCase();
      pro.createdBy   = this.username;

      this.auth.createService('state', pro).then((data: any) => {
        if (data && (data.code === '0000' || data.code === undefined)) {
          this.notifier.notify('success', data?.message || 'State created successfully.');
          this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
          e.closeModal(data);
        } else {
          this.notifier.notify('error', data?.message || 'Unable to create state.');
        }
      }).catch((err: any) => {
        console.log(err);
        this.notifier.notify('error', 'Failed to create state.');
      });
    } else {
      form.markAllAsTouched();
      this.cdr.detectChanges();
    }
  }

  public update(row: any, form: any, e: any): void {
    if (form == null) return;
    if (form.valid) {
      row.stateName   = (form.value['stateName']  ?? '').toString().trim();
      row.countryCode = form.value['countryCode'];
      row.modifiedBy  = this.username;

      this.auth.updateService('state', row).then((data: any) => {
        if (data && (data.code === '0000' || data.code === undefined)) {
          this.notifier.notify('success', data?.message || 'State updated successfully.');
          const responseRow = data?.data ?? {};
          const rowId = responseRow?.id ?? row?.id;
          this.patchStateRowFromResponse(rowId, responseRow, row);
          e.closeModal(data);
        } else {
          this.notifier.notify('error', data?.message || 'Unable to update state.');
        }
      }).catch((err: any) => {
        console.log(err);
        this.notifier.notify('error', 'Failed to update state.');
      });
    } else {
      form.markAllAsTouched();
      this.cdr.detectChanges();
    }
  }

  public delete(row: any): void {
    this.auth.deleteService('state', row.id).then((data: any) => {
      const d = data;
      if (d && (d.code === '0000' || d.code === undefined)) {
        this.notifier.notify('success', d?.message || 'State deleted successfully.');
        this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
      } else if (d.code === '2222') {
        this.notifier.notify('error', 'Unable to delete this State which is used active city list');
      } else {
        this.notifier.notify('error', 'Unable to delete this State, Please contact Support Team');
      }
    }).catch((err: any) => {
      console.log(err);
      this.notifier.notify('error', 'Failed to delete state.');
    });
  }

  // ── View / mode helpers ───────────────────────────────────────────────────────

  /** Whether the modal is in view-only mode (show label-value, no inputs). */
  isViewMode(): boolean {
    return this.commonService?.getScreenMode?.() === 'VIEW';
  }

  public setData(row: any, form: any): void {
    this.viewRow = null;
    form.patchValue(row);
    form.get('stateCode').disable();
  }

  view(row: any, form: any): void {
    this.viewRow = row;
    form.patchValue(row);
  }

  new(form: any): void {
    this.viewRow = null;
  }

  // ── Optimistic patch ──────────────────────────────────────────────────────────

  private patchStateRowFromResponse(
    stateId: any,
    serverData: Record<string, unknown> | null | undefined,
    fallbackRow?: Record<string, unknown>
  ): void {
    if (stateId == null) return;
    const id  = String(stateId);
    const idx = this.rowData.findIndex((s: any) => String(s?.id) === id);
    if (idx === -1) return;

    const safeServerData =
      (serverData && typeof serverData === 'object') ? serverData : {};
    const safeFallbackRow =
      (fallbackRow && typeof fallbackRow === 'object') ? fallbackRow : {};

    // Update only edited row locally; avoid calling state list API.
    this.rowData[idx] = {
      ...this.rowData[idx],
      ...safeFallbackRow,
      ...safeServerData
    };
    this.rowData = [...this.rowData];
  }
}
