package com.inspoworks.ats.api.quality.service;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.Year;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.inspoworks.ats.api.almaha.SapB1Service;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.dto.Result;
import com.inspoworks.ats.api.masters.dto.ComplaintCountDto;
import com.inspoworks.ats.api.masters.model.ComplaintAttachment;
import com.inspoworks.ats.api.masters.model.ComplaintFollowup;
import com.inspoworks.ats.api.quality.ComplaintDetails;
import com.inspoworks.ats.api.quality.ComplaintImage;
import com.inspoworks.ats.api.quality.ComplaintProduct;
import com.inspoworks.ats.api.quality.Customer;
import com.inspoworks.ats.api.quality.CustomerDelivery;
import com.inspoworks.ats.api.quality.CustomerDeliveryItem;
import com.inspoworks.ats.api.quality.InventoryTrackingDetail;
import com.inspoworks.ats.api.quality.ProductMaster;
import com.inspoworks.ats.api.quality.ProductRules;
import com.inspoworks.ats.api.quality.QcGatePassReading;
import com.inspoworks.ats.api.quality.QualityChecking;
import com.inspoworks.ats.api.quality.QualityCheckingResponse;
import com.inspoworks.ats.api.quality.repository.ComplaintAttachmentRepository;
import com.inspoworks.ats.api.quality.repository.ComplaintDetailsRepository;
import com.inspoworks.ats.api.quality.repository.CustomerDeliveryRepository;
import com.inspoworks.ats.api.quality.repository.CustomerRepository;
import com.inspoworks.ats.api.quality.repository.InventoryTrackingDetailRepository;
import com.inspoworks.ats.api.quality.repository.ProductRulesRepository;
import com.inspoworks.ats.api.quality.repository.QualityCheckingResponseRepository;
import com.inspoworks.ats.api.quality.repository.QualityInspectionRepository;
import com.inspoworks.ats.api.quantity.model.DeliveryDto;
import com.inspoworks.ats.api.quantity.model.DeliveryItemDto;
import com.inspoworks.ats.api.service.FileStorageService;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@Transactional(readOnly = true)
public class ComplaintDetailsService {

	@Autowired
	private ComplaintDetailsRepository complaintRepo;
	@Autowired
	private ComplaintAttachmentRepository attachmentRepo;
	@Autowired
	private FileStorageService fileStorage; // provided by your project
	@Autowired
	private QualityInspectionRepository qualityInspectionRepository;
	@Autowired
	private InventoryTrackingDetailRepository inventoryTrackingDetailRepository;
	@Autowired
	private SapB1Service sapB1Service;
	@Autowired
	private CustomerDeliveryRepository customerDeliveryRepository;

	@Autowired
	private CustomerRepository customerRepository;

	@Autowired
	private QualityCheckingResponseRepository qualityCheckingResponseRepository;

	@Autowired
	private QualityCheckingResponseService qualityCheckingResponseService;

	@Autowired
	private ProductRulesRepository productRulesRepository;

	// ── CREATE ────────────────────────────────────────────────────────────

	@Transactional
	public ComplaintDetails create(ComplaintDetails req) {
		// Uniqueness check
		if (complaintRepo.existsByCode(req.getCode())) {
			throw new IllegalArgumentException("Complaint code '" + req.getCode() + "' already exists.");
		}
		req.setComplaintNo(req.getCode());
		if (req.getFollowups() != null) {
			for (ComplaintFollowup followup : req.getFollowups()) {
				followup.setComplaint(req);
			}
		}

		if (req.getAttachments() != null) {
			for (ComplaintAttachment attachment : req.getAttachments()) {
				attachment.setComplaint(req);
			}
		}

		if (req.getImages() != null) {
			for (ComplaintImage image : req.getImages()) {
				image.setComplaint(req);
			}
		}
		if (req.getProductList() != null) {
			for (ComplaintProduct product : req.getProductList()) {
				product.setComplaint(req);
			}
		}
		req = complaintRepo.save(req);

		return req;
	}

	// ── CREATE
	// ────────────────────────────────────────────────────────────────────

	@Transactional // ← FIX 1: was @Transactional(readOnly = true)
	public ComplaintDetails createComplaint(ComplaintDetails req) {

		// Uniqueness check
		if (complaintRepo.existsByCode(req.getCode())) {
			throw new IllegalArgumentException("Complaint code '" + req.getCode() + "' already exists.");
		}

		req.setComplaintNo(req.getCode());

		// FIX 2: wire all child entities BEFORE the first save so cascade works
		// correctly
		if (req.getFollowups() != null) {
			for (ComplaintFollowup followup : req.getFollowups()) {
				followup.setComplaint(req);
			}
		}
		if (req.getAttachments() != null) {
			for (ComplaintAttachment attachment : req.getAttachments()) {
				attachment.setComplaint(req);
			}
		}
		if (req.getProductList() != null) {
			for (ComplaintProduct product : req.getProductList()) {
				product.setComplaint(req);
			}
		}

		return complaintRepo.save(req);
	}

	// ── UPDATE
	// ────────────────────────────────────────────────────────────────────

	@Transactional
	public ComplaintDetails update(Long id, ComplaintDetails req) {
		ComplaintDetails complaint = findById(id);

		if (complaintRepo.existsByCodeAndIdNot(req.getCode(), id)) {
			throw new IllegalArgumentException("Complaint code '" + req.getCode() + "' is already used.");
		}

		complaint.setComplaintNo(req.getComplaintNo() != null ? req.getComplaintNo() : req.getCode());
		complaint.setCode(req.getCode());
		complaint.setCustomerId(req.getCustomerId());
		complaint.setCustomerName(req.getCustomerName());
		complaint.setCustomerAddress(req.getCustomerAddress());
//	    complaint.setServiceEngineerId(req.getServiceEngineerId());
//	    complaint.setServiceEngineerName(req.getServiceEngineerName());
		complaint.setComplaintType(req.getComplaintType());
		complaint.setComplaintMode(req.getComplaintMode());
		complaint.setComplaintStatus(req.getComplaintStatus());
		complaint.setPriority(req.getPriority());
		complaint.setComplaintDate(req.getComplaintDate());
		complaint.setRootCause(req.getRootCause());
		complaint.setSolutionProvided(req.getSolutionProvided());
		complaint.setComplaintDetails(req.getComplaintDetails());
		complaint.setClosedRemark(req.getClosedRemark());
		complaint.setGrNumber(req.getGrNumber());
		complaint.setCorrectiveAction(req.getCorrectiveAction());
		complaint.setPreventiveAction(req.getPreventiveAction());

		// FIX 4: sync followups — replace list in-place to respect orphanRemoval
		complaint.getFollowups().clear();
		if (req.getFollowups() != null) {
			for (ComplaintFollowup followup : req.getFollowups()) {
				followup.setComplaint(complaint);
				complaint.getFollowups().add(followup);
			}
		}

		// FIX 5: sync attachments — replace list in-place to respect orphanRemoval
		complaint.getAttachments().clear();
		if (req.getAttachments() != null) {
			for (ComplaintAttachment attachment : req.getAttachments()) {
				attachment.setComplaint(complaint);
				complaint.getAttachments().add(attachment);
			}
		}

		// FIX 6: sync products — replace list in-place to respect orphanRemoval
		complaint.getProductList().clear();
		if (req.getProductList() != null) {
			for (ComplaintProduct product : req.getProductList()) {
				product.setComplaint(complaint);
				complaint.getProductList().add(product);
			}
		}
		complaint.setDocumentName(req.getDocumentName());
		complaint.setDocumentNumber(req.getDocumentNumber());
		return complaintRepo.save(complaint);
	}

// @Transactional
// public void delete(Long id) {
//     ComplaintDetails complaint = findById(id);
//     complaint.setComplaintStatus(ComplaintDetails.ComplaintStatus.INACTIVE);
//     complaintRepo.save(complaint);

// }

	@Transactional
	public void delete(Long id) {
		ComplaintDetails complaint = findById(id);
		complaintRepo.delete(complaint);
	}

	public Page<ComplaintDetails> getPage(PageRequestData req) {
		Pageable pageable = PageRequest.of(Math.max(req.getPage(), 0), Math.min(Math.max(req.getSize(), 1), 100));

		String search = (req.getSearch() != null && !req.getSearch().isBlank()) ? req.getSearch() : null;
		String startDate = (req.getStartDate() != null && !req.getStartDate().isBlank()) ? req.getStartDate() : null;
		String endDate = (req.getEndDate() != null && !req.getEndDate().isBlank()) ? req.getEndDate() : null;
		String status = (req.getStatus() != null && !req.getStatus().isBlank()) ? req.getStatus() : null;
		String customerId = (req.getCustomerId() != null && !req.getCustomerId().isBlank()) ? req.getCustomerId() : null;

		return complaintRepo.findFiltered(search, startDate, endDate, status,customerId, pageable);
	}
	// ── COUNT (KPI) ───────────────────────────────────────────────────────

	public ComplaintCountDto getCount() {
		ComplaintCountDto dto = new ComplaintCountDto();
		dto.setTotalCount(complaintRepo.count());
		dto.setOpenCount(complaintRepo.countByComplaintStatus(ComplaintDetails.ComplaintStatus.OPEN));
		dto.setInProgressCount(complaintRepo.countByComplaintStatus(ComplaintDetails.ComplaintStatus.IN_PROGRESS));
		dto.setResolvedCount(complaintRepo.countByComplaintStatus(ComplaintDetails.ComplaintStatus.RESOLVED));
		dto.setClosedCount(complaintRepo.countByComplaintStatus(ComplaintDetails.ComplaintStatus.CLOSED));
		dto.setRejectedCount(complaintRepo.countByComplaintStatus(ComplaintDetails.ComplaintStatus.REJECTED));
		dto.setCustomerCount(complaintRepo.countByComplaintCustomers());
		return dto;
	}

	// ── ATTACHMENT ────────────────────────────────────────────────────────

	@Transactional
	public ComplaintDetails uploadAttachment(Long complaintId, MultipartFile file) {
		ComplaintDetails complaint = findById(complaintId);
		String url = fileStorage.storeFile(file, "complaint-attachments/" + complaintId);
		ComplaintAttachment att = new ComplaintAttachment();
		att.setFileName(file.getOriginalFilename());
		att.setFileUrl(url);
		att.setFileType(file.getContentType());
		att.setFileSize(file.getSize());
		complaint.addAttachment(att);
		complaintRepo.save(complaint);
		return complaint;
	}

	@Transactional
	public void deleteAttachment(Long attachmentId) {
		ComplaintAttachment att = attachmentRepo.findById(attachmentId)
				.orElseThrow(() -> new NoSuchElementException("Attachment not found: " + attachmentId));
		attachmentRepo.delete(att);
	}

	public List<ComplaintAttachment> getAttachments(Long complaintId) {
		return attachmentRepo.findByComplaintId(complaintId);
	}

	// ── PRIVATE ───────────────────────────────────────────────────────────

	public ComplaintDetails findById(Long id) {
		return complaintRepo.findById(id).orElseThrow(() -> new NoSuchElementException("Complaint not found: " + id));
	}

	private LocalDate parseDate(String s) {
		try {
			return s != null && !s.isBlank() ? LocalDate.parse(s) : null;
		} catch (Exception e) {
			return null;
		}
	}

	public String getComplaintNumber() {
		int currentYear = Year.now().getValue();
		ComplaintDetails last = complaintRepo.findTopByOrderByIdDesc();

		if (last == null || last.getCode() == null) {
			return String.format("CMP-%d-001", currentYear);
		}
		try {
			String[] parts = last.getCode().split("-");
			int lastYear = Integer.parseInt(parts[1]);
			int number = (lastYear != currentYear) ? 1 : Integer.parseInt(parts[2]) + 1;
			return String.format("CMP-%d-%03d", currentYear, number);
		} catch (Exception e) {
			return String.format("CMP-%d-001", currentYear);
		}
	}

	public List<ProductMaster> getDocNumProducts(Integer docNum) {
		// TODO Auto-generated method stub
		Optional<QualityChecking> optional = qualityInspectionRepository.findByDocEntry(docNum);
		if (optional.isPresent()) {
			return inventoryTrackingDetailRepository.findByProducts(optional.get().getId());
		}
		return null;
	}

	// ── CREATE
	// ────────────────────────────────────────────────────────────────────

//	@Transactional          // ← FIX 1: was @Transactional(readOnly = true)
//	public ComplaintDetails create(ComplaintDetails req, List<MultipartFile> files) {
//
//	    // Uniqueness check
//	    if (complaintRepo.existsByCode(req.getCode())) {
//	        throw new IllegalArgumentException(
//	            "Complaint code '" + req.getCode() + "' already exists.");
//	    }
//
//	    req.setComplaintNo(req.getCode());
//
//	    // FIX 2: wire all child entities BEFORE the first save so cascade works correctly
//	    if (req.getFollowups() != null) {
//	        for (ComplaintFollowup followup : req.getFollowups()) {
//	            followup.setComplaint(req);
//	        }
//	    }
//	    if (req.getAttachments() != null) {
//	        for (ComplaintAttachment attachment : req.getAttachments()) {
//	            attachment.setComplaint(req);
//	        }
//	    }
//	    if (req.getProductList() != null) {
//	        for (ComplaintProduct product : req.getProductList()) {
//	            product.setComplaint(req);
//	        }
//	    }
//
//	    // FIX 3: only ONE save needed before images (duplicate save removed)
//	    req = complaintRepo.save(req);
//
//	    // Upload and attach images
//	    if (files != null) {
//	        for (MultipartFile file : files) {
//	            if (file == null || file.isEmpty()) continue;
//	            String url = fileStorage.storeImage(file, "complaints/" + req.getId());
//	            ComplaintImage img = new ComplaintImage();
//	            img.setUrl(url);
//	            img.setName(file.getOriginalFilename());
//	            img.setFileType(file.getContentType());
//	            img.setFileSize(file.getSize());
//	            req.addImage(img);
//	        }
//	    }
//
//	    return complaintRepo.save(req);
//	}

	// ── UPDATE
	// ────────────────────────────────────────────────────────────────────

//	@Transactional
//	public ComplaintDetails update(Long id, ComplaintDetails req, List<MultipartFile> files) {
//	    ComplaintDetails complaint = findById(id);
//
//	    if (complaintRepo.existsByCodeAndIdNot(req.getCode(), id)) {
//	        throw new IllegalArgumentException(
//	            "Complaint code '" + req.getCode() + "' is already used.");
//	    }
//
//	    complaint.setComplaintNo(req.getComplaintNo() != null ? req.getComplaintNo() : req.getCode());
//	    complaint.setCode(req.getCode());
//	    complaint.setCustomerId(req.getCustomerId());
//	    complaint.setCustomerName(req.getCustomerName());
//	    complaint.setCustomerAddress(req.getCustomerAddress());
//	    complaint.setServiceEngineerId(req.getServiceEngineerId());
//	    complaint.setServiceEngineerName(req.getServiceEngineerName());
//	    complaint.setComplaintType(req.getComplaintType());
//	    complaint.setComplaintMode(req.getComplaintMode());
//	    complaint.setComplaintStatus(req.getComplaintStatus());
//	    complaint.setPriority(req.getPriority());
//	    complaint.setComplaintDate(req.getComplaintDate());
//	    complaint.setRootCause(req.getRootCause());
//	    complaint.setSolutionProvided(req.getSolutionProvided());
//	    complaint.setComplaintDetails(req.getComplaintDetails());
//	    complaint.setClosedRemark(req.getClosedRemark());
//	    complaint.setGrNumber(req.getGrNumber());
//
//	    // FIX 4: sync followups — replace list in-place to respect orphanRemoval
//	    complaint.getFollowups().clear();
//	    if (req.getFollowups() != null) {
//	        for (ComplaintFollowup followup : req.getFollowups()) {
//	            followup.setComplaint(complaint);
//	            complaint.getFollowups().add(followup);
//	        }
//	    }
//
//	    // FIX 5: sync attachments — replace list in-place to respect orphanRemoval
//	    complaint.getAttachments().clear();
//	    if (req.getAttachments() != null) {
//	        for (ComplaintAttachment attachment : req.getAttachments()) {
//	            attachment.setComplaint(complaint);
//	            complaint.getAttachments().add(attachment);
//	        }
//	    }
//
//	    // FIX 6: sync products — replace list in-place to respect orphanRemoval
//	    complaint.getProductList().clear();
//	    if (req.getProductList() != null) {
//	        for (ComplaintProduct product : req.getProductList()) {
//	            product.setComplaint(complaint);
//	            complaint.getProductList().add(product);
//	        }
//	    }
//
//	    // Append new image files
//	    if (files != null) {
//	        for (MultipartFile file : files) {
//	            if (file == null || file.isEmpty()) continue;
//	            String url = fileStorage.storeImage(file, "complaints/" + complaint.getId());
//	            ComplaintImage img = new ComplaintImage();
//	            img.setUrl(url);
//	            img.setName(file.getOriginalFilename());
//	            img.setFileType(file.getContentType());
//	            img.setFileSize(file.getSize());
//	            complaint.addImage(img);
//	        }
//	    }
//
//	    return complaintRepo.save(complaint);
//	}
//
//	// ── CREATE ────────────────────────────────────────────────────────────────────
//
//	@Transactional          // ← FIX 1: was @Transactional(readOnly = true)
//	public ComplaintDetails create(ComplaintDetails req, List<MultipartFile> files) {
//
//	    // Uniqueness check
//	    if (complaintRepo.existsByCode(req.getCode())) {
//	        throw new IllegalArgumentException(
//	            "Complaint code '" + req.getCode() + "' already exists.");
//	    }
//
//	    req.setComplaintNo(req.getCode());
//
//	    // FIX 2: wire all child entities BEFORE the first save so cascade works correctly
//	    if (req.getFollowups() != null) {
//	        for (ComplaintFollowup followup : req.getFollowups()) {
//	            followup.setComplaint(req);
//	        }
//	    }
//	    if (req.getAttachments() != null) {
//	        for (ComplaintAttachment attachment : req.getAttachments()) {
//	            attachment.setComplaint(req);
//	        }
//	    }
//	    if (req.getProductList() != null) {
//	        for (ComplaintProduct product : req.getProductList()) {
//	            product.setComplaint(req);
//	        }
//	    }
//
//	    // FIX 3: only ONE save needed before images (duplicate save removed)
//	    req = complaintRepo.save(req);
//
//	    // Upload and attach images
//	    if (files != null) {
//	        for (MultipartFile file : files) {
//	            if (file == null || file.isEmpty()) continue;
//	            String url = fileStorage.storeImage(file, "complaints/" + req.getId());
//	            ComplaintImage img = new ComplaintImage();
//	            img.setUrl(url);
//	            img.setName(file.getOriginalFilename());
//	            img.setFileType(file.getContentType());
//	            img.setFileSize(file.getSize());
//	            req.addImage(img);
//	        }
//	    }
//
//	    return complaintRepo.save(req);
//	}

	// ── UPDATE
	// ────────────────────────────────────────────────────────────────────

	@Transactional
	public ComplaintDetails updateComplaint(Long id, ComplaintDetails req) {
		ComplaintDetails complaint = findById(id);

		if (complaintRepo.existsByCodeAndIdNot(req.getCode(), id)) {
			throw new IllegalArgumentException("Complaint code '" + req.getCode() + "' is already used.");
		}

		complaint.setComplaintNo(req.getComplaintNo() != null ? req.getComplaintNo() : req.getCode());
		complaint.setCode(req.getCode());
		complaint.setCustomerId(req.getCustomerId());
		complaint.setCustomerName(req.getCustomerName());
		complaint.setCustomerAddress(req.getCustomerAddress());
		complaint.setServiceEngineerId(req.getServiceEngineerId());
		complaint.setServiceEngineerName(req.getServiceEngineerName());
		complaint.setComplaintType(req.getComplaintType());
		complaint.setComplaintMode(req.getComplaintMode());
		complaint.setComplaintStatus(req.getComplaintStatus());
		complaint.setPriority(req.getPriority());
		complaint.setComplaintDate(req.getComplaintDate());
		complaint.setRootCause(req.getRootCause());
		complaint.setSolutionProvided(req.getSolutionProvided());
		complaint.setComplaintDetails(req.getComplaintDetails());
		complaint.setClosedRemark(req.getClosedRemark());
		complaint.setGrNumber(req.getGrNumber());
		complaint.setCorrectiveAction(req.getCorrectiveAction());
		complaint.setPreventiveAction(req.getPreventiveAction());
		complaint.setDocumentName(req.getDocumentName());
		complaint.setDocumentNumber(req.getDocumentNumber());
		// FIX 4: sync followups — replace list in-place to respect orphanRemoval
		
		if (req.getFollowups() != null) {
			for (ComplaintFollowup followup : req.getFollowups()) {
				if(followup.getId() == null) {
					complaint.setComplaintStatus( ComplaintDetails.ComplaintStatus.valueOf(followup.getStatus()));	
				}
			}
			complaint.getFollowups().clear();
			for (ComplaintFollowup followup : req.getFollowups()) {
				followup.setComplaint(complaint);
				complaint.getFollowups().add(followup);
			}
		}

		// FIX 5: sync attachments — replace list in-place to respect orphanRemoval
		complaint.getAttachments().clear();
		if (req.getAttachments() != null) {
			for (ComplaintAttachment attachment : req.getAttachments()) {
				attachment.setComplaint(complaint);
				complaint.getAttachments().add(attachment);
			}
		}

		// FIX 6: sync products — replace list in-place to respect orphanRemoval
		complaint.getProductList().clear();
		if (req.getProductList() != null) {
			for (ComplaintProduct product : req.getProductList()) {
				product.setComplaint(complaint);
				complaint.getProductList().add(product);
			}
		}
		return complaintRepo.save(complaint);
	}

	@Transactional
	public ComplaintDetails markAsReturned(Long id) {
			ComplaintDetails complaint = findById(id);

			complaint.setComplaintStatus(ComplaintDetails.ComplaintStatus.RETURNED);
			ComplaintDetails saved = complaintRepo.save(complaint);

			// Mirror the GRN/Production auto-upsert pattern so the Quality module can
			// look this complaint up as a "customer_return" document via docEntry.
			// if
			// (qualityInspectionRepository.findByDocEntry(Integer.valueOf(complaint.getGrNumber())).isEmpty())
			// {
			Optional<Customer> optional = customerRepository.findById(Long.valueOf(complaint.getCustomerId()));
			if (optional.isPresent()) {
				List<CustomerDelivery> delivery = customerDeliveryRepository
						.findByDocNumberAndCusCode(complaint.getGrNumber(), optional.get().getCardCode());
				if (!delivery.isEmpty()) {
//				QualityChecking qc = new QualityChecking();
//				qc.setDocumentType("customer_return");
//				qc.setDocEntry(delivery.get(0).getDocEntry());
//				qc.setDocNum(delivery.get(0).getDocNum());
//				qc.setCardName(delivery.get(0).getCardName());
//				qc.setDocDate(delivery.get(0).getDocDate() != null ? delivery.get(0).getDocDate().toString() : null);
//				qc.setVersionNo(0);
//				
//				qualityInspectionRepository.save(qc);

					QualityCheckingResponse response = new QualityCheckingResponse();
					response.setDocumentType("customer_return");
					response.setDocumentNumber(getDocNumber());
					response.setCardName(delivery.get(0).getCardName());
					response.setPostingDate(new Date());
					SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd");

					String docDate = delivery.get(0).getDocDate();
					if (docDate != null) {
						try {
							response.setDocumentDate(sdf.parse(docDate));
						} catch (ParseException e) {
							// TODO Auto-generated catch block
							e.printStackTrace();
						}
					}
					response.setCardName(complaint.getCustomerName());
					response.setAttachementFile(null);
					CommonUtil.setCreatedOn(response);
					response.setGrNumber(String.valueOf(delivery.get(0).getDocEntry()));
					List<InventoryTrackingDetail> trackingList = new ArrayList<>();
					List<QcGatePassReading> readingList = new ArrayList<>();
					System.err.println(complaint.getProductList().size());
					if (!complaint.getProductList().isEmpty()) {
						for (ComplaintProduct product : complaint.getProductList()) {
							InventoryTrackingDetail details = new InventoryTrackingDetail();
							details.setAcceptedQty("0");
							details.setQuarantineQty("0");
							details.setRejectedQty("0");
							details.setItemCode(product.getProductCode());
							details.setItemDescription(product.getProductName());
							details.setQuantity(product.getReturnQuantity());

							details.setTrackingNumber(docDate);
							details.setTrackingType(docDate);
							trackingList.add(details);

							List<ProductRules> ruleList = productRulesRepository
									.findByProductCode(product.getProductCode());
							if (!ruleList.isEmpty()) {
								for (ProductRules rule : ruleList) {
									QcGatePassReading reading = new QcGatePassReading();
									reading.setCeilingValue(rule.getCeilingValue());
									reading.setCpCode(rule.getCheckPoint());
									reading.setCpName(rule.getCheckPoint());
									reading.setFloorValue(rule.getFloorValue());
									reading.setInspectionType(rule.getInspectionType());

									reading.setProductCode(rule.getProductCode());
									reading.setReading(rule.getReading());

									reading.setStandardValue(rule.getStandardValue());
									reading.setUnit(rule.getUnit());

									readingList.add(reading);
								}

							}
						}
					}

					response.setInventoryTrackingDetails(trackingList);
					response.setCheckpoints(readingList);

					response.setVersionNo(0);
					response.setTotalAcceptedQty("0");
					response.setTotalQuarantineQty("0");
					response.setTotalRejectedQty("0");
					qualityCheckingResponseService.createReturn(response);
				}

			}

			// }

			return saved;
	}

	public String getDocNumber() {

		int currentYear = Year.now().getValue();

//	    QualityInspection last =
//	            qualityInspectionRepository.findTopByOrderByIdDesc();
		QualityCheckingResponse last = qualityCheckingResponseRepository.findTopByOrderByIdDesc();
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

	@Transactional
	public Result<List<DeliveryDto>> getCustomerDeliveryList(String customerCode) {
		
		Result<List<DeliveryDto>> deliveryDto = sapB1Service.getDeliveryList(customerCode);
		List<DeliveryDto>  list =new ArrayList<>();
		if (deliveryDto.getData() != null && !deliveryDto.getData().isEmpty()) {
			for (DeliveryDto item : deliveryDto.getData()) {
				Optional<CustomerDelivery> optional = customerDeliveryRepository.findByDocEntry(item.getDocEntry());
				if (optional.isPresent()) {
					CustomerDelivery cusDelivery = optional.get();
					cusDelivery.setCardCode(item.getCardCode());
					cusDelivery.setCardName(item.getCardName());
					cusDelivery.setDocDate(item.getDocDate());
					cusDelivery.setDocEntry(item.getDocEntry());
					cusDelivery.setDocNum(item.getDocNum());
					CommonUtil.setModifiedOn(cusDelivery);
					customerDeliveryRepository.save(cusDelivery);
				} else {
					CustomerDelivery cusDelivery = new CustomerDelivery();
					cusDelivery.setCardCode(item.getCardCode());
					cusDelivery.setCardName(item.getCardName());
					cusDelivery.setDocDate(item.getDocDate());
					cusDelivery.setDocEntry(item.getDocEntry());
					cusDelivery.setDocNum(item.getDocNum());
					CommonUtil.setCreatedOn(cusDelivery);
					customerDeliveryRepository.save(cusDelivery);
				}
				
				List<ComplaintDetails>  detailsList= complaintRepo.findByDocumentNumber(String.valueOf(item.getDocNum()));
				if(detailsList.isEmpty()) {
					list.add(item);
				}
			}

		}
		deliveryDto.setData(null);
		
		deliveryDto.setData(list);
		return deliveryDto;
	}

	public Result<List<CustomerDeliveryItem>> getCustomerDeliveryItemList(Integer customerCode) {
		// TODO Auto-generated method stub
		return sapB1Service.getDeliveryItems(customerCode);
	}

	public List<Customer> getCustomerList() {
		// TODO Auto-generated method stub
//		List<String> cusCodeList =complaintRepo.getCustomerList(); 
//		if(!cusCodeList.isEmpty()) {
//			List<Long> customerIds = cusCodeList.stream()
//			        .filter(Objects::nonNull)
//			        .map(String::trim)
//			        .filter(s -> s.matches("\\d+"))
//			        .map(Long::parseLong)
//			        .collect(Collectors.toList());
//
//			return customerRepository.findAllById(customerIds);
//		}
		return customerRepository.findAll();
	}
}