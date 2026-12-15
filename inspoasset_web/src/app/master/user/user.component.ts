import { ActivatedRoute } from '@angular/router';
import { LangService } from './../../lang.service';
import { ChangeDetectorRef, Component, OnInit,NgZone,ApplicationRef } from '@angular/core';
import { FormBuilder, FormControl, FormGroup, Validators, ValidationErrors, ValidatorFn, AbstractControl } from '@angular/forms';
import { Router } from '@angular/router';
import { NotifierService } from 'angular-notifier';
import { ColumnConfig } from '../../data/ColumnConfig';
import { MasterScreen } from '../../data/MasterScreen';
import { Permission } from '../../data/Permission';
import { User } from '../../data/user';
import { AuthService } from '../../services/auth.service';
import { CommonService } from '../../services/common.service';
import { CurdlayoutComponent, SingleSpaceValidator } from '../curdlayout/curdlayout.component';
import { getFormError } from '../../shared/utils/form-error.util';
import { VALIDATION } from '../../shared/validators/validation.config';


@Component({
  selector: 'app-user',
  templateUrl: './user.component.html',
  styleUrls: ['./user.component.scss']
})
export class UserComponent implements OnInit {
  public masterScreen: MasterScreen;
  public permission: Permission;
  public columnConfig: ColumnConfig[] = [];
  public rowData = [];
  public userForm!: FormGroup;
  public user = new User();
  public username!: string;
  private readonly notifier: NotifierService;
  exist:boolean = false;
  roles: any[] = [];
  public useDropdownActions = true;
  /** Current row when in view mode (for label-value display). */
  viewRow: any = null;
  text:any;
  gender: any;
  readonly namePattern = /^[a-zA-Z][a-zA-Z -]*[a-zA-Z]$|^[a-zA-Z]$/;
  readonly emailPattern = VALIDATION.PATTERN_EMAIL;
  readonly firstNameMaxLength = 50;
  readonly lastNameMaxLength = 50;
  readonly emailMaxLength = 150;
  readonly phoneMaxLength = 20;


  superClass!: CurdlayoutComponent;

  constructor(
    private formBuilder: FormBuilder,
    notifierService: NotifierService,
    private route: ActivatedRoute,
    private lang: LangService,
    private auth: AuthService,
    private commonService: CommonService,
    private routes: Router,
    private cdr: ChangeDetectorRef,
     private ngZone: NgZone,
     private appRef: ApplicationRef
  ) {
    this.notifier = notifierService;
console.log("Save funciton call 0");
    this.route.params.subscribe((params:any) =>{
      let l = params["language"];
      lang.changeLang(l);
    })
    this.masterScreen = new MasterScreen();
    this.permission = new Permission();
    this.columnConfig = [
      { columnName: 'MYPROFILE.MP-101',columnKey: 'userId',dataType: 'String' },
      { columnName: 'USER.U-100',columnKey: 'firstName',dataType: 'String' },
      { columnName: 'USER.U-103',columnKey: 'lastName',dataType: 'String' },
      { columnName: 'Email',columnKey: 'email',dataType: 'String' },
      { columnName: 'Phone No',columnKey: 'phoneNo',dataType: 'String' },
      { columnName: 'USER.U-117',columnKey: 'roleName',dataType: 'String' },
      { columnName: 'USER.U-119', columnKey: 'status', dataType: 'Status' },


    ];

    this.permission.create = true;
    this.permission.edit = true;
    this.permission.view = true;
    this.permission.delete = true;
    this.permission.uploadFile = true;
    this.permission.downloadFile = true;

    this.masterScreen.id = 'User';
    this.masterScreen.name = 'User Management';
    this.masterScreen.description = 'Manage user accounts, roles, and access.';
    this.masterScreen.permission = this.permission;
    this.masterScreen.columnConfig = this.columnConfig;
    this.masterScreen.size = "md"
    this.masterScreen.header = ["*FIRST NAME", "*LAST NAME", "*EMAIL ADDRESS", "*CONTACT NUMBER", "*ROLE", "*STATUS"];
  }
  roleId = null;
  roleName = null;

  // Add these properties
public totalRecords = 0;
public currentPage = 1;
public pageSize = 10;
public searchTerm = '';
private searchDebounce: any;

public query(superClass: any): void {
  this.superClass = superClass;
  this.loadPage(this.currentPage, this.pageSize, this.searchTerm);
}

public loadPage(page: number, size: number, search: string = ''): void {
  this.auth.openSpinner();
  const payload = { page: page - 1, size, search }; // Spring uses 0-based pages
  this.auth.createService("user/page", payload).then((data: any) => {
    this.auth.closeSpinner();
    this.rowData = data.content;
    this.totalRecords = data.totalElements;
    if (this.superClass) {
      this.superClass.config.totalItems = this.totalRecords;
    }
  }).catch((err: any) => {
    this.auth.closeSpinner();
    console.log(err);
  });
}

public onPageChange(page: number): void {
  this.currentPage = page;
  this.loadPage(page, this.pageSize, this.searchTerm);
}

public onSearch(term: string): void {
  this.searchTerm = term;
  this.currentPage = 1;
  clearTimeout(this.searchDebounce);
  this.searchDebounce = setTimeout(() => {
    this.loadPage(1, this.pageSize, term);
  }, 300);
}
  getError(controlName: string, label: string): string {
    const control = this.userForm.get(controlName);
    if ((controlName === 'firstName' || controlName === 'lastName') && control?.errors?.['pattern'] && (control.dirty || control.touched)) {
      return `${label} may only contain letters, internal spaces, and hyphens.`;
    }
    return getFormError(control, label);
  }

  ngOnInit() {
    this.fromValidation();
    this.queryRoles();
    let d :any = localStorage.getItem('astarax_user');
    var user = JSON.parse(d);
    if (this.auth.get_loginstatus()) {
      if (d !== null) {
        this.username = user['email'];
        this.roleId = user['roleId'];
      }
    }

  }

  public fromValidation(): void {
    this.userForm = this.formBuilder.group({
      userId: [null],
      orgId: [null],
      firstName: new FormControl('', [
        Validators.required,
        Validators.minLength(2),
        Validators.maxLength(50),
        Validators.pattern(this.namePattern),
        this.noWhitespaceValidator(),
      ]),
      lastName: new FormControl('', [
        Validators.required,
        Validators.minLength(1),
        Validators.maxLength(50),
        Validators.pattern(this.namePattern),
        this.noWhitespaceValidator(),
      ]),
      email: ['',[Validators.required, Validators.minLength(5), Validators.maxLength(150), Validators.pattern(this.emailPattern), SingleSpaceValidator.cannotContainSpace]],
      phoneNo: ['',[Validators.minLength(7), Validators.maxLength(20), Validators.pattern(VALIDATION.PATTERN_PHONE)]],
      roleId: [null,[Validators.required]],
      roleName: [null],
      status: ['Inactive', [Validators.required]],
      newUserValidate: [null],
    });
    this.userForm.patchValue({ status: 'Inactive' });
    // this.userForm.patchValue({status:"Inactive"});
    // this.userForm.get('status')?.disable();
  }

  // public query(superClass: any): void {
  //   this.superClass = superClass;

  //   this.auth.openSpinner();
  //   this.auth.queryService("users",{}).then((data: any) => {
  //     this.auth.closeSpinner();
  //     this.rowData = data;
  //   }).catch((err: any) => {
  //     this.auth.closeSpinner();
  //     console.log(err);
  //   });
  // }

  public uploadFile = async (file: File): Promise<void> => {
    this.auth.openSpinner();
    const supportedTypes: string[] = ["application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"];
    if (!supportedTypes.includes(file.type)) {
      this.notifier.notify("error", "upload only .xlsx file!");
      this.auth.closeSpinner();
      return;
    }
    try {
      const formData = new FormData();
      formData.append("file", file);
      const res: any = await this.auth.uploadAsset("userManagement/fileReader/0", formData);
      if (res?.code === "0000") {
        this.notifier.notify("success", res?.message || "File uploaded successfully.");
        this.query(this.superClass);
      } else {
        this.notifier.notify("error", res?.message || "Failed to upload file.");
      }
    } catch (err) {
      console.log(err);
      this.notifier.notify("error", "Failed to upload file.");
    } finally {
      this.auth.closeSpinner();
    }
  }

  public save(form: any, e: any): void {
      this.logFormValidationState(form, 'save');
      console.log("Save funciton call 1");
    if (form == null) {
      console.log("Form is Empty")
      return;
    }
      console.log("Save funciton call 2");
    if (form.valid) {
      console.log("Save funciton call 3");
      const raw = form.getRawValue ? form.getRawValue() : form.value;
      const pro = { ...raw };
      pro.firstName = (pro.firstName ?? '').toString().trim();
      pro.lastName = (pro.lastName ?? '').toString().trim();
      pro.email = (pro.email ?? '').toString().trim();
      const phoneTrimmed = (pro.phoneNo ?? '').toString().trim();
      pro.phoneNo = phoneTrimmed === '' ? null : phoneTrimmed;
      if (pro.status == null || pro.status === '') pro.status = 'Inactive';
      const d: any = localStorage.getItem('astarax_user');
      const user = d ? JSON.parse(d) : {};
      pro['mobileChannel'] = false;
      pro['orgId'] = user['orgId'];
      this.auth.createService("user", pro).then((data: any) => {
        if (data && (data.code === '0000' || data.code === undefined)) {
          this.notifier.notify('success', data?.message || 'User created successfully.');
          this.query(this.superClass);
          e.closeModal(data);
        } else {
          this.notifier.notify('error', data?.message || 'Unable to create user.');
        }
      }).catch((err: any) => {
        console.log(err);
        this.notifier.notify('error', 'Failed to create user.');
      });
    } else {
      form.markAllAsTouched();
      this.cdr.detectChanges();
    }
      console.log("Save funciton call 4");

  }


  public update(row: any, form: any, e: any): void {
    this.logFormValidationState(form, 'update');
    if (form == null) return;
    if (form.valid) {
      const raw = form.getRawValue ? form.getRawValue() : form.value;
      row.firstName = (raw['firstName'] ?? '').toString().trim();
      row.lastName = (raw['lastName'] ?? '').toString().trim();
      row.email = (raw['email'] ?? '').toString().trim();
      const phoneTrimmed = (raw['phoneNo'] ?? '').toString().trim();
      row.phoneNo = phoneTrimmed === '' ? null : phoneTrimmed;
      row.roleId = raw['roleId'];
      row.status = raw['status'] ?? 'Inactive';
      this.auth.updateService("user", row).then((data: any) => {
        if (data && (data.code === '0000' || data.code === undefined)) {
          this.notifier.notify('success', data?.message || 'User updated successfully.');
          if (data?.code === '0000' && data?.data != null) {
            this.patchUserRowFromResponse(row?.userId, data.data);
          } else {
            this.query(this.superClass);
          }
          e.closeModal(data);
        } else {
          this.notifier.notify('error', data?.message || 'Unable to update user.');
        }
      }).catch((err: any) => {
        console.log(err);
        this.notifier.notify('error', 'Failed to update user.');
      });
    } else {
      form.markAllAsTouched();
      this.cdr.detectChanges();
    }
  }

  private logFormValidationState(form: any, action: string): void {
    if (!form) {
      console.log(`[${action}] Form is null/undefined`);
      return;
    }

    const controls = form.controls || {};
    const validationSummary = Object.keys(controls).map((key: string) => {
      const control = controls[key];
      return {
        field: key,
        status: control?.valid ? 'PASS' : 'FAIL',
        errors: control?.errors || null,
        value: control?.value
      };
    });

    console.log(`[${action}] form.valid:`, form.valid);
    console.log(`[${action}] field validation summary:`, validationSummary);
  }
  public delete(row: any): void {
    this.auth.deleteService("user",row.userId).then((data: any) => {
      let d = data;
      if (d.code == "0000") {
        this.notifier.notify('success', d?.message || 'User deleted successfully.');
        this.query(this.superClass);
      } else {
        this.notifier.notify('error','Unable to delete this record, Please contact Support Team');
      }
    }).catch((err: any) => {
      console.log(err);
      this.notifier.notify('error', 'Failed to delete user.');
    });
  }


public setData(row: any, form: any, e: any): void {
  this.viewRow = null;
  form.patchValue(row);
  form.get('email')?.disable();
  form.get('status')?.enable();
}
  view(row: any,form: any) {
    this.viewRow = row;
    form.patchValue(row);

  }

  new(form: any) {
    this.viewRow = null;
    form.patchValue({status:"Inactive"});
    form.get('status')?.enable();
    // this.queryRoles();
  }

 public queryRoles(): void {
  this.auth.queryService("roles", {}).then((data: any) => {
    this.roles = [...data];
    console.log('Roles loaded:', this.roles);
  }).catch((err) => {
    console.log(err);
  });
}

  noWhitespaceValidator(): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      const isWhitespace = (control.value || '').trim().length === 0;
      return isWhitespace ? { whitespace: true } : null;
    };
  }

  onEmailKeypress(event: KeyboardEvent): boolean {
    if (event.key.length === 1 && !/[a-zA-Z0-9._%+\-@]/.test(event.key)) {
      event.preventDefault();
      return false;
    }
    return true;
  }

  onEmailInput(): void {
    const control = this.userForm.get('email');
    if (!control) return;
    const current = (control.value ?? '').toString();
    const sanitized = current.replace(/\s/g, '');
    if (sanitized !== current) {
      control.setValue(sanitized, { emitEvent: false });
    }
  }

  onPhoneKeypress(event: KeyboardEvent): boolean {
    if (event.key.length === 1 && !/[0-9+\-() ]/.test(event.key)) {
      event.preventDefault();
      return false;
    }
    return true;
  }

  onPhoneInput(): void {
    const control = this.userForm.get('phoneNo');
    if (!control) return;
    const current = (control.value ?? '').toString();
    const sanitized = current.replace(/[^0-9+\-() ]/g, '');
    if (sanitized !== current) {
      control.setValue(sanitized, { emitEvent: false });
    }
  }

  getControlLength(controlName: string): number {
    const value = this.userForm.get(controlName)?.value;
    return (value ?? '').toString().length;
  }

  /** Whether the modal is in view-only mode (show label-value, no inputs). */
  isViewMode(): boolean {
    return this.commonService?.getScreenMode?.() === 'VIEW';
  }


saveHandler = (form: any, e: any): void => this.save(form, e);
updateHandler = (row: any, form: any, e: any): void => this.update(row, form, e);
deleteHandler = (row: any): void => this.delete(row);
queryHandler = (superClass: any): void => this.query(superClass);
viewHandler = (row: any, form: any): void => this.view(row, form);

setDataHandler = async (row: any, form: any, e: any): Promise<void> => {
  await this.queryRoles();

  setTimeout(() => {
    form.patchValue(row);
    form.get('email')?.disable();
    form.get('status')?.enable();
    this.appRef.tick();
  }, 50);
};
newHandler = async (form: any): Promise<void> => {

  this.roles = [];

  form.patchValue({ status: 'Inactive' });
  form.get('status')?.enable();
  form.get('email')?.enable();


  const data: any = await this.auth.queryService("roles", {});
  this.roles = [...data];
  console.log('Roles loaded:', this.roles);
};

  private patchUserRowFromResponse(userId: any, serverData: Record<string, unknown>): void {
    if (userId == null || !serverData || typeof serverData !== 'object') {
      return;
    }
    const id = String(userId);
    const idx = this.rowData.findIndex((r: any) => String(r?.userId) === id);
    if (idx === -1) {
      return;
    }
    Object.assign(this.rowData[idx], serverData);
  }
}



