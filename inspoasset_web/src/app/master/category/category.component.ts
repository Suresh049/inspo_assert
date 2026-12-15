import { ActivatedRoute } from '@angular/router';
import { LangService } from '../../lang.service';
import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormControl, FormGroup } from '@angular/forms';
import { ColumnConfig } from '../../data/ColumnConfig';
import { MasterScreen } from '../../data/MasterScreen';
import { Permission } from '../../data/Permission';
import { AuthService } from '../../services/auth.service';
import { NotifierService } from 'angular-notifier';
import { AppValidators } from '../../shared/validators/app.validators';
import { getFormError } from '../../shared/utils/form-error.util';
import { VALIDATION } from '../../shared/validators/validation.config';
import { CurdlayoutComponent } from '../curdlayout/curdlayout.component';

@Component({
  selector: 'app-category',
  templateUrl: './category.component.html',
  styleUrls: ['./category.component.scss']
})
export class CategoryComponent implements OnInit {

   superClass!: CurdlayoutComponent;
  public masterScreen: MasterScreen;
  public permission: Permission;
  public columnConfig: ColumnConfig[];
  public rowData = [];
  public useDropdownActions = true;
  public Classificationform!: FormGroup;
  public username!: string;
  readonly descriptionMaxLength = VALIDATION.LEN_100;
  public qryList = [];
  public assetTypeList: any[] = [];

      // ── Server-side pagination state ────────────────────────────────────────────
  public totalRecords = 0;
  public currentPage  = 1;
  public pageSize     = 10;
  public searchTerm   = '';
  // ───────────────────────────────────────────────────────────────────────────

  constructor(private formBuilder: FormBuilder,
    private notify : NotifierService ,private lang: LangService, private route:ActivatedRoute, private auth: AuthService) {
    this.route.params.subscribe((params:any) =>{
      let l = params["language"];
      lang.changeLang(l);
    })

    this.masterScreen = new MasterScreen();
    this.permission = new Permission();

    this.columnConfig = [
      { columnName: 'CLASSIFICATION.C-110', columnKey: 'categoryId', dataType: 'String' },
      { columnName: 'CLASSIFICATION.C-111', columnKey: 'assetTypeName', dataType: 'String' },
      { columnName: 'CLASSIFICATION.C-109', columnKey: 'description', dataType: 'String' },
    ];

    this.permission.create = true;
    this.permission.edit = true;
    this.permission.view = true;
    this.permission.delete = true;
    this.permission.uploadFile = true;
    this.permission.downloadFile = true;

    this.masterScreen.id = 'Category';
    this.masterScreen.name = 'CLASSIFICATION.C-100';
    this.masterScreen.description = 'If you want to add a new category of assets, you’re in the right spot. Add a category for computer equipment, wireless keyboards, or any assets you’re working with.';
    this.masterScreen.permission = this.permission;
    this.masterScreen.columnConfig = this.columnConfig;
    this.masterScreen.header = ["*ASSET TYPE ID", "ASSET TYPE", "*CATEGORY"];
  }

  ngOnInit() {
    this.fromValidation();
    this.loadAssetTypes();
    if (this.auth.get_loginstatus()) {

    }
  }

  public fromValidation(): void {
    this.Classificationform = this.formBuilder.group({
      id: [null],
      assetTypeId: [null, [AppValidators.required()]],
      description: [
        '',
        [
          AppValidators.required(),
          AppValidators.minLength(VALIDATION.LEN_2),
          AppValidators.maxLength(VALIDATION.LEN_100),
          AppValidators.pattern(VALIDATION.PATTERN_ALPHA_NUM_SPACE_HYPHEN, VALIDATION.PATTERN_KEYS.ALPHA_NUM_SPACE_HYPHEN)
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
    this.auth.createService('classifications/page', payload)
      .then((data: any) => {
        this.rowData = (data.content ?? []).map((item: any) => ({
          ...item,
          assetTypeName: item?.assetType?.assetType ?? ''
        }));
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
public loadAssetTypes(): void {
  this.auth.queryService("assettypes", {}).then((data: any) => {
    this.assetTypeList = data;
  }).catch((err) => {
    console.log(err);
  });
}
  // public query(): void {
  //   this.auth.queryService("classifications", {}).then((data:any) => {
  //     this.rowData = data.map((item: any) => ({
  //           ...item,
  //           assetTypeName: item.assetType?.assetType ?? ''
  //       }));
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
      const res: any = await this.auth.uploadAsset("classification/fileReader/0", formData);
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

  public save(form: any, e: any): void {
    const pro = form.value;
    pro.description = (form.value['description'] ?? '').toString().trim();
    const assetTypeId = form.value['assetTypeId'];
  delete pro.assetTypeId;
  pro.assetType = assetTypeId ? { id: assetTypeId } : null;
    if (form != null && form.valid) {

      this.auth.createService("classification", pro).then((data:any) => {

        let res = data;
        if (res && (res.code == "0000" || res.code === undefined)) {
          this.notify.notify('success', res?.message || 'Category created successfully.');
          e.closeModal(data);
        //  this.query();
         this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
        } else {
          this.notify.notify('error', res?.message || 'Unable to create category.');
        }
      }).catch((err) => {
        console.log(err);
        this.notify.notify('error', 'Failed to create category.');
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
    row.description = (form.value['description'] ?? '').toString().trim();
    const assetTypeId = form.value['assetTypeId'];
  delete row.assetTypeId;
  row.assetType = assetTypeId ? { id: assetTypeId } : null;
    if (form != null && form.valid) {

      this.auth.updateService("classification", row).then((data:any) => {
        if (data && (data.code === '0000' || data.code === undefined)) {
          this.notify.notify('success', data?.message || 'Category updated successfully.');
          if (data?.code === '0000' && data?.data != null) {
            this.patchClassificationRowFromResponse(row?.categoryId, data.data);
          }
          e.closeModal(data);
        } else {
          this.notify.notify('error', data?.message || 'Unable to update category.');
        }
      }).catch((err) => {
        console.log(err);
        this.notify.notify('error', 'Failed to update category.');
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
    const id = row.categoryId;

    if (!id || id === 'undefined' || id === 'null') {
        console.warn('Invalid category ID — delete aborted');
        return;
    }

    this.auth.deleteService("classification", id).then((data: any) => {
        if (data && (data.code === '0000' || data.code === undefined)) {
            this.notify.notify('success', data?.message || 'Category deleted successfully.');
           // this.query();
           this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
        } else {
            this.notify.notify('error', data?.message || 'Unable to delete category.');
        }
    }).catch((err) => {
        console.log(err);
        this.notify.notify('error', 'Failed to delete category.');
    });
}



public setData(row: any, form: any): void {
    form.patchValue({
        id: row.categoryId,
        description: row.description,
        assetTypeId: row.assetType?.id ?? null
    });
}

public view(row: any, form: any): void {
    form.patchValue({
        id: row.categoryId,
        description: row.description,
        assetTypeId: row.assetType?.id ?? null
    });
}
  new(form: any) {
    this.qryList = [];
  }


  getError(controlName: string, label?: string): string {
    const control = this.Classificationform.get(controlName);
    if (controlName === 'description' && control?.errors?.['pattern'] && (control.dirty || control.touched)) {
      return `${label || 'Category Name'} may only contain letters, digits, spaces, hyphens, and underscores.`;
    }
    return getFormError(control, label);
  }

  private patchClassificationRowFromResponse(categoryId: any, serverData: Record<string, unknown>): void {
    if (categoryId == null || !serverData || typeof serverData !== 'object') {
      return;
    }
    const id = String(categoryId);
    const idx = this.rowData.findIndex((r: any) => String(r?.categoryId) === id);
    if (idx === -1) {
      return;
    }
    Object.assign(this.rowData[idx], serverData);
    const row = this.rowData[idx] as any;
    row.assetTypeName = row.assetType?.assetType ?? '';
  }
}

