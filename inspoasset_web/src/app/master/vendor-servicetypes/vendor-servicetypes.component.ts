import { Component, OnInit } from '@angular/core';
import { AbstractControl, FormBuilder, FormControl, FormGroup } from '@angular/forms';
import { AuthService } from '../../../app/services/auth.service';
import { AppValidators } from '../../shared/validators/app.validators';
import { getFormError } from '../../shared/utils/form-error.util';
import { VALIDATION } from '../../shared/validators/validation.config';
import { MasterScreen } from '../../data/MasterScreen';
import { Permission } from '../../data/Permission';
import { ColumnConfig } from '../../data/ColumnConfig';
import { CommonService } from '../../../app/services/common.service';
import { CurdlayoutComponent } from '../curdlayout/curdlayout.component';
import { NotifierService } from 'angular-notifier';

@Component({
  selector: 'app-vendor-servicetypes',
  templateUrl: './vendor-servicetypes.component.html',
  styleUrls: ['./vendor-servicetypes.component.scss']
})
export class VendorServicetypesComponent implements OnInit {
  public masterScreen: MasterScreen;
  public permission: Permission;
  public columnConfig: ColumnConfig[];
  public rowData: any[] = [];
  public serviceTypeForm!: FormGroup;
  public useDropdownActions = true;
  superClass!: CurdlayoutComponent;
  viewRow: any = null;
  readonly serviceTypeMaxLength = VALIDATION.LEN_100;
  readonly descriptionMaxLength = VALIDATION.LEN_500;

    // ── Server-side pagination state ────────────────────────────────────────────
  public totalRecords = 0;
  public currentPage  = 1;
  public pageSize     = 10;
  public searchTerm   = '';
  // ───────────────────────────────────────────────────────────────────────────

  constructor(
    private formBuilder: FormBuilder,
    private auth: AuthService,
    private commonService: CommonService,
    private notifier: NotifierService
  ) {
    this.masterScreen = new MasterScreen();
    this.permission = new Permission();
    this.columnConfig = [
      { columnName: 'Service Type Id', columnKey: 'serviceTypeId', dataType: 'String' },
      { columnName: 'Service Type Name', columnKey: 'serviceType', dataType: 'String' }
    ];

    this.permission.create = true;
    this.permission.edit = true;
    this.permission.view = true;
    this.permission.delete = true;
    this.permission.uploadFile = true;
    this.permission.downloadFile = true;

    this.masterScreen.id = 'vendor-servicetypes';
    this.masterScreen.name = 'Vendor Service Types';
    this.masterScreen.description = 'Manage vendor service types.';
    this.masterScreen.permission = this.permission;
    this.masterScreen.columnConfig = this.columnConfig;
    this.masterScreen.header = ['*SERVICE TYPE NAME', 'DESCRIPTION'];
  }


  // ── Server-side pagination core ─────────────────────────────────────────────

  /**
   * Calls POST /state/page with 0-based page index (Spring convention).
   * Updates rowData and totalRecords from the Page<State> response.
   */
  public loadPage(page: number, size: number, search: string): void {
    const payload = { page: page - 1, size, search: search ?? '' };
    this.auth.createService('service-type/page', payload)
      .then((data: any) => {
        this.rowData      = data.content       ?? [];
        this.totalRecords = data.totalElements ?? 0;
        // Keep curdlayout's pagination-controls in sync with the real server total
        if (this.superClass) {
          this.superClass.config.totalItems = this.totalRecords;
        }
      })
      .catch((err: any) => {
        console.log(err);
      });
  }

  /**
   * Entry point called by curdlayout on init via [query] binding.
   * Uses queryHandler (arrow fn) so `this` is always the component.
   */
  public query(superClass?: any): void {
    if (superClass) this.superClass = superClass;
    this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
  }

  /** Handles (pageChanged) output from curdlayout. */
  public onPageChange(page: number): void {
    this.currentPage = page;
    this.loadPage(page, this.pageSize, this.searchTerm);
  }

  /** Handles (searchChanged) output from curdlayout (already debounced inside curdlayout). */
  public onSearch(term: string): void {
    this.searchTerm  = term;
    this.currentPage = 1;
    this.loadPage(1, this.pageSize, term);
  }

  // ── Handler arrow functions (preserve `this` when passed as @Input callbacks) ──

  /**
   * WHY arrow functions:
   * Angular passes these as plain function references to curdlayout via @Input.
   * Without arrow functions, `this` inside save/update/query would be the
   * curdlayout instance, not StateComponent, breaking all service calls.
   */
  saveHandler   = (form: any, e: any)           => this.save(form, e);
  updateHandler = (row: any, form: any, e: any) => this.update(row, form, e);
  queryHandler  = (superClass: any)             => this.query(superClass);
  deleteHandler = (row: any)                    => this.delete(row);
  newHandler    = (form: any)                   => this.new(form);
  setDataHandler= (row: any, form: any)         => this.setData(row, form);
  ngOnInit(): void {
    this.buildForm();
  }

  // query(superClass?: any): void {
  //   this.superClass = superClass;
  //   this.auth.queryService('serviceTypes', {}).then((data: any) => {
  //     if (data && (data.code === '0000' || data.code === 0) && data.data) {
  //       this.rowData = Array.isArray(data.data) ? data.data : [];
  //     } else if (Array.isArray(data)) {
  //       this.rowData = data;
  //     } else {
  //       this.rowData = [];
  //     }
  //     this.superClass.reload();
  //   }).catch(() => {
  //     this.rowData = [];
  //     this.superClass.reload();
  //   });
  // }

  async uploadFile(file: File): Promise<void> {
    this.auth.openSpinner();
    const supportedTypes: string[] = ['application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'];
    if (!supportedTypes.includes(file.type)) {
      this.notifier.notify('error', 'upload only .xlsx file!');
      this.auth.closeSpinner();
      return;
    }
    try {
      const formData = new FormData();
      formData.append('file', file);
      const res: any = await this.auth.uploadAsset('serviceType/fileReader/0', formData);
      if (res?.code === '0000') {
        this.notifier.notify('success', res?.message || 'File uploaded successfully.');
       // this.query(this.superClass);
        this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
      } else {
        this.notifier.notify('error', res?.message || 'Failed to upload file.');
      }
    } catch {
      this.notifier.notify('error', 'Failed to upload file.');
    } finally {
      this.auth.closeSpinner();
    }
  }

  buildForm(): void {
    this.serviceTypeForm = this.formBuilder.group({
      serviceTypeId: [null],
      serviceType: [
        null,
        [
          AppValidators.required(),
          AppValidators.minLength(VALIDATION.LEN_2),
          AppValidators.maxLength(VALIDATION.LEN_100),
          AppValidators.pattern(VALIDATION.PATTERN_ALPHA_NUM_SPACE_HYPHEN, VALIDATION.PATTERN_KEYS.ALPHA_NUM_SPACE_HYPHEN)
        ]
      ],
      description: [
        null,
        [
          this.maxTextLengthValidator(VALIDATION.LEN_500)
        ]
      ]
    });
  }

  save(form: any, e: any): void {
    const payload = { ...form.value };
    payload.serviceType = (payload.serviceType ?? '').toString().trim();
    payload.description = this.normalizeText(payload.description);
    delete payload.serviceTypeId;
    if (form != null && form.valid) {
      this.auth.createService('serviceType', payload).then((data: any) => {
        if (data && (data.code === '0000' || data.code === undefined)) {
          this.notifier.notify('success', data?.message || 'Service type created successfully.');
         // this.query(this.superClass);
          this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
          e.closeModal(data);
        } else {
          this.notifier.notify('error', data?.message || 'Unable to create service type.');
        }
      }).catch(() => {
        this.notifier.notify('error', 'Failed to create service type.');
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

  update(row: any, form: any, e: any): void {
    const payload = form.getRawValue ? form.getRawValue() : { ...form.value };
    payload.serviceTypeId = row.serviceTypeId;
    payload.serviceType = (payload.serviceType ?? '').toString().trim();
    payload.description = this.normalizeText(payload.description);
    if (form != null && form.valid) {
      this.auth.updateService('serviceType', payload).then((data: any) => {
        if (data && (data.code === '0000' || data.code === undefined)) {
          this.notifier.notify('success', data?.message || 'Service type updated successfully.');
          if (data?.code === '0000' && data?.data != null) {
            this.patchServiceTypeRowFromResponse(payload?.serviceTypeId, data.data);
          } else {
           // this.query(this.superClass);
            this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
          }
          e.closeModal(data);
        } else {
          this.notifier.notify('error', data?.message || 'Unable to update service type.');
        }
      }).catch(() => {
        this.notifier.notify('error', 'Failed to update service type.');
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

  delete(row: any): void {
    this.auth.deleteService('serviceType', row.serviceTypeId).then((data: any) => {
      if (data && (data.code === '0000' || data.code === undefined)) {
        this.notifier.notify('success', data?.message || 'Service type deleted successfully.');
       // this.query(this.superClass);
        this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
      } else {
        this.notifier.notify('error', data?.message || 'Unable to delete service type.');
      }
    }).catch(() => {
      this.notifier.notify('error', 'Failed to delete service type.');
    });
  }

  setData(row: any, form: any): void {
    this.viewRow = null;
    form.patchValue(row);
  }

  view(row: any, form: any): void {
    this.viewRow = row;
    form.patchValue(row);
  }

  new(form: any): void {
    this.viewRow = null;
    form.reset({
      serviceTypeId: null,
      serviceType: null,
      description: null
    });
  }

  isViewMode(): boolean {
    return this.commonService?.getScreenMode?.() === 'VIEW';
  }

  getDescriptionLength(): number {
    return this.normalizeText(this.serviceTypeForm?.get('description')?.value).length;
  }

  private normalizeText(value: any): string {
    const rawValue = (value ?? '').toString();
    const withoutTags = rawValue.replace(/<[^>]*>/g, ' ');
    return withoutTags.replace(/\s+/g, ' ').trim();
  }

  private minTextLengthValidator(min: number) {
    return (control: AbstractControl) => {
      const value = this.normalizeText(control?.value);
      if (!value) return null;
      if (value.length < min) {
        return {
          minLength: {
            requiredLength: min,
            actualLength: value.length
          }
        };
      }
      return null;
    };
  }

  private maxTextLengthValidator(max: number) {
    return (control: AbstractControl) => {
      const value = this.normalizeText(control?.value);
      if (!value) return null;
      if (value.length > max) {
        return {
          maxLength: {
            requiredLength: max,
            actualLength: value.length
          }
        };
      }
      return null;
    };
  }

  getError(controlName: string, label?: string): string {
    const control = this.serviceTypeForm.get(controlName);
    if (controlName === 'serviceType' && control?.errors?.['pattern'] && (control.dirty || control.touched)) {
      return `${label || 'Service Type Name'} may only contain letters, digits, spaces, hyphens, and underscores.`;
    }
    return getFormError(control, label);
  }

  private patchServiceTypeRowFromResponse(serviceTypeId: any, serverData: Record<string, unknown>): void {
    if (serviceTypeId == null || !serverData || typeof serverData !== 'object') {
      return;
    }
    const id = String(serviceTypeId);
    const idx = this.rowData.findIndex((r: any) => String(r?.serviceTypeId) === id);
    if (idx === -1) {
      return;
    }
    Object.assign(this.rowData[idx], serverData);
    this.superClass?.reload?.();
  }
}
