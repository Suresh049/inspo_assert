import { Injectable } from '@angular/core';
import { Workbook } from 'exceljs';
import * as fs from 'file-saver';
import { DatePipe } from '@angular/common';
import { MasterScreen } from '../data/MasterScreen';

@Injectable({
  providedIn: 'root'
})
export class ProjectExcelService {



  constructor(private datePipe: DatePipe) {

  }

  // generateExcel(title:string, sheetName:string,data:any, columns:any) {

  //   const header1 = columns;
  //   //Create workbook and worksheet
  //   let workbook = new Workbook();
  //   let worksheet = workbook.addWorksheet(sheetName);


  //   //Add Row and formatting
  //   let titleRow = worksheet.addRow([title]);
  //   titleRow.font = { name: 'Comic Sans MS', family: 4, size: 16, underline: 'double', bold: true }
  //   worksheet.addRow([]);
  //   let subTitleRow = worksheet.addRow(['Date : ' + this.datePipe.transform(new Date(), 'medium')])


  //   //Add Image
  //   // let logo = workbook.addImage({
  //   //   base64: logoFile.logoBase64,
  //   //   extension: 'png',
  //   // });

  //   // worksheet.addImage(logo, 'E1:F3');
  //   worksheet.mergeCells('A1:F2');


  //   //Blank Row
  //   worksheet.addRow([]);

  //   //Add Header Row
  //   let headerRow = worksheet.addRow(header1);

  //   // Cell Style : Fill and Border
  //   headerRow.eachCell((cell, number) => {
  //     cell.fill = {
  //       type: 'pattern',
  //       pattern: 'solid',
  //       fgColor: { argb: 'FFFFFF00' },
  //       bgColor: { argb: 'FF0000FF' }
  //     }
  //     cell.border = { top: { style: 'thin' }, left: { style: 'thin' }, bottom: { style: 'thin' }, right: { style: 'thin' } }
  //   })
  //    worksheet.addRows(data);




  //   for (var i = 1; i <= header1.length; i++) {
  //     worksheet.getColumn(i).width = 20;
  //   }
  //   worksheet.addRow([]);
  //   //Footer Row
  //   let footerRow = worksheet.addRow(['This is system generated excel sheet.']);
  //   footerRow.getCell(1).fill = {
  //     type: 'pattern',
  //     pattern: 'solid',
  //     fgColor: { argb: 'FFCCFFE5' }
  //   };
  //   footerRow.getCell(1).border = { top: { style: 'thin' }, left: { style: 'thin' }, bottom: { style: 'thin' }, right: { style: 'thin' } }

  //   //Merge Cells
  //   worksheet.mergeCells(`A${footerRow.number}:F${footerRow.number}`);

  //   //Generate Excel File with given name
  //   workbook.xlsx.writeBuffer().then((data:any) => {
  //     let blob = new Blob([data], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' });
  //     fs.saveAs(blob, title+'.xlsx');
  //   })

  // }

generateExcel(title: string, sheetName: string, data: any[], columns: string[]) {
  const header1 = columns;

  // ✅ Convert camelCase keys to Title Case labels for display
  const displayHeaders = columns.map(col =>
    col
      .replace(/([A-Z])/g, ' $1')   // insert space before each uppercase letter
      .replace(/^./, str => str.toUpperCase())  // capitalize first letter
      .trim()
  );

  let workbook = new Workbook();
  let worksheet = workbook.addWorksheet(sheetName);

  let titleRow = worksheet.addRow([title]);
  titleRow.font = { name: 'Comic Sans MS', family: 4, size: 16, underline: 'double', bold: true };
  worksheet.addRow([]);
  worksheet.addRow(['Date : ' + this.datePipe.transform(new Date(), 'medium')]);
  worksheet.mergeCells('A1:F2');

  worksheet.addRow([]);

  // ✅ Use displayHeaders for the visible header row
  let headerRow = worksheet.addRow(displayHeaders);
  headerRow.eachCell((cell) => {
    cell.fill = {
      type: 'pattern',
      pattern: 'solid',
      fgColor: { argb: 'FFFFFF00' },
      bgColor: { argb: 'FF0000FF' }
    };
    cell.border = {
      top: { style: 'thin' }, left: { style: 'thin' },
      bottom: { style: 'thin' }, right: { style: 'thin' }
    };
  });

  // ✅ Use original column keys (header1) to correctly extract values from data objects
  data.forEach((row: any) => {
    const values = header1.map((col: string) => row[col]);
    worksheet.addRow(values);
  });

  for (let i = 1; i <= displayHeaders.length; i++) {
    worksheet.getColumn(i).width = 20;
  }

  worksheet.addRow([]);
  let footerRow = worksheet.addRow(['This is system generated excel sheet.']);
  footerRow.getCell(1).fill = {
    type: 'pattern',
    pattern: 'solid',
    fgColor: { argb: 'FFCCFFE5' }
  };
  footerRow.getCell(1).border = {
    top: { style: 'thin' }, left: { style: 'thin' },
    bottom: { style: 'thin' }, right: { style: 'thin' }
  };
  worksheet.mergeCells(`A${footerRow.number}:F${footerRow.number}`);

  workbook.xlsx.writeBuffer().then((buffer: any) => {
    let blob = new Blob([buffer], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' });
    fs.saveAs(blob, title + '.xlsx');
  });
}

  generateExcelFormasters(master : MasterScreen) {
    this.generateFormat(master.id , master.id , master.header);
  }


  generateFormat(title:string, sheetName:string, columns:any) {

    const header1 = columns;
    //Create workbook and worksheet
    let workbook = new Workbook();
    let worksheet = workbook.addWorksheet(sheetName);


    //Add Row and formatting
    // let titleRow = worksheet.addRow([title]);
    // titleRow.font = { name: 'Comic Sans MS', family: 4, size: 16, underline: 'double', bold: true }


    //Add Image
    // let logo = workbook.addImage({
    //   base64: logoFile.logoBase64,
    //   extension: 'png',
    // });

    // worksheet.addImage(logo, 'E1:F3');


    //Blank Row
    // worksheet.addRow([]);

    //Add Header Row
    let headerRow = worksheet.addRow(header1);

    // Cell Style : Fill and Border
    headerRow.eachCell((cell, number) => {
      cell.fill = {
        type: 'pattern',
        pattern: 'solid',
        fgColor: { argb: 'FFFFFF00' },
        bgColor: { argb: 'FF0000FF' }
      }
      cell.border = { top: { style: 'thin' }, left: { style: 'thin' }, bottom: { style: 'thin' }, right: { style: 'thin' } }
    })




    for (var i = 1; i <= header1.length; i++) {
      worksheet.getColumn(i).width = 20;
    }
    // // worksheet.addRow([]);
    // //Footer Row
    // let footerRow = worksheet.addRow(['This is system generated excel sheet.']);
    // footerRow.getCell(1).fill = {
    //   type: 'pattern',
    //   pattern: 'solid',
    //   fgColor: { argb: 'FFCCFFE5' }
    // };
    // footerRow.getCell(1).border = { top: { style: 'thin' }, left: { style: 'thin' }, bottom: { style: 'thin' }, right: { style: 'thin' } }

    // //Merge Cells
    // worksheet.mergeCells(`A${footerRow.number}:F${footerRow.number}`);

    //Generate Excel File with given name
    workbook.xlsx.writeBuffer().then((data:any) => {
      let blob = new Blob([data], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' });
      fs.saveAs(blob, title+'.xlsx');
    })

  }











  downloadAsExcel(fileName:string, sheetTitle:string, header:any, dataList:any) {


    const title = sheetTitle;
    const header1 = header;
    let data = dataList;
    //Create workbook and worksheet
    let workbook = new Workbook();
    let worksheet = workbook.addWorksheet(sheetTitle);


    //Add Row and formatting
    let titleRow = worksheet.addRow([title]);
    titleRow.font = { name: 'Comic Sans MS', family: 4, size: 16, underline: 'double', bold: true }
    worksheet.addRow([]);
    let subTitleRow = worksheet.addRow(['Date : ' + this.datePipe.transform(new Date(), 'medium')])
    worksheet.mergeCells('A1:D2');
    //Blank Row
    worksheet.addRow([]);
    //Add Header Row
    let headerRow = worksheet.addRow(header1);

    // Cell Style : Fill and Border
    headerRow.eachCell((cell, number) => {
      cell.fill = {
        type: 'pattern',
        pattern: 'solid',
        fgColor: { argb: 'FFFFFF00' },
        bgColor: { argb: 'FF0000FF' }
      }
      cell.border = { top: { style: 'thin' }, left: { style: 'thin' }, bottom: { style: 'thin' }, right: { style: 'thin' } }
    })

    data.forEach((row:any) => {
      const values = header1.map((header:any) => row[header]);
      worksheet.addRow(values);
    });

    for (var i = 1; i <= header1.length; i++) {
      worksheet.getColumn(i).width = 20;
    }
    worksheet.addRow([]);
    worksheet.addRow([]);
    worksheet.addRow([]);

    //Footer Row
    let footerRow = worksheet.addRow(['This is system generated excel sheet.']);
    footerRow.getCell(1).fill = {
      type: 'pattern',
      pattern: 'solid',
      fgColor: { argb: 'FFCCFFE5' }
    };
    footerRow.getCell(1).border = { top: { style: 'thin' }, left: { style: 'thin' }, bottom: { style: 'thin' }, right: { style: 'thin' } }
    //Merge Cells
    worksheet.mergeCells(`A${footerRow.number}:F${footerRow.number}`);
    //Generate Excel File with given name
    workbook.xlsx.writeBuffer().then((data:any) => {
      let blob = new Blob([data], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' });
      fs.saveAs(blob, fileName+'.xlsx');
    })



  }

}
