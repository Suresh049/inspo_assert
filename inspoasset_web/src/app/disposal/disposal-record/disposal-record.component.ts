import { ActivatedRoute, Router } from '@angular/router';
import { LangService } from 'src/app/lang.service';
import { Component, ElementRef, OnInit } from '@angular/core';
import { FormBuilder, FormControl, FormGroup, Validators } from '@angular/forms';
import { MasterScreen } from '../../data/MasterScreen';
import { Permission } from '../../data/Permission';
import { ColumnConfig } from '../../data/ColumnConfig';
import { CurdlayoutComponent } from '../../master/curdlayout/curdlayout.component';
import { User } from '../../data/user';
import { AuthService } from '../../services/auth.service';
import { NotifierService } from 'angular-notifier';
import { DatePipe } from '@angular/common';
import { DisposalRecordService } from '../../services/disposal-record.service';
import { DisposalRecord } from '../../models/disposal.model';

@Component({
  selector: 'app-disposal-record',
  templateUrl: './disposal-record.component.html',
  styleUrls: ['./disposal-record.component.scss']
})
export class DisposalRecordComponent implements OnInit {

  public masterScreen: MasterScreen;
  public permission: Permission;
  public columnConfig: ColumnConfig[];
  public rowData: DisposalRecord[] = [];
  public disposalRecordForm!: FormGroup;
  public user = new User();
  public username!: string;
  superClass!: CurdlayoutComponent;
  roleId = null;

  disposalStatuses = [
    { value: 'PENDING', label: 'Pending' },
    { value: 'IN_PROGRESS', label: 'In Progress' },
    { value: 'COMPLETED', label: 'Completed' },
    { value: 'CANCELLED', label: 'Cancelled' }
  ];

  disposalMethods: any[] = [];

  constructor(
    private formBuilder: FormBuilder,
    private auth: AuthService,
    private notify: NotifierService,
    private lang: LangService,
    private route: ActivatedRoute,
    private router: Router,
    private datePipe: DatePipe,
    private disposalRecordService: DisposalRecordService,
    elementRef: ElementRef
  ) {
    this.masterScreen = new MasterScreen();
    this.permission = new Permission();
    this.route.params.subscribe((params: any) => {
      let l = params["language"];
      lang.changeLang(l);
    });

    this.columnConfig = [
      { columnName: 'Disposal ID', columnKey: 'disposalId', dataType: 'String' },
      { columnName: 'Asset ID', columnKey: 'assetId', dataType: 'String' },
      { columnName: 'Disposal Date', columnKey: 'disposalDate', dataType: 'Date' },
      { columnName: 'Status', columnKey: 'disposalStatus', dataType: 'String' },
      { columnName: 'Recovered Value', columnKey: 'recoveredValue', dataType: 'Number' },
    ];

    this.permission.create = true;
    this.permission.edit = true;
    this.permission.view = true;
    this.permission.delete = false; // Don't allow deletion of disposal records
    this.permission.uploadFile = false;
    this.permission.downloadFile = false;

    this.masterScreen.id = 'disposal-record';
    this.masterScreen.name = 'Disposal Records';
    this.masterScreen.description = 'Manage asset disposal records';
    this.masterScreen.permission = this.permission;
    this.masterScreen.columnConfig = this.columnConfig;
    this.masterScreen.header = ['disposalId', 'assetId', 'disposalMethodId', 'disposalDate', 'disposalStatus', 'disposedTo', 'recoveredValue', 'estimatedValue', 'notes'];
    this.masterScreen.size = "lg";
  }

  ngOnInit(): void {
    this.fromValidation();
    this.loadDisposalMethods();

    if (this.auth.get_loginstatus()) {
      let d = localStorage.getItem('user');
      if (d != null) {
        var user = JSON.parse(d);
        this.username = user['email'];
        this.roleId = user['roleId'];
      }
    }
  }

  /**
   * Load disposal methods for dropdown
   */
  async loadDisposalMethods(): Promise<void> {
    try {
      const response: any = await this.auth.queryService('disposalMethod', {});
      if (response && Array.isArray(response)) {
        this.disposalMethods = response.filter((m: any) => m.isActive);
      }
    } catch (error) {
      console.error('Error loading disposal methods:', error);
    }
  }

  public fromValidation(): void {
    this.disposalRecordForm = this.formBuilder.group({
      disposalId: [null],
      assetId: ['', [Validators.required]],
      disposalMethodId: ['', [Validators.required]],
      disposalDate: ['', [Validators.required]],
      disposalStatus: ['PENDING', [Validators.required]],
      disposedTo: [''],
      recoveredValue: [''],
      estimatedValue: [''],
      notes: [''],
    });
  }

  /**
   * Query disposal records
   */
  public query(superClass?: any): void {
    this.superClass = superClass;
    this.disposalRecordService.getAllDisposalRecords().then((data: DisposalRecord[]) => {
      this.rowData = data || [];
      this.superClass.reload();
    }).catch((err) => {
      console.log(err);
      this.notify.notify('error', 'Error loading disposal records');
    });
  }

  /**
   * Save new disposal record
   */
  public save(form: any, e: any): void {
    let pro = form.value;

    if (form != null && form.valid) {
      this.disposalRecordService.createDisposalRecord(pro).then((data: DisposalRecord) => {
        this.query(this.superClass);
        e.closeModal(data);
        this.notify.notify('success', 'Disposal record created successfully');
      }).catch((err) => {
        console.log(err);
        this.notify.notify('error', err?.message || 'Error creating disposal record');
      });
    } else if (form != null) {
      Object.keys(form.controls).forEach(field => {
        const control = form.get(field);
        if (control instanceof FormControl) {
          control.markAsTouched({ onlySelf: true });
        }
      });
    }
  }

  /**
   * Update disposal record
   */
  public update(row: any, form: any, e: any): void {
    let pro = form.value;
    pro.disposalId = row.disposalId;

    if (form != null && form.valid) {
      this.disposalRecordService.updateDisposalRecord(pro).then((data: DisposalRecord) => {
        this.query(this.superClass);
        e.closeModal(data);
        this.notify.notify('success', 'Disposal record updated successfully');
      }).catch((err) => {
        console.log(err);
        this.notify.notify('error', err?.message || 'Error updating disposal record');
      });
    } else if (form != null) {
      Object.keys(form.controls).forEach(field => {
        const control = form.get(field);
        if (control instanceof FormControl) {
          control.markAsTouched({ onlySelf: true });
        }
      });
    }
  }

  /**
   * Set form data for edit
   */
  public setData(row: any, form: any): void {
    form.patchValue(row);
  }

  /**
   * View disposal record - navigate to detail page
   */
  view(row: any, form: any) {
    const lang = this.route.snapshot.params['language'] || 'en';
    this.router.navigate([`/${lang}/home/disposal-record/${row.disposalId}`]);
  }

  /**
   * New form
   */
  new(form: any) {
    // Reset form
  }

}
