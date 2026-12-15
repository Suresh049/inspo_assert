import { HttpClient, HttpErrorResponse, HttpHeaders } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { NgxSpinnerService } from 'ngx-spinner';
import { environment } from "./../../environments/environment";
import { ActivatedRouteSnapshot, CanActivate, Router, RouterStateSnapshot } from '@angular/router';

@Injectable({
  providedIn: 'root'
})
export class AtsAuthService {
  public BASE_URL: string;
  public HOST_URL: string;
  private is_login: boolean = false;
  private signOutPromise: Promise<any> | null = null;
  constructor(private http: HttpClient, private spinner: NgxSpinnerService) {
    this.HOST_URL = environment.baseUrl;
    this.BASE_URL = this.HOST_URL + 'rest/api/v1'

  }
  openSpinner() {
    this.spinner.show();
  }
  closeSpinner() {
    this.spinner.hide();
  }
  /**dddd
   * login: function used to autheticate the user
   *
   * @param usercredential
   */

  login(usercredential: any): Promise<any> {
    let url: string = `${this.HOST_URL}login`;
    return this.http.get(url, { headers: this.getHeader(usercredential) }).toPromise();
  }

  register(data: any): Promise<any> {
    let url: string = `${this.HOST_URL}register`;
    return this.http.post(url, data, { }).toPromise();
  }

  isSignOutInProgress(): boolean {
    return this.signOutPromise !== null;
  }

  logout(): Promise<any> {
    if (this.signOutPromise) {
      return this.signOutPromise;
    }

    const url = `${this.HOST_URL}signout`;
    this.signOutPromise = this.http
      .put(url, {}, { headers: this.getBarearHeader(), observe: 'response' })
      .toPromise()
      .catch((error) => {
        if (
          error instanceof HttpErrorResponse &&
          (error.status === 401 || error.status === 403)
        ) {
          return error;
        }
        throw error;
      })
      .finally(() => {
        this.signOutPromise = null;
      });

    return this.signOutPromise;
  }
  // fileUpload(fileDetails: any): Promise<any> {
  //   let url: string = `${this.BASE_URL}/upload`;
  //   return this.http.post(url, fileDetails).toPromise();
  // }

  fileUpload(fileDetails: any): Promise<any> {
    let url: string = `${this.BASE_URL}/upload`;
    const formData = fileDetails instanceof FormData ? fileDetails : new FormData();
 
    if (!(fileDetails instanceof FormData)) {
      formData.append('file', fileDetails);
    }
 
    return this.http.post(url, formData, { headers: this.getHeaderToFileUpload() }).toPromise();
  }

  /**
     * validateToken: fucntion used to check the token is expired or not for reset password
     *
     * @param user
     *
     */

  validateToken(token: any): Promise<any> {
    let url: string = `${this.HOST_URL}validateToken/` + token;
    return this.http.get(url, { headers: this.getDefaultHeader() }).toPromise();
  }
  validateOtp(otp: any): Promise<any> {
    let url: string = `${this.HOST_URL}validate-otp?otp=` + otp;
    return this.http.get(url, { headers: this.getBarearHeader() }).toPromise();
  }
  generateOtp(): Promise<any> {
    let url: string = `${this.HOST_URL}generate-otp`;
    return this.http.get(url, { headers: this.getBarearHeader() }).toPromise();
  }
  /**
   * changepassword: fucntion used to change the password who logged in currently
   *
   * @param user
   *
   */
  changepassword(user: any): Promise<any> {
    let url: string = `${this.BASE_URL}/changepassword`;
    return this.http.post(url, user, { headers: this.getBarearHeader() }).toPromise();
  }
  resetPassword(email: string): Promise<any> {
    let url: string = `${this.HOST_URL}resetPassword?email=` + email;
    return this.http.post(url, {}, { headers: this.getDefaultHeader() }).toPromise();
  }
  savePassword(data: any): Promise<any> {
    let url: string = `${this.HOST_URL}savePassword`;
    return this.http.post(url, data, { headers: this.getDefaultHeader() }).toPromise();
  }
  createPassword(data: any): Promise<any> {
    let url: string = `${this.HOST_URL}userConfirm`;
    return this.http.post(url, data, { headers: this.getDefaultHeader() }).toPromise();
  }

  resendRegistrationToken(token: string): Promise<any> {
    let url: string = `${this.HOST_URL}resendRegistrationToken?token=` + token;
    return this.http.get(url, { headers: this.getDefaultHeader() }).toPromise();
  }
  validateResetPasswordToken(token: string): Promise<any> {
    let url: string = `${this.HOST_URL}validate_reset_password_token?token=` + token;
    return this.http.get(url, { headers: this.getDefaultHeader() }).toPromise();
  }
  validateUserActivationToken(token: string): Promise<any> {
    let url: string = `${this.HOST_URL}validate_user_actiation_token?token=` + token;
    return this.http.get(url, { headers: this.getDefaultHeader() }).toPromise();
  }

  updatePassword(password: any): Promise<any> {
    let url: string = `${this.HOST_URL}updatePassword`;
    return this.http.post(url, password, { headers: this.getBarearHeader() }).toPromise();
  }


  upload(formData: any): Promise<any> {
    let url: string = `${this.BASE_URL}/file/upload`;
    return this.http.post(url, formData, { headers: this.getBarearHeaderToFileUpload() }).toPromise();
  }


  documentUpload(formData: any): Promise<any> {
    let url: string = `${this.BASE_URL}/document/upload`;
    return this.http.post(url, formData, { headers: this.getBarearHeaderToFileUpload() }).toPromise();
  }


  // upload_(formData: any): Promise<any> {
  //   let url: string = `${this.BASE_URL}/upload`;
  //   return this.http.post(url, formData, { headers: this.getHeaderToFileUpload() }).toPromise();
  // }
  uploadProdcut(formData: any): Promise<any> {
    let url: string = `${this.BASE_URL}/file/upload/prodcut-image`;
    return this.http.post(url, formData, { headers: this.getBarearHeaderToFileUpload() }).toPromise();
  }

  /** POST to /files/upload – body must be FormData with key 'file'. Do not set Content-Type; browser sets multipart/form-data. */
  upload_(formData: any): Promise<any> {
    const url = `${this.BASE_URL}/files/upload`;
    const body = formData instanceof FormData ? formData : (() => {
      const fd = new FormData();
      if (formData != null) fd.append('file', formData);
      return fd;
    })();
    return this.http.post(url, body, { headers: this.getHeaderToFileUpload() }).toPromise();
  }
  
  serviceRefrenceAttachment(formData: any): Promise<any> {
    let url: string = `${this.BASE_URL}/service/refrence/attachment`;
    return this.http.post(url, formData, { headers: this.getBarearHeaderToFileUpload() }).toPromise();
  }
  complaintRefrenceAttachment(formData: any): Promise<any> {
    let url: string = `${this.BASE_URL}/complaint/refrence/attachment`;
    return this.http.post(url, formData, { headers: this.getBarearHeaderToFileUpload() }).toPromise();
  }
  exportAsCSV(path: any): Promise<any> {
    let url: string = `${this.BASE_URL}/` + path;
    return this.http.get(url, { headers: this.getBarearHeaderForCSV() }).toPromise();
  }
  /**
   *
   * resetpassword: function used to reset the password with thier email id.
   * @param user
   *
   */
  forgotpassword(user: any): Promise<any> {
    let url: string = `${this.HOST_URL}resetPassword`;
    return this.http.post(url, user, { headers: this.getBarearHeader() }).toPromise();
  }

  /**
   * queryService: function used to query the record from  table with filter condition.
   *
   *
   * @param serviceId
   */
  queryService(serviceId: any, filter?: any) {
    //  let url: string = `${this.BASE_URL}/` + serviceId+'?filter='+JSON.stringify(filter);
    let url: string = `${this.BASE_URL}/` + serviceId;
    return this.http.get(encodeURI(url), { headers: this.getBarearHeader() });
  }
  queryServiceWithOutToken(serviceId: any, filter: any) {
    let url: string = `${this.BASE_URL}/` + serviceId;
    return this.http.get(encodeURI(url), { headers: this.getWithoutTokenHeader() }).toPromise();
  }
  queryServiceForAdvancedSearch(serviceId: any, Object: any) {
    let url: string = `${this.BASE_URL}/` + serviceId;
    return this.http.post(encodeURI(url), Object, { headers: this.getBarearHeader() }).toPromise();
  }
  /**
   * createService: function used create a new record into table.
   *
   * @param Object
   * @param serviceId
   */
  createService(serviceId: any, Object: any) {
    let url: string = `${this.BASE_URL}/` + serviceId;
    return this.http.post(encodeURI(url), Object, { headers: this.getBarearHeader() }).toPromise();
  }
  createServiceWithoutJWT(serviceId: any, Object: any) {
    let url: string = `${this.BASE_URL}/` + serviceId;
    return this.http.post(encodeURI(url), Object, { headers: this.getWithoutTokenHeader() }).toPromise();
  }
  createUnAuthService(serviceId: any, Object: any) {
    let url: string = `${this.BASE_URL}/` + serviceId;
    return this.http.post(encodeURI(url), Object, { headers: this.getWithoutTokenHeader() }).toPromise();
  }
  createServiceWtToken(serviceId: any, Object: any) {
    let url: string = `${this.HOST_URL}` + serviceId;
    return this.http.post(encodeURI(url), Object, { headers: this.getWithoutTokenHeader() }).toPromise();
  }
  createService_(serviceId: any, Object: any) {
    let url: string = `${this.BASE_URL}/` + serviceId;
    return this.http.post(encodeURI(url), Object, { headers: this.getBarearHeader() }).toPromise();
  }
  /**
   * updateService: function used to update a record in table with help of unique id
   *
   * @param Object
   * @param serviceId
   */
  updateService(serviceId: any, Object: any) {
    let url: string = `${this.BASE_URL}/` + serviceId;
    return this.http.put(encodeURI(url), Object, { headers: this.getBarearHeader() }).toPromise();
  }
  //Upload File
  /**
   *
   * deleteService: function used to delete a record from the table with help of unique id
   *
   * @param uniqueId
   * @param serviceId
   */
  deleteService(serviceId: any, uniqueId: any) {
    let url: string = `${this.BASE_URL}/` + serviceId + `/` + uniqueId;
    return this.http.delete(encodeURI(url), { headers: this.getBarearHeader() }).toPromise();
  }
  public set_loginstatus(loginstatus: any) {
    this.is_login = loginstatus;
  }
  public get_loginstatus(): boolean {
    return this.is_login;
  }
  /**
   * getHeader:
   *
   * @param usercredential
   *
   */
  public getHeader(usercredential: any): HttpHeaders {
    return new HttpHeaders({ 'Content-Type': 'application/json', 'channel': 'WEB', 'Authorization': 'Basic ' + usercredential });
  }
  public getDefaultHeader(): HttpHeaders {
    return new HttpHeaders({ 'Content-Type': 'application/json', 'channel': 'WEB' });
  }
  /**
   * getHeader:
   *
   */
  public getBarearHeader(): HttpHeaders {
    let token = localStorage.getItem('asatrax_token') ;
    return new HttpHeaders({ 'Content-Type': 'application/json', 'channel': 'WEB', 'Authorization': 'Bearer '+token});
  }
    /**
   * getWITHOUTTokenHeader:
   *
   */
     public getWithoutTokenHeader(): HttpHeaders {
      return new HttpHeaders({ 'Content-Type': 'application/json', 'channel': 'WEB', 'Access-Control-Allow-Origin': '*', 'Access-Control-Allow-Methods': 'GET, POST, PATCH, PUT, DELETE, OPTIONS'});
    }

  /**
   * getHeader:
   *
   */
  public getBarearHeaderForCSV(): HttpHeaders {
    return new HttpHeaders({ 'Content-Type': 'text/csv', 'channel': 'WEB', 'Authorization': 'Bearer token', 'Access-Control-Allow-Origin': '*', 'Access-Control-Allow-Methods': 'GET, POST, PATCH, PUT, DELETE, OPTIONS', 'Access-Control-Allow-Headers': 'Origin, Content-Type, X-Auth-Token' });
  }

  /**
  * getHeader:
  *
  */
  public getBarearHeaderToFileUpload(): HttpHeaders {
    return new HttpHeaders({ 'channel': 'WEB', 'Authorization': 'Bearer ' + localStorage.getItem('asatrax_token') });
  }
  /**
* getHeader:
*
*/
  public getHeaderToFileUpload(): HttpHeaders {
    return new HttpHeaders({ 'channel': 'WEB', 'Authorization': 'Bearer ' + localStorage.getItem('asatrax_token') });
  }
}
