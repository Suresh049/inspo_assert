package com.inspoworks.ats.api.quality.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.NoSuchElementException;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.quality.StockTransferLog;
import com.inspoworks.ats.api.quality.repository.StockTransferLogRepository;

/**
 * Persists StockTransferLog rows in their own, independent transaction (REQUIRES_NEW)
 * so an audit entry always commits — even when the calling transaction (e.g.
 * QualityCheckingResponseService.qcTransfer) later fails or rolls back — since the
 * entire purpose of this log is to record what was attempted, including failures.
 * A separate bean is required here rather than a method on the caller itself, since
 * Spring's @Transactional propagation is only honored across proxied (inter-bean) calls.
 */
@Service
public class StockTransferLogService {

    private final StockTransferLogRepository repository;

    public StockTransferLogService(StockTransferLogRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void save(StockTransferLog log) {
        repository.save(log);
    }

    // ── Read (Transfer Stock Log screen) ────────────────────────────────────

    public Page<StockTransferLog> getPage(PageRequestData req) {
        Pageable pageable = PageRequest.of(Math.max(req.getPage(), 0), Math.min(Math.max(req.getSize(), 1), 100));

        String search = (req.getSearch() != null && !req.getSearch().isBlank()) ? req.getSearch() : null;
        String status = (req.getStatus() != null && !req.getStatus().isBlank()) ? req.getStatus() : null;
        Integer docEntry = parseIntOrNull(req.getDocEntry());

        LocalDateTime startDateTime = LocalDateTime.of(2000, 1, 1, 0, 0, 0);
        LocalDateTime endDateTime = LocalDateTime.of(2099, 12, 31, 23, 59, 59);
        try {
            if (req.getStartDate() != null && !req.getStartDate().isBlank())
                startDateTime = LocalDate.parse(req.getStartDate()).atStartOfDay();
            if (req.getEndDate() != null && !req.getEndDate().isBlank())
                endDateTime = LocalDate.parse(req.getEndDate()).atTime(23, 59, 59);
        } catch (Exception e) {
            // keep the wide default range on unparsable input
        }

        Date startDate = Date.from(startDateTime.atZone(ZoneId.systemDefault()).toInstant());
        Date endDate = Date.from(endDateTime.atZone(ZoneId.systemDefault()).toInstant());

//        return repository.findFiltered(docEntry, status, search, startDate, endDate, pageable);
        return repository.findAll(pageable);
    }

    public StockTransferLog getById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Stock transfer log not found: " + id));
    }

    private Integer parseIntOrNull(String value) {
        if (value == null || value.isBlank())
            return null;
        try {
            return Integer.valueOf(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
