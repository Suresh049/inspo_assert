import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { NotifierService } from 'angular-notifier';
import { LangService } from '../../lang.service';
import { ROBOT_MOCK_LIST } from '../../data/robot.mock';
import { RobotListItem } from '../../models/robot.model';

@Component({
  selector: 'app-robot-list',
  templateUrl: './robot-list.component.html',
  styleUrls: ['./robot-list.component.scss']
})
export class RobotListComponent implements OnInit {
  rowData: RobotListItem[] = [];
  filteredData: RobotListItem[] = [];
  searchText = '';
  filterStatus = '';
  langRoute = 'en';
  currentPage = 1;
  pageSize = 10;
  totalItems = 0;

  rowToDelete: RobotListItem | null = null;
  deleting = false;

  readonly statusOptions = [
    { value: '', label: 'All statuses' },
    { value: 'Active', label: 'Active' },
    { value: 'Idle', label: 'Idle' },
    { value: 'Maintenance', label: 'Maintenance' },
    { value: 'Offline', label: 'Offline' }
  ];

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private lang: LangService,
    private modal: NgbModal,
    private notify: NotifierService
  ) {
    this.route.params.subscribe((params: any) => {
      const l = params['language'];
      if (l) {
        this.langRoute = l;
        this.lang.changeLang(l);
      }
    });
  }

  ngOnInit(): void {
    this.rowData = [...ROBOT_MOCK_LIST];
    this.applyFilters();
  }

  applyFilters(resetPage = true): void {
    let result = [...this.rowData];
    if (this.searchText && this.searchText.trim()) {
      const q = this.searchText.trim().toLowerCase();
      result = result.filter((r) =>
        (r.assetName && r.assetName.toLowerCase().includes(q)) ||
        (r.serialNumber && r.serialNumber.toLowerCase().includes(q)) ||
        (r.assetId && r.assetId.toLowerCase().includes(q))
      );
    }
    if (this.filterStatus) {
      result = result.filter((r) => (r.status || r.assetState || '') === this.filterStatus);
    }
    this.filteredData = result;
    this.totalItems = result.length;
    if (resetPage) {
      this.currentPage = 1;
    } else if (this.currentPage > this.totalPages) {
      this.currentPage = Math.max(1, this.totalPages);
    }
  }

  onSearch(): void {
    this.applyFilters(true);
  }

  refreshPage(): void {
    this.searchText = '';
    this.filterStatus = '';
    this.applyFilters(true);
  }

  openDelete(row: RobotListItem, content: any): void {
    if (!row?.assetId) return;
    this.deleting = false;
    this.rowToDelete = row;
    this.modal.open(content, { ariaLabelledBy: 'modal-basic-title', size: 'sm', backdrop: 'static' });
  }

  /** Mock list: removes robot locally until a real API exists. */
  deleteRow(): void {
    const id = this.rowToDelete?.assetId;
    if (!id) return;
    this.deleting = true;
    this.rowData = this.rowData.filter((r) => r.assetId !== id);
    this.deleting = false;
    this.rowToDelete = null;
    this.modal.dismissAll();
    this.notify.notify('success', 'Robot removed from list.');
    this.applyFilters(false);
  }

  exportRobots(): void {
    const rows = Array.isArray(this.filteredData) ? this.filteredData : [];
    if (!rows.length) return;

    const headers = ['ID', 'Name', 'Serial', 'Status', 'Location', 'Last Seen', 'Battery'];
    const csvRows = rows.map((row) => ([
      row.assetId ?? '',
      row.assetName ?? '',
      row.serialNumber ?? '',
      row.status || row.assetState || '',
      row.currentLocation ?? '',
      row.lastSeen ? new Date(row.lastSeen).toISOString() : '',
      row.batteryLevel != null ? `${row.batteryLevel}%` : ''
    ]));

    const csv = [headers, ...csvRows]
      .map((cols) => cols.map((v) => `"${String(v ?? '').replace(/"/g, '""')}"`).join(','))
      .join('\n');

    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const anchor = document.createElement('a');
    anchor.href = url;
    anchor.download = `robots-${new Date().toISOString().slice(0, 10)}.csv`;
    anchor.click();
    URL.revokeObjectURL(url);
  }

  get totalCount(): number {
    return this.rowData.length;
  }

  get activeCount(): number {
    return this.rowData.filter((r) => (r.status || r.assetState || '').toLowerCase() === 'active').length;
  }

  get maintenanceCount(): number {
    return this.rowData.filter((r) => (r.status || r.assetState || '').toLowerCase() === 'maintenance').length;
  }

  get paginatedRows(): RobotListItem[] {
    const start = (this.currentPage - 1) * this.pageSize;
    return this.filteredData.slice(start, start + this.pageSize);
  }

  get totalPages(): number {
    return Math.ceil(this.totalItems / this.pageSize) || 1;
  }

  get paginationRangeText(): string {
    const start = this.totalItems === 0 ? 0 : (this.currentPage - 1) * this.pageSize + 1;
    const end = Math.min(this.currentPage * this.pageSize, this.totalItems);
    return start + '–' + end + ' of ' + this.totalItems;
  }

  goToDetail(assetId: string): void {
    this.router.navigate([`/${this.langRoute}/home/robot-detail`, assetId]);
  }

  goToEdit(assetId: string): void {
    this.router.navigate([`/${this.langRoute}/home/asset-edit`, assetId]);
  }

  goToAddRobot(): void {
    this.router.navigate([`/${this.langRoute}/home/asset-create`]);
  }

  getStatusClass(row: RobotListItem): string {
    const s = (row.status || row.assetState || '').toString().toLowerCase();
    if (s.indexOf('active') >= 0) return 'asset-list-badge-active';
    if (s.indexOf('offline') >= 0) return 'asset-list-badge-inactive';
    if (s.indexOf('maintenance') >= 0 || s.indexOf('idle') >= 0) return 'asset-list-badge-pending';
    return 'asset-list-badge-default';
  }

  trackByRobot(_index: number, row: RobotListItem): string {
    return row.assetId || _index.toString();
  }
}
