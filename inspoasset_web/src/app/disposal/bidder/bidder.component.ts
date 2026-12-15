import { ActivatedRoute, Router } from '@angular/router';
import { LangService } from 'src/app/lang.service';
import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormControl, FormGroup, Validators } from '@angular/forms';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { AuthService } from '../../services/auth.service';
import { NotifierService } from 'angular-notifier';

@Component({
  selector: 'app-bidder',
  templateUrl: './bidder.component.html',
  styleUrls: ['./bidder.component.scss']
})
export class BidderComponent implements OnInit {
  rowData: any[] = [];
  bidderForm!: FormGroup;
  showModal = false;
  editMode = false;
  selectedRow: any = null;

filteredData: any[] = [];
searchText = '';
currentPage = 1;
pageSize = 10;
totalItems = 0;
  rowToDelete: any = null;

  bidderStatuses = [
    { value: 'ACTIVE', label: 'Active' },
    { value: 'SUSPENDED', label: 'Suspended' },
    { value: 'BLACKLISTED', label: 'Blacklisted' }
  ];

  complianceStatuses = [
    { value: 'COMPLIANT', label: 'Compliant' },
    { value: 'NON_COMPLIANT', label: 'Non-Compliant' },
    { value: 'PENDING', label: 'Pending' }
  ];

  constructor(
    private formBuilder: FormBuilder,
    private auth: AuthService,
    private notify: NotifierService,
    private lang: LangService,
    private route: ActivatedRoute,
    private router: Router,
    private modal: NgbModal
  ) {}

  ngOnInit(): void {
    this.buildForm();
    this.loadData();
  }

  buildForm(): void {
    this.bidderForm = this.formBuilder.group({
      bidderId: [null],
      bidderNumber: [''],
      firstName: ['', [Validators.required]],
      lastName: ['', [Validators.required]],
      email: ['', [Validators.required, Validators.email]],
      phone: ['', [Validators.required]],
      address: [''],
      registrationDate: [this.toDateInputValue(new Date())],
      status: ['ACTIVE', [Validators.required]],
      complianceStatus: ['PENDING', [Validators.required]],
      notes: ['']
    });
  }

  // loadData(): void {
  //   this.auth.queryService('bidder', {}).then((response: any) => {
  //     if (response && response.code === '0000' && response.data) {
  //       this.rowData = Array.isArray(response.data) ? response.data : [];
  //     } else if (Array.isArray(response)) {
  //       this.rowData = response;
  //     } else {
  //       this.rowData = [];
  //     }
  //     this.applyFilters();
  //   }).catch(() => {
  //     this.rowData = [];
  //     this.applyFilters();
  //   });
  // }
loadData(): void {
  const payload = {
    page: this.currentPage - 1, // Spring is 0-based
    size: this.pageSize,
    search: this.searchText || ''
  };

  this.auth.createService('bidder/page', payload).then((data: any) => {
    if (data) {
      this.rowData = data.content || [];
      this.totalItems = data.totalElements || 0;
    } else {
      this.rowData = [];
      this.totalItems = 0;
    }
  }).catch(() => {
    this.rowData = [];
    this.totalItems = 0;
  });
}
  openNew(): void {
    this.editMode = false;
    this.selectedRow = null;
    this.bidderForm.reset({
      bidderId: null,
      bidderNumber: '',
      firstName: '',
      lastName: '',
      email: '',
      phone: '',
      address: '',
      registrationDate: this.toDateInputValue(new Date()),
      status: 'ACTIVE',
      complianceStatus: 'PENDING',
      notes: ''
    });
    this.showModal = true;
    this.toggleModalBody(true);
  }

  openEdit(row: any): void {
    this.editMode = true;
    this.selectedRow = row;
    this.bidderForm.patchValue({
      ...row,
      registrationDate: this.toDateInputValue(row.registrationDate)
    });
    this.showModal = true;
    this.toggleModalBody(true);
  }

  closeModal(): void {
    this.showModal = false;
    this.editMode = false;
    this.selectedRow = null;
    this.toggleModalBody(false);
  }

  private toggleModalBody(show: boolean): void {
    const el = document.getElementById('bidderModal');
    const body = document.getElementsByTagName('body')[0];
    if (show) {
      body?.classList?.add('modal-open');
      el?.classList?.remove('hide');
      el?.classList?.add('show');
    } else {
      body?.classList?.remove('modal-open');
      el?.classList?.remove('show');
      el?.classList?.add('hide');
    }
  }

  submitForm(): void {
    if (this.bidderForm.invalid) {
      Object.keys(this.bidderForm.controls).forEach(key => {
        const c = this.bidderForm.get(key);
        if (c instanceof FormControl) c.markAsTouched();
      });
      return;
    }
    const payload = { ...this.bidderForm.value };
    if (this.editMode && this.selectedRow?.bidderId) {
      payload.bidderId = this.selectedRow.bidderId;
      this.auth.updateService('bidder', payload).then((data: any) => {
        if (this.isBidderApiSuccess(data)) {
          this.notify.notify('success', 'Bidder updated');
          this.closeModal();
          this.loadData();
        } else {
          this.notify.notify('error', this.getBidderErrorMessage(data, 'Update failed'));
        }
      }).catch(() => this.notify.notify('error', 'Error updating bidder'));
    } else {
      this.auth.createService('bidder', payload).then((data: any) => {
        if (this.isBidderApiSuccess(data)) {
          this.notify.notify('success', 'Bidder registered');
          this.closeModal();
          this.loadData();
        } else {
          this.notify.notify('error', this.getBidderErrorMessage(data, 'Registration failed'));
        }
      }).catch(() => this.notify.notify('error', 'Error registering bidder'));
    }
  }

  openDelete(row: any, content: any): void {
    if (!row || row.bidderId == null) return;
    this.rowToDelete = row;
    this.modal.open(content, { ariaLabelledBy: 'modal-basic-title', size: 'sm', backdrop: 'static' });
  }

  deleteRow(): void {
    if (!this.rowToDelete || this.rowToDelete.bidderId == null) return;
    this.auth.deleteService('bidder', this.rowToDelete.bidderId).then((data: any) => {
      if (this.isBidderDeleteSuccess(data)) {
        this.notify.notify('success', data?.message || 'Bidder deleted');
        this.rowToDelete = null;
        this.modal.dismissAll();
        if (this.rowData.length === 1 && this.currentPage > 1) {
          this.currentPage--;
        }
        this.loadData();
      } else {
        this.notify.notify('error', this.getBidderErrorMessage(data, 'Delete failed'));
      }
    }).catch(() => this.notify.notify('error', 'Error deleting bidder'));
  }

  view(row: any): void {
    const lang = this.route.snapshot.params['language'] || this.lang.getLanguage?.() || 'en';
    this.router.navigate(['/', lang, 'home', 'bidder', row.bidderId]);
  }

  trackByBidder(_: number, row: any): any {
    return row?.bidderId ?? row;
  }

  getStatusClass(status: string): string {
    if (status === 'ACTIVE') return 'bidder-badge-success';
    if (status === 'SUSPENDED') return 'bidder-badge-warning';
    if (status === 'BLACKLISTED') return 'bidder-badge-danger';
    return '';
  }

  getStatusLabel(status: string): string {
    const s = this.bidderStatuses.find(x => x.value === status);
    return s ? s.label : (status || '-');
  }

  getComplianceClass(c: string): string {
    if (c === 'COMPLIANT') return 'bidder-badge-success';
    if (c === 'NON_COMPLIANT') return 'bidder-badge-danger';
    if (c === 'PENDING') return 'bidder-badge-warning';
    return '';
  }

  getComplianceLabel(c: string): string {
    const s = this.complianceStatuses.find(x => x.value === c);
    return s ? s.label : (c || '-');
  }

  toDateInputValue(val: any): string {
    if (!val) return '';
    const d = new Date(val);
    if (isNaN(d.getTime())) return '';
    return d.toISOString().slice(0, 10);
  }
 applyFilters(): void {
  let result = [...this.rowData];
  if (this.searchText?.trim()) {
    const q = this.searchText.trim().toLowerCase();
    result = result.filter((r: any) => {
      const fullName = ((r.firstName || '') + ' ' + (r.lastName || '')).toLowerCase();
      return (
        fullName.includes(q) ||
        (r.firstName?.toString().toLowerCase().includes(q)) ||
        (r.lastName?.toString().toLowerCase().includes(q)) ||
        (r.email?.toString().toLowerCase().includes(q)) ||
        (r.phone?.toString().toLowerCase().includes(q)) ||
        (r.bidderNumber?.toString().toLowerCase().includes(q)) ||
        (r.address?.toString().toLowerCase().includes(q)) ||
        (this.getStatusLabel(r.status).toLowerCase().includes(q)) ||
        (this.getComplianceLabel(r.complianceStatus).toLowerCase().includes(q))
      );
    });
  }
  this.filteredData = result;
  this.totalItems = result.length;
}

// onSearch(): void {
//   this.applyFilters();
//   this.currentPage = 1;
// }
onSearch(): void {
  this.currentPage = 1;
  this.loadData();
}
get paginatedRows(): any[] {
  const start = (this.currentPage - 1) * this.pageSize;
  return this.filteredData.slice(start, start + this.pageSize);
}

get totalPages(): number {
  return Math.ceil(this.totalItems / this.pageSize) || 1;
}

get paginationRangeText(): string {
  const start = this.totalItems === 0 ? 0 : (this.currentPage - 1) * this.pageSize + 1;
  const end = Math.min(this.currentPage * this.pageSize, this.totalItems);
  return `Showing ${start}–${end} of ${this.totalItems}`;
}
changePage(page: number): void {
  if (page < 1 || page > this.totalPages) return;
  this.currentPage = page;
  this.loadData();
}

exportBidders(): void {
  const rows = Array.isArray(this.rowData) ? this.rowData : [];
  if (!rows.length) {
    this.notify.notify('warning', 'No bidders to export');
    return;
  }

  const headers = ['Bidder Number', 'Name', 'Email', 'Phone', 'Status', 'Compliance'];
  const csvRows = rows.map((row: any) => ([
    row?.bidderNumber ?? '',
    `${row?.firstName ?? ''} ${row?.lastName ?? ''}`.trim(),
    row?.email ?? '',
    row?.phone ?? '',
    this.getStatusLabel(row?.status),
    this.getComplianceLabel(row?.complianceStatus)
  ]));

  const csv = [headers, ...csvRows]
    .map(cols => cols.map(v => `"${String(v ?? '').replace(/"/g, '""')}"`).join(','))
    .join('\n');

  const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement('a');
  anchor.href = url;
  anchor.download = `bidders-${new Date().toISOString().slice(0, 10)}.csv`;
  anchor.click();
  URL.revokeObjectURL(url);
}

refreshPage(): void {
  this.loadData();
}

  private isBidderApiSuccess(response: any): boolean {
    if (response == null) return false;
    const code = response?.code;
    if (code !== undefined && code !== null) {
      return code === '0000' || code === 0 || code === '200' || code === 200;
    }
    if (response?.success === true) return true;
    if (response?.error || response?.errors) return false;
    const body = response?.data ?? response;
    return !!(body?.bidderId || body?.id);
  }

  private isBidderDeleteSuccess(response: any): boolean {
    if (response == null || response === '') return true;
    if (typeof response === 'object' && !Object.keys(response).length) return true;
    if (this.isBidderApiSuccess(response)) return true;
    return false;
  }

  private getBidderErrorMessage(response: any, fallback: string): string {
    if (!response) return fallback;
    return response?.message || response?.error || response?.details || fallback;
  }
}
