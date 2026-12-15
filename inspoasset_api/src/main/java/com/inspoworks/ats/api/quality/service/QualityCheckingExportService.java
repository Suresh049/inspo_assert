package com.inspoworks.ats.api.quality.service;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.*;
import org.springframework.stereotype.Service;

import com.ibm.icu.text.SimpleDateFormat;
import com.inspoworks.ats.api.quality.InventoryTrackingDetail;
import com.inspoworks.ats.api.quality.QcGatePassReading;
import com.inspoworks.ats.api.quality.QualityCheckingResponse;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class QualityCheckingExportService {

	// ── Colors ────────────────────────────────────────────────────────────
	private static final String C_BLACK = "000000";
	private static final String C_BLUE = "0451A5"; // data values
	private static final String C_GREEN = "098658"; // accepted qty / numeric
	private static final String C_RED = "FF0000"; // rejected qty / QC label
	private static final String C_GREEN_TOT = "00B050"; // grand total accepted
	private static final String C_CYAN_TOT = "00B0F0"; // grand total
	private static final String C_DARK = "212529"; // date values
	private static final String C_DARK2 = "1F2937"; // posting date label
	private static final String BG_GREEN_HDR = "92D050"; // table header
	private static final String BG_AMBER = "FFC000"; // summary header
	private static final String BG_POST_DATE = "FAFBFC"; // posting date label cell
	private static final String C_LIGHT_GRAY = "D3D3D3";
	private static final String C_GRAY = "808080";
	private static final String C_DARK_GRAY = "A9A9A9";
	private static final String C_25_PERCENT_GRAY = "D9D9D9";

	// ─────────────────────────────────────────────────────────────────────
	public byte[] exportToExcel(List<QualityCheckingResponse> records, String search, String documentType,
			LocalDateTime startDate, LocalDateTime endDate) throws IOException {

		try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {

			buildCheckpointSheet(wb, records, search, documentType, startDate, endDate);
			buildItemSummarySheet(wb, records, search, documentType, startDate, endDate);

			wb.write(out);
			return out.toByteArray();
		}
	}

	// ══════════════════════════════════════════════════════════════════════
	// SHEET 1 — Checkpoint Report
	// Layout:
	// Rows 1-2 : Title merged A1:I2
	// Row 3 : "FILLTERS" merged A3:C3
	// Rows 4-7 : Filter block (From Date / To Date / Document Type / Search)
	// Row 8 : blank
	// Per record (repeating):
	// Row N : QC sub-header (col B=label, C=QCNum, D=label, E=DocDate, G=label,
	// H=PostDate)
	// Row N+1 : Column headers (green bg) — only on FIRST record
	// Rows N+2+ : Checkpoint data rows
	// Row blank : spacer between records
	// ══════════════════════════════════════════════════════════════════════
	private void buildCheckpointSheet(XSSFWorkbook wb, List<QualityCheckingResponse> records, String search,
			String documentType, LocalDateTime startDate, LocalDateTime endDate) {

		XSSFSheet ws = wb.createSheet("Checkpoint Report");
		setColumnWidths(ws);

		// Pre-build reusable styles
		XSSFCellStyle titleStyle = makeTitleStyle(wb);
		XSSFCellStyle filterLblStyle = makeFilterLabelStyle(wb, false);
		XSSFCellStyle filterValStyle = makeFilterValueStyle(wb);
		XSSFCellStyle filterRowStyle = makeFiltersLabelStyle(wb);
		XSSFCellStyle greenHdrStyle = makeGreenHeaderStyle(wb);

		// Title rows 1-2
		ws.addMergedRegion(new CellRangeAddress(0, 1, 0, 8));
		XSSFRow r0 = ws.createRow(0);
		ws.createRow(1);
		
		styleCellStr(r0.createCell(0), "Check Point Report", titleStyle);

		// FILLTERS row 3
		ws.addMergedRegion(new CellRangeAddress(2, 2, 0, 2));
		XSSFRow r2 = ws.createRow(2);
		styleCellStr(r2.createCell(0), "Applied Filters", filterRowStyle);

		// Filter block rows 4-7 (labels NOT bold in checkpoint sheet)
		writeFilterBlock(wb, ws, startDate, endDate, documentType, search, false, filterLblStyle, filterValStyle);

		// ── Per-record sections ──────────────────────────────────────────
		int cursor = 9; // 0-indexed, starts at row 10 (first QC sub-header)
		boolean headersWritten = false;

		for (QualityCheckingResponse rec : records) {
			// QC sub-header row (B=red label, C=QCNum bold, D=label, E=date, G=label,
			// H=date)
			XSSFRow subHdr = ws.createRow(cursor++);
			writeQcSubHeader(wb, ws, subHdr, rec);

			// Column header row — written only once (after first QC sub-header)
			if (!headersWritten) {
				String[] cpHeaders = { "LineNo", "ProductCode", "ProductName", "Checkpoint Code", "Checkpoint Name",
						"Inspection Type", "FloorValue", "Standard Value", "CeilingValue", "reading", "unit", "verdict",
						"remarks" };
				XSSFRow hRow = ws.createRow(cursor++);
				for (int c = 0; c < cpHeaders.length; c++) {
					XSSFCell cell = hRow.createCell(c);
					cell.setCellValue(cpHeaders[c]);
					cell.setCellStyle(greenHdrStyle);
				}
				headersWritten = true;
			}

			// Checkpoint data rows
			List<QcGatePassReading> cps = rec.getCheckpoints();
			if (cps != null) {
				for (QcGatePassReading cp : cps) {
					XSSFRow row = ws.createRow(cursor++);
					setNumCell(wb, row, 0, toDouble(cp.getLineNo()), C_BLACK, false, 11);
					setStrCell(wb, row, 1, nullSafe(cp.getProductCode()), C_BLUE, false, 11);
					setStrCell(wb, row, 2, nullSafe(cp.getProductCode()), C_BLUE, false, 11);
					setStrCell(wb, row, 3, nullSafe(cp.getCpCode()), C_BLUE, false, 11);
					setStrCell(wb, row, 4, nullSafe(cp.getCpName()), C_BLUE, false, 11);
					setStrCell(wb, row, 5, nullSafe(cp.getInspectionType()), C_BLUE, false, 11);
					setNumCell(wb, row, 6, toDouble(cp.getFloorValue()), C_GREEN, false, 11);
					setNumCell(wb, row, 7, toDouble(cp.getStandardValue()), C_GREEN, false, 11);
					setNumCell(wb, row, 8, toDouble(cp.getCeilingValue()), C_GREEN, false, 11);
					setNumCell(wb, row, 9, toDouble(cp.getReading()), C_GREEN, false, 11);
					setStrCell(wb, row, 10, nullSafe(cp.getUnit()), C_BLUE, false, 11);
					setStrCell(wb, row, 11, nullSafe(cp.getVerdict()), C_BLUE, false, 11);
					setStrCell(wb, row, 12, nullSafe(cp.getRemarks()), C_BLUE, false, 11);
				}
			}
			// Blank spacer row between records (skip after last)
			cursor++; // blank row
		}
	}

	// ══════════════════════════════════════════════════════════════════════
	// SHEET 2 — Item Summary Report
	// Layout:
	// Rows 1-2 : Title merged A1:I2
	// Row 3 : "FILLTERS" merged A3:C3
	// Rows 4-7 : Filter block (labels bold) + summary totals inline at E5:H5/E6:H6
	// Row 8 : blank
	// Per record (repeating):
	// Row N : QC sub-header
	// Row N+1 : Column headers (green A-I) + per-QC totals header (amber J-M) —
	// first record only
	// Rows N+2+ : Item data rows; first item row also has per-QC totals at J-M
	// (merged down)
	// Row blank : spacer
	// ══════════════════════════════════════════════════════════════════════
	private void buildItemSummarySheet(XSSFWorkbook wb, List<QualityCheckingResponse> records, String search,
			String documentType, LocalDateTime startDate, LocalDateTime endDate) {

		XSSFSheet ws = wb.createSheet("Item Summay Report"); // preserve typo
		setColumnWidths(ws);
		// Extra column widths for J-M (per-QC totals)
		ws.setColumnWidth(9, (int) (15.5 * 256));
		ws.setColumnWidth(10, (int) (15.5 * 256));
		ws.setColumnWidth(11, (int) (18.0 * 256));
		ws.setColumnWidth(12, (int) (10.0 * 256));

		XSSFCellStyle titleStyle = makeTitleStyle(wb);
		XSSFCellStyle filterRowStyle = makeFiltersLabelStyle(wb);
		XSSFCellStyle filterLblBold = makeFilterLabelStyle(wb, true);
		XSSFCellStyle filterValStyle = makeFilterValueStyle(wb);
		XSSFCellStyle greenHdrStyle = makeGreenHeaderStyle(wb);
		XSSFCellStyle amberSm = makeAmberHeaderStyle(wb, 9);
		XSSFCellStyle amberLg = makeAmberHeaderStyle(wb, 11);

		// Title rows 1-2
		ws.addMergedRegion(new CellRangeAddress(0, 1, 0, 8));
		XSSFRow r0 = ws.createRow(0);
		ws.createRow(1);
		
		styleCellStr(r0.createCell(0), "Item Summary Report", titleStyle);

		// FILLTERS row 3
		ws.addMergedRegion(new CellRangeAddress(2, 2, 0, 2));
		XSSFRow r2 = ws.createRow(2);
		styleCellStr(r2.createCell(0), "Applied Filters", filterRowStyle);

		// Filter block rows 4-7 (labels bold in this sheet)
		writeFilterBlock(wb, ws, startDate, endDate, documentType, search, true, filterLblBold, filterValStyle);

		// Grand totals INLINE at E5:H5 (headers) and E6:H6 (values)
		long gAcc = 0, gRej = 0, gQuar = 0;
		for (QualityCheckingResponse rec : records) {
			gAcc += parseLong(rec.getTotalAcceptedQty());
			gRej += parseLong(rec.getTotalRejectedQty());
			gQuar += parseLong(rec.getTotalQuarantineQty());
		}
		long gTotal = gAcc + gRej + gQuar;

		XSSFRow row5 = ws.getRow(4); // "To Date" row — already created by writeFilterBlock
		styleCellStr(row5.createCell(4), "Total Accepted Qty", amberSm);
		styleCellStr(row5.createCell(5), "Total Rejected Qty", amberSm);
		styleCellStr(row5.createCell(6), "Total Quarantine Qty", amberLg);
		styleCellStr(row5.createCell(7), "Total", amberLg);

		XSSFRow row6 = ws.getRow(5); // "Document Type" row
		setNumCell(wb, row6, 4, gAcc, C_GREEN_TOT, false, 11);
		setNumCell(wb, row6, 5, gRej, C_RED, false, 11);
		setNumCell(wb, row6, 6, gQuar, C_BLACK, false, 11);
		setNumCell(wb, row6, 7, gTotal, C_CYAN_TOT, false, 11);

		// ── Per-record sections ──────────────────────────────────────────
		int cursor = 8; // row 9 (0-indexed)
		boolean headersWritten = false;

		for (QualityCheckingResponse rec : records) {
			long recAcc = parseLong(rec.getTotalAcceptedQty());
			long recRej = parseLong(rec.getTotalRejectedQty());
			long recQuar = parseLong(rec.getTotalQuarantineQty());
			long recTot = recAcc + recRej + recQuar;

			// QC sub-header row
			XSSFRow subHdr = ws.createRow(cursor++);
			writeQcSubHeader(wb, ws, subHdr, rec);

			// Column headers row — written only once
			if (!headersWritten) {
				XSSFRow hRow = ws.createRow(cursor++);
				String[] itemHeaders = { "S.No", "ItemCode", "ItemName", "Tracking Number", "Tracking Type",
						"Inspection Quantity", "Accepted Qty", "Rejected Qty", "Quarantine Qty" };
				for (int c = 0; c < itemHeaders.length; c++) {
					XSSFCell cell = hRow.createCell(c);
					cell.setCellValue(itemHeaders[c]);
					cell.setCellStyle(greenHdrStyle);
				}
				// Amber per-QC total headers J-M on same header row
				styleCellStr(hRow.createCell(9), "Total Accepted Qty", amberSm);
				styleCellStr(hRow.createCell(10), "Total Rejected Qty", amberSm);
				styleCellStr(hRow.createCell(11), "Total Quarantine Qty", amberLg);
				styleCellStr(hRow.createCell(12), "Total", amberLg);
				headersWritten = true;
			}

			// Item data rows
			List<InventoryTrackingDetail> items = rec.getInventoryTrackingDetails();
			int itemCount = (items != null) ? items.size() : 0;
			int firstDataRow = cursor;

			if (items != null) {
				int sno = 1;
				for (InventoryTrackingDetail itm : items) {
					XSSFRow row = ws.createRow(cursor++);
					setNumCell(wb, row, 0, sno++, C_BLACK, false, 11);
					setStrCellBold(wb, row, 1, nullSafe(itm.getItemCode()), 9);
					setStrCellBold(wb, row, 2, nullSafe(itm.getItemDescription()), 9);
					setStrCellBold(wb, row, 3, nullSafe(itm.getTrackingNumber()), 9);
					setStrCellBold(wb, row, 4, nullSafe(itm.getTrackingType()), 9);
					setNumCellTheme(wb, row, 5, toDouble(itm.getQuantity()), 9);
					setNumCell(wb, row, 6, parseLong(itm.getAcceptedQty()), C_GREEN, false, 9);
					setNumCell(wb, row, 7, parseLong(itm.getRejectedQty()), C_RED, false, 9);
					setNumCellTheme(wb, row, 8, parseLong(itm.getQuarantineQty()), 9);
				}
			}

			// Per-QC totals at J-M: placed on first data row, merged down
			// to span all item rows for this QC (like sample: J11:J13 merged)
			if (itemCount > 0) {
				XSSFRow firstRow = ws.getRow(firstDataRow);
				XSSFCellStyle totStyle = makeTotalsValueStyle(wb);
				XSSFCell jCell = firstRow.createCell(9);
				jCell.setCellValue(recAcc);
				jCell.setCellStyle(totStyle);

				XSSFCell kCell = firstRow.createCell(10);
				kCell.setCellValue(recRej);
				kCell.setCellStyle(totStyle);

				XSSFCell lCell = firstRow.createCell(11);
				lCell.setCellValue(recQuar);
				lCell.setCellStyle(totStyle);

				XSSFCell mCell = firstRow.createCell(12);
				mCell.setCellValue(recTot);
				mCell.setCellStyle(totStyle);

				// Merge down across all item rows if more than 1
				if (itemCount > 1) {
					int lastDataRow = firstDataRow + itemCount - 1;
					ws.addMergedRegion(new CellRangeAddress(firstDataRow, lastDataRow, 9, 9));
					ws.addMergedRegion(new CellRangeAddress(firstDataRow, lastDataRow, 10, 10));
					ws.addMergedRegion(new CellRangeAddress(firstDataRow, lastDataRow, 11, 11));
					ws.addMergedRegion(new CellRangeAddress(firstDataRow, lastDataRow, 12, 12));
				}
			}

			cursor++; // blank spacer row
		}
	}

	// ══════════════════════════════════════════════════════════════════════
	// QC sub-header row
	// Col B : "QC Number " — red, sz 11
	// Col C : qcNum — bold, sz 9.75, theme color
	// Col D : " Document Date" — theme, sz 11
	// Col E : documentDate — sz 9.75, color 212529
	// Col G : "Posting Date"— bold sz 10, color 1F2937, bg FAFBFC, center
	// Col H : postingDate — sz 9.75, color 212529
	// ══════════════════════════════════════════════════════════════════════
//    private void writeQcSubHeader(XSSFWorkbook wb, XSSFSheet ws,
//                                   XSSFRow row, QualityCheckingResponse rec) {
//    	   SimpleDateFormat sdf =new SimpleDateFormat("yyyy-MM-dd");
//        // Col B: "QC Number " label — red
//        XSSFFont redFont = wb.createFont();
//        redFont.setFontName("Calibri"); redFont.setFontHeightInPoints((short) 11);
//        redFont.setColor(new XSSFColor(hexToBytes(C_RED), null));
//        XSSFCellStyle redStyle = wb.createCellStyle(); redStyle.setFont(redFont);
//        XSSFCell bCell = row.createCell(1);
//        bCell.setCellValue("QC Number "); bCell.setCellStyle(redStyle);
//
//        // Col C: QC number value — bold, sz 9.75, theme color
//        XSSFFont qcFont = wb.createFont();
//        qcFont.setFontName("Calibri"); qcFont.setFontHeightInPoints((short) 10);
//        qcFont.setBold(true);
//        XSSFCellStyle qcStyle = wb.createCellStyle(); qcStyle.setFont(qcFont);
//        XSSFCell cCell = row.createCell(2);
//        cCell.setCellValue(nullSafe(rec.getDocumentNumber())); cCell.setCellStyle(qcStyle);
//
//        // Col D: " Document Date" — theme, sz 11
//        XSSFFont docLblFont = wb.createFont();
//        docLblFont.setFontName("Calibri"); docLblFont.setFontHeightInPoints((short) 11);
//        XSSFCellStyle docLblStyle = wb.createCellStyle(); docLblStyle.setFont(docLblFont);
//        XSSFCell dCell = row.createCell(3);
//        dCell.setCellValue(" Document Date"); dCell.setCellStyle(docLblStyle);
//
//        // Col E: document date value — sz 9.75, color 212529
//        XSSFFont dateFont = wb.createFont();
//        dateFont.setFontName("Calibri"); dateFont.setFontHeightInPoints((short) 10);
//        dateFont.setColor(new XSSFColor(hexToBytes(C_DARK), null));
//        XSSFCellStyle dateStyle = wb.createCellStyle(); dateStyle.setFont(dateFont);
//        XSSFCell eCell = row.createCell(4);
//        eCell.setCellValue(nullSafe(sdf.format(rec.getDocumentDate()))); eCell.setCellStyle(dateStyle);
//
//        // Col G: "Posting Date" — bold sz 10, color 1F2937, bg FAFBFC, center
//        XSSFFont postLblFont = wb.createFont();
//        postLblFont.setFontName("Calibri"); postLblFont.setFontHeightInPoints((short) 10);
//        postLblFont.setBold(true);
//        postLblFont.setColor(new XSSFColor(hexToBytes(C_DARK2), null));
//        XSSFCellStyle postLblStyle = wb.createCellStyle(); postLblStyle.setFont(postLblFont);
//        postLblStyle.setFillForegroundColor(new XSSFColor(hexToBytes(BG_POST_DATE), null));
//        postLblStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
//        postLblStyle.setAlignment(HorizontalAlignment.CENTER);
//        XSSFCell gCell = row.createCell(6);
//        gCell.setCellValue("Posting Date"); gCell.setCellStyle(postLblStyle);
//
//        // Col H: posting date value — sz 9.75, color 212529
//        XSSFCell hCell = row.createCell(7);
//     
//        String dateV =sdf.format(rec.getPostingDate());
//        hCell.setCellValue(nullSafe(dateV)); hCell.setCellStyle(dateStyle);
//    }

	private void writeQcSubHeader(XSSFWorkbook wb, XSSFSheet ws, XSSFRow row, QualityCheckingResponse rec) {
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");

// ── Gray background applied to ALL cells A–M in this row ─────────
		XSSFCellStyle grayBg = wb.createCellStyle();
		grayBg.setFillForegroundColor(new XSSFColor(hexToBytes(C_LIGHT_GRAY), null));
		grayBg.setFillPattern(FillPatternType.SOLID_FOREGROUND);
		for (int c = 0; c <= 12; c++) {
			row.createCell(c).setCellStyle(grayBg);
		}

// Col B: "QC Number " label — red, gray bg
		XSSFFont redFont = wb.createFont();
		redFont.setFontName("Calibri");
		redFont.setFontHeightInPoints((short) 11);
		redFont.setColor(new XSSFColor(hexToBytes(C_RED), null));
		XSSFCellStyle redStyle = wb.createCellStyle();
		redStyle.setFont(redFont);
		redStyle.setFillForegroundColor(new XSSFColor(hexToBytes(C_LIGHT_GRAY), null)); // ← gray bg
		redStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
		XSSFCell bCell = row.createCell(1);
		bCell.setCellValue("QC Number ");
		bCell.setCellStyle(redStyle);

// Col C: QC number value — bold, sz 9.75, gray bg
		XSSFFont qcFont = wb.createFont();
		qcFont.setFontName("Calibri");
		qcFont.setFontHeightInPoints((short) 10);
		qcFont.setBold(true);
		XSSFCellStyle qcStyle = wb.createCellStyle();
		qcStyle.setFont(qcFont);
		qcStyle.setFillForegroundColor(new XSSFColor(hexToBytes(C_LIGHT_GRAY), null)); // ← gray bg
		qcStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
		XSSFCell cCell = row.createCell(2);
		cCell.setCellValue(nullSafe(rec.getDocumentNumber()));
		cCell.setCellStyle(qcStyle);
		
		// Col B: "QC Number " label — red, gray bg
				XSSFFont redFont1 = wb.createFont();
				redFont1.setFontName("Calibri");
				redFont1.setFontHeightInPoints((short) 11);
				redFont1.setColor(new XSSFColor(hexToBytes(C_RED), null));
				XSSFCellStyle redStyle1 = wb.createCellStyle();
				redStyle1.setFont(redFont1);
				redStyle1.setFillForegroundColor(new XSSFColor(hexToBytes(C_LIGHT_GRAY), null)); // ← gray bg
				redStyle1.setFillPattern(FillPatternType.SOLID_FOREGROUND);
				XSSFCell bCell1 = row.createCell(1);
				bCell1.setCellValue("Document Name ");
				bCell1.setCellStyle(redStyle1);

		// Col C: QC number value — bold, sz 9.75, gray bg
				XSSFFont qcFont1 = wb.createFont();
				qcFont1.setFontName("Calibri");
				qcFont1.setFontHeightInPoints((short) 10);
				qcFont1.setBold(true);
				XSSFCellStyle qcStyle1 = wb.createCellStyle();
				qcStyle1.setFont(qcFont1);
				qcStyle1.setFillForegroundColor(new XSSFColor(hexToBytes(C_LIGHT_GRAY), null)); // ← gray bg
				qcStyle1.setFillPattern(FillPatternType.SOLID_FOREGROUND);
				XSSFCell cCell1 = row.createCell(2);
				cCell1.setCellValue(nullSafe(rec.getCardName()));
				cCell1.setCellStyle(qcStyle1);

// Col D: " Document Date" — theme, sz 11, gray bg
		XSSFFont docLblFont = wb.createFont();
		docLblFont.setFontName("Calibri");
		docLblFont.setFontHeightInPoints((short) 11);
		XSSFCellStyle docLblStyle = wb.createCellStyle();
		docLblStyle.setFont(docLblFont);
		docLblStyle.setFillForegroundColor(new XSSFColor(hexToBytes(C_LIGHT_GRAY), null)); // ← gray bg
		docLblStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
		XSSFCell dCell = row.createCell(3);
		dCell.setCellValue(" Document Date");
		dCell.setCellStyle(docLblStyle);

// Col E: document date value — sz 9.75, color 212529, gray bg
		XSSFFont dateFont = wb.createFont();
		dateFont.setFontName("Calibri");
		dateFont.setFontHeightInPoints((short) 10);
		dateFont.setColor(new XSSFColor(hexToBytes(C_DARK), null));
		XSSFCellStyle dateStyle = wb.createCellStyle();
		dateStyle.setFont(dateFont);
		dateStyle.setFillForegroundColor(new XSSFColor(hexToBytes(C_LIGHT_GRAY), null)); // ← gray bg
		dateStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
		XSSFCell eCell = row.createCell(4);
		eCell.setCellValue(nullSafe(sdf.format(rec.getDocumentDate())));
		eCell.setCellStyle(dateStyle);

// Col G: "Posting Date" — bold sz 10, color 1F2937, gray bg (replaces FAFBFC), center
		XSSFFont postLblFont = wb.createFont();
		postLblFont.setFontName("Calibri");
		postLblFont.setFontHeightInPoints((short) 10);
		postLblFont.setBold(true);
		postLblFont.setColor(new XSSFColor(hexToBytes(C_DARK2), null));
		XSSFCellStyle postLblStyle = wb.createCellStyle();
		postLblStyle.setFont(postLblFont);
		postLblStyle.setFillForegroundColor(new XSSFColor(hexToBytes(C_LIGHT_GRAY), null)); // ← gray bg
		postLblStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
		postLblStyle.setAlignment(HorizontalAlignment.CENTER);
		XSSFCell gCell = row.createCell(6);
		gCell.setCellValue("Posting Date");
		gCell.setCellStyle(postLblStyle);

// Col H: posting date value — sz 9.75, color 212529, gray bg
		XSSFCell hCell = row.createCell(7);
		hCell.setCellValue(nullSafe(sdf.format(rec.getPostingDate())));
		hCell.setCellStyle(dateStyle); // reuse dateStyle (already has gray bg)
	}

	// ══════════════════════════════════════════════════════════════════════
	// Filter block — rows 4-7 (0-indexed 3-6)
	// ══════════════════════════════════════════════════════════════════════
	private void writeFilterBlock(XSSFWorkbook wb, XSSFSheet ws, LocalDateTime startDate, LocalDateTime endDate,
			String documentType, String search, boolean boldLabels, XSSFCellStyle lblStyle, XSSFCellStyle valStyle) {
             
		DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

		Object[][] rows = {
		    { 3, "From Date", endDate != null ? endDate.format(formatter) : "" },
		    { 4, "To Date", startDate != null ? startDate.format(formatter) : "" },
		    { 5, "Document Type", documentType != null ? documentType.toUpperCase() : "" },
		    { 6, "Search", (search == null || search.trim().isEmpty()) ? "" : search }
		};
		for (Object[] r : rows) {
			int idx = (int) r[0];
			String lbl = (String) r[1];
			String val = (String) r[2];

			ws.addMergedRegion(new CellRangeAddress(idx, idx, 0, 1));
			XSSFRow row = ws.getRow(idx);
			if (row == null)
				row = ws.createRow(idx);

			XSSFCell lblCell = row.createCell(0);
			lblCell.setCellValue(lbl);
			lblCell.setCellStyle(lblStyle);

			if (!val.isEmpty()) {
				XSSFCell valCell = row.createCell(2);
				valCell.setCellValue(val);
				valCell.setCellStyle(valStyle);
			}
		}
	}

	// ══════════════════════════════════════════════════════════════════════
	// Style factories
	// ══════════════════════════════════════════════════════════════════════
	private XSSFCellStyle makeTitleStyle(XSSFWorkbook wb) {
		XSSFFont f = wb.createFont();
		f.setFontName("Calibri");
		f.setFontHeightInPoints((short) 18);
		XSSFCellStyle s = wb.createCellStyle();
		s.setFont(f);
		s.setAlignment(HorizontalAlignment.CENTER);
		s.setVerticalAlignment(VerticalAlignment.CENTER);
		return s;
	}

	private XSSFCellStyle makeFiltersLabelStyle(XSSFWorkbook wb) {
		XSSFFont f = wb.createFont();
		f.setFontName("Calibri");
		f.setFontHeightInPoints((short) 11);
		XSSFCellStyle s = wb.createCellStyle();
		s.setFont(f);
		s.setAlignment(HorizontalAlignment.CENTER);
		s.setVerticalAlignment(VerticalAlignment.CENTER);
		s.setWrapText(true);
		return s;
	}

	private XSSFCellStyle makeFilterLabelStyle(XSSFWorkbook wb, boolean bold) {
		XSSFFont f = wb.createFont();
		f.setFontName("Calibri");
		f.setFontHeightInPoints((short) 11);
		f.setBold(bold);
		f.setColor(new XSSFColor(hexToBytes(C_BLACK), null));
		XSSFCellStyle s = wb.createCellStyle();
		s.setFont(f);
		s.setAlignment(HorizontalAlignment.LEFT);
		return s;
	}

	private XSSFCellStyle makeFilterValueStyle(XSSFWorkbook wb) {
		XSSFFont f = wb.createFont();
		f.setFontName("Calibri");
		f.setFontHeightInPoints((short) 9);
		f.setColor(new XSSFColor(hexToBytes(C_BLUE), null));
		XSSFCellStyle s = wb.createCellStyle();
		s.setFont(f);
		return s;
	}

	private XSSFCellStyle makeGreenHeaderStyle(XSSFWorkbook wb) {
		XSSFFont f = wb.createFont();
		f.setFontName("Calibri");
		f.setFontHeightInPoints((short) 11);
		f.setBold(true);
		f.setColor(new XSSFColor(hexToBytes(C_BLACK), null));
		XSSFCellStyle s = wb.createCellStyle();
		s.setFont(f);
		s.setFillForegroundColor(new XSSFColor(hexToBytes(BG_GREEN_HDR), null));
		s.setFillPattern(FillPatternType.SOLID_FOREGROUND);
		return s;
	}

	private XSSFCellStyle makeAmberHeaderStyle(XSSFWorkbook wb, int size) {
		XSSFFont f = wb.createFont();
		f.setFontName("Calibri");
		f.setFontHeightInPoints((short) size);
		f.setColor(new XSSFColor(hexToBytes(C_BLACK), null));
		XSSFCellStyle s = wb.createCellStyle();
		s.setFont(f);
		s.setFillForegroundColor(new XSSFColor(hexToBytes(BG_AMBER), null));
		s.setFillPattern(FillPatternType.SOLID_FOREGROUND);
		return s;
	}

	/** Per-QC total values: size 11, theme color, center-aligned */
	private XSSFCellStyle makeTotalsValueStyle(XSSFWorkbook wb) {
		XSSFFont f = wb.createFont();
		f.setFontName("Calibri");
		f.setFontHeightInPoints((short) 11);
		XSSFCellStyle s = wb.createCellStyle();
		s.setFont(f);
		s.setAlignment(HorizontalAlignment.CENTER);
		s.setVerticalAlignment(VerticalAlignment.CENTER);
		return s;
	}

	// ══════════════════════════════════════════════════════════════════════
	// Cell helpers
	// ══════════════════════════════════════════════════════════════════════
	private void styleCellStr(XSSFCell cell, String val, XSSFCellStyle style) {
		
		if("Item Summary Report".equalsIgnoreCase(val) || "Check Point Report".equalsIgnoreCase(val)) {
			style.setFillForegroundColor(
			        new XSSFColor(hexToBytes(C_25_PERCENT_GRAY), null)); // Gray Background
			style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
		}
		cell.setCellValue(val);
		cell.setCellStyle(style);
	}

	private void setStrCell(XSSFWorkbook wb, XSSFRow row, int col, String val, String hexColor, boolean bold,
			int size) {
		XSSFFont f = wb.createFont();
		f.setFontName("Calibri");
		f.setFontHeightInPoints((short) size);
		f.setBold(bold);
		f.setColor(new XSSFColor(hexToBytes(hexColor), null));
		XSSFCellStyle s = wb.createCellStyle();
		s.setFont(f);
		XSSFCell cell = row.createCell(col);
		cell.setCellValue(val);
		cell.setCellStyle(s);
	}

	private void setStrCellBold(XSSFWorkbook wb, XSSFRow row, int col, String val, int size) {
		XSSFFont f = wb.createFont();
		f.setFontName("Calibri");
		f.setFontHeightInPoints((short) size);
		f.setBold(true);
		XSSFCellStyle s = wb.createCellStyle();
		s.setFont(f);
		XSSFCell cell = row.createCell(col);
		cell.setCellValue(val);
		cell.setCellStyle(s);
	}

	private void setNumCell(XSSFWorkbook wb, XSSFRow row, int col, double val, String hexColor, boolean bold,
			int size) {
		XSSFFont f = wb.createFont();
		f.setFontName("Calibri");
		f.setFontHeightInPoints((short) size);
		f.setBold(bold);
		f.setColor(new XSSFColor(hexToBytes(hexColor), null));
		XSSFCellStyle s = wb.createCellStyle();
		s.setFont(f);
		XSSFCell cell = row.createCell(col);
		cell.setCellValue(val);
		cell.setCellStyle(s);
	}

	private void setNumCellTheme(XSSFWorkbook wb, XSSFRow row, int col, double val, int size) {
		XSSFFont f = wb.createFont();
		f.setFontName("Calibri");
		f.setFontHeightInPoints((short) size);
		XSSFCellStyle s = wb.createCellStyle();
		s.setFont(f);
		XSSFCell cell = row.createCell(col);
		cell.setCellValue(val);
		cell.setCellStyle(s);
	}

	// ══════════════════════════════════════════════════════════════════════
	// Column widths
	// ══════════════════════════════════════════════════════════════════════
	private void setColumnWidths(XSSFSheet ws) {
		ws.setColumnWidth(1, (int) (15.5 * 256));
		ws.setColumnWidth(2, (int) (24.3 * 256));
		ws.setColumnWidth(3, (int) (20.9 * 256));
		ws.setColumnWidth(4, (int) (22.2 * 256));
		ws.setColumnWidth(5, (int) (17.4 * 256));
		ws.setColumnWidth(6, (int) (17.6 * 256));
		ws.setColumnWidth(7, (int) (12.9 * 256));
		ws.setColumnWidth(8, (int) (19.5 * 256));
	}

	// ══════════════════════════════════════════════════════════════════════
	// Utilities
	// ══════════════════════════════════════════════════════════════════════
	private byte[] hexToBytes(String hex) {
		return new byte[] { (byte) Integer.parseInt(hex.substring(0, 2), 16),
				(byte) Integer.parseInt(hex.substring(2, 4), 16), (byte) Integer.parseInt(hex.substring(4, 6), 16) };
	}

	private double toDouble(Object val) {
		if (val == null)
			return 0;
		try {
			return Double.parseDouble(val.toString().trim());
		} catch (Exception e) {
			return 0;
		}
	}

	private long parseLong(Object val) {
		if (val == null)
			return 0;
		try {
			return Long.parseLong(val.toString().trim());
		} catch (Exception e) {
			try {
				return (long) Double.parseDouble(val.toString().trim());
			} catch (Exception e2) {
				return 0;
			}
		}
	}

	private String nullSafe(String s) {
		return s == null ? "" : s;
	}
}