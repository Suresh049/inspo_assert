import { Component } from '@angular/core';
import { FormBuilder, FormControl, FormGroup, Validators } from '@angular/forms';
import { CurdlayoutComponent, SingleSpaceValidator } from '../curdlayout/curdlayout.component';
import { NotifierService } from 'angular-notifier';
import { LangService } from 'src/app/lang.service';
import { ActivatedRoute, Router } from '@angular/router';
import { AuthService } from 'src/app/services/auth.service';
import { ColumnConfig } from 'src/app/data/ColumnConfig';
import { Permission } from 'src/app/data/Permission';
import { MasterScreen } from 'src/app/data/MasterScreen';
import { User } from 'src/app/data/user';

@Component({
  selector: 'app-time-zone',
  templateUrl: './time-zone.component.html',
  styleUrls: ['./time-zone.component.scss']
})
export class TimeZoneComponent {
  public masterScreen: MasterScreen;
  public permission: Permission;
  public columnConfig  :ColumnConfig[] = [];
  public rowData = [];
  public timeZoneForm!: FormGroup;
  public user = new User();
  public username!: string;

  superClass!: CurdlayoutComponent;

  constructor(private formBuilder: FormBuilder,private notify: NotifierService, private lang: LangService, private route: ActivatedRoute, private auth: AuthService, private routes: Router) {
     this.route.params.subscribe((params:any)=>{
      let l = params["language"];
      lang.changeLang(l);
    })

    this.masterScreen = new MasterScreen();
    this.permission = new Permission();
    this.columnConfig = [
      { columnName: 'Id', columnKey: 'timeZoneId', dataType: 'String' },
      { columnName: 'TIMEZONE.T-100', columnKey: 'timeZoneCode', dataType: 'String' },
      { columnName: 'TIMEZONE.T-103', columnKey: 'timeZoneName', dataType: 'String' },
    ];

    this.permission.create = true;
    this.permission.edit = true;
    this.permission.view = true;
    this.permission.delete = true;
    this.permission.uploadFile = true;
    this.permission.downloadFile = true;

    this.masterScreen.id = 'TimeZone';
    this.masterScreen.name = 'TIMEZONE.T-109';
    this.masterScreen.description = 'Time Zone';
    this.masterScreen.permission = this.permission;
    this.masterScreen.columnConfig = this.columnConfig;
    this.masterScreen.header = ['timeZoneCode' , 'timeZoneName'];
  }
  roleId = null;

  ngOnInit() {
    this.fromValidation();
    if (this.auth.get_loginstatus()) {
      let d = localStorage.getItem('user');
      if(d !== null){
        var user = JSON.parse(d);
        this.username = user['email'];
        this.roleId = user['roleId'];
      }
    }
  }


  public uploadFile = async (file: File): Promise<void> => {
    this.auth.openSpinner();
    const supportedTypes: string[] = ["application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"];
    if (!supportedTypes.includes(file.type)) {
      this.notify.notify("error", "upload only .xlsx file!");
      this.auth.closeSpinner();
      return;
    }
    try {
      const formData = new FormData();
      formData.append("file", file);
      const res: any = await this.auth.uploadAsset("timeZone/fileReader/0", formData);
      if (res?.code === "0000") {
        this.notify.notify("success", res?.message || "File uploaded successfully.");
        this.query();
      } else {
        this.notify.notify("error", res?.message || "Failed to upload file.");
      }
    } catch (err) {
      console.log(err);
      this.notify.notify("error", "Failed to upload file.");
    } finally {
      this.auth.closeSpinner();
    }
  }


  public fromValidation(): void {
    this.timeZoneForm = this.formBuilder.group({
      timeZoneCode: ['', [Validators.required, SingleSpaceValidator.cannotContainSpace]],
      timeZoneName: ['',[Validators.required]],
    });
  }

  public query(superClass :any =  this.superClass): void {
    this.superClass = superClass;
    this.auth.queryService("timeZone", {}).then((data:any) => {
      this.rowData = data;
     }).catch((err) => {
      console.log(err);
    });
  }


  public save(form:any, e:any): void {

    let pro = form.value;
    let value: string = form.value['timeZoneName'];
      pro.timeZoneName = value.trim();
    if (form != null && form.valid) {

      pro['createdBy'] = this.username;
      pro['timeZoneCode'] = form.value.timeZoneCode;

      this.auth.createService("timeZone", pro).then((data:any) => {
        if (data && (data.code === '0000' || data.code === undefined)) {
          this.notify.notify('success', data?.message || 'Time zone created successfully.');
          this.query(this.superClass);
          e.closeModal(data);
        } else {
          this.notify.notify('error', data?.message || 'Unable to create time zone.');
        }
      }).catch((err) => {
        console.log(err);
        this.notify.notify('error', 'Failed to create time zone.');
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
    *
    * @param row
    *
    * @param form
    * @param e
    */
  public update(row:any, form:any, e:any): void {

    let value: string = form.value['timeZoneName'];
    row.timeZoneName = value.trim();
    if (form != null && form.valid) {

      form.value['modifiedBy'] = this.username;
      row.modifiedBy = form.value['modifiedBy'];
      this.auth.updateService("timeZone", row).then((data:any) => {
        if (data && (data.code === '0000' || data.code === undefined)) {
          this.notify.notify('success', data?.message || 'Time zone updated successfully.');
          this.query(this.superClass);
          e.closeModal(data);
        } else {
          this.notify.notify('error', data?.message || 'Unable to update time zone.');
        }
      }).catch((err) => {
        console.log(err);
        this.notify.notify('error', 'Failed to update time zone.');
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

  public delete(row:any): void {
    this.auth.deleteService("timeZone", row.id).then((data:any) => {
      let d = data;
      console.log(d);
      if (d.code == "0000") {
        this.notify.notify('success', d?.message || 'Time zone deleted successfully.');
        this.query(this.superClass);
      }
      else if (d.code == "2222") {
        this.notify.notify('error', 'Unable to delete this Country which is used active State or Region list');
      } else {
        this.notify.notify('error', 'Unable to delete this Country, Please contact Support Team');
      }
    }).catch((err) => {
      console.log(err);
      this.notify.notify('error', 'Failed to delete time zone.');
    });
  }
  /**
   *
   * @param row
   * @param form
   */
  public setData(row:any, form:any): void {
    form.patchValue(row);
    form.get("timeZoneCode").disable();
  }

  view(row:any, form:any) {
    form.patchValue(row);
  }

  new(form:any) {
  }
}
