import { Component, OnInit } from '@angular/core';
import { AuthService } from '../services/auth.service';
import * as JsBarcode from 'jsbarcode';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { NgxSpinnerService } from 'ngx-spinner';
import { PdfGeneratorService } from '../services/pdfgenerator.service';

@Component({
  selector: 'app-barcode-generator',
  templateUrl: './barcode-generator.component.html',
  styleUrls: ['./barcode-generator.component.scss']
})
export class BarcodeGeneratorComponent implements OnInit {

  assetAuditData : Array<any> = [];
  searchEnquiry: any;
  page :  number = 0;
  continuationStart: number = 1;
  sequenceCount: number = 100;
  sequence: string[] = [];
  barcodeForm !: FormGroup;

  constructor(private auth :AuthService , private fb : FormBuilder ,
    private pdfgenerator : PdfGeneratorService ,  private spinner : NgxSpinnerService){}

  ngOnInit(): void {
    this.query();
    this.barcodeForm = this.fb.group({
      prefix: [null, Validators.required],
      digits: [null, Validators.required],
      count: [null, Validators.required],
    });
  }


  generateSequence({digits , prefix , count } : any ): any[] {
    let sequence = [];
    for (let i = 0; i < count; i++) {
      let continuation = (this.continuationStart + i).toString().padStart(digits , '0');
       sequence.push(`${prefix}${continuation}`);
    }
    return sequence;
  }



  openBarcode(): void {
    this.barcodeForm.markAllAsTouched();
    if (!this.barcodeForm.valid) return;

    this.sequence = this.generateSequence(this.barcodeForm.getRawValue());
    this.spinner.show();
    setTimeout(() => {
      if (this.sequence?.length) {
        this.sequence.forEach(code => {
          const el = document.querySelector(`#${CSS.escape(code)}`);
          if (el) JsBarcode(el, code, { displayValue: true });
        });
      }
      this.spinner.hide();
    }, 150);
  }

  refresh(): void {
    this.sequence = [];
    this.barcodeForm?.reset();
  }


  public query(): void {
    this.auth.queryService("assets", {}).then((data: any) => {
      this.assetAuditData = data;
    }).catch((err) => {
      console.log(err);
    });
  }

  generatePdf(){
    this.pdfgenerator.generatePdf('barcodeContent' , "Asset-barcodes");
  }

}
