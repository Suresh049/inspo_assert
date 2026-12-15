import { LangService } from './../../lang.service';
import { Component, OnInit, Input, ElementRef, ViewChild } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { Router, ActivatedRoute } from '@angular/router';
import {
  FormControl,
  FormGroupDirective,
  NgForm,
  FormsModule,
} from '@angular/forms';
import { AuthService } from '../../services/auth.service';
import { CommonService, LoginRedirect } from '../../services';

import { NotifierService, NotifierOptions } from 'angular-notifier';

@Component({
  selector: 'app-login',
  templateUrl: './login.component.html',
  styleUrls: ['./login.component.scss'],
})
export class LoginComponent implements OnInit {
  @ViewChild('search') search!: ElementRef;
  @ViewChild('passwordInput') passwordInput!: ElementRef;

  submitFlag = false;

  public isTextFieldType: boolean = false;

  loginFormGroup: any;
  errorMsg: string = '';
  showLoader: boolean = false;
  private readonly notifier: NotifierService;
  password: any;
  show = false;
  // disableSubmit = true;
  username: any;
  langRoute: any;
  btnDisabled = false;
  rememberMe = false;
  private readonly rememberMeStorageKey = 'asatrax_remember_me';
  url!: string;
  readonly androidApkUrl =
    'https://inspoworks-my.sharepoint.com/:u:/p/vignesh_rr/IQBmG_fbeBtGTpGTQNtTEDNhARhhQ2CP08kwKB-WtqOBc7s?e=OZxbL6';

  constructor(
    notifierService: NotifierService,
    private formBuilder: FormBuilder,
    elementRef: ElementRef,
    private router: Router,
    private lang: LangService,
    private route: ActivatedRoute,
    private auth: AuthService,
    private service: CommonService,
    private loginRoute: LoginRedirect
  ) {
    this.loginFormGroup = this.formBuilder.group({
      username: new FormControl('', [Validators.required, Validators.email]),
      password: new FormControl('', Validators.required),
    });
    this.notifier = notifierService;

    this.route.params.subscribe((params: any) => {
      let l = params['language'];
      lang.changeLang(l);
      this.langRoute = lang.getLanguage();
    });
    this.url = '#' + router.routerState.snapshot.url;
  }
  roleName = localStorage.getItem('asatrax_role');
  ngOnInit() {
    window.scrollTo(0, 0);
    this.rememberMe = localStorage.getItem(this.rememberMeStorageKey) === 'true';

    this.username = 'username';
    this.password = 'password';
    this.checkUserLoginAndRedirect();

    let token = localStorage.getItem('asatrax_token');
    let language = localStorage.getItem('asatrax_user_language');
    this.langRoute = language;
    let user = localStorage.getItem('astarax_user');
    let role = localStorage.getItem('asatrax_role');
    if (
      localStorage.getItem('asatrax_token') != undefined &&
      user != null &&
      role != null
    ) {
      const parsedRole = JSON.parse(role);
      if (parsedRole?.roleName) {
        localStorage.setItem('asatrax_rolename', parsedRole.roleName);
      }
      this.userRouter(JSON.parse(user), parsedRole.roleName);
    }
  }

  public ngAfterContentInit() {
    setTimeout(() => {
      this.search.nativeElement.focus();
    }, 0);
  }

  handleEnterKey(event: Event): void {
    const keyboardEvent = event as KeyboardEvent;
    const activeElement = document.activeElement as HTMLElement | null;
    const emailInput = this.search?.nativeElement;
    const passwordInput = this.passwordInput?.nativeElement;

    if (activeElement === emailInput) {
      keyboardEvent.preventDefault();
      passwordInput?.focus();
      return;
    }

    keyboardEvent.preventDefault();
    this.onSubmit();
  }

  // valueCheck(){
  //   if (this.loginFormGroup.value.username!="" && this.loginFormGroup.value.password!="") {
  //     this.disableSubmit=false;
  //   }else{
  //     this.disableSubmit=true;

  //   }
  // }

  onClickViewPass() {
    if (this.password === 'password') {
      this.password = 'text';
      this.show = true;
    } else {
      this.password = 'password';
      this.show = false;
    }
  }

  async onSubmit() {
    this.submitFlag = true;
    this.errorMsg = '';
    var loginData = this.loginFormGroup.value;
    var credentials = btoa(loginData.username + ':' + loginData.password);
    if (
      loginData.username !== undefined &&
      loginData.username !== '' &&
      loginData.password !== undefined &&
      loginData.password !== ''
    ) {
      await this.clearBrowserStorage();
      localStorage.setItem(this.rememberMeStorageKey, this.rememberMe ? 'true' : 'false');
      this.auth.openSpinner();
      this.auth
        .login(credentials, this.rememberMe)
        .then((data: any) => {
          this.auth.closeSpinner();
          if (data !== null && data !== undefined && data !== '') {
            let d = data;
            if (d.token !== undefined && d.token != null) {
              localStorage.setItem('asatrax_token', d.token);
              localStorage.setItem('asatrax_user_language', d.language);
              this.langRoute = d.language;
              const roleName = d.role?.roleName ?? d.user?.roleName ?? '';
              if (d.user && roleName) {
                d.user.roleName = roleName;
              }
              localStorage.setItem('astarax_user', JSON.stringify(d.user));
              localStorage.setItem('asatrax_role', JSON.stringify(d.role));
              localStorage.setItem('asatrax_rolename', roleName);
              console.log('Logged in role:', roleName);
              this.userRouter(d.user, roleName);
            } else {
              this.errorMsg = 'Enter valid username and password';
              // this.disableSubmit = true;
              this.notifier.notify(
                'error',
                'Enter valid username and password'
              );
              // this.btnDisabled = true;
              setTimeout(() => {
                // this.btnDisabled = false
              }, 5000);
            }
          }
        })
        .catch((err) => {
          this.auth.closeSpinner();
          if (err.status == 403) {
            this.notifier.notify('error', 'Enter valid username and password');
            // this.disableSubmit = true;
          }

          console.log(err);
        });
    }
    // else if(loginData.username == ''){
    //   this.notifier.notify("error", "Please enter username");
    // }
    // else if(loginData.password == ''){
    //   this.notifier.notify("error", "Please enter password");
    // }

    // else if(loginData.username == '' || loginData.password == ''){
    //   this.notifier.notify("error", "Please enter username and password");
    // }
  }

  private async clearBrowserStorage(): Promise<void> {
    const rememberMePref = localStorage.getItem(this.rememberMeStorageKey);
    localStorage.clear();
    sessionStorage.clear();
    if (rememberMePref !== null) {
      localStorage.setItem(this.rememberMeStorageKey, rememberMePref);
    }

    if ('caches' in window) {
      try {
        const cacheKeys = await caches.keys();
        await Promise.all(cacheKeys.map((key) => caches.delete(key)));
      } catch (error) {
        console.log('Failed to clear cache storage', error);
      }
    }
  }

  checkUserLoginAndRedirect() {
    let token = localStorage.getItem('asatrax_token');
    let language = localStorage.getItem('asatrax_user_language');
    this.langRoute = language;
    let user = localStorage.getItem('astarax_user');
    let role = localStorage.getItem('asatrax_role');
    // if(user != null && role != null){
    //   this.userRouter(JSON.parse(user), JSON.parse(role).roleName);
    // }
  }

  scrollToTop(): void { }

  userRouter(user: any, roleName: string) {
    this.auth.set_loginstatus(true);

    if (this.langRoute == undefined || this.langRoute == 'undefined') {
      this.langRoute = 'en';
    }

    const normalizedRole = (roleName ?? '').toUpperCase();
    const homeBase = '/' + this.langRoute + '/home';

    if (normalizedRole === 'EMP' || normalizedRole === 'TECHNICIAN') {
      // Incident screen (api screenId 107, path /tickets)
      this.router.navigate([homeBase + '/incident']);
    } else if (normalizedRole === 'QUALITY') {
      // Quality Checking screen (api screenId 123, path /quality-inspection)
      this.router.navigate([homeBase + '/quality-inspection']);
    } else if (!user.isUserOnboarded) {
      // this.router.navigate(['/' + this.langRoute + '/org-details']);
      this.router.navigate([homeBase + '/dashboard']);
    } else {
      this.router.navigate([homeBase + '/dashboard']);
    }
  }

  togglePasswordFieldType() {
    this.isTextFieldType = !this.isTextFieldType;
  }

  onChange(val: any) {
    if (this.url != null) {
      let s = this.url.split('/');
      console.log(s);
    }

    this.auth.openSpinner();
    this.auth
      .createService('userpreference', { language: val })
      .then((data: any) => {
        if (this.url != null) {
          let s = this.url.split('/');
          console.log(s);
          let newURL = '';
          s[1] = val;
          s.forEach((element) => {
            newURL = newURL + '/' + element;
          });
          window.location.href = window.location.origin + newURL;
        }
        this.auth.closeSpinner();
      })
      .catch((err) => {
        this.auth.closeSpinner();
        console.log(err);
      });
  }

  openAndroidApk(): void {
    window.open(this.androidApkUrl, '_blank', 'noopener,noreferrer');
  }

  async copyAndroidApkLink(): Promise<void> {
    try {
      if (navigator.clipboard?.writeText) {
        await navigator.clipboard.writeText(this.androidApkUrl);
      } else {
        this.copyTextWithFallback(this.androidApkUrl);
      }
      this.notifier.notify('success', 'Android APK link copied');
    } catch (error) {
      this.notifier.notify('error', 'Unable to copy Android APK link');
    }
  }

  private copyTextWithFallback(text: string): void {
    const textArea = document.createElement('textarea');
    textArea.value = text;
    textArea.style.position = 'fixed';
    textArea.style.left = '-9999px';
    document.body.appendChild(textArea);
    textArea.focus();
    textArea.select();
    document.execCommand('copy');
    document.body.removeChild(textArea);
  }
}
