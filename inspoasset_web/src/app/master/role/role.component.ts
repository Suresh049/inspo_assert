import { ActivatedRoute } from '@angular/router';
import { LangService } from './../../lang.service';
import { Component, OnInit } from '@angular/core';
import { Validators, FormBuilder, FormGroup, FormControl } from '@angular/forms';

import { HttpClient, HttpHeaders } from '@angular/common/http';

import { Router } from '@angular/router';
import { MasterScreen } from '../../../app/data/MasterScreen';
import { Permission } from '../../../app/data/Permission';
import { User } from '../../../app/data/user';
import { CurdlayoutComponent } from '../curdlayout/curdlayout.component';
import { AuthService } from '../../../app/services/auth.service';
import { ColumnConfig } from '../../../app/data/ColumnConfig';
import { NotifierService } from 'angular-notifier';
import { AppValidators } from '../../shared/validators/app.validators';
import { VALIDATION } from '../../shared/validators/validation.config';
import { getFormError } from '../../shared/utils/form-error.util';
import { CommonService } from '../../../app/services/common.service';



export class Screen {
  code(b: never, code: any): number {
    throw new Error('Method not implemented.');
  }

  screenId!: string;
  screenName!: string;
  screenDescription!: string;
  icon!: string;
  path!: string;
  createEnable!: boolean;
  updateEnable!: boolean;
  deleteEnable!: boolean;
  viewEnable!: boolean;
  screenOrder!: number;
  isChecked!: boolean;
}



@Component({
  selector: 'app-role',
  templateUrl: './role.component.html',
  styleUrls: ['./role.component.scss']
})
export class RoleComponent implements OnInit {

  searchText: any;
  createdOn:any

  public masterScreen: MasterScreen;
  public permission: Permission;
  public columnConfig: ColumnConfig[] = [];
  public rowData = [];
  public httpHeaders = new HttpHeaders();
  public roleForm!: FormGroup;
  public user = new User();
  public useDropdownActions = true;
  public username!: string;
  public roleId!: number;
  viewRow: any = null;
  viewRoleServices: string[] = [];
  public screensData: string[] = [];
  public screens: Screen[] = [];
  public screenMap!: Screen;
  readonly roleOptions: string[] = ['ADMIN', 'MANAGER', 'TECHNICIAN', 'QUALITY'];
  readonly descriptionMaxLength = VALIDATION.LEN_500;


  sortList = [];

  map:any = {};

  localeCompare= String;

  superClass!: CurdlayoutComponent;

  constructor(private formBuilder: FormBuilder,private lang: LangService, private route: ActivatedRoute, private http: HttpClient, private auth: AuthService, private notifier: NotifierService, private routes: Router, private commonService: CommonService) {
    this.masterScreen = new MasterScreen();
    this.permission = new Permission();

    this.route.params.subscribe((params:any) =>{
      let l = params["language"];
      lang.changeLang(l);
    })

    this.columnConfig = [
      { columnName: 'ROLES.R-100', columnKey: 'roleName', dataType: 'String' },
      { columnName: 'ROLES.R-101', columnKey: 'description', dataType: 'String' },
      { columnName: 'ROLES.R-103', columnKey: 'screens', dataType: 'String' },
    ];


    this.permission.create = false;
    this.permission.edit = true;
    this.permission.view = true;

    this.permission.delete = true;


    this.masterScreen.id = 'Role';
    this.masterScreen.name = 'Role Management';
    this.masterScreen.description = 'Define and manage roles and permissions.';
    this.masterScreen.size = 'md';
    this.masterScreen.permission = this.permission;
    this.masterScreen.columnConfig = this.columnConfig;



  }


  ngOnInit() {

    this.fromValidation();

    if (this.auth.get_loginstatus()) {
      let d = localStorage.getItem('astarax_user');
      if (d !== null) {
        var user = JSON.parse(d);
        this.username = user['email'];
        this.roleId = user['roleId'];
        if (this.roleId == 2) {
          this.permission.create = false;
        } else {
          this.permission.create = true;
        }
      }
    }

    this.queryScreens();
    // this.query(this.superClass);
    this.permission.edit = true;
    this.permission.view = true;
    this.permission.delete = true;
  }


  checkedList: Screen[] = [];
  isAllSelected: boolean = false;


  public fromValidation(): void {
    this.roleForm = this.formBuilder.group({
      roleId: [null],
      roleName: [null, [Validators.required]],
      description: [null, [AppValidators.maxLength(VALIDATION.LEN_500)]],
      screens: [null]
    });
  }


  onCheck(v: any, screen: Screen) {
    if (screen.isChecked) {
      this.checkedList.push(screen);
    } else {
      const index: number = this.checkedList.indexOf(screen);
      if (index !== -1) {
        this.checkedList.splice(index, 1);
      }
    }
    this.updateIsAllSelected();
  }

  toggleRow(screen: Screen) {
    screen.isChecked = !screen.isChecked;
    this.onCheck(screen.isChecked, screen);
  }

  onSelectAllChange() {
    this.screens.forEach(screen => {
      screen.isChecked = this.isAllSelected;
    });

    if (this.isAllSelected) {
      this.checkedList = [...this.screens];
    } else {
      this.checkedList = [];
    }
  }

  updateIsAllSelected() {
    this.isAllSelected = this.screens.length > 0 && this.screens.every(screen => screen.isChecked);
  }




  public query(superClass: any): void {
    this.superClass = superClass;
    this.auth.openSpinner();
    this.auth.queryService("roles", {}).then((data:any) => {

      this.rowData = data;
      this.rowData.sort((a: any,b: any) => b.roleId - a.roleId);
      let currentObject:any = this.superClass.class;
      this.rowData.forEach((e: any) => {
        if (Array.isArray(e.screens)) {
          const screenNames = e.screens
            .map((element: any) => {
              const screenId = element?.screenId;
              const fromMap = screenId != null ? currentObject?.map?.[screenId] : null;
              return fromMap || element?.screenName || '';
            })
            .filter((name: string) => !!name);
          e.screens = screenNames.join(', ');
        }
      });
      this.auth.closeSpinner();
      this.superClass.reload();
    }).catch((err) => {
        this.auth.closeSpinner();
      console.log(err);
    });

  }


  roleServices = [];
  getRoleService(roleId: any) {
    this.auth.queryService("roleServices/" + roleId, {}).then((data:any) => {
      this.roleServices = data;

    }).catch((err) => {
      console.log(err);
    });

  }


  public queryScreens(): void {
    this.auth.queryService("all/screens", {}).then((data:any) => {
      this.screens = data;
      // this.screens.sort((a: any,b: any) => a.createdOn - b.createdOn);


      this.screens.forEach((element: Screen) => {
        if ( this.map[element.screenId] === undefined) {
          this.map[element.screenId] = element.screenName;

        }

        // if ( this.screenMap['screenId'] === undefined) {
        //   this.screenMap.screenId = element.screenName;
        // }

        element.isChecked = false;
      });
      this.updateIsAllSelected();
    }).catch((err) => {
      console.log(err);
    });
  }



  checked(screenValue: any, screen: Screen) {
    if (screenValue.currentTarget.checked == true) {
      this.screensData.push(screen.screenId);
    } else if (screenValue.currentTarget.checked == false) {
      const index: number = this.screensData.indexOf(screen.screenId);
      if (index !== -1) {
        this.screensData.splice(index, 1);
      }
    }
  }



public save(form: any, e: any): void {
    if (form != null && form.valid) {
      if (e.class.checkedList.length === 0) {
        this.notifier.notify('error', 'Please select at least one screen.');
        return;
      }

      let pro = form.value;
      pro.roleName = (pro.roleName ?? '').toString().trim();
      pro.description = (pro.description ?? '').toString().trim();
      pro['createdBy'] = this.username;
      pro['screens'] = e.class.checkedList;


      this.auth.createService("role", pro).then((data: any) => {
        if (data && (data.code === '0000' || data.code === undefined)) {
          this.notifier.notify('success', data?.message || 'Role created successfully.');
          this.query(this.superClass);
          e.closeModal(data);
        } else {
          this.notifier.notify('error', data?.message || 'Unable to create role.');
        }
      }).catch((err) => {
        console.error('Role creation failed:', err);
        this.notifier.notify('error', 'Failed to create role.');
      });

    } else if (form != null) {
      // Mark all fields as touched to show validation errors
      Object.keys(form.controls).forEach(field => {
        const control = form.get(field);
        if (control instanceof FormControl) {
          control.markAsTouched({ onlySelf: true });
        }
      });
    }
}
  /**
    *
    * @param row
    *
    * @param form
    * @param e
    */
  public update(row: any, form: any, e: any): void {
    if (form != null && form.valid) {
      if (e.class.checkedList.length === 0) {
        this.notifier.notify('error', 'Please select at least one screen.');
        return;
      }
      const rawValue = typeof form.getRawValue === 'function' ? form.getRawValue() : form.value;
      const roleName = (rawValue?.['roleName'] ?? row?.roleName ?? '').toString().trim();
      const payload = {
        ...row,
        modifiedBy: this.username,
        roleName,
        description: (rawValue?.['description'] ?? '').toString().trim(),
        screens: e.class.checkedList
      };

      this.auth.updateService("role", payload).then((data:any) => {
        if (data && (data.code === '0000' || data.code === undefined)) {
          this.notifier.notify('success', data?.message || 'Role updated successfully.');
          this.query(this.superClass);
          e.closeModal(data);
        } else {
          const msg = data?.message;
          const text =
            typeof msg === 'string' && msg.trim() && msg !== 'Error'
              ? msg
              : data?.code
                ? `Unable to update role.`
                : 'Unable to update role.';
          this.notifier.notify('error', text);
        }
      }).catch((err) => {
        console.log(err);
        this.notifier.notify('error', 'Failed to update role.');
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


  public delete(row: any): void {
    this.auth.deleteService("role", row.roleId).then((data:any) => {
      if (data && (data.code === '0000' || data.code === undefined)) {
        this.notifier.notify('success', data?.message || 'Role deleted successfully.');
        this.query(this.superClass);
      } else {
        this.notifier.notify('error', data?.message || 'Unable to delete role.');
      }
    }).catch((err) => {
      console.log(err);
      this.notifier.notify('error', 'Failed to delete role.');
    });
  }










  /**
   *
   * @param row
   * @param form
   */
  public setData(row: any, form: any, e: any): void {
    this.viewRow = null;
    this.viewRoleServices = [];
    form.patchValue(row);
    form.get("roleName").disable();

    e.class.checkedList = [];

    this.auth.queryService("role/" + row.roleId, {}).then((data:any) => {
      let role = data;
      e.class.screens.forEach((a: Screen) => {
        a.isChecked = false;
      });

      e.class.screens.forEach((a: Screen) => {
        role.screens.forEach((b: Screen) => {
          if (a.screenId == b.screenId) {
            a.isChecked = true;
            e.class.checkedList.push(a);
          }
        });
      });
      e.class.updateIsAllSelected();
    }).catch((err) => {
      console.log(err);
    });
  }



  view(row: any, form: any) {
    this.masterScreen.size = this.getViewModalSize(row);
    this.viewRow = row;
    form.patchValue(row);
    const screenValue = row?.screens;
    if (Array.isArray(screenValue)) {
      this.viewRoleServices = screenValue
        .map((screen: any) => {
          const screenId = screen?.screenId;
          return this.map?.[screenId] || screen?.screenName || '';
        })
        .filter((name: string) => !!name)
        .filter((name: string, index: number, arr: string[]) => arr.indexOf(name) === index);
      return;
    }
    if (typeof screenValue === 'string') {
      this.viewRoleServices = screenValue
        .split(',')
        .map((value: string) => value.trim())
        .filter((name: string) => !!name)
        .filter((name: string, index: number, arr: string[]) => arr.indexOf(name) === index);
      return;
    }
    this.viewRoleServices = [];
  }




  // new(form: any, e:any) {
  //   //e.class.screens = [];
  // }

  generateRoleId(): string {
  return String(new Date().getTime());
}
new(form: any, e: any) {
  this.masterScreen.size = 'md';
  this.viewRow = null;
  this.viewRoleServices = [];
  e.class.screens.forEach((s: Screen) => s.isChecked = false);
  e.class.checkedList = [];
  e.class.isAllSelected = false;
  e.class.roleForm.patchValue({
    roleId: e.class.generateRoleId()
  });
}

private getViewModalSize(row: any): 'md' | 'lg' {
  const screenValue = row?.screens;
  let count = 0;
  if (Array.isArray(screenValue)) {
    count = screenValue.length;
  } else if (typeof screenValue === 'string') {
    count = screenValue.split(',').map((value: string) => value.trim()).filter((value: string) => !!value).length;
  }
  return count > 10 ? 'lg' : 'md';
}

isViewMode(): boolean {
  return this.commonService?.getScreenMode?.() === 'VIEW';
}

getError(controlName: string, label?: string): string {
  const control = this.roleForm.get(controlName);
  return getFormError(control, label);
}

getControlLength(controlName: string): number {
  const value = this.roleForm.get(controlName)?.value;
  return (value ?? '').toString().length;
}

getSelectedScreenCount(): number {
  return this.screens.filter((screen: Screen) => screen.isChecked).length;
}
}
