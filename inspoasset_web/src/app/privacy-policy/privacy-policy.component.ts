import { Component, OnInit } from '@angular/core'
import { FormBuilder, FormGroup } from '@angular/forms';
import { Router } from '@angular/router';
import { NotifierService } from 'angular-notifier';
import { AuthService } from 'src/app/services/auth.service';


@Component({
  selector: 'app-privacy-policy',
  templateUrl: './privacy-policy.component.html',
  styleUrls: ['./privacy-policy.component.scss']
})
export class PrivacyPolicyComponent implements OnInit {

  public tcForm!: FormGroup;
  editorData!: string;



  private readonly notifier: NotifierService;


  constructor(private formBuilder: FormBuilder, notifierService: NotifierService, private auth: AuthService, private routes: Router) {
    this.notifier = notifierService;




  }

ngOnInit(): void {

}
}
