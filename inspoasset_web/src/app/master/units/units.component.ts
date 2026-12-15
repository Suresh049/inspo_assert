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


export interface UnitDto    { absEntry:    number;
  code:     string; }

export interface UnitList {
  id?:            number;
  absEntry:    number;
  code:     string;
}
@Component({
  selector: 'app-units',
  templateUrl: './units.component.html',
  styleUrls: ['./units.component.scss']
})
export class UnitsComponent implements OnInit {

  // ── Auth / role ──────────────────────────────────────────────
    userData: any = JSON.parse(localStorage.getItem('astarax_user') || '{}');
    rolename: string = this.userData?.roleName || '';
    langRoute = 'en';

    // ── Form ─────────────────────────────────────────────────────
    public productForm!: FormGroup;
    editMode = false;
    selectedData: any = {};

    // ── Data ─────────────────────────────────────────────────────
    units: UnitList[] = [];
    count: any = null;

    // ── Filters ───────────────────────────────────────────────────
    searchText = '';
    startDate = this.getDateStringDaysAgo(30);
    endDate = this.getTodayString();

    // ── Pagination ────────────────────────────────────────────────
    currentPage = 1;
    pageSize = 10;
    totalItems = 0;

    // ── Delete ────────────────────────────────────────────────────
    rowToDelete: any = null;
    deleting = false;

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

      this.loadUnits();
      this.loadUnitCount();
    }




    callSapApi(): void {
      this.auth.queryService('unit-master/sap/sync', {})
        .then((res: any) => {
          if (res?.code === '0000') {
            this.notify.notify('success', res?.message || 'Unit sync successful');
            this.loadUnits();
            this.loadUnitCount();
          } else {
            this.notify.notify('error', res?.message || 'Unit sync failed');
          }
        })
        .catch((err: any) => {
          this.notify.notify('error', err?.error?.message || err?.message || 'Error syncing units');
        });
    }



    // ── Load ─────────────────────────────────────────────────────

    loadUnits(): void {
      const payload = {
        page:      this.currentPage - 1,
        size:      this.pageSize,
        search:    this.searchText || '',
        startDate: this.startDate  || '',
        endDate:   this.endDate    || ''
      };

      this.auth.createService('unit-master/page', payload)
        .then((data: any) => {
          if (data) {
            this.units   = data.content       || [];
            this.totalItems = data.totalElements  || 0;
          } else {
            this.units   = [];
            this.totalItems = 0;
          }
        })
        .catch(() => {
          this.units   = [];
          this.totalItems = 0;
        });
    }

    loadUnitCount(): void {
      this.auth.queryService('unit-master/count', {})
        .then((data: any) => { this.count = data; })
        .catch(() => { this.count = null; });
    }


  onSearch(): void {

    const search = this.searchText?.trim() || '';

    if (search.length >= 3 || search.length === 0) {
      this.currentPage = 1;
      this.loadUnits();
    }

  }
    onDateOrStatusChange(): void {
      this.currentPage = 1;
      this.loadUnits();
    }

    clearFilters(): void {
      this.searchText = '';
      this.startDate  = this.getDateStringDaysAgo(30);
      this.endDate    = this.getTodayString();
      this.currentPage = 1;
      this.loadUnits();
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
      this.loadUnits();
    }



    // ── Export ────────────────────────────────────────────────────

    exportUnits(): void {
    this.auth.queryService('unit-master/dropdown', {})
      .then((data: any) => {

        const rows = Array.isArray(data) ? data : [];

        if (!rows.length) {
          this.notify.notify('warning', 'No data available for export');
          return;
        }

        const headers = [
          'ID',
          'Entry Code',
          'UOM Code'
        ];

        const csvRows = rows.map((r: any) => [
          r.id ?? '',
          r.absEntry ?? '',
          r.code ?? ''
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
          `units-${new Date().toISOString().slice(0, 10)}.csv`;

        anchor.click();

        URL.revokeObjectURL(url);

      })
      .catch((err: any) => {
        this.notify.notify(
          'error',
          err?.error?.message || 'Failed to export units'
        );
      });
  }


    refreshPage(): void {
      this.loadUnits();
      this.loadUnitCount();
    }

    // ── Badge / display helpers ───────────────────────────────────

    statusBadgeClass(status: string): string {
      return ({
        ACTIVE:   'product-badge-active',
        INACTIVE: 'product-badge-inactive'
      } as Record<string, string>)[status] ?? '';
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
