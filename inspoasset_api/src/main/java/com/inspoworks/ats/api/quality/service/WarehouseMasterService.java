package com.inspoworks.ats.api.quality.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import com.inspoworks.ats.api.almaha.ItemDto;
import com.inspoworks.ats.api.almaha.ODataListResponse;
import com.inspoworks.ats.api.almaha.SapB1Service;
import com.inspoworks.ats.api.almaha.WarehouseDto;
import com.inspoworks.ats.api.dto.Result;
import com.inspoworks.ats.api.quality.WarehouseMaster;
import com.inspoworks.ats.api.quality.repository.WarehouseMasterRepository;


@Service
public class WarehouseMasterService {

    private final WarehouseMasterRepository repository;
    
    private final SapB1Service b1Service;

    public WarehouseMasterService(WarehouseMasterRepository repository,SapB1Service b1Service) {
        this.repository = repository;
        this.b1Service=b1Service;
    }

    public List<WarehouseMaster> getAll() {
        return repository.findAll();
    }

    public WarehouseMaster getById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Warehouse not found"));
    }

    public WarehouseMaster save(WarehouseMaster warehouse) {

        if (repository.existsByWarehouseCode(warehouse.getWarehouseCode())) {
            throw new RuntimeException("Warehouse Code already exists");
        }

        return repository.save(warehouse);
    }

    public WarehouseMaster update(Long id, WarehouseMaster request) {

        WarehouseMaster warehouse = getById(id);

        warehouse.setWarehouseCode(request.getWarehouseCode());
        warehouse.setWarehouseName(request.getWarehouseName());

        return repository.save(warehouse);
    }

    public void delete(Long id) {
        repository.deleteById(id);
    }

	public Result<List<WarehouseDto>> getAllSapWarehouse() {
		
		return b1Service.fetchAllWarehousePages();
		
	}

	public Result<ODataListResponse<WarehouseDto>> bulkCreate(ODataListResponse<WarehouseDto> t) {
		// TODO Auto-generated method stub
		Result<ODataListResponse<WarehouseDto>> result=new Result<>();
		if(t != null) {
		List<WarehouseDto> list=	t.getValue();
		if(!list.isEmpty()) {
			for (WarehouseDto warehouseDto : list) {
				Optional<WarehouseMaster> optional=repository.findByWarehouseCode(warehouseDto.getWarehouseCode());
				if(!optional.isPresent()) {
					WarehouseMaster master =new WarehouseMaster();
					master.setWarehouseCode(warehouseDto.getWarehouseCode());
					master.setWarehouseName(warehouseDto.getWarehouseName());
					repository.save(master);
				}
			}
		}
		}
		result.setCode("0000");
		result.setMessage("Success");
		result.setData(t);
		return result;
	}
}
