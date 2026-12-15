import { ActivatedRoute } from '@angular/router';
import { LangService } from './../../lang.service';
import { Component, OnInit } from '@angular/core';
import {
  FormBuilder,
  FormControl,
  FormGroup,
  Validators,
} from '@angular/forms';
import { AuthService } from '../../../app/services/auth.service';
import { InspectionService } from '../../../app/services/inspection.service';
import { Inspection, InspectionForm } from '../../../app/models/inspection.model';
import { LocationStrategy, DatePipe } from '@angular/common';
import { Router } from '@angular/router';

@Component({
  selector: 'app-asset-audit-details',
  templateUrl: './asset-audit-details.component.html',
  styleUrls: ['./asset-audit-details.component.scss'],
})
export class AssetAuditDetailsComponent {
  p: any;
  roleId = null;
  public username!: string;
  auditIdValue: any;
  searchEnquiry: any;
  auditForm: any;

  auditInspections: Inspection[] = [];
  showCreateInspectionsModal = false;
  createInspectionsForm!: FormGroup;
  inspectionForms: InspectionForm[] = [];
  inspectionUsers: any[] = [];
  creatingBulk = false;

  constructor(
    private formBuilder: FormBuilder,
    private router: Router,
    private lang: LangService,
    private route: ActivatedRoute,
    private auth: AuthService,
    private inspectionService: InspectionService,
    public datePipe: DatePipe
  ) {
    this.route.params.subscribe((params: any) => {
      let l = params['language'];
      lang.changeLang(l);
      this.auditIdValue = params['auditId'];
    });
  }

  ngOnInit(): void {
    this.queryById(this.auditIdValue);
    this.queryByAuditId(this.auditIdValue);

    if (this.auth.get_loginstatus()) {
      let d = localStorage.getItem('user');
      if (d !== null) {
        var user = JSON.parse(d);
        this.username = user['email'];
        this.roleId = user['roleId'];
      }
    }

    this.auditForm = this.formBuilder.group({
      auditId: [this.auditIdValue],
      assetId: ['', Validators.required],
      status: ['', Validators.required],
      question: [],
    });
    this.createInspectionsForm = this.formBuilder.group({
      formId: [null, Validators.required],
      scheduledDate: ['', Validators.required],
      inspectorId: [null],
    });
    this.inspectionService.getForms().then((data: any) => {
      this.inspectionForms = Array.isArray(data) ? data : (data?.data ?? data?.list ?? []);
    }).catch(() => this.inspectionForms = []);
    this.auth.queryService('users', {}).then((data: any) => {
      this.inspectionUsers = Array.isArray(data) ? data : (data?.data ?? data?.list ?? []);
    }).catch(() => this.inspectionUsers = []);
  }

  assetAuditDataById: any;

  public queryById(id: any): void {
    this.auth
      .queryService('assetAudit/' + id)
      .then((data: any) => {
        this.assetAuditDataById = data;
        this.catergoryValue = this.assetAuditDataById?.category;
        console.log('this.catergoryValue', this.catergoryValue);
        this.queryQuestionsByCat(this.catergoryValue);
        this.loadAuditInspections();
      })
      .catch((err) => {
        console.log(err);
      });
  }

  loadAuditInspections(): void {
    if (!this.auditIdValue) return;
    this.inspectionService.getInspections({ auditId: this.auditIdValue }).then((data) => {
      this.auditInspections = data || [];
    }).catch(() => {
      this.auditInspections = [];
    });
  }

  goToInspectionList(): void {
    const lang = this.lang.getLanguage();
    this.router.navigate([`/${lang}/home/inspections`], { queryParams: { auditId: this.auditIdValue } });
  }

  goToCreateInspection(): void {
    const lang = this.lang.getLanguage();
    this.router.navigate([`/${lang}/home/inspection/create`], { queryParams: { auditId: this.auditIdValue } });
  }

  viewInspection(inspectionId: string | undefined): void {
    if (!inspectionId) return;
    const lang = this.lang.getLanguage();
    this.router.navigate([`/${lang}/home/inspection/${inspectionId}`]);
  }

  openCreateInspectionsModal(): void {
    this.showCreateInspectionsModal = true;
    const today = new Date().toISOString().slice(0, 10);
    this.createInspectionsForm.patchValue({ scheduledDate: today });
  }

  closeCreateInspectionsModal(): void {
    this.showCreateInspectionsModal = false;
    this.createInspectionsForm.reset();
  }

  createInspectionsForAudit(): void {
    if (!this.createInspectionsForm.valid || !this.auditIdValue) return;
    const v = this.createInspectionsForm.getRawValue();
    const body = {
      formId: v.formId,
      scheduledDate: v.scheduledDate || new Date().toISOString().slice(0, 10),
      inspectorId: v.inspectorId || null,
    };
    this.creatingBulk = true;
    this.auth.createService('assetAudit/' + this.auditIdValue + '/inspections', body).then((res: any) => {
      if (res?.code === '0000' || res?.code === undefined) {
        this.closeCreateInspectionsModal();
        this.loadAuditInspections();
      }
    }).catch(() => {}).finally(() => this.creatingBulk = false);
  }

  assetDataById: any;

  queryByAuditId(id: any) {
    this.auth
      .queryService('audit/' + id)
      .then((data: any) => {
        this.assetDataById = data;
      })
      .catch((err) => {
        console.log(err);
      });
  }

  // query asset details by asset id
  assetValues: any;

  public queryAssetValuesByAsstId(id: any): void {
    this.auth.openSpinner();
    this.auth
      .queryService('asset/' + id)
      .then((data: any) => {
        this.auth.closeSpinner();
        this.assetValues = data;
      })
      .catch((err) => {
        console.log(err);
      });
  }

  // query questions details by category id
  questionsDatas: any;

  public queryQuestionsByCat(id: any): void {
    this.auth.openSpinner();
    this.auth
      .queryService('getQuestion/' + id)
      .then((data: any) => {
        this.auth.closeSpinner();
        this.questionsDatas = data;
        console.log('data ->', data);
      })
      .catch((err) => {
        console.log(err);
      });
  }

  astId: any;
  catergoryValue: any;
  openReqApt(id: any) {
    this.astId = id;
    const mdW = document.getElementById('cloneform');
    const body = document.getElementsByTagName('body')[0];
    body.classList.add('modal-open');
    mdW?.classList.remove('hide');
    mdW?.classList.add('show');
    this.queryAssetValuesByAsstId(this.astId);
  }

  closeModal() {
    const mdW = document.getElementById('cloneform');
    mdW?.classList.remove('show');
    mdW?.classList.add('hide');
    this.auditForm.reset();
    this.resetForm();
  }

  resetForm(){
    const a:any = document.getElementById("myForm");
    a.reset();
  }

  // save audit form

  saveAuditForm() {
    this.auditForm.value.assetId = this.astId;
    this.auditForm.value.status = "Audited";

    console.log('form values', this.auditForm.value);

    let value = this.auditForm.value;
    this.auth
      .updateService('auditing', value)
      .then((data: any) => {

        let res = data;
        if(res.code == "0000"){
          this.closeModal();
          this.queryByAuditId(this.auditIdValue);
        }

      })
      .catch((err) => {
        this.auth.closeSpinner();
        console.log(err);
      });
  }

  questionValue: string | any;

  dataV: any;
  arrayVal: any = [];

  questValAns: any;

  getValueQues(dtls: any, questVal: any) {
    console.log('dtls', dtls);
    console.log('questVal', questVal);

    this.questionValue = dtls?.question;
    this.questValAns = questVal;

    let data: any = {};

    data[this.questionValue] = this.questValAns;

    console.log('data', data);

    this.arrayVal.push(data);

    console.log('this.arrayVal', this.arrayVal);

    this.auditForm.value.question = this.arrayVal;
  }
}
