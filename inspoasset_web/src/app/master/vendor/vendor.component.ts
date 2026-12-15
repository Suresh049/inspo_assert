import { ActivatedRoute } from '@angular/router';
import { LangService } from './../../lang.service';
import { lang } from '../../../assets/vendor_components/moment/moment';
import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormControl, FormGroup } from '@angular/forms';
import { ColumnConfig } from '../../../app/data/ColumnConfig';
import { MasterScreen } from '../../../app/data/MasterScreen';
import { Permission } from '../../../app/data/Permission';
import { AuthService } from '../../../app/services/auth.service';
import { CommonService } from '../../../app/services/common.service';
import { NotifierService } from 'angular-notifier';
import { AppValidators } from '../../shared/validators/app.validators';
import { getFormError } from '../../shared/utils/form-error.util';
import { VALIDATION } from '../../shared/validators/validation.config';
import { CurdlayoutComponent } from '../curdlayout/curdlayout.component';

const VENDOR_EMAIL_PATTERN = /^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/;


@Component({
  selector: 'app-vendor',
  templateUrl: './vendor.component.html',
  styleUrls: ['./vendor.component.scss']
})


export class VendorComponent implements OnInit {

  superClass!: CurdlayoutComponent;
  public masterScreen: MasterScreen;
  public permission: Permission;
  public columnConfig: ColumnConfig[];
  public rowData = [];
   public useDropdownActions = true;
  public vendorform!: FormGroup;
  public username!: string;
  readonly nameMaxLength = VALIDATION.LEN_100;
  readonly contactPersonMaxLength = VALIDATION.LEN_100;
  readonly emailMaxLength = 150;
  readonly contactNoMaxLength = 20;
  readonly descriptionMaxLength = VALIDATION.LEN_500;
  public qryList = [];
  public currencyOptions: string[] = ['USD', 'EUR', 'GBP', 'INR', 'Other'];
  /** Current row when in view mode (for label-value display). */
  viewRow: any = null;

      // ── Server-side pagination state ────────────────────────────────────────────
  public totalRecords = 0;
  public currentPage  = 1;
  public pageSize     = 10;
  public searchTerm   = '';
  // ───────────────────────────────────────────────────────────────────────────


  constructor(private formBuilder: FormBuilder, private lang: LangService, private route: ActivatedRoute, private auth: AuthService, private commonService: CommonService, private notifier: NotifierService) {
    this.route.params.subscribe((params:any) =>{
      let l = params["language"];
      lang.changeLang(l);
    })

    this.masterScreen = new MasterScreen();
    this.permission = new Permission();

    this.columnConfig = [
      { columnName: 'VENDOR.V-111', columnKey: 'vendorId', dataType: 'String' },
      { columnName: 'Name', columnKey: 'name', dataType: 'String' },
      { columnName: 'VENDOR.V-100', columnKey: 'contactPerson', dataType: 'String' },
      { columnName: 'VENDOR.v-101', columnKey: 'emailId', dataType: 'String' },
      { columnName: 'VENDOR.V-102', columnKey: 'contactNo', dataType: 'String' },
      { columnName: 'VENDOR.V-103', columnKey: 'currency', dataType: 'String' }]

      this.permission.create = true;
    this.permission.edit = true;
    this.permission.view = true;
    this.permission.delete = true;
      this.permission.uploadFile= true;
    this.permission.downloadFile = true;

    this.masterScreen.id = 'vendor';
    this.masterScreen.name = 'VENDOR.V-110';
    this.masterScreen.description = 'Manage vendors and suppliers.';
    this.masterScreen.permission = this.permission;
    this.masterScreen.columnConfig = this.columnConfig;
    this.masterScreen.header = ["*NAME", "*CONTACT PERSON", "*EMAIL", "*CONTACT NUMBER", "*CURRENCY", "DESCRIPTION"];
  }

  // ── Server-side pagination core ─────────────────────────────────────────────

  /**
   * Calls POST /country/page with 0-based page index (Spring convention).
   * Updates rowData and totalRecords from the Page<Country> response.
   */
  public loadPage(page: number, size: number, search: string): void {
    const payload = { page: page - 1, size, search: search ?? '' };
    this.auth.createService('vendor/page', payload)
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
    this.query();
    if (this.auth.get_loginstatus()) {

    }
  }

  public fromValidation(): void {
    this.vendorform = this.formBuilder.group({
      vendorId: [null],
      name: [
        '',
        [
          AppValidators.required(),
          AppValidators.minLength(VALIDATION.LEN_2),
          AppValidators.maxLength(VALIDATION.LEN_100),
          AppValidators.pattern(VALIDATION.PATTERN_ALPHA_NUM_SPACE_HYPHEN, VALIDATION.PATTERN_KEYS.ALPHA_NUM_SPACE_HYPHEN)
        ]
      ],
      contactPerson: [
        '',
        [
          AppValidators.required(),
          AppValidators.minLength(VALIDATION.LEN_2),
          AppValidators.maxLength(VALIDATION.LEN_100),
          AppValidators.pattern(VALIDATION.PATTERN_ALPHA_SPACE, VALIDATION.PATTERN_KEYS.ALPHA_SPACE)
        ]
      ],
      emailId: [
        '',
        [
          AppValidators.required(),
          AppValidators.minLength(5),
          AppValidators.maxLength(150),
          AppValidators.pattern(VENDOR_EMAIL_PATTERN, VALIDATION.PATTERN_KEYS.EMAIL)
        ]
      ],
      contactNo: [
        '',
        [
          AppValidators.required(),
          AppValidators.minLength(7),
          AppValidators.maxLength(this.contactNoMaxLength),
          AppValidators.pattern(VALIDATION.PATTERN_PHONE, VALIDATION.PATTERN_KEYS.PHONE)
        ]
      ],
      currency: ['', [AppValidators.required()]],
      description: [
        '',
        [
          AppValidators.maxLength(VALIDATION.LEN_500)
        ]
      ],
    });
  }

  // public query(): void {
  //   this.auth.queryService("vendors", {}).then((data:any) => {
  //     this.rowData = data;
  //   }).catch((err) => {
  //     console.log(err);
  //   });
  // }

  public uploadFile = async (file: File): Promise<void> => {
    this.auth.openSpinner();
    const supportedTypes: string[] = ['application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'];
    if (!supportedTypes.includes(file.type)) {
      this.notifier.notify('error', 'upload only .xlsx file!');
      this.auth.closeSpinner();
      return;
    }
    try {
      const formData = new FormData();
      formData.append('file', file);
      const res: any = await this.auth.uploadAsset('vendorService/fileReader/0', formData);
      if (res?.code === '0000') {
        this.notifier.notify('success', res?.message || 'File uploaded successfully.');
       // this.query();
         this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
      } else {
        this.notifier.notify('error', res?.message || 'Failed to upload file.');
      }
    } catch (err) {
      console.log(err);
      this.notifier.notify('error', 'Failed to upload file.');
    } finally {
      this.auth.closeSpinner();
    }
  }

  public save(form: any, e: any): void {
    const pro = form.value;
    pro.name = (form.value['name'] ?? '').toString().trim();
    pro.contactPerson = (form.value['contactPerson'] ?? '').toString().trim();
    pro.emailId = (form.value['emailId'] ?? '').toString().trim();
    pro.description = (form.value['description'] ?? '').toString().trim();
    if (form != null && form.valid) {
      this.auth.createService("vendor", pro).then((data: any) => {

        let res = data;
        if (res && (res.code === "0000" || res.code === undefined)) {
          this.notifier.notify('success', res?.message || 'Vendor created successfully.');
          e.closeModal(data);
         // this.query();
           this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
        } else {
          this.notifier.notify('error', res?.message || 'Unable to create vendor.');
        }
      }).catch((err) => {
        console.log(err);
        this.notifier.notify('error', 'Failed to create vendor.');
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
    row.name = (form.value['name'] ?? '').toString().trim();
    row.contactPerson = (form.value['contactPerson'] ?? '').toString().trim();
    row.emailId = (form.value['emailId'] ?? '').toString().trim();
    row.contactNo = form.value['contactNo'];
    row.currency = form.value['currency'];
    row.description = (form.value['description'] ?? '').toString().trim();
    if (form != null && form.valid) {

      this.auth.updateService("vendor", row).then((data:any) => {
        if (data && (data.code === '0000' || data.code === undefined)) {
          this.notifier.notify('success', data?.message || 'Vendor updated successfully.');
          if (data?.code === '0000' && data?.data != null) {
            this.patchVendorRowFromResponse(row?.vendorId, data.data);
          }
          e.closeModal(data);
        } else {
          this.notifier.notify('error', data?.message || 'Unable to update vendor.');
        }
      }).catch((err) => {
        console.log(err);
        this.notifier.notify('error', 'Failed to update vendor.');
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
    this.auth.deleteService("vendor", row.vendorId).then((data:any) => {
      if (data && (data.code === '0000' || data.code === undefined)) {
        this.notifier.notify('success', data?.message || 'Vendor deleted successfully.');
       // this.query();
        this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
      } else {
        this.notifier.notify('error', data?.message || 'Unable to delete vendor.');
      }
    }).catch((err) => {
      console.log(err);
      this.notifier.notify('error', 'Failed to delete vendor.');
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

  getError(controlName: string, label?: string): string {
    return getFormError(this.vendorform.get(controlName), label);
  }

  private patchVendorRowFromResponse(vendorId: any, serverData: Record<string, unknown>): void {
    if (vendorId == null || !serverData || typeof serverData !== 'object') {
      return;
    }
    const id = String(vendorId);
    const idx = this.rowData.findIndex((r: any) => String(r?.vendorId) === id);
    if (idx === -1) {
      return;
    }
    Object.assign(this.rowData[idx], serverData);
  }
}
