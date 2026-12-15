import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup } from '@angular/forms';
import { Router } from '@angular/router';
import { NotifierService } from 'angular-notifier';
import { AuthService } from 'src/app/services/auth.service';

@Component({
  selector: 'app-terms-and-conditions',
  templateUrl: './terms-and-conditions.component.html',
  styleUrls: ['./terms-and-conditions.component.scss']
})
export class TermsAndConditionsComponent implements OnInit {




  private readonly notifier: NotifierService;

  constructor(private formBuilder: FormBuilder, notifierService: NotifierService,private auth: AuthService, private routes: Router) {
    this.notifier = notifierService;




  }



 

  ngOnInit(): void {
  }





}
