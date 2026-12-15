package com.inspoworks.ats.api.quality.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.quality.ProductRules;
import com.inspoworks.ats.api.quality.ProductRulesPageResponse;
import com.inspoworks.ats.api.quality.repository.ProductRulesRepository;
import com.inspoworks.ats.api.quantity.model.ProductRuleList;
import com.inspoworks.ats.api.quantity.model.ProductRuleProjection;
import com.inspoworks.ats.api.quantity.model.ProductSummary;

@Service
public class ProductRulesService {

	private final ProductRulesRepository repository;

	public List<ProductRules> getAll() {
		return repository.findByStatusNot("INACTIVE");
	}

	public ProductRulesService(ProductRulesRepository repository) {
		this.repository = repository;
	}

	public Result<List<ProductRules>> bulkSave(List<ProductRules> requests) {
		Result<List<ProductRules>> result = new Result<List<ProductRules>>();
		if (requests.isEmpty()) {
			return null;
		}
		List<ProductRules> list = repository.findByProductCode(requests.get(0).getProductCode());
		if (!list.isEmpty()) {
			repository.deleteAll(list);
		}
		requests.stream().forEach(t -> {
			CommonUtil.setCreatedOn(t);
			t.setStatus("Active");
		});
		List<ProductRules> listData = repository.saveAll(requests);
		result.setCode("0000");
		result.setMessage("Success");
		result.setData(listData);
		return result;
	}

	public ProductRulesPageResponse pageData(PageRequestData d) {
		Pageable pageable = PageRequest.of(d.getPage(), d.getSize());

		String search = (d.getSearch() != null && !d.getSearch().trim().isEmpty()) ? d.getSearch().trim().toLowerCase()
				: null;

//    String inspectionType = (d.getInspectionType() != null && !d.getInspectionType().trim().isEmpty())
//                    ? d.getInspectionType().trim() : null;

//    Page<ProductRuleList> page = repository.findByFilters(search, inspectionType, pageable);
		Page<ProductRuleProjection> page = repository.findByFilters(search, pageable);
		long totalNumeric = repository.countNumeric();
		long totalVisual = repository.countVisual();

		return new ProductRulesPageResponse(page, totalNumeric, totalVisual);
	}

	public Result<List<ProductRules>> bulkUpdate(List<ProductRules> requests) {
		Result<List<ProductRules>> result = new Result<List<ProductRules>>();

		List<ProductRules> updatedList = new ArrayList<>();
		for (ProductRules req : requests) {
			if (req.getId() == null) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ID required");
			}
			// ← findByIdAndStatusNot instead of findByIdAndIsActiveTrue
			ProductRules entity = repository.findByIdAndStatusNot(req.getId(), "INACTIVE").orElseThrow(
					() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "ProductRule not found: " + req.getId()));

			entity.setProductCode(req.getProductCode());
			entity.setInspectionType(req.getInspectionType());
			entity.setCheckPoint(req.getCheckPoint());
			entity.setFloorValue(req.getFloorValue());
			entity.setStandardValue(req.getStandardValue());
			entity.setCeilingValue(req.getCeilingValue());
			entity.setUnit(req.getUnit());
			updatedList.add(repository.save(entity));
		}
		List<ProductRules> listData = repository.saveAll(requests);
		result.setCode("0000");
		result.setMessage("Success");
		result.setData(updatedList);
		return result;
	}

	public Result<ProductRules> softDelete(String id) {
		Result<ProductRules> result = new Result<>();
		try {
			List<ProductRules> list = repository.findByProductCode(id);
			if (!list.isEmpty()) {

				repository.deleteAll(list);
			}

			result.setCode("0000");
			result.setMessage("ProductRule deleted successfully.");

		} catch (Exception e) {
			result.setCode("9999");
			result.setMessage(e.getMessage());

		}
		return result;
	}

	public List<ProductRules> getByProductCode(String productCode) {
		return repository.findByProductCode(productCode);
	}

	public ProductSummary count() {

		// TODO Auto-generated method stub

		ProductSummary summary = new ProductSummary();
		summary.setActiveCount(repository.findAllActiveCount());
		summary.setNumericCount(repository.findAllInspectionTypeCount("numeric"));
		summary.setVisualCount(repository.findAllInspectionTypeCount("visual"));
		summary.setProductCount(repository.findAllProductCount());
		return summary;

	}
}