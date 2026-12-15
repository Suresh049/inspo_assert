import { Router } from '@angular/router';
import { ActivatedRoute } from '@angular/router';
import { AuthService } from './../../services/auth.service';
import { LangService } from '../../lang.service';
import { Component, OnInit } from '@angular/core';
import { Location } from '@angular/common';
import { UserService } from 'src/app/services/user.service';
import { FormBuilder, FormGroup } from '@angular/forms';
import { NotifierService } from 'angular-notifier';


@Component({
  selector: 'app-settings',
  templateUrl: './settings.component.html',
  styleUrls: ['./settings.component.scss']
})
export class SettingsComponent implements OnInit {
  private readonly notifier: NotifierService;

  url!:string;
  countryCode !: string;
  userPreferenceForm !: FormGroup;
  timeZones : Array<any> = [];
  userOptions : any;
  activeTab: string = 'general';
  langRoute: string = 'en';
  
  constructor(private lang: LangService,
    private notifierService: NotifierService, private auth :AuthService, private userService : UserService, private r: Router,
     private location: Location, private route: ActivatedRoute , private formbuilder : FormBuilder) {
    this.url = "#"+ r.routerState.snapshot.url;
    this.notifier = notifierService;
  }

  ngOnInit(): void {
    this.langRoute = this.lang.getLanguage();
    this.initializeForm()
    this.queryAssetMasterData();
    this.queryUserpreferenceData();
  }

  setActiveTab(tab: string): void {
    this.activeTab = tab;
  }

  initializeForm(){
    this.userPreferenceForm = this.formbuilder.group({
      preferenceId : [null],
      language : [null],
      dateFormat : [null],
      currency : [null],
      timeZone : [null],
    });
  }

  public queryAssetMasterData(): void {
    this.auth.queryService("timeZone", {}).then((data: any) => {
      console.log(data);
      this.timeZones = data;
    }).catch((err) => {
      console.log(err);
    });
  }

  public queryUserpreferenceData(): void {
    this.userService.findUserPreferenceByUserId().then((data: any) => {
      console.log(data);
      this.userPreferenceForm.patchValue(data.data);
      console.log(this.userPreferenceForm.getRawValue());
      this.userOptions = data.data;
    }).catch((err) => {
      console.log(err);
    });
  }

  onChange(val: any) {
    console.log(val);
    this.userService.findTimeZones(this.userPreferenceForm.get('country')?.value).then((data:any)=>{
      this.timeZones= data;
    }).catch(err=>{
      console.log(err);
    })
    // return;
    // if(this.url != null){
    //   let s = this.url.split("/");
    //   console.log(s);
    // }

    // this.auth.openSpinner();
    // this.auth.createService('userpreference', { language: val })
    //   .then((data: any) => {
    //     if(this.url != null){
    //       let s = this.url.split("/");
    //       console.log(s);
    //       let newURL='';
    //       s[1] = val;
    //       s.forEach(element => {
    //         newURL = newURL +"/"+ element;
    //       });
    //       window.location.href = window.location.origin+newURL;
    //     }
    //     this.auth.closeSpinner()
    //   })
    //   .catch((err) => {
    //     this.auth.closeSpinner()
    //     console.log(err)
    //   })
  }

  onSubmit(){
    this.userService.updatePreference(this.userPreferenceForm.getRawValue()).then((data : any)=>{
        if(data.code === "0000"){
          this.queryUserpreferenceData();
          this.userPreferenceForm.patchValue(data.data);
          console.log(data);
          this.notifier.notify('success', '' + data.message + '');
        }
        else{
          this.notifier.notify('error', '' + data.message + '');
        }
    });
  }


}
