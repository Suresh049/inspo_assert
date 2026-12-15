import { ActivatedRoute } from '@angular/router';
import { LangService } from './../../lang.service';
import { ChangeDetectorRef, Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { ColumnConfig } from '../../../app/data/ColumnConfig';
import { MasterScreen } from '../../../app/data/MasterScreen';
import { Permission } from '../../../app/data/Permission';
import { AuthService } from '../../../app/services/auth.service';
import { CommonService } from '../../../app/services/common.service';
import { NotifierService } from 'angular-notifier';
import { AppValidators } from '../../shared/validators/app.validators';
import { VALIDATION } from '../../shared/validators/validation.config';
import { getFormError } from '../../shared/utils/form-error.util';
import { CurdlayoutComponent } from '../curdlayout/curdlayout.component';


@Component({
  selector: 'app-sourcefund',
  templateUrl: './sourcefund.component.html',
  styleUrls: ['./sourcefund.component.css']
})
export class SourcefundComponent implements OnInit {

  superClass!: CurdlayoutComponent;
  public masterScreen: MasterScreen;
  public permission: Permission;
  public columnConfig: ColumnConfig[];
  public rowData = [];
  public sourcefundform!: FormGroup;
  public username!: string;
  public useDropdownActions = true;
  public qryList = [];
  viewRow: any = null;
    // ── Server-side pagination state ────────────────────────────────────────────
  public totalRecords = 0;
  public currentPage  = 1;
  public pageSize     = 10;
  public searchTerm   = '';
  // ───────────────────────────────────────────────────────────────────────────

  readonly fundNameMaxLength = VALIDATION.LEN_100;
  readonly descriptionMaxLength = VALIDATION.LEN_500;

  constructor(
    private formBuilder: FormBuilder,
    private notify: NotifierService,
    private lang: LangService,
    private route: ActivatedRoute,
    private auth: AuthService,
    private commonService: CommonService,
    private cdr: ChangeDetectorRef
  ) {
    this.route.params.subscribe((params:any) =>{
      let l = params["language"];
      lang.changeLang(l);
    })

    this.masterScreen = new MasterScreen();
    this.permission = new Permission();

    this.columnConfig = [
      { columnName: 'Cost Center Id', columnKey: 'fundId', dataType: 'String' },
      { columnName: 'Cost Center', columnKey: 'fundName', dataType: 'String' },
      { columnName: 'User', columnKey: 'owner', dataType: 'String' }]

    this.permission.create = true;
    this.permission.edit = true;
    this.permission.view = true;
    this.permission.delete = true;
    this.permission.uploadFile = true;
    this.permission.downloadFile = true;

    this.masterScreen.id = 'Cost Center';
    this.masterScreen.name = 'Cost Center';
    this.masterScreen.description = 'Manage funding and source of funds.';
    this.masterScreen.permission = this.permission;
    this.masterScreen.columnConfig = this.columnConfig;
    this.masterScreen.header = ["*COST CENTER", "*USER ID", "RESPONSIBLE USER", "DESCRIPTION"];
  }


  // ── Server-side pagination core ─────────────────────────────────────────────

  /**
   * Calls POST /country/page with 0-based page index (Spring convention).
   * Updates rowData and totalRecords from the Page<Country> response.
   */
  public loadPage(page: number, size: number, search: string): void {
    const payload = { page: page - 1, size, search: search ?? '' };
    this.auth.createService('fund/page', payload)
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
  ngOnInit() {
    this.fromValidation();
     this.queryuser();
    if (this.auth.get_loginstatus()) {

    }
  }

  public fromValidation(): void {
    this.sourcefundform = this.formBuilder.group({
      fundName: [
        '',
        [
          AppValidators.required(),
          AppValidators.minLength(VALIDATION.LEN_2),
          AppValidators.maxLength(VALIDATION.LEN_100),
          AppValidators.pattern(VALIDATION.PATTERN_ALPHA_NUM_SPACE_HYPHEN, VALIDATION.PATTERN_KEYS.ALPHA_NUM_SPACE_HYPHEN)
        ]
      ],
      owner: ['', Validators.required],
      description: [
        '',
        [AppValidators.maxLength(VALIDATION.LEN_500)]
      ]
    });
  }

  getError(controlName: string, label: string): string {
    const control = this.sourcefundform.get(controlName);
    if (controlName === 'fundName' && control?.errors?.['pattern'] && (control.dirty || control.touched)) {
      return `${label || 'Cost Center'} may only contain letters, digits, spaces, hyphens, and underscores.`;
    }
    return getFormError(control, label);
  }

  // public query(): void {
  //   this.auth.queryService("funds", {}).then((data:any) => {
  //     this.rowData = data;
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
      const res: any = await this.auth.uploadAsset("fund/fileReader/0", formData);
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


  users:any;
  public queryuser(): void {
    this.auth.queryService("users", {}).then((data:any) => {
      this.users = data;
      console.log(data)
    }).catch((err) => {
      console.log(err);
    });
  }

  public save(form: any, e: any): void {
    if (form == null) return;
    if (form.valid) {
      const value = form.value;
      const pro = { ...value };
      pro.fundName = (value['fundName'] ?? '').toString().trim();
      pro.description = (value['description'] ?? '').toString().trim();
      this.auth.createService("fund", pro).then((data: any) => {
        const res = data;
        if (res && (res?.code === "0000" || res?.code === undefined)) {
          this.notify.notify('success', res?.message || 'Cost center created successfully.');
          e.closeModal(data);
          //this.query();
          this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
        } else {
          this.notify.notify('error', res?.message || 'Unable to create cost center.');
        }
      }).catch((err) => {
        console.log(err);
        this.notify.notify('error', 'Failed to create cost center.');
      });
    } else {
      form.markAllAsTouched();
      this.cdr.detectChanges();
    }
  }


  public update(row: any, form: any, e: any): void {
    if (form == null) return;
    if (form.valid) {
      row.fundName = (form.value['fundName'] ?? '').toString().trim();
      row.description = (form.value['description'] ?? '').toString().trim();
      row.owner = form.value['owner'];
      this.auth.updateService("fund", row).then((data: any) => {
        if (data && (data.code === '0000' || data.code === undefined)) {
          this.notify.notify('success', data?.message || 'Cost center updated successfully.');
          if (data?.code === '0000' && data?.data != null) {
            this.patchFundRowFromResponse(row?.fundId, data.data);
          } else {
            this.query();
          }
          e.closeModal(data);
        } else {
          this.notify.notify('error', data?.message || 'Unable to update cost center.');
        }
      }).catch((err) => {
        console.log(err);
        this.notify.notify('error', 'Failed to update cost center.');
      });
    } else {
      form.markAllAsTouched();
      this.cdr.detectChanges();
    }
  }


  public delete(row: any): void {
    this.auth.deleteService("fund", row.fundId).then((data:any) => {
      if (data && (data.code === '0000' || data.code === undefined)) {
        this.notify.notify('success', data?.message || 'Cost center deleted successfully.');
        //this.query();
        this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
      } else {
        this.notify.notify('error', data?.message || 'Unable to delete cost center.');
      }
    }).catch((err) => {
      console.log(err);
      this.notify.notify('error', 'Failed to delete cost center.');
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

  }



  view(row: any, form: any) {
    this.viewRow = row;
    form.patchValue(row);

  }


  new(form: any) {
    this.viewRow = null;
    this.qryList = [];
  }

  isViewMode(): boolean {
    return this.commonService?.getScreenMode?.() === 'VIEW';
  }

  private patchFundRowFromResponse(fundId: any, serverData: Record<string, unknown>): void {
    if (fundId == null || !serverData || typeof serverData !== 'object') {
      return;
    }
    const id = String(fundId);
    const idx = this.rowData.findIndex((r: any) => String(r?.fundId) === id);
    if (idx === -1) {
      return;
    }
    Object.assign(this.rowData[idx], serverData);
  }
}
