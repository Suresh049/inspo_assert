package com.inspoworks.ats.api.masters.service;

import java.text.SimpleDateFormat;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.LinkedHashMap;
import java.text.ParseException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;


import java.util.Collections;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.dto.CreateInspectionFromIncidentRequest;
import com.inspoworks.ats.api.dto.FormDto;
import com.inspoworks.ats.api.dto.IncidentWiseInspections;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.dto.CheckListForms;
import com.inspoworks.ats.api.masters.model.Inspection;
import com.inspoworks.ats.api.masters.model.InspectionCompleteRequest;
import com.inspoworks.ats.api.masters.model.InspectionCompletionSummary;
import com.inspoworks.ats.api.masters.model.InspectionFormItem;
import com.inspoworks.ats.api.masters.model.InspectionReportItem;
import com.inspoworks.ats.api.masters.model.InspectionReportRequest;
import com.inspoworks.ats.api.masters.model.InspectionReportResponse;
import com.inspoworks.ats.api.masters.model.InspectionResponse;
import com.inspoworks.ats.api.masters.model.InspectionResponseDTO;
import com.inspoworks.ats.api.masters.model.InspectionResponseItem;
import com.inspoworks.ats.api.masters.model.InspectionResponseWrapper;
import com.inspoworks.ats.api.masters.model.InspectionSchedule;
import com.inspoworks.ats.api.masters.model.RecentInspectionItem;
import com.inspoworks.ats.api.masters.model.ServiceTypeDetail;
import com.inspoworks.ats.api.masters.model.Spare;
import com.inspoworks.ats.api.masters.model.SpareDetail;
import com.inspoworks.ats.api.masters.model.VendorServiceType;
import com.inspoworks.ats.api.masters.repository.InspectionFormItemRepository;
import com.inspoworks.ats.api.masters.repository.InspectionFormRepository;
import com.inspoworks.ats.api.masters.repository.InspectionRepository;
import com.inspoworks.ats.api.masters.repository.InspectionResponseRepository;
import com.inspoworks.ats.api.masters.repository.InspectionScheduleRepository;
import com.inspoworks.ats.api.masters.repository.SiteRepository;
import com.inspoworks.ats.api.masters.repository.SpareRepository;
import com.inspoworks.ats.api.masters.repository.TypeCount;
import com.inspoworks.ats.api.masters.repository.VendorServiceRepository;
import com.inspoworks.ats.api.masters.repository.VendorServiceTypeRepository;
import com.inspoworks.ats.api.model.FileResponse;
import com.inspoworks.ats.api.model.Incident;
import com.inspoworks.ats.api.model.StatusCount;
import com.inspoworks.ats.api.repository.AssetRepository;
import com.inspoworks.ats.api.repository.IncidentRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;
import com.inspoworks.ats.api.service.FileStorageService;
import com.inspoworks.ats.api.service.IncidentService;
import com.inspoworks.ats.api.service.InspectionReportRow;
import com.inspoworks.ats.api.websockect.WebSocketNotificationService;
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDate;
import java.time.LocalDateTime;



@Component
public class InspectionService {

	private static final Logger logger = LogManager.getLogger(InspectionService.class);

	@Autowired
	private InspectionRepository inspectionRepository;

	@Autowired
	private InspectionResponseRepository responseRepository;

	@Autowired
	private InspectionFormRepository formRepository;

	@Autowired
	private InspectionFormItemRepository formItemRepository;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private AssetRepository assetRepository;

	@Autowired
	private SiteRepository siteRepository;

	@Autowired
	private InspectionResponseRepository inspectionResponseRepository;

	@Autowired
	private SpareRepository spareRepository;

	@Autowired
	private VendorServiceRepository vendorServiceRepository;
	
	@Autowired
	private VendorServiceTypeRepository vendorServiceTypeRepository;
	
	@Autowired
	private WebSocketNotificationService webSocketNotificationService;

    @Autowired
    private IncidentRepository incidentRepository;
    
    @Autowired
    private InspectionScheduleService inspectionScheduleService;
    
    @Autowired
    private InspectionScheduleRepository inspectionScheduleRepository;


    @Autowired
    private FileStorageService fileStorageService;
    @Lazy
    @Autowired
    private IncidentService incidentService;


// 	public List<Inspection> findWithFilters(String formId, String status, String inspectorId, String assetId,
//         String siteId, String auditId, String dateFrom, String dateTo, Boolean due) {
//     try {
//         User user = userRepository.findByEmail(SecurityUtil.getUserName());
//         if (user == null)
//             return List.of();

//         String currentUserId = user.getUserId(); 

//         Date from = parseDate(dateFrom);
//         Date to = parseDate(dateTo);

//         if (Boolean.TRUE.equals(due)) {
//             Calendar cal = Calendar.getInstance();
//             cal.set(Calendar.HOUR_OF_DAY, 23);
//             cal.set(Calendar.MINUTE, 59);
//             cal.set(Calendar.SECOND, 59);

//             // return inspectionRepository.findDue(cal.getTime())
//             //         .stream()
//             //         .filter(i -> currentUserId.equals(i.getCreatedBy())
//             //                   || currentUserId.equals(i.getInspectorId()))
//             //         .collect(Collectors.toList());

// 			 List<Inspection> dueList = inspectionRepository.findDue(cal.getTime())
//             .stream()
//             .filter(i -> currentUserId.equals(i.getCreatedBy())
//                       || currentUserId.equals(i.getInspectorId()))
//             .collect(Collectors.toList());

// 			dueList.forEach(this::enrichInspection); 
// 			return dueList;
//         }

//         List<Inspection> list = inspectionRepository.findWithFiltersAndUser(
//                  status, inspectorId, assetId, siteId, auditId, from, to,
//                 currentUserId
//         );

//         list.forEach(this::enrichInspection);
//         return list;

//     } catch (Exception e) {
//         logger.error("Error in findWithFilters", e);
//         return List.of();
//     }
// }
	

public List<Inspection> findWithFilters(String formId, String status, String inspectorId,
        String assetId, String siteId, String auditId,
        String dateFrom, String dateTo, Boolean due) {
    try {
        User user = userRepository.findByEmail(SecurityUtil.getUserName());
        if (user == null) return List.of();

        String currentUserId = user.getUserId();
        String roleName = user.getRoleName(); 
        boolean isAdmin = "ADMIN".equalsIgnoreCase(roleName)
                       || "SuperAdmin".equalsIgnoreCase(roleName);


        if (Boolean.TRUE.equals(due)) {
            Calendar cal = Calendar.getInstance();
            cal.set(Calendar.HOUR_OF_DAY, 23);
            cal.set(Calendar.MINUTE, 59);
            cal.set(Calendar.SECOND, 59);

            List<Inspection> dueList;
            if (isAdmin) {
                dueList = inspectionRepository.findDue(cal.getTime());
            } else {
                dueList = inspectionRepository.findDue(cal.getTime())
                        .stream()
                        .filter(i -> currentUserId.equals(i.getCreatedBy())
                                  || currentUserId.equals(i.getInspectorId()))
                        .collect(Collectors.toList());
            }
            dueList.forEach(this::enrichInspection);
            return dueList;
        }

        List<Inspection> list;

        if (isAdmin) {
            list = inspectionRepository.findWithFiltersOnly(
                    status, inspectorId, assetId, siteId, auditId,
                    dateFrom, dateTo   
            );
        } else {
            list = inspectionRepository.findWithFiltersAndUser(
                    status, inspectorId, assetId, siteId, auditId,
                    dateFrom, dateTo, currentUserId  
            );
        }

        list.forEach(this::enrichInspection);
        return list;

    } catch (Exception e) {
        logger.error("Error in findWithFilters", e);
        return List.of();
    }
}
public Inspection findById(String inspectionId) {
    try {
        Optional<Inspection> opt = inspectionRepository.findById(inspectionId);
        if (opt.isEmpty())
            return null;
        Inspection i = opt.get();

        enrichInspection(i);
         if (i.getServiceTypeId() != null && !i.getServiceTypeId().isEmpty()) {
            List<String> serviceTypeIds = Arrays.asList(i.getServiceTypeId().split(","));
            List<ServiceTypeDetail> serviceTypeDetails = enrichServiceTypeDetails(serviceTypeIds);
            i.setServiceTypes(serviceTypeDetails);
        }

       
        if (i.getAvailableSpare() != null && !i.getAvailableSpare().isEmpty()) {
            List<SpareDetail> spareDetails = i.getAvailableSpare().stream().map(entry -> {
                String[] parts = entry.split(":");
                SpareDetail sd = new SpareDetail();
                sd.setPartId(parts[0]);
                sd.setQuantity(Integer.parseInt(parts[1]));
                return sd;
            }).collect(Collectors.toList());

            enrichSpareDetails(spareDetails); 

            List<String> spareIds = spareDetails.stream()
                .map(SpareDetail::getPartId)
                .collect(Collectors.toList());

            i.setSpares(spareDetails);     
            i.setSpareId(spareIds);         
        }
        List<CheckListForms> list=new ArrayList<>();
        List<FormDto> dto =formRepository.getIncidentForms(i.getFormIds());
        if(!dto.isEmpty()) {
        	for (FormDto formDto : dto) {
        		CheckListForms forms=new CheckListForms();
            	forms.setFormId(formDto.getFormId());
            	forms.setFormName(formDto.getName());
            	
            	List<InspectionFormItem> items =
            		    formItemRepository.findByFormIdOrderBySequenceAsc(formDto.getFormId());

            		if (!items.isEmpty()) {

                        List<String> itemSpareIds = items.stream()
                            .map(InspectionFormItem::getSpareId)
                            .filter(Objects::nonNull)
                            .distinct()
                            .collect(Collectors.toList());

                        Map<String, String> spareNameMap = spareRepository.findAllBySpareIdIn(itemSpareIds)
                            .stream()
                            .collect(Collectors.toMap(Spare::getSpareId, Spare::getPartName));

                        for (InspectionFormItem item : items) {
                            if (item.getSpareId() != null) {
                                item.setPartName(spareNameMap.getOrDefault(item.getSpareId(), null));
                            }
                        }
            		    List<InspectionResponse> responses =
            		        inspectionResponseRepository.findByInspectionIdAndFormId(
            		            i.getInspectionId(),
            		            formDto.getFormId()
            		        );

            		    Map<String, InspectionResponse> responseMap = responses.stream()
            		        .collect(Collectors.toMap(
            		            InspectionResponse::getFormItemId,
            		            Function.identity()
            		        ));

            		    for (InspectionFormItem item : items) {

            		        InspectionResponse response =
            		            responseMap.get(item.getId());

            		        if (response != null) {

            		            if (response.getValueStr() != null) {
            		                item.setValue(response.getValueStr());

            		            } else if (response.getValueNum() != null) {

            		                item.setValue(
            		                    String.valueOf(response.getValueNum())
            		                );
            		            }
            		        }
            		    }
            		}
            	
            	forms.setItems(items);
            	list.add(forms);
			}
        	
        }
        i.setCheckListItems(list);

        List<InspectionResponse> responses = responseRepository.findByInspectionId(inspectionId);
        enrichResponses(i, responses); 

        return i;
    } catch (Exception e) {
        logger.error("", e);
        return null;
    }
}
	
	
	
	public Result<Inspection> create(Inspection inspection) {
		Result<Inspection> result = new Result<>();
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if (user == null) {
				result.setCode(StringIteration.ERROR_CODE1);
				return result;
			}
			String newId = generateUniqueInspectionId();
            inspection.setInspectionId(newId);
			// inspection.setStatus(inspection.getStatus() != null ? inspection.getStatus() : "PENDING");
			inspection.setStatus("SCHEDULED");
			CommonUtil.setCreatedOn(inspection);
			 inspection.setCreatedBy(user.getUserId());
        	 inspection.setModifiedBy(user.getUserId());
        	 inspection.setScheduled(false);
			enrichInspection(inspection);
			inspectionRepository.save(inspection);
//			webSocketNotificationService.notifyInspection(
//				    "INSPECTION_CREATED",
//				    "New inspection created for asset: " + inspection.getAssetId()
//				        + " | Inspection Form: " + inspection.getFormId()
//				        + " | Date: " + new Date(),
//				        inspection.getInspectorId(),   // notify the assigned inspector
//				        inspection.getAssetId(),
//				        inspection.getInspectionId(),
//				        inspection.getCreatedBy()
//				);

			result.setCode(StringIteration.SUCCESS_CODE);
			result.setMessage(StringIteration.SUCCESSFULLYCREATED);
			result.setData(inspection);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			logger.error("", e);
		}
		return result;
	}

	public Result<Inspection> draft(Inspection inspection) {
		Result<Inspection> result = new Result<>();
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if (user == null) {
				result.setCode(StringIteration.ERROR_CODE1);
				return result;
			}
			String newId = generateUniqueInspectionId();
            inspection.setInspectionId(newId);
			// inspection.setStatus(inspection.getStatus() != null ? inspection.getStatus() : "PENDING");
			inspection.setStatus("DRAFT");
			CommonUtil.setCreatedOn(inspection);
			inspection.setCreatedBy(user.getUserId());
        	inspection.setModifiedBy(user.getUserId());
			enrichInspection(inspection);
			inspectionRepository.save(inspection);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setMessage(StringIteration.SUCCESSFULLYCREATED);
			result.setData(inspection);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			logger.error("", e);
		}
		return result;
	}
private String generateUniqueInspectionId() {
    String lastId = inspectionRepository.findLastInspectionId();

    if (lastId == null || lastId.isEmpty()) {
        return "INSP001";
    }

    try {
        String numericPart = lastId.replaceAll("[^0-9]", "");
        int nextNumber = Integer.parseInt(numericPart) + 1;

        return String.format("INSP%03d", nextNumber);
    } catch (NumberFormatException e) {
        return String.format("INSP%03d", inspectionRepository.count() + 1);
    }
}
	public Result<Inspection> update(Inspection inspection) {
		Result<Inspection> result = new Result<>();
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if (user == null) {
				result.setCode(StringIteration.ERROR_CODE1);
				return result;
			}
			if (inspection.getInspectionId() == null
					|| inspectionRepository.findById(inspection.getInspectionId()).isEmpty()) {
				result.setCode(StringIteration.ERROR_CODE1);
				return result;
			}
			CommonUtil.setModifiedOn(inspection);
			inspection.setCreatedBy(user.getUserId());
        	inspection.setModifiedBy(user.getUserId());
			inspectionRepository.save(inspection);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(inspection);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			logger.error("", e);
		}
		return result;
	}

	// public Result<Inspection> complete(String inspectionId) {
	// 	Result<Inspection> result = new Result<>();
	// 	try {
	// 		Optional<Inspection> opt = inspectionRepository.findById(inspectionId);
	// 		if (opt.isEmpty()) {
	// 			result.setCode(StringIteration.ERROR_CODE1);
	// 			return result;
	// 		}
	// 		Inspection i = opt.get();
	// 		i.setStatus("COMPLETED");
	// 		i.setCompletedDate(new Date());
	// 		CommonUtil.setModifiedOn(i);
	// 		inspectionRepository.save(i);
	// 		result.setCode(StringIteration.SUCCESS_CODE);
	// 		result.setData(i);
	// 	} catch (Exception e) {
	// 		result.setCode(StringIteration.ERROR_CODE1);
	// 		logger.error("", e);
	// 	}
	// 	return result;
	// }

	@Transactional  
	public Result<Inspection> complete(String inspectionId, InspectionCompleteRequest request) {
    Result<Inspection> result = new Result<>();
    try {
        Optional<Inspection> opt = inspectionRepository.findById(inspectionId);
        if (opt.isEmpty()) {
            result.setCode(StringIteration.ERROR_CODE1);
            return result;
        }

        Inspection i = opt.get();
        i.setStatus("COMPLETED");
        i.setCompletedDate(new Date());
        CommonUtil.setModifiedOn(i);
        inspectionRepository.save(i);
//        Incident incident = incidentService.findById(i.getIncidentId());
//                    if(incident != null){
//                        incident.setStatus("COMPLETED");
//                        incidentService.updateStatus(incident);
//        }
        saveRequestResponsesIfPresent(inspectionId, request);
		enrichInspection(i);
        if (request != null && request.getSpares() != null && !request.getSpares().isEmpty()) {
                        List<Map<String, Object>> rawSpares = request.getSpares();

    for (Map<String, Object> s : rawSpares) {
        String partId = (String) s.get("partId");
        int requestedQty = Integer.parseInt(String.valueOf(s.get("quantity")));
        Integer available = spareRepository.getAvailableQuantity(partId);

        if (available == null) {
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage("Spare part not found: " + partId);
            return result;
        }
        if (available < requestedQty) {
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage("Insufficient stock for " + partId + ": available " + available + ", requested " + requestedQty);
            return result;
        }
    }

    
    for (Map<String, Object> s : rawSpares) {
        String partId = (String) s.get("partId");
        int qty = Integer.parseInt(String.valueOf(s.get("quantity")));
        spareRepository.decrementQuantity(partId, qty);
    }
                        List<String> availableSpare = rawSpares.stream()
                            .map(s -> s.get("partId") + ":" + s.get("quantity"))
                            .collect(Collectors.toList());

                        List<SpareDetail> spareDetails = rawSpares.stream().map(s -> {
                            SpareDetail sd = new SpareDetail();
                            sd.setPartId((String) s.get("partId"));
                            sd.setQuantity(Integer.parseInt(String.valueOf(s.get("quantity"))));
                            return sd;
                        }).collect(Collectors.toList());

                        enrichSpareDetails(spareDetails); 

                        List<String> spareIds = spareDetails.stream()
                            .map(SpareDetail::getPartId)
                            .collect(Collectors.toList());

                        i.setSpares(spareDetails);
                        i.setAvailableSpare(availableSpare);
                        i.setSpareId(spareIds);
                    }

                
                    if (request != null && request.getServiceTypeId() != null && !request.getServiceTypeId().isEmpty()) {
                        List<ServiceTypeDetail> serviceTypeDetails = enrichServiceTypeDetails(request.getServiceTypeId());
                        i.setServiceTypes(serviceTypeDetails);
                        i.setServiceTypeId(String.join(",", request.getServiceTypeId()));
                    }

                    inspectionRepository.save(i);

		        List<CheckListForms> list=new ArrayList<>();
		        List<FormDto> dto =formRepository.getIncidentForms(i.getFormIds());
		        if(!dto.isEmpty()) {
		        	for (FormDto formDto : dto) {
		        		CheckListForms forms=new CheckListForms();
		            	forms.setFormId(formDto.getFormId());
		            	forms.setFormName(formDto.getName());
		            	
		            	List<InspectionFormItem> items =
		            		    formItemRepository.findByFormIdOrderBySequenceAsc(formDto.getFormId());

		            		if (!items.isEmpty()) {

		            		    List<InspectionResponse> responses =
		            		        inspectionResponseRepository.findByInspectionIdAndFormId(
		            		            i.getInspectionId(),
		            		            formDto.getFormId()
		            		        );

		            		    Map<String, InspectionResponse> responseMap = responses.stream()
		            		        .collect(Collectors.toMap(
		            		            InspectionResponse::getFormItemId,
		            		            Function.identity()
		            		        ));

		            		    for (InspectionFormItem item : items) {

		            		        InspectionResponse response =
		            		            responseMap.get(item.getId());

		            		        if (response != null) {

		            		            if (response.getValueStr() != null) {
		            		                item.setValue(response.getValueStr());

		            		            } else if (response.getValueNum() != null) {

		            		                item.setValue(
		            		                    String.valueOf(response.getValueNum())
		            		                );
		            		            }
		            		        }
		            		    }
		            		}
		            	
		            	forms.setItems(items);
		            	list.add(forms);
					}
		        	
		        }
		        i.setCheckListItems(list);
        List<InspectionResponse> responses = responseRepository.findByInspectionId(inspectionId);
        enrichResponses(i, responses); 
        // i.setResponses(responseRepository.findByInspectionId(inspectionId));

        result.setCode(StringIteration.SUCCESS_CODE);
        result.setData(i);

    } catch (Exception e) {
        result.setCode(StringIteration.ERROR_CODE1);
        logger.error("", e);
    }
    return result;
}
	

public Result<Inspection> inprogress(String inspectionId) {
		Result<Inspection> result = new Result<>();
		try {
			Optional<Inspection> opt = inspectionRepository.findById(inspectionId);
			if (opt.isEmpty()) {
				result.setCode(StringIteration.ERROR_CODE1);
				return result;
			}
			Inspection i = opt.get();
			if (!"SCHEDULED".equals(i.getStatus())) {
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage("Only SCHEDULED inspections can be moved to IN_PROGRESS");
            result.setData(i);
            return result;
        }
			i.setStatus("IN_PROGRESS");
			CommonUtil.setModifiedOn(i);
			inspectionRepository.save(i);
            Incident incident = incidentService.findById(i.getIncidentId());
            if(incident != null){
                incident.setStatus("IN_PROGRESS");
                incidentService.updateStatus(incident);
            }
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(i);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			logger.error("", e);
		}
		return result;
	}

	public Result<Inspection> submit(String inspectionId) {
		return submit(inspectionId, null);
	}

	@Transactional
	public Result<Inspection> submit(String inspectionId, InspectionCompleteRequest request) {
		Result<Inspection> result = new Result<>();
		try {
			Optional<Inspection> opt = inspectionRepository.findById(inspectionId);
			if (opt.isEmpty()) {
				result.setCode(StringIteration.ERROR_CODE1);
				return result;
			}
			Inspection i = opt.get();
			if (!"IN_PROGRESS".equals(i.getStatus()) && !"OVERDUE".equals(i.getStatus()))  {
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage("Only IN_PROGRESS inspections can be submitted");
            result.setData(i);
            return result;
        }
			i.setStatus("SUBMITTED");
			CommonUtil.setModifiedOn(i);
			inspectionRepository.save(i);
//            Incident incident = incidentService.findById(i.getIncidentId());
//                if(incident != null){
//                    incident.setStatus("SUBMITTED");
//                    incidentService.updateStatus(incident);
//                }
            if (i.getIncidentId() != null && !i.getIncidentId().isBlank()) {
                        Incident incident = incidentService.findById(i.getIncidentId());
                        if (incident != null) {
                            incident.setStatus("CLOSED");
                            CommonUtil.setModifiedOn(incident);
                            incidentService.updateStatus(incident);
                        }
            }
            saveRequestResponsesIfPresent(inspectionId, request);
            enrichInspection(i);

                if (request != null && request.getSpares() != null && !request.getSpares().isEmpty()) {

                    List<Map<String, Object>> rawSpares = request.getSpares();

                    List<String> availableSpare = rawSpares.stream()
                        .map(s -> s.get("partId") + ":" + s.get("quantity"))
                        .collect(Collectors.toList());

                    List<SpareDetail> spareDetails = rawSpares.stream().map(s -> {
                        SpareDetail sd = new SpareDetail();
                        sd.setPartId((String) s.get("partId"));
                        sd.setQuantity(Integer.parseInt(String.valueOf(s.get("quantity"))));
                        return sd;
                    }).collect(Collectors.toList());

                    enrichSpareDetails(spareDetails); 

                    List<String> spareIds = spareDetails.stream()
                        .map(SpareDetail::getPartId)
                        .collect(Collectors.toList());

                    i.setSpares(spareDetails);
                    i.setAvailableSpare(availableSpare);
                    i.setSpareId(spareIds);
                }


                if (request != null && request.getServiceTypeId() != null && !request.getServiceTypeId().isEmpty()) {
                    List<ServiceTypeDetail> serviceTypeDetails = enrichServiceTypeDetails(request.getServiceTypeId());
                    i.setServiceTypes(serviceTypeDetails);
                    i.setServiceTypeId(String.join(",", request.getServiceTypeId()));
                }
                 inspectionRepository.save(i);
			 List<CheckListForms> list=new ArrayList<>();
		        List<FormDto> dto =formRepository.getIncidentForms(i.getFormIds());
		        if(!dto.isEmpty()) {
		        	for (FormDto formDto : dto) {
		        		CheckListForms forms=new CheckListForms();
		            	forms.setFormId(formDto.getFormId());
		            	forms.setFormName(formDto.getName());
		            	
		            	List<InspectionFormItem> items =
		            		    formItemRepository.findByFormIdOrderBySequenceAsc(formDto.getFormId());

		            		if (!items.isEmpty()) {

		            		    List<InspectionResponse> responses =
		            		        inspectionResponseRepository.findByInspectionIdAndFormId(
		            		            i.getInspectionId(),
		            		            formDto.getFormId()
		            		        );

		            		    Map<String, InspectionResponse> responseMap = responses.stream()
		            		        .collect(Collectors.toMap(
		            		            InspectionResponse::getFormItemId,
		            		            Function.identity()
		            		        ));

		            		    for (InspectionFormItem item : items) {

		            		        InspectionResponse response =
		            		            responseMap.get(item.getId());

		            		        if (response != null) {

		            		            if (response.getValueStr() != null) {
		            		                item.setValue(response.getValueStr());

		            		            } else if (response.getValueNum() != null) {

		            		                item.setValue(
		            		                    String.valueOf(response.getValueNum())
		            		                );
		            		            }
		            		        }
		            		    }
		            		}
		            	
		            	forms.setItems(items);
		            	list.add(forms);
					}
		        	
		        }
		        i.setCheckListItems(list);
			List<InspectionResponse> responses = responseRepository.findByInspectionId(inspectionId);
			enrichResponses(i, responses); 

			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(i);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			logger.error("", e);
		}
		return result;
	}
	
	public Result<Inspection> delete(String inspectionId) {
		Result<Inspection> result = new Result<>();
		try {
		Inspection inspection = inspectionRepository.findById(inspectionId).orElse(null);

        if (inspection == null) {
            result.setCode(StringIteration.ERROR_CODE1);
            return result;
        }

        if (!"DRAFT".equals(inspection.getStatus())) {
            result.setCode(StringIteration.ERROR_CODE1); 
            return result;
        }

		result.setCode(StringIteration.SUCCESS_CODE);
        result.setMessage(StringIteration.SUCCESSFULLYDELETED);
        result.setData(inspection);
        responseRepository.deleteByInspectionId(inspectionId);
        inspectionRepository.deleteById(inspectionId);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			logger.error("", e);
		}
		return result;
	}

public InspectionResponseWrapper getResponses(String inspectionId) {
    InspectionResponseWrapper wrapper = new InspectionResponseWrapper();
    try {
        List<InspectionResponse> saved = responseRepository.findByInspectionId(inspectionId);

        List<InspectionResponseItem> items = saved.stream().map(r -> {
            InspectionResponseItem item = new InspectionResponseItem();
            item.setResponseId(r.getResponseId());
            item.setInspectionId(r.getInspectionId());
            item.setFormItemId(r.getFormItemId());
            item.setValue((String) r.getValue());
            item.setUrl(r.getUrl() != null ? r.getUrl() : List.of());
            item.setFileId(r.getFileId() != null ? r.getFileId() : List.of());
            return item;
        }).collect(Collectors.toList());

        String rawAvailableSpare = saved.stream()
            .map(InspectionResponse::getAvailableSpare)
            .filter(v -> v != null && !v.isBlank())
            .findFirst().orElse(null);

        String rawServiceType = saved.stream()
            .map(InspectionResponse::getServiceType)
            .filter(v -> v != null && !v.isBlank())
            .findFirst().orElse(null);

        List<SpareDetail> spareDetails = (rawAvailableSpare == null) ? List.of() :
            Arrays.stream(rawAvailableSpare.split(",")).map(entry -> {
                String[] parts = entry.trim().split(":");
                SpareDetail sd = new SpareDetail();
                sd.setPartId(parts[0]);
                sd.setQuantity(parts.length > 1 ? Integer.parseInt(parts[1]) : 1);
                return sd;
            }).collect(Collectors.toList());

        enrichSpareDetails(spareDetails);

        List<String> availableSpare = spareDetails.stream()
            .map(s -> s.getPartId() + ":" + s.getQuantity())
            .collect(Collectors.toList());


        List<String> serviceTypeIds = (rawServiceType == null || rawServiceType.isBlank())
            ? List.of()
            : Arrays.asList(rawServiceType.split(","));

        wrapper.setCode(StringIteration.SUCCESS_CODE);
        wrapper.setData(items);
        wrapper.setServiceTypes(enrichServiceTypeDetails(serviceTypeIds));
        wrapper.setServiceType(rawServiceType != null ? rawServiceType : "");
        wrapper.setAvailableSpare(availableSpare);
        wrapper.setSpares(spareDetails);

    } catch (Exception e) {
        wrapper.setCode(StringIteration.ERROR_CODE1);
        wrapper.setMessage("Unexpected error: " + e.getMessage());
        logger.error("Error fetching responses", e);
    }
    return wrapper;
}

@Transactional
@SuppressWarnings("unchecked")
public InspectionResponseWrapper saveResponses(String inspectionId, Map<String, Object> body) {
    InspectionResponseWrapper wrapper = new InspectionResponseWrapper();
    try {
        Object listObj = body.get("responses");
        if (!(listObj instanceof List)) {
            wrapper.setCode(StringIteration.ERROR_CODE1);
            wrapper.setMessage("Invalid responses format");
            return wrapper;
        }

        List<Map<String, Object>> list = (List<Map<String, Object>>) listObj;

      
        List<Map<String, Object>> commonSpares       = extractSpareDetailList(body.get("spares"));
        List<String>              commonServiceTypes  = extractStringList(body.get("serviceTypeId"));

        responseRepository.deleteByInspectionId(inspectionId);

        for (int idx = 0; idx < list.size(); idx++) {
            Map<String, Object> m = list.get(idx);

            List<Map<String, Object>> spares = extractSpareDetailList(m.get("spares"));
            if (spares.isEmpty()) spares = commonSpares;

            List<String> serviceTypes = extractStringList(m.get("serviceTypeId"));
            if (serviceTypes.isEmpty()) serviceTypes = commonServiceTypes;

            buildAndSaveResponse(
                inspectionId,
                idx,
               getStr(m, "formItemId") ,
                m.get("value"),
                m.containsKey("passFail") ? (Boolean) m.get("passFail") : null,
                getStr(m, "reason"),
                extractUrlList(m.get("fileId")),
                extractUrlList(m.get("url")),
                spares,
                serviceTypes,
                getStr(m,"formId")
            );
        }

   
        List<InspectionResponse> saved = responseRepository.findByInspectionId(inspectionId);

        List<InspectionResponseItem> items = saved.stream().map(r -> {
            InspectionResponseItem item = new InspectionResponseItem();
            item.setResponseId(r.getResponseId());
            item.setInspectionId(r.getInspectionId());
            item.setFormItemId(r.getFormItemId());
            item.setValue(
                    r.getValue() != null
                        ? String.valueOf(r.getValue())
                        : null
                );
            item.setUrl(r.getUrl() != null ? r.getUrl() : List.of());
            item.setFileId(r.getFileId() != null ? r.getFileId() : List.of());

            if (r.getFileId() != null && !r.getFileId().isEmpty()) {
                List<FileResponse> filedataList = r.getFileId().stream()
                    .map(fileId -> fileStorageService.getFileById(fileId))
                    .filter(f -> f != null)
                    .collect(Collectors.toList());
                item.setFiledata(filedataList.isEmpty() ? null : filedataList);
            }

            return item;
        }).collect(Collectors.toList());

       
        List<String> availableSpare = commonSpares.stream()
            .map(s -> s.get("partId") + ":" + s.get("quantity"))
            .collect(Collectors.toList());

        List<SpareDetail> spareDetails = commonSpares.stream().map(s -> {
            SpareDetail sd = new SpareDetail();
            sd.setPartId((String) s.get("partId"));
            sd.setQuantity(Integer.parseInt(String.valueOf(s.get("quantity"))));
            return sd;
        }).collect(Collectors.toList());

        enrichSpareDetails(spareDetails); 
        wrapper.setCode(StringIteration.SUCCESS_CODE);
        wrapper.setData(items);
        // wrapper.setServiceTypes(commonServiceTypes);
        // wrapper.setServiceType(String.join(",", commonServiceTypes));
        List<ServiceTypeDetail> serviceTypeDetails = enrichServiceTypeDetails(commonServiceTypes);
        wrapper.setServiceTypes(serviceTypeDetails);
        wrapper.setServiceType(String.join(",", commonServiceTypes));
        wrapper.setAvailableSpare(availableSpare);
        wrapper.setSpares(spareDetails);

    } catch (Exception e) {
        wrapper.setCode(StringIteration.ERROR_CODE1);
        wrapper.setMessage("Unexpected error: " + e.getMessage());
        logger.error("Error saving responses", e);
    }
    return wrapper;
}


@SuppressWarnings("unchecked")
private List<Map<String, Object>> extractSpareDetailList(Object raw) {
    if (raw instanceof List<?> list) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Object item : list) {
            if (item instanceof Map<?, ?> map) {
                Object partId = map.get("partId");
                Object qty    = map.get("quantity");
                if (partId != null) {
                    Map<String, Object> entry = new java.util.LinkedHashMap<>();
                    entry.put("partId", partId.toString());
                    entry.put("quantity", qty instanceof Number ? ((Number) qty).intValue() : 1);
                    result.add(entry);
                }
            }
        }
        return result;
    }
    return List.of();
}

private List<String> extractStringList(Object raw) {
    if (raw instanceof List<?> list) {
        return list.stream()
            .filter(o -> o instanceof String)
            .map(Object::toString)
            .filter(s -> !s.isBlank())
            .collect(java.util.stream.Collectors.toList());
    }
    if (raw instanceof String s && !s.isBlank()) {
        return List.of(s);
    }
    return List.of();
}	

private void saveRequestResponsesIfPresent(String inspectionId, InspectionCompleteRequest request) {
    if (request == null) return;

  

    // Nothing to save if no responses in the request
    if (request.getResponses() == null || request.getResponses().isEmpty()) {
        return;
    }
    // Delete existing responses for this inspection
    List<InspectionResponse> existing = inspectionResponseRepository.findByInspectionId(inspectionId);
    if (!existing.isEmpty()) {
        inspectionResponseRepository.deleteAll(existing);
    }
    final List<String> commonServiceTypes = extractStringList(request.getServiceTypeId());

    List<InspectionResponse> responseEntities = request.getResponses()
        .stream()
        .map((InspectionResponseDTO dto) -> {
            InspectionResponse entity = new InspectionResponse();
            entity.setResponseId(UUID.randomUUID().toString());
            entity.setInspectionId(inspectionId);
            entity.setFormId(dto.getFormId());           // <-- don't forget formId
            entity.setFormItemId(dto.getFormItemId());

            String persistedValue = firstNonBlank(dto.getValue(), dto.getOptionSelected());
            entity.setValueStr(persistedValue);
            entity.setPassFail(dto.getPassFail());
            entity.setReason(dto.getReason());

            // Spares
            List<Map<String, Object>> itemSpares = extractSpareDetailList(dto.getSpares());
            entity.setSpareDetails(itemSpares);

            // Service types — fall back to request-level list if item has none
            List<String> itemServiceTypes = extractStringList(dto.getServiceTypeId());
            if (itemServiceTypes.isEmpty()) itemServiceTypes = commonServiceTypes;
            entity.setServiceTypeList(itemServiceTypes);

            // URLs
            List<String> urls = dto.getFileId() != null && !dto.getFileId().isEmpty()
                ? dto.getFileId()
                : (dto.getUrl() != null ? dto.getUrl() : List.of());

            String firstUrl = firstNonBlank(
                urls.isEmpty() ? null : urls.get(0),
                dto.getMediaUrl(),
                dto.getPhotoUrl(),
                dto.getVideoUrl(),
                dto.getAudioUrl()
            );

            if (!urls.isEmpty()) entity.setValue(urlListToJson(urls));
            entity.setUrl(urls);
            entity.setFileId(urls);
            entity.setPhotoUrl(firstUrl);

            return entity;
        })
        .collect(Collectors.toList());

    inspectionResponseRepository.saveAll(responseEntities);
}


	// private void enrichInspection(Inspection i) {
	// 	formRepository.findById(i.getFormId()).ifPresent(i::setForm);
	// }

	private void enrichInspection(Inspection i) {
		 if(!i.getFormIds().isEmpty()) {
       	  i.setFormData(formRepository.getIncidentForms(i.getFormIds()));
         } 

    if (i.getInspectorId() != null) {
        User inspector = userRepository.findById(i.getInspectorId()).orElse(null);
        if (inspector != null) {
            i.setInspectorName(inspector.getFirstName() + " " + inspector.getLastName()); 
        }
        if(i.getScheduled() == true) {
        	i.setInspectionType("Preventive");
        }else {
        	i.setInspectionType("Breakdown");
        }
    }

    if (i.getAssetId() != null) {
        assetRepository.findById(i.getAssetId()).ifPresent(a -> i.setAssetName(a.getAssetName()));
    }

    if (i.getSiteId() != null) {
        siteRepository.findById(i.getSiteId()).ifPresent(s -> i.setSiteName(s.getSiteName()));
    }
	
    if(i.getScheduledId() != null) {

    	Optional<InspectionSchedule> optional=inspectionScheduleRepository.findById(i.getScheduledId());
    	if(optional.isPresent()) {
    		i.setOverdueDate(calculateNextDue(i.getScheduledDate(),optional.get().getCronExpression()));
    	}
    	  
    }else {

    	  i.setOverdueDate(i.getScheduledDate());
    }
  
	
//    boolean incidentExists = incidentRepository
//            .findByInspectionId(i.getInspectionId())
//            .isPresent();
//    i.setIsIncidentPresent(incidentExists);
}

	
	private Date calculateNextDue(Date scheduleDate,String cronExpression) {

		 CronExpression cron = CronExpression.parse(cronExpression);

		  ZonedDateTime baseTime;
	        if (scheduleDate != null) {
	            baseTime = scheduleDate.toInstant().atZone(ZoneId.systemDefault());
	        } else {
	            baseTime = ZonedDateTime.now();
	        }

	        ZonedDateTime nextRun = cron.next(baseTime);
	        return Date.from(nextRun.toInstant());
	}

private static String getStr(Map<String, Object> m, String key) {
		Object v = m.get(key);
		return v != null ? v.toString() : null;
	}

	private static List<String> extractUrlList(Object raw) {
		List<String> out = new ArrayList<>();
		if (raw == null) return out;
		if (raw instanceof List<?> list) {
			for (Object item : list) {
				String s = item != null ? item.toString().trim() : "";
				if (!s.isBlank()) out.add(s);
			}
			return out;
		}
		String asString = raw.toString().trim();
		if (asString.isEmpty() || "null".equalsIgnoreCase(asString) || "undefined".equalsIgnoreCase(asString)) {
			return out;
		}
		if (asString.startsWith("[") && asString.endsWith("]")) {
			String inner = asString.substring(1, asString.length() - 1).trim();
			if (!inner.isEmpty()) {
				String[] parts = inner.split(",");
				for (String part : parts) {
					String cleaned = part.trim();
					if (cleaned.startsWith("\"") && cleaned.endsWith("\"") && cleaned.length() >= 2) {
						cleaned = cleaned.substring(1, cleaned.length() - 1);
					}
					if (!cleaned.isBlank()) out.add(cleaned);
				}
			}
			return out;
		}
		out.add(asString);
		return out;
	}

	private static String firstNonBlank(String... values) {
		if (values == null) return null;
		for (String value : values) {
			if (value != null && !value.isBlank()) {
				return value;
			}
		}
		return null;
	}

	private static String urlListToJson(List<String> values) {
		if (values == null || values.isEmpty()) {
			return null;
		}
		StringBuilder sb = new StringBuilder("[");
		for (int i = 0; i < values.size(); i++) {
			if (i > 0) sb.append(",");
			String escaped = values.get(i).replace("\\", "\\\\").replace("\"", "\\\"");
			sb.append("\"").append(escaped).append("\"");
		}
		sb.append("]");
		return sb.toString();
	}

	private static Date parseDate(String s) {
		if (s == null || s.isBlank())
			return null;
		try {
			return java.sql.Date.valueOf(s);
		} catch (Exception e) {
			return null;
		}
	}


// public Page<Inspection> inspectionPagination(PageRequestData t) {

    

//     Pageable pageable = PageRequest.of(t.getPage(), t.getSize());
//     SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
   
  
//     try {
//     	  Date startDate = sdf.parse(t.getStartDate());
//     	    Date endDate   = sdf.parse(t.getEndDate());
    	    
//     	    String search  = t.getSearch()  != null ? t.getSearch().trim() : "";
//     	    String status  = isBlank(t.getStatus())  ? null : t.getStatus().trim();
    	   
    	   
         
    	 
//     	    User user = userRepository.findByEmail(SecurityUtil.getUserName());
//     	    String currentUserId = (user != null) ? user.getUserId() : "";

    	   
//     	    // if (Boolean.TRUE.equals(t.getDue())) {
//     	    // 	System.err.println("----"+search);
//     	    // 	 Page<Inspection> page = inspectionRepository.findWithFiltersAndSearchForUserDue(
//     	    // 	            search, startDate, endDate, currentUserId, pageable);

//     	    // 	    page.getContent().forEach(this::enrichInspection);
//     	    // 	    return page;
//     	    // }else {
//     	    // 	System.err.println(search);
//     	    // Page<Inspection> page = inspectionRepository.findWithFiltersAndSearchForUser(
//     	    //         search, status,  startDate, endDate, currentUserId, pageable);

//     	    // page.getContent().forEach(this::enrichInspection);
//     	    // return page;
//     	    // }
//         String email  = user.getEmail();
//         String userId = user.getUserId();

//         if (Boolean.TRUE.equals(t.getDue())) {
//             Page<Inspection> page = inspectionRepository.findWithFiltersAndSearchForUserDue(
//                     search, startDate, endDate, email, userId, pageable);
//             page.getContent().forEach(this::enrichInspection);
//             return page;
//         } else {
//             Page<Inspection> page = inspectionRepository.findWithFiltersAndSearchForUser(
//                     search, status, startDate, endDate, email, userId, pageable);
//             page.getContent().forEach(this::enrichInspection);
//             return page;
//         }
//     } catch (Exception e) {
//         logger.error("Date parsing error", e);
//     }
// 	return null;

  
// }



public Page<Inspection> inspectionPagination(PageRequestData t) {

    Pageable pageable = PageRequest.of(t.getPage(), t.getSize());

    try {
        if (isBlank(t.getStartDate()) || isBlank(t.getEndDate())) {
            throw new IllegalArgumentException("startDate and endDate are required");
        }

        LocalDate startLocal = LocalDate.parse(t.getStartDate());
        LocalDate endLocal   = LocalDate.parse(t.getEndDate());

        Date startDate = Date.from(startLocal.atStartOfDay(ZoneId.systemDefault()).toInstant());
        Date endDate   = Date.from(endLocal.atTime(23, 59, 59, 999_000_000)
                                           .atZone(ZoneId.systemDefault()).toInstant());
        // Date today = new Date();
        // Due = scheduledDate > today (start of day)
            Date today = Date.from(
                LocalDate.now()
                    .atStartOfDay(ZoneId.systemDefault())
                    .toInstant()
            );

        String search = t.getSearch() != null ? t.getSearch().trim() : "";
        String status = isBlank(t.getStatus()) ? null : t.getStatus().trim();
        String formId = isBlank(t.getFormId())  ? null : t.getFormId().trim();

        User user = userRepository.findByEmail(SecurityUtil.getUserName());
        if (user == null) return Page.empty(pageable);

        String email  = user.getEmail();
        String userId = user.getUserId();


        // Check if user is ADMIN or SuperAdmin
     

        Page<Inspection> page;

      if (user.getRoleName().equalsIgnoreCase("ADMIN") ||
    		     user.getRoleName().equalsIgnoreCase("SuperAdmin")) {
    if (Boolean.TRUE.equals(t.getDue())) {
        page = inspectionRepository.findAllDueForAdmin(search, formId, startDate, endDate, today, pageable);
    } else {
        page = inspectionRepository.findAllForAdmin(search, status, formId, startDate, endDate, pageable);
    }
} else {
	System.err.println("-----------------------");
	if(user.getRoleName().equalsIgnoreCase("Manager")) {
		if (Boolean.TRUE.equals(t.getDue())) {
	        page = inspectionRepository.findAllDueForManager(search, formId, startDate, endDate, today, email, userId, pageable);
	    } else {
	        page = inspectionRepository.findAllForManager(search, status, formId, startDate, endDate, email, userId, pageable);
	    }	
	}else {
    if (Boolean.TRUE.equals(t.getDue())) {
        page = inspectionRepository.findAllDueForUser(search, formId, startDate, endDate, today, email, userId, pageable);
    } else {
        page = inspectionRepository.findAllForUser(search, status, formId, startDate, endDate, email, userId, pageable);
    }
	}
}
        page.getContent().forEach(this::enrichInspection);
        return page;

    } catch (IllegalArgumentException e) {
        logger.error("Invalid request: {}", e.getMessage());
        throw e;
    } catch (Exception e) {
        logger.error("inspectionPagination error", e);
        throw new RuntimeException("Failed to fetch inspections", e);
    }
}




private boolean isBlank(String s) {
    return s == null || s.trim().isEmpty();
}

	public Result<Inspection> cancel(String inspectionId) {
    Result<Inspection> result = new Result<>();
    try {
        Optional<Inspection> opt = inspectionRepository.findById(inspectionId);
        if (opt.isEmpty()) {
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage(StringIteration.NOTFOUND);
            return result;
        }
        Inspection i = opt.get();

        if (!("SCHEDULED".equals(i.getStatus()) || 
              "IN_PROGRESS".equals(i.getStatus()) || 
              "OVERDUE".equals(i.getStatus()))) {
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage("Only SCHEDULED, IN_PROGRESS or OVERDUE inspections can be Cancelled");
            result.setData(i);
            return result;
        }

        i.setStatus("CANCELLED");
        CommonUtil.setModifiedOn(i);
        inspectionRepository.save(i);
//         Incident incident = incidentService.findById(i.getIncidentId());
//            if(incident != null){
//                incident.setStatus("CANCELLED");
//                incidentService.updateStatus(incident);
//            }
        result.setCode(StringIteration.SUCCESS_CODE);
		result.setMessage(StringIteration.UPDATEDSUCCESSFULLY); 
        result.setData(i);
    } catch (Exception e) {
        result.setCode(StringIteration.ERROR_CODE1);
        logger.error("", e);
    }
    return result;
}
	private List<String> extractSpareList(Object val) {
		if (val == null) return new ArrayList<>();
		if (val instanceof List) return (List<String>) val;
		if (val instanceof String && !((String) val).isBlank()) {
			String s = ((String) val).trim();
			if (s.startsWith("[")) {
				try {
					return new ObjectMapper().readValue(s, List.class);
				} catch (Exception ignored) {}
			}
			return List.of(s);
		}
		return new ArrayList<>();
	}


    private void enrichResponses(Inspection inspection, List<InspectionResponse> responses) {
        if (responses == null || responses.isEmpty()) {
            inspection.setResponses(List.of());
            return;
        }

        InspectionResponse first = responses.get(0);

    
        String rawServiceType = first.getServiceType();
        inspection.setServiceTypeId(rawServiceType);
        List<String> serviceTypeIds = (rawServiceType == null || rawServiceType.isBlank())
            ? List.of()
            : Arrays.asList(rawServiceType.split(","));
        inspection.setServiceTypes(enrichServiceTypeDetails(serviceTypeIds));

    
        String rawAvailableSpare = first.getAvailableSpare(); 

        if (rawAvailableSpare != null && !rawAvailableSpare.isBlank()) {
            List<SpareDetail> spareDetails = Arrays.stream(rawAvailableSpare.split(","))
                .map(entry -> {
                    String[] parts = entry.trim().split(":");
                    SpareDetail sd = new SpareDetail();
                    sd.setPartId(parts[0]);
                    sd.setQuantity(parts.length > 1 ? Integer.parseInt(parts[1]) : 1);
                    return sd;
                }).collect(Collectors.toList());

            enrichSpareDetails(spareDetails);

            inspection.setSpares(spareDetails);
            inspection.setAvailableSpare(spareDetails.stream()
                .map(s -> s.getPartId() + ":" + s.getQuantity())
                .collect(Collectors.toList()));
            inspection.setSpareId(spareDetails.stream()
                .map(SpareDetail::getPartId)
                .collect(Collectors.toList()));
            inspection.setSpareName(spareDetails.stream()
                .map(sd -> sd.getPartId() + ":" + sd.getPartName())
                .collect(Collectors.joining(",")));
        }

    
for (InspectionResponse response : responses) {
    if (response.getFileId() != null && !response.getFileId().isEmpty()) {
        List<FileResponse> filedataList = response.getFileId().stream()
            .map(fileId -> fileStorageService.getFileById(fileId))
            .filter(f -> f != null)
            .collect(Collectors.toList());
        response.setFiledata(filedataList.isEmpty() ? null : filedataList);
    }
}

        inspection.setResponses(responses);
    }



private String buildNotificationMessage(Inspection inspection) {
        return String.format(
            "New inspection created | ID: %s | Asset: %s | Inspector: %s | Date: %s | Status: %s",
            inspection.getInspectionId(),
            inspection.getAssetId(),
            inspection.getInspectorId(),
            inspection.getScheduledDate(),
            inspection.getStatus()
        );
    }

private void buildAndSaveResponse(
        String inspectionId, int index, String formItemId, Object value,
        Boolean passFail, String reason, List<String> fileIds, List<String> urlList,
        List<Map<String, Object>> spares, List<String> serviceTypeIds, String formId) {

    InspectionResponse r = new InspectionResponse();
    r.setResponseId("RES-" + System.currentTimeMillis() + "-" + (index + 1));
    r.setInspectionId(inspectionId);
    r.setFormItemId(formItemId);
    r.setValue(value);
    if (passFail != null) r.setPassFail(passFail);
    r.setReason(reason);

    r.setSpareDetails(spares != null ? spares : List.of());
    r.setServiceTypeList(serviceTypeIds != null ? serviceTypeIds : List.of()); 

    if (spares != null && !spares.isEmpty()) {
        String spareStr = spares.stream()
            .map(s -> s.get("partId") + ":" + s.get("quantity"))
            .collect(Collectors.joining(","));
        r.setAvailableSpare(spareStr);                           
    }
    if (serviceTypeIds != null && !serviceTypeIds.isEmpty()) {
        r.setServiceType(String.join(",", serviceTypeIds));       
    }

    List<String> urls = new ArrayList<>();
    if (fileIds != null && !fileIds.isEmpty())       urls = fileIds;
    else if (urlList != null && !urlList.isEmpty())  urls = urlList;
    else if (value instanceof String s) {
        String t = s.trim();
        if (t.startsWith("[") || t.startsWith("http")) urls = extractUrlList(value);
    } else if (value instanceof List) {
        urls = extractUrlList(value);
    }

    String firstUrl = urls.isEmpty() ? null : urls.get(0);
    if (!urls.isEmpty()) r.setValue(urlListToJson(urls));
    r.setUrl(urls);
    r.setFileId(urls);
    r.setPhotoUrl(firstUrl);
    r.setFormId(formId);
    responseRepository.save(r);
}

private List<SpareDetail> enrichSpareDetails(List<SpareDetail> spares) {
    if (spares == null || spares.isEmpty()) return List.of();

    List<String> ids = spares.stream()
        .map(SpareDetail::getPartId)
        .collect(Collectors.toList());

    Map<String, String> nameMap = spareRepository.findAllBySpareIdIn(ids)
        .stream()
        .collect(Collectors.toMap(Spare::getSpareId, Spare::getPartName));

    spares.forEach(sd -> sd.setPartName(nameMap.getOrDefault(sd.getPartId(), "")));
    return spares;
}


private List<ServiceTypeDetail> enrichServiceTypeDetails(List<String> serviceTypeIds) {
    if (serviceTypeIds == null || serviceTypeIds.isEmpty()) return List.of();

    Map<String, String> nameMap = vendorServiceTypeRepository
        .findAllByServiceTypeIdIn(serviceTypeIds)
        .stream()
        .collect(Collectors.toMap(
            VendorServiceType::getServiceTypeId,
            VendorServiceType::getServiceType    
        ));

    return serviceTypeIds.stream()
        .map(id -> new ServiceTypeDetail(id, nameMap.getOrDefault(id, "")))
        .collect(Collectors.toList());
}


public Result<Incident> findByInspectionId(String inspectionId) {
    Result<Incident> result = new Result<>();
    
//    Optional<Incident> incident = incidentRepository.findByInspectionId(inspectionId);
//    
//    if (incident.isPresent()) {
//        result.setCode(StringIteration.SUCCESS_CODE);
//        result.setMessage(StringIteration.SUCCESS);
//        result.setData(incident.get());
//    } else {
//        result.setCode(StringIteration.ERROR_CODE1);
//        result.setMessage("No incident found for inspectionId: " + inspectionId);
//        result.setData(null);
//    }
    return result;
}

public Result<List<Inspection>> createInspectionsFromIncident(
        CreateInspectionFromIncidentRequest request) {

    Result<List<Inspection>> result = new Result<>();
    try {
       
          if (request.getFormIds() == null || request.getFormIds().isEmpty()) {
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage("Cannot create inspection: formIds must not be empty. At least one form is required.");
            return result;
        }

        List<String> invalidFormIds = new ArrayList<>();
        for (String formId : request.getFormIds()) {
            if (formId == null || formId.trim().isEmpty()) {
                result.setCode(StringIteration.ERROR_CODE1);
                result.setMessage("Cannot create inspection: formIds contains a null or blank entry.");
                return result;
            }
            if (!formRepository.existsById(formId)) {
                invalidFormIds.add(formId);
            }
        }
        if (request.getFormIds() == null || request.getFormIds().isEmpty()) {
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage("formIds must not be empty");
            return result;
        }
        Incident incident = incidentRepository.findById(request.getIncidentId())
                .orElseThrow(() -> new RuntimeException(
                        "Incident not found: " + request.getIncidentId()));

        
        List<Inspection> createdInspections = new ArrayList<>();

        Inspection inspection = new Inspection();

       
        inspection.setInspectionId(generateUniqueInspectionId());

        inspection.setFormIds(request.getFormIds());
        inspection.setAssetId(incident.getAssetId());
        inspection.setStatus("SCHEDULED");
        inspection.setScheduledDate(new Date());
        inspection.setScheduled(false);
        inspection.setIncidentId(incident.getIncidentId());
        inspection.setInspectorId(incident.getAssignTo());
        inspection.setAuditId(incident.getIncidentId());
	  
        CommonUtil.setCreatedOn(inspection);

        createdInspections.add(inspectionRepository.save(inspection));
    
      

        result.setCode(StringIteration.SUCCESS_CODE);
        result.setMessage("Inspections created successfully");
        result.setData(createdInspections);

    } catch (Exception e) {
        result.setCode(StringIteration.ERROR_CODE1);
        result.setMessage(e.getMessage());
        logger.error(" ", e);
    }
    return result;
}

public IncidentWiseInspections getInspection(PageRequestData t) {
    try {
    	IncidentWiseInspections response = new IncidentWiseInspections();
    	Optional<Incident> optional=  incidentRepository.findById(t.getIncidentId());
    	if(optional.isPresent()) {
    		Incident i=optional.get();
    		  if (i.getAssetId() != null) {
                  assetRepository.findById(i.getAssetId())
                          .ifPresent(a -> i.setAssetName(a.getAssetName()));
              }
              if (i.getAssignTo() != null) {
                  userRepository.findById(i.getAssignTo())
                          .ifPresent(u -> i.setAssignedName(u.getFirstName() + " " + u.getLastName()));
              }
             
             InspectionSchedule insSchedule =  inspectionScheduleService.findByIncidentId(i.getIncidentId());
              if(insSchedule != null) {
            	  i.setCronExpression(insSchedule.getCronExpression());  
              }
              if(!i.getFormIds().isEmpty()) {
            	  i.setFormData(formRepository.getIncidentForms(i.getFormIds()));
              } 
              List<Inspection> inspectionList = inspectionRepository.findByIncidentId(i.getIncidentId());
              if(!inspectionList.isEmpty()) {
            	  i.setInspectionStatus(inspectionList.get(0).getStatus());  
              }
              
              response.setIncident(i);
              Pageable pageable = PageRequest.of(t.getPage(), t.getSize());

              Page<Inspection> inspectionData =
                      inspectionRepository.findByIncidentPage(
                              t.getIncidentId(),
                              pageable);

              response.setInspectionData(inspectionData);
              
    	}
      
       
    
        return response;
    } catch (Exception e) {
        logger.error(StringIteration.SPACE, e);
    }
    return null;
}

public InspectionReportResponse getInspectionReport(InspectionReportRequest req) {

    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
    Date startDate;
    Date endDate;
    try {
        startDate = sdf.parse(req.getStartDate());
        endDate   = sdf.parse(req.getEndDate());
        Calendar cal = Calendar.getInstance();
        cal.setTime(endDate);
        cal.set(Calendar.HOUR_OF_DAY, 23);
        cal.set(Calendar.MINUTE,      59);
        cal.set(Calendar.SECOND,      59);
        cal.set(Calendar.MILLISECOND, 999);
        endDate = cal.getTime();
    } catch (ParseException e) {
        logger.error("Date parse error in getInspectionReport", e);
        return new InspectionReportResponse(
            new InspectionCompletionSummary(0, 0),
            Collections.emptyMap(),
            Collections.emptyList(),
            Collections.emptyList()
        );
    }

    String unit = mapFrequencyToUnit(req.getFrequency());

    User user = userRepository.findByEmail(SecurityUtil.getUserName());
    if (user == null) return new InspectionReportResponse(
        new InspectionCompletionSummary(0, 0),
        Collections.emptyMap(),
        Collections.emptyList(),
        Collections.emptyList()
    );

    String roleName = user.getRoleName();
    String userId    = user.getUserId();
    String email     = user.getEmail();

    List<StatusCount> statusCounts;
    List<InspectionReportRow> rows;
    List<Inspection> recentInspections;
    long completed;

    if (roleName.equalsIgnoreCase("ADMIN") || roleName.equalsIgnoreCase("SuperAdmin")) {
        statusCounts       = inspectionRepository.countStatusForAdmin(startDate, endDate);
        rows                = inspectionRepository.getReportForAdmin(unit, startDate, endDate);
        completed           = inspectionRepository.countCompletedForAdmin(startDate, endDate);
        recentInspections   = inspectionRepository.findRecentForAdmin();
    } else if (roleName.equalsIgnoreCase("Manager")) {
        statusCounts       = inspectionRepository.countStatusForManager(startDate, endDate, email, userId);
        rows                = inspectionRepository.getReportForManager(unit, startDate, endDate, email, userId);
        completed           = inspectionRepository.countCompletedForManager(startDate, endDate, email, userId);
        recentInspections   = inspectionRepository.findRecentForManager(email, userId);
    } else {
        statusCounts       = inspectionRepository.countStatusForUser(startDate, endDate, email, userId);
        rows                = inspectionRepository.getReportForUser(unit, startDate, endDate, email, userId);
        completed           = inspectionRepository.countCompletedForUser(startDate, endDate, email, userId);
        recentInspections   = inspectionRepository.findRecentForUser(email, userId);
    }

    Map<String, Long> statusSummary = new LinkedHashMap<>();
    statusSummary.put("SUBMITTED", 0L);
    statusSummary.put("SCHEDULED", 0L);
    statusSummary.put("IN_PROGRESS", 0L);
    statusSummary.put("COMPLETED", 0L);
    statusSummary.put("CANCELLED", 0L);

    long totalInRange = 0L;
    for (StatusCount sc : statusCounts) {
        String status = sc.getStatus() != null ? sc.getStatus().toUpperCase() : "UNKNOWN";
        long   count  = sc.getCount();
        statusSummary.merge(status, count, Long::sum);
        totalInRange += count;
    }

    List<InspectionReportItem> reportData = rows.stream()
        .map(r -> new InspectionReportItem(
            formatPeriod(r.getPeriod(), req.getFrequency()),
            r.getCount()))
        .collect(Collectors.toList());

    List<RecentInspectionItem> recentData = recentInspections.stream()
        .map(i -> new RecentInspectionItem(
            i.getInspectionId(),
            i.getAssetId(),
            i.getStatus(),
            i.getScheduledDate(),
            i.getCompletedDate(),
            i.getCreatedOn()))
        .collect(Collectors.toList());

    return new InspectionReportResponse(
        new InspectionCompletionSummary(totalInRange, completed),
        statusSummary,
        reportData,
        recentData
    );
}

private String formatPeriod(Date period, String frequency) {
    String pattern;
    switch (frequency == null ? "" : frequency.trim().toLowerCase()) {
        case "weekly":  pattern = "yyyy-'W'ww"; break;
        case "monthly": pattern = "yyyy-MM";    break;
        case "yearly":  pattern = "yyyy";       break;
        default:        pattern = "yyyy-MM-dd"; break;
    }
    return new SimpleDateFormat(pattern).format(period);
}

private String mapFrequencyToUnit(String frequency) {
    if (frequency == null) return "day";
    switch (frequency.trim().toLowerCase()) {
        case "weekly":  return "week";
        case "monthly": return "month";
        case "yearly":  return "year";
        default:        return "day";
    }
}

public InspectionReportResponse getInspectionDashboard() {

    User user = userRepository.findByEmail(SecurityUtil.getUserName());
    if (user == null) {
        InspectionReportResponse empty = new InspectionReportResponse(
            new InspectionCompletionSummary(0, 0),
            Collections.emptyMap(),
            Collections.emptyList(),
            Collections.emptyList()
        );
        empty.setTypeSummary(Collections.emptyMap());
        return empty;
    }

    String roleName = user.getRoleName();
    String userId    = user.getUserId();
    String email     = user.getEmail();

    List<StatusCount> statusCounts;
    List<TypeCount>   typeCounts;
    List<Inspection>  recentInspections;
    long completed;

    if (roleName.equalsIgnoreCase("ADMIN") || roleName.equalsIgnoreCase("SuperAdmin")) {
        statusCounts       = inspectionRepository.countStatusForAdminAllTime();
        typeCounts          = inspectionRepository.countTypeForAdminAllTime();
        completed           = inspectionRepository.countCompletedForAdminAllTime();
        recentInspections   = inspectionRepository.findRecentForAdmin();
    } else if (roleName.equalsIgnoreCase("Manager")) {
        statusCounts       = inspectionRepository.countStatusForManagerAllTime(email, userId);
        typeCounts          = inspectionRepository.countTypeForManagerAllTime(email, userId);
        completed           = inspectionRepository.countCompletedForManagerAllTime(email, userId);
        recentInspections   = inspectionRepository.findRecentForManager(email, userId);
    } else {
        statusCounts       = inspectionRepository.countStatusForUserAllTime(email, userId);
        typeCounts          = inspectionRepository.countTypeForUserAllTime(email, userId);
        completed           = inspectionRepository.countCompletedForUserAllTime(email, userId);
        recentInspections   = inspectionRepository.findRecentForUser(email, userId);
    }

    Map<String, Long> statusSummary = new LinkedHashMap<>();
    statusSummary.put("SUBMITTED", 0L);
    statusSummary.put("SCHEDULED", 0L);
    statusSummary.put("IN_PROGRESS", 0L);
    statusSummary.put("COMPLETED", 0L);
    statusSummary.put("CANCELLED", 0L);

    long totalCount = 0L;
    for (StatusCount sc : statusCounts) {
        String status = sc.getStatus() != null ? sc.getStatus().toUpperCase() : "UNKNOWN";
        long   count  = sc.getCount();
        statusSummary.merge(status, count, Long::sum);
        totalCount += count;
    }

    Map<String, Long> typeSummary = new LinkedHashMap<>();
    typeSummary.put("scheduled", 0L);
    typeSummary.put("nonScheduled", 0L);

    for (TypeCount tc : typeCounts) {
        boolean isScheduled = Boolean.TRUE.equals(tc.getScheduled());
        typeSummary.merge(isScheduled ? "scheduled" : "nonScheduled", tc.getCount(), Long::sum);
    }

    List<RecentInspectionItem> recentData = recentInspections.stream()
        .map(i -> new RecentInspectionItem(
            i.getInspectionId(),
            i.getAssetId(),
            i.getStatus(),
            i.getScheduledDate(),
            i.getCompletedDate(),
            i.getCreatedOn()))
        .collect(Collectors.toList());

    InspectionReportResponse response = new InspectionReportResponse(
        new InspectionCompletionSummary(totalCount, completed),
        statusSummary,
        Collections.emptyList(),
        recentData
    );
    response.setTypeSummary(typeSummary);
    return response;
}


public List<Inspection> getInspectionsByAssetId(String assetId) {
    try {
        return inspectionRepository.findByAssetId(assetId);
    } catch (Exception e) {
        logger.error(StringIteration.SPACE, e);
    }
    return null;
}
}
