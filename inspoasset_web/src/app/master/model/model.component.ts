import { ActivatedRoute } from '@angular/router';
import { LangService } from './../../lang.service';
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
  selector: 'app-model',
  templateUrl: './model.component.html',
  styleUrls: ['./model.component.css']
})
export class ModelComponent {

  public masterScreen: MasterScreen;
  public permission: Permission;
  public columnConfig: ColumnConfig[];
  public rowData: any[] = [];
   public useDropdownActions = true;
  public modelform!: FormGroup;
  public username!: string;
  readonly modelNameMaxLength = VALIDATION.LEN_100;
  public qryList = [];
  notifier: any;
superClass!: CurdlayoutComponent;

          // ── Server-side pagination state ────────────────────────────────────────────
  public totalRecords = 0;
  public currentPage  = 1;
  public pageSize     = 10;
  public searchTerm   = '';
  // ───────────────────────────────────────────────────────────────────────────


  constructor(private formBuilder: FormBuilder,
    private notify: NotifierService, private lang: LangService, private route: ActivatedRoute, private auth: AuthService) {
    this.route.params.subscribe((params: any) => {
      let l = params["language"];
      lang.changeLang(l);
    })

    this.masterScreen = new MasterScreen();
    this.permission = new Permission();

    this.columnConfig = [
      { columnName: 'MODEL.M-107', columnKey: 'modelCode', dataType: 'String' },
      { columnName: 'MODEL.M-101', columnKey: 'modelName', dataType: 'String' },
      { columnName: 'Manufacturer Name', columnKey: 'makeCode', dataType: 'String' },
      { columnName: 'Status', columnKey: 'status', dataType: 'String' }
    ];
    this.permission.create = true;
    this.permission.edit = true;
    this.permission.view = false;
    this.permission.delete = true;
    this.permission.uploadFile = true;
    this.permission.downloadFile = true;

    this.masterScreen.id = 'model';
    this.masterScreen.name = 'Models';
    this.masterScreen.description = 'Manage asset models and variants.';
    this.masterScreen.permission = this.permission;
    this.masterScreen.columnConfig = this.columnConfig;
    this.masterScreen.header = ["*MODEL NAME", "*MANUFACTURER ID", "MANUFACTURER NAME", "*STATUS"];
  }

  ngOnInit() {
    this.getMakes();
    this.fromValidation();
    this.query();
    if (this.auth.get_loginstatus()) {

    }
  }

  public fromValidation(): void {
    this.modelform = this.formBuilder.group({
      modelCode: [null],
      modelName: [
        '',
        [
          AppValidators.required(),
          AppValidators.minLength(VALIDATION.LEN_2),
          AppValidators.maxLength(VALIDATION.LEN_100),
          AppValidators.pattern(VALIDATION.PATTERN_ALPHA_NUM_SPACE_HYPHEN, VALIDATION.PATTERN_KEYS.ALPHA_NUM_SPACE_HYPHEN)
        ]
      ],
      makeCode: [null, [AppValidators.required()]],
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
    this.auth.createService('model/page', payload)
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

  /** After PUT /model, merge API `data` into the grid row — avoids refetching model/page. */
  private applyModelUpdateToGrid(apiResponse: any, modelCodeFallback: string): void {
    const payload = apiResponse?.data;
    if (!payload || typeof payload !== 'object') {
      return;
    }
    const code = payload.modelCode ?? modelCodeFallback;
    const idx = this.rowData.findIndex((r: any) => r.modelCode === code);
    if (idx < 0) {
      return;
    }
    this.rowData = this.rowData.map((r: any, i: number) =>
      i === idx ? { ...r, ...payload } : r
    );
  }

  // ── Handler wrappers ─────────────────────────────────────────────────────────

  /** Wrappers so curdlayout invokes with country component as "this". */
  saveHandler   = (form: any, e: any)              => this.save(form, e);
  updateHandler = (row: any, form: any, e: any)    => this.update(row, form, e);
  queryHandler  = (superClass: any)                => this.query(superClass);
  // public query(): void {
  //   this.auth.queryService("models", {}).then((data: any) => {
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
      const res: any = await this.auth.uploadAsset("model/fileReader/0", formData);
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
    pro.modelName = (form.value['modelName'] ?? '').toString().trim();
    if (form != null && form.valid) {

      this.auth.createService("model", pro).then((data: any) => {

        let res = data;
        if (res && (res.code == "0000" || res.code === undefined)) {
          this.notify.notify('success', res?.message || 'Model created successfully.');
          e.closeModal(data);
         // this.query();
          this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
        } else {
          this.notify.notify('error', res?.message || 'Unable to create model.');
        }
      }).catch((err) => {
        console.log(err);
        this.notify.notify('error', 'Failed to create model.');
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
    if (form != null && form.valid) {
      row.modelName = (form.value['modelName'] ?? '').toString().trim();
      row.makeCode  = form.value['makeCode'];
      row.status    = form.value['status'];
      this.auth.updateService("model", row).then((data: any) => {
        if (data && (data.code === '0000' || data.code === undefined)) {
          this.notify.notify('success', data?.message || 'Model updated successfully.');
          this.applyModelUpdateToGrid(data, row.modelCode);
          e.closeModal(data);
        } else {
          this.notify.notify('error', data?.message || 'Unable to update model.');
        }
      }).catch((err) => {
        console.log(err);
        this.notify.notify('error', 'Failed to update model.');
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
    this.auth.deleteService("model", row.modelCode).then((data: any) => {
      this.auth.closeSpinner();
     // this.query();
      this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
      if (data?.code == "0000") {
        this.notify.notify('success', data?.message || 'Deleted Successfully');
      } else if (data?.code == "1111") {
        this.notify.notify('error', data?.message || 'Unable to delete record');
      } else {
        this.notify.notify('error', data?.message || 'Unable to delete record');
      }
    }).catch((err) => {
      this.auth.closeSpinner();
     // this.query();
      this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
      console.log(err);
      this.notify.notify('error', 'Failed to delete model.');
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

  Makes: any;
  getMakes() {
    this.auth.queryService("manufacturers", {}).then((data: any) => {
      this.Makes = data;
    }).catch((err) => {
      console.log(err);
    });
  }

  getError(controlName: string, label?: string): string {
    const control = this.modelform.get(controlName);
    if (controlName === 'modelName' && control?.errors?.['pattern'] && (control.dirty || control.touched)) {
      return `${label || 'Model Name'} may only contain letters, digits, spaces, hyphens, and underscores.`;
    }
    return getFormError(control, label);
  }
}
