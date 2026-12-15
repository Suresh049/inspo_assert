import { ActivatedRoute } from '@angular/router';
import { LangService } from './../../lang.service';
import { ChangeDetectorRef, Component, OnInit } from '@angular/core';
import { Validators, FormBuilder, FormGroup } from '@angular/forms';
import { NotifierService } from 'angular-notifier';
import { Router } from '@angular/router';
import { User } from '../../data/user';
import { CurdlayoutComponent, SingleSpaceValidator } from '../../../app/master/curdlayout/curdlayout.component';
import { AuthService } from '../../services/auth.service';
import { CommonService } from '../../services/common.service';
import { ColumnConfig } from '../../data/ColumnConfig';
import { MasterScreen } from '../../data/MasterScreen';
import { Permission } from '../../data/Permission';
import { Country, District, State } from '../../master/state/state.component';
import { AppValidators } from '../../shared/validators/app.validators';
import { VALIDATION } from '../../shared/validators/validation.config';
import { getFormError } from '../../shared/utils/form-error.util';


@Component({
  selector: 'app-territory',
  templateUrl: './territory.component.html',
  styleUrls: ['./territory.component.css']
})
export class TerritoryComponent implements OnInit {

  public masterscreen: MasterScreen | undefined;
  public permission: Permission;
  public columnConfig: ColumnConfig[] = [];
  public rowdata = [];
  public TerritoryForm!: FormGroup;
  public useDropdownActions = true;
  public user = new User();
  public username: string | undefined;
  superclass: CurdlayoutComponent | undefined;
  private readonly notifier: NotifierService;

  countrys: Country[] = [];
  states: State[] = [];
  citys: District[] = [];
  masterScreen: MasterScreen;
  superClass: any;
  rowData: any;
  Countries: any;
  City: any[] = [];
  Territory: any;
  District: any;
  /** Current row when in view mode (for label-value display). */
  viewRow: any = null;

  constructor(
    private formBuilder: FormBuilder,
    private lang: LangService,
    private route: ActivatedRoute,
    notifierservice: NotifierService,
    private auth: AuthService,
    private commonService: CommonService,
    private routes: Router,
    private cdr: ChangeDetectorRef
  ) {
    this.notifier = notifierservice;
    this.route.params.subscribe((params:any) =>{
      let l = params["language"];
      lang.changeLang(l);
    })

    this.masterScreen = new MasterScreen();
    this.permission = new Permission();
    this.columnConfig = [
      { columnName: 'Id', columnKey: 'id', dataType: 'String' },
      { columnName: 'Territory Code', columnKey: 'territoryCode', dataType: 'String' },
      { columnName: 'Territory Name', columnKey: 'territoryName', dataType: 'String' },
      { columnName: 'ADMIN.A-102', columnKey: 'cityCode', dataType: 'String' },
      { columnName: 'CMO.C-148', columnKey: 'stateCode', dataType: 'String' },
      { columnName: 'CMO.C-147', columnKey: 'countryCode', dataType: 'String' },
    ];
    this.permission.create = true;
    this.permission.edit = true;
    this.permission.view = true;
    this.permission.delete = true;
        this.permission.uploadFile = true;
    this.permission.downloadFile = true;

    this.masterScreen.id = 'Territory';
    this.masterScreen.name = 'Territory';
    this.masterScreen.description = 'Territory';
    this.masterScreen.permission = this.permission;
    this.masterScreen.columnConfig = this.columnConfig;
    this.masterScreen.header = ["*TERRITORY CODE", "*TERRITORY NAME", "*COUNTRY CODE", "*STATE CODE", "*CITY CODE"];
  }
  roleId = null;

  ngOnInit() {
    this.fromValidation();
    if (this.auth.get_loginstatus()) {
      let d = localStorage.getItem('astarax_user');
      if (d !== null) {
        var user = JSON.parse(d);
        this.username = user['email'];
        this.roleId = user['roleId'];
      }
    }
    this.queryCountry();
    this.getCityDistrict();

  }


  readonly territoryNameMaxLength = VALIDATION.LEN_100;

  public fromValidation(): void {
    this.TerritoryForm = this.formBuilder.group({
      territoryCode: [
        '',
        [
          Validators.required,
          Validators.minLength(2),
          Validators.maxLength(10),
          Validators.pattern(/^[a-zA-Z0-9-]+$/),
          SingleSpaceValidator.cannotContainSpace
        ]
      ],
      territoryName: [
        '',
        [
          AppValidators.required(),
          AppValidators.minLength(VALIDATION.LEN_2),
          AppValidators.maxLength(VALIDATION.LEN_100),
          AppValidators.noLeadingTrailingSpaces(),
          AppValidators.pattern(VALIDATION.PATTERN_ALPHA_NUM_SPACE, VALIDATION.PATTERN_KEYS.ALPHA_NUM_SPACE)
        ]
      ],
      cityCode: [null, Validators.required],
      stateCode: [null, Validators.required],
      countryCode: [null, Validators.required],
    });
  }

  saveHandler = (form: any, e: any): void => this.save(form, e);
  updateHandler = (row: any, form: any, e: any): void => this.update(row, form, e);

  getError(controlName: string, label: string): string {
    return getFormError(this.TerritoryForm.get(controlName), label);
  }

  onTerritoryCodeInput(): void {
    const control = this.TerritoryForm.get('territoryCode');
    if (control && typeof control.value === 'string') {
      const upper = control.value.toUpperCase();
      if (upper !== control.value) control.setValue(upper, { emitEvent: false });
    }
  }

  onTerritoryNameKeypress(event: KeyboardEvent): boolean {
    if (event.key.length === 1 && !/[a-zA-Z0-9 ]/.test(event.key)) {
      event.preventDefault();
      return false;
    }
    return true;
  }

  onTerritoryNamePaste(event: ClipboardEvent): void {
    const data = (event.clipboardData?.getData('text') ?? '').replace(/[^a-zA-Z0-9 ]/g, '');
    event.preventDefault();
    const target = event.target as HTMLInputElement;
    if (target) {
      const start = target.selectionStart ?? 0;
      const end = target.selectionEnd ?? 0;
      const current = (this.TerritoryForm.get('territoryName')?.value ?? '') as string;
      const next = current.slice(0, start) + data + current.slice(end);
      this.TerritoryForm.get('territoryName')?.setValue(next.slice(0, this.territoryNameMaxLength), { emitEvent: true });
    }
  }
  public query(superClass: any): void {
    this.superClass = superClass;
    this.auth.queryService("territories", {}).then((data:any) => {
      this.rowData = data;
      this.superClass?.reload();
    }).catch((err) => {
      console.log(err);
    });
  }

  public queryCountry(): void {
    this.auth.queryService("countries", {}).then((data:any) => {
      this.Countries = data;
    }).catch((err) => {
      console.log(err);
    });
  }
  TempCountryCode : any = null;
  getStates(event: Event) {
    let countryCode = (<HTMLInputElement>event.target).value;
    this.states = []
    if(this.TempCountryCode!=null){
      countryCode = this.TempCountryCode.value;
    }
    this.auth.queryService("state/country/" + countryCode, {}).then((data:any) => {
      this.states = data;
    }).catch((err) => {
      console.log(err);
    });

  }

  TempStateCode : any = null;
  getDistrict(event: any) {
    let stateCode = (<HTMLInputElement>event.target).value;
    this.District = [];
    if(this.TempStateCode!=null){
      stateCode = this.TempStateCode.value;
    }

    this.auth.queryService("city/state/" + stateCode, {}).then((data:any) => {
     this.District = data;
   }).catch((err) => {
     console.log(err);
   });

 }


  // public getDistrict(event: Event) {
  //   let stateCode = (<HTMLInputElement>event.target).value;
  //   this.District = []
  //   this.auth.queryService("city/state/" + stateCode, {}).then((data:any) => {
  //     this.District = data;
  //   }).catch((err) => {
  //     console.log(err);
  //   });

  // }

  public getCityDistrict(): void  {

    // let districtcode = (<HTMLInputElement>event.target).value;
    this.auth.queryService("cities/",{}).then((data:any) => {
      this.City = data;
    });
   }

  // public getCity(event: Event): void  {
  //   let districtcode = (<HTMLInputElement>event.target).value;
  //   this.District = []
  //   this.auth.queryService("citys" + "TCY", {}).then((data:any) => {
  //     this.City = data;
  //   }).catch((err) => {
  //     console.log(err);
  //   });

  // }



  public save(form: any, e: any): void {
    if (form == null) return;
    if (form.valid) {
      const value = form.value;
      const pro = { ...value };
      pro.territoryName = (value['territoryName'] ?? '').toString().trim();
      pro['createdBy'] = this.username;
      pro['territoryCode'] = (value['territoryCode'] ?? '').toString().toUpperCase();
      this.auth.createService("territory", pro).then((data: any) => {
        if (data && (data.code === '0000' || data.code === undefined)) {
          this.notifier.notify('success', data?.message || 'Territory created successfully.');
          this.query(this.superClass);
          e.closeModal(data);
        } else {
          this.notifier.notify('error', data?.message || 'Unable to create territory.');
        }
      }).catch((err: any) => {
        console.log(err);
        this.notifier.notify('error', 'Failed to create territory.');
      });
    } else {
      form.markAllAsTouched();
      this.cdr.detectChanges();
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
    if (form == null) return;
    if (form.valid) {
      const raw = form.getRawValue ? form.getRawValue() : form.value;
      row.territoryCode = raw['territoryCode'];
      row.territoryName = (raw['territoryName'] ?? '').toString().trim();
      row.countryCode = raw['countryCode'];
      row.stateCode = raw['stateCode'];
      row.cityCode = raw['cityCode'];
      form.value['modifiedBy'] = this.username;
      row.modifiedBy = form.value['modifiedBy'];
      this.auth.updateService("territory", row).then((data: any) => {
        if (data && (data.code === '0000' || data.code === undefined)) {
          this.notifier.notify('success', data?.message || 'Territory updated successfully.');
          this.query(this.superClass);
          e.closeModal(data);
        } else {
          this.notifier.notify('error', data?.message || 'Unable to update territory.');
        }
      }).catch((err) => {
        console.log(err);
        this.notifier.notify('error', 'Failed to update territory.');
      });
    } else {
      form.markAllAsTouched();
      this.cdr.detectChanges();
    }
  }



  public delete(row: any): void {
    this.auth.deleteService("territory", row.id).then((data:any) => {
      let d = data;
      if (d && (d.code == "0000" || d.code === undefined)) {
        this.notifier.notify('success', d?.message || 'Territory deleted successfully.');
        this.query(this.superClass);
      }
      else {
        this.notifier.notify('error', d?.message || 'Unable to delete this territory, please contact support team');
      }
    }).catch((err) => {
      console.log(err);
      this.notifier.notify('error', 'Failed to delete territory.');
    });
  }
  /** Whether the modal is in view-only mode (show label-value, no inputs). */
  isViewMode(): boolean {
    return this.commonService?.getScreenMode?.() === 'VIEW';
  }

  /**
   * @param row
   * @param form
   */
  public setData(row: any, form: any, cls?: any): void {
    this.viewRow = null;
    form.patchValue(row);
    form.get("territoryCode").disable();
    var element: any = document.getElementById('Country Code');
    if (element) {
      var event = new Event('change');
      element.dispatchEvent(event);
    }
  }

  view(row: any, form: any) {
    this.viewRow = row;
    form.patchValue(row);
  }

  new(form: any) {
    this.viewRow = null;
  }
}
