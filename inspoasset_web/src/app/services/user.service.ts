import { Injectable } from '@angular/core';
import { AuthService } from './auth.service';

@Injectable({
  providedIn: 'root'
})
export class UserService {

  constructor(private auth : AuthService) {}


  findUserPreferenceByUserId() : Promise<any>{
    return this.auth.queryService("userPreference");
  }


  findTimeZones(countryCode : string) : Promise<any>{
    return this.auth.queryService("timeZone");
  }

  updatePreference(userPreference : Record<string, any | string>) : Promise<any>{
    return this.auth.updateService("updateUserPreference" , userPreference);
  }

}
