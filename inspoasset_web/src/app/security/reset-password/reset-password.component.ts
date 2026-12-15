import { LangService } from './../../lang.service';
import { Component, ElementRef, OnInit, ViewChild } from '@angular/core';
import { AbstractControl, FormBuilder, FormControl, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { NotifierService } from 'angular-notifier';
import { AuthService } from '../../services/auth.service';
import { LocationStrategy } from "@angular/common";

@Component({
  selector: 'app-reset-password',
  templateUrl: './reset-password.component.html',
  styleUrls: ['./reset-password.component.scss']
})
export class ResetPasswordComponent implements OnInit {

  @ViewChild('search') search!: ElementRef;


  public isTextFieldType: boolean = false;
  public isTextFieldType2: boolean = false;


  createPassForm: any;
  submitFlag = false;
  passwordIsValid = false;
  private readonly notifier: NotifierService;

  show = false;
  password: any;
  langRoute: any;
  token!: string;

  /**
   *
   * @param formBuilder
   * @param router
   * @param activeRoute
   * @param auth
   * @param routes
   * @param notifierService
   */
  constructor(private formBuilder: FormBuilder,private route: ActivatedRoute, elementRef: ElementRef, private lang: LangService, private router: Router, private activeRoute: ActivatedRoute, private auth: AuthService, private routes: Router, notifierService: NotifierService, private Location: LocationStrategy) {
    this.notifier = notifierService;
    this.route.params.subscribe((params:any) =>{
      let l = params["language"];
      lang.changeLang(l);
      this.langRoute = lang.getLanguage();
    })

    history.pushState(null,window.location.href);
    this.Location.onPopState(() => {
      history.pushState(null,window.location.href);
    });
    activeRoute.queryParams
      .subscribe((params:any) => {
        console.log(params)
        this.token = params.token;
      });




  }


  /**
   *
   *
   *
   */
  ngOnInit(): void {
    this.createPassForm = this.formBuilder.group({
      token: [null],
      confPassword: [
        null,
        [
          Validators.required,
          Validators.pattern(
            /^(?=.*[A-Z])(?=.*[a-z])(?=.*[0-9])(?=.*[!@#\$%\^&\*])(?=.{8,})/
          ),
          Validators.minLength(8),
        ],
      ],
      newPassword: [
        null,
        [
          Validators.required,
          Validators.pattern(
            /^(?=.*[A-Z])(?=.*[a-z])(?=.*[0-9])(?=.*[!@#\$%\^&\*])(?=.{8,})/
          ),
          Validators.minLength(8),
        ],
      ],
    })

    this.createPassForm.patchValue({ token: this.token })

    this.validateToken();

    this.password = "password";
  }

  public ngAfterContentInit() {
    setTimeout(() => {
      this.search.nativeElement.focus();
    }, 0);
  }


  onClickNewPass() {
    if (this.password === "password") {
      this.password = "text";
      this.show = true;
    } else {
      this.password = "password";
      this.show = false;
    }
  }

  get f() {
    return this.createPassForm.controls;
  }



  /**
   *
   *
   * Submit Form
   *
   */
  resetFormData() {
    this.submitFlag = true;
    var passCreateForm = this.createPassForm;


    //savePassword

    if (this.createPassForm.valid) {
      this.auth.openSpinner();
      this.auth.savePassword(this.createPassForm.value).then((data:any) => {
        this.auth.closeSpinner();
        let response = data;
        if (response.code === '0000') {
          localStorage.removeItem('asatrax_token');
          localStorage.removeItem('astarax_user');
          localStorage.removeItem('asatrax_role');
          this.auth.set_loginstatus(false);
          const lang = this.lang.getLanguage() || this.langRoute || 'en';
          this.router.navigate(['/' + lang + '/login']);
        } else if (response.code === '3333') {
          this.notifier.notify('error', response.message);

        } else if (response.code === '1111') {

          this.router.navigate(["/resendActivation", { token: this.token }]);
        }
      }
      ).catch((err) => {
        this.auth.closeSpinner();
        this.notifier.notify('error', 'Sorry, System not able to reset your password');
        // console.log(err);
      });
    } else if (this.createPassForm != null) {
      Object.keys(this.createPassForm.controls).forEach(field => {
        const control = this.createPassForm.get(field);
        if (control instanceof FormControl) {
          control.markAsTouched({ onlySelf: true });
        }
      });
    }else{
      this.notifier.notify('error', "ERROR");
    }
  }


  /**ƒ
   *
   * Validate the token which is coming from the email.
   *
   * If token valid - then navigate to reset_password page
   *
   * If token Invalid - then navigate to login page
   *
   *  -----> /validate_reset_password_token
   */
  private validateToken() {

    this.auth.openSpinner();
    this.auth.validateResetPasswordToken(this.token).then((data:any) => {
      this.auth.closeSpinner();
      let response = data;
      if (response.code === '0000') {

        //this.router.navigate(["/reset-password", { token: this.token }]);

      } else if (String(response.code) === '1111') { // Invalid token
        const lang = this.lang.getLanguage() || this.langRoute || 'en';
        // response.message ||
        this.notifier.notify('error',  'Your link is invalid.');
        this.router.navigate(['/', lang, 'login']);
      } else if (response.code === '3333'){ //Token Expired
        this.router.navigate(["/"+this.lang.getLanguage()+"/resendActivation", { token: this.token, code:btoa(response.code) }]);
      } else if (response.code === '2222'){ //Token Already Used
        this.router.navigate(["/"+this.lang.getLanguage()+"/resendActivation", { token: this.token, code:btoa(response.code) }]);
      }
    }).catch((err) => {
      this.auth.closeSpinner();
      this.notifier.notify('error', 'Sorry, System not able to reset your password');
      // console.log(err);
    });
  }






  /**
   *
   * @param event
   *
   *
   */
  validate(event: any) {
    let text = event.target.value;
    if (text.length >= 8) {
      document.getElementById("8_digits")?.classList.remove('text-danger');
      document.getElementById("8_digits")?.classList.add('text-green');
    } else {
      document.getElementById("8_digits")?.classList.remove('text-green');
      document.getElementById("8_digits")?.classList.add('text-danger');
    }

    const isContainsNumber = /^(?=.*[0-9]).*$/;
    if (text.match(isContainsNumber)) {

      document.getElementById("numberOnly")?.classList.remove('text-danger');
      document.getElementById("numberOnly")?.classList.add('text-green');
    }
    else {
      document.getElementById("numberOnly")?.classList.remove('text-green');
      document.getElementById("numberOnly")?.classList.add('text-danger');
    }
    const isContainsUppercase = /^(?=.*[A-Z]).*$/;
    if (text.match(isContainsUppercase)) {
      document.getElementById("textUpper")?.classList.remove('text-danger');
      document.getElementById("textUpper")?.classList.add('text-green');
    }
    else {
      document.getElementById("textUpper")?.classList.remove('text-green');
      document.getElementById("textUpper")?.classList.add('text-danger');
    }

    const isContainsLowercase = /^(?=.*[a-z]).*$/;
    if (text.match(isContainsLowercase)) {
      document.getElementById("textLower")?.classList.remove('text-danger');
      document.getElementById("textLower")?.classList.add('text-green');
    }
    else {
      document.getElementById("textLower")?.classList.remove('text-green');
      document.getElementById("textLower")?.classList.add('text-danger');
    }

    const isContainsSymbol =
      /^(?=.*[~`!@#$%^&*()--+={}\[\]|\\:;"'<>,.?/_₹]).*$/;
    if (text.match(isContainsSymbol)) {
      document.getElementById("textSymbol")?.classList.remove('text-danger');
      document.getElementById("textSymbol")?.classList.add('text-green');
    }
    else {
      document.getElementById("textSymbol")?.classList.remove('text-green');
      document.getElementById("textSymbol")?.classList.add('text-danger');
    }
  }







  /**
   *
   * Password Match
   *
   * @param f
   *
   * @returns
   */
  passwordConfirming(f: AbstractControl): { invalid: boolean } {
    if (f.get('newPassword')?.value !== f.get('confirmPassword')?.value) {
      return { invalid: true };
    }
    return { invalid: false };
  }



  /***
   *
   *
   */
  passwordValid(event: any) {
    this.passwordIsValid = event;
  }


  togglePasswordFieldType() {
    this.isTextFieldType = !this.isTextFieldType;
  }

  togglePasswordFieldType2() {
    this.isTextFieldType2 = !this.isTextFieldType2;
  }


}
