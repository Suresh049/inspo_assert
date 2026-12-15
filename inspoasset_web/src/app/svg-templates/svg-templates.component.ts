import { Component } from '@angular/core';

@Component({
  selector: 'app-svg-templates',
  templateUrl: './svg-templates.component.html',
  styleUrls: ['./svg-templates.component.scss'],
  inputs : ['type']
})
export class SvgTemplatesComponent {

  type !: string;
  width : any = 20;
  height : any = 20;

}
