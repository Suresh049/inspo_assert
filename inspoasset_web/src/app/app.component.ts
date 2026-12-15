import { DatePipe } from '@angular/common';
import { Component, Pipe, PipeTransform } from '@angular/core';
import { environment } from '../environments/environment';


@Component({
  selector: 'app-root',
  templateUrl: './app.component.html',
  styleUrls: ['./app.component.scss']
})
export class AppComponent {
  title = 'web';
  envName = environment.name;
  environmentUrl = environment.baseUrl;
  public barLabel: string = "Password strength:";
  constructor() {
    this.envName = environment.name;
    this.environmentUrl = environment.baseUrl;
  }
}



@Pipe({
  name: 'dateFormat'
})
export class DateFormatPipe extends DatePipe implements PipeTransform {
  
  override  transform(value: any, args?: any): any {
    return super.transform(value, 'dd-MMM-yyyy');
  }
}

@Pipe({
  name: 'dateTimeFormat'
})
export class DateTimeFormatPipe extends DatePipe implements PipeTransform {
  override  transform(value: any, args?: any): any {
    return super.transform(value, 'dd-MMM-yyyy hh:mm:ss');
  }

}


declare namespace NodeJS {
  interface TypedArray {

  }
}

