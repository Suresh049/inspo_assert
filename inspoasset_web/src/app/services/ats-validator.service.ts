import { Injectable } from '@angular/core';
import { FormControl, FormGroup, ValidationErrors, ValidatorFn } from '@angular/forms';

@Injectable({
  providedIn: 'root'
})
export class AtsValidatorService {

  constructor() { }

  static whiteSpaceValidator()  {
    return (group : FormGroup) => {

      Object.keys(group.controls).forEach(key=>{

        let currentControl = group.get(key);
        let value = currentControl?.value;
        let isString = typeof value === "string";
        console.log(key , ' : ' , value);

        if(isString && value?.length > 0 && value?.trim().length === 0){
            currentControl?.setErrors({whiteSpace : true})
        }else if(!currentControl?.valid){
            currentControl?.setErrors({required : true});
        }
        else{
          currentControl.setErrors(null);
        }
      });
    }
   };


}

