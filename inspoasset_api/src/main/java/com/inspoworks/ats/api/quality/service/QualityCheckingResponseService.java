package com.inspoworks.ats.api.quality.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Year;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.inspoworks.ats.api.almaha.SapB1Service;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.dto.Result;
import com.inspoworks.ats.api.masters.model.InspectionImage;
import com.inspoworks.ats.api.model.File;
import com.inspoworks.ats.api.quality.InventoryTrackingDetail;
import com.inspoworks.ats.api.quality.ProductRules;
import com.inspoworks.ats.api.quality.QcGatePassReading;
import com.inspoworks.ats.api.quality.QcSetup;
import com.inspoworks.ats.api.quality.QualityChecking;
import com.inspoworks.ats.api.quality.QualityCheckingResponse;
import com.inspoworks.ats.api.quality.StockTransferLog;
import com.inspoworks.ats.api.quality.repository.InspectionImageRepository;
import com.inspoworks.ats.api.quality.repository.InventoryTrackingDetailRepository;
import com.inspoworks.ats.api.quality.repository.ProductMasterRepository;
import com.inspoworks.ats.api.quality.repository.ProductRulesRepository;
import com.inspoworks.ats.api.quality.repository.QcGatePassReadingRepository;
import com.inspoworks.ats.api.quality.repository.QcSetupRepository;
import com.inspoworks.ats.api.quality.repository.QualityCheckingResponseRepository;
import com.inspoworks.ats.api.quality.repository.QualityInspectionRepository;
import com.inspoworks.ats.api.quality.repository.StockTransferLogRepository;
import com.inspoworks.ats.api.quantity.model.QualityInspectionSummary;
import com.inspoworks.ats.api.service.FileStorageService;

@Service
@Transactional
public class QualityCheckingResponseService {

	private Logger logger = LogManager.getLogger(QualityCheckingResponseService.class);

	@Autowired
	private QualityCheckingResponseRepository repository;

	@Autowired
	private QualityInspectionRepository inspectionRepository;

	@Autowired
	private ProductRulesRepository productRulesRepository;
	@Autowired
	private FileStorageService fileService;
	@Autowired
	private ProductMasterRepository productMasterRepository;
	@Autowired
	private InventoryTrackingDetailRepository inventoryTrackingDetailRepository;

	@Autowired
	private QcGatePassReadingRepository qcInventoryTrackingRepository;

	@Autowired
	private QcGatePassReadingRepository gatePassReadingRepository;

	@Autowired
	private QcSetupRepository qcSetupRepository;

	@Autowired
	private SapB1Service sapB1Service;

	@Autowired
	private QualityCheckingExportService exportService;
	
	@Autowired
	private StockTransferLogRepository stockTransferLogRepository;
	
	@Autowired
	private InspectionImageRepository inspectionImageRepository;
	


	public List<QualityCheckingResponse> getAll() {
		return repository.findAll();
	}

	public Optional<QualityCheckingResponse> getById(Integer id) {

		Optional<QualityCheckingResponse> checkOptional = repository.findById(id);
		if (checkOptional.isPresent()) {
			String numericPart = checkOptional.get().getGrNumber().replaceAll("\\D", "");
			Optional<QualityChecking> optional = inspectionRepository.findByDocEntry(Integer.valueOf(numericPart));
			if (optional.isPresent()) {
				checkOptional.get().setInventoryTrackingDetails(
						inventoryTrackingDetailRepository.findByQcId(optional.get().getId()));
				checkOptional.get().setCardName(optional.get().getCardName());
			}
		}

		return checkOptional;
	}

	// public Result<QualityCheckingResponse> create(QualityCheckingResponse req) {
	// Result<QualityCheckingResponse> result = new Result<>();

	// if (req.getDocumentNumber() == null || req.getDocumentNumber().isBlank()) {
	// req.setDocumentNumber(generateDocumentNumber());
	// }
	// if (req.getPostingDate() == null) {
	// req.setPostingDate(new Date());
	// }
	// if (repository.existsByDocumentNumber(req.getDocumentNumber())) {
	// result.setCode("9999");
	// result.setMessage("Document number already exists");
	// return result;
	// }

	// if (req.getCheckpoints() != null) {
	// int line = 1;
	// for (QcGatePassReading r : req.getCheckpoints()) {
	// if (r.getLineNo() == null) r.setLineNo(line++);
	// }
	// }

	// CommonUtil.setCreatedOn(req);
	// repository.save(req);

	// result.setCode("0000");
	// result.setMessage("Successfully created");
	// result.setData(req);
	// return result;
	// }

	// public Result<QualityCheckingResponse> update(Integer id,
	// QualityCheckingResponse request) {
	// Result<QualityCheckingResponse> result = new Result<>();

	// QualityCheckingResponse existing = repository.findById(id).orElse(null);
	// if (existing == null) {
	// result.setCode("9999");
	// result.setMessage("Record not found with id: " + id);
	// return result;
	// }

	// existing.setInspectionId(request.getInspectionId());
	// existing.setGatePassNo(request.getGatePassNo());
	// existing.setPostingDate(request.getPostingDate());
	// existing.setDocumentDate(request.getDocumentDate());
	// existing.setDocumentType(request.getDocumentType());
	// // existing.setProductCode(request.getProductCode());
	// existing.setGrNumber(request.getGrNumber());

	// existing.getCheckpoints().clear();
	// if (request.getCheckpoints() != null) {
	// int line = 1;
	// for (QcGatePassReading r : request.getCheckpoints()) {
	// if (r.getLineNo() == null) r.setLineNo(line++);
	// existing.getCheckpoints().add(r);
	// }
	// }

	// CommonUtil.setModifiedOn(existing);
	// repository.save(existing);

	// result.setCode("0000");
	// result.setMessage("Successfully updated");
	// result.setData(existing);
	// return result;
	// }
	public Result<QualityCheckingResponse> create(QualityCheckingResponse req) {
		Result<QualityCheckingResponse> result = new Result<>();

		if (req.getDocumentNumber() == null || req.getDocumentNumber().isBlank()) {
			req.setDocumentNumber(generateDocumentNumber());
		}
		if (req.getPostingDate() == null) {
			req.setPostingDate(new Date());
		}
		if (repository.existsByDocumentNumber(req.getDocumentNumber())) {
			result.setCode("9999");
			result.setMessage("Document number already exists");
			return result;
		}

		if (req.getCheckpoints() != null) {
			int line = 1;
			for (QcGatePassReading r : req.getCheckpoints()) {
				if (r.getLineNo() == null)
					r.setLineNo(line++);
			}
		}

		if(req.getAttachementFile() == null) {
			req.setAttachementFile(new ArrayList<>());	
		}
		

		CommonUtil.setCreatedOn(req);

		if (!req.getInventoryTrackingDetails().isEmpty()) {
			for (InventoryTrackingDetail trackingDetail : req.getInventoryTrackingDetails()) {
				Optional<InventoryTrackingDetail> optional = inventoryTrackingDetailRepository
						.findById(trackingDetail.getId());
				if (optional.isPresent()) {

					optional.get().setAcceptedQty(trackingDetail.getAcceptedQty());
					optional.get().setQuarantineQty(trackingDetail.getQuarantineQty());
					optional.get().setRejectedQty(trackingDetail.getRejectedQty());
					inventoryTrackingDetailRepository.save(optional.get());
				} else {
					String numericPart = req.getGrNumber().replaceAll("\\D", "");
					Optional<QualityChecking> optional2 = inspectionRepository
							.findByDocEntry(Integer.valueOf(numericPart));
					if (optional2.isPresent()) {
						trackingDetail.setQualityCheckingId(optional2.get().getId());
					}
					inventoryTrackingDetailRepository.save(trackingDetail);
				}

			}
		}

		QualityCheckingResponse saved = repository.save(req);


		result.setCode("0000");
		result.setMessage("Successfully created");
		result.setData(saved);
		return result;
	}
	@Transactional
	public Result<QualityCheckingResponse> createReturn(QualityCheckingResponse req) {
		Result<QualityCheckingResponse> result = new Result<>();

		if (req.getDocumentNumber() == null || req.getDocumentNumber().isBlank()) {
			req.setDocumentNumber(generateDocumentNumber());
		}
		if (req.getPostingDate() == null) {
			req.setPostingDate(new Date());
		}
//		if (repository.existsByDocumentNumber(req.getDocumentNumber())) {
//			result.setCode("9999");
//			result.setMessage("Document number already exists");
//			return result;
//		}

		if (req.getCheckpoints() != null) {
			int line = 1;
			for (QcGatePassReading r : req.getCheckpoints()) {
				if (r.getLineNo() == null)
					r.setLineNo(line++);
			}
		}

		if(req.getAttachementFile() == null) {
			req.setAttachementFile(new ArrayList<>());	
		}
		

		CommonUtil.setCreatedOn(req);

	

		QualityCheckingResponse saved = repository.save(req);

		if (!req.getInventoryTrackingDetails().isEmpty()) {
			for (InventoryTrackingDetail trackingDetail : req.getInventoryTrackingDetails()) {
			
					trackingDetail.setQualityCheckingId(saved.getId());
					
					inventoryTrackingDetailRepository.save(trackingDetail);
				

			}
		}

		result.setCode("0000");
		result.setMessage("Successfully created");
		result.setData(saved);
		return result;
	}

	public Result<QualityCheckingResponse> update(Integer id, QualityCheckingResponse request) {
		Result<QualityCheckingResponse> result = new Result<>();

		QualityCheckingResponse existing = repository.findById(id).orElse(null);
		if (existing == null) {
			result.setCode("9999");
			result.setMessage("Record not found with id: " + id);
			return result;
		}

		existing.setInspectionId(request.getInspectionId());
		existing.setGatePassNo(request.getGatePassNo());
		existing.setPostingDate(request.getPostingDate());
		existing.setDocumentDate(request.getDocumentDate());
		existing.setDocumentType(request.getDocumentType());
		existing.setGrNumber(request.getGrNumber());
		existing.getCheckpoints().clear();
		if (request.getCheckpoints() != null) {
			int line = 1;
			for (QcGatePassReading r : request.getCheckpoints()) {
				if (r.getLineNo() == null)
					r.setLineNo(line++);
				existing.getCheckpoints().add(r);
			}
		}

		existing.getAttachementFile().clear();
		if (request.getAttachementFile() != null) {
		    for (InspectionImage img : request.getAttachementFile()) {
		        // id must be null so Hibernate treats it as a new row under the join column,
		        // otherwise a detached entity with a stale id can cause a merge/duplicate issue
		        img.setId(null);
		        existing.getAttachementFile().add(img);
		    }
		}
	
		if (!request.getInventoryTrackingDetails().isEmpty()) {
			for (InventoryTrackingDetail trackingDetail : request.getInventoryTrackingDetails()) {
				Optional<InventoryTrackingDetail> optional = inventoryTrackingDetailRepository
						.findById(trackingDetail.getId());
				if (optional.isPresent()) {
					optional.get().setAcceptedQty(trackingDetail.getAcceptedQty());
					optional.get().setQuarantineQty(trackingDetail.getQuarantineQty());
					optional.get().setRejectedQty(trackingDetail.getRejectedQty());
					inventoryTrackingDetailRepository.save(optional.get());
				} else {
					String numericPart = request.getGrNumber().replaceAll("\\D", "");
					Optional<QualityChecking> optional2 = inspectionRepository
							.findByDocEntry(Integer.valueOf(numericPart));
					if (optional2.isPresent()) {
						trackingDetail.setQualityCheckingId(optional2.get().getId());
					}
					inventoryTrackingDetailRepository.save(trackingDetail);
				}

			}
		}
		CommonUtil.setModifiedOn(existing);
		QualityCheckingResponse updated = repository.save(existing);

		result.setCode("0000");
		result.setMessage("Successfully updated");
		result.setData(updated);
		return result;
	}

	public Result<QualityCheckingResponse> delete(Integer id) {
		Result<QualityCheckingResponse> result = new Result<QualityCheckingResponse>();
		Optional<QualityCheckingResponse> optional = repository.findById(id);
		if (optional.isPresent()) {
			String numericPart = optional.get().getGrNumber().replaceAll("\\D", "");
			System.err.println("numericPart ->" + numericPart);
			Optional<QualityChecking> qcOptional = inspectionRepository.findByDocEntry(Integer.valueOf(numericPart));
			if (qcOptional.isPresent()) {
				System.err.println("qcid ->" + qcOptional.get().getId());
				List<InventoryTrackingDetail> inventoryList = inventoryTrackingDetailRepository
						.findByQcId(qcOptional.get().getId());
				if (!inventoryList.isEmpty()) {
					for (InventoryTrackingDetail inventoryTrackingDetail : inventoryList) {
						inventoryTrackingDetail.setAcceptedQty("0.00");
						inventoryTrackingDetail.setRejectedQty("0.00");
						inventoryTrackingDetail.setQuarantineQty("0.00");
						inventoryTrackingDetailRepository.save(inventoryTrackingDetail);
					}
				}

			}
			repository.deleteById(id);
		}

		result.setCode("0000");
		result.setMessage("Deleted successfully");
		return result;
	}

	public Page<QualityCheckingResponse> pageData(PageRequestData p) {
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
		Page<QualityCheckingResponse> page = repository.findByFilters(search, documentType, startDate, endDate,
				pageable);
		if (!page.getContent().isEmpty()) {
			page.getContent().stream().forEach(t -> {
				String numericPart = t.getGrNumber().replaceAll("\\D", "");
				System.err.println("numericPart ->" + numericPart);
				Optional<QualityChecking> optional = inspectionRepository.findByDocEntry(Integer.valueOf(numericPart));
				if (optional.isPresent()) {
					System.err.println("qcid ->" + optional.get().getId());
					t.setInventoryTrackingDetails(inventoryTrackingDetailRepository.findByQcId(optional.get().getId()));
					t.setCardName(optional.get().getCardName());
					t.setDocNum(optional.get().getDocNum());
				}

			});
		}
		return page;
	}

	public QualityInspectionSummary count() {
		QualityInspectionSummary summary = new QualityInspectionSummary();
		summary.setGrnCount(repository.statusCount("grn"));
		summary.setProductionCount(repository.statusCount("production"));
		summary.setReturnCount(repository.statusCount("customer_return"));
		summary.setTotalCount(repository.totalCount());
		return summary;
	}

	public List<String> findAllGrns(String docType) {
		return repository.findAllGrns(docType);
	}

	public String getDocNumber() {
		int currentYear = Year.now().getValue();
		QualityCheckingResponse last = repository.findTopByOrderByIdDesc();

		if (last == null || last.getDocumentNumber() == null) {
			return String.format("QC-%d-001", currentYear);
		}
		try {
			String[] parts = last.getDocumentNumber().split("-");
			int lastYear = Integer.parseInt(parts[1]);
			int number = (lastYear != currentYear) ? 1 : Integer.parseInt(parts[2]) + 1;
			return String.format("QC-%d-%03d", currentYear, number);
		} catch (Exception e) {
			return String.format("QC-%d-001", currentYear);
		}
	}

	public List<String> getAllGrNumbers() {
		return repository.findAllGrNumbers();
	}

	private String generateDocumentNumber() {
		long count = repository.count() + 1;
		return String.format("QC-%06d", count);
	}

	public List<GrNumberDetailDto> getDetailByGrNumber(String grNumber) {

		QualityCheckingResponse qi = repository.findByGrNumber(grNumber)
				.orElseThrow(() -> new RuntimeException("GR Number not found: " + grNumber));

		Map<String, GrNumberDetailDto> productMap = new LinkedHashMap<>();

		for (QcGatePassReading qcreading : qi.getCheckpoints()) {

			String productCode = qcreading.getProductCode();

			GrNumberDetailDto dto = productMap.computeIfAbsent(productCode, code -> {

				GrNumberDetailDto d = new GrNumberDetailDto();
				d.setProductCode(code);

				productMasterRepository.findByProductCode(code).ifPresent(pm -> d.setProductName(pm.getProductName()));

				d.setProductRules(new ArrayList<>());
				return d;
			});

			ProductRules rule = new ProductRules();
			rule.setId(qcreading.getId());
			rule.setCheckPoint(qcreading.getCpCode());
			rule.setInspectionType(qcreading.getInspectionType());
			rule.setFloorValue(qcreading.getFloorValue());
			rule.setStandardValue(qcreading.getStandardValue());
			rule.setCeilingValue(qcreading.getCeilingValue());
			rule.setUnit(qcreading.getUnit());
			rule.setRemark(qcreading.getRemarks());
			rule.setReading(qcreading.getReading());
			rule.setVerdict(qcreading.getVerdict());
			rule.setProductCode(qcreading.getProductCode());

			dto.getProductRules().add(rule);
		}

		return new ArrayList<>(productMap.values());
	}

	public QCSummaryResponse getQCSummary() {

		Map<String, Object> totals = repository.getQCTotals();
		List<Map<String, Object>> items = inspectionRepository.getItemSummary();
		List<Map<String, Object>> checkPoints = qcInventoryTrackingRepository.getItemCheckPoint();
		List<QCSummaryResponse.ItemSummaryDTO> itemSummary = items.stream()
				.map(row -> new QCSummaryResponse.ItemSummaryDTO((String) row.get("productCode"),
						(String) row.get("productName"), toLong(row.get("acceptedQty")), toLong(row.get("rejectedQty")),
						toLong(row.get("quarantineQty"))))
				.collect(Collectors.toList());

		List<QCSummaryResponse.ItemCheckPointDTO> itemCheckPoint = checkPoints.stream()
				.map(row -> new QCSummaryResponse.ItemCheckPointDTO((String) row.get("productCode"),
						(String) row.get("productName"), toLong(row.get("passCount")), toLong(row.get("failCount"))))
				.collect(Collectors.toList());

		return new QCSummaryResponse(toLong(totals.get("totalAcceptedQty")), toLong(totals.get("totalRejectedQty")),
				toLong(totals.get("totalQuarantineQty")), itemSummary, itemCheckPoint);
	}

	private Long toLong(Object value) {
		if (value == null)
			return 0L;
		if (value instanceof Number)
			return ((Number) value).longValue();
		return Long.parseLong(value.toString());
	}

	public Result<List<StockTransferLog>> qcTransfer(Integer docEntry) {
		Result<List<StockTransferLog>> result = new Result<List<StockTransferLog>>();
		List<QcSetup> setUp = qcSetupRepository.findAll();
		if (setUp.isEmpty()) {
			result.setCode("9999");
			result.setMessage("QC Setup not configured. Please configure warehouse settings first.");
			return result;
		}

		QcSetup setup = setUp.get(0);
		String qualityWarehouse = setup.getQualityWarehouse();
		String clearedWarehouse = setup.getClearedWarehouse();
		String scrappedWarehouse = setup.getScrappedWarehouse();
		String quarantineWarehouse = setup.getQuarantineWarehouse();

		Optional<QualityChecking> optional = inspectionRepository.findByDocEntry(docEntry);
		if (optional.isEmpty()) {
			result.setCode("9999");
			result.setMessage("Quality Inspection not found for docEntry: " + docEntry);
			return result;
		}

		QualityChecking qc = optional.get();
		Integer qcId = qc.getId();
		String docDate = formatDocDate(qc.getDocDate());
		Integer docentry = qc.getDocEntry();
		Integer docNum = qc.getDocNum();
		String qcNum = null;

		Optional<QualityCheckingResponse> qcCheck = repository.findByGrNumber(String.valueOf(docentry));
		if (qcCheck.isPresent()) {
			qcNum = qcCheck.get().getDocumentNumber();
		}

		// ── Build ALL transfer lines (accepted/rejected/quarantine × none/batch/serial)
		// into a single StockTransferLines list — SAP now gets one combined call.
		List<Map<String, Object>> lines = new ArrayList<>();

		// ── 1. NON-BATCH / NON-SERIAL ──────────────────────────────
		List<InventoryTrackingDetail> nonList = inventoryTrackingDetailRepository.findTrackingList("NONE", qcId);

		if (!nonList.isEmpty()) {
			List<InventoryTrackingDetail> acceptedNon = nonList.stream()
					.filter(d -> parseBigDecimal(d.getAcceptedQty()).compareTo(BigDecimal.ZERO) > 0)
					.collect(Collectors.toList());
			lines.addAll(buildNoneLines(qualityWarehouse, clearedWarehouse, acceptedNon, "acceptedQty", docNum, qcNum,
					docentry));

			List<InventoryTrackingDetail> rejectedNon = nonList.stream()
					.filter(d -> parseBigDecimal(d.getRejectedQty()).compareTo(BigDecimal.ZERO) > 0)
					.collect(Collectors.toList());
			lines.addAll(buildNoneLines(qualityWarehouse, scrappedWarehouse, rejectedNon, "rejectedQty", docNum,
					qcNum, docentry));

			List<InventoryTrackingDetail> quarantineNon = nonList.stream()
					.filter(d -> parseBigDecimal(d.getQuarantineQty()).compareTo(BigDecimal.ZERO) > 0)
					.collect(Collectors.toList());
			lines.addAll(buildNoneLines(qualityWarehouse, quarantineWarehouse, quarantineNon, "quarantineQty", docNum,
					qcNum, docentry));
		}

		// ── 2. BATCH ────────────────────────────────────────────────
		List<InventoryTrackingDetail> batchList = inventoryTrackingDetailRepository.findTrackingList("BATCH", qcId);

		if (!batchList.isEmpty()) {
			Map<String, List<InventoryTrackingDetail>> acceptedBatchMap = batchList.stream()
					.filter(d -> parseBigDecimal(d.getAcceptedQty()).compareTo(BigDecimal.ZERO) > 0)
					.collect(Collectors.groupingBy(InventoryTrackingDetail::getItemCode));
			lines.addAll(buildBatchLines(qualityWarehouse, clearedWarehouse, acceptedBatchMap, "acceptedQty", docNum,
					qcNum, docentry));

			Map<String, List<InventoryTrackingDetail>> rejectedBatchMap = batchList.stream()
					.filter(d -> parseBigDecimal(d.getRejectedQty()).compareTo(BigDecimal.ZERO) > 0)
					.collect(Collectors.groupingBy(InventoryTrackingDetail::getItemCode));
			lines.addAll(buildBatchLines(qualityWarehouse, scrappedWarehouse, rejectedBatchMap, "rejectedQty", docNum,
					qcNum, docentry));

			Map<String, List<InventoryTrackingDetail>> quarantineBatchMap = batchList.stream()
					.filter(d -> parseBigDecimal(d.getQuarantineQty()).compareTo(BigDecimal.ZERO) > 0)
					.collect(Collectors.groupingBy(InventoryTrackingDetail::getItemCode));
			lines.addAll(buildBatchLines(qualityWarehouse, quarantineWarehouse, quarantineBatchMap, "quarantineQty",
					docNum, qcNum, docentry));
		}

		// ── 3. SERIAL ───────────────────────────────────────────────
		List<InventoryTrackingDetail> serialList = inventoryTrackingDetailRepository.findTrackingList("SERIAL", qcId);

		if (!serialList.isEmpty()) {
			Map<String, List<InventoryTrackingDetail>> acceptedSerialMap = serialList.stream()
					.filter(d -> parseBigDecimal(d.getAcceptedQty()).compareTo(BigDecimal.ZERO) > 0)
					.collect(Collectors.groupingBy(InventoryTrackingDetail::getItemCode));
			lines.addAll(buildSerialLines(qualityWarehouse, clearedWarehouse, acceptedSerialMap, docNum, qcNum,
					docentry));

			Map<String, List<InventoryTrackingDetail>> rejectedSerialMap = serialList.stream()
					.filter(d -> parseBigDecimal(d.getRejectedQty()).compareTo(BigDecimal.ZERO) > 0)
					.collect(Collectors.groupingBy(InventoryTrackingDetail::getItemCode));
			lines.addAll(buildSerialLines(qualityWarehouse, scrappedWarehouse, rejectedSerialMap, docNum, qcNum,
					docentry));

			Map<String, List<InventoryTrackingDetail>> quarantineSerialMap = serialList.stream()
					.filter(d -> parseBigDecimal(d.getQuarantineQty()).compareTo(BigDecimal.ZERO) > 0)
					.collect(Collectors.groupingBy(InventoryTrackingDetail::getItemCode));
			lines.addAll(buildSerialLines(qualityWarehouse, quarantineWarehouse, quarantineSerialMap, docNum, qcNum,
					docentry));
		}

		if (lines.isEmpty()) {
			result.setCode("9999");
			result.setMessage("No accepted, rejected, or quarantine quantities found to transfer for docEntry: "
					+ docEntry);
			return result;
		}

		String comments = buildTransferComments(qcNum, qc);
		// Header FromWarehouse/ToWarehouse are required by SAP but each line already
		// carries its own FromWarehouseCode/WarehouseCode, so the actual movement is
		// driven line-by-line; qualityWarehouse/clearedWarehouse here are just the
		// (SAP-mandated) header defaults.
		Map<String, Object> payload = buildHeader(docDate, qualityWarehouse, clearedWarehouse, comments, lines);

		try {
			String resp = sapB1Service.createStockTransfer(payload, docentry, "QC Transfer");
			if (resp == null) {
				result.setCode("9999");
				result.setMessage("Quality Transfer failed: no response from SAP B1 Service Layer.");
				result.setData(stockTransferLogRepository.findByDocEntry(docEntry));
			} else {
				result.setCode("0000");
				result.setMessage("Quality Transfer completed successfully.");
				result.setData(stockTransferLogRepository.findByDocEntry(docEntry));
			}
		} catch (HttpClientErrorException | HttpServerErrorException ex) {
			result.setCode("9999");
			result.setMessage("Quality Transfer failed: " + ex.getResponseBodyAsString());
			result.setData(stockTransferLogRepository.findByDocEntry(docEntry));
		} catch (Exception ex) {
			result.setCode("9999");
			result.setMessage("Quality Transfer failed: " + ex.getMessage());
			result.setData(stockTransferLogRepository.findByDocEntry(docEntry));
		}

		result.setData(stockTransferLogRepository.findByDocEntry(docEntry));
		return result;
	}

	// ── Builds the single Comments line: "QC Number: X, Document Date: dd-MM-yyyy,
	// GRN Number: Y" (or "Production Number: Y" when documentType is production).
	private String buildTransferComments(String qcNum, QualityChecking qc) {
		String formattedDate = formatDisplayDate(qc.getDocDate());
		String docTypeLabel;
		String docNumberValue;

		if ("production".equalsIgnoreCase(qc.getDocumentType())) {
			docTypeLabel = "Production Number";
			docNumberValue = qc.getProductionNo();
		} else {
			docTypeLabel = "GRN Number";
			docNumberValue = qc.getDocNum() != null ? String.valueOf(qc.getDocNum()) : null;
		}

		return String.format("QC Number: %s, Document Date: %s, %s: %s", qcNum, formattedDate, docTypeLabel,
				docNumberValue);
	}

	// ── DATE NORMALIZER ────────────────────────────────────────────────────────
//	private String formatDocDate(String rawDate) {
//	    if (rawDate == null || rawDate.isBlank()) return null;
//	    String trimmed = rawDate.trim();
//	    if (trimmed.matches("\\d{8}")) {
//	        return trimmed.substring(0, 4) + "-" + trimmed.substring(4, 6) + "-" + trimmed.substring(6, 8);
//	    }
//	    if (trimmed.matches("\\d{4}-\\d{2}-\\d{2}")) {
//	        return trimmed;
//	    }
//	    try {
//	        return LocalDate.parse(trimmed, DateTimeFormatter.ofPattern("yyyyMMdd")).toString();
//	    } catch (Exception e) {
//	        return trimmed;
//	    }
//	}

	private List<Map<String, Object>> buildSerialLines(String fromWh, String toWh,
			Map<String, List<InventoryTrackingDetail>> groupedByItem, Integer docNum, String qcNum,
			Integer docentry) {

		List<Map<String, Object>> lines = new ArrayList<>();
		for (Map.Entry<String, List<InventoryTrackingDetail>> entry : groupedByItem.entrySet()) {
			String itemCode = entry.getKey();
			List<InventoryTrackingDetail> rows = entry.getValue();

			BigDecimal totalQty = BigDecimal.valueOf(rows.size());
			List<Map<String, Object>> serialNumbers = new ArrayList<>();

			for (InventoryTrackingDetail d : rows) {
				Map<String, Object> serial = new HashMap<>();
				serial.put("InternalSerialNumber", d.getTrackingNumber());
				serialNumbers.add(serial);
			}

			Map<String, Object> line = new HashMap<>();
			line.put("ItemCode", itemCode);
			line.put("Quantity", totalQty);
			line.put("FromWarehouseCode", fromWh);
			line.put("WarehouseCode", toWh);
			line.put("SerialNumbers", serialNumbers);
			line.put("U_QCNum", qcNum);
			line.put("U_GRNEntry", String.valueOf(docentry));
			line.put("U_GRNNum", String.valueOf(docNum));
			lines.add(line);
		}
		return lines;
	}

	private List<Map<String, Object>> buildNoneLines(String fromWh, String toWh, List<InventoryTrackingDetail> rows,
			String qtyField, Integer docNum, String qcNum, Integer docentry) {

		List<Map<String, Object>> lines = new ArrayList<>();
		for (InventoryTrackingDetail d : rows) {
			BigDecimal qty = "acceptedQty".equals(qtyField) ? parseBigDecimal(d.getAcceptedQty())
					: "rejectedQty".equals(qtyField) ? parseBigDecimal(d.getRejectedQty())
							: parseBigDecimal(d.getQuarantineQty());

			Map<String, Object> line = new HashMap<>();
			line.put("ItemCode", d.getItemCode());
			line.put("Quantity", qty);
			line.put("FromWarehouseCode", fromWh);
			line.put("WarehouseCode", toWh);
			line.put("U_QCNum", qcNum);
			line.put("U_GRNEntry", String.valueOf(docentry));
			line.put("U_GRNNum", String.valueOf(docNum));
			lines.add(line);
		}
		return lines;
	}

	private List<Map<String, Object>> buildBatchLines(String fromWh, String toWh,
			Map<String, List<InventoryTrackingDetail>> groupedByItem, String qtyField, Integer docNum, String qcNum,
			Integer docentry) {

		List<Map<String, Object>> lines = new ArrayList<>();
		for (Map.Entry<String, List<InventoryTrackingDetail>> entry : groupedByItem.entrySet()) {
			String itemCode = entry.getKey();
			List<InventoryTrackingDetail> rows = entry.getValue();

			BigDecimal totalQty = BigDecimal.ZERO;
			List<Map<String, Object>> batchNumbers = new ArrayList<>();

			for (InventoryTrackingDetail d : rows) {
				BigDecimal qty = "acceptedQty".equals(qtyField) ? parseBigDecimal(d.getAcceptedQty())
						: "rejectedQty".equals(qtyField) ? parseBigDecimal(d.getRejectedQty())
								: parseBigDecimal(d.getQuarantineQty());
				totalQty = totalQty.add(qty);

				Map<String, Object> batch = new HashMap<>();
				batch.put("BatchNumber", d.getTrackingNumber());
				batch.put("Quantity", qty);
				batchNumbers.add(batch);
			}

			Map<String, Object> line = new HashMap<>();
			line.put("ItemCode", itemCode);
			line.put("Quantity", totalQty);
			line.put("FromWarehouseCode", fromWh);
			line.put("WarehouseCode", toWh);
			line.put("BatchNumbers", batchNumbers);
			line.put("U_QCNum", qcNum);
			line.put("U_GRNEntry", String.valueOf(docentry));
			line.put("U_GRNNum", String.valueOf(docNum));
			lines.add(line);
		}
		return lines;
	}

	private Map<String, Object> buildHeader(String docDate, String fromWh, String toWh, String comments,
			List<Map<String, Object>> lines) {

		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("DocDate", docDate);
		payload.put("FromWarehouse", fromWh);
		payload.put("ToWarehouse", toWh);
		payload.put("Comments", comments);
		payload.put("StockTransferLines", lines);
		return payload;
	}

// ── DATE NORMALIZER ─────────────────────────────────────────────────────────
// Converts "20260115" -> "2026-01-15". Leaves already-formatted dates as-is.
	private String formatDocDate(String rawDate) {
		if (rawDate == null || rawDate.isBlank())
			return null;
		String trimmed = rawDate.trim();
		if (trimmed.matches("\\d{8}")) {
			return trimmed.substring(0, 4) + "-" + trimmed.substring(4, 6) + "-" + trimmed.substring(6, 8);
		}
		if (trimmed.matches("\\d{4}-\\d{2}-\\d{2}")) {
			return trimmed; // already correct
		}
		// Fallback: try parsing common alt formats, else return as-is and let SAP
		// reject loudly
		try {
			return LocalDate.parse(trimmed, DateTimeFormatter.ofPattern("yyyyMMdd")).toString();
		} catch (Exception e) {
			return trimmed;
		}
	}

	// ── Formats a doc date as dd-MM-yyyy for the Comments text (display format,
	// distinct from the yyyy-MM-dd used in the SAP DocDate field).
	private String formatDisplayDate(String rawDate) {
		if (rawDate == null || rawDate.isBlank())
			return null;
		String trimmed = rawDate.trim();
		try {
			LocalDate date;
			if (trimmed.matches("\\d{8}")) {
				date = LocalDate.parse(trimmed, DateTimeFormatter.ofPattern("yyyyMMdd"));
			} else if (trimmed.matches("\\d{4}-\\d{2}-\\d{2}")) {
				date = LocalDate.parse(trimmed);
			} else {
				return trimmed;
			}
			return date.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"));
		} catch (Exception e) {
			return trimmed;
		}
	}

	private BigDecimal parseBigDecimal(Object value) {
		if (value == null)
			return BigDecimal.ZERO;
		try {
			String str = value.toString().trim();
			return str.isEmpty() ? BigDecimal.ZERO : new BigDecimal(str);
		} catch (Exception e) {
			return BigDecimal.ZERO;
		}
	}

	public ResponseEntity<byte[]> exportData(PageRequestData p) {
		try {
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

			List<QualityCheckingResponse> page = repository.findByExportFilters(search, documentType, startDate,
					endDate);
			if (!page.isEmpty()) {
				page.stream().forEach(t -> {
					String numericPart = t.getGrNumber().replaceAll("\\D", "");

					Optional<QualityChecking> optional = inspectionRepository
							.findByDocEntry(Integer.valueOf(numericPart));
					if (optional.isPresent()) {
						t.setInventoryTrackingDetails(
								inventoryTrackingDetailRepository.findByQcId(optional.get().getId()));
						t.setCardName(optional.get().getCardName());
					}
				});
			}
			if (page == null || page.isEmpty()) {
				return ResponseEntity.noContent().build();
			}
			String searchvalue = (p.getSearch() != null && !p.getSearch().isBlank())
					? "" + p.getSearch().trim().toLowerCase() + ""
					: "";
			byte[] excelBytes = exportService.exportToExcel(page, searchvalue, documentType, startDate, endDate);

			String filename = "Quality_Checking_Report_"
					+ LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) + ".xlsx";

			HttpHeaders headers = new HttpHeaders();
			headers.setContentType(
					MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
			headers.setContentDisposition(ContentDisposition.attachment().filename(filename).build());
			headers.setContentLength(excelBytes.length);

			return new ResponseEntity<>(excelBytes, headers, HttpStatus.OK);

		} catch (Exception e) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
		}
	}

	public Result<List<StockTransferLog>> getAllStockApiLogs() {
		// TODO Auto-generated method stub
		Result<List<StockTransferLog>> result =new Result<>();
		result.setCode("0000");
		result.setData(stockTransferLogRepository.findAll());
		return result;
	}

	public Result<?> deleteUploadFile(String fileId) {
		// TODO Auto-generated method stub
	    Result<Void> result = new Result<>();

		Optional<InspectionImage> optional = inspectionImageRepository.findByFileId(fileId);
	    if (optional.isEmpty()) {
	        result.setCode("9999");
	        result.setMessage("File not found with fileId: " + fileId);
	        return result;
	    }
	    InspectionImage image = optional.get();
	    inspectionImageRepository.delete(image);
	    fileService.removeFile(fileId);
	    result.setCode("0000");
	    result.setMessage("File deleted successfully");
	    return result;
	}
}
