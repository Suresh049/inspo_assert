import { Pipe, PipeTransform } from '@angular/core';

@Pipe({
  name: 'inrFormat'
})
export class InrFormatPipe implements PipeTransform {
  transform(value: number | any): string {
    if(typeof value === "string"){
      value = +value;
    }
    if (value >= 1000) {
      const suffixes = ['', 'k', 'M', 'B', 'T'];
      const suffixIndex = Math.floor(Math.log10(value) / 3);
      const shortValue = (value / Math.pow(1000, suffixIndex));
      return `${shortValue}${suffixes[suffixIndex]}`;
    }
    console.log(value);
    return value!=null ? value.toString() : value;
  }
}
