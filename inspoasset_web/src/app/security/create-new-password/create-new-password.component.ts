import { LangService } from './../../lang.service';
import { Component, ElementRef, OnInit, ViewChild } from '@angular/core';
import { Validators, FormBuilder, FormGroup, AbstractControl, FormControl } from '@angular/forms';
import { AuthService } from '../../services/auth.service';
import { Router, ActivatedRoute } from '@angular/router';
import { User } from '../../data/user';
import { NotifierService } from 'angular-notifier';
import { LocationStrategy } from "@angular/common";

@Component({
  selector: 'app-create-new-password',
  templateUrl: './create-new-password.component.html',
  styleUrls: ['./create-new-password.component.scss']
})
export class CreateNewPasswordComponent implements OnInit {

  @ViewChild('search') search!: ElementRef;


  public isTextFieldType: boolean = false;
  public isTextFieldType2: boolean = false;


  createPassForm: any;
  submitFlag = false;
  passwordIsValid = false;
  password: any;
  show = false;
  private readonly notifier: NotifierService;
  token!:string;
  langRoute: any;
  /**
   *
   * @param formBuilder
   * @param router
   * @param activeRoute
   * @param auth
   * @param routes
   * @param notifierService
   */
  constructor(private formBuilder: FormBuilder, elementRef: ElementRef, private router: Router, private route: ActivatedRoute, private lang: LangService, private activeRoute: ActivatedRoute, private auth: AuthService, private routes: Router, notifierService: NotifierService, private Location: LocationStrategy) {
    this.notifier = notifierService;
    this.route.params.subscribe((params: any) => {
      let l = params["language"];
      lang.changeLang(l);
      this.langRoute= lang.getLanguage();
    })

    history.pushState(null, window.location.href);

    this.Location.onPopState(() => {
      history.pushState(null, window.location.href);
    });


    this.activeRoute.queryParams.subscribe((params: any) => {
      this.token = params.token;
      if (this.createPassForm) {
        this.createPassForm.patchValue({ token: this.token });
      }
    });


  }


  /**
   *
   *
   *
   */
  ngOnInit(): void {
    this.password = "password";

    this.createPassForm = this.formBuilder.group({
      token: [null],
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

    })
    this.createPassForm.patchValue({ token: this.token })
    if (this.token) {
      this.validateToken();
    } else {
      this.notifier.notify('error', "Invalid Token");
      this.router.navigate(["/" + this.lang.getLanguage() + "/login"]);
    }


  }

  public ngAfterContentInit() {
    setTimeout(() => {
      this.search.nativeElement.focus();
    }, 0);
  }






  get f() {
    return this.createPassForm.controls;
  }



  validateToken() {
    this.auth.openSpinner();
    this.auth.validateUserActivationToken(this.token).then((data: any) => {
      this.auth.closeSpinner();
      let response = data;
      if (response.code === '0000') {
        // Token is valid; user can continue creating a new password.
      } else if (response.code === '2222') {
        this.notifier.notify('error', "Token inactive");
        this.router.navigate(["/" + this.lang.getLanguage() + "/resendActivationLink", { token: this.token,code:btoa(response.code) }]);
      } else if (response.code === '4444') {
        this.notifier.notify('error', response.message);
      } else if (response.code === '3333') {
        this.router.navigate(["/" + this.lang.getLanguage() + "/resendActivationLink", { token: this.token ,code: btoa(response.code) }]);
      } else if (response.code === '1111') {
        this.notifier.notify('error', "Invalid Token");

      }

    }).catch((err) => {
      this.auth.closeSpinner();
      if (err && err.status === 403) {
        // this.notifier.notify('error', "Failed to verify the session");
      } else {
        // this.notifier.notify('error', "Pre-verification failed.");
      }
      console.log(err);
    });
  }



  /**
   *
   *
   * Submit Form
   *
   */
  createNewPwdForm() {
    this.submitFlag = true;
    this.createPassForm.patchValue({ token: this.token });
    var passCreateForm = this.createPassForm;
    if (this.createPassForm.valid) {

      this.auth.openSpinner();
      this.auth.createPassword(this.createPassForm.value).then((data: any) => {
        this.auth.closeSpinner();
        let response = data;
        if (response.code === '0000') {
           this.notifier.notify('success', "Password created successfully");
           // Ensure login screen does not auto-redirect for an already logged-in session.
           localStorage.removeItem('asatrax_token');
           localStorage.removeItem('astarax_user');
           localStorage.removeItem('asatrax_role');
           this.auth.set_loginstatus(false);
           this.router.navigate(['/'+this.lang.getLanguage()+'/login']);
           }else if (response.code === '2222'){
            this.router.navigate(["/"+this.lang.getLanguage()+"/resendActivationLink", { token: this.token }]);
           }else if (response.code === '4444'){
           this.notifier.notify('error', "Invalid Token");
           } else if (response.code === '3333') {
           this.notifier.notify('error', response.message);
           } else if (response.code === '1111') {
           this.router.navigate(["/"+this.lang.getLanguage()+"/resendActivationLink", { token: this.token }]);
        }
      }).catch((err) => {
        this.auth.closeSpinner();
        let body = err;
        let m = body.message;
        console.log(m);
        let message = JSON.parse(m);
        let defaultMessage = message[0].defaultMessage;
        // this.notifier.notify('error', defaultMessage);
        console.log(err);
      });
    } else if (this.createPassForm != null) {
      Object.keys(this.createPassForm.controls).forEach(field => {
        const control = this.createPassForm.get(field);
        if (control instanceof FormControl) {
          control.markAsTouched({ onlySelf: true });
        }
      });
    }
  }





  onClickViewPass() {
    if (this.password === "password") {
      this.password = "text";
      this.show = true;
    } else {
      this.password = "password";
      this.show = false;
    }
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


/***
 *
 *
 */


