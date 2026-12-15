import { Component, OnDestroy, OnInit } from '@angular/core';
import { FormBuilder, FormGroup } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { NotifierService } from 'angular-notifier';
import { Subject } from 'rxjs';
import { takeUntil } from 'rxjs/operators';
import { formValidAndTouched as formValidAndTouchedUtil } from '../../utils/form.utils';
import { getFormError } from '../../shared/utils/form-error.util';
import { AppValidators } from '../../shared/validators/app.validators';
import { VALIDATION } from '../../shared/validators/validation.config';
import { AtsService } from 'src/app/services/AtsService';
import { AuthService } from 'src/app/services/auth.service';
import { LangService } from 'src/app/lang.service';

@Component({
  selector: 'app-create-audit',
  templateUrl: './create-audit.component.html',
  styleUrls: ['./create-audit.component.scss']
})
export class CreateAuditComponent extends AtsService implements OnInit, OnDestroy {

  searchEnquiry : string = ''
  p: number = 1;
  masterData: any;
  auditForm!: FormGroup;
  auditId !: string;
  editMode : boolean  = false;
  auditData: any = {};
  viewMode: boolean = false;
  addMode: boolean = false;
  langRoute: string = 'en';
  saving = false;

  private readonly destroy$ = new Subject<void>();

  constructor(
    private auth: AuthService,
    private fb: FormBuilder,
    private router: Router,
    private route: ActivatedRoute,
    private lang: LangService,
    private notifier: NotifierService
  ) {
    super();
    this.route.params.subscribe((params: any) => {
      const l = params['language'];
      if (l) this.lang.changeLang(l);
      if(params['auditId']){
        this.auditId = params['auditId'];
        if(this.auditId != "add" && !this.auditId.startsWith('v')){
          this.editMode = true;
        }
        else if(this.auditId.startsWith('v')){
          this.viewMode = true;
          this.auditId = (params['auditId'] as string).split("-")[1];
        }
        else if(this.auditId.startsWith("a")){
          this.addMode = true;
        }

      }
    });
  }

  ngOnInit(): void {
    this.auditForm = this.fb.group({
      auditId : [''],
      auditName : ['', [
        AppValidators.required(),
        AppValidators.maxLength(VALIDATION.LEN_200),
        AppValidators.pattern(VALIDATION.PATTERN_LABEL, VALIDATION.PATTERN_KEYS.LABEL)
      ]],
      auditBy : [null, AppValidators.required()],
      startDate : ['', [AppValidators.required(), AppValidators.dateFormatDdMmYyyy()]],
      endDate : ['', [
        AppValidators.required(),
        AppValidators.dateFormatDdMmYyyy(),
        AppValidators.endAfterOrEqualStart('startDate')
      ]],
      siteId : [null, AppValidators.required()],
      locationId : [null, AppValidators.required()],
      roomId : [null, AppValidators.required()],
    });

    this.auditForm.get('startDate')?.valueChanges
      .pipe(takeUntil(this.destroy$))
      .subscribe(() => {
        this.auditForm.get('endDate')?.updateValueAndValidity({ emitEvent: false });
      });

    this.langRoute = this.lang.getLanguage() || 'en';
    this.queryAssetMasterData();

    if (this.editMode || this.viewMode) {
      if (this.viewMode) {
        this.auditForm.disable();
      }
      this.queryAssetAudit(this.auditId);
    }
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  formValidAndTouched(controlName: string): boolean {
    return formValidAndTouchedUtil(this.auditForm, controlName);
  }

  getFieldError(controlName: string, fieldLabel: string): string {
    return getFormError(this.auditForm?.get(controlName) ?? null, fieldLabel);
  }

  get pageTitle(): string {
    if (this.viewMode) {
      return 'View audit';
    }
    if (this.editMode) {
      return 'Edit audit';
    }
    return 'Create audit';
  }

  get assetsInScopeCount(): number {
    return this.auditData?.assets?.length ?? 0;
  }

  trackByAssetId(_index: number, row: { assetId?: string }): string {
    return row?.assetId ?? String(_index);
  }

  public queryAssetMasterData(): void {
    this.auth.queryService("listValues", {}).then((data: any) => {
      this.masterData = data;
    }).catch(() => {
      this.notifier.notify('error', 'Could not load form options. Refresh the page or try again.');
    });
  }

  public queryAssetAudit(id : string): void {
    this.auth.queryService("assetAudit/"+id).then((data: any) => {
       this.auditData = data;
       this.auditForm.patchValue(data);
       this.auditForm.get('endDate')?.updateValueAndValidity({ emitEvent: false });
    }).catch(() => {
      this.notifier.notify('error', 'Could not load audit details.');
    });
  }

  onChange(content : string){

    if(content === "roomId"){
      this.filterApi();
      return;
    }

    const data = [this.auditForm.get(content)?.value];

    if(data){
      this.getByLocationType(content , data);
    }

  }

  getByLocationType(content ?: string , ids ?: Array<string>){
    this.auth.openSpinner();
    this.auth.createService(`getByLocationType/${content}` , ids).then((data:any)=>{

    if (data) {

      if(content === "siteId"){
        this.masterData.building = data.buildings;
        this.auditForm.get('locationId')?.patchValue(null);
        this.auditForm.get('locationId')?.reset();
      }
      else if(content === "locationId"){
        this.masterData.room = data.rooms;
        this.auditForm.get('roomId')?.patchValue(null);
        this.auditForm.get('roomId')?.reset();
      }

      this.filterApi();
    }

    this.auth.closeSpinner();

    }).catch(() => {
      this.auth.closeSpinner();
      this.notifier.notify('error', 'Could not update location lists.');
    });

  }


  filterApi(){
    let locationId =  this.auditForm.get('locationId')?.value;
    let siteId =  this.auditForm.get('siteId')?.value;
    let roomId =  this.auditForm.get('roomId')?.value;
      const data = {
        siteId : siteId === "" ? null : siteId,
        locationId : locationId === "" ? null : locationId ,
        roomId : roomId === "" ? null : roomId,
        onlyAssets : true
      }
      this.auth.createService(`getSummaryByfilters` , data).then((response:any)=>{
        this.auth.closeSpinner();
        if(response.assets){
          this.auditData.assets = [];
          this.auditData.assets = response.assets;
        }
      }).catch(() => {
        this.auth.closeSpinner();
        this.notifier.notify('error', 'Could not load assets for the selected scope.');
      });

  }

  saveAudit(){
    this.auditForm.markAllAsTouched();

    if (this.auditForm.invalid) {
      this.notifier.notify('error', 'Please fix the highlighted fields before saving.');
      return;
    }

    if (this.saving) {
      return;
    }

    if(!this.editMode){
      const {auditId , ...rest} = this.auditForm.getRawValue();
      this.save(rest);
    }
    else {
      this.update();
    }

  }

  save(data : any){
    this.saving = true;
    this.auth.openSpinner();
    this.auth.createService(`assetAudit` , data).then((response:any)=>{
      this.auth.closeSpinner();
      this.saving = false;
      if (response?.code === '0000') {
        this.notifier.notify('success', response?.message || 'Audit created successfully.');
        this.router.navigate([this.langRoute, 'home', 'asset-audit']);
      } else {
        this.notifier.notify('error', response?.message || 'Unable to create audit.');
      }
    }).catch(() => {
      this.auth.closeSpinner();
      this.saving = false;
      this.notifier.notify('error', 'Failed to create audit. Please try again.');
    });
  }

  update(){
    const value = this.auditForm.getRawValue();
    this.saving = true;
    this.auth.openSpinner();
    this.auth.updateService('assetAudit', value).then((response: any) => {
      this.auth.closeSpinner();
      this.saving = false;
      if (response?.code === '0000') {
        this.notifier.notify('success', response?.message || 'Audit updated successfully.');
        this.router.navigate([this.langRoute, 'home', 'asset-audit']);
      } else {
        this.notifier.notify('error', response?.message || 'Unable to update audit.');
      }
    }).catch(() => {
      this.auth.closeSpinner();
      this.saving = false;
      this.notifier.notify('error', 'Failed to update audit. Please try again.');
    });
  }


  cancelAudit(){
    this.auth.openSpinner();
    this.auth.createService(`cancelAudit` ,{
      auditId : this.auditForm.get('auditId')?.value ,
      auditStatus : "Cancelled"
    }).then((response:any)=>{
      this.auth.closeSpinner();
      if (response?.code === '0000') {
        this.notifier.notify('success', response?.message || 'Audit cancelled.');
        this.router.navigate([this.langRoute, 'home', 'asset-audit']);
      } else {
        this.notifier.notify('error', response?.message || 'Could not cancel this audit.');
      }
    }).catch(() => {
      this.auth.closeSpinner();
      this.notifier.notify('error', 'Failed to cancel audit. Please try again.');
    });
  }

}
