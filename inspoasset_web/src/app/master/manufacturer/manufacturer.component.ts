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
  selector: 'app-manufacturer',
  templateUrl: './manufacturer.component.html',
  styleUrls: ['./manufacturer.component.scss'],
})
export class ManufacturerComponent implements OnInit {
  public masterScreen: MasterScreen;
  public permission: Permission;
  public columnConfig: ColumnConfig[];
  public rowData = [];
   public useDropdownActions = true;
  public Manufacturerform!: FormGroup;
  public username!: string;
  readonly makeNameMaxLength = VALIDATION.LEN_100;
  public qryList = [];
  superClass!: CurdlayoutComponent;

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
    private auth: AuthService
  ) {
    this.route.params.subscribe((params: any) => {
      let l = params['language'];
      lang.changeLang(l);
    });

    this.masterScreen = new MasterScreen();
    this.permission = new Permission();

    this.columnConfig = [
      { columnName: 'Manufacturer ID', columnKey: 'makeCode', dataType: 'String', },
      { columnName: 'Manufacturer Name', columnKey: 'makeName', dataType: 'String', },
      { columnName: 'Country', columnKey: 'countryName', dataType: 'String', },
      { columnName: 'Status', columnKey: 'status', dataType: 'String', }

    ];

    this.permission.create = true;
    this.permission.edit = true;
    this.permission.view = false;
    this.permission.delete = true;
    this.permission.uploadFile = true;
    this.permission.downloadFile = true;

    this.masterScreen.id = 'manufacturer';
    this.masterScreen.name = 'MANUFACTURER.M-101';
    this.masterScreen.description = 'Manage manufacturer master data.';
    this.masterScreen.permission = this.permission;
    this.masterScreen.columnConfig = this.columnConfig;
    this.masterScreen.header = ["*MANUFACTURER NAME", "*COUNTRY CODE", "COUNTRY", "*STATUS"];

  }

  ngOnInit() {
    this.fromValidation();
    this.query();

    this.getassets();
    this.querymodel();
    this.getCountries();
    if (this.auth.get_loginstatus()) {
    }
  }

  public fromValidation(): void {
    this.Manufacturerform = this.formBuilder.group({
      makeCode: [null],
      makeName: [
        '',
        [
          AppValidators.required(),
          AppValidators.minLength(VALIDATION.LEN_2),
          AppValidators.maxLength(VALIDATION.LEN_100),
          AppValidators.pattern(VALIDATION.PATTERN_ALPHA_NUM_SPACE_HYPHEN, VALIDATION.PATTERN_KEYS.ALPHA_NUM_SPACE_HYPHEN)
        ]
      ],
      country: ['', [AppValidators.required()]],
      status: ['', [AppValidators.required()]]
    });
  }


  // ── Server-side pagination core ─────────────────────────────────────────────

  /**
   * Calls POST /country/page with 0-based page index (Spring convention).
   * Updates rowData and totalRecords from the Page<Country> response.
   */
  public loadPage(page: number, size: number, search: string): void {
    const payload = { page: page - 1, size, search: search ?? '' };
    this.auth.createService('manufacturer/page', payload)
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
  // public query(): void {
  //   this.auth
  //     .queryService('manufacturers', {})
  //     .then((data: any) => {
  //       this.rowData = data;
  //     })
  //     .catch((err) => {
  //       console.log(err);
  //     });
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
      const res: any = await this.auth.uploadAsset("manufacturer/fileReader/0", formData);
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
    const pro = form.value;
    const value: string = (form.value['makeName'] ?? '').toString().trim();
    pro.makeName = value;
    pro.countryName = this.getCountryNameByCode(pro.country);
    if (pro.makeCode == null || String(pro.makeCode).trim() === '') {
      delete pro.makeCode;
    }

    if (form != null && form.valid) {
      this.auth
        .createService('manufacturer', pro)
        .then((data: any) => {
          let res = data;
          if (res && (res.code === '0000' || res.code === undefined)) {
            this.notify.notify('success', res?.message || 'Manufacturer created successfully.');
            e.closeModal(data);
          //  this.query();
           this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
          } else {
            this.notify.notify('error', res?.message || 'Unable to create manufacturer.');
          }
        })
        .catch((err) => {
          console.log(err);
          this.notify.notify('error', 'Failed to create manufacturer.');
        });
    } else if (form != null) {
      Object.keys(form.controls).forEach((field) => {
        const control = form.get(field);
        if (control instanceof FormControl) {
          control.markAsTouched({ onlySelf: true });
        }
      });
    }
  }

  public update(row: any, form: any, e: any): void {
    const value: string = (form.value['makeName'] ?? '').toString().trim();
    row.makeName = value;
    row.country = form.value['country'];
    row.countryName = this.getCountryNameByCode(row.country);
    row.status = form.value['status'];


    if (form != null && form.valid) {
      this.auth
        .updateService('manufacturer', row)
        .then((data: any) => {
          if (data && (data.code === '0000' || data.code === undefined)) {
            this.notify.notify('success', data?.message || 'Manufacturer updated successfully.');
            if (data?.code === '0000' && data?.data != null) {
              this.patchManufacturerRowFromResponse(row?.makeCode, data.data);
            }
            e.closeModal(data);
          } else {
            this.notify.notify('error', data?.message || 'Unable to update manufacturer.');
          }
        })
        .catch((err) => {
          console.log(err);
          this.notify.notify('error', 'Failed to update manufacturer.');
        });
    } else if (form != null) {
      Object.keys(form.controls).forEach((field) => {
        const control = form.get(field);
        if (control instanceof FormControl) {
          control.markAsTouched({ onlySelf: true });
        }
      });
    }
  }

  public delete(row: any): void {
    this.auth
      .deleteService('manufacturer', row.makeCode)
      .then((data: any) => {
        if (data && (data.code === '0000' || data.code === undefined)) {
          this.notify.notify('success', data?.message || 'Manufacturer deleted successfully.');
        //  this.query();
          this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
        } else {
          this.notify.notify('error', data?.message || 'Unable to delete manufacturer.');
        }
      })
      .catch((err) => {
        console.log(err);
        this.notify.notify('error', 'Failed to delete manufacturer.');
      });
  }

  modelsData: any;

  public querymodel(): void {
    this.auth
      .queryService('models', {})
      .then((data: any) => {
        this.modelsData = data;
      })
      .catch((err) => {
        console.log(err);
      });
  }

  assets: any;

  getassets() {
    //  let countryCode = (<HTMLInputElement>event.target).value;
    this.auth
      .queryService('assets', {})
      .then((data: any) => {
        this.assets = data;
      })
      .catch((err) => {
        console.log(err);
      });
  }

  modelById: any;

  queryModelNamebyId(id: any) {
    this.auth
      .queryService('assetmodel/' + id)
      .then((data: any) => {
        this.modelById = data;
      })
      .catch((err) => {
        console.log(err);
      });
  }

  onChangeAsset(event: any) {
    console.log('event-->', event);
    this.queryModelNamebyId(event);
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


  Countries: any;

  getCountries() {
    this.auth.queryService('countries', {}).then((data: any) => {
      this.Countries = data;
    }).catch((err) => {
      console.log(err);
    });
  }

  getError(controlName: string, label?: string): string {
    const control = this.Manufacturerform.get(controlName);
    if (controlName === 'makeName' && control?.errors?.['pattern'] && (control.dirty || control.touched)) {
      return `${label || 'Manufacturer Name'} may only contain letters, digits, spaces, hyphens, and underscores.`;
    }
    return getFormError(control, label);
  }

  private getCountryNameByCode(countryCode: unknown): string {
    if (countryCode == null) {
      return '';
    }
    const selectedCode = String(countryCode);
    const selectedCountry = (this.Countries ?? []).find(
      (country: any) => String(country?.countryCode) === selectedCode
    );
    return selectedCountry?.countryName ?? '';
  }

  private patchManufacturerRowFromResponse(makeCode: any, serverData: Record<string, unknown>): void {
    if (makeCode == null || !serverData || typeof serverData !== 'object') {
      return;
    }
    const id = String(makeCode);
    const idx = this.rowData.findIndex((r: any) => String(r?.makeCode) === id);
    if (idx === -1) {
      return;
    }
    Object.assign(this.rowData[idx], serverData);
  }
}
