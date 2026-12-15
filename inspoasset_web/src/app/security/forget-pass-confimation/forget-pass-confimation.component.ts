import { LangService } from "./../../lang.service";
import { Component, OnInit } from "@angular/core";
import { FormBuilder } from "@angular/forms";
import { ActivatedRoute, Router } from "@angular/router";
import { NotifierService } from "angular-notifier";
import { AuthService } from "../../services/auth.service";

@Component({
  selector: 'app-forget-pass-confimation',
  templateUrl: './forget-pass-confimation.component.html',
  styleUrls: ['./forget-pass-confimation.component.scss']
})
export class ForgetPassConfimationComponent implements OnInit {
  private readonly notifier: NotifierService;

  token!: string;
  response!: any;

  constructor(
    private formBuilder: FormBuilder,
    notifierService: NotifierService,
    private route: ActivatedRoute,
    private lang: LangService,
    private auth: AuthService,
    private router: Router,
    private activeRoute: ActivatedRoute
  ) {
    this.notifier = notifierService;
    this.route.params.subscribe((params: any) => {
      let l = params["language"];
      lang.changeLang(l);
    });
    const t = this.activeRoute.snapshot.paramMap.get("token");
     let code:any = this.activeRoute.snapshot.paramMap.get("code");
    if (t != null) {
      this.token = t;
      this.response = atob(code) ;
    }
  }

  ngOnInit(): void {}

  reSendUserActivationEmail() {
    this.auth.openSpinner();
    this.auth
      .resendRegistrationToken(this.token)
      .then((data: any) => {
        this.auth.closeSpinner();
        this.response = data;
        if (data !== null && data !== undefined && data !== "") {
          let d = data;
          if (d.code === "0000") {
            this.router.navigate(['/' + this.lang.getLanguage() + '/login']);
          } else {
            this.notifier.notify("error", "Invalid Token");
          }
        }
      })
      .catch((err) => {
        this.auth.closeSpinner();
        this.notifier.notify(
          "error",
          "Error while sending ReSendUserActivationEmail"
        );
        console.log(err);
      });
  }
}
