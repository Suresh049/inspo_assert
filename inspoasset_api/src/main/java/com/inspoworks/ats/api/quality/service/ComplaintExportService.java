package com.inspoworks.ats.api.quality.service;


import com.inspoworks.ats.api.masters.model.ComplaintFollowup;
import com.inspoworks.ats.api.quality.ComplaintDetails;
import com.inspoworks.ats.api.quality.ComplaintProduct;
import com.inspoworks.ats.api.quality.Customer;
import com.inspoworks.ats.api.quality.repository.ComplaintDetailsRepository;
import com.inspoworks.ats.api.quality.repository.CustomerRepository;

import jakarta.persistence.Column;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.transaction.Transactional;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
 
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.*;
 
@Service
public class ComplaintExportService {
 
    @Autowired
    private ComplaintDetailsRepository complaintRepository; // your existing JPA repo
    
    @Autowired
    private CustomerRepository customerRepository;
 
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    private static final DateTimeFormatter DT_FMT   = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");
 
    // ── Main export entry point ───────────────────────────────────────────────
 
    /**
     * Exports all complaints (or a filtered subset) into an Excel workbook.
     * Each complaint gets its own sheet named by complaintNo.
     * @param customerId 
     */
    @Transactional
    public void exportToExcel(
            HttpServletResponse response,
            String search,
            String status,
            String startDate,
            String endDate, String customerId
    ) throws IOException {
 
        List<ComplaintDetails> complaints = fetchComplaints(search, status, startDate, endDate,customerId);
 
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition",
                "attachment; filename=\"complaints-export-" + java.time.LocalDate.now() + ".xlsx\"");
 
        try (XSSFWorkbook wb = new XSSFWorkbook()) {
 
            // ── Style catalogue ────────────────────────────────────────────
            Styles styles = new Styles(wb);
 
            // ── Summary sheet (index 0) ────────────────────────────────────
            writeSummarySheet(wb, styles, complaints,search, status, startDate, endDate,customerId);
 
            // ── One sheet per complaint ────────────────────────────────────
            for (ComplaintDetails c : complaints) {
                writeComplaintSheet(wb, styles, c);
            }
 
            wb.write(response.getOutputStream());
        }
    }
 
    // ── Summary sheet ─────────────────────────────────────────────────────────
 
//    private void writeSummarySheet(XSSFWorkbook wb, Styles s, List<ComplaintDetails> complaints, String search, String status, String startDate, String endDate) {
//        Sheet sheet = wb.createSheet("Summary");
//        sheet.setColumnWidth(0, 5000);  // Complaint No
//        sheet.setColumnWidth(1, 6000);  // Customer
//        sheet.setColumnWidth(2, 4000);  // Type
//        sheet.setColumnWidth(3, 4000);  // Mode
//        sheet.setColumnWidth(4, 3500);  // Date
//        sheet.setColumnWidth(5, 3000);  // Priority
//        sheet.setColumnWidth(6, 3500);  // Status
//        sheet.setColumnWidth(7, 3000);  // Products
//        sheet.setColumnWidth(8, 3000);  // Followups
// 
//        // Title row
//        Row title = sheet.createRow(0);
//        Cell titleCell = title.createCell(0);
//        titleCell.setCellValue("Complaints Export Summary");
//        titleCell.setCellStyle(s.sheetTitle);
//        sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 8));
// 
//        // Header row
//        String[] headers = { "Complaint No", "Customer", "Type", "Mode",
//                              "Date", "Priority", "Status", "Products #", "Followups #","Root Cause","Solution Provided","Complaint Details","Closed Remark" };
//        Row hdr = sheet.createRow(2);
//        for (int i = 0; i < headers.length; i++) {
//            Cell c2 = hdr.createCell(i);
//            c2.setCellValue(headers[i]);
//            c2.setCellStyle(s.colHeader);
//        }
// 
//        // Data rows
//        int rowIdx = 3;
//        for (ComplaintDetails complaint : complaints) {
//            Row row = sheet.createRow(rowIdx++);
//            cellStr(row, 0, complaint.getComplaintNo(), s.data);
//            cellStr(row, 1, complaint.getCustomerName(), s.data);
//            cellStr(row, 2, complaint.getComplaintType(), s.data);
//            cellStr(row, 3, fmtEnum(complaint.getComplaintMode()), s.data);
//            cellStr(row, 4, complaint.getComplaintDate() != null ? complaint.getComplaintDate().format(DATE_FMT) : "", s.data);
//            cellStr(row, 5, fmtEnum(complaint.getPriority()), s.priorityCell(s, complaint.getPriority()));
//            cellStr(row, 6, fmtEnum(complaint.getComplaintStatus()), s.statusCell(s, complaint.getComplaintStatus()));
//            cellNum(row, 7, complaint.getProductList() != null ? complaint.getProductList().size() : 0, s.dataNum);
//            cellNum(row, 8, complaint.getFollowups() != null ? complaint.getFollowups().size() : 0, s.dataNum);
//            cellStr(row, 9, complaint.getRootCause(), s.data);
//            cellStr(row, 10, complaint.getSolutionProvided(), s.data);
//            cellStr(row, 11, complaint.getComplaintDetails(), s.data);
//            cellStr(row, 12, complaint.getClosedRemark(), s.data);
//
//            
//        }
// 
//        // Auto-filter on header row
//        sheet.setAutoFilter(new CellRangeAddress(2, 2, 0, headers.length - 1));
//        sheet.createFreezePane(0, 3);
//    }
 // ── Summary sheet ─────────────────────────────────────────────────────────

    private void writeSummarySheet(
            XSSFWorkbook wb, Styles s, List<ComplaintDetails> complaints,
            String search, String status, String startDate, String endDate, String customerId
    ) {
        Sheet sheet = wb.createSheet("Summary");
        sheet.setColumnWidth(0, 5000);
        sheet.setColumnWidth(1, 6000);
        sheet.setColumnWidth(2, 4000);
        sheet.setColumnWidth(3, 4000);
        sheet.setColumnWidth(4, 3500);
        sheet.setColumnWidth(5, 3000);
        sheet.setColumnWidth(6, 3500);
        sheet.setColumnWidth(7, 3000);
        sheet.setColumnWidth(8, 3000);

        // Title row
        Row title = sheet.createRow(0);
        Cell titleCell = title.createCell(0);
        titleCell.setCellValue("Complaints Export Summary");
        titleCell.setCellStyle(s.sheetTitle);
        sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 8));

        // ── Applied filters row ─────────────────────────────────────────────
        Row filterRow = sheet.createRow(1);
        Cell filterCell = filterRow.createCell(0);
        filterCell.setCellValue(buildFilterSummary(search, status, startDate, endDate,customerId));
        filterCell.setCellStyle(s.filterInfo);
        sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, 8));
        filterRow.setHeightInPoints(16);

        // Header row (shifted from 2 → 3)
        String[] headers = { "Complaint No", "Customer", "Type", "Mode",
                              "Date", "Priority", "Status", "Products #", "Followups #","Root Cause","Solution Provided","Complaint Details","Corrective Action","Preventive Action","Closed Remark" };
        Row hdr = sheet.createRow(3);
        for (int i = 0; i < headers.length; i++) {
            Cell c2 = hdr.createCell(i);
            c2.setCellValue(headers[i]);
            c2.setCellStyle(s.colHeader);
        }
    	
        // Data rows (shifted from 3 → 4)
        int rowIdx = 4;
        for (ComplaintDetails complaint : complaints) {
            Row row = sheet.createRow(rowIdx++);
            cellStr(row, 0, complaint.getComplaintNo(), s.data);
            cellStr(row, 1, complaint.getCustomerName(), s.data);
            cellStr(row, 2, complaint.getComplaintType(), s.data);
            cellStr(row, 3, fmtEnum(complaint.getComplaintMode()), s.data);
            cellStr(row, 4, complaint.getComplaintDate() != null ? complaint.getComplaintDate().format(DATE_FMT) : "", s.data);
            cellStr(row, 5, fmtEnum(complaint.getPriority()), s.priorityCell(s, complaint.getPriority()));
            cellStr(row, 6, fmtEnum(complaint.getComplaintStatus()), s.statusCell(s, complaint.getComplaintStatus()));
            cellNum(row, 7, complaint.getProductList() != null ? complaint.getProductList().size() : 0, s.dataNum);
            cellNum(row, 8, complaint.getFollowups() != null ? complaint.getFollowups().size() : 0, s.dataNum);
            cellStr(row, 9, complaint.getRootCause(), s.data);
            cellStr(row, 10, complaint.getSolutionProvided(), s.data);
            cellStr(row, 11, complaint.getComplaintDetails(), s.data);
            cellStr(row, 12, complaint.getCorrectiveAction(), s.data);
            cellStr(row, 13, complaint.getPreventiveAction(), s.data);
            cellStr(row, 14, complaint.getClosedRemark(), s.data);
        }

        // Auto-filter / freeze pane shifted to match new header/data rows
        sheet.setAutoFilter(new CellRangeAddress(3, 3, 0, headers.length - 1));
        sheet.createFreezePane(0, 4);
    }

    // ── Filter summary text ─────────────────────────────────────────────────
    private String buildFilterSummary(String search, String status, String startDate, String endDate, String customerId) {
        String searchPart = (search != null && !search.isBlank()) ? search : "All";
        String customers = (customerId != null && !customerId.isBlank()) ? customerId : "All";
        String statusPart = (status != null && !status.isBlank()) ? fmtEnum(status) : "All";
        String fromPart   = (startDate != null && !startDate.isBlank()) ? startDate : "Any";
        String toPart     = (endDate != null && !endDate.isBlank()) ? endDate : "Any";
        String generatedAt = java.time.LocalDateTime.now().format(DT_FMT);
        
        if(!"All".equalsIgnoreCase(customers)) {
        	Optional<Customer> optional =customerRepository.findById(Long.valueOf(customers));
        	if(optional.isPresent()) {
        		customers = optional.get().getCardName();
        	}
        }
        
        return String.format(
            "Filters — Search: %s | Customer: %s | Status: %s | Date Range: %s to %s   |   Generated: %s",
            searchPart,customers, statusPart, fromPart, toPart, generatedAt
        );
    }
    // ── Per-complaint sheet ────────────────────────────────────────────────────
 
    private void writeComplaintSheet(XSSFWorkbook wb, Styles s, ComplaintDetails c) {
        // Sheet name: sanitise complaintNo (Excel max 31 chars, no special chars)
        String sheetName = sanitizeSheetName(c.getComplaintNo());
        Sheet sheet = wb.createSheet(sheetName);
 
        sheet.setColumnWidth(0, 5500);
        sheet.setColumnWidth(1, 8000);
 
        int row = 0;
 
        // ── Complaint header banner ────────────────────────────────────────
        row = writeSectionBanner(sheet, row, s, "Complaint: " + c.getComplaintNo(), 1);
 
        // ── Basic info block ───────────────────────────────────────────────
        row = writeKvRow(sheet, row, s, "Complaint No",     c.getComplaintNo());
        row = writeKvRow(sheet, row, s, "Complaint Date",   c.getComplaintDate() != null ? c.getComplaintDate().format(DATE_FMT) : "");
        row = writeKvRow(sheet, row, s, "Customer",         c.getCustomerName());
        row = writeKvRow(sheet, row, s, "Customer Address", c.getCustomerAddress());
        row = writeKvRow(sheet, row, s, "Complaint Type",   c.getComplaintType());
        row = writeKvRow(sheet, row, s, "Complaint Mode",   fmtEnum(c.getComplaintMode()));
        row = writeKvRow(sheet, row, s, "Priority",         fmtEnum(c.getPriority()));
        row = writeKvRow(sheet, row, s, "Status",           fmtEnum(c.getComplaintStatus()));
        row = writeKvRow(sheet, row, s, "Service Engineer", c.getServiceEngineerName());
        row = writeKvRow(sheet, row, s, "Delivery Number",  c.getDocumentNumber());
        row = writeKvRow(sheet, row, s, "Root Cause",       c.getRootCause());
        row = writeKvRow(sheet, row, s, "Solution Provided",c.getSolutionProvided());
        row = writeKvRow(sheet, row, s, "Complaint Details",c.getComplaintDetails());
        row = writeKvRow(sheet, row, s, "Closed Remark",    c.getClosedRemark());
        row = writeKvRow(sheet, row, s, "Created At",       c.getCreatedAt() != null ? c.getCreatedAt().format(DT_FMT) : "");
        row = writeKvRow(sheet, row, s, "Updated At",       c.getUpdatedAt() != null ? c.getUpdatedAt().format(DT_FMT) : "");
 
        row++; // spacer
 
        // ── Product list ───────────────────────────────────────────────────
        row = writeSectionBanner(sheet, row, s, "Products", 3);
        row = writeProductHeaders(sheet, row, s);
 
        List<ComplaintProduct> products = c.getProductList();
        if (products != null && !products.isEmpty()) {
            int sno = 1;
            for (ComplaintProduct p : products) {
                Row dataRow = sheet.createRow(row++);
                cellNum(dataRow, 0, sno++, s.dataNum);
                cellStr(dataRow, 1, p.getProductCode(), s.data);
                cellStr(dataRow, 2, p.getProductName(), s.data);
                cellNum(dataRow, 3, p.getQuantity() != null ? p.getQuantity().doubleValue() : 0, s.dataNum);
            }
        } else {
            Row empty = sheet.createRow(row++);
            Cell c2 = empty.createCell(0);
            c2.setCellValue("No products");
            c2.setCellStyle(s.empty);
            sheet.addMergedRegion(new CellRangeAddress(row - 1, row - 1, 0, 3));
        }
 
        row++; // spacer
 
        // ── Followup list ──────────────────────────────────────────────────
        row = writeSectionBanner(sheet, row, s, "Followups", 4);
        row = writeFollowupHeaders(sheet, row, s);
 
        List<ComplaintFollowup> followups = c.getFollowups();
        if (followups != null && !followups.isEmpty()) {
            int sno = 1;
            for (ComplaintFollowup f : followups) {
                Row dataRow = sheet.createRow(row++);
                cellNum(dataRow, 0, sno++, s.dataNum);
                cellStr(dataRow, 1, f.getFollowupDate() != null ? f.getFollowupDate().toString() : "", s.data);
                cellStr(dataRow, 2, f.getDescription(), s.data);
                cellStr(dataRow, 3, fmtEnum(f.getStatus()), s.statusCell(s, mapStatus(f.getStatus())));
            }
        } else {
            Row empty = sheet.createRow(row++);
            Cell c2 = empty.createCell(0);
            c2.setCellValue("No followups");
            c2.setCellStyle(s.empty);
            sheet.addMergedRegion(new CellRangeAddress(row - 1, row - 1, 0, 4));
        }
 
        // Column widths for detail sheet
        sheet.setColumnWidth(0, 2000);
        sheet.setColumnWidth(1, 5000);
        sheet.setColumnWidth(2, 9000);
        sheet.setColumnWidth(3, 4000);
        sheet.setColumnWidth(4, 8000);
    }
 
    // ── Section helpers ───────────────────────────────────────────────────────
 
    private int writeSectionBanner(Sheet sheet, int row, Styles s, String title, int mergeTo) {
        Row r = sheet.createRow(row);
        r.setHeightInPoints(18);
        Cell c = r.createCell(0);
        c.setCellValue(title);
        c.setCellStyle(s.sectionHeader);
        sheet.addMergedRegion(new CellRangeAddress(row, row, 0, mergeTo));
        return row + 1;
    }
 
    private int writeKvRow(Sheet sheet, int row, Styles s, String key, String value) {
        Row r = sheet.createRow(row);
        Cell kCell = r.createCell(0);
        kCell.setCellValue(key);
        kCell.setCellStyle(s.kvKey);
        Cell vCell = r.createCell(1);
        vCell.setCellValue(nvl(value));
        vCell.setCellStyle(s.kvVal);
        return row + 1;
    }
 
    private int writeProductHeaders(Sheet sheet, int row, Styles s) {
        Row r = sheet.createRow(row);
        String[] heads = { "#", "Product Code", "Product Name", "Quantity" };
        for (int i = 0; i < heads.length; i++) {
            Cell c = r.createCell(i); c.setCellValue(heads[i]); c.setCellStyle(s.colHeader);
        }
        return row + 1;
    }
 
    private int writeFollowupHeaders(Sheet sheet, int row, Styles s) {
        Row r = sheet.createRow(row);
        String[] heads = { "#", "Date", "Description", "Status", "Closed Remark" };
        for (int i = 0; i < heads.length; i++) {
            Cell c = r.createCell(i); c.setCellValue(heads[i]); c.setCellStyle(s.colHeader);
        }
        return row + 1;
    }
 
    // ── Cell write helpers ────────────────────────────────────────────────────
 
    private void cellStr(Row row, int col, String val, CellStyle style) {
        Cell c = row.createCell(col); c.setCellValue(nvl(val)); c.setCellStyle(style);
    }
 
    private void cellNum(Row row, int col, double val, CellStyle style) {
        Cell c = row.createCell(col); c.setCellValue(val); c.setCellStyle(style);
    }
 
    // ── Data fetch ────────────────────────────────────────────────────────────
 
//    private List<ComplaintDetails> fetchComplaints(String search, String status,
//                                                    String startDate, String endDate) {
//        // Reuse your existing repository query — adjust method name to match yours.
//        // Example using a custom repo method:
//        return complaintRepository.findAllForExport(search, status, startDate, endDate);
//        // If you don't have this method yet, see ComplaintDetailsRepository below.
//    }

private List<ComplaintDetails> fetchComplaints(String search, String status,
                                               String startDate, String endDate, String customerId) {
 
    // 1. Base query — includes productList, avoids multi-bag
    List<ComplaintDetails> base =
            complaintRepository.findAllForExportBase(search, status, startDate, endDate,customerId);
 
    if (base.isEmpty()) return base;
 
    List<Long> ids = base.stream().map(ComplaintDetails::getId).toList();
 
    // 2. Hydrate followups into the same managed instances
    complaintRepository.findAllWithFollowupsByIds(ids);
 
    // 3. Hydrate attachments into the same managed instances
    complaintRepository.findAllWithAttachmentsByIds(ids);
 
    // Hibernate's first-level cache means the collections are now populated
    // on the exact same ComplaintDetails objects already in `base`.
    return base;
}
 
// ── Replace / add fetchSingleComplaint() used by exportSingleToExcel ─────
public Optional<ComplaintDetails> fetchSingleComplaint(String complaintNo) {
    Optional<ComplaintDetails> opt =
            complaintRepository.findByComplaintNoWithProducts(complaintNo);
 
    if (opt.isEmpty()) return opt;
 
    // Hydrate the other collections
    complaintRepository.findByComplaintNoWithFollowups(complaintNo);
    complaintRepository.findByComplaintNoWithAttachments(complaintNo);
 
    return opt;
}
    // ── Utilities ─────────────────────────────────────────────────────────────
 
    private String nvl(String s)  { return s != null && !s.isBlank() ? s : ""; }
    private String fmtEnum(Object e) { return e != null ? e.toString().replace("_", " ") : ""; }
    private String sanitizeSheetName(String name) {
        if (name == null || name.isBlank()) return "Complaint";
        String clean = name.replaceAll("[\\\\/:*?\\[\\]]", "-");
        return clean.length() > 31 ? clean.substring(0, 31) : clean;
    }
 
    private ComplaintDetails.ComplaintStatus mapStatus(String s) {
        try { return ComplaintDetails.ComplaintStatus.valueOf(s); }
        catch (Exception e) { return null; }
    }
 
    // ── Inner style catalogue ─────────────────────────────────────────────────
 
    static class Styles {
        final CellStyle sheetTitle, sectionHeader, colHeader;
        final CellStyle kvKey, kvVal;
        final CellStyle data, dataNum, empty;
        final CellStyle badgeOpen, badgeInProgress, badgeResolved, badgeClosed, badgeRejected;
        final CellStyle badgeLow, badgeMedium, badgeHigh, badgeCritical;
        final CellStyle filterInfo; 
        Styles(XSSFWorkbook wb) {
            // Fonts
            Font titleFont = wb.createFont(); titleFont.setBold(true); titleFont.setFontHeightInPoints((short) 13);
            Font headerFont = wb.createFont(); headerFont.setBold(true); headerFont.setFontHeightInPoints((short) 10); headerFont.setColor(IndexedColors.WHITE.getIndex());
            Font keyFont = wb.createFont(); keyFont.setBold(true); keyFont.setFontHeightInPoints((short) 10);
            Font dataFont = wb.createFont(); dataFont.setFontHeightInPoints((short) 10);
 
            // Sheet title
            sheetTitle = wb.createCellStyle();
            sheetTitle.setFont(titleFont);
            sheetTitle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            sheetTitle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            Font wf = wb.createFont(); wf.setBold(true); wf.setFontHeightInPoints((short) 14); wf.setColor(IndexedColors.WHITE.getIndex());
            sheetTitle.setFont(wf);
            sheetTitle.setAlignment(HorizontalAlignment.LEFT);
            sheetTitle.setVerticalAlignment(VerticalAlignment.CENTER);
           
            setBorder(sheetTitle);
 
            // Section header
            sectionHeader = wb.createCellStyle();
            sectionHeader.setFillForegroundColor(IndexedColors.ROYAL_BLUE.getIndex());
            sectionHeader.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            sectionHeader.setFont(headerFont);
            setBorder(sectionHeader);
 
            // Column header
            colHeader = wb.createCellStyle();
            colHeader.setFillForegroundColor(IndexedColors.GREY_50_PERCENT.getIndex());
            colHeader.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            colHeader.setFont(headerFont);
            colHeader.setAlignment(HorizontalAlignment.CENTER);
            setBorder(colHeader);
 
            // KV key
            kvKey = wb.createCellStyle();
            kvKey.setFont(keyFont);
            kvKey.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            kvKey.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            setBorder(kvKey);
 
            // KV value
            kvVal = wb.createCellStyle();
            kvVal.setFont(dataFont);
            kvVal.setWrapText(true);
            setBorder(kvVal);
            
            // Filter summary line (place after sheetTitle setup, anywhere before end of constructor)
            filterInfo = wb.createCellStyle();
            Font filterFont = wb.createFont();
            filterFont.setItalic(true);
            filterFont.setFontHeightInPoints((short) 10);
            filterFont.setColor(IndexedColors.GREY_50_PERCENT.getIndex());
            filterInfo.setFont(filterFont);
            filterInfo.setAlignment(HorizontalAlignment.LEFT);
            filterInfo.setVerticalAlignment(VerticalAlignment.CENTER);
            setBorder(filterInfo);
 
            // Data
            data = wb.createCellStyle(); data.setFont(dataFont); setBorder(data);
            dataNum = wb.createCellStyle(); dataNum.setFont(dataFont); dataNum.setAlignment(HorizontalAlignment.CENTER); setBorder(dataNum);
            empty = wb.createCellStyle(); Font em = wb.createFont(); em.setItalic(true); em.setColor(IndexedColors.GREY_50_PERCENT.getIndex()); empty.setFont(em); setBorder(empty);
 
            // Status badges
            badgeOpen       = badge(wb, IndexedColors.LIGHT_BLUE);
            badgeInProgress = badge(wb, IndexedColors.GOLD);
            badgeResolved   = badge(wb, IndexedColors.SEA_GREEN);
            badgeClosed     = badge(wb, IndexedColors.GREY_50_PERCENT);
            badgeRejected   = badge(wb, IndexedColors.RED);
 
            // Priority badges
            badgeLow      = badge(wb, IndexedColors.SEA_GREEN);
            badgeMedium   = badge(wb, IndexedColors.GOLD);
            badgeHigh     = badge(wb, IndexedColors.ORANGE);
            badgeCritical = badge(wb, IndexedColors.RED);
        }
 
        private CellStyle badge(XSSFWorkbook wb, IndexedColors bg) {
            CellStyle cs = wb.createCellStyle();
            cs.setFillForegroundColor(bg.getIndex());
            cs.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            Font f = wb.createFont(); f.setBold(true); f.setFontHeightInPoints((short) 10); f.setColor(IndexedColors.WHITE.getIndex());
            cs.setFont(f); cs.setAlignment(HorizontalAlignment.CENTER); setBorder(cs);
            return cs;
        }
 
        private void setBorder(CellStyle cs) {
            cs.setBorderTop(BorderStyle.THIN); cs.setBorderBottom(BorderStyle.THIN);
            cs.setBorderLeft(BorderStyle.THIN); cs.setBorderRight(BorderStyle.THIN);
        }
 
        CellStyle statusCell(Styles s, ComplaintDetails.ComplaintStatus status) {
            if (status == null) return s.data;
            return switch (status) {
                case OPEN        -> s.badgeOpen;
                case IN_PROGRESS -> s.badgeInProgress;
                case RESOLVED    -> s.badgeResolved;
                case CLOSED      -> s.badgeClosed;
                case REJECTED    -> s.badgeRejected;
                default          -> s.data;
            };
        }
 
        CellStyle priorityCell(Styles s, ComplaintDetails.ComplaintPriority priority) {
            if (priority == null) return s.data;
            return switch (priority) {
                case LOW      -> s.badgeLow;
                case MEDIUM   -> s.badgeMedium;
                case HIGH     -> s.badgeHigh;
                case CRITICAL -> s.badgeCritical;
                default       -> s.data;
            };
        }
    }
}
