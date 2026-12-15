import { ActivatedRoute } from '@angular/router';
import { LangService } from 'src/app/lang.service';
import { Component,ElementRef,ViewChild, OnInit } from '@angular/core';
import { FormBuilder, FormControl, FormGroup } from '@angular/forms';
import { Router } from '@angular/router';
import { ColumnConfig } from '../../data/ColumnConfig';
import { MasterScreen } from '../../data/MasterScreen';
import { Permission } from '../../data/Permission';
import { User } from '../../data/user';
import { AuthService } from '../../services/auth.service';
import { CurdlayoutComponent } from '../curdlayout/curdlayout.component';
import { NotifierService } from 'angular-notifier';
import { AppValidators } from '../../shared/validators/app.validators';
import { getFormError } from '../../shared/utils/form-error.util';
import { VALIDATION } from '../../shared/validators/validation.config';

@Component({
  selector: 'app-asset-type',
  templateUrl: './asset-type.component.html',
  styleUrls: ['./asset-type.component.scss']
})
export class AssetTypeComponent implements OnInit {

  public masterScreen: MasterScreen;
  public permission: Permission;
  public columnConfig: ColumnConfig[];
  public rowData = [];
  public assetTypeForm!: FormGroup;
  public user = new User();
  public username!: string;
   public useDropdownActions = true;
  superClass!: CurdlayoutComponent;
  roleId = null;
  readonly assetTypeMaxLength = VALIDATION.LEN_100;
    // ── Server-side pagination state ────────────────────────────────────────────
  public totalRecords = 0;
  public currentPage  = 1;
  public pageSize     = 10;
  public searchTerm   = '';
  // ───────────────────────────────────────────────────────────────────────────

  submitFlag = false;
  constructor(private formBuilder: FormBuilder,
    private notify : NotifierService , private auth: AuthService, private lang: LangService, private route: ActivatedRoute, private routes: Router,elementRef: ElementRef) {
    this.masterScreen = new MasterScreen();
    this.permission = new Permission();
    this.route.params.subscribe((params:any) =>{
      let l = params["language"];
      lang.changeLang(l);
    })

    this.columnConfig = [
      { columnName: "Asset Type ID", columnKey: 'id', dataType: 'String' },
      { columnName: 'AssetState.AS-102', columnKey: 'assetType', dataType: 'String' },
    ];


    this.permission.create = true;
    this.permission.edit = true;
    this.permission.view = false;
    this.permission.delete = true;
    this.permission.uploadFile= true;
    this.permission.downloadFile = true;

    this.masterScreen.id = 'Asset Type';
    this.masterScreen.name = 'AssetState.AS-102';
    this.masterScreen.description = 'Manage asset categories and types.';
    this.masterScreen.permission = this.permission;
    this.masterScreen.columnConfig = this.columnConfig;
    this.masterScreen.header = ["*ASSET TYPES"];
  }

  // ── Server-side pagination core ─────────────────────────────────────────────

  /**
   * Calls POST /country/page with 0-based page index (Spring convention).
   * Updates rowData and totalRecords from the Page<Country> response.
   */
  public loadPage(page: number, size: number, search: string): void {
    const payload = { page: page - 1, size, search: search ?? '' };
    this.auth.createService('asset-type/page', payload)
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
  ngOnInit(): void {

    this.fromValidation();
    if (this.auth.get_loginstatus() ) {
      let d = localStorage.getItem('user');
      if (d != null) {
        var user = JSON.parse(d);
        this.username = user['email'];
        this.roleId = user['roleId'];
      }
    }
  }

  public fromValidation(): void {
    this.assetTypeForm = this.formBuilder.group({
      id: [null],
      assetType: [
        '',
        [
          AppValidators.required(),
          AppValidators.minLength(VALIDATION.LEN_2),
          AppValidators.maxLength(VALIDATION.LEN_100),
          AppValidators.pattern(VALIDATION.PATTERN_ALPHA_NUM_SPACE_HYPHEN, VALIDATION.PATTERN_KEYS.ALPHA_NUM_SPACE_HYPHEN)
        ]
      ]
    });
  }

    /**
   *
   * @param superClass
   *
   *
   */
    // public query(superClass?: any): void {
    //   this.superClass = superClass;
    //   this.auth.queryService("assettypes", {}).then((data:any) => {
    //     this.rowData = data;
    //     // this.superClass.reload();
    //   }).catch((err) => {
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
        const res: any = await this.auth.uploadAsset("assetType/fileReader/0", formData);
        if (res?.code === "0000") {
          this.notify.notify("success", res?.message || "File uploaded successfully.");
          this.query();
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

      /**
   *
   * @param form
   *
   *
   * @param e
   */
  public save(form: any, e: any): void {
    const pro = form.value;
    pro.assetType = (form.value['assetType'] ?? '').toString().trim();
    if (form != null && form.valid) {
      this.auth.createService("assettype", pro).then((data:any) => {
        if (data && (data.code === '0000' || data.code === undefined)) {
          this.notify.notify('success', data?.message || 'Asset type created successfully.');
         // this.query(this.superClass);
          this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
          e.closeModal(data);
        } else {
          this.notify.notify('error', data?.message || 'Unable to create asset type.');
        }
      }).catch((err) => {
        console.log(err);
        this.notify.notify('error', 'Failed to create asset type.');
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
    *
    * @param row
    *
    * @param form
    * @param e
    */
  public update(row: any, form: any, e: any): void {
    row.assetType = (form.value['assetType'] ?? '').toString().trim();
    if (form != null && form.valid) {

      this.auth.updateService("assettype", row).then((data:any) => {
        if (data && (data.code === '0000' || data.code === undefined)) {
          this.notify.notify('success', data?.message || 'Asset type updated successfully.');
          if (data?.code === '0000' && data?.data != null) {
            this.patchAssetTypeRowFromResponse(row?.id, data.data);
          }
          e.closeModal(data);
        } else {
          this.notify.notify('error', data?.message || 'Unable to update asset type.');
        }
      }).catch((err) => {
        console.log(err);
        this.notify.notify('error', 'Failed to update asset type.');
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
   *
   * @param row
   *
   */
  public delete(row: any): void {
    this.auth.deleteService("assettype", row.id).then((data:any) => {
      if (data && (data.code === '0000')) {
        this.notify.notify('success', data?.message || 'Asset type deleted successfully.');
       // this.query(this.superClass);
        this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
      } else {
        this.notify.notify('error', data?.message || 'Unable to delete asset type.');
      }
    }).catch((err) => {
      console.log(err);
      this.notify.notify('error', 'Failed to delete asset type.');
    });
  }



  /**
   *
   * @param row
   * @param form
   */
  public setData(row: any, form: any): void {
    form.patchValue(row);
    form.get("id").disable();
  }



  view(row: any, form: any) {
    form.patchValue(row);
  }


  new(form: any) {

  }


  getError(controlName: string, label?: string): string {
    return getFormError(this.assetTypeForm.get(controlName), label);
  }

  private patchAssetTypeRowFromResponse(assetTypeId: any, serverData: Record<string, unknown>): void {
    if (assetTypeId == null || !serverData || typeof serverData !== 'object') {
      return;
    }
    const id = String(assetTypeId);
    const idx = this.rowData.findIndex((r: any) => String(r?.id) === id);
    if (idx === -1) {
      return;
    }
    Object.assign(this.rowData[idx], serverData);
  }
}
