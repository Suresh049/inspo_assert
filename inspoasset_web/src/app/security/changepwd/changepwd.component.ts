import { LangService } from './../../lang.service';
import { Component, ElementRef, OnInit, ViewChild } from "@angular/core";
import {
  FormBuilder,
  AbstractControl,
  FormControl,
  Validators,
  FormGroup,
} from "@angular/forms";
import { Router, ActivatedRoute } from "@angular/router";
import { AuthService } from "../../services/auth.service";
import { CommonService, LoginRedirect } from "../../services";
import { NotifierService } from "angular-notifier";
import { LocationStrategy } from "@angular/common";
import { ConfirmPasswordValidator } from "./confirm-password.validator";

// import { MustMatch } from './_helpers/must-match.validator';

@Component({
  selector: "app-changepwd",
  templateUrl: "./changepwd.component.html",
  styleUrls: ["./changepwd.component.scss"],
})
export class ChangepwdComponent implements OnInit {
  @ViewChild("search") search!: ElementRef;

  hide: boolean = true;

  // showPassword: boolean = ;
  // showPasswordOnPress: boolean;

  public isTextFieldType: boolean = false;
  public isTextFieldType2: boolean = false;
  public isTextFieldType3: boolean = false;

  changePwdForm!: FormGroup;
  errorMsg: string = "";
  showLoader: boolean = false;
  emailId!: String;
  private readonly notifier: NotifierService;
  password1: any;
  password2: any;
  password3: any;
  show = false;
  show2 = false;
  show3 = false;
  showNew = false;
  target: any;

  // confirmPasswordClass = 'form-control';

  submitFlag = false;
  langRoute: any;
  constructor(
    notifierService: NotifierService,
    private formBuilder: FormBuilder,
    private router: Router,
    elementRef: ElementRef,
    private route: ActivatedRoute,
    private auth: AuthService,
    private service: CommonService,
    private loginRoute: LoginRedirect,
    private Location: LocationStrategy,
    private lang: LangService,
  ) {
    this.notifier = notifierService;
    history.pushState(null, window.location.href);

    this.Location.onPopState(() => {
      history.pushState(null, window.location.href);
    });
    this.route.params.subscribe((params:any) =>{
      let l = params["language"];
      lang.changeLang(l);
      this.langRoute = lang.getLanguage();
    })
  }

  ngOnInit() {
    this.changePwdForm = this.formBuilder.group(
      {
        emailId: [null],
        oldPassword: [null, Validators.required],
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
        confirmPassword: [
          null,
          [
            Validators.required,
            Validators.pattern(
              /^(?=.*[A-Z])(?=.*[a-z])(?=.*[0-9])(?=.*[!@#\$%\^&\*])(?=.{8,})/
            ),
            Validators.minLength(8),
          ],
        ],
      },
      {
        validator: ConfirmPasswordValidator("oldPassword", "newPassword"),
      }
    );

    if (this.auth.get_loginstatus()) {
      let d = localStorage.getItem("astarax_user");
      if (d !== null) {
        var user = JSON.parse(d);
        this.changePwdForm.patchValue({ emailId: user["email"] });
        this.changePwdForm.controls["emailId"].setValue(user["email"]);
      }
    }

    this.password1 = "password";
  }

  public ngAfterContentInit() {
    setTimeout(() => {
      this.search.nativeElement.focus();
    }, 0);
  }

  onClickNewPass() {
    if (this.password1 === "password") {
      this.password1 = "text";
      this.show = true;
    } else {
      this.password1 = "password";
      this.show = false;
    }
  }

  onClickNewPass2() {
    if (this.password2 === "password") {
      this.password2 = "text";
      this.show2 = false;
    } else {
      this.password2 = "password";
      this.show2 = true;
    }
  }

  onClickNewPass3() {
    if (this.password3 === "password") {
      this.password3 = "text";
      this.show3 = false;
    } else {
      this.password3 = "password";
      this.show3 = true;
    }
  }
  logout() {
    this.auth.openSpinner();
    this.auth.set_loginstatus(false);
    this.auth
      .logout()
      .then(() => {
        this.router.navigate(["/" + this.lang.getLanguage() + "/login"]);
        localStorage.clear();
      })
      .catch((err) => {
        console.log(err);
      })
      .finally(() => {
        this.auth.closeSpinner();
      });
  }

  onSubmit() {
    this.errorMsg = "";
    const loginData = this.changePwdForm.value;
    if (this.changePwdForm.valid) {
      if (loginData.emailId !== undefined && loginData.emailId !== "") {
        this.auth.openSpinner();
        this.auth
          .updatePassword(loginData)
          .then((data: any) => {
            this.auth.closeSpinner();
            let response = data;
            if (response.code === "0000") {
              this.notifier.notify("success", "Password updated successfully.");
              this.logout();
              setTimeout(() => {
                this.router.navigate(["/" + this.lang.getLanguage() + "/login"]);
              }, 1000);
            } else if (response.code === "3333") {
              this.notifier.notify("success", response.message);
            } else if (response.code === "1111") {
              this.notifier.notify("error", "Old password is incorrect");
            }
          })

          .catch((err) => {
            this.auth.closeSpinner();
            this.notifier.notify(
              "error",
              "Sorry, System not able to reset your password"
            );
            console.log(err);
          });
      }
    } else if (this.changePwdForm != null) {
      Object.keys(this.changePwdForm.controls).forEach((field) => {
        const control = this.changePwdForm.get(field);
        if (control instanceof FormControl) {
          control.markAsTouched({ onlySelf: true });
        }
      });
    }
  }

  passwordConfirming(c: AbstractControl): { invalid: boolean } {
    if (c.get("newPassword")?.value !== c.get("confirmPassword")?.value) {
      return { invalid: true };
    }
    return { invalid: false };
  }

  togglePasswordFieldType() {
    this.isTextFieldType = !this.isTextFieldType;
  }

  togglePasswordFieldType2() {
    this.isTextFieldType2 = !this.isTextFieldType2;
  }

  togglePasswordFieldType3() {
    this.isTextFieldType3 = !this.isTextFieldType3;
  }
}

// ConfirmedValidator(newPassword: string, confirmPassword: string) {
//   return (formGroup: FormGroup) => {
//     const newPassword = formGroup.controls['newPassword'];
//     const confirmPassword = formGroup.controls['confirmPassword'];
//     if (
//       confirmPassword.errors &&
//       !confirmPassword.errors.confirmedValidator
//     ) {
//       return;
//     }
//     if (newPassword.value !== confirmPassword.value) {
//       confirmPassword.setErrors({ confirmedValidator: true });
//     } else {
//       confirmPassword.setErrors(null);
//     }
//   };
// }
