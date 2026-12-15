import { Injectable } from '@angular/core';
import { TranslateService } from '@ngx-translate/core';
import { Router, ActivatedRoute } from '@angular/router';

@Injectable({
  providedIn: 'root'
})
export class LangService {
  public language:string ='en';


  changeLang(lang:string) {
    if(lang == undefined){
      lang = 'en';
    }
    this.language = lang;
    this.translate.use(lang);
  }

  constructor(private translate:TranslateService,  private router: Router, private route: ActivatedRoute ) {

    translate.setDefaultLang('en');
    this.route.params.subscribe((params) => {
      this.language = params["language"];
      if(this.language == undefined){
        this.language = 'en';
        this.changeLang('en');
      }else{
        this.changeLang(this.language);
      }


    });
  }
  getLanguage(){
    return this.language;
  }
}



