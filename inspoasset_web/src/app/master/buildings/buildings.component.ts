import { ActivatedRoute } from '@angular/router';
import { LangService } from './../../lang.service';
import { lang } from '../../../assets/vendor_components/moment/moment';
import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormControl, FormGroup } from '@angular/forms';
import { ColumnConfig } from '../../../app/data/ColumnConfig';
import { MasterScreen } from '../../../app/data/MasterScreen';
import { Permission } from '../../../app/data/Permission';
import { AuthService } from '../../../app/services/auth.service';
import { NotifierService } from 'angular-notifier';
import { AppValidators } from '../../shared/validators/app.validators';
import { getFormError } from '../../shared/utils/form-error.util';
import { VALIDATION } from '../../shared/validators/validation.config';
import { CurdlayoutComponent } from '../curdlayout/curdlayout.component';


@Component({
  selector: 'app-buildings',
  templateUrl: './buildings.component.html',
  styleUrls: ['./buildings.component.css']
})
export class BuildingsComponent {

   superClass!: CurdlayoutComponent;
  public masterScreen: MasterScreen;
  public permission: Permission;
  public columnConfig: ColumnConfig[];
  public rowData: any[] = [];
   public useDropdownActions = true;
  public buildingForm!: FormGroup;
  public username!: string;
  /** Building name max length from validation sheet (readme1): 100 */
  readonly buildingNameMaxLength = VALIDATION.LEN_100;
  public qryList = [];

    // ── Server-side pagination state ────────────────────────────────────────────
  public totalRecords = 0;
  public currentPage  = 1;
  public pageSize     = 10;
  public searchTerm   = '';
  // ───────────────────────────────────────────────────────────────────────────

  constructor(private formBuilder: FormBuilder,
    private notify : NotifierService  , private lang: LangService, private route: ActivatedRoute, private auth: AuthService) {
    this.route.params.subscribe((params: any) => {
      let l = params["language"];
      lang.changeLang(l);
    })
    this.masterScreen = new MasterScreen();
    this.permission = new Permission();
    this.columnConfig = [
      { columnName: 'Building.B-101', columnKey: 'buildingId', dataType: 'String' },
      { columnName: 'Site', columnKey: 'siteId', dataType: 'String' },
      { columnName: 'Building.B-103', columnKey: 'buildingName', dataType: 'String' }]

    this.permission.create = true;
    this.permission.edit = true;
    this.permission.view = true;
    this.permission.delete = true;
    this.permission.uploadFile = true;
    this.permission.downloadFile = true;

    this.masterScreen.id = 'building';
    this.masterScreen.name = 'Building.B-100';
    this.masterScreen.description = 'Enter the data about your new location in the fields below and we will add it to your list.';
    this.masterScreen.permission = this.permission;
    this.masterScreen.columnConfig = this.columnConfig;
    this.masterScreen.header = ["*SITE ID", "SITE", "*BUILDING NAME"];
  }

  ngOnInit() {
    this.fromValidation();
      this.querybranch();
  }

  public fromValidation(): void {
    this.buildingForm = this.formBuilder.group({
      buildingName: [
        '',
        [
          AppValidators.required(),
          AppValidators.minLength(VALIDATION.LEN_2),
          AppValidators.maxLength(VALIDATION.LEN_100),
          AppValidators.pattern(VALIDATION.PATTERN_ALPHA_NUM_SPACE_HYPHEN, VALIDATION.PATTERN_KEYS.ALPHA_NUM_SPACE_HYPHEN)
        ]
      ],
      siteId: ['', [AppValidators.required()]],
    });
  }

  // ── Server-side pagination core ─────────────────────────────────────────────

  /**
   * Calls POST /state/page with 0-based page index (Spring convention).
   * Updates rowData and totalRecords from the Page<State> response.
   */
  public loadPage(page: number, size: number, search: string): void {
    const payload = { page: page - 1, size, search: search ?? '' };
    this.auth.createService('building/page', payload)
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
  // public query(): void {

  //   this.auth.openSpinner();

  //   this.auth.queryService("buildings", {}).then((data: any) => {
  //     this.auth.closeSpinner();
  //     this.rowData = data;
  //   }).catch((err) => {
  //     this.auth.closeSpinner();
  //     console.log(err);
  //   });
  // }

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
      const res: any = await this.auth.uploadAsset("building/fileReader/0", formData);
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

  sites: any;
  public querybranch(): void {
    this.auth.openSpinner();
    this.auth.queryService("sites", {}).then((data: any) => {
      this.auth.closeSpinner();
      this.sites = data;
    }).catch((err) => {
      this.auth.closeSpinner();
      console.log(err);
    });
  }

  public save(form: any, e: any): void {
    const pro = form.value;
    const value: string = (form.value['buildingName'] ?? '').toString().trim();
    pro.buildingName = value;

    if (form != null && form.valid) {
      if (this.isDuplicateBuildingName(value, pro?.siteId)) {
        this.notify.notify('error', 'Building Name already exists for this site.');
        return;
      }
      this.auth.openSpinner();
      this.auth.createService("building", pro).then((data: any) => {
        this.auth.closeSpinner();
        let res = data;
        if (res && (res.code == "0000" || res.code === undefined)) {
          this.notify.notify('success', res?.message || 'Building created successfully.');
          e.closeModal(data);
        //  this.query();
          this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
        } else {
          this.notify.notify('error', res?.message || 'Unable to create building.');
        }
      }).catch((err) => {
        this.auth.closeSpinner();
        console.log(err);
        this.notify.notify('error', 'Failed to create building.');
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


  public update(row: any, form: any, e: any): void {
    const value: string = (form.value['buildingName'] ?? '').toString().trim();
    row.buildingName = value;
    row.siteId = form.value['siteId'];
    if (form != null && form.valid) {
      if (this.isDuplicateBuildingName(value, row?.siteId, row?.buildingId)) {
        this.notify.notify('error', 'Building Name already exists for this site.');
        return;
      }
      this.auth.openSpinner();
      this.auth.updateService("building", row).then((data: any) => {
        this.auth.closeSpinner();
        if (data && (data.code === '0000' || data.code === undefined)) {
          this.notify.notify('success', data?.message || 'Building updated successfully.');
          const responseRow = data?.data ?? {};
          const rowId = responseRow?.buildingId ?? row?.buildingId;
          this.patchBuildingRowFromResponse(rowId, responseRow, row);
          e.closeModal(data);
        } else {
          this.notify.notify('error', data?.message || 'Unable to update building.');
        }
      }).catch((err) => {
        this.auth.closeSpinner();
        console.log(err);
        this.notify.notify('error', 'Failed to update building.');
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


  public delete(row: any): void {
    this.auth.openSpinner();
    this.auth.deleteService("building", row.buildingId).then((data: any) => {

      if(data.code == "0000"){
        this.auth.closeSpinner();
       // this.query();
        this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
        this.notify.notify('success', data?.message || 'Deleted Successfully');
      } else {
        this.auth.closeSpinner();
        this.notify.notify('error', data?.message || 'Unable to delete record');
      }
    }).catch((err) => {
      this.auth.closeSpinner();
     // this.query();
      this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
      console.log(err);
      this.notify.notify('error', 'Failed to delete building.');
    });
  }



  /**
   *
   * @param row
   * @param form
   */
  public setData(row: any, form: any): void {
    form.patchValue(row);

  }



  view(row: any, form: any) {
    form.patchValue(row);

  }


  new(form: any) {
    this.qryList = [];
  }

  getError(controlName: string, label?: string): string {
    const control = this.buildingForm.get(controlName);
    if (controlName === 'buildingName' && control?.errors?.['pattern'] && (control.dirty || control.touched)) {
      return `${label || 'Building Name'} may only contain letters, digits, spaces, hyphens, and underscores.`;
    }
    return getFormError(this.buildingForm.get(controlName), label);
  }

  private isDuplicateBuildingName(buildingName: string, siteId: any, currentBuildingId?: any): boolean {
    const normalizedName = (buildingName ?? '').toString().trim().toLowerCase();
    const normalizedSiteId = String(siteId ?? '');
    return this.rowData.some((building: any) => {
      const sameId = currentBuildingId != null && String(building?.buildingId) === String(currentBuildingId);
      if (sameId) {
        return false;
      }
      const existingSiteId = String(building?.siteId ?? '');
      const existingName = (building?.buildingName ?? '').toString().trim().toLowerCase();
      return existingSiteId === normalizedSiteId && existingName === normalizedName;
    });
  }

  private patchBuildingRowFromResponse(
    buildingId: any,
    serverData: Record<string, unknown> | null | undefined,
    fallbackRow?: Record<string, unknown>
  ): void {
    if (buildingId == null) return;
    const id = String(buildingId);
    const idx = this.rowData.findIndex((b: any) => String(b?.buildingId) === id);
    if (idx === -1) return;

    const safeServerData =
      (serverData && typeof serverData === 'object') ? serverData : {};
    const safeFallbackRow =
      (fallbackRow && typeof fallbackRow === 'object') ? fallbackRow : {};

    // Update only edited row locally; avoid calling building list API after edit.
    this.rowData[idx] = {
      ...this.rowData[idx],
      ...safeFallbackRow,
      ...safeServerData
    };
    this.rowData = [...this.rowData];
  }
}
