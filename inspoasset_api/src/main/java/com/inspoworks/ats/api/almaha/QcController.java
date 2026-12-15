package com.inspoworks.ats.api.almaha;


import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.dto.Result;
import com.inspoworks.ats.api.quality.InventoryTrackingDetail;
import com.inspoworks.ats.api.quality.repository.QcSetupRepository;

/**
 * REST controller exposing QC-related SAP data to internal consumers.
 * Base path: /api/qc
 */
@RestController
@RequestMapping("/rest/api/v1/qc")
public class QcController {

    private final SapB1Service b1Service;
    private final SapXsjsService xsjsService;
    private final QcSetupRepository qcSetupRepository;

    public QcController(SapB1Service b1Service, SapXsjsService xsjsService,QcSetupRepository qcSetupRepository) {
        this.b1Service = b1Service;
        this.xsjsService = xsjsService;
        this.qcSetupRepository=qcSetupRepository;
    }

    // ── Items ──────────────────────────────────────────────────────

    /** GET /api/qc/items — all QC-enabled active items */
    @GetMapping("/items")
    public Result<List<ItemDto>> getItems() {
        return b1Service.getAllItems();
    }

    // ── Business Partners ──────────────────────────────────────────

    /** GET /api/qc/customers — all active customers (CardType=C) */
    @GetMapping("/customers")
    public Result<List<BusinessPartnerDto>> getCustomers() {
        return b1Service.getActiveCustomers();
    }

    // ── GRN Documents ──────────────────────────────────────────────

    /**
     * GET /api/qc/grn/documents?warehouse=RM
     * Open GRN documents with QC-applicable items for the given warehouse.
     */
    @GetMapping("/grn/documents")
    public Result<List<GrnDocumentDto>> getGrnDocuments(
            @RequestParam(defaultValue = "RM") String warehouse) {
        return b1Service.getGrnDocuments(warehouse);
    }

    // ── GRN Items ──────────────────────────────────────────────────

    /**
     * GET /api/qc/grn/{docEntry}/items?warehouse=RM
     * Line items of a specific GRN document.
     */
    @GetMapping("/grn/{docEntry}/items")
    public Result<List<InventoryTrackingDetail>> getGrnItems(
            @PathVariable int docEntry,
            @RequestParam(defaultValue = "RM") String warehouse) {
        return b1Service.getGrnItems(warehouse, docEntry);
    }

    // ── Production Documents ─────────────────────────────────────────

    /**
     * GET /api/qc/production/documents
     * Open production receipts (goods receipts against a Production Order) with QC-applicable items.
     */
    @GetMapping("/production/documents")
    public Result<List<ProductionDocumentDto>> getProductionDocuments() {
        return b1Service.getProductionDocuments();
    }

    // ── Production Items ──────────────────────────────────────────────

    /**
     * GET /api/qc/production/{docEntry}/items
     * Line items of a specific production receipt.
     */
    @GetMapping("/production/{docEntry}/items")
    public Result<List<InventoryTrackingDetail>> getProductionItems(@PathVariable int docEntry) {
        return b1Service.getProductionItems(docEntry);
    }

    // ── Serials ────────────────────────────────────────────────────

    /**
     * GET /api/qc/grn/{docEntry}/serials
     * Serial numbers for items in the given GRN document.
     */
    @GetMapping("/grn/{docEntry}/serials")
    public ResponseEntity<List<SerialDto>> getSerials(@PathVariable int docEntry) {
        return ResponseEntity.ok(xsjsService.getSerials(docEntry));
    }

    // ── Batches ────────────────────────────────────────────────────

    /**
     * GET /api/qc/grn/{docEntry}/batches
     * Batch numbers for items in the given GRN document.
     */
    @GetMapping("/grn/{docEntry}/batches")
    public ResponseEntity<List<BatchDto>> getBatches(@PathVariable int docEntry) {
        return ResponseEntity.ok(xsjsService.getBatches(docEntry));
    }
}
