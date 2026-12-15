import { Injectable } from '@angular/core';
import { FormGroup } from '@angular/forms';

@Injectable({
  providedIn: 'root'
})
export class FormValidationService {

  isFormValid(form : FormGroup , control : string){
    return form.controls[control].invalid && (form.controls[control].dirty || form.controls[control].touched);
  }

  isRequired(form : FormGroup , control : string){
    return form.controls[control].errors!['required'];
  }

}
