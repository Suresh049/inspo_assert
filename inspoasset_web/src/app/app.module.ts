 import { LoggingInterceptor } from './services/interceptors/logging.interceptor';
import { httpInterceptorProviders } from './services/interceptors';
import { CUSTOM_ELEMENTS_SCHEMA, DEFAULT_CURRENCY_CODE, NgModule, NO_ERRORS_SCHEMA, Component } from '@angular/core';
import { BrowserModule } from '@angular/platform-browser';
import { AppRoutingModule } from './app-routing.module';
import { AppComponent, DateFormatPipe, DateTimeFormatPipe } from './app.component';
import { LoginComponent } from './security/login/login.component';
import { AuthService } from './services/auth.service';
import { EnsureAuthenticated } from './services/ensure-authenticated.service';
import { CommonService, LoginRedirect } from './services';
import { CommonModule, CurrencyPipe, DatePipe, DecimalPipe, HashLocationStrategy, LocationStrategy } from '@angular/common';
import { NotifierModule, NotifierOptions, NotifierService } from 'angular-notifier';
import { ProjectExcelService } from './services/projectexcel.service';
import { RouterModule } from '@angular/router';
import { HttpModule } from '@angular/http';
import { NgxPaginationModule } from 'ngx-pagination';
import { NgbModal, NgbModule, NgbRating, NgbModalConfig } from '@ng-bootstrap/ng-bootstrap';
import { FormsModule, ReactiveFormsModule } from '@angular/forms';
import { NgxSpinnerModule } from 'ngx-spinner';
import { NgSelectModule } from '@ng-select/ng-select';
import { Ng2SearchPipeModule } from 'ng2-search-filter';
import { ChangepwdComponent } from './security/changepwd/changepwd.component';
import { ForgotComponent } from './security/forgot/forgot.component';
import { CountryComponent } from './master/country/country.component';
import { StateComponent } from './master/state/state.component';
import { CityComponent } from './master/city/city.component';
import { CurdlayoutComponent } from './master/curdlayout/curdlayout.component';
import { MyprofileComponent } from './myprofile/myprofile.component';
import { RoleComponent } from './master/role/role.component';
import { HomeComponent } from './home/home.component';
import { BrowserAnimationsModule } from '@angular/platform-browser/animations';
import { HttpClient, HttpClientModule, HTTP_INTERCEPTORS } from '@angular/common/http';
import { ChartModule } from 'angular-highcharts';
import { HighchartsChartModule } from 'highcharts-angular';
import { SliderModule } from 'ngx-slider';
import { UserComponent } from './master/user/user.component';
import { AlertModule } from 'ngx-bootstrap/alert';
import { AdminDashboardComponent } from './dashboard/admin-dashboard/admin-dashboard.component';
  import { DepartmentComponent } from './master/department/department.component';

import { OtpValidateComponent } from './security/otp-validate/otp-validate.component';
import { PasswordSetupComponent } from './security/password-setup/password-setup.component';
import { NgOtpInputModule } from 'ng-otp-input';
import { CreateNewPasswordComponent } from './security/create-new-password/create-new-password.component';
import { MailConfirmationComponent } from './security/mail-confirmation/mail-confirmation.component';
import { NotificationComponent } from './master/notification/notification.component';
import { ResetPasswordSuccessComponent } from './security/reset-password-success/reset-password-success.component';
import { ResetPasswordComponent } from './security/reset-password/reset-password.component';
import { TimeAgoPipe } from './pipe/day-ago-pipe';
import { TableFilterPipe } from './pipe/table-filter.pipe';
import { AlphabetOnlyDirective } from './directives/alphabet-only.directive';
import { NumberDirective } from './directives/numbers-only.directive';
import { TwoDigitDecimaNumberDirective } from './directives/twodigitdecimalnumber.directive';
import { TimepickerModule } from 'ngx-bootstrap/timepicker';
import { PopoverModule } from 'ngx-bootstrap/popover';
import { TranslateHttpLoader } from "@ngx-translate/http-loader";

export function HttpLoaderFactory(http: HttpClient) {
  return new TranslateHttpLoader(http, "./assets/i18n/", ".json");
}

import { SettingsComponent } from './security/settings/settings.component';
import { EmailTemplateComponent } from './security/email-template/email-template.component';
import { TabsModule } from 'ngx-bootstrap/tabs';
import { ToastrModule } from 'ng6-toastr-notifications';
import { ForgetPassConfimationComponent } from './security/forget-pass-confimation/forget-pass-confimation.component';
import { PdfViewerModule } from 'ng2-pdf-viewer';
import { AssetListComponent } from './asset/asset-list/asset-list.component';
import { AssetCreateComponent } from './asset/asset-create/asset-create.component';
import { IncidentComponent } from './incident/incident.component';
import { Status504Component } from './services/http-error-status/status504/status504.component';
import { NgxImageCompressService } from 'ngx-image-compress';
import { TranslateLoader, TranslateModule } from '@ngx-translate/core';


import { BsDatepickerModule } from 'ngx-bootstrap/datepicker';
import { AssetTypeComponent } from './master/asset-type/asset-type.component';
import { AssetStateComponent } from './master/asset-state/asset-state.component';
import { VendorComponent } from './master/vendor/vendor.component';
import { ContractTypeComponent } from './master/contract-type/contract-type.component';
import { DisposalMethodComponent } from './master/disposal-method/disposal-method.component';

import { ManufacturerComponent } from './master/manufacturer/manufacturer.component';
import { AssetTransferComponent } from './master/asset-transfer/asset-transfer.component';
import { BranchComponent } from './master/branch/branch.component';
import { ModelComponent } from './master/model/model.component';
import { RegisterComponent } from './security/register/register.component';
import { BuildingsComponent } from './master/buildings/buildings.component';
import { RoomsComponent } from './master/rooms/rooms.component';
import { SourcefundComponent } from './master/sourcefund/sourcefund.component';
import { TerritoryComponent } from './master/territory/territory.component';
import { GeographicalComponent } from './master/geographical/geographical.component';
import { OrgDetailsComponent } from './security/org-details/org-details.component';
import { OrganizationComponent } from './organization/organization.component';
import { SignupSuccessPageComponent } from './security/signup-success-page/signup-success-page.component';

import { VendorserviceComponent } from './master/vendorservice/vendorservice.component';
import { GeneralledgerComponent } from './master/generalledger/generalledger.component';
import { VendorServicetypesComponent } from './master/vendor-servicetypes/vendor-servicetypes.component';
import { AssetAuditComponent } from './master/asset-audit/asset-audit.component';
import { AssetAuditDetailsComponent } from './master/asset-audit-details/asset-audit-details.component';
import { QuestionsComponent } from './master/questions/questions.component';

import { TermsAndConditionsComponent } from './terms-and-conditions/terms-and-conditions.component';
import { PrivacyPolicyComponent } from './privacy-policy/privacy-policy.component';
import { IncidentdetailsComponent } from './incident/incidentdetails/incidentdetails.component';
import { AssetDetailComponent } from './asset/asset-detail/asset-detail.component';
import { ContractComponent } from './contract/contract.component';
import { InsuranceComponent } from './insurance/insurance.component';
import { ContractdetailsComponent } from './contract/contractdetails/contractdetails.component';
import { InsurancedetailsComponent } from './insurance/insurancedetails/insurancedetails.component';
import { CaseComponent } from './case/case.component';
import { CaseDetailComponent } from './case/case-detail/case-detail.component';


import { InrFormatPipe } from './pipe/inr-format.pipe';
import { SpareComponent } from './master/spare/spare.component';
import { AtsService } from './services/AtsService';
import { TimeZoneComponent } from './master/time-zone/time-zone.component';
import { FinancialYearComponent } from './financial-year/financial-year.component';
import { CategoryComponent } from './master/category/category.component';
import { SvgTemplatesComponent } from './svg-templates/svg-templates.component';
import { CreateAuditComponent } from './master/create-audit/create-audit.component';
import { BarcodeGeneratorComponent } from './barcode-generator/barcode-generator.component';
import { AdminOverviewComponent } from './admin-overview/admin-overview.component';
import { AuditLogsComponent } from './admin/audit-logs/audit-logs.component';
import { AuditReportsComponent } from './admin/audit-reports/audit-reports.component';
import { ConflictOfInterestComponent } from './admin/conflict-of-interest/conflict-of-interest.component';
import { AttributeDefinitionsComponent } from './admin/attribute-definitions/attribute-definitions.component';
import { ReportsComponent } from './reports/reports.component';
import { ReportsOverviewComponent } from './reports-overview/reports-overview.component';
import { AuctionComponent } from './disposal/auction/auction.component';
import { AuctionDetailComponent } from './disposal/auction-detail/auction-detail.component';
import { BidderComponent } from './disposal/bidder/bidder.component';
import { BidderDetailComponent } from './disposal/bidder-detail/bidder-detail.component';
import { DisposalRecordComponent } from './disposal/disposal-record/disposal-record.component';
import { DisposalRecordDetailComponent } from './disposal/disposal-record-detail/disposal-record-detail.component';
import { InspectionFormListComponent } from './inspection/inspection-form-list/inspection-form-list.component';
import { InspectionFormEditorComponent } from './inspection/inspection-form-editor/inspection-form-editor.component';
import { InspectionListComponent } from './inspection/inspection-list/inspection-list.component';
import { InspectionCreateComponent } from './inspection/inspection-create/inspection-create.component';
import { InspectionDetailComponent } from './inspection/inspection-detail/inspection-detail.component';
import { InspectionScheduleListComponent } from './inspection/inspection-schedule-list/inspection-schedule-list.component';
import { MaintenanceComponent } from './maintenance/maintenance.component';
import { RobotListComponent } from './robot/robot-list/robot-list.component';
import { RobotDetailComponent } from './robot/robot-detail/robot-detail.component';
import { CustomerComponent } from './master/customer/customer.component';
import { ProductComponent } from './master/product/product.component';
import { CheckPointComponent } from './master/check-point/check-point.component';
import { ProductRulesComponent } from './master/product-rules/product-rules.component';
import { QualityInspectionComponent } from './quality/quality-inspection/quality-inspection.component';
import { InspectionFormCreateComponent } from './inspection/inspection-form-create/inspection-form-create.component';
import { ComplaintComponent } from './master/complaint/complaint.component';
import { QcConfigComponent } from './quality/qc-config/qc-config.component';
import { TransferStockLogComponent } from './quality/transfer-stock-log/transfer-stock-log.component';
import { UnitsComponent } from './master/units/units.component';

const notifierDefaultOptions: NotifierOptions = {
  position: {
    horizontal: {
      position: 'right',
      distance: 12
    },
    vertical: {
      position: 'top',
      distance: 12,

      gap: 10
    }
  },
  theme: 'material',
  behaviour: {
    autoHide: 5000,
    onClick: false,
    onMouseover: 'pauseAutoHide',
    showDismissButton: true,
    stacking: 1
  },
  animations: {
    enabled: true,
    show: {
      preset: 'slide',
      speed: 300,
      easing: 'ease'
    },
    hide: {
      preset: 'fade',
      speed: 300,
      easing: 'ease',
      offset: 50
    },
    shift: {
      speed: 300,
      easing: 'ease'
    },
    overlap: 150
  }
};




@NgModule({
  declarations: [
    AppComponent,
    LoginComponent,
    ChangepwdComponent,
    ForgotComponent,
    CityComponent,
    StateComponent,
    CountryComponent,
    CurdlayoutComponent,
    DateTimeFormatPipe,
    DateFormatPipe,
    MyprofileComponent,
    RoleComponent,
    HomeComponent,
    UserComponent,
    AdminDashboardComponent,
    DepartmentComponent,
    InrFormatPipe,
    OtpValidateComponent,
    PasswordSetupComponent,
    CreateNewPasswordComponent,
    MailConfirmationComponent,
    NotificationComponent,
    ResetPasswordSuccessComponent,
    ResetPasswordComponent,
    TimeAgoPipe,
    TableFilterPipe,
    AlphabetOnlyDirective,
    NumberDirective,
    TwoDigitDecimaNumberDirective,
    SettingsComponent,
    Status504Component,
    EmailTemplateComponent,
    ForgetPassConfimationComponent,
    OrgDetailsComponent,
    AssetListComponent,
    AssetCreateComponent,
    IncidentComponent,
    AssetTypeComponent,
    AssetStateComponent,
    CategoryComponent,
    VendorComponent,
    BranchComponent,
    AssetTransferComponent,
    ManufacturerComponent,
    ContractComponent,
    ContractTypeComponent,
    DisposalMethodComponent,
    ModelComponent,
    RegisterComponent,
    BuildingsComponent,
    RoomsComponent,
    SourcefundComponent,
    TerritoryComponent,
    GeographicalComponent,
    OrganizationComponent,
    IncidentdetailsComponent,
    SignupSuccessPageComponent,
    AssetDetailComponent,
    VendorserviceComponent,
    GeneralledgerComponent,
    VendorServicetypesComponent,
    AssetAuditComponent,
    AssetAuditDetailsComponent,
    QuestionsComponent,
    InsuranceComponent,
    ContractdetailsComponent,
    InsurancedetailsComponent,
    CaseComponent,
    CaseDetailComponent,
    TermsAndConditionsComponent,
    PrivacyPolicyComponent,
    SpareComponent,
    TimeZoneComponent,
    FinancialYearComponent,
    SvgTemplatesComponent,
    CreateAuditComponent,
    BarcodeGeneratorComponent,
    AdminOverviewComponent,
    AuditLogsComponent,
    AuditReportsComponent,
    ConflictOfInterestComponent,
    AttributeDefinitionsComponent,
    ReportsComponent,
    ReportsOverviewComponent,
    AuctionComponent,
    AuctionDetailComponent,
    BidderComponent,
    BidderDetailComponent,
    DisposalRecordComponent,
    DisposalRecordDetailComponent,
    InspectionFormListComponent,
    InspectionFormEditorComponent,
    InspectionListComponent,
    InspectionCreateComponent,
    InspectionDetailComponent,
    InspectionScheduleListComponent,
    MaintenanceComponent,
    RobotListComponent,
    RobotDetailComponent,
    CustomerComponent,
    ProductComponent,
    CheckPointComponent,
    ProductRulesComponent,
    QualityInspectionComponent,
    InspectionFormCreateComponent,
    ComplaintComponent,
    QcConfigComponent,
    TransferStockLogComponent,
    UnitsComponent,
  ],
  imports: [
    BrowserModule,
    PdfViewerModule,
    RouterModule,
    AppRoutingModule,
    HttpModule,
    HttpClientModule,
    NgxPaginationModule,
    NgbModule,
    CommonModule,
    FormsModule,
    ReactiveFormsModule,
    NgxSpinnerModule,
    NotifierModule.withConfig(notifierDefaultOptions),
    Ng2SearchPipeModule,
    NgSelectModule,
    BrowserAnimationsModule,
    ChartModule,
    HighchartsChartModule,
    SliderModule,
    AlertModule.forRoot(),
    TimepickerModule.forRoot(),
    PopoverModule.forRoot(),
    NgOtpInputModule,
    NgbModule,
    TabsModule.forRoot(),
    ToastrModule.forRoot(),
    BsDatepickerModule.forRoot(),
    TranslateModule.forRoot({
      loader: {
        provide: TranslateLoader,
        useFactory: HttpLoaderFactory,
        deps: [HttpClient]
      },
      defaultLanguage: 'en',
    })

  ],

  providers: [
  // {provide : AuthService , useClass :AtsService}
  { provide: LocationStrategy, useClass: HashLocationStrategy },
  { provide: DEFAULT_CURRENCY_CODE, useValue: 'INR' },
    LoginRedirect, EnsureAuthenticated, AuthService,
    CommonService, DatePipe, DecimalPipe, CurrencyPipe, NotifierService, ProjectExcelService, NgxImageCompressService,
    // Import interceptor providers
    ...httpInterceptorProviders],
  bootstrap: [AppComponent],
  schemas: [CUSTOM_ELEMENTS_SCHEMA, NO_ERRORS_SCHEMA]
})
export class AppModule { }
