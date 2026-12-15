package com.inspoworks.ats.api.quality.service;

import com.inspoworks.ats.api.quality.repository.ProductRulesRepository;
import com.inspoworks.ats.api.quantity.model.ProductRuleReportProjection;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ProductRulesExportService {

    @Autowired
    private ProductRulesRepository productRulesRepository;

    // Exact indexed colors extracted from uploaded sample:
    //   indexed:22  light yellow — title bg, filter-key bg, even-row bg
    //   indexed:31  light blue   — product banner bg
    //   indexed:42  teal/dark    — column header bg
    //   indexed:8   black        — default font color
    //   indexed:18  dark blue    — product code/name value font

    // =====================================================================
    // Excel Export
    // =====================================================================

    @Transactional(readOnly = true)
    public void exportExcel(HttpServletResponse response, String search) throws IOException {

        List<ProductGroup> groups = fetchGrouped(search);

        response.setContentType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition",
                "attachment; filename=\"product-rules-" + LocalDate.now() + ".xlsx\"");

        try (XSSFWorkbook wb = new XSSFWorkbook()) {
            Styles st = new Styles(wb);
            Sheet sheet = wb.createSheet("Product Rules");

            // Column widths — exact from uploaded file (chars * 256)
            sheet.setColumnWidth(0, colW(7.03));    // A — S.no
            sheet.setColumnWidth(1, colW(27.35));   // B — Check Point
            sheet.setColumnWidth(2, colW(19.53));   // C — Inspection Type
            sheet.setColumnWidth(3, colW(13.67));   // D — Floor
            sheet.setColumnWidth(4, colW(13.0));    // E — Standard
            sheet.setColumnWidth(5, colW(13.0));    // F — Ceiling
            sheet.setColumnWidth(6, colW(11.72));   // G — Unit
            sheet.setColumnWidth(7, colW(39.06));   // H — Remark

            int ri = 0;

            // Row 1 — Title "Product Rules Report", merged A1:H1, height 22
            Row titleRow = sheet.createRow(ri++);
            titleRow.setHeightInPoints(22f);
            Cell tc = titleRow.createCell(0);
            tc.setCellValue("Product Rules Report");
            tc.setCellStyle(st.title);
            for (int c = 1; c <= 7; c++) titleRow.createCell(c).setCellStyle(st.title);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 7));

            // Row 2 — blank
            sheet.createRow(ri++);

            // Row 3 — "Applied Filters"
            Row r3 = sheet.createRow(ri++);
            Cell afc = r3.createCell(0);
            afc.setCellValue("Applied Filters");
            afc.setCellStyle(st.filterLabel);

            // Row 4 — Search key/value
            Row r4 = sheet.createRow(ri++);
            Cell sk = r4.createCell(0);
            sk.setCellValue("Search");
            sk.setCellStyle(st.filterKey);
            Cell sv = r4.createCell(1);
            sv.setCellValue((search != null && !search.isBlank()) ? search : "—");
            sv.setCellStyle(st.filterVal);

            // Rows 5-6 — blank
            sheet.createRow(ri++);
            sheet.createRow(ri++);

            // One section per product
            boolean headerWritten = false;
            for (ProductGroup group : groups) {

                // Product banner row
                Row pRow = sheet.createRow(ri++);
                cell(pRow, 0, "",                  st.prodBg);
                cell(pRow, 1, "Product Code",      st.prodKey);
                cell(pRow, 2, group.productCode(), st.prodVal);
                cell(pRow, 3, "",                  st.prodBg);
                cell(pRow, 4, "Product Name",      st.prodKey);
                cell(pRow, 5, group.productName(), st.prodVal);
                cell(pRow, 6, "",                  st.prodBg);
                cell(pRow, 7, "",                  st.prodBg);

                // Column header row — written only ONCE, before the first product's data
                if (!headerWritten) {
                    Row hRow = sheet.createRow(ri++);
                    String[] heads = {"S.no","Check Point","Inspection Type",
                                      "Floor","Standard","Ceiling","Unit","Remark"};
                    for (int i = 0; i < heads.length; i++)
                        cell(hRow, i, heads[i], st.colHeader);
                    headerWritten = true;
                }

                // Data rows — odd rows: no fill, even rows: indexed:22
                int sno = 1;
                for (ProductRuleReportProjection r : group.rules()) {
                    Row dRow = sheet.createRow(ri++);
                    CellStyle cs = (sno % 2 == 0) ? st.dataEven : st.dataOdd;
                    cellNum(dRow, 0, sno++,               cs);
                    cell   (dRow, 1, r.getCheckPoint(),   cs);
                    cell   (dRow, 2, r.getInspectionType(), cs);
                    cellDec(dRow, 3, r.getFloorValue(),   cs);
                    cellDec(dRow, 4, r.getStandardValue(),cs);
                    cellDec(dRow, 5, r.getCeilingValue(), cs);
                    cell   (dRow, 6, r.getUnit(),         cs);
                    cell   (dRow, 7, r.getRemark(),       cs);
                }

                // Blank spacer between products
                sheet.createRow(ri++);
            }

            wb.write(response.getOutputStream());
        }
    }

    // =====================================================================
    // CSV Export
    // =====================================================================

    @Transactional(readOnly = true)
    public void exportCsv(HttpServletResponse response, String search) throws IOException {

        List<ProductGroup> groups = fetchGrouped(search);

        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition",
                "attachment; filename=\"product-rules-" + LocalDate.now() + ".csv\"");

        var pw = response.getWriter();
        pw.println("Product Rules Report,,,,,,,");
        pw.println(",,,,,,,");
        pw.println("Applied Filters,,,,,,,");
        pw.print("Search");
        if (search != null && !search.isBlank()) pw.print("," + esc(search));
        pw.println(",,,,,,,");
        pw.println(",,,,,,,");
        pw.println(",,,,,,,");

        for (ProductGroup group : groups) {
            pw.println("," + esc("Product Code") + " ," + esc(group.productCode())
                    + ",," + esc("Product Name") + "," + esc(group.productName()) + ",,");
            pw.println("S.no,Check Point,Inspection Type,Floor,Standard,Ceiling,Unit,Remark");
            int sno = 1;
            for (ProductRuleReportProjection r : group.rules()) {
                pw.println(sno++ + "," + esc(r.getCheckPoint()) + ","
                        + esc(r.getInspectionType()) + "," + dec(r.getFloorValue()) + ","
                        + dec(r.getStandardValue())  + "," + dec(r.getCeilingValue()) + ","
                        + esc(r.getUnit()) + "," + esc(r.getRemark()));
            }
            pw.println(",,,,,,,");
        }
        pw.flush();
    }

    // =====================================================================
    // Grouping
    // =====================================================================

    private List<ProductGroup> fetchGrouped(String search) {
        List<ProductRuleReportProjection> flat =
                productRulesRepository.findAllForExport(search == null ? "" : search.trim());

        Map<String, List<ProductRuleReportProjection>> byCode = flat.stream()
                .collect(Collectors.groupingBy(
                        r -> r.getProductCode() == null ? "" : r.getProductCode(),
                        LinkedHashMap::new,
                        Collectors.toList()));

        return byCode.entrySet().stream()
                .map(e -> new ProductGroup(
                        e.getKey(),
                        nvl(e.getValue().get(0).getProductName()),
                        e.getValue()))
                .toList();
    }

    record ProductGroup(String productCode, String productName,
                        List<ProductRuleReportProjection> rules) {}

    // =====================================================================
    // Cell helpers
    // =====================================================================

    private void cell(Row row, int col, String val, CellStyle cs) {
        Cell c = row.createCell(col);
        c.setCellValue(val == null ? "" : val);
        c.setCellStyle(cs);
    }

    private void cellNum(Row row, int col, double val, CellStyle cs) {
        Cell c = row.createCell(col);
        c.setCellValue(val);
        c.setCellStyle(cs);
    }

    private void cellDec(Row row, int col, BigDecimal val, CellStyle cs) {
        Cell c = row.createCell(col);
        c.setCellValue(val != null ? val.doubleValue() : 0);
        c.setCellStyle(cs);
    }

    /** Convert Excel character-width to POI 1/256-char units */
    private int colW(double chars) { return (int) Math.round(chars * 256); }

    private String esc(String v) {
        if (v == null || v.isBlank()) return "";
        if (v.contains(",") || v.contains("\"") || v.contains("\n"))
            return "\"" + v.replace("\"", "\"\"") + "\"";
        return v;
    }

    private String dec(BigDecimal v) {
        return v == null ? "0" : v.stripTrailingZeros().toPlainString();
    }

    private String nvl(String s) { return s == null ? "" : s; }

    // =====================================================================
    // Styles — exact indexed colors from the uploaded sample file
    // =====================================================================

    static class Styles {
        final CellStyle title;
        final CellStyle filterLabel, filterKey, filterVal;
        final CellStyle prodBg, prodKey, prodVal;
        final CellStyle colHeader;
        final CellStyle dataOdd, dataEven;

        Styles(XSSFWorkbook wb) {

            Font f10       = font(wb, 10, false, (short)  8);  // normal black
            Font f10bold   = font(wb, 10, true,  (short)  8);  // bold black
            Font f10val    = font(wb, 10, true,  (short) 18);  // bold dark-blue
            Font f14bold   = font(wb, 14, true,  (short)  8);  // title

            // title — fill indexed:22, font 14 bold black
            title = cs(wb, (short) 22, f14bold);
            title.setAlignment(HorizontalAlignment.CENTER);
            title.setVerticalAlignment(VerticalAlignment.CENTER);

            // filterLabel — no fill, bold 10 black
            filterLabel = cs(wb, (short) -1, f10bold);

            // filterKey — fill indexed:22, bold 10 black
            filterKey = cs(wb, (short) 22, f10bold);

            // filterVal — no fill, normal 10 black
            filterVal = cs(wb, (short) -1, f10);

            // product banner
            prodBg  = cs(wb, (short) 31, f10);
            prodKey = cs(wb, (short) 31, f10bold);
            prodVal = cs(wb, (short) 31, f10val);   // dark-blue value

            // column header — fill indexed:42, bold white
            Font hFont = font(wb, 10, true, (short) 8);
            colHeader = cs(wb, (short) 42, hFont);

            // data rows
            dataOdd  = cs(wb, (short) -1, f10);           // no fill
            dataEven = cs(wb, (short) 22, f10);            // fill indexed:22
        }

        /** Build a CellStyle. bgIndex=-1 means no fill. */
        private CellStyle cs(XSSFWorkbook wb, short bgIndex, Font font) {
            CellStyle s = wb.createCellStyle();
            if (bgIndex >= 0) {
                s.setFillForegroundColor(bgIndex);
                s.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            }
            s.setFont(font);
            return s;
        }

        private Font font(XSSFWorkbook wb, int size, boolean bold, short color) {
            Font f = wb.createFont();
            f.setFontHeightInPoints((short) size);
            f.setBold(bold);
            f.setColor(color);
            f.setFontName("Calibri");
            return f;
        }
    }
}