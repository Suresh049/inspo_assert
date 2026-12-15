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
import { CommonService } from '../../services/common.service';
import { CurdlayoutComponent } from '../curdlayout/curdlayout.component';
import { NotifierService } from 'angular-notifier';
import { AppValidators } from '../../shared/validators/app.validators';
import { getFormError } from '../../shared/utils/form-error.util';
import { VALIDATION } from '../../shared/validators/validation.config';

@Component({
  selector: 'app-asset-state',
  templateUrl: './asset-state.component.html',
  styleUrls: ['./asset-state.component.scss']
})
export class AssetStateComponent implements OnInit {
  public masterScreen: MasterScreen;
  public permission: Permission;
  public columnConfig: ColumnConfig[];
  public rowData = [];
   public useDropdownActions = true;
  public assetStateForm!: FormGroup;
  public user = new User();
  public username!: string;
  superClass!: CurdlayoutComponent;
  roleId = null;
  readonly assetStateMaxLength = VALIDATION.LEN_100;
  readonly descriptionMaxLength = VALIDATION.LEN_500;
  viewRow: any = null;

        // ── Server-side pagination state ────────────────────────────────────────────
  public totalRecords = 0;
  public currentPage  = 1;
  public pageSize     = 10;
  public searchTerm   = '';
  // ───────────────────────────────────────────────────────────────────────────

  submitFlag=false;
  constructor(private formBuilder: FormBuilder,
    private notify : NotifierService  , private auth: AuthService, private commonService: CommonService, private lang: LangService, private route: ActivatedRoute, private routes: Router,elementRef: ElementRef) {
    this.masterScreen = new MasterScreen();
    this.permission = new Permission();
    this.route.params.subscribe((params:any) =>{
      let l = params["language"];
      lang.changeLang(l);
    })

    this.columnConfig = [
      { columnName: "Asset State ID", columnKey: 'assetStateId', dataType: 'String' },
      { columnName: 'CLASSIFICATION.C-101', columnKey: 'assetState', dataType: 'String' },
    ];


    this.permission.create = true;
    this.permission.edit = true;
    this.permission.view = true;
    this.permission.delete = true;
    this.permission.uploadFile = true;
    this.permission.downloadFile = true;

    this.masterScreen.id = 'Asset State';
    this.masterScreen.name = 'AssetState.AS-100';
    this.masterScreen.description = 'Define asset lifecycle states.';
    this.masterScreen.permission = this.permission;
    this.masterScreen.columnConfig = this.columnConfig;
    this.masterScreen.header = ["*STATUS", "DESCRIPTION"];
  }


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
    this.assetStateForm = this.formBuilder.group({
      id: [null],
      assetState: [
        '',
        [
          AppValidators.required(),
          AppValidators.minLength(VALIDATION.LEN_2),
          AppValidators.maxLength(VALIDATION.LEN_100),
          AppValidators.pattern(VALIDATION.PATTERN_ALPHA_NUM_SPACE_HYPHEN, VALIDATION.PATTERN_KEYS.ALPHA_NUM_SPACE_HYPHEN)
        ]
      ],
      assetStateDescription: [
        '',
        [
          AppValidators.maxLength(VALIDATION.LEN_500)
        ]
      ],
    });
  }

  // ── Server-side pagination core ─────────────────────────────────────────────

  /**
   * Calls POST /country/page with 0-based page index (Spring convention).
   * Updates rowData and totalRecords from the Page<Country> response.
   */
  public loadPage(page: number, size: number, search: string): void {
    const payload = { page: page - 1, size, search: search ?? '' };
    this.auth.createService('asset-state/page', payload)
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
   *
   * @param superClass
   *
   *
   */
        // public query(superClass?: any): void {
        //   this.superClass = superClass;
        //   this.auth.queryService("assetstates", {}).then((data:any) => {
        //     this.rowData = data;
        //   }).catch((err) => {
        //     console.log(err);
        //   });
        // }


          /**
       *
       * @param form
       *
       *
       * @param e
       */
      public save(form: any, e: any): void {
        const pro = form.value;
        pro.assetState = (form.value['assetState'] ?? '').toString().trim();
        pro.assetStateDescription = (form.value['assetStateDescription'] ?? '').toString().trim();
        if (form != null && form.valid) {
          this.auth.createService("assetstate", pro).then((data:any) => {
            if (data && (data.code === '0000' || data.code === undefined)) {
              this.notify.notify('success', data?.message || 'Asset state created successfully.');
              //this.query(this.superClass);
              this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
              e.closeModal(data);
            } else {
              this.notify.notify('error', data?.message || 'Unable to create asset state.');
            }
          }).catch((err) => {
            console.log(err);
            this.notify.notify('error', 'Failed to create asset state.');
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
          const res: any = await this.auth.uploadAsset("assetState/fileReader/0", formData);
          if (res?.code === "0000") {
            this.notify.notify("success", res?.message || "File uploaded successfully.");
          //  this.query();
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

      /**
        *
        * @param row
        *
        * @param form
        * @param e
        */
      public update(row: any, form: any, e: any): void {
        const payload = {
          ...row,
          assetState: (form.value['assetState'] ?? '').toString().trim(),
          assetStateDescription: (form.value['assetStateDescription'] ?? '').toString().trim()
        };
        if (form != null && form.valid) {

          this.auth.updateService("assetstate", payload).then((data:any) => {
            if (data && (data.code === '0000' || data.code === undefined)) {
              this.notify.notify('success', data?.message || 'Asset state updated successfully.');
              if (data?.code === '0000' && data?.data != null) {
                this.patchAssetStateRowFromResponse(row?.assetStateId, data.data);
              } else {
                this.patchAssetStateRowFromResponse(row?.assetStateId, {
                  assetState: payload.assetState,
                  assetStateDescription: payload.assetStateDescription
                });
              }
              e.closeModal(data);
            } else {
              this.notify.notify('error', data?.message || 'Unable to update asset state.');
            }
          }).catch((err) => {
            console.log(err);
            this.notify.notify('error', 'Failed to update asset state.');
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
    const id = row.assetStateId;

    if (!id || id === 'undefined' || id === 'null') {
        console.warn('Invalid asset state ID — delete aborted');
        return;
    }

    this.auth.deleteService('assetstate', id).then((data: any) => {
        if (data && (data.code === '0000' || data.code === undefined)) {
            this.notify.notify('success', data?.message || 'Asset state deleted successfully.');
          //  this.query(this.superClass);
          this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
        } else {
            this.notify.notify('error', data?.message || 'Unable to delete asset state.');
        }
    }).catch((err) => {
        console.log(err);
        this.notify.notify('error', 'Failed to delete asset state.');
    });
}

      assetTypes:any;
      public queryAssetTypes(): void {
        this.auth.queryService("assettypes", {}).then((data:any) => {
          this.assetTypes = data;
        }).catch((err) => {
          console.log(err);
        });
      }



      /**
       *
       * @param row
       * @param form
       */
      public setData(row: any, form: any): void {
        this.viewRow = null;
        form.patchValue(row);
        form.get("id").disable();
      }



      view(row: any, form: any) {
        this.viewRow = row;
        form.patchValue(row);
      }


      new(form: any) {
        this.viewRow = null;
      }

      isViewMode(): boolean {
        return this.commonService?.getScreenMode?.() === 'VIEW';
      }


      getError(controlName: string, label?: string): string {
        const control = this.assetStateForm.get(controlName);
        if (controlName === 'assetState' && control?.errors?.['pattern'] && (control.dirty || control.touched)) {
          return `${label || 'State'} may only contain letters, digits, spaces, hyphens, and underscores.`;
        }
        return getFormError(control, label);
      }

      private patchAssetStateRowFromResponse(assetStateId: any, serverData: Record<string, unknown>): void {
        if (assetStateId == null || !serverData || typeof serverData !== 'object') {
          return;
        }
        const id = String(assetStateId);
        const idx = this.rowData.findIndex((r: any) => String(r?.assetStateId) === id);
        if (idx === -1) {
          return;
        }
        Object.assign(this.rowData[idx], serverData);
      }
}
