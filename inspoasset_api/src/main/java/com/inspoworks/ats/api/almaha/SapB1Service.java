package com.inspoworks.ats.api.almaha;

import java.math.BigDecimal;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.dto.Result;
import com.inspoworks.ats.api.quality.Customer;
import com.inspoworks.ats.api.quality.CustomerDeliveryItem;
import com.inspoworks.ats.api.quality.GrnItem;
import com.inspoworks.ats.api.quality.InventoryTrackingDetail;
import com.inspoworks.ats.api.quality.ProductMaster;
import com.inspoworks.ats.api.quality.QcSetup;
import com.inspoworks.ats.api.quality.QualityChecking;
import com.inspoworks.ats.api.quality.StockTransferLog;
import com.inspoworks.ats.api.quality.WarehouseMaster;
import com.inspoworks.ats.api.quality.repository.CustomerDeliveryItemRepository;
import com.inspoworks.ats.api.quality.repository.CustomerRepository;
import com.inspoworks.ats.api.quality.repository.GrnItemRepository;
import com.inspoworks.ats.api.quality.repository.InventoryTrackingDetailRepository;
import com.inspoworks.ats.api.quality.repository.ProductMasterRepository;
import com.inspoworks.ats.api.quality.repository.QcSetupRepository;
import com.inspoworks.ats.api.quality.repository.QualityInspectionRepository;
import com.inspoworks.ats.api.quality.repository.WarehouseMasterRepository;
import com.inspoworks.ats.api.quality.service.StockTransferLogService;
import com.inspoworks.ats.api.quantity.model.DeliveryDto;
import com.inspoworks.ats.api.quantity.model.DeliveryItemDto;
import com.inspoworks.ats.api.quantity.model.SapDeliveryItemResponse;
import com.inspoworks.ats.api.quantity.model.SapDeliveryResponse;
import com.inspoworks.ats.api.quantity.model.SapUomDto;
import com.inspoworks.ats.api.quantity.model.SpareItemResponse;
import org.springframework.transaction.annotation.Propagation;

@Service
public class SapB1Service {

	private static final Logger log = LoggerFactory.getLogger(SapB1Service.class);

	private final SapConfig config;
	private final SapB1SessionManager sessionManager;
	private final SapXsjsService sapXsjsService;
	private final CustomerRepository customerRepository;
	private final ProductMasterRepository productMasterRepository;
	private final QualityInspectionRepository qualityInspectionRepository;
	private final GrnItemRepository grnItemRepository;
	private final InventoryTrackingDetailRepository inventoryTrackingDetailRepository;
	private final WarehouseMasterRepository warehouseMasterRepository;
	private final QcSetupRepository qcSetupRepository;
	private final SapApiMasterRepository apiMasterRepository;
	private final CustomerDeliveryItemRepository customerDeliveryItemRepository;
    private final StockTransferLogService stockTransferLogService;
    private final ObjectMapper objectMapper; // Spring Boot auto-configures this bean


	public SapB1Service(SapConfig config, SapB1SessionManager sessionManager, SapXsjsService sapXsjsService,
			CustomerRepository customerRepository, ProductMasterRepository productMasterRepository,
			QualityInspectionRepository qualityInspectionRepository, GrnItemRepository grnItemRepository,
			InventoryTrackingDetailRepository inventoryTrackingDetailRepository,
			WarehouseMasterRepository warehouseMasterRepository, QcSetupRepository qcSetupRepository,
			SapApiMasterRepository apiMasterRepository, CustomerDeliveryItemRepository customerDeliveryItemRepository,
			StockTransferLogService stockTransferLogService,
			ObjectMapper objectMapper) {
		this.config = config;
		this.sessionManager = sessionManager;
		this.sapXsjsService = sapXsjsService;
		this.customerRepository = customerRepository;
		this.productMasterRepository = productMasterRepository;
		this.qualityInspectionRepository = qualityInspectionRepository;
		this.grnItemRepository = grnItemRepository;
		this.inventoryTrackingDetailRepository = inventoryTrackingDetailRepository;
		this.warehouseMasterRepository = warehouseMasterRepository;
		this.qcSetupRepository = qcSetupRepository;
		this.apiMasterRepository = apiMasterRepository;
		this.stockTransferLogService = stockTransferLogService;
		this.customerDeliveryItemRepository = customerDeliveryItemRepository;
		this.objectMapper = objectMapper;
	}

	// ─────────────────────────────────────────────────────────────
	// LOGIN (FIX: throws if config missing; no silent null return)
	// ─────────────────────────────────────────────────────────────

	private String logInApi() {
		SapApiMaster loginConfig = apiMasterRepository.findByService("LOGIN").orElseThrow(() -> new RuntimeException(
				"SAP LOGIN config not found in sapt_api_master. Please add a record with service='LOGIN'."));

		RestTemplate restTemplate = buildRestTemplate();

		Map<String, String> loginReq = new HashMap<>();
		loginReq.put("CompanyDB", loginConfig.getCompanyDb());
		loginReq.put("UserName", loginConfig.getUsername());
		loginReq.put("Password", loginConfig.getPassword());

		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);

		ResponseEntity<String> loginResponse = restTemplate.exchange(loginConfig.getApiUrl(), HttpMethod.POST,
				new HttpEntity<>(loginReq, headers), String.class);

		return loginResponse.getHeaders().get("Set-Cookie").stream().filter(c -> c.startsWith("B1SESSION")).findFirst()
				.orElseThrow(() -> new RuntimeException("B1SESSION cookie not found in SAP login response."));
	}

	// ─────────────────────────────────────────────────────────────
	// ITEMS (FIX: throws if config missing)
	// ─────────────────────────────────────────────────────────────

	public Result<List<ItemDto>> getAllItems() {
		Result<List<ItemDto>> result = new Result<>();
		try {
			String sessionCookie = logInApi();

			Optional<SapApiMaster> optionalMaster = apiMasterRepository.findByService("ITEMS");
			 if(!optionalMaster.isPresent()) {
	            	result.setCode("9999");
					result.setMessage("SAP ITEMS config not found in sapt_api_master.");
					return result;
	            }
	            SapApiMaster cfg=optionalMaster.get();
			String url = UriComponentsBuilder.fromHttpUrl(cfg.getApiUrl()).queryParam("$select", cfg.getSelectValue())
					.build(false).toUriString();

			List<ItemDto> list = fetchAllPages(url, sessionCookie,
					new ParameterizedTypeReference<ODataListResponse<ItemDto>>() {
					});

			for (ItemDto itemDto : list) {
				Optional<ProductMaster> optional = productMasterRepository.findByProductCode(itemDto.getItemCode());
				if (!optional.isPresent()) {
					ProductMaster product = new ProductMaster();
					product.setProductCode(itemDto.getItemCode());
					product.setProductName(itemDto.getItemName());
					productMasterRepository.save(product);
				}
			}

			result.setCode("0000");
			result.setMessage("Success");
		} catch (Exception e) {
			log.error("getAllItems failed", e);
			result.setCode("9999");
			result.setMessage(e.getMessage());
		}
		return result;
	}

	// ─────────────────────────────────────────────────────────────
	// BUSINESS PARTNERS (FIX: throws if config missing)
	// ─────────────────────────────────────────────────────────────

	public Result<List<BusinessPartnerDto>> getActiveCustomers() {
		Result<List<BusinessPartnerDto>> result = new Result<>();
		try {
			String sessionCookie = logInApi();

			Optional<SapApiMaster> optionalMaster = apiMasterRepository.findByService("BusinessPartners");
			 if(!optionalMaster.isPresent()) {
	            	result.setCode("9999");
					result.setMessage("SAP BusinessPartners config not found in sapt_api_master.");
					return result;
	            }
	            SapApiMaster cfg=optionalMaster.get();

			String url = UriComponentsBuilder.fromHttpUrl(cfg.getApiUrl()).queryParam("$select", cfg.getSelectValue())
					.build(false).toUriString();

			List<BusinessPartnerDto> list = fetchAllPages(url, sessionCookie,
					new ParameterizedTypeReference<ODataListResponse<BusinessPartnerDto>>() {
					});

			for (BusinessPartnerDto dto : list) {
				Optional<Customer> optional = customerRepository.findByCardCode(dto.getCardCode());
				if (!optional.isPresent()) {
					Customer customer = new Customer();
					customer.setCardCode(dto.getCardCode());
					customer.setCardName(dto.getCardName());
					customer.setCreatedOn(new Date());
					customerRepository.save(customer);
				}
			}

			result.setCode("0000");
			result.setMessage("Success");
		} catch (Exception e) {
			log.error("getActiveCustomers failed", e);
			result.setCode("9999");
			result.setMessage(e.getMessage());
		}
		return result;
	}

	// ─────────────────────────────────────────────────────────────
	// GRN DOCUMENTS (FIX: throws if config missing)
	// ─────────────────────────────────────────────────────────────

	public Result<List<GrnDocumentDto>> getGrnDocuments(String warehouseCode) {
		Result<List<GrnDocumentDto>> result = new Result<>();
		try {
			List<QcSetup> qcList = qcSetupRepository.findAll();
			if (qcList.isEmpty()) {
				result.setCode("9999");
				result.setMessage("QC Warehouse Setup is not configured. Please configure it before proceeding.");
				return result;
			}

			Optional<SapApiMaster> optionalMaster = apiMasterRepository.findByService("QC_GRN_PROC");
            if(!optionalMaster.isPresent()) {
            	result.setCode("9999");
				result.setMessage("SAP QC_GRN_PROC config not found in sapt_api_master.");
				return result;
            }
            SapApiMaster cfg=optionalMaster.get();
			String url = UriComponentsBuilder.fromHttpUrl(cfg.getApiUrl()).build(false).toUriString();

			String sessionCookie = logInApi();
			SqlQueryRequest body = new SqlQueryRequest("P_QcWH='" + qcList.get(0).getQualityWarehouse() + "'");

			List<GrnDocumentDto> list = fetchSqlQueryPages(url, sessionCookie, body,
					new ParameterizedTypeReference<ODataListResponse<GrnDocumentDto>>() {
					});

			for (GrnDocumentDto dto : list) {
				Optional<QualityChecking> optional = qualityInspectionRepository.findByDocNumAndWharehouse(dto.getDocNum(),qcList.get(0).getQualityWarehouse());
				if (!optional.isPresent()) {
					QualityChecking qc = new QualityChecking();
					qc.setCardName(dto.getCardName());
					qc.setCreatedOn(new Date());
					qc.setDocDate(dto.getDocDate());
					qc.setDocEntry(dto.getDocEntry());
					qc.setDocNum(dto.getDocNum());
					qc.setDocumentType("grn");
					qc.setWarehouseCode(qcList.get(0).getQualityWarehouse());
					qc.setVersionNo(0);
					qualityInspectionRepository.save(qc);
				}else {
					QualityChecking qc = optional.get();
					qc.setCardName(dto.getCardName());
					qc.setModifiedOn(new Date());
					qc.setDocDate(dto.getDocDate());
					qc.setDocEntry(dto.getDocEntry());
					qc.setDocNum(dto.getDocNum());
					qc.setDocumentType("grn");
					qc.setWarehouseCode(qcList.get(0).getQualityWarehouse());
					qc.setVersionNo(0);
					qualityInspectionRepository.save(qc);
				}
			}

			result.setCode("0000");
			result.setMessage("Success");
			result.setData(list);
		} catch (Exception e) {
			log.error("getGrnDocuments failed", e);
			result.setCode("9999");
			result.setMessage(e.getMessage());
		}
		return result;
	}

	// ─────────────────────────────────────────────────────────────
	// GRN ITEMS (FIX: throws if config missing)
	// ─────────────────────────────────────────────────────────────

	public Result<List<InventoryTrackingDetail>> getGrnItems(String warehouseCode, int docEntry) {
		Result<List<InventoryTrackingDetail>> result = new Result<>();
		try {
			List<QcSetup> qcList = qcSetupRepository.findAll();
			if (qcList.isEmpty()) {
				result.setCode("9999");
				result.setMessage("QC Warehouse Setup is not configured. Please configure it before proceeding.");
				return result;
			}

			Optional<SapApiMaster> optionalMaster = apiMasterRepository.findByService("QC_GRN_ITEMS");
			 if(!optionalMaster.isPresent()) {
	            	result.setCode("9999");
					result.setMessage("SAP QC_GRN_ITEMS config not found in sapt_api_master.");
					return result;
	            }
	            SapApiMaster cfg=optionalMaster.get();

			String url = UriComponentsBuilder.fromHttpUrl(cfg.getApiUrl()).build(false).toUriString();

			String sessionCookie = logInApi();
			SqlQueryRequest body = new SqlQueryRequest("P_QcWH='" + qcList.get(0).getQualityWarehouse() + "'&P_GRNEntry=" + docEntry);

			List<GrnItemDto> list = fetchSqlQueryPages(url, sessionCookie, body,
					new ParameterizedTypeReference<ODataListResponse<GrnItemDto>>() {
					});

			if (list.isEmpty()) {
				result.setCode("9999");
				result.setMessage("No items found for the given document number");
				return result;
			}

			Optional<QualityChecking> optional = qualityInspectionRepository.findByDocEntry(docEntry);
			if (optional.isPresent()) {
				List<GrnItem> grnList = convertToEntity(list, optional.get().getId());
				grnItemRepository.saveAll(grnList);

				List<GrnItemDto> batchItems = list.stream().filter(i -> "Y".equalsIgnoreCase(i.getManBtchNum()))
						.collect(Collectors.toList());
				List<GrnItemDto> serialItems = list.stream().filter(i -> "Y".equalsIgnoreCase(i.getManSerNum()))
						.collect(Collectors.toList());
				List<GrnItemDto> unitItems = list.stream()
						.filter(i -> "N".equalsIgnoreCase(i.getManBtchNum()) && "N".equalsIgnoreCase(i.getManSerNum()))
						.collect(Collectors.toList());

				List<InventoryTrackingDetail> trackingList = new ArrayList<>();

				if (!batchItems.isEmpty()) {
					List<BatchDto> batchList = sapXsjsService.getBatches(docEntry);
					if (!batchList.isEmpty())
						trackingList.addAll(convertBatchDtos(batchList, optional.get().getId()));
				}
				if (!serialItems.isEmpty()) {
					List<SerialDto> serialList = sapXsjsService.getSerials(docEntry);
					if (!serialList.isEmpty())
						trackingList.addAll(convertSerialDtos(serialList, optional.get().getId()));
				}
				if (!unitItems.isEmpty()) {
					trackingList.addAll(convertGrnItems(unitItems, optional.get().getId()));
				}
				if (!trackingList.isEmpty()) {
					List<InventoryTrackingDetail> saveData = inventoryTrackingDetailRepository.saveAll(trackingList);
					result.setData(saveData);
				}
			}

			result.setCode("0000");
			result.setMessage("Success");
		} catch (Exception e) {
			log.error("getGrnItems failed", e);
			result.setCode("9999");
			result.setMessage(e.getMessage());
		}
		return result;
	}

	// ─────────────────────────────────────────────────────────────
	// PRODUCTION DOCUMENTS (mirrors getGrnDocuments, service QC_PROD_PROC)
	// ─────────────────────────────────────────────────────────────

	public Result<List<ProductionDocumentDto>> getProductionDocuments() {
		Result<List<ProductionDocumentDto>> result = new Result<>();
		try {
			List<QcSetup> qcList = qcSetupRepository.findAll();
			if (qcList.isEmpty()) {
				result.setCode("9999");
				result.setMessage("QC Warehouse Setup is not configured. Please configure it before proceeding.");
				return result;
			}

			Optional<SapApiMaster> optionalMaster = apiMasterRepository.findByService("QC_PROD_PROC");
			if (!optionalMaster.isPresent()) {
				result.setCode("9999");
				result.setMessage("SAP QC_PROD_PROC config not found in sapt_api_master.");
				return result;
			}
			SapApiMaster cfg = optionalMaster.get();
			String url = UriComponentsBuilder.fromHttpUrl(cfg.getApiUrl()).build(false).toUriString();

			String sessionCookie = logInApi();
			SqlQueryRequest body = new SqlQueryRequest("P_QcWH='" + qcList.get(0).getQualityWarehouse() + "'");

			List<ProductionDocumentDto> list = fetchSqlQueryPages(url, sessionCookie, body,
					new ParameterizedTypeReference<ODataListResponse<ProductionDocumentDto>>() {
					});
           System.err.println("ProductionDocumentDto "+ list.size());
			for (ProductionDocumentDto dto : list) {
				Optional<QualityChecking> optional = qualityInspectionRepository.findByDocNumAndWharehouse(dto.getReceiptNo(),qcList.get(0).getQualityWarehouse());
				if (!optional.isPresent()) {
					QualityChecking qc = new QualityChecking();
					qc.setCreatedOn(new Date());
					qc.setDocDate(dto.getDocDate());
					qc.setDocEntry(dto.getReceiptEntry());
					qc.setDocNum(dto.getReceiptNo());
					qc.setProductionNo(dto.getProductionNo());
					qc.setDocumentType("production");
					qc.setVersionNo(0);
					qc.setWarehouseCode(qcList.get(0).getQualityWarehouse());
					qualityInspectionRepository.save(qc);
				}else {

					QualityChecking qc = optional.get();
					qc.setModifiedOn(new Date());
					qc.setDocDate(dto.getDocDate());
					qc.setDocEntry(dto.getReceiptEntry());
					qc.setDocNum(dto.getReceiptNo());
					qc.setProductionNo(dto.getProductionNo());
					qc.setDocumentType("production");
					qc.setVersionNo(0);
					qc.setWarehouseCode(qcList.get(0).getQualityWarehouse());
					qualityInspectionRepository.save(qc);
				
				}
			}

			result.setCode("0000");
			result.setMessage("Success");
			result.setData(list);
		} catch (Exception e) {
			log.error("getProductionDocuments failed", e);
			result.setCode("9999");
			result.setMessage(e.getMessage());
		}
		return result;
	}

	// ─────────────────────────────────────────────────────────────
	// PRODUCTION ITEMS (mirrors getGrnItems, services QC_PROD_ITEMS + QC_PROD_BATCH)
	// ─────────────────────────────────────────────────────────────

	@Transactional
	public Result<List<InventoryTrackingDetail>> getProductionItems(int docEntry) {
		Result<List<InventoryTrackingDetail>> result = new Result<>();
		try {
			List<QcSetup> qcList = qcSetupRepository.findAll();
			if (qcList.isEmpty()) {
				result.setCode("9999");
				result.setMessage("QC Warehouse Setup is not configured. Please configure it before proceeding.");
				return result;
			}

			Optional<SapApiMaster> optionalMaster = apiMasterRepository.findByService("QC_PROD_ITEMS");
			if (!optionalMaster.isPresent()) {
				result.setCode("9999");
				result.setMessage("SAP QC_PROD_ITEMS config not found in sapt_api_master.");
				return result;
			}
			SapApiMaster cfg = optionalMaster.get();
			String url = UriComponentsBuilder.fromHttpUrl(cfg.getApiUrl()).build(false).toUriString();

			String sessionCookie = logInApi();
			SqlQueryRequest body = new SqlQueryRequest("P_QcWH='" + qcList.get(0).getQualityWarehouse() + "'&P_GRNEntry=" + docEntry);

			List<GrnItemDto> list = fetchSqlQueryPages(url, sessionCookie, body,
					new ParameterizedTypeReference<ODataListResponse<GrnItemDto>>() {
					});

			if (list.isEmpty()) {
				result.setCode("9999");
				result.setMessage("No items found for the given document number");
				return result;
			}

			Optional<QualityChecking> optional = qualityInspectionRepository.findByDocEntry(docEntry);
			if (optional.isPresent()) {
				List<GrnItem> grnList = convertToEntity(list, optional.get().getId());
				grnItemRepository.saveAll(grnList);

				List<GrnItemDto> batchItems = list.stream().filter(i -> "Y".equalsIgnoreCase(i.getManBtchNum()))
						.collect(Collectors.toList());
				List<GrnItemDto> serialItems = list.stream().filter(i -> "Y".equalsIgnoreCase(i.getManSerNum()))
						.collect(Collectors.toList());
				List<GrnItemDto> unitItems = list.stream()
						.filter(i -> "N".equalsIgnoreCase(i.getManBtchNum()) && "N".equalsIgnoreCase(i.getManSerNum()))
						.collect(Collectors.toList());

				List<InventoryTrackingDetail> trackingList = new ArrayList<>();

				if (!batchItems.isEmpty()) {
					List<ProductionBatchDto> batchList = getProductionBatches(docEntry);
					if (!batchList.isEmpty())
						trackingList.addAll(convertProductionBatchDtos(batchList, optional.get().getId()));
				}
				if (!serialItems.isEmpty()) {
					List<SerialDto> serialList = sapXsjsService.getSerials(docEntry);
					if (!serialList.isEmpty())
						trackingList.addAll(convertSerialDtos(serialList, optional.get().getId()));
				}
				if (!unitItems.isEmpty()) {
					trackingList.addAll(convertGrnItems(unitItems, optional.get().getId()));
				}
				if (!trackingList.isEmpty()) {
					List<InventoryTrackingDetail> saveData = inventoryTrackingDetailRepository.saveAll(trackingList);
					result.setData(saveData);
				}
			}

			result.setCode("0000");
			result.setMessage("Success");
		} catch (Exception e) {
			log.error("getProductionItems failed", e);
			result.setCode("9999");
			result.setMessage(e.getMessage());
		}
		return result;
	}

	private List<ProductionBatchDto> getProductionBatches(int docEntry) {
		Optional<SapApiMaster> optionalMaster = apiMasterRepository.findByService("QC_PROD_BATCH");
		if (!optionalMaster.isPresent()) {
			throw new RuntimeException("SAP QC_PROD_BATCH config not found in sapt_api_master.");
		}
		SapApiMaster cfg = optionalMaster.get();
		String url = UriComponentsBuilder.fromHttpUrl(cfg.getApiUrl()).build(false).toUriString();

		String sessionCookie = logInApi();
		SqlQueryRequest body = new SqlQueryRequest("REntry=" + docEntry);

		return fetchSqlQueryPages(url, sessionCookie, body,
				new ParameterizedTypeReference<ODataListResponse<ProductionBatchDto>>() {
				});
	}

	// ─────────────────────────────────────────────────────────────
	// WAREHOUSES (FIX: now uses apiMasterRepository like all others)
	// ─────────────────────────────────────────────────────────────

	public Result<List<WarehouseDto>> fetchAllWarehousePages() {
		Result<List<WarehouseDto>> result = new Result<>();
		try {
			String sessionCookie = logInApi();

			Optional<SapApiMaster> optionalMaster = apiMasterRepository.findByService("WAREHOUSES");
			 if(!optionalMaster.isPresent()) {
	            	result.setCode("9999");
					result.setMessage("SAP WAREHOUSES config not found in sapt_api_master.");
					return result;
	            }
	            SapApiMaster cfg=optionalMaster.get();

			String url = UriComponentsBuilder.fromHttpUrl(cfg.getApiUrl()).queryParam("$select", cfg.getSelectValue())
					.build(false).toUriString();

			List<WarehouseDto> list = fetchAllPages(url, sessionCookie,
					new ParameterizedTypeReference<ODataListResponse<WarehouseDto>>() {
					});

			for (WarehouseDto dto : list) {
				Optional<WarehouseMaster> optional = warehouseMasterRepository
						.findByWarehouseCode(dto.getWarehouseCode());
				if (!optional.isPresent()) {
					WarehouseMaster wh = new WarehouseMaster();
					wh.setWarehouseCode(dto.getWarehouseCode());
					wh.setWarehouseName(dto.getWarehouseName());
					warehouseMasterRepository.save(wh);
				}
			}

			result.setCode("0000");
			result.setMessage("Success");
			result.setData(list);
		} catch (Exception e) {
			log.error("fetchAllWarehousePages failed", e);
			result.setCode("9999");
			result.setMessage(e.getMessage());
		}
		return result;
	}

	// ─────────────────────────────────────────────────────────────
	// PAGINATION (FIX: uses sessionCookie passed in; returns empty list on error)
	// ─────────────────────────────────────────────────────────────

	private <T> List<T> fetchAllPages(String startUrl, String sessionCookie,
			ParameterizedTypeReference<ODataListResponse<T>> typeRef) {
		List<T> result = new ArrayList<>();
		String url = startUrl;
		RestTemplate restTemplate = buildRestTemplate(); // SSL-safe for B1 HTTPS

		while (url != null) {
			log.debug("GET {}", url);
			// FIX: use the sessionCookie passed in, NOT
			// sessionManager.authenticatedHeaders()
			HttpEntity<Void> entity = new HttpEntity<>(authenticatedHeaders(sessionCookie));
			ResponseEntity<ODataListResponse<T>> response = restTemplate.exchange(url, HttpMethod.GET, entity, typeRef);

			ODataListResponse<T> body = requireBody(response);
			if (body.getValue() != null)
				result.addAll(body.getValue());
			url = resolveNextLink(body.getNextLink());
		}
		return result; // FIX: never null — always returns a list
	}

	private <T> List<T> fetchSqlQueryPages(String url, String sessionCookie, SqlQueryRequest requestBody,
			ParameterizedTypeReference<ODataListResponse<T>> typeRef) {
		List<T> result = new ArrayList<>();
		RestTemplate restTemplate = buildRestTemplate();

		log.debug("POST {}", url);
		HttpEntity<SqlQueryRequest> entity = new HttpEntity<>(requestBody, authenticatedHeaders(sessionCookie));
		ResponseEntity<ODataListResponse<T>> response = restTemplate.exchange(url, HttpMethod.POST, entity, typeRef);

		ODataListResponse<T> body = requireBody(response);
		if (body.getValue() != null)
			result.addAll(body.getValue());

		String nextLink = resolveNextLink(body.getNextLink());
		while (nextLink != null) {
			log.debug("GET {}", nextLink);
			HttpEntity<Void> getEntity = new HttpEntity<>(authenticatedHeaders(sessionCookie));
			ResponseEntity<ODataListResponse<T>> nextResponse = restTemplate.exchange(nextLink, HttpMethod.GET,
					getEntity, typeRef);
			ODataListResponse<T> nextBody = requireBody(nextResponse);
			if (nextBody.getValue() != null)
				result.addAll(nextBody.getValue());
			nextLink = resolveNextLink(nextBody.getNextLink());
		}
		return result;
	}

	// ─────────────────────────────────────────────────────────────
	// HELPERS
	// ─────────────────────────────────────────────────────────────

	public HttpHeaders authenticatedHeaders(String sessionCookie) {
		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);
		headers.set(HttpHeaders.COOKIE, sessionCookie);
		return headers;
	}

	// FIX: restored resolveNextLink that was missing from latest version
	private String resolveNextLink(String nextLink) {
		if (nextLink == null || nextLink.isBlank())
			return null;
		if (nextLink.startsWith("http"))
			return nextLink;
		// nextLink is relative — prepend base URL
		return config.getB1BaseUrl() + "/b1s/v1/" + nextLink;
	}

	private <T> T requireBody(ResponseEntity<T> response) {
		if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
			throw new RuntimeException("SAP B1 API error: " + response.getStatusCode());
		}
		return response.getBody();
	}

	private RestTemplate buildRestTemplate() {
		try {
			TrustManager[] trustAll = new TrustManager[] { new X509TrustManager() {
				public X509Certificate[] getAcceptedIssuers() {
					return new X509Certificate[0];
				}

				public void checkClientTrusted(X509Certificate[] c, String a) {
				}

				public void checkServerTrusted(X509Certificate[] c, String a) {
				}
			} };
			SSLContext sslContext = SSLContext.getInstance("TLS");
			sslContext.init(null, trustAll, new java.security.SecureRandom());
			HttpsURLConnection.setDefaultSSLSocketFactory(sslContext.getSocketFactory());
			HttpsURLConnection.setDefaultHostnameVerifier((hostname, session) -> true);
			return new RestTemplate();
		} catch (Exception e) {
			throw new RuntimeException("Failed to build RestTemplate", e);
		}
	}

	// ─────────────────────────────────────────────────────────────
	// CONVERTERS
	// ─────────────────────────────────────────────────────────────

	public List<GrnItem> convertToEntity(List<GrnItemDto> dtoList, Integer qcId) {
		return dtoList.stream().map(dto -> {
			GrnItem entity = new GrnItem();
			entity.setQualityCheckingId(qcId);
			entity.setItemCode(dto.getItemCode());
			entity.setDescription(dto.getDescription());
			if (dto.getQuantity() != null)
				entity.setQuantity(BigDecimal.valueOf(dto.getQuantity()));
			entity.setUom(dto.getUom());
			entity.setItemGroupCode(dto.getItemGroupCode());
			entity.setManBtchNum(dto.getManBtchNum());
			entity.setManSerNum(dto.getManSerNum());
			return entity;
		}).collect(Collectors.toList());
	}

	public List<InventoryTrackingDetail> convertGrnItems(List<GrnItemDto> grnItems, Integer qcId) {
		return grnItems.stream().map(item -> {
			InventoryTrackingDetail detail = new InventoryTrackingDetail();
			detail.setQualityCheckingId(qcId);
			detail.setItemCode(item.getItemCode());
			detail.setItemDescription(item.getDescription());
			if (item.getQuantity() != null)
				detail.setQuantity(BigDecimal.valueOf(item.getQuantity()));
			detail.setTrackingType("NONE");
			return detail;
		}).toList();
	}

	public List<InventoryTrackingDetail> convertBatchDtos(List<BatchDto> batchDtos, Integer qcId) {
		return batchDtos.stream().map(batch -> {
			InventoryTrackingDetail detail = new InventoryTrackingDetail();
			detail.setQualityCheckingId(qcId);
			detail.setItemCode(batch.getItemCode());
			detail.setItemDescription(batch.getDescription());
			detail.setTrackingNumber(batch.getBatch());
			detail.setQuantity(batch.getQty() != null ? new BigDecimal(batch.getQty()) : BigDecimal.ZERO);
			detail.setTrackingType("BATCH");
			return detail;
		}).toList();
	}

	public List<InventoryTrackingDetail> convertProductionBatchDtos(List<ProductionBatchDto> batchDtos, Integer qcId) {
		return batchDtos.stream().map(batch -> {
			InventoryTrackingDetail detail = new InventoryTrackingDetail();
			detail.setQualityCheckingId(qcId);
			detail.setItemCode(batch.getItemCode());
			detail.setItemDescription(batch.getItemName());
			detail.setTrackingNumber(batch.getBatchNum());
			detail.setQuantity(batch.getQuantity() != null ? BigDecimal.valueOf(batch.getQuantity()) : BigDecimal.ZERO);
			detail.setTrackingType("BATCH");
			return detail;
		}).toList();
	}

	public List<InventoryTrackingDetail> convertSerialDtos(List<SerialDto> serialDtos, Integer qcId) {
		return serialDtos.stream().map(serial -> {
			InventoryTrackingDetail detail = new InventoryTrackingDetail();
			detail.setQualityCheckingId(qcId);
			detail.setItemCode(serial.getItemCode());
			detail.setItemDescription(serial.getItemName());
			detail.setTrackingNumber(serial.getIntrSerial());
			if (serial.getQuantity() != null && !serial.getQuantity().isBlank())
				detail.setQuantity(new BigDecimal(serial.getQuantity()));
			detail.setTrackingType("SERIAL");
			detail.setBaseType(serial.getBaseType());
			detail.setBaseEntry(serial.getBaseEntry());
			return detail;
		}).toList();
	}

//	public String createStockTransfer(Map<String, Object> payload) {
//		String sessionCookie = logInApi();
//
//		SapApiMaster cfg = apiMasterRepository.findByService("StockTransfers")
//				.orElseThrow(() -> new RuntimeException("SAP StockTransfers config not found in sapt_api_master."));
////		 if(!optionalMaster.isPresent()) {
////         	result.setCode("9999");
////				result.setMessage("SAP StockTransfers config not found in sapt_api_master.");
////				return result;
////         }
////         SapApiMaster cfg=optionalMaster.get();
//
//		String url = "https://192.168.1.116:50000/b1s/v1/StockTransfers";
//
//		HttpHeaders headers = new HttpHeaders();
//		headers.setContentType(MediaType.APPLICATION_JSON);
//		headers.add("Cookie", sessionCookie);
//
//		HttpEntity<Map<String, Object>> entity = new HttpEntity<>(payload, headers);
//		RestTemplate restTemplate = new RestTemplate();
//		ResponseEntity<String> response = restTemplate.exchange(cfg.getApiUrl(), HttpMethod.POST, entity, String.class);
//
//		return response.getBody();
//	}

	/**
	 * @param docEntry         optional traceability id (e.g. the QC docEntry this transfer relates to)
	 * @param transferContext  optional label (e.g. "BATCH/Accepted") describing which leg of qcTransfer this is
	 */
	public String createStockTransfer(Map<String, Object> payload, Integer docEntry, String transferContext) {

	    // Built up-front, before anything that can fail (login, config lookup),
	    // so a log row always exists for this attempt — not just for failures
	    // that happen to occur after the HTTP call is sent.
	    StockTransferLog log = new StockTransferLog();
	    log.setDocEntry(docEntry);
	    log.setTransferContext(transferContext);
	    log.setRequestPayload(safeToJson(payload));
	    CommonUtil.setCreatedOn(log);

	    try {
	        String sessionCookie = logInApi();
	        SapApiMaster cfg = apiMasterRepository.findByService("StockTransfers")
	                .orElseThrow(() -> new RuntimeException("SAP StockTransfers config not found in sapt_api_master."));

	        String url = cfg.getApiUrl();
	        log.setApiUrl(url);

	        HttpHeaders headers = new HttpHeaders();
	        headers.setContentType(MediaType.APPLICATION_JSON);
	        headers.add("Cookie", sessionCookie);
	        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(payload, headers);

	        RestTemplate restTemplate = new RestTemplate();
	        ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.POST, entity, String.class);

	        log.setHttpStatusCode(response.getStatusCode().value());
	        log.setResponsePayload(response.getBody());
	        log.setStatus(response.getStatusCode().is2xxSuccessful() ? "SUCCESS" : "FAILED");
	        stockTransferLogService.save(log);

	        return response.getBody();

	    } catch (HttpStatusCodeException ex) {
	        // SAP returned a non-2xx response body — capture it, don't swallow it
	        log.setHttpStatusCode(ex.getStatusCode().value());
	        log.setResponsePayload(ex.getResponseBodyAsString());
	        log.setStatus("FAILED");
	        log.setErrorMessage(ex.getMessage());
	        stockTransferLogService.save(log);
	        throw ex;

	    } catch (Exception ex) {
	        // Login failure, missing SAP config, network failure, timeout, etc. —
	        // no HTTP response (and possibly no apiUrl) at all, but still logged.
	        log.setStatus("FAILED");
	        log.setErrorMessage(ex.getMessage());
	        stockTransferLogService.save(log);
	        throw ex;
	    }
	}

	private String safeToJson(Object obj) {
	    try {
	        return objectMapper.writeValueAsString(obj);
	    } catch (Exception e) {
	        return String.valueOf(obj);
	    }
	}
	public SapUomDto callUOMSapApi() {
		String sessionCookie = logInApi();
		SapApiMaster cfg = apiMasterRepository.findByService("UOMS")
				.orElseThrow(() -> new RuntimeException("SAP UOMS config not found in sapt_api_master."));
//		 if(!optionalMaster.isPresent()) {
//     	result.setCode("9999");
//			result.setMessage("SAP UOMS config not found in sapt_api_master.");
//			return result;
//     }
//     SapApiMaster cfg=optionalMaster.get();
		String url = "https://192.168.1.116:50000/b1s/v1/UnitOfMeasurementsService_GetList";

		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);
		headers.set(HttpHeaders.COOKIE, sessionCookie);

		// SAP expects POST with { "ParamList": "" }
		Map<String, String> body = Map.of("ParamList", "");
		RestTemplate restTemplate = new RestTemplate();
		ResponseEntity<SapUomDto> response = restTemplate.exchange(cfg.getApiUrl(), HttpMethod.POST,
				new HttpEntity<>(body, headers), SapUomDto.class);

		return response.getBody();
	}

	public Result<SpareItemResponse> getSpareItems(Integer groupCode) {
		Result<SpareItemResponse> result = new Result<SpareItemResponse>();
		try {

			String sessionCookie = logInApi();

			Optional<SapApiMaster> optional = apiMasterRepository.findByService("GET_SPARE_ITEMS");

//            String url = serviceUrl +
//                    "/SQLQueries('GET_SPARE_ITEMS')/List";
			if (optional.isPresent()) {
				SapApiMaster cfg = optional.get();
				SqlQueryRequest request = new SqlQueryRequest("P_ItmsGrpCod=" + groupCode);

				HttpHeaders headers = new HttpHeaders();
				headers.setContentType(MediaType.APPLICATION_JSON);

				headers.add(HttpHeaders.COOKIE, "B1SESSION=" + sessionCookie);

				HttpEntity<SqlQueryRequest> entity = new HttpEntity<>(request, headers);
				RestTemplate restTemplate = new RestTemplate();
				ResponseEntity<SpareItemResponse> response = restTemplate.exchange(cfg.getApiUrl(), HttpMethod.POST,
						entity, SpareItemResponse.class);
				result.setCode(sessionCookie);
				result.setMessage(sessionCookie);
				result.setData(response.getBody());
				return result;
			} else {
				result.setCode("9999");
				result.setMessage("SAP GET_SPARE_ITEMS config not found in sapt_api_master.");
				return result;
			}

		} catch (Exception e) {
			// TODO: handle exception
			result.setCode("9999");
			result.setMessage(
					"SAP LOGIN config not found in sapt_api_master. Please add a record with service='LOGIN'.");
			return result;
		}
	}

//    public Result<List<DeliveryDto>> getDeliveryList(String cardCode) {
//    	Result<List<DeliveryDto>> result = new Result<List<DeliveryDto>>();
//    	String sessionCookie = logInApi();
//    	 Optional<SapApiMaster> optional = apiMasterRepository.findByService("QC_DLN_PROC");
//
////        String url =
////                "https://192.168.1.116:50000/b1s/v1/SQLQueries('QC_DLN_PROC')/List";
//       if(optional.isPresent()) {
//        SqlQueryRequest request =
//                new SqlQueryRequest();
//
//        request.setParamList(
//                "P_CardCode='" + cardCode + "'");
//
//        HttpHeaders headers =
//                new HttpHeaders();
//
//        headers.setContentType(MediaType.APPLICATION_JSON);
//
//        headers.add(HttpHeaders.COOKIE, sessionCookie);
//
//        HttpEntity<SqlQueryRequest> entity =
//                new HttpEntity<>(request, headers);
//        RestTemplate restTemplate=new RestTemplate();
//
//        ResponseEntity<SapDeliveryResponse> response =
//                restTemplate.exchange(
//                		optional.get().getApiUrl(),
//                        HttpMethod.POST,
//                        entity,
//                        SapDeliveryResponse.class);
//
//         result.setCode(String.valueOf(response.getStatusCode().value()));
//         result.setMessage(sessionCookie);
//         result.setData(response.getBody().getValue());
//      return  result;
//       }else {
//    	   result.setCode("9999");
//        	result.setMessage("SAP QC_DLN_PROC config not found in sapt_api_master. Please add a record with service='QC_DLN_PROC'.");
//        	return result;
//       }
//    }
	public Result<List<DeliveryDto>> getDeliveryList(String cardCode) {

		Result<SapDeliveryResponse> response = executeSqlQuery("QC_DLN_PROC", "P_CardCode='" + cardCode + "'",
				SapDeliveryResponse.class);

		Result<List<DeliveryDto>> result = new Result<>();
		result.setCode(response.getCode());
		result.setMessage(response.getMessage());
		result.setData(response.getData() != null
		            ? response.getData().getValue()
		            : Collections.emptyList());

		return result;
	}

//    public Result<List<DeliveryItemDto>> getDeliveryItems(Integer dlnEntry) {
//
//    	Result<List<DeliveryItemDto>> result=new Result<List<DeliveryItemDto>>();
//    	String sessionCookie = logInApi();
//   	 Optional<SapApiMaster> optional = apiMasterRepository.findByService("QC_DLN_ITEMS");
//
//      //  String url = "https://192.168.1.116:50000/b1s/v1/SQLQueries('QC_DLN_ITEMS')/List";
//     if(optional.isPresent()) {
//   	SqlQueryRequest request = new SqlQueryRequest();
//        request.setParamList("P_DLNEntry=" + dlnEntry);
//
//        HttpHeaders headers = new HttpHeaders();
//        headers.setContentType(MediaType.APPLICATION_JSON);
//        headers.add(HttpHeaders.COOKIE, sessionCookie);
//
//        HttpEntity<SqlQueryRequest> entity =
//                new HttpEntity<>(request, headers);
//
//        RestTemplate restTemplate=new RestTemplate();
//        ResponseEntity<SapDeliveryItemResponse> response =
//                restTemplate.exchange(
//                		optional.get().getApiUrl(),
//                        HttpMethod.POST,
//                        entity,
//                        SapDeliveryItemResponse.class);
//
//         result.setCode(String.valueOf(response.getStatusCode().value()));
//         result.setMessage(sessionCookie);
//         result.setData(response.getBody().getValue());
//        return result;
//     }else {
//    	 result.setCode("9999");
//     	result.setMessage("SAP QC_DLN_ITEMS config not found in sapt_api_master. Please add a record with service='QC_DLN_ITEMS'.");
//     	return result;
//     }
//    }
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public Result<List<CustomerDeliveryItem>> getDeliveryItems(Integer dlnEntry) {
	    Result<SapDeliveryItemResponse> response = executeSqlQuery("QC_DLN_ITEMS", "P_DLNEntry=" + dlnEntry,
	            SapDeliveryItemResponse.class);

	    Result<List<CustomerDeliveryItem>> result = new Result<>();
	    result.setCode(response.getCode());
	    result.setMessage(response.getMessage());

	    if (response.getData() != null) {
	        List<DeliveryItemDto> allItems = response.getData().getValue();

	        List<DeliveryItemDto> batchItems = allItems.stream()
	                .filter(i -> "Y".equalsIgnoreCase(i.getManBtchNum())).collect(Collectors.toList());
	        List<DeliveryItemDto> serialItems = allItems.stream()
	                .filter(i -> "Y".equalsIgnoreCase(i.getManSerNum())).collect(Collectors.toList());
	        List<DeliveryItemDto> unitItems = allItems.stream()
	                .filter(i -> "N".equalsIgnoreCase(i.getManBtchNum()) && "N".equalsIgnoreCase(i.getManSerNum()))
	                .collect(Collectors.toList());

	        List<CustomerDeliveryItem> customerDeliveryItemList = new ArrayList<>();

	        if (!batchItems.isEmpty()) {
	            Set<String> batchItemCodes = batchItems.stream()
	                    .map(DeliveryItemDto::getItemCode).collect(Collectors.toSet());
	            List<BatchDto> batchList = sapXsjsService.getBatches(dlnEntry);
	            if (!batchList.isEmpty()) {
	                List<BatchDto> filtered = batchList.stream()
	                        .filter(b -> batchItemCodes.contains(b.getItemCode()))
	                        .collect(Collectors.toList());
	                customerDeliveryItemList.addAll(convertDeliveryBatchDtos(filtered, dlnEntry));
	            }
	        }

	        if (!serialItems.isEmpty()) {
	            Set<String> serialItemCodes = serialItems.stream()
	                    .map(DeliveryItemDto::getItemCode).collect(Collectors.toSet());
	            List<SerialDto> serialList = sapXsjsService.getSerials(dlnEntry);
	            if (!serialList.isEmpty()) {
	                List<SerialDto> filtered = serialList.stream()
	                        .filter(s -> serialItemCodes.contains(s.getItemCode()))
	                        .collect(Collectors.toList());
	                customerDeliveryItemList.addAll(convertDeliverySerialDtos(filtered, dlnEntry));
	            }
	        }

	        if (!unitItems.isEmpty()) {
	            customerDeliveryItemList.addAll(convertDeliveryItems(unitItems, dlnEntry));
	        }

	        if (!customerDeliveryItemList.isEmpty()) {
	            List<CustomerDeliveryItem> existing = customerDeliveryItemRepository.findByEntry(dlnEntry);
	            if (!existing.isEmpty()) {
	                customerDeliveryItemRepository.deleteAll(existing);
	            }
	            List<CustomerDeliveryItem> saved = customerDeliveryItemRepository.saveAll(customerDeliveryItemList);
	            result.setData(saved);
	        } else {
	        	List<CustomerDeliveryItem> existing = customerDeliveryItemRepository.findByEntry(dlnEntry);
	            if (!existing.isEmpty()) {
	                customerDeliveryItemRepository.deleteAll(existing);
	            }
	            List<CustomerDeliveryItem> converted = convertDeliveryItemDtos(allItems, dlnEntry);
	            List<CustomerDeliveryItem> saved = customerDeliveryItemRepository.saveAll(converted);
                
	            result.setData(saved);
	        }
	    } else {
	        result.setData(Collections.emptyList());
	    }

	    return result;
	}
    
    private List<CustomerDeliveryItem> convertDeliveryItemDtos(List<DeliveryItemDto> dtos, Integer deliveryId) {
        List<CustomerDeliveryItem> list = new ArrayList<>();
        for (DeliveryItemDto dto : dtos) {
            CustomerDeliveryItem entity = new CustomerDeliveryItem();
            entity.setItemCode(dto.getItemCode());
            entity.setDescription(dto.getDescription());
            entity.setItemGroupCode(dto.getItemGroupCode());
            entity.setManBtchNum(dto.getManBtchNum());
            entity.setManSerNum(dto.getManSerNum());
            entity.setQuantity(dto.getQuantity());
            entity.setUom(dto.getUom());
            entity.setDocEntry(deliveryId);
            list.add(entity);
        }
        return list;
    }

	private List<CustomerDeliveryItem> convertDeliverySerialDtos(List<SerialDto> serialDtos, Integer deliveryId) {

		List<CustomerDeliveryItem> list = new ArrayList<>();

		for (SerialDto dto : serialDtos) {

			CustomerDeliveryItem entity = new CustomerDeliveryItem();

			entity.setItemCode(dto.getItemCode());
			entity.setDescription(dto.getItemName());
			entity.setManSerNum("Y");

			if (dto.getQuantity() != null && !dto.getQuantity().isBlank()) {
				entity.setQuantity(Double.parseDouble(dto.getQuantity()));
			}

			// Optional
			 entity.setBtchOrSerialNumber(dto.getIntrSerial());

			 entity.setDocEntry(deliveryId);
			 entity.setCreatedOn(new Date());
			 entity.setVersionNo(0);
			list.add(entity);
		}

		return list;
	}

	private List<CustomerDeliveryItem> convertDeliveryBatchDtos(List<BatchDto> batchDtos, Integer deliveryId) {
		List<CustomerDeliveryItem> list = new ArrayList<>();

		for (BatchDto dto : batchDtos) {

			CustomerDeliveryItem entity = new CustomerDeliveryItem();

			entity.setItemCode(dto.getItemCode());
			entity.setDescription(dto.getDescription());
			entity.setManBtchNum("Y");
			entity.setCreatedOn(new Date());
			entity.setVersionNo(0);
			if (dto.getQty() != null && !dto.getQty().isBlank()) {
				entity.setQuantity(Double.parseDouble(dto.getQty()));
			}

			// Optional
			 entity.setBtchOrSerialNumber(dto.getBatch());

			 entity.setDocEntry(deliveryId);

			list.add(entity);
		}

		return list;

	}
	private List<CustomerDeliveryItem> convertDeliveryItems(List<DeliveryItemDto> items, Integer deliveryId) {

	    List<CustomerDeliveryItem> list = new ArrayList<>();

	    for (DeliveryItemDto dto : items) {
            System.err.println("dto ------->"+ dto.getItemCode());
            System.err.println("dto ------->"+ dto.getQuantity());
	        CustomerDeliveryItem entity = new CustomerDeliveryItem();

	        entity.setDescription(dto.getDescription());
	        entity.setItemCode(dto.getItemCode());
	        entity.setItemGroupCode(dto.getItemGroupCode());
	        entity.setManBtchNum(dto.getManBtchNum());
	        entity.setManSerNum(dto.getManSerNum());
	        entity.setQuantity(dto.getQuantity());
	        entity.setUom(dto.getUom());
	        entity.setCreatedOn(new Date());
			entity.setVersionNo(0);
	        entity.setDocEntry(deliveryId);

	        list.add(entity);
	    }

	    return list;
	}

	private <T> Result<T> executeSqlQuery(String service, String paramList, Class<T> responseClass) {

		Result<T> result = new Result<>();

		try {

			String sessionCookie = logInApi();
            System.err.println(service);
			Optional<SapApiMaster> optional = apiMasterRepository.findByService(service);

			if (optional.isEmpty()) {
				result.setCode("9999");
				result.setMessage("SAP " + service + " config not found in sap_api_master.");
				return result;
			}

			SqlQueryRequest request = new SqlQueryRequest();
			request.setParamList(paramList);

			HttpHeaders headers = new HttpHeaders();
			headers.setContentType(MediaType.APPLICATION_JSON);
			headers.add(HttpHeaders.COOKIE, sessionCookie);

			HttpEntity<SqlQueryRequest> entity = new HttpEntity<>(request, headers);

			RestTemplate restTemplate = new RestTemplate();

			ResponseEntity<T> response = restTemplate.exchange(optional.get().getApiUrl(), HttpMethod.POST, entity,
					responseClass);

			result.setCode(String.valueOf(response.getStatusCode().value()));
			result.setMessage("Success");
			result.setData(response.getBody());

		} catch (Exception ex) {

			result.setCode("500");
			result.setMessage(ex.getMessage());
		}

		return result;
	}
}