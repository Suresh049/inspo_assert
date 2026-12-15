package com.inspoworks.ats.api.service;

import java.io.StringWriter;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Map;
import java.util.stream.Collectors;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.velocity.VelocityContext;
import org.apache.velocity.app.Velocity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.service.NotificationService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.base.util.ConfigUtil;
import com.inspoworks.ats.api.dto.IncidentPageResponse;

import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.dto.RecentIncidentItem;
import com.inspoworks.ats.api.masters.model.IncidentCount;
import com.inspoworks.ats.api.masters.model.IncidentImage;
import com.inspoworks.ats.api.masters.model.IncidentQuery;
import com.inspoworks.ats.api.masters.model.IncidentReportItem;
import com.inspoworks.ats.api.masters.model.IncidentReportResponse;
import com.inspoworks.ats.api.masters.model.IncidentTypeSummary;
import com.inspoworks.ats.api.masters.model.Inspection;
import com.inspoworks.ats.api.masters.model.InspectionSchedule;
import com.inspoworks.ats.api.masters.model.Spare;
import com.inspoworks.ats.api.masters.repository.IncidentQueryRepository;
import com.inspoworks.ats.api.masters.repository.InspectionFormRepository;
import com.inspoworks.ats.api.masters.repository.InspectionRepository;
import com.inspoworks.ats.api.masters.service.InspectionScheduleService;
import com.inspoworks.ats.api.model.Asset;
import com.inspoworks.ats.api.model.File;
import com.inspoworks.ats.api.model.FileResponse;
import com.inspoworks.ats.api.model.Incident;
import com.inspoworks.ats.api.model.StatusCount;
import com.inspoworks.ats.api.repository.AssetRepository;
import com.inspoworks.ats.api.repository.IncidentRepository;
import com.inspoworks.ats.api.security.model.EmailTemplate;
import com.inspoworks.ats.api.security.model.NotificationTemplate;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.service.EmailService;
import com.inspoworks.ats.api.security.service.EmailTemplateService;
import com.inspoworks.ats.api.security.service.NotificationTemplateService;
import com.inspoworks.ats.api.security.util.SecurityUtil;
import com.inspoworks.ats.api.websockect.WebSocketNotificationService;
import com.inspoworks.ats.api.masters.model.VendorService;
import com.inspoworks.ats.api.masters.repository.SpareRepository;
import com.inspoworks.ats.api.masters.repository.VendorServiceRepository;
import java.util.Calendar; 

import jakarta.transaction.Transactional;
import java.util.Collections;
@Component
public class IncidentService implements BaseService<Incident, String> {

    private Logger logger = LogManager.getLogger(IncidentService.class);

    @Autowired
    IncidentRepository repository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EmailTemplateService emailTemplateService;

    @Autowired
    private EmailService emailService;

    @Autowired
    private NotificationTemplateService notificationTemplateService;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private IncidentQueryRepository incidentQueryRepository;

    @Autowired
    private FileStorageService fileService;

    @Autowired
    private AssetRepository assetRepository;
    
    @Autowired
	private InspectionFormRepository inspectionFormRepository;

   @Autowired
   private SpareRepository spareRepository;
//
//    @Autowired
//    private VendorServiceTypeRepository vendorServiceTypeRepository;

    @Autowired
    private InspectionScheduleService inspectionScheduleService;
    
    @Autowired
    private InspectionFormRepository formRepository;
    
    @Autowired
    private InspectionRepository inspectionRepository;
    
    @Autowired
	private WebSocketNotificationService webSocketNotificationService;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

      @Autowired
    private VendorServiceRepository vendorServiceRepository;

    // ── findAll ───────────────────────────────────────────────────────────────

    // @Override
    // public List<Incident> findAll() {
    //     try {
    //         User u = userRepository.findByEmail(SecurityUtil.getUserName());
    //         if (u != null) {
    //             return repository.findAll().stream()
    //                     .sorted(Comparator.comparing(Incident::getCreatedOn, Comparator.reverseOrder()))
    //                     .collect(Collectors.toList());
    //         }
    //     } catch (Exception e) {
    //         logger.error(StringIteration.SPACE, e);
    //     }
    //     return new ArrayList<>();
    // }
@Override
public List<Incident> findAll() {
    try {
        User u = userRepository.findByEmail(SecurityUtil.getUserName());
        if (u != null) {
            String roleName = u.getRoleName();
            boolean isAdmin = "ADMIN".equalsIgnoreCase(roleName)
                           || "SuperAdmin".equalsIgnoreCase(roleName);

            if (isAdmin) {
                return repository.findAll().stream()
                        .sorted(Comparator.comparing(Incident::getCreatedOn, Comparator.reverseOrder()))
                        .collect(Collectors.toList());
            } else {
             
                String userId = u.getUserId();
                String userEmail = u.getEmail();
                return repository.findAll().stream()
                        .filter(i -> userId.equals(i.getCreatedBy()) 
                                  || userEmail.equals(i.getCreatedBy())  
                                  || userId.equals(i.getAssignTo()))  
                        .sorted(Comparator.comparing(Incident::getCreatedOn, Comparator.reverseOrder()))
                        .collect(Collectors.toList());
            }
        }
    } catch (Exception e) {
        logger.error(StringIteration.SPACE, e);
    }
    return new ArrayList<>();
}
    // ── findById ──────────────────────────────────────────────────────────────

    @Transactional
    @Override
    public Incident findById(String id) {
        try {
        	Optional<Incident> optional=  repository.findById(id);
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
                  i.setScheduleDetails(inspectionScheduleService.findByIncidentId(i.getIncidentId()));
                  if(i.getScheduleDetails() != null) {
                	  i.setCronExpression(i.getScheduleDetails().getCronExpression());  
                  }
                  if(!i.getFormIds().isEmpty()) {
                	  i.setFormData(formRepository.getIncidentForms(i.getFormIds()));
                  } 
                  List<Inspection> inspectionList = inspectionRepository.findByIncidentId(i.getIncidentId());
                  if(!inspectionList.isEmpty()) {
                	  i.setInspectionStatus(inspectionList.get(0).getStatus());
                	  i.setInspectionData(inspectionList.get(0));
                  }
                  populateFilesFromImages(i);

                  return i;
        	}



            return null;
        } catch (Exception e) {
            logger.error(StringIteration.SPACE, e);
        }
        return null;
    }

    /** Maps the persisted images relation onto the transient `files` field the frontend reads to display existing attachments. */
    private void populateFilesFromImages(Incident i) {
        if (i.getImages() != null && !i.getImages().isEmpty()) {
            i.setFiles(i.getImages().stream()
                    .map(img -> {
                        FileResponse fr = new FileResponse(img.getFileName(), img.getFileUrl());
                        fr.setFileId(img.getFileId());
                        return fr;
                    })
                    .collect(Collectors.toList()));
        }
    }

    // ── create ────────────────────────────────────────────────────────────────

    @Override
    public Result<Incident> create(Incident t) {
        Result<Incident> result = new Result<>();
        try {
            User user = userRepository.findByEmail(SecurityUtil.getUserName());
            if (user != null) {
                t.setIncidentId(CommonUtil.getID());
                t.setStatus(Constants.NEW);
                CommonUtil.setCreatedOn(t);
                Incident c = repository.save(t);
                incidentReceived(t);
                incidentReceivedNotify(t);
                result.setCode(StringIteration.SUCCESS_CODE);
                result.setMessage(StringIteration.CREATEDSUCCESSFULLY);
                result.setData(c);
                return result;
            }
        } catch (Exception e) {
            logger.error(StringIteration.SPACE, e);
        }
        return null;
    }
    
    public Incident scheduleCreate(Incident t) {
       
        try {
          
                t.setIncidentId(CommonUtil.getID());
                t.setStatus(Constants.NEW);
                t.setCreatedOn(new Date());
                Incident c = repository.save(t);
                incidentReceived(t);
                incidentReceivedNotify(t);
                String assetName =null;
				Optional<Asset> asset = assetRepository.findById(c.getAssetId());
				if (asset.isPresent()) {
					assetName = asset.get().getAssetName();
				}
                webSocketNotificationService.notifyInspection("INCIDENT_CREATED",
						"New incident created for asset: " + assetName + "Inspection Type: " + c.getIncidentType() + " | Date: " + new Date(),
						c.getAssignTo(), c.getAssetId(), c.getIncidentId(),
						c.getCreatedBy());
                return c;
            
        } catch (Exception e) {
            logger.error(StringIteration.SPACE, e);
        }
        return null;
    }

    // ── update ────────────────────────────────────────────────────────────────

    @Override
    public Result<Incident> update(Incident t) {
        Result<Incident> result = new Result<>();
        try {
            Optional<Incident> existing = repository.findById(t.getIncidentId());
            if (existing.isPresent()) {
                Incident inc = existing.get();

                CommonUtil.setModifiedOn(inc);
                inc.setAssignTo(t.getAssignTo());
                inc.setStatus(t.getStatus());
                inc.setPriority(t.getPriority());
                inc.setIssue(t.getIssue());
                inc.setNote(t.getNote());
                inc.setCronExpression(t.getCronExpression());
                if (t.getFiles() != null) {
                    List<IncidentImage> imageList = t.getFiles().stream()
                            .map(fr -> {
                                IncidentImage image = new IncidentImage();
                                image.setFileId(fr.getFileId());
                                image.setFileName(fr.getName());
                                image.setFileUrl(fr.getUrl());
                                image.setIncident(inc.getIncidentId());
                                return image;
                            })
                            .collect(Collectors.toList());
                    inc.getImages().clear();
                    inc.getImages().addAll(imageList);
                }
            if ("Closed".equalsIgnoreCase(t.getStatus())) {
                List<Inspection> inspections = inspectionRepository.findByIncidentId(t.getIncidentId());

                if (!inspections.isEmpty()) {
                    boolean allCompleted = inspections.stream()
                            .allMatch(i -> "COMPLETED".equalsIgnoreCase(i.getStatus()));

                    if (!allCompleted) {
                        result.setCode(StringIteration.ERROR_CODE1);
                        result.setMessage("All inspections must be COMPLETED before closing the incident.");
                        result.setData(inc);
                        return result;
                    }
                } else {
                    result.setCode(StringIteration.ERROR_CODE1);
                    result.setMessage("No inspection found for this incident. Please complete the inspection before closing.");
                    result.setData(inc);
                    return result;
                }
            }
                User user = userRepository.findByEmail(SecurityUtil.getUserName());
                if(user != null) {
                if ("TECHNICIAN".equalsIgnoreCase(user.getRoleName())) {
                    if ("Closed".equalsIgnoreCase(t.getStatus())) {

                        List<Inspection> inspections = inspectionRepository.findByIncidentId(t.getIncidentId());

                        if (inspections.isEmpty()) {
                            result.setCode(StringIteration.ERROR_CODE1);
                            result.setMessage("No inspection found. Please complete the inspection before closing the incident.");
                            result.setData(inc);
                            return result;
                        }

                        boolean allCompleted = inspections.stream()
                                .allMatch(i -> "COMPLETED".equalsIgnoreCase(i.getStatus()));

                        if (!allCompleted) {
                            result.setCode(StringIteration.ERROR_CODE1);
                            result.setMessage("Inspection must be COMPLETED before closing the incident.");
                            result.setData(inc);
                            return result;
                        }
                    }
                }
                }
                repository.save(inc);
                if("SCHEDULED".equalsIgnoreCase(inc.getIncidentType())) {
                	List<InspectionSchedule> list=inspectionScheduleService.findByAssetIdAndInspectorId(inc.getAssetId(),inc.getAssignTo());
                	if(!list.isEmpty()) {
                		InspectionSchedule schedule=list.get(0);
                		schedule.setCronExpression(t.getCronExpression());
                		inspectionScheduleService.updateCron(schedule);
                	}
                }
                result.setCode(StringIteration.SUCCESS_CODE);
                result.setMessage(StringIteration.SUCCESSFULLYUPDATED);
                result.setData(inc);
            } else { 
                result.setCode(StringIteration.ERROR_CODE1);
                result.setMessage(StringIteration.NOTEXISTS);
            }
        } catch (Exception e) {
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage(e.getMessage());
            logger.error(StringIteration.SPACE, e);
        }
        return result;
    }

    // ── delete ────────────────────────────────────────────────────────────────

    @Override
    public Result<Incident> delete(String id) {
        Result<Incident> result = new Result<>();
        try {
            Optional<Incident> tr = repository.findById(id);
            if (tr.isPresent()) {
                Incident incident = tr.get();
                String currentStatus = incident.getStatus();
                if (!"NEW".equalsIgnoreCase(currentStatus) && !"cancelled".equalsIgnoreCase(currentStatus)) {
                    result.setCode(StringIteration.ERROR_CODE1);
                    result.setMessage("Only 'New' or 'Cancelled' incidents can be deleted");
                    result.setData(incident);
                    return result;
                }
                incident.setStatus("DELETE");
                repository.save(incident);
                if("SCHEDULED".equalsIgnoreCase(incident.getIncidentType())) {
                inspectionScheduleService.deleteByIncidentId(id);
                }
                result.setCode(StringIteration.SUCCESS_CODE);
                result.setMessage("Incident Deactivated Successfully");
                result.setData(incident);
            } else {
                result.setCode(StringIteration.ERROR_CODE1);
                result.setMessage("Incident Not Found");
            }
        } catch (Exception e) {
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage(e.getMessage());
            logger.error(StringIteration.SPACE, e);
        }
        return result;
    }

    // ── createTickets (with file upload + schedule) ───────────────────────────

    public Result<Incident> createTickets(Incident t, List<MultipartFile> files) {
       
        Result<Incident> result = new Result<>();
        try {
            User user = userRepository.findByEmail(SecurityUtil.getUserName());
            if (user != null) {
                CommonUtil.setCreatedOn(t);
                t.setIncidentId(CommonUtil.getID());
                t.setStatus(Constants.NEW);
            //     List<Incident> scheduledAsset = repository.findByAssetIncidentType(t.getAssetId(),t.getIncidentType());
            //     if(!scheduledAsset.isEmpty()) {
                	
                
            // if ("SCHEDULED".equalsIgnoreCase(t.getIncidentType())) {
            //     if (t.getAssetId() != null) {
                    
            //         if (!scheduledAsset.isEmpty()) {
                     
            //                 result.setCode(StringIteration.ERROR_CODE2);
            //                 result.setMessage("Scheduled incident not allowed. Asset '" + t.getAssetId()
            //                         + "' must be INACTIVE to create a SCHEDULED incident. Current status: " + scheduledAsset.get(0).getStatus());
            //                 return result;
                        
            //         } 
            //     }
            // }else {
            //        System.err.println(t.getIncidentType() +"/"+ scheduledAsset.get(0).getStatus());
            //     result.setCode(StringIteration.ERROR_CODE2);
            //     result.setMessage("Non-scheduled incident not allowed. Asset '" + t.getAssetId()
            //             + "' already has an active (non-closed) incident. "
            //             + "Please close the existing incident before creating a new one.");
            //     return result;
            
            // }
            // }
                List<Incident> sameTypeActiveIncidents = repository.findByAssetIncidentTypeAndCreatedBy(
                                        t.getAssetId(), t.getIncidentType(),t.getCreatedBy());

                                if (!sameTypeActiveIncidents.isEmpty()) {
                                	
                                    result.setCode(StringIteration.ERROR_CODE2);
                                    result.setMessage("An active '" + t.getIncidentType() + "' incident already exists "
                                            + "for asset '" + t.getAssetId() + "'. "
                                            + "Please close the existing incident before creating a new one.");
                                    return result;
                 }

                Incident c = repository.save(t);
                
               
                // Create inspection schedule if frequency is set (PREVENTIVE incident)
                if (t.getCronExpression() != null && !t.getCronExpression().isBlank()) {
                    InspectionSchedule schedule = new InspectionSchedule();
                    SimpleDateFormat sdf =new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                    schedule.setStartDate(sdf.parse(c.getStartDate()));
                    schedule.setAssetIds(Arrays.asList(c.getAssetId()));
                    schedule.setIncidentId(c.getIncidentId());
                    schedule.setFormId(c.getFormIds().toString());
                    schedule.setInspectorId(c.getAssignTo());
                    schedule.setCronExpression(t.getCronExpression());
                    inspectionScheduleService.create(schedule);
                }

                // File uploads
                List<IncidentImage> imageList = new ArrayList<>();
                if (files != null && !files.isEmpty()) {
                    for (MultipartFile multipartFile : files) {
                        String key = c.getIncidentId() + "-" + CommonUtil.getID();
                        File file = fileService.fileUpload(multipartFile, key, null);
                        if (file != null) {
                            IncidentImage image = new IncidentImage();
                            image.setFileId(file.getFileId());
                            image.setFileName(file.getFileName());
                            image.setFileUrl(file.getUrl());
                            image.setIncident(c.getIncidentId());
                            imageList.add(image);
                        }
                    }
                }
                // Attachments the client pre-uploaded via files/multi/upload and passed as metadata
                if (t.getFiles() != null && !t.getFiles().isEmpty()) {
                    for (FileResponse fr : t.getFiles()) {
                        IncidentImage image = new IncidentImage();
                        image.setFileId(fr.getFileId());
                        image.setFileName(fr.getName());
                        image.setFileUrl(fr.getUrl());
                        image.setIncident(c.getIncidentId());
                        imageList.add(image);
                    }
                }
                if (!imageList.isEmpty()) {
                    c.getImages().clear();
                    c.getImages().addAll(imageList);
                    c = repository.save(c);
                }
              
               String assetName =null;
				Optional<Asset> asset = assetRepository.findById(c.getAssetId());
				if (asset.isPresent()) {
					assetName = asset.get().getAssetName();
				}
				webSocketNotificationService.notifyInspection("INCIDENT_CREATED",
						"New incident created for asset: " + assetName + "Inspection Type: " + c.getIncidentType() + " | Date: " + new Date(),
						c.getAssignTo(), c.getAssetId(), c.getIncidentId(),
						c.getCreatedBy());
                incidentReceived(t);
                incidentReceivedNotify(t);
                result.setCode(StringIteration.SUCCESS_CODE);
                result.setMessage(StringIteration.CREATEDSUCCESSFULLY);
                result.setData(c);
                return result;
            }
        } catch (Exception e) {
            logger.error(StringIteration.SPACE, e);
            e.getStackTrace();
        }
        return null;
    }

    // ── pagination ────────────────────────────────────────────────────────────

//     public Page<Incident> incidentPagination(PageRequestData t) {
//         Pageable pageable = PageRequest.of(t.getPage(), t.getSize());
//         SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");

//         Date startDate = null;
//         Date endDate   = null;
//         try {
//             startDate = sdf.parse(t.getStartDate());
//             endDate   = sdf.parse(t.getEndDate());
//         } catch (ParseException e) {
//             logger.error("Date parse error in incidentPagination", e);
//         }

//         String search = t.getSearch() != null ? t.getSearch().trim() : "";
//         String status = isBlank(t.getStatus()) ? null : t.getStatus().trim();

//         // User user = userRepository.findByEmail(SecurityUtil.getUserName());
//         // if (user == null) return null;
//         User user = userRepository.findByEmail(SecurityUtil.getUserName());
//         if (user == null) return null;

//         String currentUserEmail  = user.getEmail();
//         String currentUserId     = user.getUserId();

//         Page<Incident> pageData;

//         // FIX 2: was swapped — TECHNICIAN called manager query and vice versa.
//         // TECHNICIAN → sees incidents assigned to them → findByTechnicianSearchDataAndStatus
//         // MANAGER    → sees incidents they created     → findByManagerSearchDataAndStatus
//         if ("TECHNICIAN".equalsIgnoreCase(user.getRoleName())) {
//             pageData = repository.findByTechnicianSearchDataAndStatus(
//                     startDate, endDate, search, status, user.getUserId(), pageable);
//         } else {
//             pageData = repository.findByManagerSearchDataAndStatus(
//                     startDate, endDate, search, status, user.getEmail(), pageable);
//         }

//         // FIX 3: asset + assigned name enrichment is already handled by the
//         // LEFT JOIN inside the query, but we still set transient display fields
//         // here because @Transient fields are not populated by JPQL SELECTs.
      
//  if (pageData != null && !pageData.getContent().isEmpty()) {

       
//         List<Incident> visibleIncidents = pageData.getContent().stream()
//                 .filter(i -> {
                  
//                     boolean isCreator = (currentUserEmail != null && currentUserEmail.equalsIgnoreCase(i.getCreatedBy()))
//                                      || (currentUserId   != null && currentUserId.equalsIgnoreCase(i.getCreatedBy()));

                   
//                     boolean isAssignee = (currentUserId  != null && currentUserId.equalsIgnoreCase(i.getAssignTo()))
//                                       || (currentUserEmail != null && currentUserEmail.equalsIgnoreCase(i.getAssignTo()));

//                     return isCreator || isAssignee;
//                 })
//                 .collect(Collectors.toList());

    
//         visibleIncidents.forEach(i -> {
//             if (i.getAssetId() != null) {
//                 assetRepository.findById(i.getAssetId())
//                         .ifPresent(a -> i.setAssetName(a.getAssetName()));
//             }
//             if (i.getAssignTo() != null) {
//                 userRepository.findById(i.getAssignTo())
//                         .ifPresent(u -> i.setAssignedName(u.getFirstName() + " " + u.getLastName()));
//             }
//             List<InspectionSchedule> schedule=   inspectionScheduleService.findByAssetId(i.getAssetId());
//             if(!schedule.isEmpty()) {
//             	 i.setScheduleDetails(schedule.get(0));
//                  if(i.getScheduleDetails() != null) {
//                  	i.setCronExpression(i.getScheduleDetails().getCronExpression());
//                  }	
//             }
           
            
//             List<Inspection> inspectionList = inspectionRepository.findByIncidentId(i.getIncidentId());
//             if (!inspectionList.isEmpty()) {
//                 i.setInspectionStatus(inspectionList.get(0).getStatus());
//                 i.setInspectionData(inspectionList.get(0));
//             }
//         });

//         return new PageImpl<>(visibleIncidents, pageable, pageData.getTotalElements());
//     }
//         return pageData;
//     }



    public IncidentPageResponse incidentPagination(PageRequestData t) {
    Pageable pageable = PageRequest.of(t.getPage(), t.getSize());
    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");

    Date startDate = null;
    Date endDate   = null;
    try {
        startDate = sdf.parse(t.getStartDate());

        endDate = sdf.parse(t.getEndDate());
        Calendar cal = Calendar.getInstance();
        cal.setTime(endDate);
        cal.set(Calendar.HOUR_OF_DAY, 23);
        cal.set(Calendar.MINUTE,      59);
        cal.set(Calendar.SECOND,      59);
        cal.set(Calendar.MILLISECOND, 999);
        endDate = cal.getTime();

    } catch (ParseException e) {
        logger.error("Date parse error in incidentPagination", e);
    }

    String search = t.getSearch() != null ? t.getSearch().trim() : "";
    String status = isBlank(t.getStatus()) ? null : t.getStatus().trim();

    User user = userRepository.findByEmail(SecurityUtil.getUserName());
    if (user == null) return null;

    String roleName          = user.getRoleName();
    String currentUserEmail  = user.getEmail();
    String currentUserId     = user.getUserId();

    Page<Incident> pageData;
    List<StatusCount> rawCounts;

   
    if ("SUPERADMIN".equalsIgnoreCase(roleName) || "ADMIN".equalsIgnoreCase(roleName)) {
        pageData  = repository.findAllActiveIncidents(startDate, endDate, search, status, pageable);
        rawCounts = repository.countAllActiveIncidentsByStatus(startDate, endDate, search);

    } else if ("TECHNICIAN".equalsIgnoreCase(roleName)) {
        pageData  = repository.findByTechnicianSearchDataAndStatus(startDate, endDate, search, status, currentUserId, pageable);
        rawCounts = repository.countByTechnicianStatus(startDate, endDate, search, currentUserId);

    } else {
        pageData  = repository.findByManagerSearchDataAndStatus(startDate, endDate, search, status, currentUserEmail, pageable);
        rawCounts = repository.countByManagerStatus(startDate, endDate, search, currentUserEmail);
    }

    
    Map<String, Long> statusSummary = new LinkedHashMap<>();
    statusSummary.put("NEW", 0L);
    statusSummary.put("IN_PROGRESS", 0L);
    statusSummary.put("ON_HOLD", 0L);
    statusSummary.put("CLOSED", 0L);
    statusSummary.put("CANCELLED", 0L);
    if (rawCounts != null) {
        for (StatusCount sc : rawCounts) {
            if (sc.getStatus() != null) {
                statusSummary.put(sc.getStatus().toUpperCase(), sc.getCount());
            }
        }
    }

   
    if (pageData != null && !pageData.getContent().isEmpty()) {

        List<Incident> incidents;

        if ("SUPERADMIN".equalsIgnoreCase(roleName) || "ADMIN".equalsIgnoreCase(roleName)) {
            incidents = pageData.getContent();

        } else {
            incidents = pageData.getContent().stream()
                    .filter(i -> {
                        boolean isCreator  = (currentUserEmail != null && currentUserEmail.equalsIgnoreCase(i.getCreatedBy()))
                                        || (currentUserId   != null && currentUserId.equalsIgnoreCase(i.getCreatedBy()));
                        boolean isAssignee = (currentUserId   != null && currentUserId.equalsIgnoreCase(i.getAssignTo()))  || (currentUserEmail != null && currentUserEmail.equalsIgnoreCase(i.getAssignTo()));
                        return isCreator || isAssignee;
                    })
                    .collect(Collectors.toList());
        }

        incidents.forEach(i -> {
            if (i.getAssetId() != null) {
                assetRepository.findById(i.getAssetId())
                        .ifPresent(a -> i.setAssetName(a.getAssetName()));
            }
            if (i.getAssignTo() != null) {
                userRepository.findById(i.getAssignTo())
                        .ifPresent(u -> i.setAssignedName(u.getFirstName() + " " + u.getLastName()));
            }
            List<InspectionSchedule> schedule = inspectionScheduleService.findByAssetId(i.getAssetId());
            if (!schedule.isEmpty()) {
                i.setScheduleDetails(schedule.get(0));
            }
            List<Inspection> inspectionList = inspectionRepository.findByIncidentId(i.getIncidentId());
            if (!inspectionList.isEmpty()) {
                i.setInspectionStatus(inspectionList.get(0).getStatus());
                i.setInspectionData(inspectionList.get(0));
                i.setIncidentCost(calculateIncidentCost(inspectionList.get(0)));
            }
            populateFilesFromImages(i);
        });

        Page<Incident> finalPage = new PageImpl<>(incidents, pageable, pageData.getTotalElements());
        return new IncidentPageResponse(finalPage, statusSummary);
    }

    return new IncidentPageResponse(pageData, statusSummary);
}
   

private double calculateIncidentCost(Inspection inspection) {
    if (inspection == null) return 0.0;

    double spareCost = 0.0;
    double serviceCost = 0.0;

    if (inspection.getAvailableSpare() != null && !inspection.getAvailableSpare().isEmpty()) {
        Map<String, Integer> qtyMap = new HashMap<>();
        for (String entry : inspection.getAvailableSpare()) {
            String[] parts = entry.split(":");
            if (parts.length == 2) {
                qtyMap.put(parts[0], qtyMap.getOrDefault(parts[0], 0) + Integer.parseInt(parts[1]));
            }
        }

        List<Spare> spares = spareRepository.findAllBySpareIdIn(new ArrayList<>(qtyMap.keySet()));
        for (Spare s : spares) {
            int qty = qtyMap.getOrDefault(s.getSpareId(), 0);
            double unitPrice = parsePartPrice(s.getPartPrice());
            spareCost += unitPrice * qty;
        }
    }

   
    if (inspection.getServiceTypeId() != null && !inspection.getServiceTypeId().isEmpty()) {
        List<String> serviceIds = Arrays.stream(inspection.getServiceTypeId().split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .collect(Collectors.toList());

        List<VendorService> services = vendorServiceRepository.findAllByServiceTypeIdIn(serviceIds);

        Map<String, Double> costByServiceTypeId = new LinkedHashMap<>();
        for (VendorService v : services) {
            costByServiceTypeId.putIfAbsent(v.getServiceTypeId(), v.getCost() != null ? v.getCost() : 0.0);
        }

        serviceCost = costByServiceTypeId.values().stream().mapToDouble(Double::doubleValue).sum();
    }

    return spareCost + serviceCost;
}

private double parsePartPrice(String partPrice) {
    if (partPrice == null || partPrice.trim().isEmpty()) return 0.0;
    try {
        String cleaned = partPrice.trim().replaceAll("[^0-9.\\-]", "");
        return cleaned.isEmpty() ? 0.0 : Double.parseDouble(cleaned);
    } catch (NumberFormatException e) {
        logger.warn("Could not parse partPrice '{}', defaulting to 0", partPrice);
        return 0.0;
    }
}

    public IncidentCount getInciedentCount() {
        User user = userRepository.findByEmail(SecurityUtil.getUserName());
        if (user != null) {
        	if("TECHNICIAN".equalsIgnoreCase( user.getRoleName())) {
        		IncidentCount count = new IncidentCount();
                long newCount       = repository.findByTechnicianStatus(Constants.NEW,user.getUserId());
                long inProgress     = repository.findByTechnicianStatus(Constants.PENDING,user.getUserId());
                long holdCount      = repository.findByTechnicianStatus(Constants.ONHOLD,user.getUserId());
                long closedCount    = repository.findByTechnicianStatus(Constants.CLOSED,user.getUserId());
                long cancelledCount = repository.findByTechnicianStatus(Constants.CANCELLED,user.getUserId());
                count.setNewCount(newCount);
                count.setInprogres(inProgress);
                count.setHoldCount(holdCount);
                count.setClosedCount(closedCount);
                count.setCancelledCount(cancelledCount);
                count.setTotalCount(newCount + inProgress + holdCount + closedCount + cancelledCount);
                return count;	
        	}else {
        		IncidentCount count = new IncidentCount();
                long newCount       = repository.findByOtherUserStatus(Constants.NEW,user.getEmail());
                long inProgress     = repository.findByOtherUserStatus(Constants.PENDING,user.getEmail());
                long holdCount      = repository.findByOtherUserStatus(Constants.ONHOLD,user.getEmail());
                long closedCount    = repository.findByOtherUserStatus(Constants.CLOSED,user.getEmail());
                long cancelledCount = repository.findByOtherUserStatus(Constants.CANCELLED,user.getEmail());
                count.setNewCount(newCount);
                count.setInprogres(inProgress);
                count.setHoldCount(holdCount);
                count.setClosedCount(closedCount);
                count.setCancelledCount(cancelledCount);
                count.setTotalCount(newCount + inProgress + holdCount + closedCount + cancelledCount);
                return count;
        	}
            
        }
        return null;
    }



    public Result<IncidentQuery> createIncidentQuery(IncidentQuery t) {
        Result<IncidentQuery> result = new Result<>();
        try {
            User user = userRepository.findByEmail(SecurityUtil.getUserName());
            t.setId(CommonUtil.getID());
            t.setDate(CommonUtil.getLocalDateTime());
            t.setUserId(user.getUserId());
            t.setName(user.getFirstName() + " " + user.getLastName());
            incidentQueryRepository.save(t);
            messagingTemplate.convertAndSend("/topic/incident-query", t);
            
            result.setCode("0000");
            result.setMessage("Successfully submitted");
            result.setData(t);
        } catch (Exception e) {
            result.setCode("1111");
            logger.error(StringIteration.SPACE, e);
        }
        return result;
    }
 
    public List<IncidentQuery> getInciedentqueries(String incidentId) {
        try {
            List<IncidentQuery> query = incidentQueryRepository.findByIncidentId(incidentId);
            if (!query.isEmpty()) return query;
        } catch (Exception e) {
            logger.error(StringIteration.SPACE, e);
        }
        return null;
    }

    public List<Incident> findByAssetId(String assetId) {
        try {
            if (assetId != null) {
                List<Incident> list = repository.findByAssetId(assetId);
                if (!list.isEmpty()) {
                    return list.stream()
                            .sorted(Comparator.comparing(Incident::getCreatedOn, Comparator.reverseOrder()))
                            .collect(Collectors.toList());
                }
            }
        } catch (Exception e) {
            logger.error(StringIteration.SPACE, e);
        }
        return null;
    }

    // ── email / notification helpers ──────────────────────────────────────────

    public void incidentReceived(Incident t) {
        EmailTemplate emailTemplate = emailTemplateService.findById("INCIDENT_RECEIVED");
        if (emailTemplate != null) {
            userRepository.findById(t.getCreatedBy()).ifPresent(u -> {
                List<User> managers = userRepository.findByRoleId(ConfigUtil.getAssetManagerRoleId());
                if (!managers.isEmpty()) {
                    String[] recipients = managers.stream()
                            .map(User::getEmail).filter(Objects::nonNull).toArray(String[]::new);
                    VelocityContext context = new VelocityContext();
                    context.put(Constants.ASSETID, t.getAssetId());
                    context.put("assetUser", t.getCreatedBy());
                    context.put("date", t.getStartDate());
                    StringWriter swOut = new StringWriter();
                    Velocity.evaluate(context, swOut, "log tag name", emailTemplate.getMailTemplate());
                    emailService.sendEmails(recipients, swOut.toString(), emailTemplate.getSubject());
                }
            });
        }
    }

    public void incidentReceivedNotify(Incident t) {
        NotificationTemplate notifyTemplate = notificationTemplateService.findById("INCIDENT_RECEIVED");
        if (notifyTemplate != null) {
            userRepository.findById(t.getCreatedBy()).ifPresent(u -> {
                List<User> managers = userRepository.findByRoleId(ConfigUtil.getAssetManagerRoleId());
                if (!managers.isEmpty()) {
                    VelocityContext context = new VelocityContext();
                    context.put("assetId", t.getAssetId());
                    StringWriter swOut = new StringWriter();
                    Velocity.evaluate(context, swOut, "log tag name", notifyTemplate.getNotificationTemplate());
                    notificationService.notifications(
                            managers.get(0).getUserId(),
                            notifyTemplate.getSubject(),
                            swOut.toString(), " ");
                }
            });
        }
    }

    // ── private helpers ───────────────────────────────────────────────────────

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

	public List<Incident> findByCreatedOnDuration(Date startDate, Date toDate) {
		// TODO Auto-generated method stub
		
		return repository.findByCreatedOnDuration(startDate,toDate);
	}

	public void updateStatus(Incident incident) {
		// TODO Auto-generated method stub
		repository.save(incident);
	}

	public List<Incident> checkCurrentDateData(Date date,String incidentType, String assetIds, String createdBy) {
		// TODO Auto-generated method stub
		return repository.checkCurrentDateData(date,incidentType,assetIds,createdBy);
	}
	
	private String generateInspectionId() {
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


public IncidentReportResponse getIncidentReport(IncidentReportRequest req) {


    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
    Date startDate = null;
    Date endDate   = null;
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
        logger.error("Date parse error in getIncidentReport", e);
        return new IncidentReportResponse(
            new IncidentTypeSummary(0, 0),
            Collections.emptyMap(),
            Collections.emptyList(),
            Collections.emptyList() 
        );
    }

    
    String unit         = mapFrequencyToUnit(req.getFrequency());
    String incidentType = req.getIncidentType() != null ? req.getIncidentType().trim() : "";

    User user = userRepository.findByEmail(SecurityUtil.getUserName());
    if (user == null) return new IncidentReportResponse(
        new IncidentTypeSummary(0, 0),
        Collections.emptyMap(),
        Collections.emptyList(),
        Collections.emptyList()   
    );

    String  roleName      = user.getRoleName();
    String  userId        = user.getUserId();
    String  userEmail     = user.getEmail();
    boolean isAdmin       = "ADMIN".equalsIgnoreCase(roleName)
                         || "SUPERADMIN".equalsIgnoreCase(roleName);

   
    List<Object[]> typeCounts = isAdmin
        ? repository.countByIncidentTypeForAdmin(startDate, endDate)
        : repository.countByIncidentTypeForUser(startDate, endDate, userId, userEmail);

    long scheduled    = 0L;
    long nonScheduled = 0L;
    for (Object[] row : typeCounts) {
        String type  = row[0] != null ? row[0].toString().toUpperCase() : "";
        long   count = ((Number) row[1]).longValue();
        if ("SCHEDULED".equals(type))     scheduled    = count;
        if ("NON_SCHEDULED".equals(type)) nonScheduled = count;
    }

   
    List<Object[]> statusCounts = isAdmin
        ? repository.countByStatusForAdmin(incidentType, startDate, endDate)
        : repository.countByStatusForUser(incidentType, startDate, endDate, userId, userEmail);

    Map<String, Long> statusSummary = new LinkedHashMap<>();
    statusSummary.put("NEW",         0L);
    statusSummary.put("IN_PROGRESS", 0L);
    statusSummary.put("ON_HOLD",     0L);
    statusSummary.put("CLOSED",      0L);
    statusSummary.put("CANCELLED",   0L);
    statusSummary.put("CLOSE",       0L);
    statusSummary.put("DELETE",      0L);

    for (Object[] row : statusCounts) {
        String status = row[0] != null ? row[0].toString().toUpperCase() : "UNKNOWN";
        long   count  = ((Number) row[1]).longValue();
        statusSummary.merge(status, count, Long::sum);
    }

   
    List<IncidentReportRow> rows = isAdmin
        ? repository.getIncidentReportForAdmin(unit, incidentType, startDate, endDate)
        : repository.getIncidentReportForUser(unit, incidentType, startDate, endDate, userId, userEmail);

    List<IncidentReportItem> reportData = rows.stream()
        .map(r -> new IncidentReportItem(
            formatPeriod(r.getPeriod(), req.getFrequency()),
            r.getCount()))
        .collect(Collectors.toList());

 
    List<Incident> recentIncidents = isAdmin
        ? repository.findRecentIncidentsForAdmin()
        : repository.findRecentIncidentsForUser(userId, userEmail);

   
    List<RecentIncidentItem> recentData = recentIncidents.stream()
        .map(i -> new RecentIncidentItem(
            i.getIncidentId(),
            i.getAssetId(),
            i.getIncidentType(),
            i.getStatus(),
            i.getIssue(),
            i.getCreatedOn()))
        .collect(Collectors.toList());

  
    return new IncidentReportResponse(
        new IncidentTypeSummary(scheduled, nonScheduled),
        statusSummary,
        reportData,
        recentData  
    );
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


    public DashboardResponse getDashboardReport() {

        User user = userRepository.findByEmail(SecurityUtil.getUserName());
        if (user == null) {
            return new DashboardResponse(
                new IncidentTypeSummary(0, 0),
                Collections.emptyMap(),
                Collections.emptyList(),
                Collections.emptyList()
            );
        }

        String  roleName  = user.getRoleName();
        String  userId    = user.getUserId();
        String  userEmail = user.getEmail();
        boolean isAdmin   = "ADMIN".equalsIgnoreCase(roleName)
                         || "SUPERADMIN".equalsIgnoreCase(roleName);

       
        List<Object[]> typeCounts = isAdmin
            ? repository.countByIncidentTypeForAdminNoDates()
            : repository.countByIncidentTypeForUserNoDates(userId, userEmail);

        long scheduled    = 0L;
        long nonScheduled = 0L;
        for (Object[] row : typeCounts) {
            String type  = row[0] != null ? row[0].toString().toUpperCase() : "";
            long   count = ((Number) row[1]).longValue();
            if ("SCHEDULED".equals(type))     scheduled    = count;
            if ("NON_SCHEDULED".equals(type)) nonScheduled = count;
        }

    
        List<Object[]> statusCounts = isAdmin
            ? repository.countByStatusForAdminNoDates()
            : repository.countByStatusForUserNoDates(userId, userEmail);

        Map<String, Long> statusSummary = new LinkedHashMap<>();
        statusSummary.put("NEW",         0L);
        statusSummary.put("IN_PROGRESS", 0L);
        statusSummary.put("ON_HOLD",     0L);
        statusSummary.put("CLOSED",      0L);
        statusSummary.put("CANCELLED",   0L);
        statusSummary.put("CLOSE",       0L);
        statusSummary.put("DELETE",      0L);

        for (Object[] row : statusCounts) {
            String status = row[0] != null ? row[0].toString().toUpperCase() : "UNKNOWN";
            long   count  = ((Number) row[1]).longValue();
            statusSummary.merge(status, count, Long::sum);
        }

    
        List<IncidentReportRow> rows = isAdmin
            ? repository.getDashboardReportForAdmin()
            : repository.getDashboardReportForUser(userId, userEmail);

        List<IncidentReportItem> reportData = rows.stream()
            .map(r -> new IncidentReportItem(
                new SimpleDateFormat("yyyy-MM").format(r.getPeriod()),
                r.getCount()))
            .collect(Collectors.toList());

 
        List<Incident> recentIncidents = isAdmin
            ? repository.findRecentIncidentsForAdmin()
            : repository.findRecentIncidentsForUser(userId, userEmail);

        List<RecentIncidentItem> recentData = recentIncidents.stream()
            .map(i -> new RecentIncidentItem(
                i.getIncidentId(),
                i.getAssetId(),
                i.getIncidentType(),
                i.getStatus(),
                i.getIssue(),
                i.getCreatedOn()))
            .collect(Collectors.toList());

        return new DashboardResponse(
            new IncidentTypeSummary(scheduled, nonScheduled),
            statusSummary,
            reportData,
            recentData
        );
    }


}