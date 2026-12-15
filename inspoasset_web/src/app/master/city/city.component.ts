import { ActivatedRoute } from '@angular/router';
import { LangService } from './../../lang.service';
import { ChangeDetectorRef, Component, OnInit } from '@angular/core';
import { Validators, FormBuilder, FormGroup } from '@angular/forms';

import { NotifierService } from 'angular-notifier';
import { Router } from '@angular/router';
import { MasterScreen } from '../../data/MasterScreen';
import { Permission } from '../../data/Permission';
import { User } from '../../data/user';
import { CurdlayoutComponent, SingleSpaceValidator } from '../curdlayout/curdlayout.component';
import { AuthService } from '../../services/auth.service';
import { CommonService } from '../../services/common.service';
import { ColumnConfig } from '../../data/ColumnConfig';
import { Country, State } from '../state/state.component';
import { AppValidators } from '../../shared/validators/app.validators';
import { VALIDATION } from '../../shared/validators/validation.config';
import { getFormError } from '../../shared/utils/form-error.util';

@Component({
  selector: 'app-city',
  templateUrl: './city.component.html',
  styleUrls: ['./city.component.css']
})
export class CityComponent implements OnInit {

  public masterScreen: MasterScreen;
  public permission: Permission;
  public columnConfig :ColumnConfig[] = [];
  public rowData: any[] = [];
  public CityForm!: FormGroup;
  public useDropdownActions = true;
  public user = new User();
  public username!: string ;
  superClass: CurdlayoutComponent | undefined;
  private readonly notifier: NotifierService;

  Countries: Country[] = [];
  States :State[] = [];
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
    private auth: AuthService,
    private commonService: CommonService,
    private route: ActivatedRoute,
    private routes: Router,
    private cdr: ChangeDetectorRef
  ) {
    this.notifier = notifierService;
    this.route.params.subscribe((params:any) =>{
      let l = params["language"];
      lang.changeLang(l);
    })

    this.masterScreen = new MasterScreen();
    this.permission = new Permission();
    this.columnConfig = [
      { columnName: 'CityId', columnKey: 'id', dataType: 'String' },
      { columnName: 'CITY.C-110', columnKey: 'cityCode', dataType: 'String' },
      { columnName: 'CONDITION.C-103', columnKey: 'cityName', dataType: 'String' },
      { columnName: 'State Code', columnKey: 'stateCode', dataType: 'String' },
      { columnName: 'Country Code', columnKey: 'countryCode', dataType: 'String' },
    ];

    this.permission.create = true;
    this.permission.edit = true;
    this.permission.view = true;
    this.permission.delete = true;
    this.permission.uploadFile = true;
    this.permission.downloadFile = true;

    this.masterScreen.id = 'City';
    this.masterScreen.name = 'CITY.C-111';
    this.masterScreen.description = 'District';
    this.masterScreen.permission = this.permission;
    this.masterScreen.columnConfig = this.columnConfig;
    this.masterScreen.header = ["*CITY CODE", "*CITY NAME", "*COUNTRY CODE", "*STATE CODE"];
  }
  roleId = null;

  ngOnInit() {
    this.fromValidation();
    this.queryCountry();
  }



  /** Max length for city code (alphanumeric/hyphen, 2–10). */
  readonly cityCodeMaxLength = 10;
  readonly cityNameMaxLength = VALIDATION.LEN_100;

  public fromValidation(): void {
    this.CityForm = this.formBuilder.group({
      cityCode: [
        '',
        [
          Validators.required,
          Validators.minLength(2),
          Validators.maxLength(this.cityCodeMaxLength),
          Validators.pattern(/^[a-zA-Z0-9-]+$/),
          SingleSpaceValidator.cannotContainSpace
        ]
      ],
      cityName: [
        '',
        [
          AppValidators.required(),
          AppValidators.minLength(VALIDATION.LEN_2),
          AppValidators.maxLength(VALIDATION.LEN_100),
          AppValidators.pattern(VALIDATION.PATTERN_ALPHA_NUM_SPACE_HYPHEN, VALIDATION.PATTERN_KEYS.ALPHA_NUM_SPACE_HYPHEN)
        ]
      ],
      stateCode: [null, Validators.required],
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
    this.auth.createService('city/page', payload)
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

  getError(controlName: string, label: string): string {
    const control = this.CityForm.get(controlName);
    if (controlName === 'cityName' && control?.errors?.['pattern'] && (control.dirty || control.touched)) {
      return `${label || 'City Name'} may only contain letters, digits, spaces, hyphens, and underscores.`;
    }
    return getFormError(control, label);
  }

  onCityCodeInput(): void {
    const control = this.CityForm.get('cityCode');
    if (control && typeof control.value === 'string') {
      const upper = control.value.toUpperCase();
      if (upper !== control.value) control.setValue(upper, { emitEvent: false });
    }
  }

  // public query(superClass?: any): void {
  //   this.superClass = superClass;
  //   this.auth.queryService("cities", {}).then((data:any) => {
  //     this.rowData = data;
  //     // this.superClass?.reload();
  //   }).catch((err) => {
  //     console.log(err);
  //   });

  // }

  public queryCountry(): void {
    this.auth.queryService("countries", {}).then((data:any) => {
      this.Countries = data;
    }).catch((err:any) => {
      console.log(err);
    });
  }

  public uploadFile = async (file: File): Promise<void> => {
    this.auth.openSpinner();
    const supportedTypes: string[] = ["application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"];
    if (!supportedTypes.includes(file.type)) {
      this.notify.notify("error", "upload only .xlsx file!");
      this.auth.closeSpinner();
      return;
    }
    try {
      const formData = new FormData();
      formData.append("file", file);
      const res: any = await this.auth.uploadAsset("city/fileReader/0", formData);
      if (res?.code === "0000") {
        this.notify.notify("success", res?.message || "File uploaded successfully.");
       // this.query();
       this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
      } else {
        this.notify.notify("error", res?.message || "Failed to upload file.");
      }
    } catch (err) {
      console.log(err);
      this.notify.notify("error", "Failed to upload file.");
    } finally {
      this.auth.closeSpinner();
    }
  }

  TempCountryCode : any = null;
  getStates(countryCode: any) {
   //  let countryCode = (<HTMLInputElement>event.target).value;
     this.States = []
     if(this.TempCountryCode!=null){
      countryCode = this.TempCountryCode.value;
    }
    this.auth.queryService("state/country/" + countryCode, {}).then((data:any) => {
      this.States = data;
    }).catch((err) => {
      console.log(err);
    });

  }

  public save(form: any, e: any): void {
    if (form == null) return;
    if (form.valid) {
      const value = form.value;
      const pro = { ...value };
      pro.cityName = (value['cityName'] ?? '').toString().trim();
      pro['createdBy'] = this.username;
      pro['cityCode'] = (value['cityCode'] ?? '').toString().toUpperCase();
      this.auth.createService("city", pro).then((data: any) => {
        if (data && (data.code === '0000' || data.code === undefined)) {
          this.notifier.notify('success', data?.message || 'City created successfully.');
       //   this.query(this.superClass);
       this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
          e.closeModal(data);
        } else {
          this.notifier.notify('error', data?.message || 'Unable to create city.');
        }
      }).catch((err) => {
        console.log(err);
        this.notifier.notify('error', 'Failed to create city.');
      });
    } else {
      form.markAllAsTouched();
      this.cdr.detectChanges();
    }
  }

  /**
    *
    * @param row
    *
    * @param form
    * @param e
    */
  public update(row: any, form: any, e: any): void {
    if (form == null) return;
    if (form.valid) {
      row.cityName = (form.value['cityName'] ?? '').toString().trim();
      row.countryCode = form.value['countryCode'];
      row.stateCode = form.value['stateCode'];
      form.value['modifiedBy'] = this.username;
      row.modifiedBy = form.value['modifiedBy'];
      this.auth.updateService("city", row).then((data: any) => {
        if (data && (data.code === '0000' || data.code === undefined)) {
          this.notifier.notify('success', data?.message || 'City updated successfully.');
          const responseRow = data?.data ?? {};
          const rowId = responseRow?.id ?? row?.id;
          this.patchCityRowFromResponse(rowId, responseRow, row);
          e.closeModal(data);
        } else {
          this.notifier.notify('error', data?.message || 'Unable to update city.');
        }
      }).catch((err) => {
        console.log(err);
        this.notifier.notify('error', 'Failed to update city.');
      });
    } else {
      form.markAllAsTouched();
      this.cdr.detectChanges();
    }
  }

  public delete(row: any): void {
    this.auth.deleteService("city", row.id).then((data:any) => {
      let d = data;
      if (d && (d.code == "0000" || d.code === undefined)) {
        this.notifier.notify('success', d?.message || 'City deleted successfully.');
       // this.query(this.superClass);
       this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
      }
      else {
        this.notifier.notify('error', d?.message || 'Unable to delete this City, Please contact Support Team');
      }

    }).catch((err) => {
      console.log(err);
      this.notifier.notify('error', 'Failed to delete city.');
    });
  }

  /**
   *
   * @param row
   * @param form
   */


  /** Whether the modal is in view-only mode (show label-value, no inputs). */
  isViewMode(): boolean {
    return this.commonService?.getScreenMode?.() === 'VIEW';
  }

  setData(row: any, form: any): void {
    this.viewRow = null;
    form.patchValue(row);
    form.get("cityCode").disable();
    this.TempCountryCode = form.controls['countryCode'];
    var element: any = document.getElementById('Country Code');
    if (element) {
      var event = new Event('change');
      element.dispatchEvent(event);
    }
  }

  view(row: any, form: any) {
    this.viewRow = row;
    form.patchValue(row);
  }

  new(form: any) {
    this.viewRow = null;
  }

  // ── Optimistic patch ──────────────────────────────────────────────────────────

  private patchCityRowFromResponse(
    cityId: any,
    serverData: Record<string, unknown> | null | undefined,
    fallbackRow?: Record<string, unknown>
  ): void {
    if (cityId == null) return;
    const id = String(cityId);
    const idx = this.rowData.findIndex((c: any) => String(c?.id) === id);
    if (idx === -1) return;

    const safeServerData =
      (serverData && typeof serverData === 'object') ? serverData : {};
    const safeFallbackRow =
      (fallbackRow && typeof fallbackRow === 'object') ? fallbackRow : {};

    // Update only edited row locally; avoid city list API call after edit.
    this.rowData[idx] = {
      ...this.rowData[idx],
      ...safeFallbackRow,
      ...safeServerData
    };
    this.rowData = [...this.rowData];
  }
}

