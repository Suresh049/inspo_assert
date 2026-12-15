package com.inspoworks.ats.api.quality.service;


import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import com.inspoworks.ats.api.almaha.SapB1Service;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.quality.UnitMaster;
import com.inspoworks.ats.api.quality.repository.UnitMasterRepository;
import com.inspoworks.ats.api.quantity.model.SapUomDto;
 
@Service
public class UnitMasterService {
 
    private final UnitMasterRepository repo;
    private final SapB1Service        sapUomService;
 
    public UnitMasterService(UnitMasterRepository repo, SapB1Service sapUomService) {
        this.repo          = repo;
        this.sapUomService = sapUomService;
    }
 
    // ── Paginated list ────────────────────────────────────────────────────
 
    public Page<UnitMaster> getPage(int page, int size, String search) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("code").ascending());
        return repo.findAllFiltered(
                search == null ? "" : search.trim(),
                pageable);
    }
 
    // ── Counts ────────────────────────────────────────────────────────────
 
    public Map<String, Long> getCounts() {
        long total    = repo.count();
        return Map.of(
                "totalCount",    total
        );
    }
 
    public UnitMaster getById(Integer id) {
        return repo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Unit not found: " + id));
    }

	public List<UnitMaster> getActiveUnitCodes() {
		// TODO Auto-generated method stub
		return repo.findAll();
	}
 
	public Result<Map<String, Object>> syncFromSap() {
		Result<Map<String, Object>> result=new Result<Map<String, Object>>();
		try {

			// TODO Auto-generated method stub
			
		SapUomDto unitDto=	sapUomService.callUOMSapApi();
		if(unitDto != null) {
			if(!unitDto.getValue().isEmpty()) {
				List<UnitMaster> units = unitDto.getValue()
				        .stream()
				        .map(entry -> {
				            UnitMaster unit = new UnitMaster();
				            unit.setAbsEntry(entry.getAbsEntry());
				            unit.setCode(entry.getCode());
				            return unit;
				        })
				        .toList();
	            if(!units.isEmpty()) {
	            	repo.deleteAll();
	            	repo.saveAll(units);
	            }
				
			}
		}
		result.setCode("0000");
		result.setMessage("Successfully created");
		return result;
			
		
		} catch (Exception e) {
			// TODO: handle exception
			result.setCode("9999");
			result.setMessage("Error "+e.getMessage());
			return result;
		}
	}
}
 
