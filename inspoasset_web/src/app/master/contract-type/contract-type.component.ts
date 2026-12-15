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
  selector: 'app-contract-type',
  templateUrl: './contract-type.component.html',
  styleUrls: ['./contract-type.component.scss']
})
export class ContractTypeComponent implements OnInit {
  public masterScreen: MasterScreen;
  public permission: Permission;
  public columnConfig: ColumnConfig[];
  public rowData: any[] = [];
  public contractTypeForm!: FormGroup;
   public useDropdownActions = true;
  public user = new User();
  public username!: string;
  superClass!: CurdlayoutComponent;
  roleId = null;
  readonly contractTypeNameMaxLength = VALIDATION.LEN_100;
  readonly descriptionMaxLength = VALIDATION.LEN_500;
  /** Past dates disabled in picker (same rule as former todayOrFutureDate validator). */
  readonly validityMinDate: Date = (() => {
    const d = new Date();
    d.setHours(0, 0, 0, 0);
    return d;
  })();
  public categoryOptions: any[] = [];
  public assetTypeList: any[] = [];
  private categoryNameById: Record<string, string> = {};

      // ── Server-side pagination state ────────────────────────────────────────────
  public totalRecords = 0;
  public currentPage  = 1;
  public pageSize     = 10;
  public searchTerm   = '';
  // ───────────────────────────────────────────────────────────────────────────

  submitFlag = false;
  /** Current row when in view mode (for label-value display). */
  viewRow: any = null;
  @ViewChild('validityInput') validityInput?: ElementRef<HTMLInputElement>;

  constructor(private formBuilder: FormBuilder,
    private notify : NotifierService , private auth: AuthService, private commonService: CommonService, private lang: LangService, private route: ActivatedRoute, private routes: Router, elementRef: ElementRef) {
    this.masterScreen = new MasterScreen();
    this.permission = new Permission();
    this.route.params.subscribe((params:any) =>{
      let l = params["language"];
      lang.changeLang(l);
    })

    this.columnConfig = [
      { columnName: 'CONTARCTTYPE.CT-107', columnKey: 'contractTypeId', dataType: 'String' },
      { columnName: 'Contract Type', columnKey: 'contractTypeName', dataType: 'String' },
      { columnName: 'Asset Type', columnKey: 'assetTypeName', dataType: 'String' },
      { columnName: 'Category', columnKey: 'categoryName', dataType: 'String' },
      { columnName: 'Validity', columnKey: 'validity', dataType: 'String' },
      { columnName: 'Renewal Rule', columnKey: 'renewalRule', dataType: 'String' },
      { columnName: 'Status', columnKey: 'status', dataType: 'String' },
    ];


    this.permission.create = true;
    this.permission.edit = true;
    this.permission.view = true;
    this.permission.delete = true;
    this.permission.uploadFile = true;
    this.permission.downloadFile = true;

    this.masterScreen.id = 'Contract Type';
    this.masterScreen.name = 'CONTARCTTYPE.CT-100';
    this.masterScreen.description = 'Define contract types for agreements.';
    this.masterScreen.permission = this.permission;
    this.masterScreen.columnConfig = this.columnConfig;
    this.masterScreen.header = ["*CONTRACT TYPE", "DESCRIPTION", "*ASSET TYPE ID", "ASSET TYPE", "*CATEGORY ID", "CATEGORY", "VALIDITY", "*RENEWAL RULE", "*STATUS"];
  }

  ngOnInit(): void {

    this.fromValidation();
    this.loadAssetTypes();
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
    this.contractTypeForm = this.formBuilder.group({
      contractTypeId: [null],
      contractTypeName: [
        '',
        [
          AppValidators.required(),
          AppValidators.minLength(VALIDATION.LEN_2),
          AppValidators.maxLength(VALIDATION.LEN_100),
          AppValidators.pattern(VALIDATION.PATTERN_ALPHA_NUM_SPACE_HYPHEN, VALIDATION.PATTERN_KEYS.ALPHA_NUM_SPACE_HYPHEN)
        ]
      ],
      description: ['', [AppValidators.maxLength(VALIDATION.LEN_500)]],
      assetTypeId: [null, [AppValidators.required()]],
      category: [{ value: '', disabled: true }, [AppValidators.required()]],
      validity: ['', [AppValidators.required(), AppValidators.dateFormatDdMmYyyy(), AppValidators.todayOrFutureDate()]],
      renewalRule: ['', [AppValidators.required()]],
      status: ['', [AppValidators.required()]],
    });

    this.contractTypeForm.get('assetTypeId')?.valueChanges.subscribe((assetTypeId: string) => {
      this.loadCategories(assetTypeId, true);
    });
  }

  // ── Server-side pagination core ─────────────────────────────────────────────

  /**
   * Calls POST /country/page with 0-based page index (Spring convention).
   * Updates rowData and totalRecords from the Page<Country> response.
   */
  public loadPage(page: number, size: number, search: string): void {
    const payload = { page: page - 1, size, search: search ?? '' };
    this.auth.createService('contract-type/page', payload)
      .then((data: any) => {
        const rows = Array.isArray(data?.content) ? data.content : [];
        this.rowData      = rows.map((item: any) => this.mapContractTypeRow(item));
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
      this.assetTypeList = Array.isArray(data) ? data : [];
    }).catch((err) => {
      console.log(err);
    });
  }

  public loadCategories(assetTypeId?: string, clearSelection: boolean = false, selectedCategory?: string | null): void {
    const categoryControl = this.contractTypeForm.get('category');
    if (!assetTypeId) {
      this.categoryOptions = [];
      if (clearSelection) {
        categoryControl?.setValue('');
      }
      categoryControl?.disable({ emitEvent: false });
      return;
    }

    categoryControl?.enable({ emitEvent: false });
    this.auth.queryService(this.assetClassificationsPath(assetTypeId)).then((data: any) => {
      // API returns: { code, message, data: [...] }
      const list = Array.isArray(data) ? data : (Array.isArray(data?.data) ? data.data : []);
      this.categoryOptions = list.filter((item: any) => {
        const status = (item?.status ?? item?.activeStatus ?? '').toString().toLowerCase();
        const activeFlag = item?.active;
        if (typeof activeFlag === 'boolean') {
          return activeFlag;
        }
        if (typeof activeFlag === 'string') {
          return activeFlag.toLowerCase() === 'true';
        }
        return status ? status === 'active' : true;
      });
      if (clearSelection) {
        categoryControl?.setValue('');
      } else if (selectedCategory != null && selectedCategory !== '') {
        // Ensure edit form keeps category selected even if API key differs (categoryId/id/code).
        const resolvedSelection = this.resolveCategorySelectionFromOptions(selectedCategory, this.categoryOptions);
        categoryControl?.setValue(resolvedSelection, { emitEvent: false });
      }
    }).catch((err) => {
      console.log(err);
    });
  }

  private assetClassificationsPath(assetTypeId: string): string {
    return `asset/${encodeURIComponent(assetTypeId)}/classifications`;
  }

  private mapContractTypeRow(item: any): any {
    const assetTypeId = item?.assetType?.id ?? item?.assetTypeId ?? null;
    const assetTypeName = item?.assetType?.assetType ?? item?.assetTypeName ?? '';
    const categoryName = item?.categoryName ?? item?.category ?? '';
    const categoryId = item?.categoryId ?? item?.category ?? null;
    if (categoryId && categoryName) {
      this.categoryNameById[categoryId.toString()] = categoryName.toString();
    }
    return {
      ...item,
      assetTypeId,
      assetTypeName,
      categoryName
    };
  }

      /**
   *
   * @param superClass
   *
   *
   */
      // public query(superClass?: any): void {
      //   this.superClass = superClass;
      //   this.auth.queryService("contractTypes", {}).then((data:any) => {
      //     this.rowData = (Array.isArray(data) ? data : []).map((item: any) => ({
      //       ...item,
      //       assetTypeName: item.assetType?.assetType ?? item.assetTypeName ?? ''
      //     }));
      //     this.superClass.reload();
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
          const res: any = await this.auth.uploadAsset("contractType/fileReader/0", formData);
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
     * @param form
     *
     *
     * @param e
     */
    public save(form: any, e: any): void {
      this.markAllControlsTouched(form);
      const validityControl = form?.get('validity');
      validityControl?.markAsTouched({ onlySelf: true });
      validityControl?.updateValueAndValidity({ onlySelf: true });
      if (!this.isValidityTextValid(form) || validityControl?.invalid) {
        this.notify.notify('error', 'Enter a valid Validity date in DD-MM-YYYY format.');
        return;
      }

      const pro = form.value;
      pro.contractTypeName = this.normalizeContractTypeName(form.value['contractTypeName']);
      pro.description = (form.value['description'] ?? '').toString().trim();
      const assetTypeId = form.value['assetTypeId'];
      // Backend expects assetTypeId instead of assetType object
      pro.assetTypeId = assetTypeId;
      delete pro.assetType;
      if (form != null && form.valid) {
        this.auth.createService("contractType", pro).then((data:any) => {
          if (data && (data.code === '0000' || data.code === undefined)) {
            this.notify.notify('success', data?.message || 'Contract type created successfully.');
          //  this.query(this.superClass);
           this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
            e.closeModal(data);
          } else {
            this.notify.notify('error', data?.message || 'Unable to create contract type.');
          }
        }).catch((err) => {
          console.log(err);
          this.notify.notify('error', 'Failed to create contract type.');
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
      this.markAllControlsTouched(form);
      const validityControl = form?.get('validity');
      validityControl?.markAsTouched({ onlySelf: true });
      validityControl?.updateValueAndValidity({ onlySelf: true });
      if (!this.isValidityTextValid(form) || validityControl?.invalid) {
        this.notify.notify('error', 'Enter a valid Validity date in DD-MM-YYYY format.');
        return;
      }

      row.contractTypeName = this.normalizeContractTypeName(form.value['contractTypeName']);
      row.description = (form.value['description'] ?? '').toString().trim();
      const assetTypeId = form.value['assetTypeId'];
      // Backend expects assetTypeId instead of assetType object
      row.assetTypeId = assetTypeId;
      delete row.assetType;
      row.category = form.value['category'];
      //  row.validity = this.toApiDate(form.value['validity']);
      // row.validity = form.value['validity'];
      row.renewalRule = form.value['renewalRule'];
      row.status = form.value['status'];
      const rawDate = form.value['validity'] ?? '';
  if (/^\d{2}-\d{2}-\d{4}$/.test(rawDate)) {
    const [day, month, year] = rawDate.split('-');
    row.validity = `${year}-${month}-${day}`;
  } else {
    row.validity = rawDate;
  }
      if (form != null && form.valid) {

        this.auth.updateService("contractType", row).then((data:any) => {
          if (data && (data.code === '0000' || data.code === undefined)) {
            this.notify.notify('success', data?.message || 'Contract type updated successfully.');
           // this.query(this.superClass);
            this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
            e.closeModal(data);
          } else {
            this.notify.notify('error', data?.message || 'Unable to update contract type.');
          }
        }).catch((err) => {
          console.log(err);
          this.notify.notify('error', 'Failed to update contract type.');
        });
      }
    }



    /**
     *
     * @param row
     *
     */
    public delete(row: any): void {
      this.auth.deleteService("contractType", row.contractTypeId).then((data:any) => {
        if (data && (data.code === '0000' || data.code === undefined)) {
          this.notify.notify('success', data?.message || 'Contract type deleted successfully.');
          // this.query(this.superClass);
          this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
        } else {
          this.notify.notify('error', data?.message || 'Unable to delete contract type.');
        }
      }).catch((err) => {
        console.log(err);
        this.notify.notify('error', 'Failed to delete contract type.');
      });
    }


    isViewMode(): boolean {
      return this.commonService?.getScreenMode?.() === 'VIEW';
    }

    public setData(row: any, form: any): void {
  this.viewRow = null;

  let displayDate = row.validity ?? '';
  if (/^\d{4}-\d{2}-\d{2}/.test(displayDate)) {
    const [year, month, day] = displayDate.split('T')[0].split('-');
    displayDate = `${day}-${month}-${year}`;
  }

  form.patchValue({ ...row, validity: displayDate });
  const assetTypeId = row.assetType?.id ?? row.assetTypeId ?? null;
  form.get('assetTypeId')?.setValue(assetTypeId, { emitEvent: false });
  this.loadCategories(assetTypeId, false, this.resolveSelectedCategoryValue(row));

  const idControl = form.get("contractTypeId");
  if (idControl) idControl.disable();
}

view(row: any, form: any) {
  this.viewRow = row;


  let displayDate = row.validity ?? '';
  if (/^\d{4}-\d{2}-\d{2}/.test(displayDate)) {
    const [year, month, day] = displayDate.split('T')[0].split('-');
    displayDate = `${day}-${month}-${year}`;
  }

  form.patchValue({ ...row, validity: displayDate });
  const assetTypeId = row.assetType?.id ?? row.assetTypeId ?? null;
  form.get('assetTypeId')?.setValue(assetTypeId, { emitEvent: false });
  this.loadCategories(assetTypeId, false, this.resolveSelectedCategoryValue(row));
}
    new(form: any) {
      this.viewRow = null;
      form.get('assetTypeId')?.setValue(null, { emitEvent: false });
      form.get('category')?.setValue('', { emitEvent: false });
      this.loadCategories(undefined, false);
    }


    getError(controlName: string, label?: string): string {
      const control = this.contractTypeForm.get(controlName);
      if (controlName === 'contractTypeName' && control?.errors?.['pattern'] && (control.dirty || control.touched)) {
        return `${label || 'Contract Type'} may only contain letters, digits, and spaces.`;
      }
      return getFormError(control, label);
    }

    private normalizeContractTypeName(value: any): string {
      return (value ?? '').toString().replace(/\s+/g, ' ').trim();
    }

    private markAllControlsTouched(form: any): void {
      if (form == null) {
        return;
      }
      Object.keys(form.controls).forEach(field => {
        const control = form.get(field);
        if (control instanceof FormControl) {
          control.markAsTouched({ onlySelf: true });
        }
      });
    }

    private isValidityTextValid(form: any): boolean {
      const control = form?.get('validity');
      const rawText = (this.validityInput?.nativeElement?.value ?? '').trim();

      if (!rawText) return true;
      if (this.isDdMmYyyyDate(rawText)) {
        return true;
      }

      const currentErrors = control?.errors ?? {};
      control?.setErrors({ ...currentErrors, dateFormatDdMmYyyy: true });
      return false;
    }

    private isDdMmYyyyDate(value: string): boolean {
      if (!/^\d{2}-\d{2}-\d{4}$/.test(value)) {
        return false;
      }
      const [dd, mm, yyyy] = value.split('-').map(Number);
      const d = new Date(yyyy, mm - 1, dd);
      return !isNaN(d.getTime()) && d.getDate() === dd && d.getMonth() === mm - 1 && d.getFullYear() === yyyy;
    }

    public getCategoryOptionValue(option: any): string {
      return (
        option?.categoryId ??
        option?.id ??
        option?.code ??
        option?.categoryCode ??
        ''
      ).toString();
    }

    public getCategoryOptionLabel(option: any): string {
      const optionValue = this.getCategoryOptionValue(option);
      const mappedLabel = this.categoryNameById[optionValue];
      return (
        option?.description ??
        option?.categoryName ??
        mappedLabel ??
        this.getCategoryOptionValue(option)
      ).toString();
    }

    private resolveCategorySelectionFromOptions(selectedCategory: string, options: any[]): string {
      const selected = (selectedCategory ?? '').toString();
      const selectedLower = selected.toLowerCase();
      const matchedOption = options.find((option: any) => {
        const value = this.getCategoryOptionValue(option);
        const label = this.getCategoryOptionLabel(option);
        return (
          value === selected ||
          value.toLowerCase() === selectedLower ||
          label === selected ||
          label.toLowerCase() === selectedLower
        );
      });
      return matchedOption ? this.getCategoryOptionValue(matchedOption) : selected;
    }

    private resolveSelectedCategoryValue(row: any): string | null {
      return (
        row?.categoryId ??
        row?.category ??
        row?.categoryName ??
        null
      );
    }
}
