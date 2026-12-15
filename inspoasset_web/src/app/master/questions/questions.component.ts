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
  selector: 'app-questions',
  templateUrl: './questions.component.html',
  styleUrls: ['./questions.component.scss']
})
export class QuestionsComponent implements OnInit {

  superClass!: CurdlayoutComponent;
  public masterScreen: MasterScreen;
  public permission: Permission;
  public columnConfig: ColumnConfig[];
  public rowData: any[] = [];
   public useDropdownActions = true;
  public questionsForm!: FormGroup;
  public username!: string;
  readonly questionMaxLength = VALIDATION.LEN_500;
  public qryList = [];
  public assetTypeList: any[] = [];
  public categoryOptions: any[] = [];

      // ── Server-side pagination state ────────────────────────────────────────────
  public totalRecords = 0;
  public currentPage  = 1;
  public pageSize     = 10;
  public searchTerm   = '';
  // ───────────────────────────────────────────────────────────────────────────

  constructor(private formBuilder: FormBuilder, private lang: LangService, private route:ActivatedRoute, private auth: AuthService, private notifier: NotifierService) {
    this.route.params.subscribe((params:any) =>{
      let l = params["language"];
      lang.changeLang(l);
    })

    this.masterScreen = new MasterScreen();
    this.permission = new Permission();

    this.columnConfig = [
      { columnName: 'Question Id', columnKey: 'qnId', dataType: 'String' },
      { columnName: 'Asset Type', columnKey: 'assetTypeName', dataType: 'String' },
      { columnName: 'Category', columnKey: 'categoryName', dataType: 'String' },
      { columnName: 'Question', columnKey: 'question', dataType: 'String' },]

    this.permission.create = true;
    this.permission.edit = true;
    this.permission.view = true;
    this.permission.delete = true;
    this.permission.uploadFile = true;
    this.permission.downloadFile = true;

    this.masterScreen.id = 'Questions';
    this.masterScreen.name = 'Inspection Questions';
    this.masterScreen.description = 'Manage inspection and audit questions.';
    this.masterScreen.permission = this.permission;
    this.masterScreen.columnConfig = this.columnConfig;
    this.masterScreen.header = ["*ASSET TYPE CODE", "ASSET TYPE", "*CATEGORY ID", "CATEGORY", "*QUESTION"];

  }

  ngOnInit() {
    this.fromValidation();
    this.loadAssetTypes();
    this.query();
    if (this.auth.get_loginstatus()) {

    }
  }

  public fromValidation(): void {
    this.questionsForm = this.formBuilder.group({
      assetTypeId: [null, [AppValidators.required()]],
      category: [{ value: null, disabled: true }, [AppValidators.required()]],
      question: [
        '',
        [
          AppValidators.required(),
          AppValidators.minLength(5),
          AppValidators.maxLength(VALIDATION.LEN_500)
        ]
      ]
    });

    this.questionsForm.get('assetTypeId')?.valueChanges.subscribe((assetTypeId: string) => {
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
    this.auth.createService('questions/page', payload)
      .then((data: any) => {
        const rows = Array.isArray(data?.content) ? data.content : [];
        this.rowData = rows.map((item: any) => this.mapQuestionPageItem(item));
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

  /** Same shape as rows from questions/page (nested assetType → flat columns). */
  private mapQuestionPageItem(item: any): any {
    return {
      ...item,
      assetTypeName: item?.assetType?.assetType ?? item?.assetTypeName ?? '',
      assetTypeId: item?.assetType?.id ?? item?.assetTypeId ?? null,
      categoryName: item?.categoryName ?? ''
    };
  }

  /** After PUT /question, merge API `data` into the grid row — avoids refetching questions/page. */
  private applyQuestionUpdateToGrid(apiResponse: any, qnIdFallback: string): void {
    const payload = apiResponse?.data;
    if (!payload || typeof payload !== 'object') {
      return;
    }
    const id = payload.qnId ?? qnIdFallback;
    const idx = this.rowData.findIndex((r: any) => r.qnId === id);
    if (idx < 0) {
      return;
    }
    const merged = this.mapQuestionPageItem({ ...this.rowData[idx], ...payload });
    this.rowData = this.rowData.map((r: any, i: number) =>
      i === idx ? merged : r
    );
  }

  // ── Handler wrappers ─────────────────────────────────────────────────────────

  /** Wrappers so curdlayout invokes with country component as "this". */
  saveHandler   = (form: any, e: any)              => this.save(form, e);
  updateHandler = (row: any, form: any, e: any)    => this.update(row, form, e);
  queryHandler  = (superClass: any)                => this.query(superClass);
  public loadAssetTypes(): void {
    this.auth.queryService('assettypes', {}).then((data: any) => {
      this.assetTypeList = Array.isArray(data) ? data : [];
    }).catch((err) => {
      console.log(err);
      this.assetTypeList = [];
    });
  }

  public loadCategories(assetTypeId?: string, clearSelection: boolean = false, selectedCategory: string | null = null): void {
    const categoryControl = this.questionsForm.get('category');
    if (!assetTypeId) {
      this.categoryOptions = [];
      if (clearSelection) {
        categoryControl?.setValue(null);
      }
      categoryControl?.disable({ emitEvent: false });
      return;
    }

    categoryControl?.enable({ emitEvent: false });
    this.auth.queryService(this.assetClassificationsPath(assetTypeId)).then((data: any) => {
      // API returns: { code, message, data: [...] }
      const list = Array.isArray(data) ? data : (Array.isArray(data?.data) ? data.data : []);
      this.categoryOptions = list;
      if (clearSelection) {
        categoryControl?.setValue(null);
      } else if (selectedCategory !== null && selectedCategory !== undefined) {
        categoryControl?.setValue(selectedCategory, { emitEvent: false });
      }
    }).catch((err) => {
      console.log(err);
      this.categoryOptions = [];
    });
  }

  private assetClassificationsPath(assetTypeId: string): string {
    return `asset/${encodeURIComponent(assetTypeId)}/classifications`;
  }

  // public query(): void {
  //   this.auth.queryService("questions", {}).then((data:any) => {
  //     const rows = Array.isArray(data) ? data : [];
  //     this.rowData = rows.map((item: any) => ({
  //       ...item,
  //       assetTypeName: item.assetType?.assetType ?? ''
  //     }));
  //   }).catch((err) => {
  //     console.log(err);
  //   });
  // }

  public uploadFile = async (file: File): Promise<void> => {
    this.auth.openSpinner();
    const supportedTypes: string[] = ["application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"];
    if (!supportedTypes.includes(file.type)) {
      this.notifier.notify("error", "upload only .xlsx file!");
      this.auth.closeSpinner();
      return;
    }
    try {
      const formData = new FormData();
      formData.append("file", file);
      const res: any = await this.auth.uploadAsset("inspectionQuestions/fileReader/0", formData);
      if (res?.code === "0000") {
        this.notifier.notify("success", res?.message || "File uploaded successfully.");
        //this.query();
        this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
      } else {
        this.notifier.notify("error", res?.message || "Failed to upload file.");
      }
    } catch (err) {
      console.log(err);
      this.notifier.notify("error", "Failed to upload file.");
    } finally {
      this.auth.closeSpinner();
    }
  }

  public save(form: any, e: any): void {
    const pro = { ...form.value };
    const assetTypeId = form.value?.assetTypeId ?? null;
    // Send assetTypeId instead of assetType object
    pro.assetTypeId = assetTypeId;
    pro.question = (form.value['question'] ?? '').toString().trim();
    if (form != null && form.valid) {
      this.auth
        .createService('question', pro)
        .then((data: any) => {
          let res = data;
          if (res.code == '0000') {
            this.notifier.notify('success', res?.message || 'Question created successfully.');
            e.closeModal(data);
          //  this.query();
          this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
          } else {
            this.notifier.notify('error', res?.message || 'Unable to create question.');
          }
        })
        .catch((err) => {
          console.log(err);
          this.notifier.notify('error', 'Failed to create question.');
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
    row.category = form.value['category'];
    row.question = (form.value['question'] ?? '').toString().trim();
    const assetTypeId = form.value?.assetTypeId ?? null;
    // Send assetTypeId instead of assetType object
    row.assetTypeId = assetTypeId;
    delete row.assetType;
    if (form != null && form.valid) {
      this.auth.updateService("question", row).then((data: any) => {
        if (data && (data.code === '0000' || data.code === undefined)) {
          this.notifier.notify('success', data?.message || 'Question updated successfully.');
          this.applyQuestionUpdateToGrid(data, row.qnId);
          e.closeModal(data);
        } else {
          this.notifier.notify('error', data?.message || 'Unable to update question.');
        }
      }).catch((err) => {
        console.log(err);
        this.notifier.notify('error', 'Failed to update question.');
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
    this.auth.deleteService("question", row.qnId).then((data:any) => {
      if (data && (data.code === '0000' || data.code === undefined)) {
        this.notifier.notify('success', data?.message || 'Question deleted successfully.');
       // this.query();
        this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
      } else {
        this.notifier.notify('error', data?.message || 'Unable to delete question.');
      }
    }).catch((err) => {
      console.log(err);
      this.notifier.notify('error', 'Failed to delete question.');
    });
  }



  /**
   *
   * @param row
   * @param form
   */
  public setData(row: any, form: any): void {
    form.patchValue(row);
    const assetTypeId = row.assetType?.id ?? row.assetTypeId ?? null;
    const selectedCategory = row?.category ?? null;
    form.patchValue({
      assetTypeId
    }, { emitEvent: false });
    form.get('assetTypeId')?.setValue(assetTypeId, { emitEvent: false });
    this.loadCategories(assetTypeId, false, selectedCategory);
  }

  view(row: any, form: any) {
    form.patchValue(row);
    const assetTypeId = row.assetType?.id ?? row.assetTypeId ?? null;
    const selectedCategory = row?.category ?? null;
    form.patchValue({
      assetTypeId
    }, { emitEvent: false });
    form.get('assetTypeId')?.setValue(assetTypeId, { emitEvent: false });
    this.loadCategories(assetTypeId, false, selectedCategory);
  }

  new(form: any) {
    this.qryList = [];
    form.get('assetTypeId')?.setValue(null, { emitEvent: false });
    form.get('category')?.setValue(null, { emitEvent: false });
    // curdlayout enables all controls on NEW; force-disable category until asset type is selected
    form.get('category')?.disable({ emitEvent: false });
    this.categoryOptions = [];
    this.loadCategories(undefined, false);
  }

  getError(controlName: string, label?: string): string {
    return getFormError(this.questionsForm.get(controlName), label);
  }
}
