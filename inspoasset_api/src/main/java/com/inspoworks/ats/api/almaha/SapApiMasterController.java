package com.inspoworks.ats.api.almaha;


import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/rest/api/v1/sap-api-master")
@CrossOrigin(origins = "*")
public class SapApiMasterController {

    @Autowired
    private SapApiMasterService service;

    // ── CREATE ────────────────────────────────────────────────────────────────

    /**
     * POST /api/sap-api-master
     * Body: { apiUrl, apiMethod, username, password, companyDb, selectValue, fillterValue, skip }
     */
    @PostMapping
    public ResponseEntity<SapApiMaster> create(@RequestBody SapApiMaster sapApiMaster) {
        SapApiMaster created = service.create(sapApiMaster);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    // ── READ ──────────────────────────────────────────────────────────────────

    /**
     * GET /api/sap-api-master
     * Returns all records. Optional ?keyword= for search, ?apiMethod=, ?companyDb= for filtering.
     */
    @GetMapping
    public ResponseEntity<List<SapApiMaster>> getAll(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String apiMethod,
            @RequestParam(required = false) String companyDb) {

        List<SapApiMaster> result;

        if (keyword != null && !keyword.isBlank()) {
            result = service.search(keyword);
        } else if (apiMethod != null && !apiMethod.isBlank()) {
            result = service.getByApiMethod(apiMethod);
        } else if (companyDb != null && !companyDb.isBlank()) {
            result = service.getByCompanyDb(companyDb);
        } else {
            result = service.getAll();
        }

        return ResponseEntity.ok(result);
    }

    /**
     * GET /api/sap-api-master/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<SapApiMaster> getById(@PathVariable Integer id) {
        return ResponseEntity.ok(service.getById(id));
    }

    // ── UPDATE ────────────────────────────────────────────────────────────────

    /**
     * PUT /api/sap-api-master/{id}
     * Body: full SapApiMaster object with updated fields
     */
    @PutMapping("/{id}")
    public ResponseEntity<SapApiMaster> update(
            @PathVariable Integer id,
            @RequestBody SapApiMaster sapApiMaster) {
        return ResponseEntity.ok(service.update(id, sapApiMaster));
    }

    // ── DELETE ────────────────────────────────────────────────────────────────

    /**
     * DELETE /api/sap-api-master/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<String> delete(@PathVariable Integer id) {
        service.delete(id);
        return ResponseEntity.ok("SAP API Master deleted successfully.");
    }
}