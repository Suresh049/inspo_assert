import { ActivatedRoute } from '@angular/router';
import { LangService } from './../../lang.service';
import { Component, OnInit } from '@angular/core';
import {
  FormBuilder,
  FormControl,
  FormGroup,
  Validators,
} from '@angular/forms';
import { formValidAndTouched as formValidAndTouchedUtil } from '../../utils/form.utils';
import { AuthService } from '../../../app/services/auth.service';
import { LocationStrategy, DatePipe } from '@angular/common';
import { Router } from '@angular/router';
import { AtsConstants } from 'src/app/services/AtsConstants';
import { AtsService } from 'src/app/services/AtsService';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { NotifierService } from 'angular-notifier';

@Component({
  selector: 'app-asset-audit',
  templateUrl: './asset-audit.component.html',
  styleUrls: ['./asset-audit.component.scss'],
})
export class AssetAuditComponent extends AtsService implements OnInit {
  assetAuditForm!: FormGroup;
  searchEnquiry: any;
  public masterData: any = [];
  p: any;
  langRoute: string = 'en';

  // ── Server-side pagination state ────────────────────────────────────────────
  paginatedRows: any[] = [];   // current page rows from server
  searchText = '';
  currentPage = 1;
  pageSize = 10;
  totalItems = 0;

  private _searchDebounce: any;

  deleting = false;
  rowToDelete: any = null;
  // ───────────────────────────────────────────────────────────────────────────

  constructor(
    private formBuilder: FormBuilder,
    private router: Router,
    private lang: LangService,
    private route: ActivatedRoute,
    private auth: AuthService,
    public datePipe: DatePipe,
    private modal: NgbModal,
    private notifier: NotifierService
  ) {
    super();
    this.route.params.subscribe((params: any) => {
      let l = params['language'];
      lang.changeLang(l);
    });
  }

  roleId = null;
  public username!: string;

  ngOnInit(): void {
    this.langRoute = this.lang.getLanguage() || 'en';
    this.fromValidation();
    this.loadPage(this.currentPage, this.pageSize, '');
    this.queryMasterData();

    if (this.auth.get_loginstatus()) {
      let d = localStorage.getItem('user');
      if (d !== null) {
        var user = JSON.parse(d);
        this.username = user['email'];
        this.roleId = user['roleId'];
      }
    }
  }

  public fromValidation(): void {
    this.assetAuditForm = this.formBuilder.group({
      auditId: [null],
      auditName: ['', Validators.required],
      auditBy: ['', Validators.required],
      startDate: ['', Validators.required],
      endDate: ['', Validators.required],
      extendDate: [null],
      site: [null, Validators.required],
      department: [null, Validators.required],
      building: [null, Validators.required],
      category: [null, Validators.required],
    });
  }

  formValidAndTouched(control: string): boolean {
    return formValidAndTouchedUtil(this.assetAuditForm, control);
  }

  // ── Server-side pagination core ─────────────────────────────────────────────

  /**
   * Calls POST /audit/page with 0-based page index (Spring convention).
   * Updates paginatedRows and totalItems from the Page<Audit> response.
   */
  public loadPage(page: number, size: number, search: string): void {
    this.auth.openSpinner();
    const payload = { page: page - 1, size, search: search ?? '' };
    this.auth
      .createService('audit/page', payload)
      .then((data: any) => {
        this.auth.closeSpinner();
        this.paginatedRows = data.content;        // current page rows
        this.totalItems   = data.totalElements;   // total count
      })
      .catch((err: any) => {
        this.auth.closeSpinner();
        console.log(err);
      });
  }

  /** Called when the user types in the search box (debounced 300 ms) */
  onSearch(): void {
    this.currentPage = 1;
    clearTimeout(this._searchDebounce);
    this._searchDebounce = setTimeout(() => {
      this.loadPage(1, this.pageSize, this.searchText);
    }, 300);
  }

  /** Called when the user clicks Previous / Next */
  onPageChange(newPage: number): void {
    this.currentPage = newPage;
    this.loadPage(newPage, this.pageSize, this.searchText);
  }

  get totalPages(): number {
    return Math.ceil(this.totalItems / this.pageSize) || 1;
  }

  get paginationRangeText(): string {
    const start = this.totalItems === 0 ? 0 : (this.currentPage - 1) * this.pageSize + 1;
    const end   = Math.min(this.currentPage * this.pageSize, this.totalItems);
    return `Showing ${start}–${end} of ${this.totalItems}`;
  }

  // ── Refresh ─────────────────────────────────────────────────────────────────

  onRefresh(): void {
    this.loadPage(this.currentPage, this.pageSize, this.searchText);
  }

  exportAssetAudits(): void {
    const rows = Array.isArray(this.paginatedRows) ? this.paginatedRows : [];
    if (!rows.length) return;

    const headers = ['Audit Name', 'Audit By', 'Start Date', 'End Date', 'Status'];
    const csvRows = rows.map((row: any) => ([
      row?.auditName ?? '',
      row?.auditByName ?? '',
      row?.startDate ? new Date(row.startDate).toISOString().slice(0, 10) : '',
      row?.endDate ? new Date(row.endDate).toISOString().slice(0, 10) : '',
      row?.auditStatus ?? ''
    ]));

    const csv = [headers, ...csvRows]
      .map(cols => cols.map(v => `"${String(v ?? '').replace(/"/g, '""')}"`).join(','))
      .join('\n');

    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const anchor = document.createElement('a');
    anchor.href = url;
    anchor.download = `asset-audits-${new Date().toISOString().slice(0, 10)}.csv`;
    anchor.click();
    URL.revokeObjectURL(url);
  }

  // ── Query by ID ─────────────────────────────────────────────────────────────

  assetAuditDataById: any;

  public queryById(id: any): void {
    this.auth
      .queryService('assetAudit/' + id)
      .then((data: any) => {
        this.assetAuditDataById = data;
        this.assetAuditForm.patchValue({
          ...data,
          site:       data.siteName,
          department: data.departmentName,
          category:   data.categoryName,
          building:   data.buildingName,
        });
      })
      .catch((err) => {
        console.log(err);
      });
  }

  // ── Create ──────────────────────────────────────────────────────────────────

  submitAssetAudit(): void {
    this.assetAuditForm.markAllAsTouched();
    if (!this.assetAuditForm.valid) return;

    const value = this.assetAuditForm.value;
    this.auth
      .createService('assetAudit', value)
      .then(() => {
        this.closeModal();
        this.loadPage(this.currentPage, this.pageSize, this.searchText);
        this.auth.closeSpinner();
      })
      .catch((err) => {
        this.auth.closeSpinner();
        console.log(err);
      });
  }

  // ── Update ──────────────────────────────────────────────────────────────────

  assetAuditIdValue: any;

  openUpdate(id: any): void {
    this.assetAuditIdValue = id;
    this.openUpdateForm();
    this.queryById(id);
  }

  updateAssetAudit(): void {
    this.assetAuditForm.value.auditId = this.assetAuditIdValue;
    if (!this.assetAuditForm.valid) return;

    const value = this.assetAuditForm.value;
    this.auth
      .updateService('assetAudit', value)
      .then(() => {
        this.closeModalUpdateForm();
        this.loadPage(this.currentPage, this.pageSize, this.searchText);
        this.auth.closeSpinner();
      })
      .catch((err) => {
        this.auth.closeSpinner();
        console.log(err);
      });
  }

  // ── Modal helpers ───────────────────────────────────────────────────────────

  openReqApt(): void {
    const mdW = document.getElementById('appointmentModel');
    mdW?.classList.remove('hide');
    mdW?.classList.add('show');
  }

  closeModal(): void {
    const mdW = document.getElementById('appointmentModel');
    mdW?.classList.remove('show');
    mdW?.classList.add('hide');
    this.assetAuditForm.reset();
  }

  openUpdateForm(): void {
    const mdW = document.getElementById('updateForm');
    mdW?.classList.remove('hide');
    mdW?.classList.add('show');
  }

  closeModalUpdateForm(): void {
    const mdW = document.getElementById('updateForm');
    mdW?.classList.remove('show');
    mdW?.classList.add('hide');
    this.assetAuditForm.reset();
  }

  cancel(): void {
    this.closeModal();
  }

  cancelUpdateForm(): void {
    this.closeModalUpdateForm();
  }

  isAuditCancelled(row: any): boolean {
    const s = (row?.auditStatus ?? '').toString().toLowerCase();
    return s === 'cancelled' || s === 'canceled';
  }

  openDelete(row: any, content: any): void {
    if (!row?.auditId || this.isAuditCancelled(row)) return;
    this.rowToDelete = row;
    this.modal.open(content, { ariaLabelledBy: 'modal-basic-title', size: 'sm', backdrop: 'static' });
  }

  /** Uses cancelAudit API (same as create-audit “Cancel audit”). */
  deleteRow(): void {
    if (!this.rowToDelete?.auditId) return;
    this.deleting = true;
    this.auth
      .createService('cancelAudit', {
        auditId: this.rowToDelete.auditId,
        auditStatus: 'Cancelled',
      })
      .then((response: any) => {
        this.deleting = false;
        if (response?.code === '0000') {
          this.notifier.notify('success', response?.message || 'Audit cancelled.');
          this.rowToDelete = null;
          this.modal.dismissAll();
          this.loadPage(this.currentPage, this.pageSize, this.searchText);
        } else {
          this.notifier.notify('error', response?.message || 'Could not cancel this audit.');
        }
      })
      .catch(() => {
        this.deleting = false;
        this.notifier.notify('error', 'Failed to cancel audit.');
      });
  }

  // ── Master data queries ─────────────────────────────────────────────────────

  siteData: any;
  public querySiteData(): void {
    this.auth.queryService('branchs', {}).then((data: any) => {
      this.siteData = data;
    }).catch((err) => console.log(err));
  }

  departments: any;
  public queryDepartments(): void {
    this.auth.queryService('departments', {}).then((data: any) => {
      this.departments = data;
    }).catch((err) => console.log(err));
  }

  buildingsData: any;
  public queryBuildingBySite(): void {
    const value = this.assetAuditForm.value.site;
    this.auth.queryService('branch-building/' + value).then((data: any) => {
      this.buildingsData = data;
    }).catch((err) => console.log(err));
  }

  catergoryData: any = [];
  public queryMasterData(): void {
    this.auth.queryService('listValues', {}).then((data: any) => {
      this.masterData = data;
    }).catch((err) => console.log(err));
  }

  // ── Badge colour helper ─────────────────────────────────────────────────────

  // getAuditStatusColor(status: string): string {
  //   const map: Record<string, string> = {
  //     Active:     '#28a745',
  //     Completed:  '#007bff',
  //     Pending:    '#ffc107',
  //     Cancelled:  '#dc3545',
  //   };
  //   return map[status] ?? '#6c757d';
  // }
}
