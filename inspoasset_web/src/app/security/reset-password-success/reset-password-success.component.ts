import { LangService } from './../../lang.service';
import { ActivatedRoute } from '@angular/router';
import { Component, OnInit } from '@angular/core';

@Component({
  selector: 'app-reset-password-success',
  templateUrl: './reset-password-success.component.html',
  styleUrls: ['./reset-password-success.component.scss']
})
export class ResetPasswordSuccessComponent implements OnInit {
  langRoute: any;

  constructor(private lang:LangService, private route:ActivatedRoute) {
    this.route.params.subscribe((params:any) =>{
      let l = params["language"];
      this.langRoute=l;
      lang.changeLang(l);
      this.langRoute = lang.getLanguage();
    })
  }

  ngOnInit(): void {
  }

}
