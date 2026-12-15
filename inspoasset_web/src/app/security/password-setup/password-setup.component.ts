import { LangService } from './../../lang.service';
import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { LocationStrategy } from "@angular/common";

@Component({
  selector: 'app-password-setup',
  templateUrl: './password-setup.component.html',
  styleUrls: ['./password-setup.component.scss']
})
export class PasswordSetupComponent implements OnInit {
  validation: any;
  validUser = false;
  resetFormFlag = true;
  signUpPage: any;
  token!: string;
  response!: { userType: any; };
  userId: any;
  showForm = false;
  userDetails: any = {};
  Model!: false;
  setPassword!: FormGroup;
  userTypeForm!: FormGroup;
  userData: any;
  username: any;
  passwordShownPwd = true;
  passwordShownCPwd = true;
  error!: string;

  oldNewSame: boolean = false;
  public show: boolean = false;
  public showCPass: boolean = false;

  pageRes: any = {};
  createLinkRes = false;
  langRoute: any;
  constructor(private fb: FormBuilder,
    private API: AuthService,
    private router: Router,
    private lang: LangService,
    private route: ActivatedRoute,
    private Location: LocationStrategy
  ) {
    history.pushState(null,window.location.href);
    this.Location.onPopState(() => {
      history.pushState(null,window.location.href);
    });

    this.route.params.subscribe((params:any) =>{
      let l = params["language"];
      lang.changeLang(l);
      this.langRoute = lang.getLanguage();
    })
   }

  ngOnInit() {

    this.formValidate();
    this.valuesGet();
    this.uTypeForm();

  }

  keyDown(e: any) {
    var e = window.event || e;
    var key = e.keyCode;
    //space pressed
    if (key == 32) { //space
      e.preventDefault();
    }

  }
  //  form validation
  formValidate(): FormGroup {

    return this.setPassword = this.fb.group({
      email: [null, Validators.required],
      pwd: ['', Validators.required],
      cpwd: ['', Validators.required]

    },
      {
        //validator: ConfirmedValidator('pwd', 'cpwd'),
      });
  }



  get f() {
    return this.setPassword.controls;
  }
  // path value get
  valuesGet() {
    this.route.queryParams.subscribe((pathValue:any) => {
      this.token = pathValue.jsr;
      if (pathValue.resetPassword === "true") {
        this.resetFormFlag = false;
      }
      if (this.token !== null || this.token !== 'undefined') {
        this.MassageValidate();
      }
    });
  }

  get sign2() {
    return this.setPassword.controls;
  }


  sendActivationLink(): void {
    const user = {
      firstName: this.pageRes.firstName,
      lastName: this.pageRes.lastName,
      email: this.pageRes.primaryEmail,
      username: this.pageRes.username,
      tokenFor: this.pageRes.tokenFor,
      userId: this.pageRes.userId
    };
    //  this.API.create('user/createtoken', user).subscribe(res => {
    //    if (res.code === '00000') {
    //     this.error = '';
    //     this.createLinkRes = true;
    //   } else {
    //     this.createLinkRes = false;
    //   }
    // });
  }

  MassageValidate() {
    const data: any = {};
    data.token = this.token;


    // this.API.create('user/validateToken', data).subscribe(res => {
    //    this.pageRes = res;
    //   if (res.code === '00000') {

    //       this.response = res;
    //       this.pageRes = res;
    //       this.userId = res.userId;
    //       this.username = res.username;
    //       this.setpassword.controls.email.patchValue(this.username);
    //       this.showForm = true;
    //       this.Model = false;
    //    } else if(res.code === '70002'){
    //     this.showForm = false;
    //     this.error="LINK_EXPIRED";

    //     //show link expired page
    //    } else if (res.code === '99999') {
    //     this.error="UNEXPECTED";
    //     this.showForm = false;

    //     //show unexpected error page
    //    } else if(res.code === '70001'){
    //     this.error="INVALID_LINK";
    //     this.showForm = false;

    //     //show invalid link error
    //    }else{
    //     this.error="UNEXPECTED";
    //     this.showForm = false;

    //      //show unexpected error page
    //    }
    //  });
  }

  passwordSetup() {


    const data: any = {};
    data.userId = this.userId;
    data.password = this.setPassword.value.pwd;
    //  this.API.create('user/setPassword', data).subscribe(res => {
    //        if (res.code === '00000') {
    //         Swal.fire({
    //           icon: "success",
    //           title: "Password created successfully, Please Login again",
    //           showConfirmButton: false,
    //           timer: 2000,
    //         });

    //           this.router.navigate(['login']);
    //       } else if (res.code === '99999') {

    //      }else if(res.code === '91234'){
    //       this.oldNewSame = true;
    //     }
    //   },err => {

    //    });
    // }
  }

  SetPasswordNewUser() {


    const data: any = {};
    data.userId = this.userId;
    data.password = this.setPassword.value.pwd;
    data.token = this.token;
    //  this.API.create('user/setPassword', data).subscribe(res => {
    //    if (res.code === '00000') {
    //     //this.API.stopLoader();

    //     let datas:any = {username:btoa(this.username), password:btoa(this.setpassword.value.pwd)}
    //     console.log( datas);

    //      this.API.login(datas).subscribe((loginRes) => {
    //        if (loginRes) {
    //         if (loginRes.code === '00000') {
    //           this.userId = loginRes.data.userId;
    //           localStorage.setItem('userId', this.userId);
    //           // this.cookieService.set('userId', this.userId);
    //           //  this.cookieService.set('sessionID', loginRes.data.sessionId);
    //           localStorage.setItem('sessionID', loginRes.data.sessionId);
    //           localStorage.setItem('token', loginRes.data.token);
    //           document.cookie = 'sessionID=' + loginRes.data.sessionId;
    //           const data: any = {};
    //           data.userId = this.userId;
    //           this.router.navigate(['userDetail'], { queryParams: data });
    //         }
    //       }
    //     });
    //   } else if (res.code === '99999') {
    //     /// this.API.stopLoader();
    //   }else if(res.code === '70001'){
    //     this.error="INVALID_LINK";
    //     this.showForm = false;
    //   }else if(res.code === '91234'){
    //     this.oldNewSame = true;
    //   }
    // },(err:any) => {

    //  });
  }

  uTypeForm(): FormGroup {
    return this.userTypeForm = this.fb.group({
      userType: ['', [Validators.required]]
    });
  }

  get myForm() {
    return this.userTypeForm.get('userType');
  }

  userType() {
    ////// console.log(this.response);
    // if (this.userTypeForm.valid){
    this.response.userType = this.userTypeForm.value.userType;
    // ////// console.log('User Type :' + this.response.userType);
    //  this.API.create('user/updateUserType' , this.response).subscribe(res => {
    //      ////// console.log('Api response' + res);
    //     this.router.navigate(['userDetail'], {queryParams : res});
    //   },err => {

    //    });
    // }
  }

  onReset() {

    this.setPassword.reset();
  }

}
