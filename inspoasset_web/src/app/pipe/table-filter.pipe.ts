import { Pipe, PipeTransform } from '@angular/core';

@Pipe({
  name: 'tableFilter'
})
export class TableFilterPipe implements PipeTransform {

  transform(list: any[], value: string) {
    return value ? list.filter(item => item.gender === value) : list;
  }

}
// <div class="form-group">
//   <strong>Gender</strong>
//   <select class="form-control"
//           [(ngModel)]="gender">
//     <option></option>
//     <option value="male">Male</option>
//     <option value="female">Female</option>
//   </select>
// </div>