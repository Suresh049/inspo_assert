
import { IncidentComponent } from './incident/incident.component';
import { AssetListComponent } from './asset/asset-list/asset-list.component';
import { EmailTemplateComponent } from './security/email-template/email-template.component';
import { NgModule,Component } from '@angular/core';
import { RouterModule,Routes } from '@angular/router';
import { HomeComponent } from './home/home.component';
import { CityComponent } from './master/city/city.component';
import { CountryComponent } from './master/country/country.component';
import { RoleComponent } from './master/role/role.component';
import { StateComponent } from './master/state/state.component';
import { MyprofileComponent } from './myprofile/myprofile.component';
import { ChangepwdComponent } from './security/changepwd/changepwd.component';
import { ForgotComponent } from './security/forgot/forgot.component';
import { LoginComponent } from './security/login/login.component';
import { LoginRedirect } from './services';
import { EnsureAuthenticated } from './services/ensure-authenticated.service';
import { UserComponent } from './master/user/user.component';
import { AdminDashboardComponent } from './dashboard/admin-dashboard/admin-dashboard.component';
import { DepartmentComponent } from './master/department/department.component';

import { PasswordSetupComponent } from './security/password-setup/password-setup.component';
import { OtpValidateComponent } from './security/otp-validate/otp-validate.component';
import { CreateNewPasswordComponent } from './security/create-new-password/create-new-password.component';
import { MailConfirmationComponent } from './security/mail-confirmation/mail-confirmation.component';
import { NotificationComponent } from './master/notification/notification.component';
import { ResetPasswordSuccessComponent } from './security/reset-password-success/reset-password-success.component';
import { ResetPasswordComponent } from './security/reset-password/reset-password.component';
import { SettingsComponent } from './security/settings/settings.component';
import { ForgetPassConfimationComponent } from './security/forget-pass-confimation/forget-pass-confimation.component';

import { Status504Component } from './services/http-error-status/status504/status504.component';
import { AssetTypeComponent } from './master/asset-type/asset-type.component';
import { AssetStateComponent } from './master/asset-state/asset-state.component';
import { BranchComponent } from './master/branch/branch.component';
import { AssetTransferComponent } from './master/asset-transfer/asset-transfer.component';
import { ManufacturerComponent } from './master/manufacturer/manufacturer.component';

import { ContractTypeComponent } from './master/contract-type/contract-type.component';
import { DisposalMethodComponent } from './master/disposal-method/disposal-method.component';
import { VendorComponent } from './master/vendor/vendor.component';
import { ModelComponent } from './master/model/model.component';
import { RegisterComponent } from './security/register/register.component';
import { OrgDetailsComponent } from './security/org-details/org-details.component';
import { BuildingsComponent } from './master/buildings/buildings.component';
import { RoomsComponent } from './master/rooms/rooms.component';
import { SourcefundComponent } from './master/sourcefund/sourcefund.component';
import { TerritoryComponent } from './master/territory/territory.component';
import { GeographicalComponent } from './master/geographical/geographical.component';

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
import { ContractdetailsComponent } from './contract/contractdetails/contractdetails.component';
import { InsurancedetailsComponent } from './insurance/insurancedetails/insurancedetails.component';
import { AssetDetailComponent } from './asset/asset-detail/asset-detail.component';
import { AssetCreateComponent } from './asset/asset-create/asset-create.component';
import { InsuranceComponent } from './insurance/insurance.component';
import { IncidentdetailsComponent } from './incident/incidentdetails/incidentdetails.component';
import { ContractComponent } from './contract/contract.component';
import { CaseComponent } from './case/case.component';
import { CaseDetailComponent } from './case/case-detail/case-detail.component';
import { SpareComponent } from './master/spare/spare.component';
import { TimeZoneComponent } from './master/time-zone/time-zone.component';
import { FinancialYearComponent } from './financial-year/financial-year.component';
import { CategoryComponent } from './master/category/category.component';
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
import { AuthGuardService } from './services/auth-guard.service';
import { ComplaintComponent } from './master/complaint/complaint.component';
import { QcConfigComponent } from './quality/qc-config/qc-config.component';
import { TransferStockLogComponent } from './quality/transfer-stock-log/transfer-stock-log.component';
import { UnitsComponent } from './master/units/units.component';


const routes: Routes = [



  { path: '',redirectTo: 'en/login',pathMatch: 'full' },

  {
    path: ':language/login',
    component: LoginComponent,
    data: {
      title: 'Login Page'
    }
  },

  {
    path: ':language/registration',
    component: RegisterComponent,
    data: {
      title: 'Login Page'
    }
  },



  {
    path: ':language/terms',
    component: TermsAndConditionsComponent,
    data: {
      title: 'Terms & Conditions'
    }
  },


  {
    path: ':language/policy',
    component: PrivacyPolicyComponent,
    data: {
      title: 'Privacy Policy'
    }
  },


  {
    path: ':language/signup-success',
    component: SignupSuccessPageComponent,
    data: {
      title: 'signup success'
    }
  },

  {
    path: ':language/password-setup',
    component: PasswordSetupComponent,
    data: {
      title: 'Password Setup'
    }
  },


  {
    path: ':language/otp-validation/:path',
    canActivate: [LoginRedirect,EnsureAuthenticated],
    component: OtpValidateComponent,

    data: {
      title: 'otp-validation'
    }

  },

  {
    path: ':language/createPassword',
    component: CreateNewPasswordComponent,
    data: {
      title: 'Create New Password'
    }
  },

  {
    path: ':language/resendActivationLink',
    component: MailConfirmationComponent,
    data: {
      title: 'Confirmation Welcome Mail'
    }
  },
  {
    path: ':language/resendActivation',
    component: ForgetPassConfimationComponent,
    data: {
      title: 'Confirmation Forgot Mail'
    }
  },

  {
    path: ':language/reset-password-success',
    component: ResetPasswordSuccessComponent,
    data: {
      title: 'Reset Password Success'
    }
  },

  {
    path: ':language/reset-password',
    component: ResetPasswordComponent,
    data: {
      title: 'Reset Password'
    }
  },
  {
    path: ':language/forgot-password',
    component: ForgotComponent,
    data: {
      title: 'Forgot Password'
    }
  },
  //ERROR STATUS URLS
  {
    path: 'status-504',
    component: Status504Component,
    data: {
      title: '504'
    }
  },

  {
    path: ':language/org-details',
    data: {
      title: 'Organization Details'
    },
    canActivate: [LoginRedirect,EnsureAuthenticated],
    component: OrgDetailsComponent,
  },




  {
    path: ':language/home',
    component: HomeComponent,
    canActivate: [LoginRedirect,EnsureAuthenticated],
    data: {
      title: 'Home'
    },
    children: [
      {
        path: 'dashboard',
        data: {
          title: 'Dashboard'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: AdminDashboardComponent,
      },
      {
        path: 'asset-list',
        data: {
          title: 'Assets'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: AssetListComponent
      },
      {
        path: 'asset-create',
        data: {
          title: 'Create Asset'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: AssetCreateComponent
      },
      {
        path: 'asset-edit/:assetId',
        data: {
          title: 'Edit Asset'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: AssetCreateComponent
      },
      {
        path: 'financial-year',
        data: {
          title: 'Financial Year'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: FinancialYearComponent
      },
      {
        path: 'spare',
        data: {
          title: 'Spare'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: SpareComponent
      },

      {
        path: 'services',
        data: {
          title: 'Services'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: VendorserviceComponent
      },

      {
        path: 'contractdetails/:contractId',
        data: {
          title: 'contractdetails'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: ContractdetailsComponent
      },

      {
        path: 'insurancedetails/:insuranceId',
        data: {
          title: 'insurancedetail'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: InsurancedetailsComponent
      },

      {
        path: 'asset-detail/:assetId',
        data: {
          title: 'Asset'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: AssetDetailComponent
      },
      {
        path: 'robot-list',
        data: {
          title: 'Robots'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: RobotListComponent
      },
      {
        path: 'robot-detail/:assetId',
        data: {
          title: 'Robot'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: RobotDetailComponent
      },

      {
        path: 'tickets',
        redirectTo: 'incident',
        pathMatch: 'full'
      },
      {
        path: 'incident',
        data: {
          title: 'Incident'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: IncidentComponent
      },

      {
        path: 'insurance',
        data: {
          title: 'insurance'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: InsuranceComponent
      },
      {
        path: 'maintenance',
        data: {
          title: 'Maintenance'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: MaintenanceComponent
      },

     // AFTER
{
  path: 'inspection-forms',
  pathMatch: 'full',                          // ← add this
  data: { title: 'Inspection Forms' },
  canActivate: [LoginRedirect, EnsureAuthenticated],
  component: InspectionFormListComponent
},
{
  path: 'inspection-forms/create',
  data: { title: 'Create Inspection Form' },
  canActivate: [LoginRedirect, EnsureAuthenticated],
  component: InspectionFormCreateComponent
},
{
  path: 'inspection-forms/edit/:formId',
  data: { title: 'Edit Inspection Form' },
  canActivate: [LoginRedirect, EnsureAuthenticated],
  component: InspectionFormCreateComponent
},
      {
        path: 'inspection-form/:formId',
        data: { title: 'Inspection Form' },
        canActivate: [LoginRedirect, EnsureAuthenticated],
        component: InspectionFormEditorComponent
      },
      {
        path: 'inspections',
        data: { title: 'Inspections' },
        canActivate: [LoginRedirect, EnsureAuthenticated],
        component: InspectionListComponent
      },
      {
        path: 'inspection/create',
        data: { title: 'Create Inspection' },
        canActivate: [LoginRedirect, EnsureAuthenticated],
        component: InspectionCreateComponent
      },
      {
        path: 'inspection/:inspectionId',
        data: { title: 'Inspection' },
        canActivate: [LoginRedirect, EnsureAuthenticated],
        component: InspectionDetailComponent
      },
      {
        path: 'inspection-schedules',
        data: { title: 'Inspection Schedules' },
        canActivate: [LoginRedirect, EnsureAuthenticated],
        component: InspectionScheduleListComponent
      },

      {
        path: 'incident-details',
        data: {
          title: 'Incident details'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: IncidentdetailsComponent
      },
      {
        path: 'asset-type',
        data: {
          title: 'Asset-Types'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: AssetTypeComponent
      },
      {
        path: 'asset-state',
        data: {
          title: 'Asset-States'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: AssetStateComponent
      },

      {
        path: 'service-types',
        data: {
          title: 'service-types'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: VendorServicetypesComponent
      },

      {
        path: 'general-ledger',
        data: {
          title: 'General Ledger'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: GeneralledgerComponent
      },




      {
        path: 'room',
        data: {
          title: 'Rooms'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: RoomsComponent
      },

      {
        path: 'building',
        data: {
          title: 'Buildings'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: BuildingsComponent
      },

      {
        path: 'category',
        data: {
          title: 'Category'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: CategoryComponent
      },

      {
        path: 'barcode-generator',
        data: {
          title: 'barcode-generator'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: BarcodeGeneratorComponent
      },

      {
        path: 'vendor',
        data: {
          title: 'Vendors'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: VendorComponent
      },

      {
        path: 'funding',
        data: {
          title: 'Sourcefunds'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: SourcefundComponent
      },


      {
        path: 'models',
        data: {
          title: 'Models'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: ModelComponent
      },

      {
        path: 'sites',
        data: {
          title: 'Branchs'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: BranchComponent
      },

      {
        path: 'asset-audit',
        data: {
          title: 'Asset Audit'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: AssetAuditComponent
      },
      {
        path: 'create-audit/:auditId',
        data: {
          title: 'Asset Audit'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: CreateAuditComponent
      },

      {
        path: 'audit-details/:auditId',
        data: {
          title: 'Asset Audit'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: AssetAuditDetailsComponent
      },


      {
        path: 'asset-transfer',
        data: {
          title: 'Asset-Transfers'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: AssetTransferComponent
      },

      {
        path: 'organization',
        data: {
          title: 'Organization'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: OrganizationComponent
      },

      {
        path: 'manufacturers',
        data: {
          title: 'Manufacturers'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: ManufacturerComponent
      },

      {
        path: 'contract',
        data: {
          title: 'Contracts'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: ContractComponent
      },

      {
        path: 'cases',
        data: {
          title: 'Cases'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: CaseComponent
      },

      {
        path: 'case-detail/:caseId',
        data: {
          title: 'Case Details'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: CaseDetailComponent
      },

      {
        path: 'contract-type',
        data: {
          title: 'Contract-Types'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: ContractTypeComponent
      },
      {
        path: 'disposal-method',
        data: {
          title: 'Disposal Method'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: DisposalMethodComponent
      },
      {
        path: 'auction',
        data: {
          title: 'Auctions'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: AuctionComponent
      },
      {
        path: 'auction/:auctionId',
        data: {
          title: 'Auction Detail'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: AuctionDetailComponent
      },
      {
        path: 'bidder',
        data: {
          title: 'Bidders'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: BidderComponent
      },
      {
        path: 'bidder/:bidderId',
        data: {
          title: 'Bidder Detail'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: BidderDetailComponent
      },
      {
        path: 'disposal-record',
        data: {
          title: 'Disposal Records'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: DisposalRecordComponent
      },
      {
        path: 'disposal-record/:disposalId',
        data: {
          title: 'Disposal Record Detail'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: DisposalRecordDetailComponent
      },

      {
        path: 'question',
        data: {
          title: 'question'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: QuestionsComponent
      },

      {
        path: 'notifications',
        data: {
          title: 'Notifications'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: NotificationComponent,
      },
      {
        path: 'department',
        data: {
          title: 'Departments'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: DepartmentComponent,
      },
      {
        path: 'setting',
        data: {
          title: ''
        },
        component: SettingsComponent,
      },
      {
        path: 'myprofile',
        data: {
          title: 'MyProfile'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: MyprofileComponent,
      },
      {
        path: 'user',
        data: {
          title: 'User'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: UserComponent
      },
      {
        path: 'role',
        data: {
          title: 'Role'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: RoleComponent
      },

      {
        path: 'timeZone',
        data: {
          title: 'Time Zone'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: TimeZoneComponent
      },
      {
        path: 'geographical',
        data: {
          title: 'Geographical'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: GeographicalComponent
      },
      {
        path: 'admin-overview',
        data: {
          title: 'Admin'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: AdminOverviewComponent
      },
      {
        path: 'audit-logs',
        data: {
          title: 'Audit Logs'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: AuditLogsComponent
      },
      {
        path: 'audit-reports',
        data: {
          title: 'Audit Reports'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: AuditReportsComponent
      },
      {
        path: 'conflict-of-interest',
        data: {
          title: 'Conflict of Interest'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: ConflictOfInterestComponent
      },
      {
        path: 'attribute-definitions',
        data: {
          title: 'Attribute Definitions'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: AttributeDefinitionsComponent
      },
      {
        path: 'reports-overview',
        data: {
          title: 'Reports'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: ReportsOverviewComponent
      },
      {
        path: 'reports',
        data: {
          title: 'Reports'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: ReportsComponent
      },
       {
        path: 'customer',
        data: {
          title: 'Customer'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: CustomerComponent
      },
      {
        path: 'product',
        data: {
          title: 'Product'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: ProductComponent
      },
      {
        path: 'check-point',
        data: {
          title: 'Check Point'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: CheckPointComponent
      },
      {
        path: 'product-rules',
        data: {
          title: 'Product Rules'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: ProductRulesComponent
      },
      {
        path: 'quality-inspection',
        data: {
          title: 'Quality Inspection'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: QualityInspectionComponent
      },
       {
        path: 'complaint',
        data: {
          title: 'Complaint'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: ComplaintComponent
      },
      {
        path: 'qc-config',
        data: {
          title: 'QC Config'
        },
        canActivate: [LoginRedirect, EnsureAuthenticated],
        component: QcConfigComponent
      },
      {
        path: 'transfer-stock-log',
        data: {
          title: 'Transfer Stock Log'
        },
        canActivate: [LoginRedirect, EnsureAuthenticated],
        component: TransferStockLogComponent
      },
      {
        path: 'units',
        data: {
          title: 'Units'
        },
        canActivate: [LoginRedirect,EnsureAuthenticated],
        component: UnitsComponent
      },
    ]
  }

];

@NgModule({
  imports: [RouterModule.forRoot(routes)],
  exports: [RouterModule]
})
export class AppRoutingModule {

}
