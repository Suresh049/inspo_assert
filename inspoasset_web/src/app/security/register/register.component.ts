import { Component, OnInit } from '@angular/core';


import { FormBuilder, FormControl, Validators, FormGroup } from '@angular/forms';
import { NotifierService } from 'angular-notifier';
import { Router, ActivatedRoute } from '@angular/router';
import { AuthService } from 'src/app/services/auth.service';
import { CommonService, LoginRedirect } from 'src/app/services';

@Component({
  selector: 'app-register',
  templateUrl: './register.component.html',
  styleUrls: ['./register.component.scss']
})
export class RegisterComponent implements OnInit {

  registerFormGroup: FormGroup;
  errorMsg: string = '';
  showLoader: boolean = false;
  submit: boolean = false;

  private readonly notifier: NotifierService;

  constructor(notifierService: NotifierService,
    private formBuilder: FormBuilder,
    private router: Router,
    private route: ActivatedRoute, private auth: AuthService, private service: CommonService, private loginRoute: LoginRedirect) {
    this.registerFormGroup = this.formBuilder.group({
      email: new FormControl(null, Validators.required),
      firstName: new FormControl(null, Validators.required),
      lastName: new FormControl(null, Validators.required),
      phoneNo: new FormControl(null, Validators.required),
      orgName: new FormControl(null, Validators.required),
    });
    this.notifier = notifierService;
  }

  ngOnInit() {
  }

  onSubmit() {
    this.submit = true;
    this.errorMsg = '';
    var loginData = this.registerFormGroup.value;
    if (this.registerFormGroup.valid) {
      this.auth.openSpinner();
      this.auth.register( loginData).then((data: any) => {
        this.auth.closeSpinner();
        console.log(data);
        this.router.navigate(['/en/signup-success']);
      }).catch((err) => {
        this.auth.closeSpinner();
        this.notifier.notify('error', 'Invalid Input');
        console.log(err);
      });
    }
  }
}
