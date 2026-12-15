import { Injectable } from '@angular/core';
import { AuthService } from './auth.service';

@Injectable()
export class CommonService {

  screenMode: string = 'NEW';
  save:boolean = false;
  update:boolean = false;

  constructor(private auth: AuthService) {

  }

  keys(object: {}) {
    return Object.keys(object);
  }

  setScreenMode(mode:any) {
    this.screenMode = mode;
  }

  getScreenMode() {
    return this.screenMode;
  }


  isSaved(){
    return this.save;
  }


  setSaved(v:any){
    this.save = v;
  }

  rowData = []
  setRowData(data:any){
    this.rowData = data;
  }
  getRowData(){
    return this.rowData;
  }


}
