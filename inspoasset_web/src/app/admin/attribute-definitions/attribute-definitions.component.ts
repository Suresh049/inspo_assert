import { Component, OnDestroy, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { AuthService } from '../../services/auth.service';
import { NotifierService } from 'angular-notifier';
import { LangService } from '../../lang.service';
import { AppValidators } from 'src/app/shared/validators/app.validators';
import { VALIDATION } from 'src/app/shared/validators/validation.config';
import { getFormError } from 'src/app/shared/utils/form-error.util';
import { ProjectExcelService } from '../../services/projectexcel.service';

const DATA_TYPES = ['TEXT', 'NUMBER', 'DATE', 'BOOLEAN'];
const STATUSES = ['ACTIVE', 'DEPRECATED'];
/** Attribute code: UPPER_SNAKE_CASE, 2–30 chars (formvaldiation.md). */
const ATTRIBUTE_CODE_PATTERN = /^[A-Z0-9_]{2,30}$/;

function isActiveRecord(item: any): boolean {
  const status = (item?.status ?? item?.activeStatus ?? '').toString().toLowerCase();
  const activeFlag = item?.active;
  if (typeof activeFlag === 'boolean') {
    return activeFlag;
  }
  if (typeof activeFlag === 'string') {
    return activeFlag.toLowerCase() === 'true';
  }
  return status ? status === 'active' : true;
}

@Component({
  selector: 'app-attribute-definitions',
  templateUrl: './attribute-definitions.component.html',
  styleUrls: ['./attribute-definitions.component.scss']
})
export class AttributeDefinitionsComponent implements OnInit, OnDestroy {
  list: any[] = [];
  allCategories: any[] = [];
  private categoriesLoadedForAssetTypes: Record<string, boolean> = {};
  filterCategories: any[] = [];
  formCategories: any[] = [];
  assetTypes: any[] = [];
  loading = false;
  saving = false;
  deleting = false;
  filterAssetTypeId = '';
  filterCategoryId = '';
  filterStatus = '';
  selectedRow: any = null;
  isViewMode = false;
  viewRow: any = null;
  rowToDelete: any = null;
  form!: FormGroup;
  readonly attributeCodeMaxLength = 30;
  readonly displayNameMinLength = 2;
  readonly displayNameMaxLength = 100;
  readonly descriptionMaxLength = 500;
  readonly unitMaxLength = 20;
  readonly dataTypes = DATA_TYPES;
  readonly statuses = STATUSES;
  langRoute = 'en';

  // ---- Server-side pagination state ----
  currentPage: number = 1;        // 1-based for UI display
  pageSize: number = 10;
  totalElements: number = 0;
  totalPages: number = 0;
  searchText: string = '';
  private searchDebounceTimer: ReturnType<typeof setTimeout> | null = null;
  // ---- End pagination state ----

  constructor(
    private fb: FormBuilder,
    private auth: AuthService,
    private notifier: NotifierService,
    private modal: NgbModal,
    private lang: LangService,
    private excel: ProjectExcelService
  ) {
    this.buildForm();
  }

  ngOnInit(): void {
    this.langRoute = this.lang.getLanguage() || 'en';
    this.loadAssetTypes();
    this.load();
  }

  ngOnDestroy(): void {
    if (this.searchDebounceTimer) {
      clearTimeout(this.searchDebounceTimer);
      this.searchDebounceTimer = null;
    }
  }

  refreshPage(): void {
    this.currentPage = 1;
    this.loadAssetTypes();
    this.load();
  }

  // ---- Pagination helpers ----

  get pages(): number[] {
    return Array.from({ length: this.totalPages }, (_, i) => i + 1);
  }

  goToPage(page: number): void {
    if (page < 1 || page > this.totalPages || page === this.currentPage) return;
    this.currentPage = page;
    this.load();
  }

  onPageSizeChange(size: number): void {
    this.pageSize = size;
    this.currentPage = 1;
    this.load();
  }

  onSearch(): void {
    this.currentPage = 1;
    this.load();
  }

  onSearchTextChange(value: string): void {
    this.searchText = value ?? '';
    if (this.searchDebounceTimer) {
      clearTimeout(this.searchDebounceTimer);
    }
    this.searchDebounceTimer = setTimeout(() => {
      this.currentPage = 1;
      this.load();
    }, 300);
  }

  // ---- End pagination helpers ----

  downloadExcel(): void {
    const headers = [
      'attributeCode', 'displayName', 'dataType', 'assetType',
      'category', 'isRequired', 'sortOrder', 'status',
      'description', 'unit', 'allowedValues'
    ];
    const rowData = this.list.map((row: any) => ({
      attributeCode: row.attributeCode ?? '',
      displayName: row.displayName ?? '',
      dataType: row.dataType ?? '',
      assetType: this.assetTypeName(row),
      category: this.categoryName(row.categoryId),
      isRequired: row.isRequired ? 'Yes' : 'No',
      sortOrder: row.sortOrder ?? '',
      status: row.status ?? '',
      description: row.description ?? '',
      unit: row.unit ?? '',
      allowedValues: row.allowedValues ?? ''
    }));
    this.excel.downloadAsExcel('attribute-definitions', 'Attribute definitions', headers, rowData);
  }

  private buildForm(): void {
    this.form = this.fb.group(
      {
        attributeDefinitionId: [null],
        /** Hidden from UI; set on edit from row, derived on save for create. */
        attributeCode: ['', [Validators.maxLength(this.attributeCodeMaxLength)]],
        displayName: [
          '',
          [
            AppValidators.required(),
            AppValidators.noLeadingTrailingSpaces(),
            AppValidators.minLength(this.displayNameMinLength),
            AppValidators.maxLength(this.displayNameMaxLength),
            AppValidators.pattern(VALIDATION.PATTERN_LABEL, VALIDATION.PATTERN_KEYS.LABEL)
          ]
        ],
        description: ['', Validators.maxLength(this.descriptionMaxLength)],
        dataType: ['TEXT', [Validators.required, Validators.pattern(/^(TEXT|NUMBER|DATE|BOOLEAN)$/)]],
        unit: ['', [Validators.maxLength(this.unitMaxLength), Validators.pattern(/^[a-zA-Z0-9/]*$/)]],
        allowedValues: ['', Validators.maxLength(2000)],
        assetTypeId: [null, Validators.required],
        categoryId: [{ value: null, disabled: true }, Validators.required],
        isRequired: [false],
        sortOrder: [0, [Validators.required, Validators.min(0), Validators.pattern(/^\d+$/)]],
        status: ['ACTIVE', Validators.required]
      }
    );

    this.form.get('assetTypeId')?.valueChanges.subscribe((assetTypeId: string) => {
      this.loadFormCategories(assetTypeId, true);
    });
  }

  loadAssetTypes(): void {
    this.auth.queryService('assettypes', {}).then((data: any) => {
      const raw = Array.isArray(data) ? data : [];
      this.assetTypes = raw.filter(isActiveRecord);
    }).catch(() => {
      this.assetTypes = [];
    });
  }

  private ensureCategoriesLoaded(assetTypeId: string): Promise<void> {
    if (!assetTypeId) return Promise.resolve();
    if (this.categoriesLoadedForAssetTypes[assetTypeId]) return Promise.resolve();

    return this.auth
      .queryService(this.assetClassificationsPath(assetTypeId))
      .then((data: any) => {
        const arr = Array.isArray(data)
          ? data
          : (Array.isArray(data?.data) ? data.data : []);

        const assetTypeName = this.assetTypes.find((t: any) => t.id === assetTypeId)?.assetType ?? '';
        const mapped = arr.map((c: any) => ({
          ...c,
          assetType: c.assetType ?? { id: assetTypeId, assetType: assetTypeName }
        }));

        const existing = new Set(this.allCategories.map((x: any) => x?.categoryId));
        const deduped = mapped.filter((c: any) => !existing.has(c?.categoryId));
        this.allCategories = [...this.allCategories, ...deduped];
        this.categoriesLoadedForAssetTypes[assetTypeId] = true;
      })
      .catch(() => {});
  }

  /**
   * Build POST body — mirrors PageRequestData on backend.
   * Filters are passed as extra fields; backend can ignore or apply them.
   */
  private buildPageRequest(): object {
    return {
      page: this.currentPage - 1,   // Spring is 0-based
      size: this.pageSize,
      search: this.searchText.trim(),
      assetTypeId: this.filterAssetTypeId || null,
      categoryId: this.filterCategoryId || null,
      status: this.filterStatus || null
    };
  }

  load(): void {
    this.loading = true;
    this.auth.createService('attributeDefinitions/page', this.buildPageRequest())
      .then((data: any) => {
        // Spring Page<T> response shape:
        // { content: [], totalElements: N, totalPages: N, size: N, number: N }
        this.list           = data?.content       || [];
        this.totalElements  = data?.totalElements || 0;
        this.totalPages     = data?.totalPages    || 0;
        this.pageSize       = data?.size          || this.pageSize;
        this.loading = false;
      })
      .catch(() => {
        this.list = [];
        this.totalElements = 0;
        this.totalPages = 0;
        this.loading = false;
        this.notifier.notify('error', 'Failed to load attribute definitions.');
      });
  }

  openAdd(content: any): void {
    this.isViewMode = false;
    this.viewRow = null;
    this.form.enable({ emitEvent: false });
    this.selectedRow = null;
    this.form.reset(
      {
        attributeDefinitionId: null,
        attributeCode: '',
        displayName: '',
        description: '',
        dataType: 'TEXT',
        unit: '',
        allowedValues: '',
        assetTypeId: null,
        categoryId: null,
        isRequired: false,
        sortOrder: 0,
        status: 'ACTIVE'
      },
      { emitEvent: false }
    );
    this.loadFormCategories(undefined, false);
    this.modal.open(content, { size: 'lg', backdrop: 'static' });
  }

  openEdit(row: any, content: any): void {
    this.isViewMode = false;
    this.viewRow = null;
    this.form.enable({ emitEvent: false });
    this.selectedRow = row;
    const assetTypeId = this.normalizeId(row.assetType?.id || row.assetTypeId) ?? undefined;
    const categoryId = this.normalizeId(row.categoryId || row.category?.categoryId || row.category?.id);
    this.form.patchValue({
      attributeDefinitionId: row.attributeDefinitionId,
      attributeCode: (row.attributeCode || '').toString().trim(),
      displayName: row.displayName || '',
      description: row.description ?? '',
      dataType: row.dataType || 'TEXT',
      unit: row.unit || '',
      allowedValues: row.allowedValues || '',
      assetTypeId,
      categoryId,
      isRequired: row.isRequired === true,
      sortOrder: row.sortOrder != null ? row.sortOrder : 0,
      status: row.status || 'ACTIVE'
    }, { emitEvent: false });
    this.loadFormCategories(assetTypeId, false, categoryId, false);
    this.modal.open(content, { size: 'lg', backdrop: 'static' });
  }

  openView(row: any, content: any): void {
    this.isViewMode = true;
    this.viewRow = row;
    this.form.enable({ emitEvent: false });
    this.selectedRow = row;
    const assetTypeId = this.normalizeId(row.assetType?.id || row.assetTypeId) ?? undefined;
    const categoryId = this.normalizeId(row.categoryId || row.category?.categoryId || row.category?.id);
    this.form.patchValue({
      attributeDefinitionId: row.attributeDefinitionId,
      attributeCode: (row.attributeCode || '').toString().trim(),
      displayName: row.displayName || '',
      description: row.description ?? '',
      dataType: row.dataType || 'TEXT',
      unit: row.unit || '',
      allowedValues: row.allowedValues || '',
      assetTypeId,
      categoryId,
      isRequired: row.isRequired === true,
      sortOrder: row.sortOrder != null ? row.sortOrder : 0,
      status: row.status || 'ACTIVE'
    }, { emitEvent: false });
    this.loadFormCategories(assetTypeId, false, categoryId, true);
    this.modal.open(content, { size: 'lg', backdrop: 'static' });
  }

  save(content: any): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const payload = { ...this.form.getRawValue() };
    payload.displayName = (payload.displayName ?? '').toString().trim();
    payload.attributeCode = this.resolveAttributeCode(
      payload.displayName,
      (payload.attributeCode ?? '').toString().trim().toUpperCase()
    );
    if (!ATTRIBUTE_CODE_PATTERN.test(payload.attributeCode)) {
      this.notifier.notify(
        'error',
        'Display name must contain at least 2 valid characters (letters or digits) to generate a valid attribute ID.'
      );
      return;
    }
    payload.description   = (payload.description   ?? '').toString().trim();
    payload.unit          = (payload.unit          ?? '').toString().trim();
    payload.allowedValues = (payload.allowedValues ?? '').toString().trim();

    if (payload.attributeDefinitionId) {
      this.saving = true;
      this.auth.updateService('attributeDefinitions', payload).then((res: any) => {
        this.saving = false;
        if (res && (res.code === '0000' || res.code === undefined)) {
          this.notifier.notify('success', res?.message || 'Attribute definition updated.');
          this.modal.dismissAll();
          if (res?.code === '0000' && res?.data != null) {
            this.patchAttributeDefinitionRowFromResponse(payload.attributeDefinitionId, res.data);
          } else {
            this.load();
          }
        } else {
          this.notifier.notify('error', res?.message || 'Update failed.');
        }
      }).catch(() => {
        this.saving = false;
        this.notifier.notify('error', 'Failed to update attribute definition.');
      });
    } else {
      delete payload.attributeDefinitionId;
      this.saving = true;
      this.auth.createService('attributeDefinitions', payload).then((res: any) => {
        this.saving = false;
        if (res && (res.code === '0000' || res.code === undefined)) {
          this.notifier.notify('success', res?.message || 'Attribute definition created.');
          this.modal.dismissAll();
          this.currentPage = 1;
          this.load();
        } else {
          this.notifier.notify('error', res?.message || 'Create failed.');
        }
      }).catch(() => {
        this.saving = false;
        this.notifier.notify('error', 'Failed to create attribute definition.');
      });
    }
  }

  openDelete(row: any, content: any): void {
    if (!row || !row.attributeDefinitionId) return;
    this.rowToDelete = row;
    this.modal.open(content, { ariaLabelledBy: 'modal-basic-title', size: 'sm', backdrop: 'static' });
  }

  deleteRow(): void {
    if (!this.rowToDelete || !this.rowToDelete.attributeDefinitionId) return;
    this.deleting = true;
    this.auth.deleteService('attributeDefinitions', this.rowToDelete.attributeDefinitionId).then((res: any) => {
      this.deleting = false;
      if (res && (res.code === '0000' || res.code === undefined)) {
        this.notifier.notify('success', res?.message || 'Attribute definition removed.');
        this.rowToDelete = null;
        this.modal.dismissAll();
        // If last item on page was deleted, go back one page
        if (this.list.length === 1 && this.currentPage > 1) {
          this.currentPage--;
        }
        this.load();
      } else {
        this.notifier.notify('error', res?.message || 'Delete failed.');
      }
    }).catch(() => {
      this.deleting = false;
      this.notifier.notify('error', 'Failed to delete attribute definition.');
    });
  }

  categoryName(categoryId: string | null): string {
    if (!categoryId) return '—';
    const fromList = this.list.find((row: any) => row?.categoryId === categoryId)?.categoryName;
    if (fromList) return fromList;
    const c = this.allCategories.find((x: any) => x.categoryId === categoryId);
    return c ? (c.description || c.categoryName || c.categoryId) : categoryId;
  }

  assetTypeName(row: any): string {
    if (row?.assetType?.assetType) return row.assetType.assetType;
    if (row?.assetTypeName) return row.assetTypeName;
    const category = this.allCategories.find((x: any) => x.categoryId === row?.categoryId);
    return category?.assetType?.assetType || '—';
  }

onFilterAssetTypeChange(assetTypeId?: string): void {
  this.filterAssetTypeId = assetTypeId ?? '';
  this.filterCategories = [];
  this.filterCategoryId = '';
    if (this.filterAssetTypeId) {
      this.ensureCategoriesLoaded(this.filterAssetTypeId).then(() => {
        this.filterCategories = this.allCategories.filter(
          (x: any) => x.assetType?.id === this.filterAssetTypeId && isActiveRecord(x)
        );
        this.applyFilters();
      });
      return;
    }
    this.applyFilters();
  }

  onFilterCategoryChange(categoryId?: string): void {
    this.filterCategoryId = categoryId ?? this.filterCategoryId;
    this.applyFilters();
  }

  onFilterStatusChange(status?: string): void {
    this.filterStatus = status ?? this.filterStatus;
    this.applyFilters();
  }

  applyFilters(): void {
    if (this.filterAssetTypeId && !this.categoriesLoadedForAssetTypes[this.filterAssetTypeId]) {
      this.ensureCategoriesLoaded(this.filterAssetTypeId).then(() => this.load());
      return;
    }
    this.load();
  }

  resetFilters(): void {
    this.filterAssetTypeId = '';
    this.filterCategoryId = '';
    this.filterStatus = '';
    this.filterCategories = [];
    this.applyFilters();
  }


  getError(controlName: string, label?: string): string {
    const control = this.form.get(controlName);
    if (controlName === 'unit' && control?.errors?.['pattern'] && (control.dirty || control.touched)) {
      return `${label || 'Unit'} may only contain letters, digits, and "/".`;
    }
    return getFormError(control, label);
  }

  preventNegativeKey(event: KeyboardEvent): void {
    if (event.key === '-') event.preventDefault();
  }

  private resolveAttributeCode(displayName: string, currentUpper: string): string {
    if (currentUpper.length >= 2 && /^[A-Z0-9_]+$/.test(currentUpper)) {
      return currentUpper.slice(0, this.attributeCodeMaxLength);
    }
    return AttributeDefinitionsComponent.deriveCodeFromDisplay(displayName).slice(0, this.attributeCodeMaxLength);
  }

private static deriveCodeFromDisplay(displayName: string): string {
  let fromName = (displayName ?? '')
    .toString()
    .toUpperCase()
    .replace(/[^A-Z0-9]+/g, '_')
    .replace(/_+/g, '_')
    .replace(/^_|_$/g, '');

  if (fromName.length < 2) {
    fromName = 'ATTR';
  }

  return fromName;
}

  private loadFormCategories(
    assetTypeId?: string,
    clearSelection: boolean = false,
    selectedCategoryId?: string | null,
    readOnlyMode: boolean = false
  ): void {
    const categoryControl = this.form.get('categoryId');
    const normalizedSelectedCategoryId = this.normalizeId(selectedCategoryId);
    if (!assetTypeId) {
      this.formCategories = [];
      if (clearSelection) categoryControl?.setValue(null);
      categoryControl?.disable({ emitEvent: false });
      return;
    }
    if (!readOnlyMode) {
      categoryControl?.enable({ emitEvent: false });
    }
    this.auth.queryService(this.assetClassificationsPath(assetTypeId)).then((data: any) => {

      this.formCategories = Array.isArray(data) ? data : (Array.isArray(data?.data) ? data.data : []);
      if (clearSelection) categoryControl?.setValue(null);

      // API returns: { code, message, data: [...] }
      const list = Array.isArray(data) ? data : (Array.isArray(data?.data) ? data.data : []);
      this.formCategories = list.filter((item: any) => {
        if (isActiveRecord(item)) return true;
        // In edit mode, keep selected category visible even if currently inactive.
        return this.normalizeId(item?.categoryId ?? item?.id) === normalizedSelectedCategoryId;
      });
      if (clearSelection) {
        categoryControl?.setValue(null);
      } else if (normalizedSelectedCategoryId != null) {
        categoryControl?.setValue(normalizedSelectedCategoryId, { emitEvent: false });
      }
      if (readOnlyMode) {
        this.form.disable({ emitEvent: false });
      }
    }).catch(() => {
      this.formCategories = [];
      if (readOnlyMode) {
        this.form.disable({ emitEvent: false });
      }
    });
  }

  private assetClassificationsPath(assetTypeId: string): string {
    return `asset/${encodeURIComponent(assetTypeId)}/classifications`;
  }

  private normalizeId(value: unknown): string | null {
    if (value === null || value === undefined || value === '') return null;
    return String(value);
  }

  private patchAttributeDefinitionRowFromResponse(attributeDefinitionId: any, serverData: Record<string, unknown>): void {
    if (attributeDefinitionId == null || !serverData || typeof serverData !== 'object') return;
    const id = String(attributeDefinitionId);
    const idx = this.list.findIndex((r: any) => String(r?.attributeDefinitionId) === id);
    if (idx === -1) return;
    Object.assign(this.list[idx], serverData);
  }

}
