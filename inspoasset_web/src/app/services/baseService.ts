import { FormGroup } from "@angular/forms";


export interface baseService{

  delete() : void;
  setData(row: any, form: FormGroup) : void;
  update(row: any, form: FormGroup , e: any) : void;
  save(form : FormGroup , e : any) : void;
  query(row : any) :void;
  view() : void;
  newData() :void
}
