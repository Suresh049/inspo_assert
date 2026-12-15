import { Component, OnInit } from '@angular/core';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { NotifierService } from 'angular-notifier';
import { AuthService } from 'src/app/services/auth.service';

export interface StockTransferLogDto {
  id: number;
  docEntry?: number;
  transferContext?: string;
  apiUrl?: string;
  requestPayload?: string;
  responsePayload?: string;
  httpStatusCode?: number;
  status?: 'SUCCESS' | 'FAILED' | string;
  errorMessage?: string;
  createdOn?: string;
}

@Component({
  selector: 'app-transfer-stock-log',
  templateUrl: './transfer-stock-log.component.html',
  styleUrls: ['./transfer-stock-log.component.scss']
})
export class TransferStockLogComponent implements OnInit {

  logs: StockTransferLogDto[] = [];
  selectedLog: StockTransferLogDto | null = null;
  loading = false;

  // ── Filters ──────────────────────────────────────────────────────────────
  docEntry = '';
  status: '' | 'SUCCESS' | 'FAILED' = '';
  searchText = '';
  startDate = '';
  endDate = '';

  readonly statusOptions: ('SUCCESS' | 'FAILED')[] = ['SUCCESS', 'FAILED'];

  // ── Pagination (server-side) ────────────────────────────────────────────
  p = 1;
  itemsPerPage = 10;
  totalItems = 0;
  totalPages = 0;

  private searchDebounceTimer: ReturnType<typeof setTimeout> | null = null;

  constructor(
    private auth: AuthService,
    private notify: NotifierService,
    private modal: NgbModal
  ) {}

  ngOnInit(): void {
    this.loadLogs();
  }

  // ── Load ─────────────────────────────────────────────────────────────────

  loadLogs(): void {
    this.loading = true;
    const payload = {
      page: this.p - 1,
      size: this.itemsPerPage,
      docEntry: this.docEntry || '',
      status: this.status || '',
      search: this.searchText || '',
      startDate: this.startDate || '',
      endDate: this.endDate || ''
    };

    this.auth.createService('stock-transfer-log/page', payload)
      .then((d: any) => {
        this.logs = d?.content || [];
        this.totalItems = d?.totalElements || 0;
        this.totalPages = d?.totalPages || 0;
      })
      .catch(() => {
        this.logs = [];
        this.totalItems = 0;
        this.totalPages = 0;
        this.notify.notify('error', 'Failed to load stock transfer logs.');
      })
      .finally(() => this.loading = false);
  }

  onFilterChange(): void {
    this.p = 1;
    this.loadLogs();
  }

  onSearchChange(): void {
    if (this.searchDebounceTimer) clearTimeout(this.searchDebounceTimer);
    this.searchDebounceTimer = setTimeout(() => this.onFilterChange(), 400);
  }

  clearFilters(): void {
    this.docEntry = '';
    this.status = '';
    this.searchText = '';
    this.startDate = '';
    this.endDate = '';
    this.p = 1;
    this.loadLogs();
  }

  // ── Pagination ─────────────────────────────────────────────────────────

  changePage(newPage: number): void {
    if (newPage < 1 || newPage > this.totalPages || newPage === this.p) return;
    this.p = newPage;
    this.loadLogs();
  }

  get paginationRangeText(): string {
    if (this.totalItems === 0) return 'No results';
    const start = (this.p - 1) * this.itemsPerPage + 1;
    const end = Math.min(this.p * this.itemsPerPage, this.totalItems);
    return `Showing ${start}–${end} of ${this.totalItems}`;
  }

  // ── Detail modal ─────────────────────────────────────────────────────────

  viewLogDetails(log: StockTransferLogDto, template: any): void {
    this.selectedLog = log;
    this.modal.open(template, { size: 'lg', scrollable: true });
  }

  // ── Display helpers ──────────────────────────────────────────────────────

  statusClass(status: string | undefined): string {
    if (status === 'SUCCESS') return 'tsl-badge-success';
    if (status === 'FAILED') return 'tsl-badge-failed';
    return 'tsl-badge-secondary';
  }

  /** Pretty-prints a JSON string, falling back to the raw text when it isn't valid JSON. */
  formatJsonForDisplay(value: any): string {
    if (value == null || value === '') return '—';
    if (typeof value === 'string') {
      try {
        return JSON.stringify(JSON.parse(value), null, 2);
      } catch {
        return value;
      }
    }
    try {
      return JSON.stringify(value, null, 2);
    } catch {
      return String(value);
    }
  }

  copyToClipboard(text: string): void {
    if (!text || text === '—') return;
    navigator.clipboard.writeText(text).then(() => {
      this.notify.notify('success', 'Copied to clipboard');
    }).catch(() => {
      this.notify.notify('error', 'Failed to copy');
    });
  }
}
