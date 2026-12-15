import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormControl, FormGroup, Validators } from '@angular/forms';
import { Router, ActivatedRoute } from '@angular/router';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { NotifierService } from 'angular-notifier';
import { LangService } from 'src/app/lang.service';
import { AuthService } from 'src/app/services/auth.service';

export type ProductStatus = 'ACTIVE' | 'INACTIVE';

export interface ProductMaster {
  id?: number;
  productCode: string;
  productName: string;
  description?: string;
  category?: string;
  uom?: string;
}

@Component({
  selector: 'app-product',
  templateUrl: './product.component.html',
  styleUrls: ['./product.component.scss']
})
export class ProductComponent implements OnInit {

  // ── Auth / role ──────────────────────────────────────────────
  userData: any = JSON.parse(localStorage.getItem('astarax_user') || '{}');
  rolename: string = this.userData?.roleName || '';
  langRoute = 'en';

  // ── Form ─────────────────────────────────────────────────────
  public productForm!: FormGroup;
  editMode = false;
  selectedData: any = {};

  // ── Data ─────────────────────────────────────────────────────
  products: ProductMaster[] = [];
  count: any = null;

  // ── Filters ───────────────────────────────────────────────────
  searchText = '';
  statusFilter: ProductStatus | '' = '';
  startDate = this.getDateStringDaysAgo(30);
  endDate = this.getTodayString();

  // ── Pagination ────────────────────────────────────────────────
  currentPage = 1;
  pageSize = 10;
  totalItems = 0;

  // ── Delete ────────────────────────────────────────────────────
  rowToDelete: any = null;
  deleting = false;

  // ── Constants ─────────────────────────────────────────────────
  readonly productCodeMaxLength = 50;
  readonly productNameMaxLength = 200;
  readonly descriptionMaxLength = 1000;
  readonly categoryMaxLength = 100;

  readonly statusOptions: ProductStatus[] = ['ACTIVE', 'INACTIVE'];

  readonly uomOptions = [
    'PCS', 'KG', 'LTR', 'MTR', 'BOX',
    'SET', 'NOS', 'ROLL', 'PAIR', 'TON'
  ];

  readonly categoryOptions = [
    'Raw Material', 'Finished Goods', 'Semi-Finished',
    'Consumable', 'Spare Parts', 'Packaging', 'Others'
  ];
exportData: any = [];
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
      if (l) { this.langRoute = l; }
      this.lang.changeLang(l);
      this.langRoute = this.lang.getLanguage();
    });

    this.buildForm();
    this.loadProducts();
    this.loadProductCount();
  }

  // ── Form Build ────────────────────────────────────────────────

  private buildForm(): void {
    this.productForm = this.fb.group({
      productCode: ['', [Validators.required, Validators.maxLength(this.productCodeMaxLength)]],
      productName: ['', [Validators.required, Validators.maxLength(this.productNameMaxLength)]],
      description: ['', [Validators.maxLength(this.descriptionMaxLength)]],
      category: [''],
      uom: [''],
      status: ['ACTIVE']
    });
  }

  formValidAndTouched(controlName: string): boolean {
    return this.formValidAndTouchedUtil(this.productForm, controlName);
  }

  formValidAndTouchedUtil(form: FormGroup, controlName: string): boolean {
    if (!form) return false;
    const control = form.get(controlName);
    if (!control) return false;
    return control.invalid && (control.touched || control.dirty);
  }

  getFieldError(controlName: string, label: string): string {
    const c = this.productForm?.get(controlName);
    if (!c || !(c.touched || c.dirty) || !c.errors) { return ''; }
    if (c.errors['required']) { return `${label} is required.`; }
    if (c.errors['maxlength']) { return `${label} cannot exceed ${c.errors['maxlength'].requiredLength} characters.`; }
    return '';
  }

  // ── Modal open / close ────────────────────────────────────────

  openNew(): void {
    this.editMode = false;                  // ✅ set BEFORE showing modal
    this.selectedData = {};

    this.productForm.reset({ status: 'ACTIVE' });

    Object.keys(this.productForm.controls).forEach(k => {
      this.productForm.get(k)?.enable();
    });

    this.showModal();
  }

  // openEdit(item: ProductMaster): void {
  //   this.editMode = true;                   // ✅ set BEFORE showing modal
  //   this.selectedData = { ...item };        // ✅ clone to avoid reference mutation

  //   this.productForm.reset();

  //   Object.keys(this.productForm.controls).forEach(k => {
  //     this.productForm.get(k)?.enable();
  //   });

  //   this.productForm.patchValue({
  //     productCode: item.productCode,
  //     productName: item.productName,
  //     description: item.description ?? '',
  //     category:    item.category    ?? '',
  //     uom:         item.uom         ?? ''
  //   });

  //   this.showModal();
  // }
openEdit(item: ProductMaster): void {
  this.editMode = true;
  this.selectedData = { ...item };

  this.productForm.reset();

  // ✅ Enable all first, then selectively disable
  Object.keys(this.productForm.controls).forEach(k => {
    this.productForm.get(k)?.enable();
  });

  this.productForm.patchValue({
    productCode: item.productCode,
    productName: item.productName,
    description: item.description ?? '',
    category:    item.category    ?? '',
    uom:         item.uom         ?? '',
    status:      (item as any).status ?? 'ACTIVE'
  });

  // ✅ Disable read-only fields in edit mode
  this.productForm.get('productCode')?.disable();
  this.productForm.get('productName')?.disable();

  this.showModal();
}
  closeModal(): void {
    this.hideModal();

    // ✅ Reset state AFTER hiding — never before save completes
    setTimeout(() => {
      this.editMode = false;
      this.selectedData = {};
      this.productForm.reset({ status: 'ACTIVE' });
    }, 300);
  }

  private showModal(): void {
    const mdW  = document.getElementById('productModal');
    const body = document.getElementsByTagName('body')[0];
    body.classList.add('modal-open');
    mdW?.classList.remove('hide');
    mdW?.classList.add('show');
  }

  private hideModal(): void {
    const mdW  = document.getElementById('productModal');
    const body = document.getElementsByTagName('body')[0];
    body.classList.remove('modal-open');
    mdW?.classList.remove('show');
    mdW?.classList.add('hide');
  }

  callSapApi(): void {
    this.auth.queryService('qc/items', {})
      .then((res: any) => {
        if (res?.code === '0000') {
          this.notify.notify('success', res?.message || 'Product sync successful');
          this.loadProducts();
          this.loadProductCount();
        } else {
          this.notify.notify('error', res?.message || 'Product sync failed');
        }
      })
      .catch((err: any) => {
        this.notify.notify('error', err?.error?.message || err?.message || 'Error syncing products');
      });
  }

  // ── Save ─────────────────────────────────────────────────────

  saveForm(): void {

    // Mark all fields touched to show validation errors
    if (!this.productForm.valid) {
      Object.keys(this.productForm.controls).forEach(field => {
        const control = this.productForm.get(field);
        if (control instanceof FormControl) {
          control.markAsTouched({ onlySelf: true });
        }
      });
      return;
    }

    const payload = { ...this.productForm.getRawValue() };

    if (!this.editMode) {
      // ── CREATE ─────────────────────────────────────────────
      this.auth.createService('products', payload)
        .then((res: any) => {
          if (res?.code === '0000') {
            this.notify.notify('success', res?.message || 'Product created successfully');
            this.closeModal();
            this.loadProducts();
            this.loadProductCount();
          } else {
            this.notify.notify('error', res?.message || 'Create failed');
          }
        })
        .catch((err: any) => {
          this.notify.notify('error', err?.error?.message || err?.message || 'Error creating product');
        });

    } else {
      // ── UPDATE ─────────────────────────────────────────────
      const data = {
        ...payload,
        id: this.selectedData.id          // ✅ id comes from cloned selectedData
      };

      this.auth.updateService('products', data)
        .then((res: any) => {
          if (res?.code === '0000') {
            this.notify.notify('success', res?.message || 'Product updated successfully');
            this.closeModal();
            this.loadProducts();
            this.loadProductCount();
          } else {
            this.notify.notify('error', res?.message || 'Update failed');
          }
        })
        .catch((err: any) => {
          this.notify.notify('error', err?.error?.message || err?.message || 'Error updating product');
        });
    }
  }

  // ── Load ─────────────────────────────────────────────────────

  loadProducts(): void {
    const payload = {
      page:      this.currentPage - 1,
      size:      this.pageSize,
      search:    this.searchText || '',
      startDate: this.startDate  || '',
      endDate:   this.endDate    || ''
    };

    this.auth.createService('products/page', payload)
      .then((data: any) => {
        if (data) {
          this.products   = data.content       || [];
          this.totalItems = data.totalElements  || 0;
        } else {
          this.products   = [];
          this.totalItems = 0;
        }
      })
      .catch(() => {
        this.products   = [];
        this.totalItems = 0;
      });
  }

  loadProductCount(): void {
    this.auth.queryService('products/count', {})
      .then((data: any) => { this.count = data; })
      .catch(() => { this.count = null; });
  }

  // ── Filters ───────────────────────────────────────────────────

  // onSearch(): void {
  //   this.currentPage = 1;
  //   this.loadProducts();
  // }
onSearch(): void {

  const search = this.searchText?.trim() || '';

  if (search.length >= 3 || search.length === 0) {
    this.currentPage = 1;
    this.loadProducts();
  }

}
  onDateOrStatusChange(): void {
    this.currentPage = 1;
    this.loadProducts();
  }

  clearFilters(): void {
    this.searchText = '';
    this.startDate  = this.getDateStringDaysAgo(30);
    this.endDate    = this.getTodayString();
    this.currentPage = 1;
    this.loadProducts();
  }

  get hasActiveFilters(): boolean {
    return !!(this.searchText || this.startDate || this.endDate);
  }

  // ── Pagination ────────────────────────────────────────────────

  get totalPages(): number {
    return Math.ceil(this.totalItems / this.pageSize) || 1;
  }

  get paginationRangeText(): string {
    const start = this.totalItems === 0 ? 0 : (this.currentPage - 1) * this.pageSize + 1;
    const end   = Math.min(this.currentPage * this.pageSize, this.totalItems);
    return `Showing ${start}–${end} of ${this.totalItems}`;
  }

  changePage(page: number): void {
    if (page < 1 || page > this.totalPages) { return; }
    this.currentPage = page;
    this.loadProducts();
  }

  // ── Delete ────────────────────────────────────────────────────

  openDelete(item: ProductMaster, content: any): void {
    if (!item || item.id == null) { return; }
    this.deleting    = false;
    this.rowToDelete = item;
    this.modal.open(content, {
      ariaLabelledBy: 'modal-basic-title',
      size: 'sm',
      backdrop: 'static'
    });
  }

  deleteRow(): void {
    const id = this.rowToDelete?.id;
    if (id == null) { return; }

    this.deleting = true;

    this.auth.deleteService('products', id)
      .then((res: any) => {
        this.deleting = false;
        if (this.isApiSuccess(res) || this.isDeleteSuccess(res)) {
          this.notify.notify('success', 'Product deleted');
          this.rowToDelete = null;
          this.modal.dismissAll();
          if (this.products.length === 1 && this.currentPage > 1) { this.currentPage--; }
          this.loadProducts();
          this.loadProductCount();
        } else {
          this.notify.notify('error', this.getErrorMessage(res, 'Delete failed'));
          this.rowToDelete = null;
          this.modal.dismissAll();
        }
      })
      .catch(() => {
        this.deleting    = false;
        this.rowToDelete = null;
        this.notify.notify('error', 'Error deleting product');
        this.modal.dismissAll();
      });
  }

  // ── Export ────────────────────────────────────────────────────

  exportProducts(): void {
  this.auth.queryService('products', {})
    .then((data: any) => {

      const rows = Array.isArray(data) ? data : [];

      if (!rows.length) {
        this.notify.notify('warning', 'No data available for export');
        return;
      }

      const headers = [
        'ID',
        'Product Code',
        'Product Name'
      ];

      const csvRows = rows.map((r: any) => [
        r.id ?? '',
        r.productCode ?? '',
        r.productName ?? ''
      ]);

      const csv = [headers, ...csvRows]
        .map(cols =>
          cols.map(v => `"${String(v ?? '').replace(/"/g, '""')}"`).join(',')
        )
        .join('\n');

      const blob = new Blob(
        [csv],
        { type: 'text/csv;charset=utf-8;' }
      );

      const url = URL.createObjectURL(blob);

      const anchor = document.createElement('a');
      anchor.href = url;
      anchor.download =
        `products-${new Date().toISOString().slice(0, 10)}.csv`;

      anchor.click();

      URL.revokeObjectURL(url);

    })
    .catch((err: any) => {
      this.notify.notify(
        'error',
        err?.error?.message || 'Failed to export customers'
      );
    });
}
  // exportProducts(): void {
  //
  //   const rows = Array.isArray(this.products) ? this.products : [];
  //   if (!rows.length) { return; }

  //   const headers = ['ID', 'Product Code', 'Product Name'];
  //   const csvRows = rows.map((r: any) => ([
  //     r?.id           ?? '',
  //     r?.productCode  ?? '',
  //     r?.productName  ?? '',
  //   ]));

  //   const csv = [headers, ...csvRows]
  //     .map(cols => cols.map(v => `"${String(v ?? '').replace(/"/g, '""')}"`).join(','))
  //     .join('\n');

  //   const blob   = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
  //   const url    = URL.createObjectURL(blob);
  //   const anchor = document.createElement('a');
  //   anchor.href  = url;
  //   anchor.download = `products-${new Date().toISOString().slice(0, 10)}.csv`;
  //   anchor.click();
  //   URL.revokeObjectURL(url);
  // }

  refreshPage(): void {
    this.loadProducts();
    this.loadProductCount();
  }

  // ── Badge / display helpers ───────────────────────────────────

  statusBadgeClass(status: string): string {
    return ({
      ACTIVE:   'product-badge-active',
      INACTIVE: 'product-badge-inactive'
    } as Record<string, string>)[status] ?? '';
  }

  // ── Response helpers ──────────────────────────────────────────

  private isApiSuccess(res: any): boolean {
    if (res == null) { return false; }
    const code = res?.code;
    if (code !== undefined && code !== null) {
      return (code === '0000' || code === 0 || code === '200' || code === 200);
    }
    if (res?.success === true) { return true; }
    if (res?.error || res?.errors) { return false; }
    return !!(res?.id);
  }

  private isDeleteSuccess(res: any): boolean {
    if (res == null || res === '') { return true; }
    if (typeof res === 'object' && !Object.keys(res).length) { return true; }
    return false;
  }

  private getErrorMessage(res: any, fallback: string): string {
    return res?.message || res?.error || res?.details || fallback;
  }

  // ── Date helpers ──────────────────────────────────────────────

  public getTodayString(): string {
    return new Date().toISOString().split('T')[0];
  }

  private getDateStringDaysAgo(days: number): string {
    const d = new Date();
    d.setDate(d.getDate() - days);
    return d.toISOString().split('T')[0];
  }
}
