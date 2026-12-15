import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { FormBuilder, FormControl, FormGroup, Validators } from '@angular/forms';
import { DatePipe } from '@angular/common';
import { AuthService } from 'src/app/services/auth.service';
import { LangService } from 'src/app/lang.service';
import { NotifierService } from 'angular-notifier';
import { DisposalRecordService } from '../../services/disposal-record.service';
import { DisposalRecord, DisposalCertificate, DisposalOutcomeRequest } from '../../models/disposal.model';

@Component({
  selector: 'app-disposal-record-detail',
  templateUrl: './disposal-record-detail.component.html',
  styleUrls: ['./disposal-record-detail.component.scss']
})
export class DisposalRecordDetailComponent implements OnInit {
  disposalIdValue: any;
  disposalRecordData: DisposalRecord | null = null;
  certificate: DisposalCertificate | null = null;

  public outcomeForm: FormGroup | any;
  showOutcomeModal = false;
  showCertificateModal = false;
  loading = false;

  private readonly notifier: NotifierService;

  constructor(
    private auth: AuthService,
    private fb: FormBuilder,
    private notifierService: NotifierService,
    private router: Router,
    private lang: LangService,
    private route: ActivatedRoute,
    private datePipe: DatePipe,
    private disposalRecordService: DisposalRecordService
  ) {
    this.notifier = notifierService;
    this.route.params.subscribe((params: any) => {
      let l = params["language"];
      this.disposalIdValue = params["disposalId"];
      lang.changeLang(l);
    });
  }

  ngOnInit(): void {
    this.queryById(this.disposalIdValue);
    this.loadCertificate();
    this.initForms();
  }

  initForms(): void {
    this.outcomeForm = this.fb.group({
      recoveredValue: ['', [Validators.required]],
      disposedTo: ['', [Validators.required]],
      notes: ['']
    });
  }

  queryById(disposalId: string): void {
    this.loading = true;
    this.disposalRecordService.getDisposalRecordById(disposalId).then((data: DisposalRecord | null) => {
      this.loading = false;
      if (data) {
        this.disposalRecordData = data;
      } else {
        this.notifier.notify('error', 'Disposal record not found');
        this.goBack();
      }
    }).catch((err) => {
      this.loading = false;
      console.error('Error fetching disposal record:', err);
      this.notifier.notify('error', 'Error loading disposal record');
    });
  }

  loadCertificate(): void {
    if (!this.disposalIdValue) return;
    
    this.disposalRecordService.getCertificate(this.disposalIdValue).then((data: DisposalCertificate | null) => {
      this.certificate = data;
    }).catch((err) => {
      console.error('Error fetching certificate:', err);
    });
  }

  openOutcomeModal(): void {
    if (this.disposalRecordData) {
      this.outcomeForm.patchValue({
        recoveredValue: this.disposalRecordData.recoveredValue || '',
        disposedTo: this.disposalRecordData.disposedTo || '',
        notes: this.disposalRecordData.notes || ''
      });
    }
    this.showOutcomeModal = true;
  }

  closeOutcomeModal(): void {
    this.showOutcomeModal = false;
    this.outcomeForm.reset();
  }

  submitOutcome(): void {
    if (this.outcomeForm.valid && this.disposalIdValue) {
      const outcome: DisposalOutcomeRequest = {
        recoveredValue: this.outcomeForm.value.recoveredValue,
        disposedTo: this.outcomeForm.value.disposedTo,
        notes: this.outcomeForm.value.notes
      };

      this.disposalRecordService.recordDisposalOutcome(this.disposalIdValue, outcome).then((data: DisposalRecord) => {
        this.notifier.notify('success', 'Disposal outcome recorded successfully');
        this.closeOutcomeModal();
        this.queryById(this.disposalIdValue);
      }).catch((err) => {
        console.error('Error recording outcome:', err);
        this.notifier.notify('error', err?.message || 'Error recording disposal outcome');
      });
    } else {
      Object.keys(this.outcomeForm.controls).forEach(field => {
        const control = this.outcomeForm.get(field);
        if (control instanceof FormControl) {
          control.markAsTouched({ onlySelf: true });
        }
      });
    }
  }

  completeDisposal(): void {
    if (!this.disposalIdValue) return;
    
    if (confirm('Are you sure you want to mark this disposal as completed? This will update the asset status to DISPOSED.')) {
      this.disposalRecordService.completeDisposal(this.disposalIdValue).then((data: DisposalRecord) => {
        this.notifier.notify('success', 'Disposal completed successfully');
        this.queryById(this.disposalIdValue);
      }).catch((err) => {
        console.error('Error completing disposal:', err);
        this.notifier.notify('error', err?.message || 'Error completing disposal');
      });
    }
  }

  generateCertificate(): void {
    if (!this.disposalIdValue) return;
    
    this.disposalRecordService.generateCertificate(this.disposalIdValue, { certificateType: 'DISPOSAL' }).then((data: DisposalCertificate) => {
      this.notifier.notify('success', 'Certificate generated successfully');
      this.loadCertificate();
      this.showCertificateModal = true;
    }).catch((err) => {
      console.error('Error generating certificate:', err);
      this.notifier.notify('error', err?.message || 'Error generating certificate');
    });
  }

  closeCertificateModal(): void {
    this.showCertificateModal = false;
  }

  goBack(): void {
    const lang = this.route.snapshot.params['language'] || 'en';
    this.router.navigate([`/${lang}/home/disposal-record`]);
  }

  getStatusBadgeClass(status?: string | null): string {
    switch (status || '') {
      case 'COMPLETED':
        return 'badge-success';
      case 'IN_PROGRESS':
        return 'badge-info';
      case 'PENDING':
        return 'badge-warning';
      case 'CANCELLED':
        return 'badge-danger';
      default:
        return 'badge-secondary';
    }
  }

}
