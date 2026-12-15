import { Injectable } from '@angular/core';
import {  Router, CanActivateChild } from '@angular/router';
import { AuthService } from '../auth.service';

@Injectable()
export class AfterLoginGuard implements CanActivateChild {

  constructor(private auth: AuthService, private router: Router) {

  }
  canActivateChild(): boolean  {
    debugger
        if (localStorage.getItem('asatrax_token')) {
            window.alert("After login Guard");
            this.auth.set_loginstatus(true);
            return false;

          }

        // let user: any = localStorage.getItem("astarax_user");
        // let role: any = localStorage.getItem("asatrax_role");
        // this.auth.set_loginstatus(true);
        // let roleName = role.roleName;
        // if (roleName == "CP") {
        //   if (user.isUserOnboarded) {
        //     this.router.navigate(["/"+this.lang.getLanguage()+"/channel-partner-onboard"]);
        //   } else if (!user.otpVerified) {
        //     this.router.navigate(["/"+this.lang.getLanguage()+"/otp-validation/cpdashboard"]);
        //   } else {
        //     this.router.navigate(["/"+this.lang.getLanguage()+"/home/cpdashboard"]);
        //   }
        // }
        else{
          return true;
        }

    }


}
