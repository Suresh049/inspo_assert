import { Injectable } from '@angular/core';
import { CanActivate, Router } from '@angular/router';
import { AuthService } from './auth.service';

@Injectable()
export class EnsureAuthenticated implements CanActivate {
  constructor(private auth: AuthService, private router: Router) {
  }
  canActivate(): boolean {
    let wellToken = localStorage.getItem('asatrax_token'); 
    if (wellToken)  {
      this.auth.set_loginstatus(true);
      return true;
    }
    else {
      return false;
    }
  }
}
