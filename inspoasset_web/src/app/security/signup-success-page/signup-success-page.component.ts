import { Component } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { LangService } from 'src/app/lang.service';

@Component({
  selector: 'app-signup-success-page',
  templateUrl: './signup-success-page.component.html',
  styleUrls: ['./signup-success-page.component.scss']
})
export class SignupSuccessPageComponent {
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
