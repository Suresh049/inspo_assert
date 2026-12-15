import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormControl, FormGroup, Validators } from '@angular/forms';
import { Router, ActivatedRoute } from '@angular/router';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { NotifierService } from 'angular-notifier';
import { LangService } from 'src/app/lang.service';
import { AuthService } from 'src/app/services/auth.service';

export interface CheckPoint {
  id?: number;
  code: string;
  name: string;
  unit?: string;
  remarks?: string;
  inspectionType?: string;
  status?: string;
}

@Component({
  selector: 'app-check-point',
  templateUrl: './check-point.component.html',
  styleUrls: ['./check-point.component.scss']
})
export class CheckPointComponent implements OnInit {

  // ── Auth / role ──────────────────────────────────────────────
  userData: any = JSON.parse(localStorage.getItem('astarax_user') || '{}');
  rolename: string = this.userData?.roleName || '';
  langRoute = 'en';

  // ── Form ─────────────────────────────────────────────────────
  public checkPointForm!: FormGroup;
  editMode = false;
  selectedData: any = {};

  // ── Data ─────────────────────────────────────────────────────
  checkPoints: CheckPoint[] = [];
  count: any = null;

  // ── Filters ───────────────────────────────────────────────────
  searchText = '';
  statusFilter = '';
  startDate  = this.getDateStringDaysAgo(30);
  endDate    = this.getTodayString();

  // ── Pagination ────────────────────────────────────────────────
  currentPage = 1;
  pageSize    = 10;
  totalItems  = 0;

  // ── Delete ────────────────────────────────────────────────────
  rowToDelete: any = null;
  deleting = false;

   readonly unitOptions = [
    'mm', 'cm', 'm', 'kg', 'g', 'mg',
    'PH', 'DPI', 'ppm', '°C', '°F',
    'bar', 'PSI', 'lux', '%', 'NTU','Micron','GSM','Dyne', 'Other'
  ];
  // ── Constants ─────────────────────────────────────────────────
  readonly codeMaxLength        = 50;
  readonly nameMaxLength        = 200;
readonly remarksMaxLength = 500;
readonly unitMaxLength = 50;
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
    this.loadCheckPoints();
    this.loadCheckPointCount();
  }

  // ── Form ──────────────────────────────────────────────────────

  private buildForm(): void {
   this.checkPointForm = this.fb.group({
  code: ['', [
    Validators.required,
    Validators.maxLength(this.codeMaxLength),
    Validators.pattern(/^[a-zA-Z0-9_-]+$/)
  ]],

  name: ['', [
    Validators.required,
    Validators.maxLength(this.nameMaxLength)
  ]],

  unit: ['', [
    Validators.maxLength(50)
  ]],

  inspectionType: ['', [
    Validators.required
  ]],

  remarks: ['', [
    Validators.maxLength(this.remarksMaxLength)
  ]],

  status: ['', [
    Validators.required
  ]]
});
  }

  formValidAndTouched(controlName: string): boolean {
    return this.formValidAndTouchedUtil(this.checkPointForm, controlName);
  }
 formValidAndTouchedUtil(form: FormGroup, controlName: string): boolean {
  if (!form) return false;
  const control = form.get(controlName);
  if (!control) return false;
  return control.invalid && (control.touched || control.dirty);
}
  getFieldError(controlName: string, label: string): string {
    const c = this.checkPointForm?.get(controlName);
    if (!c || !(c.touched || c.dirty) || !c.errors) return '';
    if (c.errors['required'])  return `${label} is required.`;
    if (c.errors['maxlength']) return `${label} cannot exceed ${c.errors['maxlength'].requiredLength} characters.`;
    return '';
  }

  // ── Modal open / close ────────────────────────────────────────

  openNew(): void {
    this.editMode     = false;
    this.selectedData = {};
    this.checkPointForm.reset();
    Object.keys(this.checkPointForm.controls).forEach(k =>
      this.checkPointForm.get(k)?.enable()
    );
    this.showModal();
  }

  openEdit(item: CheckPoint): void {
    this.editMode     = true;
    this.selectedData = item;
    this.checkPointForm.reset();
    Object.keys(this.checkPointForm.controls).forEach(k =>
      this.checkPointForm.get(k)?.enable()
    );
    this.checkPointForm.patchValue({
      code:        item.code,
      name:        item.name,
      unit:        item.unit ?? '',
      inspectionType: item.inspectionType ?? '',
      remarks:     item.remarks ?? '',
      status: item.status ?? ''
    });
     this.checkPointForm.get('code')?.disable();
     this.checkPointForm.get('name')?.disable();
    this.showModal();
  }

  closeModal(): void {
    this.editMode     = false;
    this.selectedData = {};
    this.checkPointForm.reset();
    this.hideModal();
  }

  private showModal(): void {
    const mdW  = document.getElementById('checkPointModal');
    const body = document.getElementsByTagName('body')[0];
    body.classList.add('modal-open');
    mdW?.classList.remove('hide');
    mdW?.classList.add('show');
  }

  private hideModal(): void {
    const mdW  = document.getElementById('checkPointModal');
    const body = document.getElementsByTagName('body')[0];
    body.classList.remove('modal-open');
    mdW?.classList.remove('show');
    mdW?.classList.add('hide');
  }

  // ── Save ─────────────────────────────────────────────────────

  saveForm(): void {
    if (!this.checkPointForm.valid) {
      Object.keys(this.checkPointForm.controls).forEach(field => {
        const control = this.checkPointForm.get(field);
        if (control instanceof FormControl) control.markAsTouched({ onlySelf: true });
      });
      return;
    }

    const payload = { ...this.checkPointForm.getRawValue() };

    if (!this.editMode) {
      this.auth.createService('check-points', payload).then((res: any) => {
        if (this.isApiSuccess(res)) {
          this.notify.notify('success', res?.message || 'Check point created');
          this.closeModal();
          this.loadCheckPoints();
          this.loadCheckPointCount();
        } else {
          this.notify.notify('error', this.getErrorMessage(res, 'Create failed'));
         // this.closeModal();
        }
      }).catch(() => this.notify.notify('error', 'Error creating check point'));

    } else {
      const data = { ...payload, id: this.selectedData.id };
      this.auth.updateService('check-points', data).then((res: any) => {
        if (this.isApiSuccess(res)) {
          this.notify.notify('success', 'Check point updated');
          this.closeModal();
          this.loadCheckPoints();
          this.loadCheckPointCount();
        } else {
          this.notify.notify('error', this.getErrorMessage(res, 'Update failed'));
        //  this.closeModal();
        }
      }).catch(() => this.notify.notify('error', 'Error updating check point'));
    }
  }

  // ── Load ─────────────────────────────────────────────────────

  loadCheckPoints(): void {
    const payload = {
      page:      this.currentPage - 1,
      size:      this.pageSize,
      search:    this.searchText || '',
      startDate: this.startDate  || '',
      endDate:   this.endDate    || '',
      status:    this.statusFilter || ''
    };
    this.auth.createService('check-points/page', payload).then((data: any) => {
      if (data) {
        this.checkPoints = data.content       || [];
        this.totalItems  = data.totalElements || 0;
      } else {
        this.checkPoints = [];
        this.totalItems  = 0;
      }
    }).catch(() => {
      this.checkPoints = [];
      this.totalItems  = 0;
    });
  }

  loadCheckPointCount(): void {
    this.auth.queryService('check-points/count', {}).then((data: any) => {
      this.count = data;
    }).catch(() => { this.count = null; });
  }

  // ── Filters ───────────────────────────────────────────────────

  onSearch(): void {
    this.currentPage = 1;
    this.loadCheckPoints();
  }

  onDateChange(): void {
    this.currentPage = 1;
    this.loadCheckPoints();
  }

  onStatusCardClick(status: string): void {
    this.statusFilter = status;
    this.currentPage = 1;
    this.loadCheckPoints();
  }

  clearFilters(): void {
    this.searchText  = '';
    this.statusFilter = '';
    this.startDate   = this.getDateStringDaysAgo(30);
    this.endDate     = this.getTodayString();
    this.currentPage = 1;
    this.loadCheckPoints();
  }

  get hasActiveFilters(): boolean {
    return !!(this.searchText || this.startDate || this.endDate || this.statusFilter);
  }

  // ── Pagination ────────────────────────────────────────────────

  get totalPages(): number {
    return Math.ceil(this.totalItems / this.pageSize) || 1;
  }

  get paginationRangeText(): string {
    const start = this.totalItems === 0
      ? 0
      : (this.currentPage - 1) * this.pageSize + 1;
    const end = Math.min(this.currentPage * this.pageSize, this.totalItems);
    return `Showing ${start}–${end} of ${this.totalItems}`;
  }

  changePage(page: number): void {
    if (page < 1 || page > this.totalPages) return;
    this.currentPage = page;
    this.loadCheckPoints();
  }

  // ── Delete ────────────────────────────────────────────────────

  openDelete(item: CheckPoint, content: any): void {
    if (!item || item.id == null) return;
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
    if (id == null) return;
    this.deleting = true;
    this.auth.deleteService('check-points', id).then((res: any) => {
      this.deleting = false;
      if (this.isApiSuccess(res) || this.isDeleteSuccess(res)) {
        this.notify.notify('success', 'Check point deleted');
        this.rowToDelete = null;
        this.modal.dismissAll();
        if (this.checkPoints.length === 1 && this.currentPage > 1) this.currentPage--;
        this.loadCheckPoints();
        this.loadCheckPointCount();
      } else {
        this.notify.notify('error', this.getErrorMessage(res, 'Delete failed'));
        this.rowToDelete = null;
        this.modal.dismissAll();
      }
    }).catch(() => {
      this.deleting    = false;
      this.rowToDelete = null;
      this.notify.notify('error', 'Error deleting check point');
      this.modal.dismissAll();
    });
  }

  // ── Export ────────────────────────────────────────────────────

  exportCheckPoints(): void {
    const rows = Array.isArray(this.checkPoints) ? this.checkPoints : [];
    if (!rows.length) return;
    const headers = [
  'ID',
  'Code',
  'Name',
  'Unit',
  'Inspection Type',
  'Remarks',
  'Status'
];
   const csvRows = rows.map((r: any) => ([
  r?.id ?? '',
  r?.code ?? '',
  r?.name ?? '',
  r?.unit ?? '',
  r?.inspectionType ?? '',
  r?.remarks ?? '',
  r?.status ?? ''
]));
    const csv = [headers, ...csvRows]
      .map(cols => cols.map(v => `"${String(v ?? '').replace(/"/g, '""')}"`).join(','))
      .join('\n');
    const blob   = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url    = URL.createObjectURL(blob);
    const anchor = document.createElement('a');
    anchor.href  = url;
    anchor.download = `check-points-${new Date().toISOString().slice(0, 10)}.csv`;
    anchor.click();
    URL.revokeObjectURL(url);
  }

  refreshPage(): void {
    this.loadCheckPoints();
    this.loadCheckPointCount();
  }

  // ── Helpers ───────────────────────────────────────────────────

  private isApiSuccess(res: any): boolean {
    if (res == null) return false;
    const code = res?.code;
    if (code !== undefined && code !== null) {
      return code === '0000' || code === 0 || code === '200' || code === 200;
    }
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
}
