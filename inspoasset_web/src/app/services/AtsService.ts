import { Injectable } from '@angular/core';
import { AuthService } from './auth.service';
import { BehaviorSubject } from 'rxjs';
import { AtsConstants } from './AtsConstants';

@Injectable({
  providedIn: 'root'
})
export class AtsService {

  constructor() {}

  AUDIT_STATUS = [
    {id : AtsConstants.SCHEDULED , color : "#00baff"},
    {id : AtsConstants.INPROGRESS , color : "#00baff"},
    {id : AtsConstants.CANCELLED , color : "#ee3158"},
    {id : AtsConstants.SCANNED , color : "#72c052"},
    {id : AtsConstants.PENDING , color : "#ee3158"},
  ]

  LIST_VALUE = new BehaviorSubject([]);

  getAuditStatusColor(id : string){
    const find = this.AUDIT_STATUS.find(c=> c.id === id);
    return find ? find.color : '"#00baff"';
  }



}
