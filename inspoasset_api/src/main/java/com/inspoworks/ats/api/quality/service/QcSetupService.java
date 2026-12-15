package com.inspoworks.ats.api.quality.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.inspoworks.ats.api.dto.Result;
import com.inspoworks.ats.api.quality.QcSetup;
import com.inspoworks.ats.api.quality.repository.QcSetupRepository;

@Service
public class QcSetupService {

    private final QcSetupRepository repository;

    public QcSetupService(QcSetupRepository repository) {
        this.repository = repository;
    }

    public Result<QcSetup> save(QcSetup qcSetup) {
    	repository.deleteAll();
    	Result<QcSetup> result = new Result<QcSetup>();
    	result.setCode("0000");
    	result.setMessage("Success");
    	result.setData(repository.save(qcSetup));
        return result;
    }

    public List<QcSetup> getAll() {
        return repository.findAll();
    }

    public QcSetup getById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("QC Setup not found with id: " + id));
    }

    public Result<QcSetup> update(QcSetup request) {
    	Result<QcSetup> result=new Result<QcSetup>();
        QcSetup existing = getById(request.getId());

        existing.setClearedWarehouse(request.getClearedWarehouse());
        existing.setScrappedWarehouse(request.getScrappedWarehouse());
        existing.setQuarantineWarehouse(request.getQuarantineWarehouse());
        existing.setQualityWarehouse(request.getQualityWarehouse());
        repository.save(existing);
        result.setCode("0000");
    	result.setMessage("Success");
    	result.setData(request);
        return result;
    }

    public void delete(Long id) {
        repository.deleteById(id);
    }
}
