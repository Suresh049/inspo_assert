import { Component, OnInit } from '@angular/core';
import { AbstractControl, FormBuilder, FormGroup, ValidationErrors, ValidatorFn, Validators } from '@angular/forms';
import { formValidAndTouched as formValidAndTouchedUtil } from '../../utils/form.utils';
import { AuditReportService } from '../../services/audit-report.service';
import { AuthService } from '../../services/auth.service';
import { NotifierService } from 'angular-notifier';
import { LangService } from '../../lang.service';
import { AuditReport, AuditReportType, AuditLogFilter } from '../../models/audit-log.model';

@Component({
  selector: 'app-audit-reports',
  templateUrl: './audit-reports.component.html',
  styleUrls: ['./audit-reports.component.scss']
})
export class AuditReportsComponent implements OnInit {
  reportForm!: FormGroup;
  currentReport: AuditReport | null = null;
  reportTypes = Object.values(AuditReportType);
  selectedReportType: AuditReportType = AuditReportType.ACTIVITY;
  loading: boolean = false;
  langRoute: string = 'en';
  private validUserIds = new Set<string>();
  maxSelectableDate = this.toDateInputValue(new Date());

  constructor(
    private fb: FormBuilder,
    private reportService: AuditReportService,
    private auth: AuthService,
    private notifier: NotifierService,
    private lang: LangService
  ) {
    this.initializeForm();
  }

  ngOnInit(): void {
    this.langRoute = this.lang.getLanguage() || 'en';
    this.loadValidUsers();
    this.generateReport();
  }

  formValidAndTouched(controlName: string): boolean {
    return formValidAndTouchedUtil(this.reportForm, controlName);
  }

  private loadValidUsers(): void {
    this.auth.queryService('users', {}).then((data: any) => {
      const list = Array.isArray(data) ? data : [];
      this.validUserIds = new Set(
        list
          .map((u: any) => String(u?.userId ?? '').trim())
          .filter((id: string) => id !== '')
      );
      this.reportForm.get('userId')?.updateValueAndValidity({ emitEvent: false });
    }).catch(() => {
      this.validUserIds = new Set<string>();
    });
  }

  private parseDateValue(value: string | Date): Date {
    if (value instanceof Date) {
      return new Date(value.getFullYear(), value.getMonth(), value.getDate());
    }
    if (typeof value === 'string') {
      const v = value.trim();
      if (/^\d{2}-\d{2}-\d{4}$/.test(v)) {
        const [dd, mm, yyyy] = v.split('-').map(Number);
        const d = new Date(yyyy, mm - 1, dd);
        if (d.getFullYear() === yyyy && d.getMonth() === mm - 1 && d.getDate() === dd) return d;
        return new Date(NaN);
      }
      if (/^\d{4}-\d{2}-\d{2}$/.test(v)) {
        const [yyyy, mm, dd] = v.split('-').map(Number);
        const d = new Date(yyyy, mm - 1, dd);
        if (d.getFullYear() === yyyy && d.getMonth() === mm - 1 && d.getDate() === dd) return d;
        return new Date(NaN);
      }
    }
    const d = new Date(value as any);
    return new Date(d.getFullYear(), d.getMonth(), d.getDate());
  }

  private validDateFormatValidator(): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      const val = control.value;
      if (!val) return null;
      const parsed = this.parseDateValue(val);
      return isNaN(parsed.getTime()) ? { invalidDateFormat: true } : null;
    };
  }

  private startDateNotFutureValidator(): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      const val = control.value;
      if (!val) return null;
      const start = this.parseDateValue(val);
      if (isNaN(start.getTime())) return null;
      const today = new Date();
      const todayOnly = new Date(today.getFullYear(), today.getMonth(), today.getDate());
      return start > todayOnly ? { startDateFuture: true } : null;
    };
  }

  private endDateNotFutureValidator(): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      const val = control.value;
      if (!val) return null;
      const end = this.parseDateValue(val);
      if (isNaN(end.getTime())) return null;
      const today = new Date();
      const todayOnly = new Date(today.getFullYear(), today.getMonth(), today.getDate());
      return end > todayOnly ? { endDateFuture: true } : null;
    };
  }

  private endDateNotBeforeStartDateValidator(): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      const startVal = this.reportForm?.get('startDate')?.value;
      const endVal = control.value;
      if (!startVal || !endVal) return null;
      const start = this.parseDateValue(startVal);
      const end = this.parseDateValue(endVal);
      if (isNaN(start.getTime()) || isNaN(end.getTime())) return null;
      return end < start ? { endDateBeforeStart: true } : null;
    };
  }

  private validSystemUserIdValidator(): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      const raw = (control.value ?? '').toString().trim();
      if (!raw) return null; // optional field
      if (this.validUserIds.size === 0) return null; // fallback when user list not loaded
      return this.validUserIds.has(raw) ? null : { invalidUserId: true };
    };
  }

  private toDateInputValue(d: Date): string {
    return d.toISOString().slice(0, 10);
  }

  isStartDateValid(): boolean {
    const control = this.reportForm?.get('startDate');
    if (!control) return false;
    return !!control.value && !control.errors;
  }

  /**
   * Initialize form
   */
  initializeForm(): void {
    const today = new Date();
    const lastMonth = new Date(today.getTime() - 30 * 24 * 60 * 60 * 1000);

    this.reportForm = this.fb.group({
      reportType: [AuditReportType.ACTIVITY, Validators.required],
      startDate: [this.toDateInputValue(lastMonth), [Validators.required, this.validDateFormatValidator(), this.startDateNotFutureValidator()]],
      endDate: [this.toDateInputValue(today), [Validators.required, this.validDateFormatValidator(), this.endDateNotBeforeStartDateValidator(), this.endDateNotFutureValidator()]],
      userId: ['', [this.validSystemUserIdValidator()]],
      entityType: [''],
      entityId: ['']
    });

    // Watch report type changes
    this.reportForm.get('reportType')?.valueChanges.subscribe(type => {
      this.selectedReportType = type;
    });

    this.reportForm.get('startDate')?.valueChanges.subscribe((startVal: string) => {
      const start = this.parseDateValue(startVal);
      const hasValidStartDate = !isNaN(start.getTime()) && startVal !== '';
      const endControl = this.reportForm.get('endDate');

      if (!hasValidStartDate) {
        endControl?.disable({ emitEvent: false });
        return;
      }

      if (endControl?.disabled) {
        endControl.enable({ emitEvent: false });
      }

      if (!endControl?.value) {
        endControl?.setValue(this.toDateInputValue(start), { emitEvent: false });
      } else {
        const end = this.parseDateValue(endControl.value);
        if (!isNaN(end.getTime()) && end < start) {
          endControl?.setValue(this.toDateInputValue(start), { emitEvent: false });
        }
      }

      endControl?.updateValueAndValidity({ emitEvent: false });
    });

    if (!this.isStartDateValid()) {
      this.reportForm.get('endDate')?.disable({ emitEvent: false });
    }
  }

  /**
   * Generate report
   */
  generateReport(): void {
    if (this.reportForm.valid) {
      this.loading = true;
      const formValue = this.reportForm.value;
      const toDate = (v: string | Date) => (typeof v === 'string' ? new Date(v) : v);
      
      const filter: AuditLogFilter = {
        startDate: formValue.startDate ? toDate(formValue.startDate) : undefined,
        endDate: formValue.endDate ? toDate(formValue.endDate) : undefined,
        userId: formValue.userId || undefined,
        entityType: formValue.entityType || undefined,
        entityId: formValue.entityId || undefined
      };

      let reportPromise: Promise<AuditReport>;

      switch (formValue.reportType) {
        case AuditReportType.ACTIVITY:
          reportPromise = this.reportService.generateActivityReport(filter);
          break;
        case AuditReportType.ENTITY_HISTORY:
          if (!formValue.entityType || !formValue.entityId) {
            this.notifier.notify('warning', 'Entity type and ID are required for entity history report');
            this.loading = false;
            return;
          }
          reportPromise = this.reportService.generateEntityHistoryReport(
            formValue.entityType,
            formValue.entityId,
            filter
          );
          break;
        case AuditReportType.COMPLIANCE:
          reportPromise = this.reportService.generateComplianceReport(filter);
          break;
        case AuditReportType.EVIDENCE_PACK:
          reportPromise = this.reportService.generateEvidencePack(filter, true);
          break;
        default:
          reportPromise = this.reportService.generateActivityReport(filter);
      }

      reportPromise.then(report => {
        this.currentReport = report;
        this.loading = false;
        this.notifier.notify('success', 'Report generated successfully');
      }).catch(error => {
        this.loading = false;
        this.notifier.notify('error', 'Error generating report');
        console.error('Error:', error);
      });
    } else {
      this.reportForm.markAllAsTouched();
    }
  }

  /**
   * Export report
   */
  exportReport(format: 'pdf' | 'excel' | 'csv'): void {
    if (!this.currentReport) {
      this.notifier.notify('warning', 'Please generate a report first');
      return;
    }

    try {
      if (format === 'pdf') {
        this.reportService.exportToPDF(this.currentReport, 'report-content', 
          `audit-report-${this.currentReport.reportType}-${Date.now()}`);
      } else if (format === 'excel') {
        this.reportService.exportToExcel(this.currentReport,
          `audit-report-${this.currentReport.reportType}-${Date.now()}`);
      } else if (format === 'csv') {
        this.reportService.exportToCSV(this.currentReport,
          `audit-report-${this.currentReport.reportType}-${Date.now()}`);
      }
      this.notifier.notify('success', `Report exported as ${format.toUpperCase()}`);
    } catch (error) {
      this.notifier.notify('error', 'Error exporting report');
      console.error('Error:', error);
    }
  }

  refreshPage(): void {
    this.loadValidUsers();
    this.generateReport();
  }
}
