import { ActivatedRoute, Router } from '@angular/router';
import { LangService } from 'src/app/lang.service';
import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormControl, FormGroup, Validators } from '@angular/forms';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { AuthService } from '../services/auth.service';
import { AtsValidatorService } from '../services/ats-validator.service';
import { NotifierService } from 'angular-notifier';

@Component({
  selector: 'app-case',
  templateUrl: './case.component.html',
  styleUrls: ['./case.component.scss']
})
export class CaseComponent implements OnInit {

  rowData: any[] = [];
  caseForm!: FormGroup;
  showModal = false;
  editMode = false;
  selectedRow: any = null;

filteredData: any[] = [];
searchText = '';
currentPage = 1;
pageSize = 10;
totalItems = 0;
  rowToDelete: any = null;

  caseTypes = [
    { value: 'INVESTIGATION', label: 'Investigation' },
    { value: 'COURT_CASE', label: 'Court Case' },
    { value: 'LEGAL_MATTER', label: 'Legal Matter' },
    { value: 'FORFEITURE', label: 'Forfeiture' }
  ];

  caseStatuses = [
    { value: 'OPEN', label: 'Open' },
    { value: 'CLOSED', label: 'Closed' },
    { value: 'PENDING', label: 'Pending' },
    { value: 'DISMISSED', label: 'Dismissed' }
  ];

  users: any[] = [];

  constructor(
    private formBuilder: FormBuilder,
    private auth: AuthService,
    private notify: NotifierService,
    private lang: LangService,
    private route: ActivatedRoute,
    private router: Router,
    private modal: NgbModal
  ) {
    this.route.params.subscribe((params: any) => {
      const l = params['language'];
      if (l) this.lang.changeLang(l);
    });
  }

  ngOnInit(): void {
    this.buildForm();
    this.queryUsers();
    this.query();
  }

  buildForm(): void {
    this.caseForm = this.formBuilder.group({
      caseNumber: ['', Validators.required],
      caseTitle: ['', Validators.required],
      caseType: ['', Validators.required],
      status: ['OPEN', Validators.required],
      description: [''],
      openedDate: ['', Validators.required],
      closedDate: [''],
      courtName: [''],
      courtCaseNumber: [''],
      investigatingAgency: [''],
      assignedTo: [''],
      notes: ['']
    }, { validators: AtsValidatorService.whiteSpaceValidator() });
  }

  private toDateInputValue(val: any): string {
    if (val == null || val === '') return '';
    if (typeof val === 'string') {
      const d = new Date(val);
      if (isNaN(d.getTime())) return val;
      return d.toISOString().slice(0, 10);
    }
    if (val instanceof Date) return val.toISOString().slice(0, 10);
    return '';
  }

  // query(): void {
  //   this.auth.queryService('cases', {}).then((data: any) => {
  //     this.rowData = Array.isArray(data) ? data : [];
  //      this.applyFilters();
  //   }).catch(() => {
  //     this.rowData = [];
  //      this.applyFilters();
  //   });
  // }
  query(): void {
     const payload = {
    page: this.currentPage - 1, // Spring = 0-based
    size: this.pageSize,
    search: this.searchText || ''
  };

  this.auth.createService('cases/page', payload).then((data: any) => {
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
    this.caseForm.reset({ status: 'OPEN' });
    this.showModal = true;
    this.toggleModalBody(true);
  }

  openEdit(row: any): void {
    this.editMode = true;
    this.selectedRow = row;
    this.caseForm.patchValue({
      caseNumber: row.caseNumber ?? '',
      caseTitle: row.caseTitle ?? '',
      caseType: row.caseType ?? '',
      status: row.status ?? 'OPEN',
      description: row.description ?? '',
      openedDate: this.toDateInputValue(row.openedDate),
      closedDate: this.toDateInputValue(row.closedDate),
      courtName: row.courtName ?? '',
      courtCaseNumber: row.courtCaseNumber ?? '',
      investigatingAgency: row.investigatingAgency ?? '',
      assignedTo: row.assignedTo ?? null,
      notes: row.notes ?? ''
    });
    this.showModal = true;
    this.toggleModalBody(true);
  }

  closeModal(): void {
    this.showModal = false;
    this.selectedRow = null;
    this.toggleModalBody(false);
  }

  private toggleModalBody(show: boolean): void {
    const el = document.getElementById('caseModal');
    const body = document.getElementsByTagName('body')[0];
    if (show) {
      body.classList.add('modal-open');
      el?.classList.remove('hide');
      el?.classList.add('show');
    } else {
      body.classList.remove('modal-open');
      el?.classList.remove('show');
      el?.classList.add('hide');
    }
  }

  submitForm(): void {
    if (!this.caseForm.valid) {
      Object.keys(this.caseForm.controls).forEach(field => {
        const control = this.caseForm.get(field);
        if (control instanceof FormControl) {
          control.markAsTouched({ onlySelf: true });
        }
      });
      return;
    }
    const value = this.caseForm.getRawValue();
    const payload = {
      caseNumber: value.caseNumber?.trim?.() ?? '',
      caseTitle: value.caseTitle?.trim?.() ?? '',
      caseType: value.caseType,
      status: value.status,
      description: value.description?.trim?.() ?? '',
      openedDate: value.openedDate,
      closedDate: value.closedDate || undefined,
      courtName: value.courtName?.trim?.() ?? '',
      courtCaseNumber: value.courtCaseNumber?.trim?.() ?? '',
      investigatingAgency: value.investigatingAgency?.trim?.() ?? '',
      assignedTo: value.assignedTo || undefined,
      notes: value.notes?.trim?.() ?? ''
    };

    if (this.editMode && this.selectedRow?.caseId) {
      this.auth.updateService('case', { ...this.selectedRow, ...payload }).then(() => {
        this.notify.notify('success', 'Case updated');
        this.closeModal();
        this.query();
      }).catch((err) => {
        this.notify.notify('error', err?.message || 'Failed to update case');
      });
    } else {
      this.auth.createService('case', payload).then(() => {
        this.notify.notify('success', 'Case created');
        this.closeModal();
        this.query();
      }).catch((err) => {
        this.notify.notify('error', err?.message || 'Failed to create case');
      });
    }
  }

  openDelete(row: any, content: any): void {
    if (!row || row.caseId == null) return;
    this.rowToDelete = row;
    this.modal.open(content, { ariaLabelledBy: 'modal-basic-title', size: 'sm', backdrop: 'static' });
  }

  deleteRow(): void {
    if (!this.rowToDelete || this.rowToDelete.caseId == null) return;
    this.auth.deleteService('case', this.rowToDelete.caseId).then((res: any) => {
      if (!res || res.code === '0000' || res.code === undefined) {
        this.notify.notify('success', res?.message || 'Case deleted');
        this.rowToDelete = null;
        this.modal.dismissAll();
        if (this.rowData.length === 1 && this.currentPage > 1) {
          this.currentPage--;
        }
        this.query();
      } else {
        this.notify.notify('error', res?.message || 'Delete failed.');
      }
    }).catch((err) => {
      this.notify.notify('error', err?.message || 'Failed to delete case');
    });
  }

  view(row: any): void {
    if (!row?.caseId) return;
    const lang = this.lang.getLanguage();
    this.router.navigate(['/', lang, 'home', 'case-detail', row.caseId]);
  }

  trackByCase(_index: number, row: any): string {
    return row.caseId ?? _index.toString();
  }

  getCaseTypeLabel(value: string): string {
    const type = this.caseTypes.find(t => t.value === value);
    return type ? type.label : value || '—';
  }

  getStatusLabel(value: string): string {
    const status = this.caseStatuses.find(s => s.value === value);
    return status ? status.label : value || '—';
  }

  getStatusClass(status: string): string {
    if (status === 'OPEN') return 'case-badge-open';
    if (status === 'CLOSED') return 'case-badge-closed';
    if (status === 'PENDING') return 'case-badge-pending';
    if (status === 'DISMISSED') return 'case-badge-dismissed';
    return 'case-badge-default';
  }

  queryUsers(): void {
    this.auth.queryService('users', {}).then((data: any) => {
      this.users = Array.isArray(data) ? data : [];
    }).catch(() => {
      this.users = [];
    });
  }

applyFilters(): void {
  let result = [...this.rowData];
  if (this.searchText?.trim()) {
    const q = this.searchText.trim().toLowerCase();
    result = result.filter((r: any) =>
      (r.caseNumber && r.caseNumber.toString().toLowerCase().includes(q)) ||
      (r.caseTitle && r.caseTitle.toString().toLowerCase().includes(q)) ||
      (r.caseType && r.caseType.toString().toLowerCase().includes(q)) ||
      (this.getCaseTypeLabel(r.caseType).toLowerCase().includes(q)) ||
      (r.status && r.status.toString().toLowerCase().includes(q)) ||
      (this.getStatusLabel(r.status).toLowerCase().includes(q)) ||
      (r.investigatingAgency && r.investigatingAgency.toString().toLowerCase().includes(q))
    );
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
  this.query();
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
  this.query();
}
}
