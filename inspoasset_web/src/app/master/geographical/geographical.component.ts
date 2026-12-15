import { Component, OnInit } from '@angular/core';
import { LangService } from '../../lang.service';
import { ActivatedRoute } from '@angular/router';

@Component({
  selector: 'app-geographical',
  templateUrl: './geographical.component.html',
  styleUrls: ['./geographical.component.scss']
})
export class GeographicalComponent implements OnInit {
  activeTab: string = 'country';
  langRoute: string = 'en';

  constructor(
    private lang: LangService,
    private route: ActivatedRoute
  ) {}

  private readonly validTabs = ['country', 'state', 'city'];

  ngOnInit(): void {
    this.langRoute = this.lang.getLanguage();
    this.route.params.subscribe((params: any) => {
      let l = params["language"];
      this.lang.changeLang(l);
      this.langRoute = this.lang.getLanguage();
    });
    const tab = this.route.snapshot.queryParamMap.get('tab');
    if (tab && this.validTabs.includes(tab)) {
      this.activeTab = tab;
    }
  }

  setActiveTab(tab: string): void {
    this.activeTab = tab;
  }
}
