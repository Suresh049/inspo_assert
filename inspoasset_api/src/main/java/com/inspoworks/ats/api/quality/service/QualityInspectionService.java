package com.inspoworks.ats.api.quality.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Year;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import com.inspoworks.ats.api.quantity.model.GrAndInventoryDetailDto;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.inspoworks.ats.api.almaha.GrnDocumentDto;
import com.inspoworks.ats.api.almaha.GrnItemDto;
import com.inspoworks.ats.api.almaha.SapB1Service;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.dto.Result;
import com.inspoworks.ats.api.quality.ComplaintProduct;
import com.inspoworks.ats.api.quality.InventoryTrackingDetail;
import com.inspoworks.ats.api.quality.ProductMaster;
import com.inspoworks.ats.api.quality.QcSetup;
import com.inspoworks.ats.api.quality.QualityChecking;
import com.inspoworks.ats.api.quality.QualityCheckingResponse;
import com.inspoworks.ats.api.quality.repository.InventoryTrackingDetailRepository;
import com.inspoworks.ats.api.quality.repository.ProductMasterRepository;
import com.inspoworks.ats.api.quality.repository.ProductRulesRepository;
import com.inspoworks.ats.api.quality.repository.QcSetupRepository;
import com.inspoworks.ats.api.quality.repository.QualityCheckingResponseRepository;
import com.inspoworks.ats.api.quality.repository.QualityInspectionRepository;
import com.inspoworks.ats.api.quantity.model.GrnList;
import com.inspoworks.ats.api.quantity.model.QualityInspectionSummary;

@Service
@Transactional
public class QualityInspectionService {
	private Logger logger = LogManager.getLogger(QualityInspectionService.class);
	@Autowired
	private QualityInspectionRepository qualityInspectionRepository;

	@Autowired
	private ProductRulesRepository productRulesRepository;

	@Autowired
	private ProductMasterRepository productMasterRepository;

	@Autowired
	private QualityCheckingResponseRepository checkingResponseRepository;

	@Autowired
	private InventoryTrackingDetailRepository inventoryTrackingDetailRepository;

	@Autowired
	private SapB1Service sapB1Service;
	
	@Autowired
	private QcSetupRepository qcSetupRepository;

	@Autowired
	private com.inspoworks.ats.api.quality.repository.ComplaintDetailsRepository complaintDetailsRepository;

	public List<QualityChecking> getAll() {

		return qualityInspectionRepository.findAll();
	}

	public Optional<QualityChecking> getById(Integer id) {

		return qualityInspectionRepository.findById(id);
	}

	public Result<QualityChecking> create(QualityChecking qualityInspection) {
		Result<QualityChecking> result = new Result<>();

//    if (qualityInspection.getDocumentNumber() == null
//            || qualityInspection.getDocumentNumber().isBlank()) {
//        qualityInspection.setDocumentNumber(generateDocumentNumber());
//    }
//    if (qualityInspection.getPostingDate() == null) {
//        qualityInspection.setPostingDate(new Date());
//    }
//    if (qualityInspectionRepository.existsByDocumentNumber(
//            qualityInspection.getDocumentNumber())) {
//        result.setCode("9999");
//        result.setMessage("Document number already exists");
//        return result;
//    }

//    if (qualityInspection.getCheckpoints() != null) {
//        int line = 1;
//        for (QcGatePassReading r : qualityInspection.getCheckpoints()) {
//            if (r.getLineNo() == null) {
//                r.setLineNo(line++);
//            }
//        }
//    }

		CommonUtil.setCreatedOn(qualityInspection);
		qualityInspectionRepository.save(qualityInspection);

		result.setCode("0000");
		result.setMessage("Successfully created");
		result.setData(qualityInspection);
		return result;
	}

	public Result<QualityChecking> update(Integer id, QualityChecking request) {
		Result<QualityChecking> result = new Result<>();

		QualityChecking existing = qualityInspectionRepository.findById(id).orElse(null);

		if (existing == null) {
			result.setCode("9999");
			result.setMessage("Quality Inspection not found with id: " + id);
			return result;
		}

//    existing.setPostingDate(request.getPostingDate());
//    existing.setDocumentDate(request.getDocumentDate());
//    existing.setDocumentType(request.getDocumentType());
//    existing.setProducts(request.getProducts());
//    existing.setGrNumber(request.getGrNumber());

//    existing.getCheckpoints().clear();
//    if (request.getCheckpoints() != null) {
//        int line = 1;
//        for (QcGatePassReading r : request.getCheckpoints()) {
//            if (r.getLineNo() == null) {
//                r.setLineNo(line++);
//            }
//            existing.getCheckpoints().add(r);
//        }
//    }

		CommonUtil.setModifiedOn(existing);
		qualityInspectionRepository.save(existing);

		result.setCode("0000");
		result.setMessage("Successfully updated");
		result.setData(existing);
		return result;
	}

	public void delete(Integer id) {

		qualityInspectionRepository.deleteById(id);
	}

	private String generateDocumentNumber() {

		long count = qualityInspectionRepository.count() + 1;

		return String.format("QI-%06d", count);
	}

	public Page<QualityChecking> pageData(PageRequestData p) {
		Pageable pageable = PageRequest.of(p.getPage(), p.getSize(), Sort.unsorted());

		String search = (p.getSearch() != null && !p.getSearch().isBlank())
				? "%" + p.getSearch().trim().toLowerCase() + "%"
				: "%";

		String documentType = (p.getDocumentType() != null && !p.getDocumentType().isBlank())
				? p.getDocumentType().trim()
				: "%";

		LocalDateTime startDate = LocalDateTime.of(2000, 1, 1, 0, 0, 0);
		LocalDateTime endDate = LocalDateTime.of(2099, 12, 31, 23, 59, 59);

		try {
			if (p.getStartDate() != null && !p.getStartDate().isBlank())
				startDate = LocalDate.parse(p.getStartDate()).atStartOfDay();
			if (p.getEndDate() != null && !p.getEndDate().isBlank())
				endDate = LocalDate.parse(p.getEndDate()).atTime(23, 59, 59);
		} catch (Exception e) {
			logger.warn("Invalid date: {}", e.getMessage());
		}
//    qualityInspectionRepository.findByFilters(
//            search, documentType, startDate, endDate, pageable);
		return null;
	}

	public QualityInspectionSummary count() {

		QualityInspectionSummary summary = new QualityInspectionSummary();
		summary.setGrnCount(qualityInspectionRepository.statusCount("grn"));
		summary.setProductionCount(qualityInspectionRepository.statusCount("production"));
		summary.setReturnCount(qualityInspectionRepository.statusCount("customer_return"));
		summary.setTotalCount(qualityInspectionRepository.totalCount());
		return summary;
	}

	public List<String> findAllGrns(String docType) {

		// return qualityInspectionRepository.findAllGrns(docType);
		return null;
	}

	public String getDocNumber() {

		int currentYear = Year.now().getValue();

//	    QualityInspection last =
//	            qualityInspectionRepository.findTopByOrderByIdDesc();
		QualityCheckingResponse last = checkingResponseRepository.findTopByOrderByIdDesc();
		// First document
		if (last == null || last.getDocumentNumber() == null) {
			return String.format("QC-%d-001", currentYear);
		}

		String lastDocNo = last.getDocumentNumber();

		try {

			// Example:
			// GRN-2026-001

			String[] parts = lastDocNo.split("-");

			int lastYear = Integer.parseInt(parts[1]);

			int number;

			// Reset counter if year changed
			if (lastYear != currentYear) {
				number = 1;
			} else {
				number = Integer.parseInt(parts[2]) + 1;
			}

			return String.format("QC-%d-%03d", currentYear, number);

		} catch (Exception e) {

			return String.format("QC-%d-001", currentYear);
		}
	}

	public List<GrnList> getAllGrNumbers() {

		List<QcSetup> qcList = qcSetupRepository.findAll();
		if (qcList.isEmpty()) {
//			result.setCode("9999");
//			result.setMessage("QC Warehouse Setup is not configured. Please configure it before proceeding.");
			return null;
		}
	    List<GrnList> list = qualityInspectionRepository.findAllGrNumbers(qcList.get(0).getQualityWarehouse());

	    if (!list.isEmpty()) {

	        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd");

	        for (GrnList grnList : list) {

	            if (grnList.getDocDate() != null) {

	                LocalDate localDate =
	                        LocalDate.parse(grnList.getDocDate(), formatter);

	                grnList.setDocumentDate(
	                        java.sql.Date.valueOf(localDate)
	                );
	            }
	        }
	    }

	    return list;
	}

	public List<GrnList> getAllProductionNumbers() {
		List<QcSetup> qcList = qcSetupRepository.findAll();
		if (qcList.isEmpty()) {
//			result.setCode("9999");
//			result.setMessage("QC Warehouse Setup is not configured. Please configure it before proceeding.");
			return null;
		}

	    List<GrnList> list = qualityInspectionRepository.findAllProductionNumbers(qcList.get(0).getQualityWarehouse());

	    if (!list.isEmpty()) {

	        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd");

	        for (GrnList grnList : list) {

	            if (grnList.getDocDate() != null) {

	                LocalDate localDate =
	                        LocalDate.parse(grnList.getDocDate(), formatter);

	                grnList.setDocumentDate(
	                        java.sql.Date.valueOf(localDate)
	                );
	            }
	        }
	    }

	    return list;
	}

	public Result<GrAndInventoryDetailDto> getDetailByGrNumber(String grNumber) {
		Result<GrAndInventoryDetailDto> result=new Result<GrAndInventoryDetailDto>();
		try {

			GrAndInventoryDetailDto grAndInventoryDetailDto=new GrAndInventoryDetailDto();
			Optional<QualityChecking> optional=qualityInspectionRepository.findByDocEntry(Integer.valueOf(grNumber));
			if(optional.isPresent()) {
				boolean isProduction = "production".equalsIgnoreCase(optional.get().getDocumentType());
				boolean isCustomerReturn = "customer_return".equalsIgnoreCase(optional.get().getDocumentType());
				List<InventoryTrackingDetail> trackList=inventoryTrackingDetailRepository.findByQcId(optional.get().getId());
				if(!trackList.isEmpty()) {
					List<GrNumberDetailDto> grnList = new ArrayList<>();
					for (InventoryTrackingDetail inventoryTrackingDetail : trackList) {
						GrNumberDetailDto dto =new GrNumberDetailDto();
						dto.setProductCode(inventoryTrackingDetail.getItemCode());
						dto.setProductName(inventoryTrackingDetail.getItemDescription());
                        
						dto.setProductRules(productRulesRepository.findByProductCode(inventoryTrackingDetail.getItemCode()));
						grnList.add(dto);
					}
					grAndInventoryDetailDto.setInventoryList(trackList);
					grAndInventoryDetailDto.setGrList(grnList);
					result.setCode("0000");
					result.setMessage("Success");
					result.setData(grAndInventoryDetailDto);
					return result;
				}else if (isCustomerReturn) {
					// Customer returns aren't backed by SAP — the line items come from
					// the complaint's own product list (with the customer's returnQuantity).
					com.inspoworks.ats.api.quality.ComplaintDetails complaint =
							complaintDetailsRepository.findById(Long.valueOf(grNumber)).orElse(null);

					List<ComplaintProduct> products = complaint != null && complaint.getProductList() != null
							? complaint.getProductList()
							: java.util.Collections.emptyList();

					if (!products.isEmpty()) {
						List<InventoryTrackingDetail> returnTrackList = new ArrayList<>();
						for (ComplaintProduct product : products) {
							InventoryTrackingDetail detail = new InventoryTrackingDetail();
							detail.setQualityCheckingId(optional.get().getId());
							detail.setItemCode(product.getProductCode());
							detail.setItemDescription(product.getProductName());
							detail.setQuantity(product.getReturnQuantity());
							detail.setTrackingType("NONE");
							returnTrackList.add(detail);
						}
						returnTrackList = inventoryTrackingDetailRepository.saveAll(returnTrackList);

						List<GrNumberDetailDto> grnList = new ArrayList<>();
						for (InventoryTrackingDetail detail : returnTrackList) {
							GrNumberDetailDto dto = new GrNumberDetailDto();
							dto.setProductCode(detail.getItemCode());
							dto.setProductName(detail.getItemDescription());
							dto.setProductRules(productRulesRepository.findByProductCode(detail.getItemCode()));
							grnList.add(dto);
						}
						grAndInventoryDetailDto.setGrList(grnList);
						grAndInventoryDetailDto.setInventoryList(returnTrackList);
						result.setCode("0000");
						result.setMessage("Success");
						result.setData(grAndInventoryDetailDto);
						return result;
					}
				}else {
					
					Result<List<InventoryTrackingDetail>>  list= isProduction
							? sapB1Service.getProductionItems(Integer.valueOf(grNumber))
							: sapB1Service.getGrnItems("RM",Integer.valueOf(grNumber));

					if (list.getData() != null && !list.getData().isEmpty()) {
						List<GrNumberDetailDto> grnList = new ArrayList<>();
						for (InventoryTrackingDetail grnItemDto : list.getData()) {

							GrNumberDetailDto dto =new GrNumberDetailDto();
							dto.setProductCode(grnItemDto.getItemCode());
							dto.setProductName(grnItemDto.getItemDescription());

							dto.setProductRules(productRulesRepository.findByProductCode(grnItemDto.getItemCode()));
							grnList.add(dto);

						}
						grAndInventoryDetailDto.setGrList(grnList);
						grAndInventoryDetailDto.setInventoryList(list.getData());
						result.setCode(list.getCode());
						result.setMessage(list.getMessage());
						result.setData(grAndInventoryDetailDto);
						return result;
					}
				}
			}else {
				result.setCode("9999");
				result.setMessage("Document number is not found");
				return result;
			}




		} catch (Exception e) {
			// TODO: handle exception
			//e.getStackTrace();
			result.setCode("9999");
			result.setMessage(e.getMessage());
			return result;
		}
		return result;
	}

	public List<GrnDocumentDto> bulkCreate(List<GrnDocumentDto> t) {
		if (!t.isEmpty()) {
			for (GrnDocumentDto grnDocumentDto : t) {
				Optional<QualityChecking> optional = qualityInspectionRepository
						.findByDocNum(grnDocumentDto.getDocNum());
				if (!optional.isPresent()) {
					QualityChecking qc = new QualityChecking();
					qc.setCardName(grnDocumentDto.getCardName());
					qc.setCreatedOn(new Date());
					qc.setDocDate(grnDocumentDto.getDocDate());
					qc.setDocEntry(grnDocumentDto.getDocEntry());
					qc.setDocNum(grnDocumentDto.getDocNum());
					qc.setDocumentType("grn");
					qc.setVersionNo(0);
					qualityInspectionRepository.save(qc);
				}

			}
		}
		return t;
	}

	public List<InventoryTrackingDetail> trackingData(String grNumber) {
		// TODO Auto-generated method stub
		Optional<QualityChecking> optional =qualityInspectionRepository.findByDocEntry(Integer.valueOf(grNumber));
		if(optional.isPresent()) {
			return inventoryTrackingDetailRepository.findByQcId(optional.get().getId());
		}
		return inventoryTrackingDetailRepository.findAll();
	}

	public List<InventoryTrackingDetail> bulkCreateTrackingData(List<InventoryTrackingDetail> t, Integer id) {
		// TODO Auto-generated method stub
		t.stream().forEach(d->{
			d.setQualityCheckingId(id);
		});
		inventoryTrackingDetailRepository.saveAll(t);
		return t;
	}


	public List<GrnList> getAllComplaintsGrNumbers(String customerId) {

	    return qualityInspectionRepository.getAllComplaintsGrNumbers(customerId);

	   
	}
}
