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
  selector: 'app-generalledger',
  templateUrl: './generalledger.component.html',
  styleUrls: ['./generalledger.component.scss']
})
export class GeneralledgerComponent implements OnInit {

  superClass!: CurdlayoutComponent;
  public masterScreen: MasterScreen;
  public permission: Permission;
  public columnConfig: ColumnConfig[];
  public rowData = [];
  public useDropdownActions = true;
  public generalledgerform!: FormGroup;
  public username!: string;
  public qryList = [];

    // ── Server-side pagination state ────────────────────────────────────────────
  public totalRecords = 0;
  public currentPage  = 1;
  public pageSize     = 10;
  public searchTerm   = '';
  // ───────────────────────────────────────────────────────────────────────────

  readonly glNameMaxLength = VALIDATION.LEN_100;
  readonly descriptionMaxLength = VALIDATION.LEN_500;
  /** Current row when in view mode (for label-value display). */
  viewRow: any = null;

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
      { columnName: 'General Ledger Id', columnKey: 'glId', dataType: 'String' },
      { columnName: 'GL account name', columnKey: 'glName', dataType: 'String' }]


    this.permission.create = true;
    this.permission.edit = true;
    this.permission.view = true;
    this.permission.delete = true;
    this.permission.uploadFile = true;
    this.permission.downloadFile = true;

    this.masterScreen.id = 'General Ledger';
    this.masterScreen.name = 'General Ledger';
    this.masterScreen.description = 'Manage general ledger and account codes.';
    this.masterScreen.permission = this.permission;
    this.masterScreen.columnConfig = this.columnConfig;
    this.masterScreen.header = ["*GL ACCOUNT NAME", "DESCRIPTION"];
  }

  // ── Server-side pagination core ─────────────────────────────────────────────

  /**
   * Calls POST /country/page with 0-based page index (Spring convention).
   * Updates rowData and totalRecords from the Page<Country> response.
   */
  public loadPage(page: number, size: number, search: string): void {
    const payload = { page: page - 1, size, search: search ?? '' };
    this.auth.createService('general-ledger/page', payload)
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
    if (this.auth.get_loginstatus()) {
      // init if needed
    }
  }

  public fromValidation(): void {
    this.generalledgerform = this.formBuilder.group({
      glName: [
        '',
        [
          AppValidators.required(),
          AppValidators.minLength(VALIDATION.LEN_2),
          AppValidators.maxLength(VALIDATION.LEN_100),
          AppValidators.pattern(VALIDATION.PATTERN_ALPHA_NUM_SPACE_HYPHEN, VALIDATION.PATTERN_KEYS.ALPHA_NUM_SPACE_HYPHEN)
        ]
      ],
      description: [
        '',
        [AppValidators.maxLength(VALIDATION.LEN_500)]
      ]
    });
  }


  getError(controlName: string, label: string): string {
    const control = this.generalledgerform.get(controlName);
    if (controlName === 'glName' && control?.errors?.['pattern'] && (control.dirty || control.touched)) {
      return `${label || 'GL Account Name'} may only contain letters, digits, spaces, hyphens, and underscores.`;
    }
    return getFormError(control, label);
  }

// public query(): void {
//   this.auth.queryService("generalLedgers", {}).then((data:any) => {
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
    const res: any = await this.auth.uploadAsset("generalLedger/fileReader/0", formData);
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


  public save(form: any, e: any): void {
    if (form == null) return;
    if (form.valid) {
      const value = form.value;
      const pro = { ...value };
      pro.glName = (value['glName'] ?? '').toString().trim();
      pro.description = (value['description'] ?? '').toString().trim();
      this.auth.createService("generalLedger", pro).then((data: any) => {
        const res = data;
        if (res && (res?.code === "0000" || res?.code === undefined)) {
          this.notify.notify('success', res?.message || 'General ledger created successfully.');
          e.closeModal(data);
         // this.query();
          this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
        } else {
          this.notify.notify('error', res?.message || 'Unable to create general ledger.');
        }
      }).catch((err) => {
        console.log(err);
        this.notify.notify('error', 'Failed to create general ledger.');
      });
    } else {
      form.markAllAsTouched();
      this.cdr.detectChanges();
    }
  }


  public update(row: any, form: any, e: any): void {
    if (form == null) return;
    if (form.valid) {
      row.glName = (form.value['glName'] ?? '').toString().trim();
      row.description = (form.value['description'] ?? '').toString().trim();
      this.auth.updateService("generalLedger", row).then((data: any) => {
        if (data && (data.code === '0000' || data.code === undefined)) {
          this.notify.notify('success', data?.message || 'General ledger updated successfully.');
          if (data?.code === '0000' && data?.data != null) {
            this.patchGeneralLedgerRowFromResponse(row?.glId, data.data);
          } else {
           // this.query();
            this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
          }
          e.closeModal(data);
        } else {
          this.notify.notify('error', data?.message || 'Unable to update general ledger.');
        }
      }).catch((err) => {
        console.log(err);
        this.notify.notify('error', 'Failed to update general ledger.');
      });
    } else {
      form.markAllAsTouched();
      this.cdr.detectChanges();
    }
  }


public delete(row: any): void {
  this.auth.deleteService("generalLedger", row.glId).then((data:any) => {
    if (data && (data.code === '0000' || data.code === undefined)) {
      this.notify.notify('success', data?.message || 'General ledger deleted successfully.');
    //  this.query();
     this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
    } else {
      this.notify.notify('error', data?.message || 'Unable to delete general ledger.');
    }
  }).catch((err) => {
    console.log(err);
    this.notify.notify('error', 'Failed to delete general ledger.');
  });
}



  /** Whether the modal is in view-only mode (show label-value, no inputs). */
  isViewMode(): boolean {
    return this.commonService?.getScreenMode?.() === 'VIEW';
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

  private patchGeneralLedgerRowFromResponse(glId: any, serverData: Record<string, unknown>): void {
    if (glId == null || !serverData || typeof serverData !== 'object') {
      return;
    }
    const id = String(glId);
    const idx = this.rowData.findIndex((r: any) => String(r?.glId) === id);
    if (idx === -1) {
      return;
    }
    Object.assign(this.rowData[idx], serverData);
  }
}
