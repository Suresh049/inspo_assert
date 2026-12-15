import { HttpClient, HttpErrorResponse, HttpHeaders } from '@angular/common/http';
import { Injectable, Injector, Optional } from '@angular/core';
import { Headers, Http } from '@angular/http';
import 'rxjs-compat/add/operator/toPromise';
import { NgxSpinnerService } from 'ngx-spinner';
import { environment } from "./../../environments/environment";
import { ActivatedRouteSnapshot, CanActivate, Router, RouterStateSnapshot } from '@angular/router';
import { ReportFilter, ReportData } from '../models/report.model';

@Injectable()
export class AuthService {
  public BASE_URL: string;
  public HOST_URL: string;
  private is_login: boolean = false;
  private auditService: any = null;
  private injector: Injector | null = null;
  private signOutPromise: Promise<any> | null = null;

  constructor(
    private http: HttpClient,
    private spinner: NgxSpinnerService,
    @Optional() injector?: Injector
  ) {
    this.HOST_URL = environment.baseUrl;
    this.BASE_URL = this.HOST_URL + 'rest/api/v1';
    this.injector = injector || null;
  }

  /**
   * Set injector (called from app module if needed)
   */
  setInjector(injector: Injector): void {
    this.injector = injector;
  }

  /**
   * Lazy load AuditService to avoid circular dependencies
   * Note: Audit logging in AuthService is optional - audit logging is primarily handled by interceptors
   * This method returns null to avoid circular dependency issues with require()
   * The interceptors (AuditInterceptor and LoggingInterceptor) handle audit logging automatically
   */
  private getAuditService(): any {
    // Audit logging is handled by AuditInterceptor and LoggingInterceptor
    // We don't need to load AuditService here to avoid circular dependencies
    // If audit logging is needed in AuthService methods, it should be done via interceptors
    // Returning null is safe - the logAuditAction method already checks for null
    return null;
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

  login(usercredential: any, rememberMe = false): Promise<any> {
    let url: string = `${this.HOST_URL}login`;
    return this.http.get(url, { headers: this.getLoginHeader(usercredential, rememberMe) }).toPromise();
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
  fileUpload(fileDetails: any): Promise<any> {
    let url: string = `${this.BASE_URL}/upload`;
    return this.http.post(url, fileDetails).toPromise();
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

  uploadAssetDocuments(assetId: string, formData: FormData): Promise<any> {
    const url = `${this.BASE_URL}/assetDocuments/upload/${assetId}`;
    return this.http.post(url, formData, { headers: this.getBarearHeaderToFileUpload() }).toPromise();
  }

  deleteAssetDocument(fileId: string): Promise<any> {
    const url = `${this.BASE_URL}/assetDocuments/${fileId}`;
    return this.http.delete(url, { headers: this.getBarearHeader() }).toPromise();
  }

  uploadCaseDocuments(caseId: string, formData: FormData): Promise<any> {
    const url = `${this.BASE_URL}/caseDocuments/upload/${caseId}`;
    return this.http.post(url, formData, { headers: this.getBarearHeaderToFileUpload() }).toPromise();
  }

  deleteCaseDocument(fileId: string): Promise<any> {
    const url = `${this.BASE_URL}/caseDocuments/${fileId}`;
    return this.http.delete(url, { headers: this.getBarearHeader() }).toPromise();
  }

  uploadInsuranceDocuments(insuranceId: string, formData: FormData): Promise<any> {
    const url = `${this.BASE_URL}/insuranceDocuments/upload/${insuranceId}`;
    return this.http.post(url, formData, { headers: this.getBarearHeaderToFileUpload() }).toPromise();
  }

  deleteInsuranceDocument(fileId: string): Promise<any> {
    const url = `${this.BASE_URL}/insuranceDocuments/${fileId}`;
    return this.http.delete(url, { headers: this.getBarearHeader() }).toPromise();
  }

  uploadContractDocuments(contractId: string, formData: FormData): Promise<any> {
    const url = `${this.BASE_URL}/contractDocuments/upload/${contractId}`;
    return this.http.post(url, formData, { headers: this.getBarearHeaderToFileUpload() }).toPromise();
  }

  deleteContractDocument(fileId: string): Promise<any> {
    const url = `${this.BASE_URL}/contractDocuments/${fileId}`;
    return this.http.delete(url, { headers: this.getBarearHeader() }).toPromise();
  }

  uploadWarranty(formData: FormData): Promise<any> {
    const url = `${this.BASE_URL}/warranty/upload`;
    return this.http.post(url, formData, { headers: this.getBarearHeaderToFileUpload() }).toPromise();
  }

  deleteWarrantyDocument(fileId: string): Promise<any> {
    const url = `${this.BASE_URL}/warranty/document/${fileId}`;
    return this.http.delete(url, { headers: this.getBarearHeader() }).toPromise();
  }

  deleteWarranty(warrantyId: string): Promise<any> {
    const url = `${this.BASE_URL}/warranty/${warrantyId}`;
    return this.http.delete(url, { headers: this.getBarearHeader() }).toPromise();
  }


  upload_(formData: any): Promise<any> {
    let url: string = `${this.BASE_URL}/files/upload`;
    return this.http.post(url, formData, { headers: this.getHeaderToFileUpload() }).toPromise();
  }

  UPLOAD(url : string , formData: any): Promise<any> {
    let urls: string = `${this.BASE_URL}/${url}`;
    return this.http.post(urls, formData, { headers: this.getHeaderToFileUpload() }).toPromise();
  }

  UPDATE_UPLOAD(url : string , formData: any): Promise<any> {
    let urls: string = `${this.BASE_URL}/${url}`;
    return this.http.put(urls, formData, { headers: this.getHeaderToFileUpload() }).toPromise();
  }

  uploadAsset(url : string  , formData: any ): Promise<any> {
    let URL: string = `${this.BASE_URL}/${url}`;
    return this.http.post(URL, formData, { headers: this.getHeaderToFileUpload() }).toPromise();
  }

  /**
   * Resolve file/media refs for authenticated download:
   * - Relative `/download/{fileId}` → `{BASE_URL}files/download/{fileId}`
   * - Full URL `.../rest/api/v1/files/download/{fileId}` → returned as-is
   * - Raw `{fileId}` uuid → `{BASE_URL}files/download/{fileId}`
   */
  resolveFileDownloadUrl(mediaRef: string): string {
    const raw = (mediaRef || '').trim();
    if (!raw) return '';

    if (/^https?:\/\//i.test(raw)) {
      if (raw.includes('/rest/api/v1/files/download/')) return raw;
      const legacyApi = raw.match(/^(https?:\/\/[^/]+)(\/rest\/api\/v1)\/download\/([^/?#]+)/i);
      if (legacyApi) {
        return `${legacyApi[1]}${legacyApi[2]}/files/download/${legacyApi[3]}`;
      }
      const legacyHost = raw.match(/^(https?:\/\/[^/]+)\/download\/([^/?#]+)/i);
      if (legacyHost) {
        return `${this.BASE_URL}/files/download/${legacyHost[2]}`;
      }
      return raw;
    }

    const relativeDownload = raw.match(/^\/?download\/([^/?#]+)/i);
    if (relativeDownload) {
      return `${this.BASE_URL}/files/download/${relativeDownload[1]}`;
    }

    if (/\/files\/download\//i.test(raw)) {
      return raw.startsWith('/')
        ? `${this.HOST_URL.replace(/\/$/, '')}${raw}`
        : raw;
    }

    const legacyRelative = raw.match(/^\/?rest\/api\/v1\/download\/([^/?#]+)/i);
    if (legacyRelative) {
      return `${this.BASE_URL}/files/download/${legacyRelative[1]}`;
    }

    if (!raw.includes('/')) {
      return `${this.BASE_URL}/files/download/${raw}`;
    }

    if (raw.startsWith('/')) {
      return `${this.HOST_URL.replace(/\/$/, '')}${raw}`;
    }

    return raw;
  }

  getImageBlobUrl(imageUrl: string): Promise<string | null> {
    const rawUrl = (imageUrl || '').trim();
    if (!rawUrl) return Promise.resolve(null);
    if (/^(blob:|data:)/i.test(rawUrl)) return Promise.resolve(rawUrl);
    const normalizedUrl = this.resolveFileDownloadUrl(rawUrl);
    if (!normalizedUrl) return Promise.resolve(null);
    return this.http.get(normalizedUrl, {
      headers: this.getBarearHeaderToFileUpload(),
      responseType: 'blob'
    } as any).toPromise().then((blob: any) => {
      if (!blob || blob.size === 0) return null;
      return URL.createObjectURL(blob as Blob);
    }).catch(() => null);
  }

  /** Fetch any protected media URL with bearer token and return blob URL. */
  getMediaBlobUrl(mediaUrl: string): Promise<string | null> {
    return this.getImageBlobUrl(mediaUrl);
  }

  uploadProdcut(formData: any): Promise<any> {
    let url: string = `${this.BASE_URL}/file/upload/prodcut-image`;
    return this.http.post(url, formData, { headers: this.getBarearHeaderToFileUpload() }).toPromise();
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
    return this.http.get(encodeURI(url), { headers: this.getBarearHeader() }).toPromise();
  }

  queryServiceText(serviceId: any): Promise<string> {
    let url: string = `${this.BASE_URL}/` + serviceId;
    return this.http
      .get(encodeURI(url), { headers: this.getBarearHeader(), responseType: 'text' })
      .toPromise() as Promise<string>;
  }

  /**
   * Fetch report from API. Returns envelope (data + summary); charts and generatedBy are added by ReportService.
   */
  getReportData(reportType: string, filter?: ReportFilter): Promise<ReportData> {
    const params = new URLSearchParams();
    if (filter) {
      if (filter.startDate) params.set('startDate', String(filter.startDate).substring(0, 10));
      if (filter.endDate) params.set('endDate', String(filter.endDate).substring(0, 10));
      if (filter.organizationId) params.set('organizationId', filter.organizationId);
      if (filter.departmentId) params.set('departmentId', filter.departmentId);
      if (filter.categoryId) params.set('categoryId', filter.categoryId);
      if (filter.siteId) params.set('siteId', filter.siteId);
      if (filter.buildingId) params.set('buildingId', filter.buildingId);
      if (filter.roomId) params.set('roomId', filter.roomId);
      if (filter.status) params.set('status', filter.status);
      if (filter.vendorId) params.set('vendorId', filter.vendorId);
      if (filter.assetId) params.set('assetId', filter.assetId);
      if (filter.contractId) params.set('contractId', filter.contractId);
      if (filter.caseId) params.set('caseId', filter.caseId);
      if (filter.userId) params.set('userId', filter.userId);
      if (filter.formId) params.set('formId', filter.formId);
    }
    const query = params.toString();
    const url = `${this.BASE_URL}/reports/${encodeURIComponent(reportType)}${query ? '?' + query : ''}`;
    return this.http.get(url, { headers: this.getBarearHeader() }).toPromise().then((res: any) => {
      const r = res || {};
      return {
        reportType: r.reportType || reportType,
        title: r.title || 'Report',
        generatedDate: r.generatedDate ? new Date(r.generatedDate) : new Date(),
        filter: filter,
        data: Array.isArray(r.data) ? r.data : [],
        summary: r.summary || {}
      } as ReportData;
    });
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
    const promise = this.http.post(encodeURI(url), Object, { headers: this.getBarearHeader() }).toPromise();

    // Log audit after successful creation (non-blocking)
    promise.then((response: any) => {
      if (response && (response.code === '0000' || response.code === undefined)) {
        // Use setTimeout to make this truly async and non-blocking
        setTimeout(() => {
          this.logAuditAction('CREATE', serviceId, Object, response, null);
        }, 0);
      }
    }).catch(() => {
      // Error handling is done by caller
    });

    return promise;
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

    const promise = this.http.put(encodeURI(url), Object, { headers: this.getBarearHeader() }).toPromise();

    // Log audit after successful update (non-blocking)
    promise.then((response: any) => {
      if (response && (response.code === '0000' || response.code === undefined)) {
        // Use setTimeout to make this truly async and non-blocking
        setTimeout(() => {
          // Try to get before value for audit logging (async)
          const beforeValuePromise = Object.id ? this.getEntityBeforeUpdate(serviceId, Object.id) : Promise.resolve(null);
          beforeValuePromise.then((beforeValue: any) => {
            this.logAuditAction('UPDATE', serviceId, Object, response, beforeValue);
          });
        }, 0);
      }
    }).catch(() => {
      // Error handling is done by caller
    });

    return promise;
  }

  patchService(serviceId: any, object: any = {}) {
    const url: string = `${this.BASE_URL}/` + serviceId;
    return this.http.patch(encodeURI(url), object, { headers: this.getBarearHeader() }).toPromise();
  }
  //Upload File
  /**
   *
   * deleteService: function used to delete a record from the table with help of unique id
   *
   * @param uniqueId
   * @param serviceId
   */
  deleteService(
    serviceId: any,
    uniqueId: any,
    queryParams?: { [key: string]: any },
    options?: { skipAuditPrefetch?: boolean }
  ) {
    let url: string = `${this.BASE_URL}/` + serviceId + `/` + uniqueId;
    if (queryParams && typeof queryParams === 'object') {
      const queryString = Object.keys(queryParams)
        .filter((key) => queryParams[key] !== undefined && queryParams[key] !== null && queryParams[key] !== '')
        .map((key) => `${encodeURIComponent(key)}=${encodeURIComponent(String(queryParams[key]))}`)
        .join('&');
      if (queryString) {
        url += `?${queryString}`;
      }
    }
    const beforeValuePromise =
      options?.skipAuditPrefetch === true
        ? Promise.resolve(null)
        : this.getEntityBeforeDelete(serviceId, uniqueId);
    const promise = this.http.delete(encodeURI(url), { headers: this.getBarearHeader() }).toPromise();

    // Log audit after successful deletion (non-blocking)
    promise.then((response: any) => {
      if (response && (response.code === '0000' || response.code === undefined)) {
        // Use setTimeout to make this truly async and non-blocking
        setTimeout(() => {
          // Try to get entity before deletion for audit logging (async)
          // const beforeValuePromise = this.getEntityBeforeDelete(serviceId, uniqueId);
          beforeValuePromise.then((beforeValue: any) => {
            this.logAuditAction('DELETE', serviceId, { id: uniqueId }, response, beforeValue);
          });
        }, 0);
      }
    }).catch(() => {
      // Error handling is done by caller
    });

    return promise;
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

  public getLoginHeader(usercredential: any, rememberMe = false): HttpHeaders {
    return new HttpHeaders({
      'Content-Type': 'application/json',
      'channel': 'WEB',
      'Authorization': 'Basic ' + usercredential,
      'Remember-Me': rememberMe ? 'true' : 'false',
    });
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

  /**
   * Log audit action (internal helper method)
   */
  private logAuditAction(
    action: string,
    serviceId: string,
    object: any,
    response: any,
    beforeValue: any
  ): void {
    const auditService = this.getAuditService();
    if (!auditService) return;

    try {
      const entityInfo = this.extractEntityInfoFromServiceId(serviceId);

      auditService.logAction({
        action: action as any,
        entityType: entityInfo.type,
        entityId: object.id || object.entityId || object[entityInfo.idField],
        entityName: object.name || object.entityName || object[entityInfo.nameField],
        beforeValue: beforeValue,
        afterValue: action === 'DELETE' ? null : (response.data || response || object),
        result: 'SUCCESS' as any,
        metadata: {
          serviceId,
          action
        }
      });
    } catch (error) {
      // Silently fail - audit logging should never break operations
      console.error('Error logging audit action:', error);
    }
  }

  /**
   * Extract entity info from service ID
   */
  private extractEntityInfoFromServiceId(serviceId: string): {
    type: string;
    idField: string;
    nameField: string;
  } {
    const serviceMap: { [key: string]: { type: string; idField: string; nameField: string } } = {
      'asset': { type: 'ASSET', idField: 'assetId', nameField: 'assetName' },
      'assets': { type: 'ASSET', idField: 'assetId', nameField: 'assetName' },
      'contract': { type: 'CONTRACT', idField: 'id', nameField: 'name' },
      'contracts': { type: 'CONTRACT', idField: 'id', nameField: 'name' },
      'vendor': { type: 'VENDOR', idField: 'vendorId', nameField: 'name' },
      'vendors': { type: 'VENDOR', idField: 'vendorId', nameField: 'name' },
      'user': { type: 'USER', idField: 'userId', nameField: 'firstName' },
      'users': { type: 'USER', idField: 'userId', nameField: 'firstName' },
      'role': { type: 'ROLE', idField: 'roleId', nameField: 'roleName' },
      'roles': { type: 'ROLE', idField: 'roleId', nameField: 'roleName' },
      'department': { type: 'DEPARTMENT', idField: 'id', nameField: 'name' },
      'departments': { type: 'DEPARTMENT', idField: 'id', nameField: 'name' },
      'organization': { type: 'ORGANIZATION', idField: 'id', nameField: 'name' },
      'organizations': { type: 'ORGANIZATION', idField: 'id', nameField: 'name' }
    };

    const normalizedId = serviceId.toLowerCase().split('/')[0];
    return serviceMap[normalizedId] || { type: 'UNKNOWN', idField: 'id', nameField: 'name' };
  }

  /**
   * Get entity before update (for audit logging)
   */
  private async getEntityBeforeUpdate(serviceId: string, entityId: string): Promise<any> {
    try {
      // Try to fetch current value before update
      const url = `${this.BASE_URL}/${serviceId}/${entityId}`;
      const response = await this.http.get(encodeURI(url), { headers: this.getBarearHeader() }).toPromise();
      return response;
    } catch (error) {
      // If we can't get before value, return null
      return null;
    }
  }

  /**
   * Get entity before delete (for audit logging)
   */
  private async getEntityBeforeDelete(serviceId: string, entityId: string): Promise<any> {
    try {
      // Try to fetch current value before delete
      const url = `${this.BASE_URL}/${serviceId}/${entityId}`;
      const response = await this.http.get(encodeURI(url), { headers: this.getBarearHeader() }).toPromise();
      return response;
    } catch (error) {
      // If we can't get before value, return null
      return null;
    }
  }

getUserData(): any {
  const user = localStorage.getItem('astarax_user');
  return user ? JSON.parse(user) : null;
}

getUserRole(): string {
  return localStorage.getItem('asatrax_rolename') || '';
}

isTechnician(): boolean {
  return this.getUserRole().toLowerCase() === 'technician';
}

isAdmin(): boolean {
  const role = this.getUserRole().toLowerCase();
  return role === 'admin' || role === 'superadmin';
}

isSalesUser(): boolean {
  return this.getUserRole().toLowerCase() === 'sales';
}

isQualityUser(): boolean {
  return this.getUserRole().toLowerCase() === 'quality';
}

hasRole(roleName: string): boolean {
  return this.getUserRole().toLowerCase() === roleName.toLowerCase();
}


// ── Add exportService to your auth/http service ────────────────────────────
// In your AuthService or HttpService, add this method alongside queryService:

exportService(endpoint: string, payload: any): Promise<Blob> {
  const url = `${this.BASE_URL}/${endpoint}`;
  return this.http.post(url, payload, {
    headers: this.getBarearHeaderToFileUpload(),
    responseType: 'blob',           // ← tells HttpClient to return raw bytes
  }).toPromise() as Promise<Blob>;
}
}
