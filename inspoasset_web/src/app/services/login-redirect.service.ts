import { CanActivate, Router } from '@angular/router';
import { AuthService } from './auth.service';
import { Injectable } from '@angular/core';


@Injectable()
export class LoginRedirect implements CanActivate {
  constructor(private router: Router, private auth: AuthService) {

  }


  canActivate(): boolean {
    if (localStorage.getItem('asatrax_token')) {
      this.auth.set_loginstatus(true);
      return true;
    } else {
      this.router.navigateByUrl('/en/login');
      return false;
    }
  }




}
