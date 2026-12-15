import { LangService } from './../../lang.service';
import { Component,OnInit,HostListener } from "@angular/core";
import { ActivatedRoute,Router } from "@angular/router";
import { Validators,FormBuilder,FormGroup } from "@angular/forms";
import { NgbModal } from "@ng-bootstrap/ng-bootstrap";
import { NotifierService } from "angular-notifier";
import { NgOtpInputConfig } from "ng-otp-input";
import { AuthService } from "../../services/auth.service";
import { LocationStrategy } from "@angular/common";
import { lang } from "../../../assets/vendor_components/moment/moment";
@Component({
  selector: "app-otp-validate",
  templateUrl: "./otp-validate.component.html",
  styleUrls: ["./otp-validate.component.scss"],
})
export class OtpValidateComponent implements OnInit {
  @HostListener('window:beforeunload', ['$event'])
  beforeunloadHandler(event: any) {
    event.preventDefault();
    localStorage.clear();
    event.returnValue = 'Your data will be lost!';
    return false;
  }
  otpForm: any;
  user: any;
  private readonly notifier: NotifierService;

  path!: string;
  langRoute: any;
  resendDisabled = true;

  constructor(
    private auth: AuthService,
    private lang: LangService,
    private modalService: NgbModal,
    notifierService: NotifierService,
    private routes: Router,
    private route: ActivatedRoute,
    private formBuilder: FormBuilder,
    private Location: LocationStrategy
  ) {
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
  }

  configOtp: NgOtpInputConfig = {
    allowNumbersOnly: true,
    length: 6,
    isPasswordInput: false,
    disableAutoFocus: false,
    placeholder: "_",
  };

  ngOnInit(): void {
    if (this.auth.get_loginstatus()) {
      let d = localStorage.getItem("astarax_user");

      if (d !== null) {
        this.user = JSON.parse(d);
      }
    }
    window.addEventListener("keyup", disableF5);
    window.addEventListener("keydown", disableF5);
    function disableF5(e: any) {
       if ((e.which || e.keyCode) == 116) e.preventDefault();
    };



    this.route.params.subscribe((params) => {
      this.path = params["path"];
    });

    this.otpForm = this.formBuilder.group({
      otpInputvalue: [null,Validators.required],
    });

     this.resend();
     this.timer(2);

  }


  otp!: string;

  onOtpChange(otp: any) {
    this.otp = otp;
  }

  validate() {
    //validate-otp
    if (this.otp != null && this.otp.length == 6) {
      this.auth.openSpinner();
      this.auth
        .validateOtp(this.otp)
        .then((data) => {
          this.auth.closeSpinner();
          let response = data;
          if (response.code === "0000") {
            this.notifier.notify("success","OTP verified successfully");
            this.routes.navigate(["/" + this.langRoute + "/home/" + this.path]);
          }
          else if(response.code === "1111"){
            this.notifier.notify("error", "Enter valid OTP");
          }
          else if (this.otp == null) {
            this.notifier.notify("error", "Enter valid OTP");
          }
          else {
            this.notifier.notify("error", response.message);
          }
        })
        .catch((err) => {
          this.auth.closeSpinner();
          this.notifier.notify("error", "Enter valid OTP");
          console.log(err);
        });
    }
    else{
      this.notifier.notify("error", "OTP Cannot be empty");
    }
  }

  resend() {
    this.auth.openSpinner();
    this.auth
      .generateOtp()
      .then((data:any) => {
        this.auth.closeSpinner();
        let response = data;
        if (response.code === "0000") {
          // this.notifier.notify("success","SMS has been sent to your phone number");
        } else {
          this.notifier.notify("error","Something went wrong");
        }
      })
      .catch((err) => {
        this.auth.closeSpinner();
        // this.notifier.notify("error", "error");
        console.log(err);
      });
  }



  resend2() {
    this.auth.openSpinner();
    this.auth
      .generateOtp()
      .then((data:any) => {
        this.auth.closeSpinner();
        let response = data;
        if (response.code === "0000") {
          this.notifier.notify("success","OTP resend successfully");
          this.resendDisabled = true;
          this.timer(2);
          this.rId = document.getElementById("resendID");
          this.rId.style.display = "block";
        } else {
          this.notifier.notify("error","Something went wrong");
        }
      })
      .catch((err) => {
        this.auth.closeSpinner();
        this.notifier.notify("error", "error");
        console.log(err);
      });
  }
  display: any;
  rId: any;
  timer(minute: any) {
    // let minute = 1;
    let seconds: number = minute * 60;
    let textSec: any = "0";
    let statSec: number = 60;

    const prefix = minute < 10 ? "0" : "";

    const timer = setInterval(() => {
      seconds--;
      if (statSec != 0) statSec--;
      else statSec = 59;

      if (statSec < 10) {
        textSec = "0" + statSec;
      } else textSec = statSec;

      this.display = `${prefix}${Math.floor(seconds / 60)}:${textSec}`;

      if (seconds == 0) {
        this.resendDisabled = false;
        clearInterval(timer);
        this.rId = document.getElementById("resendID");
        this.rId.style.display = "none";
      }
    }, 1000);
  }
}
