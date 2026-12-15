package com.inspoworks.ats.api.almaha;


import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class SapApiMasterService {

    @Autowired
    private SapApiMasterRepository repository;

    // ── CREATE ────────────────────────────────────────────────────────────────

    public SapApiMaster create(SapApiMaster sapApiMaster) {
        return repository.save(sapApiMaster);
    }

    // ── READ ──────────────────────────────────────────────────────────────────

    public List<SapApiMaster> getAll() {
        return repository.findAll();
    }

    public SapApiMaster getById(Integer id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("SAP API Master not found with id: " + id));
    }

    public List<SapApiMaster> getByApiMethod(String apiMethod) {
        return repository.findByApiMethod(apiMethod);
    }

    public List<SapApiMaster> getByCompanyDb(String companyDb) {
        return repository.findByCompanyDb(companyDb);
    }

    public List<SapApiMaster> search(String keyword) {
        return repository.search(keyword);
    }

    // ── UPDATE ────────────────────────────────────────────────────────────────

    public SapApiMaster update(Integer id, SapApiMaster updated) {
        SapApiMaster existing = getById(id);

        existing.setApiUrl(updated.getApiUrl());
        existing.setApiMethod(updated.getApiMethod());
        existing.setUsername(updated.getUsername());
        existing.setPassword(updated.getPassword());
        existing.setCompanyDb(updated.getCompanyDb());
        existing.setSelectValue(updated.getSelectValue());
        existing.setFillterValue(updated.getFillterValue());
        existing.setSkip(updated.getSkip());

        return repository.save(existing);
    }

    // ── DELETE ────────────────────────────────────────────────────────────────

    public void delete(Integer id) {
        if (!repository.existsById(id)) {
            throw new RuntimeException("SAP API Master not found with id: " + id);
        }
        repository.deleteById(id);
    }
}
