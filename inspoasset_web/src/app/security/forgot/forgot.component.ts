import { LangService } from './../../lang.service';
import { Component, OnInit, Input, ElementRef, ViewChild } from '@angular/core';
import { NotifierService } from 'angular-notifier';
import { Router, ActivatedRoute } from '@angular/router';
import { FormBuilder, Validators, FormControl, FormGroup } from '@angular/forms';
import { AuthService } from '../../services/auth.service';
import { CommonService, LoginRedirect } from '../../services';

@Component({
  selector: 'app-forgot',
  templateUrl: './forgot.component.html',
  styleUrls: ['./forgot.component.scss']
})
export class ForgotComponent implements OnInit {

  @ViewChild('search') search!: ElementRef;

  loginFormGroup: any;
  errorMsg: string = "";
  showLoader: boolean = false;
  submit: boolean = false;
  forgetPassword!: FormGroup;
  isDisabled = false;

  submitFlag = false;



  private readonly notifier: NotifierService;
  langRoute: any;

  constructor(notifierService: NotifierService,
    private formBuilder: FormBuilder, private lang: LangService,
    private router: Router,
    elementRef: ElementRef,
    private route: ActivatedRoute, private fb: FormBuilder, private auth: AuthService, private service: CommonService, private loginRoute: LoginRedirect) {
    this.loginFormGroup = this.formBuilder.group({
      emailId:  ['', {
        validators: [
          Validators.required,
          Validators.email
        ],

      }],
    });
    this.notifier = notifierService;

    this.route.params.subscribe((params:any) =>{
      let l = params["language"];
      lang.changeLang(l);
      this.langRoute= lang.getLanguage();

    })
  }

  ngOnInit() {
    window.scrollTo(0, 0);
    this.formValidate()
  }

  public ngAfterContentInit() {
    setTimeout(() => {
      this.search.nativeElement.focus();
    }, 0);
  }


  formValidate(): FormGroup {
    return this.forgetPassword = this.fb.group({
      email: [null, [Validators.required, Validators.email]],
    })
  }

  onSubmit() {
    this.submitFlag = true;
    this.errorMsg = '';
    const loginData = this.loginFormGroup.value;
    if (loginData.emailId !== undefined && loginData.emailId !== "") {
      this.auth.openSpinner();
      this.auth.resetPassword(loginData.emailId).then((data:any) => {
        this.auth.closeSpinner();
        let response = data;
        if (response.code === '0000') {
          this.router.navigate(["/"+this.lang.getLanguage()+"/reset-password-success"]);

        } else {
          this.notifier.notify('error', 'Enter valid email address');
        }
      }).catch((err) => {
        this.auth.closeSpinner();
        this.notifier.notify('error', 'Enter valid email address');
        console.log(err);
      });
    }
  }
}

