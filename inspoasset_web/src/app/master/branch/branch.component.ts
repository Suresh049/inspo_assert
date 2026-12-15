import { NotifierService } from 'angular-notifier';
import { ActivatedRoute } from '@angular/router';
import { LangService } from 'src/app/lang.service';
import { Component,ElementRef,ViewChild, OnInit } from '@angular/core';
import { FormBuilder, FormControl, FormGroup } from '@angular/forms';
import { Router } from '@angular/router';
import { ColumnConfig } from '../../data/ColumnConfig';
import { AppValidators } from '../../shared/validators/app.validators';
import { getFormError } from '../../shared/utils/form-error.util';
import { VALIDATION } from '../../shared/validators/validation.config';
import { MasterScreen } from '../../data/MasterScreen';
import { Permission } from '../../data/Permission';
import { User } from '../../data/user';
import { AuthService } from '../../services/auth.service';
import { CurdlayoutComponent } from '../curdlayout/curdlayout.component';


@Component({
  selector: 'app-branch',
  templateUrl: './branch.component.html',
  styleUrls: ['./branch.component.scss']
})
export class BranchComponent implements OnInit {

  public masterScreen: MasterScreen;
  public permission: Permission;
  public columnConfig: ColumnConfig[];
  public rowData = [];
  public siteForm!: FormGroup;
  public user = new User();
  public username!: string;
   public useDropdownActions = true;
  superClass!: CurdlayoutComponent;
  roleId = null;
  // ── Server-side pagination state ────────────────────────────────────────────
  public totalRecords = 0;
  public currentPage  = 1;
  public pageSize     = 10;
  public searchTerm   = '';
  // ───────────────────────────────────────────────────────────────────────────

  submitFlag=false;
  readonly siteNameMaxLength = VALIDATION.LEN_100;
  constructor(private formBuilder: FormBuilder,
    private notify : NotifierService , private auth: AuthService, private lang: LangService, private route: ActivatedRoute, private routes: Router,elementRef: ElementRef) {
    this.masterScreen = new MasterScreen();
    this.permission = new Permission();
    this.route.params.subscribe((params:any) =>{
      let l = params["language"];
      lang.changeLang(l);
    })

    this.columnConfig = [
      { columnName: "Site Id", columnKey: 'siteId', dataType: 'String' },
      { columnName: 'Site Name', columnKey: 'siteName', dataType: 'String' },
    ];


    this.permission.create = true;
    this.permission.edit = true;
    this.permission.view = true;
    this.permission.delete = true;
    this.permission.uploadFile = true;
    this.permission.downloadFile = true;

    this.masterScreen.id = 'Site';
    this.masterScreen.name = 'Sites';
    this.masterScreen.description = 'Manage sites and branches.';
    this.masterScreen.permission = this.permission;
    this.masterScreen.columnConfig = this.columnConfig;
    this.masterScreen.header = ["*SITE NAME"];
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
    this.siteForm = this.formBuilder.group({
      siteId: [null],
      siteName: ['', [
        AppValidators.required(),
        AppValidators.minLength(VALIDATION.LEN_2),
        AppValidators.maxLength(VALIDATION.LEN_100),
        AppValidators.pattern(VALIDATION.PATTERN_ALPHA_NUM_SPACE_HYPHEN, VALIDATION.PATTERN_KEYS.ALPHA_NUM_SPACE_HYPHEN)
      ]]
    });
  }
// ── Server-side pagination core ─────────────────────────────────────────────

  /**
   * Calls POST /state/page with 0-based page index (Spring convention).
   * Updates rowData and totalRecords from the Page<State> response.
   */
  public loadPage(page: number, size: number, search: string): void {
    const payload = { page: page - 1, size, search: search ?? '' };
    this.auth.createService('site/page', payload)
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
      const res: any = await this.auth.uploadAsset("site/fileReader/0", formData);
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
   * @param superClass
   *
   *
   */
      // public query(superClass?: any): void {
      //   this.superClass = superClass;
      //   this.auth.openSpinner();
      //   this.auth.queryService("sites", {}).then((data:any) => {
      //     this.rowData = data;
      //     // this.superClass.reload();
      //     this.auth.closeSpinner();
      //   }).catch((err) => {
      //     this.auth.closeSpinner();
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
      let pro = form.value;
      // Trim before save so payload never has leading/trailing spaces (avoids duplicate "SiteName" vs " SiteName ").
      // Backend should also trim siteName before persist and before duplicate check.
      const value: string = (form.value['siteName'] ?? '').toString().trim();
      pro.siteName = value;
      if (form != null && form.valid) {
        if (this.isDuplicateSiteName(value)) {
          this.notify.notify('error', 'Site Name already exists.');
          return;
        }
        this.auth.openSpinner();
        this.auth.createService("site", pro).then((data:any) => {
          this.auth.closeSpinner();
        //  this.query(this.superClass);
         this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
          e.closeModal(data);
        }).catch((err) => {
          this.auth.closeSpinner();
          console.log(err);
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
      // Trim before update so payload never has leading/trailing spaces.
      const value: string = (form.value['siteName'] ?? '').toString().trim();
      row.siteName = value;

      if (form != null && form.valid) {
        if (this.isDuplicateSiteName(value, row?.siteId)) {
          this.notify.notify('error', 'Site Name already exists.');
          return;
        }
        this.auth.openSpinner();
        this.auth.updateService("site", row).then((data:any) => {
          this.auth.closeSpinner();
          if (data?.code === '0000' && data?.data != null) {
            this.patchSiteRowFromResponse(row?.siteId, data.data);
          }
          e.closeModal(data);
        }).catch((err) => {
          this.auth.closeSpinner();
          console.log(err);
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
      this.auth.openSpinner();
      this.auth.deleteService("site",  row.siteId).then((data:any) => {
        this.auth.closeSpinner();
     //   this.query(this.superClass);
      this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
        if (data?.code == "0000") {
          this.notify.notify('success', data?.message || 'Deleted Successfully');
        } else {
          this.notify.notify('error', data?.message || 'Unable to delete record');
        }
      }).catch((err) => {
        this.auth.closeSpinner();
        console.log(err);
      });
    }



    /**
     *
     * @param row
     * @param form
     */
    public setData(row: any, form: any): void {
      form.patchValue(row);
      form.get(" ").disable();
    }



    view(row: any, form: any) {
      form.patchValue(row);
    }


    new(form: any) {

    }

    getError(controlName: string, label?: string): string {
      const control = this.siteForm.get(controlName);
      if (controlName === 'siteName' && control?.errors?.['pattern'] && (control.dirty || control.touched)) {
        return `${label || 'Site Name'} may only contain letters, digits, spaces, hyphens, and underscores.`;
      }
      return getFormError(control, label);
    }

    private isDuplicateSiteName(siteName: string, currentSiteId?: any): boolean {
      const normalized = siteName.toLowerCase();
      return this.rowData.some((site: any) => {
        const sameId = currentSiteId != null && String(site?.siteId) === String(currentSiteId);
        if (sameId) {
          return false;
        }
        const existingName = (site?.siteName ?? '').toString().trim().toLowerCase();
        return existingName === normalized;
      });
    }

    private patchSiteRowFromResponse(siteId: any, serverData: Record<string, unknown>): void {
      if (siteId == null || !serverData || typeof serverData !== 'object') {
        return;
      }
      const id = String(siteId);
      const idx = this.rowData.findIndex((s: any) => String(s?.siteId) === id);
      if (idx === -1) {
        return;
      }
      Object.assign(this.rowData[idx], serverData);
    }

}
