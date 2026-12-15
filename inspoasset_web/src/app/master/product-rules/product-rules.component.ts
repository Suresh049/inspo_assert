import { Component, OnInit } from '@angular/core';
import {
  FormBuilder, FormControl, FormGroup,
  FormArray, Validators, AbstractControl, ValidatorFn
} from '@angular/forms';
import { Router, ActivatedRoute } from '@angular/router';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { NotifierService } from 'angular-notifier';
import { LangService } from 'src/app/lang.service';
import { AuthService } from 'src/app/services/auth.service';

export type InspectionType = 'numeric' | 'visual';

export interface ProductDto    { productCode: string; productName: string; }
export interface CheckPointDto { id: number; code: string; name: string; unit: string; inspectionType: string; }

export interface CheckPointRow {
  checkPoint:     string;
  inspectionType: string;
  floorValue:     number | null;
  standardValue:  number | null;
  ceilingValue:   number | null;
  unit:           string;
  remark?:        string;
}

export interface ProductRule {
  id?:            number;
  productCode:    string;
  checkPoint:     string;
  inspectionType: InspectionType;
  floorValue?:    number | null;
  standardValue?: number | null;
  ceilingValue?:  number | null;
  unit?:          string;
  remark?:        string;
}
export interface ProductRuleList {
  id?:            number;
  productCode:    string;
  productName:     string;
  checkPointSize: number;
}

// ── Custom validator: ceiling > floor ─────────────────────────
function ceilingGreaterThanFloor(): ValidatorFn {
  return (group: AbstractControl) => {
    const floor   = group.get('floorValue')?.value;
    const ceiling = group.get('ceilingValue')?.value;
    const type    = (group.get('inspectionType')?.value || '').toLowerCase();

    if (type !== 'numeric') return null;
    if (floor == null || ceiling == null) return null;

    const f = parseFloat(String(floor));
    const c = parseFloat(String(ceiling));

    if (!isNaN(f) && !isNaN(c) && c <= f) {
      return { ceilingNotGreaterThanFloor: true };
    }
    return null;
  };
}

@Component({
  selector: 'app-product-rules',
  templateUrl: './product-rules.component.html',
  styleUrls: ['./product-rules.component.scss']
})
export class ProductRulesComponent implements OnInit {

  // ── Auth ──────────────────────────────────────────────────────
  userData: any = JSON.parse(localStorage.getItem('astarax_user') || '{}');
  langRoute = 'en';

  // ── Form ─────────────────────────────────────────────────────
  public rulesForm!: FormGroup;
  editMode      = false;
  viewMode      = false;   // true = read-only, hides Add/Delete/Submit
  selectedData: any = {};

  // ── Master data ───────────────────────────────────────────────
  products:                 ProductDto[] = [];
  checkPoints:              CheckPointDto[] = [];
  visibleCheckPointCodes = new Set<string>();

  // ── Pre-computed available checkpoints per row ────────────────
  // Rebuilt whenever any row's checkPoint value changes or a row is added/removed.
  // Using a plain array (not a method) so Angular's template binding can
  // detect changes via reference equality and re-render correctly.
  availableCheckpointsMap: CheckPointDto[][] = [];

  // ── Product search / filter ───────────────────────────────────
  /** The product code currently selected in the filter bar (null = show all) */
  selectedFilterProduct: string | null = null;

  // ── Table data ────────────────────────────────────────────────
  rules:      ProductRuleList[] = [];
  count:      any = null;
  loading = false;

  // ── Filters ───────────────────────────────────────────────────
  searchText      = '';
  inspTypeFilter: InspectionType | '' = '';
  startDate = this.getDateStringDaysAgo(30);
  endDate   = this.getTodayString();

  // ── Pagination ────────────────────────────────────────────────
  currentPage = 1;
  pageSize    = 10;
  totalItems  = 0;

  // ── Delete ────────────────────────────────────────────────────
  rowToDelete: any = null;
  deleting = false;
 today(): string { return new Date().toISOString().split('T')[0]; }
  constructor(
    private fb: FormBuilder,
    private auth: AuthService,
    private router: Router,
    private route: ActivatedRoute,
    private lang: LangService,
    private notify: NotifierService,
    private modal: NgbModal
  ) {}

  // ── Lifecycle ─────────────────────────────────────────────────

  ngOnInit(): void {
    this.route.params.subscribe((params: any) => {
      const l = params['language'];
      if (l) this.langRoute = l;
      this.lang.changeLang(l);
      this.langRoute = this.lang.getLanguage();
    });

    this.buildForm();
    this.loadMasterData();
    this.loadRules();
    this.loadRulesCount();
  }

  // ── Form ──────────────────────────────────────────────────────

  private buildForm(): void {
    this.rulesForm = this.fb.group({
      productCode: [null, [Validators.required]],
      checkPoints: this.fb.array([])
    });
  }

  get checkPointsFormArray(): FormArray {
    return this.rulesForm.get('checkPoints') as FormArray;
  }

  get checkPointControls(): AbstractControl[] {
    return this.checkPointsFormArray.controls;
  }

  // ── Build one checkpoint row ──────────────────────────────────

  private buildCheckPointRow(data?: any): FormGroup {
    const row = this.fb.group({
      checkPoint:    [data?.checkPoint    || null, Validators.required],
      inspectionType:[data?.inspectionType || ''],   // auto-filled, read-only
      floorValue:    [data?.floorValue    ?? null],
      standardValue: [data?.standardValue ?? null],
      ceilingValue:  [data?.ceilingValue  ?? null],
      unit:          [data?.unit          || ''],    // auto-filled, read-only
      remark:        [data?.remark        || '']
    }, { validators: ceilingGreaterThanFloor() });   // ✅ group-level validator

    // ── When checkpoint selected: auto-fill type + unit, set validators ──
    row.get('checkPoint')?.valueChanges.subscribe((code: string) => {
      const cp = this.checkPoints.find(x => x.code === code);

      if (cp) {
        const type = (cp.inspectionType || '').toLowerCase();

        // ✅ Clear numeric values when switching to visual
        if (type === 'visual') {
          row.patchValue({
            inspectionType: cp.inspectionType,
            unit:           cp.unit || '',
            floorValue:     null,
            standardValue:  null,
            ceilingValue:   null
          }, { emitEvent: false });
        } else {
          row.patchValue({
            inspectionType: cp.inspectionType,
            unit:           cp.unit || ''
          }, { emitEvent: false });
        }

        // ✅ Apply validators based on type
        this.applyRowValidators(row, type);
        // Rebuild map so other rows' dropdowns update immediately
        // this.rebuildAvailableCheckpointsMap();
      }

      setTimeout(() => this.refreshVisibleCheckPoints());
    });

    // Apply validators for pre-filled rows (edit mode)
    if (data?.inspectionType) {
      const type = (data.inspectionType || '').toLowerCase();
      this.applyRowValidators(row, type);
    }

    return row;
  }

  // ── Apply / clear validators per row based on inspectionType ──

  private applyRowValidators(row: FormGroup, type: string): void {
    const isNum = type === 'numeric';

    const floor    = row.get('floorValue');
    const standard = row.get('standardValue');
    const ceiling  = row.get('ceilingValue');
    const unit     = row.get('unit');

    if (isNum) {
      // ✅ Numeric: floor, standard, ceiling, unit all required
      floor?.setValidators([Validators.required, Validators.min(0)]);
      standard?.setValidators([Validators.required, Validators.min(0)]);
      ceiling?.setValidators([Validators.required, Validators.min(0)]);
      unit?.setValidators([Validators.required]);
    } else {
      // ✅ Visual: no numeric fields required
      floor?.clearValidators();
      standard?.clearValidators();
      ceiling?.clearValidators();
      unit?.clearValidators();
    }

    floor?.updateValueAndValidity({ emitEvent: false });
    standard?.updateValueAndValidity({ emitEvent: false });
    ceiling?.updateValueAndValidity({ emitEvent: false });
    unit?.updateValueAndValidity({ emitEvent: false });

    // Re-run group validator after field validators change
    row.updateValueAndValidity({ emitEvent: false });
  }

  addCheckpointRow(): void {
    this.checkPointsFormArray.push(this.buildCheckPointRow());
    this.refreshVisibleCheckPoints();
  }

  removeCheckpointRow(index: number): void {
    this.checkPointsFormArray.removeAt(index);
    this.refreshVisibleCheckPoints();
  }

  // ── isNumeric: true if the row at index is numeric ────────────
  isRowNumeric(index: number): boolean {
    const type = this.checkPointsFormArray.at(index)?.get('inspectionType')?.value || '';
    return type.toLowerCase() === 'numeric';
  }

  // ── Show numeric columns if ANY row is numeric ────────────────
  get hasAnyNumeric(): boolean {
    return this.checkPointControls.some(row =>
      (row.get('inspectionType')?.value || '').toLowerCase() === 'numeric'
    );
  }

  // ── Validation helpers ────────────────────────────────────────

  formValidAndTouched(controlName: string): boolean {
    const c = this.rulesForm?.get(controlName);
    if (!c) return false;
    return c.invalid && (c.touched || c.dirty);
  }

  rowFieldInvalid(rowIndex: number, fieldName: string): boolean {
    const ctrl = this.checkPointsFormArray.at(rowIndex)?.get(fieldName);
    if (!ctrl) return false;
    return ctrl.invalid && (ctrl.touched || ctrl.dirty);
  }

  // ✅ Check ceiling > floor group error
  rowCeilingError(rowIndex: number): boolean {
    const row = this.checkPointsFormArray.at(rowIndex) as FormGroup;
    if (!row) return false;
    return !!(row.errors?.['ceilingNotGreaterThanFloor'] && row.touched);
  }

  markAllTouched(): void {
    this.rulesForm.markAllAsTouched();
    this.checkPointsFormArray.controls.forEach(row => {
      (row as FormGroup).markAllAsTouched();
      Object.values((row as FormGroup).controls).forEach(c => c.markAsTouched());
    });
  }

  // ── Master data ───────────────────────────────────────────────

  private loadMasterData(): void {
    this.auth.queryService('products/rule-product', {}).then((data: any) => {
      this.products = Array.isArray(data) ? data : [];
    }).catch(() => { this.products = []; });

    this.auth.queryService('check-points', {}).then((data: any) => {
      this.checkPoints = Array.isArray(data) ? data : [];
      this.refreshVisibleCheckPoints();
    }).catch(() => {
      this.checkPoints = [];
      this.refreshVisibleCheckPoints();
    });
  }

  private loadProducts(): void {
    this.auth.queryService('products/rule-product', {}).then((data: any) => {
      this.products = Array.isArray(data) ? data : [];
    }).catch(() => { this.products = []; });
  }

  // ── Product filter (table filter bar) ─────────────────────────

  /**
   * Called when the user picks (or clears) a product in the filter bar.
   * Resets pagination and reloads the rules list filtered by that product.
   */
  onProductFilterChange(productCode: string | null): void {
    this.selectedFilterProduct = productCode ?? null;
    this.currentPage = 1;
    this.loadRules();
  }

  // ── Modal open / close ────────────────────────────────────────

  openNew(): void {
    this.editMode     = false;
    this.viewMode     = false;
    this.selectedData = {};

    this.rulesForm.reset();
    this.rulesForm.enable();
    this.checkPointsFormArray.clear();
    this.addCheckpointRow();
    // this.rebuildAvailableCheckpointsMap();

    Object.keys(this.rulesForm.controls).forEach(k =>
      this.rulesForm.get(k)?.enable()
    );

    this.showModal();
  }

  openEdit(productCode: string): void {
    this.editMode = true;
    this.viewMode = false;

    this.rulesForm.reset();
    this.checkPointsFormArray.clear();
    this.rulesForm.enable();
 this.rulesForm.get('productCode')?.disable();
    // ✅ Fixed: use path param
    this.auth.queryService(`product-rules/by-product/${productCode}`, {})
      .then((data: any) => {
        const list: ProductRule[] = Array.isArray(data) ? data : [];
        this.selectedData = { ...list };
        this.rulesForm.patchValue({ productCode: productCode });

        if (list.length > 0) {
          list.forEach(r => {
            this.checkPointsFormArray.push(this.buildCheckPointRow({
              checkPoint:    r.checkPoint,
              inspectionType: r.inspectionType,
              floorValue:    r.floorValue    ?? null,
              standardValue: r.standardValue ?? null,
              ceilingValue:  r.ceilingValue  ?? null,
              unit:          r.unit          ?? '',
              remark:        r.remark        ?? ''
            }));
          });
        } else {
          this.addCheckpointRow();
        }
        this.refreshVisibleCheckPoints();
      })
      .catch(() => {
        this.rulesForm.patchValue({ productCode: productCode });
        this.addCheckpointRow();
        this.refreshVisibleCheckPoints();
      });

    this.showModal();
  }

  openView(productCode: string): void {
    this.editMode = false;
    this.viewMode = true;

    this.rulesForm.reset();
    this.checkPointsFormArray.clear();

    this.auth.queryService(`product-rules/by-product/${productCode}`, {})
      .then((data: any) => {
        const list: ProductRule[] = Array.isArray(data) ? data : [];
        this.selectedData = { ...list };
        this.rulesForm.patchValue({ productCode: productCode });

        if (list.length > 0) {
          list.forEach(r => {
            this.checkPointsFormArray.push(this.buildCheckPointRow({
              checkPoint:     r.checkPoint,
              inspectionType: r.inspectionType,
              floorValue:     r.floorValue    ?? null,
              standardValue:  r.standardValue ?? null,
              ceilingValue:   r.ceilingValue  ?? null,
              unit:           r.unit          ?? '',
              remark:         r.remark        ?? ''
            }));
          });
        }
        // Disable entire form in view mode
        this.rulesForm.disable();
        // this.rebuildAvailableCheckpointsMap();
      })
      .catch(() => {
        this.rulesForm.patchValue({ productCode: productCode });
        this.rulesForm.disable();
        // this.rebuildAvailableCheckpointsMap();
      });

    this.showModal();
  }

  // ── Switch from View → Edit without closing the modal ────────
  switchToEdit(): void {
    this.viewMode = false;
    this.editMode = true;
    this.rulesForm.enable();
    // Re-disable the auto-filled read-only fields on each row
    this.checkPointsFormArray.controls.forEach(row => {
      (row as any).get('inspectionType')?.disable();
      (row as any).get('unit')?.disable();
    });
  }

  closeModal(): void {
    this.hideModal();
    setTimeout(() => {
      this.editMode     = false;
      this.viewMode     = false;
      this.selectedData = {};
      this.rulesForm.reset();
      this.rulesForm.enable();
      this.checkPointsFormArray.clear();
    }, 300);
  }

  private showModal(): void {
    const mdW  = document.getElementById('productRulesModal');
    const body = document.getElementsByTagName('body')[0];
    body.classList.add('modal-open');
    mdW?.classList.remove('hide');
    mdW?.classList.add('show');
  }

  private hideModal(): void {
    const mdW  = document.getElementById('productRulesModal');
    const body = document.getElementsByTagName('body')[0];
    body.classList.remove('modal-open');
    mdW?.classList.remove('show');
    mdW?.classList.add('hide');
  }

  // ── Save ─────────────────────────────────────────────────────

  saveForm(): void {
    this.markAllTouched();

    if (!this.rulesForm.valid) return;

    if (this.checkPointsFormArray.length === 0) {
      this.notify.notify('error', 'Add at least one check point.');
      return;
    }

    // ✅ Check all rows for ceiling > floor error
    const hasCeilingError = this.checkPointControls.some((row, i) =>
      this.rowCeilingError(i)
    );
    if (hasCeilingError) {
      this.notify.notify('error', 'Ceiling value must be greater than Floor value.');
      return;
    }

    const raw         = this.rulesForm.getRawValue();
    const productCode = raw.productCode;

    // ✅ Per-row inspectionType used; numeric fields nulled for visual
    const payloadList = (raw.checkPoints as any[]).map(row => {
      const rowType = (row.inspectionType || '').toLowerCase();
      const isNum   = rowType === 'numeric';

      return {
        productCode,
        inspectionType: rowType,
        checkPoint:    row.checkPoint,
        floorValue:    isNum && row.floorValue    != null ? parseFloat(String(row.floorValue))    : '0.000',
        standardValue: isNum && row.standardValue != null ? parseFloat(String(row.standardValue)) : '0.000',
        ceilingValue:  isNum && row.ceilingValue  != null ? parseFloat(String(row.ceilingValue))  : '0.000',
        unit:          row.unit || null,
        remark:        row.remark ? String(row.remark).trim() : null
      };
    });

    if (!this.editMode) {
      this.auth.createService('product-rules/bulk', payloadList)
        .then((res: any) => {
          if (this.isApiSuccess(res)) {
            this.notify.notify('success', res?.message || 'Rules saved');
            this.closeModal();
            this.loadRules();
            this.loadRulesCount();
            this.loadProducts();
          } else {
            this.notify.notify('error', this.getErrorMessage(res, 'Save failed'));
          }
        })
        .catch(() => this.notify.notify('error', 'Error saving rules'));

    } else {
      const updatePayload = payloadList.map(p => ({
        ...p,
        id: this.selectedData?.id ?? null
      }));

      this.auth.createService('product-rules/bulk', updatePayload)
        .then((res: any) => {
          if (this.isApiSuccess(res)) {
            this.notify.notify('success', 'Rules updated');
            this.closeModal();
            this.loadRules();
            this.loadRulesCount();
          } else {
            this.notify.notify('error', this.getErrorMessage(res, 'Update failed'));
          }
        })
        .catch(() => this.notify.notify('error', 'Error updating rules'));
    }
  }

  // ── Load list ─────────────────────────────────────────────────

  loadRules(): void {
    this.loading = true;
    const payload = {
      page:           this.currentPage - 1,
      size:           this.pageSize,
      search:         this.searchText            || '',
      startDate:      this.startDate             || '',
      endDate:        this.endDate               || '',
      inspectionType: this.inspTypeFilter        || '',
      // ✅ Send selected product filter to backend (empty string = no filter)
      productCode:    this.selectedFilterProduct || ''
    };
    this.auth.createService('product-rules/page', payload)
      .then((data: any) => {
        if (data) {
          this.rules      = data.content       || [];
          this.totalItems = data.totalElements || 0;
        } else {
          this.rules      = [];
          this.totalItems = 0;
        }
        this.loading = false;
      })
      .catch(() => {
        this.rules      = [];
        this.totalItems = 0;
        this.loading    = false;
      });
  }

  loadRulesCount(): void {
    this.auth.queryService('product-rules/count', {})
      .then((data: any) => { this.count = data; })
      .catch(() => { this.count = null; });
  }

  // ── Filters ───────────────────────────────────────────────────

  onSearch(): void       { this.currentPage = 1; this.loadRules(); }
  onFilterChange(): void { this.currentPage = 1; this.loadRules(); }

  clearFilters(): void {
    this.searchText           = '';
    this.inspTypeFilter       = '';
    this.selectedFilterProduct = null;
    this.startDate            = this.getDateStringDaysAgo(30);
    this.endDate              = this.getTodayString();
    this.currentPage          = 1;
    this.loadRules();
  }

  // ── Pagination ────────────────────────────────────────────────

  get totalPages(): number {
    return Math.ceil(this.totalItems / this.pageSize) || 1;
  }

  get paginationRangeText(): string {
    const start = this.totalItems === 0
      ? 0 : (this.currentPage - 1) * this.pageSize + 1;
    const end = Math.min(this.currentPage * this.pageSize, this.totalItems);
    return `Showing ${start}–${end} of ${this.totalItems}`;
  }

  changePage(page: number): void {
    if (page < 1 || page > this.totalPages) return;
    this.currentPage = page;
    this.loadRules();
  }

  // ── Delete ────────────────────────────────────────────────────

  openDelete(productCode: string, content: any): void {
    console.log('openDelete=', productCode);
    this.rowToDelete = productCode;
    this.modal.open(content, {
      ariaLabelledBy: 'modal-basic-title',
      size: 'sm',
      backdrop: 'static'
    });
  }

  deleteRow(): void {
    const productCode = this.rowToDelete;
    console.log('Delete clicked deleteRow');
    console.log('rowToDelete = deleteRow', this.rowToDelete);
    if (!productCode) return;

    this.deleting = true;

    this.auth.deleteService(`product-rules`, productCode)
      .then((res: any) => {
        this.deleting = false;

        if (this.isApiSuccess(res) || this.isDeleteSuccess(res)) {
          this.notify.notify('success', 'Rule deleted');
          this.rowToDelete = null;
          this.modal.dismissAll();
          this.loadRules();
          this.loadRulesCount();
        }
      })
      .catch(() => {
        this.deleting = false;
        this.notify.notify('error', 'Error deleting rule');
      });
  }

  // ── Export ────────────────────────────────────────────────────

  // exportRules(): void {
  //   const rows = Array.isArray(this.rules) ? this.rules : [];
  //   if (!rows.length) return;
  //   const headers = ['ID','Product Code','Check Point','Inspection Type','Floor','Standard','Ceiling','Unit','Remark'];
  //   const csvRows = rows.map((r: any) => ([
  //     r?.id, r?.productCode, r?.checkPoint, r?.inspectionType,
  //     r?.floorValue ?? '', r?.standardValue ?? '', r?.ceilingValue ?? '',
  //     r?.unit ?? '', r?.remark ?? ''
  //   ]));
  //   const csv = [headers, ...csvRows]
  //     .map((cols: any[]) =>
  //       cols.map((v: any) => `"${String(v || '').replace(/"/g, '""')}"`).join(',')
  //     ).join('\n');
  //   const blob   = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
  //   const url    = URL.createObjectURL(blob);
  //   const anchor = document.createElement('a');
  //   anchor.href  = url;
  //   anchor.download = `product-rules-${new Date().toISOString().slice(0, 10)}.csv`;
  //   anchor.click();
  //   URL.revokeObjectURL(url);
  // }
exportRules(): void {
  const payload = {
    search: this.searchText || ''
  };

  this.auth
    .exportService(
      `product-rules/export`,payload)
    .then((blob: Blob) => {
      const objectUrl = window.URL.createObjectURL(blob);

      const link = document.createElement('a');
      link.href = objectUrl;
      link.download = `product-rules-${this.today()}.xlsx`;

      document.body.appendChild(link);
      link.click();

      document.body.removeChild(link);
      window.URL.revokeObjectURL(objectUrl);
    })
    .catch((err) => {
      console.error(err);
      this.notify.notify('error', 'Export failed. Please try again.');
    });
}
  refreshPage(): void {
    this.loadRules();
    this.loadRulesCount();
  }

  // ── Display helpers ───────────────────────────────────────────

  inspBadgeClass(type: string): string {
    return type === 'numeric' ? 'pr-badge-numeric' : 'pr-badge-visual';
  }

  formatDecimal(v: number | null | undefined): string {
    if (v == null) return '—';
    return Number(v).toFixed(3);
  }

  getProductName(code: string): string {
    return this.products.find(x => x.productCode === code)?.productName || code;
  }

  getCheckPointName(code: string): string {
    return this.checkPoints.find(x => x.code === code)?.name || code;
  }

  /** Rebuild which checkpoint codes appear in dropdowns (updated only on selection changes). */
  private refreshVisibleCheckPoints(): void {
    const selected = new Set<string>();
    this.checkPointsFormArray.controls.forEach(row => {
      const code = row.get('checkPoint')?.value;
      if (code) selected.add(code);
    });
    this.visibleCheckPointCodes = new Set(
      this.checkPoints.filter(cp => !selected.has(cp.code)).map(cp => cp.code)
    );
  }

  isCheckPointOptionVisible(code: string): boolean {
    return this.visibleCheckPointCodes.has(code);
  }

  /** Label helper when ng-select value is not in the filtered items list. */
  resolveCheckPoint(item: CheckPointDto | string | null): { code: string; name: string } {
    if (!item) return { code: '', name: '' };
    if (typeof item === 'object' && item.code) {
      return { code: item.code, name: item.name };
    }
    const code = String(item);
    const cp = this.checkPoints.find(x => x.code === code);
    return { code, name: cp?.name || code };
  }

  // ── Response helpers ──────────────────────────────────────────

  private isApiSuccess(res: any): boolean {
    if (res == null) return false;
    const code = res?.code;
    if (code !== undefined && code !== null)
      return code === '0000' || code === 0 || code === '200' || code === 200;
    if (res?.success === true) return true;
    if (res?.error || res?.errors) return false;
    return !!(res?.id);
  }

  private isDeleteSuccess(res: any): boolean {
    if (res == null || res === '') return true;
    if (typeof res === 'object' && !Object.keys(res).length) return true;
    return false;
  }

  private getErrorMessage(res: any, fallback: string): string {
    return res?.message || res?.error || res?.details || fallback;
  }

  public getTodayString(): string {
    return new Date().toISOString().split('T')[0];
  }

  private getDateStringDaysAgo(days: number): string {
    const d = new Date();
    d.setDate(d.getDate() - days);
    return d.toISOString().split('T')[0];
  }

  productSearchFn(term: string, item: ProductDto): boolean {
  term = term?.toLowerCase()?.trim() || '';

  return (
    item.productCode?.toLowerCase().includes(term) ||
    item.productName?.toLowerCase().includes(term)
  );
}
}
