import { Validators } from '@angular/forms';
import { FormBuilder } from '@angular/forms';
import { FormGroup } from '@angular/forms';
import { NotifierService } from 'angular-notifier';
import { NgbModal } from '@ng-bootstrap/ng-bootstrap';
import { AuthService } from '../../services/auth.service';
import { Component, OnInit } from '@angular/core';


export class EmailTemplate {
  mailTemplateId!:string;
  subject!:string;
  mailTemplate!:string;
  versionNo!:number;
}



@Component({
  selector: 'app-email-template',
  templateUrl: './email-template.component.html',
  styleUrls: ['./email-template.component.scss']
})
export class EmailTemplateComponent implements OnInit {

  emailTemplateForm!:FormGroup;
  searchMail: any;
  emailTemplates:any[] = [];
  p: any;
  private readonly notifier: NotifierService;
  public modal: any;
  constructor(private auth: AuthService, private modalService: NgbModal,private fb: FormBuilder,  notifierService: NotifierService) {
    this.notifier = notifierService;
  }

  ngOnInit(): void {
    this.queryEmailTemplates();
    this.formValidate();
  }


  formValidate(): FormGroup {
    return this.emailTemplateForm = this.fb.group({
      mailTemplateId: [null, [Validators.required]],
      subject: [null, [Validators.required]],
      mailTemplate: [null, [Validators.required]],
    })
  }

  public queryEmailTemplates(): void {
    this.auth.openSpinner();
    this.auth.queryService("emailTemplates", {}).then((data: any) => {
      this.auth.closeSpinner();
      this.emailTemplates = data;
    }).catch((err: any) => {
      this.auth.closeSpinner();
      console.log(err);
    });
  }






  openNew(content: any, row:any) {
    this.emailTemplateForm.reset();
    this.emailTemplateForm.patchValue(row);
    let d = { ariaLabelledBy: 'modal-basic-title', size: 'md' };
    this.modalService.open(content, d).result.then((result: any) => {
      //this.closeResult = `Closed with: ${result}`; { size: 'lg' }
    }, (reason: any) => {
      //this.closeResult = `Dismissed ${this.getDismissReason(reason)}`;
    });
  }

  updateEmailTemplate(){
    this.auth.openSpinner();
    this.auth.updateService("emailTemplate", this.emailTemplateForm.value).then((data: any) => {
      this.auth.closeSpinner();
     if(data.code === '0000'){
      this.notifier.notify("success", "Successfully updated");
      this.queryEmailTemplates();
     }else{
      this.notifier.notify("error", "Not able to update the email template");
     }
     this.modalService.dismissAll();
    }).catch((err: any) => {
      this.auth.closeSpinner();
      console.log(err);
    });
  }
}
