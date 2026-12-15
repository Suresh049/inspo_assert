package com.inspoworks.ats.api.masters.service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.dto.AssetDTO;
import com.inspoworks.ats.api.dto.DashboardFilterData;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.AssetAudit;
import com.inspoworks.ats.api.masters.model.Audit;
import com.inspoworks.ats.api.masters.model.Inspection;
import com.inspoworks.ats.api.masters.model.Organization;
import com.inspoworks.ats.api.masters.repository.AssetAuditRepository;
import com.inspoworks.ats.api.masters.repository.AuditRepository;
import com.inspoworks.ats.api.model.Asset;
import com.inspoworks.ats.api.model.File;
import com.inspoworks.ats.api.model.FileResponse;
import com.inspoworks.ats.api.repository.AssetRepository;
import com.inspoworks.ats.api.repository.FileRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;
import com.inspoworks.ats.api.service.AssetService;

import com.inspoworks.ats.api.masters.model.Site;
import com.inspoworks.ats.api.masters.repository.BuildingRepository;
import com.inspoworks.ats.api.masters.repository.SiteRepository;
import com.inspoworks.ats.api.masters.model.Room;
import com.inspoworks.ats.api.masters.repository.RoomRepository;
import com.inspoworks.ats.api.security.repository.UserLocationRepository;         

@Component
public class AssetAuditService implements BaseService<AssetAudit, String> {

	private Logger logger = LogManager.getLogger(AssetAuditService.class);

	@Autowired
	private AssetAuditRepository repository; 
	
	@Autowired
	private AssetRepository assetRepository;
	
	@Autowired
	private AssetService assetService;

	@Autowired
	private AuditRepository auditRepository;
	
	// TODO: Use manager if needed for custom queries
	// @Autowired
	// private EntityManager manager;
	
	@Autowired
	private UserRepository userRepository;

	@Autowired
	private FileRepository fileRepository;

	@Autowired
	private InspectionService inspectionService;
	
	@Autowired
	private OrganizationService organizationService;

	@Autowired
	private SiteRepository siteRepository;
	@Autowired
	private UserLocationRepository locationRepository;
	@Autowired
	private RoomRepository roomRepository;
	
	@Override
	public List<AssetAudit> findAll() {
		try {
			
			User users = userRepository.findByEmail(SecurityUtil.getUserName());
			
			if(users !=null) {
				
				List<AssetAudit> audits = repository.findAll();
				
				if(!audits.isEmpty()) {
					for (AssetAudit assetAudit : audits) {
						Optional<User> user = userRepository.findById(assetAudit.getAuditBy());	
						if(user.isPresent()) {
							assetAudit.setAuditByName(user.get().getFirstName() + " " + user.get().getLastName() );
						} 
					}
				}
				return audits;
				
			}

			return new ArrayList<AssetAudit>();
			 
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@Override
	public AssetAudit findById(String id) {
		try {
			Optional<AssetAudit> assetAudit = repository.findById(id);
			if (assetAudit.isPresent()) {
 				AssetAudit audit =  assetAudit.get(); 
 				AssetDTO sd = repository.joinByAssetAudit(audit.getAuditId() , audit.getRoomId(), audit.getLocationId(), audit.getSiteId()); 
 				List<Audit> audits = auditRepository.findByAuditId(audit.getAuditId());  				  			
 				List<Asset> assetsData = new ArrayList<Asset>();
 				if(!audits.isEmpty()) {
 					
					Optional<User> user = userRepository.findById(audit.getAuditBy());	
					if(user.isPresent()){
						audit.setAuditByName(user.get().getFirstName() + " " + user.get().getLastName());
					} 
 					List<String> ids = audits.stream().map(Audit::getAssetId).collect(Collectors.toList());		
 					List<Asset> assets = assetRepository.findByAssetIdIn(ids);
 					
 					if(!assets.isEmpty()){
 						assets.forEach(d->{
 							AssetDTO assetDto = assetRepository.joinValueByAssets(d.getAssetId()); 
 							assetService.joinValues(d, assetDto);
 							String status = audits.stream().filter(c -> d.getAssetId().equalsIgnoreCase(c.getAssetId()))
 							.map(Audit::getStatus).collect(Collectors.joining());
 							d.setStatus(status);
 							assetsData.add(d);
 						});
 						Long totalCount = (long) assets.size();
 						Long scannedCount = assets.stream().
 								filter(v-> v.getStatus().equalsIgnoreCase(Constants.SCANNED)).count();
 						System.err.println(totalCount + " " +scannedCount);
 						audit.setTotalCount(totalCount);
 						audit.setScannedCount(scannedCount);
 					} 					
  				}
 				audit.setAssets(assetsData);
 				audit.setDepartmentName(sd.getDepartment());
 				audit.setCategoryName(sd.getCategory());
 				audit.setSiteName(sd.getSite());
 				audit.setBuildingName(sd.getBuilding());
 				audit.setRoomName(sd.getRoom());			
 				return audit;
			}

		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}
@Override
public Result<AssetAudit> create(AssetAudit t) {
    Result<AssetAudit> result = new Result<>();
    try {

        User user = userRepository.findByEmail(SecurityUtil.getUserName());

        if (user != null) {
            t.setAuditStatus(Constants.SCHEDULED);
            t.setAuditId(CommonUtil.getID("INS", repository.count()));
            CommonUtil.setCreatedOn(t);
            repository.save(t);

            if (t.getSiteId() != null && t.getLocationId() != null && t.getRoomId() != null) {

                DashboardFilterData dashboardFilterData = new DashboardFilterData();
                dashboardFilterData.setSiteId(t.getSiteId());
                dashboardFilterData.setLocationId(t.getLocationId());
                dashboardFilterData.setRoomId(t.getRoomId());
                List<Asset> assets = assetService.findByFilters(dashboardFilterData);

                if (!assets.isEmpty()) {
                    for (Asset asset : assets) {
                        System.err.println("AssetName  " + asset.getAssetName());
                        Audit audit = new Audit();
                        audit.setAtId(CommonUtil.getID());
                        audit.setAuditId(t.getAuditId());
                        audit.setAssetId(asset.getAssetId());
                        audit.setStatus(Constants.PENDING);
                        CommonUtil.setCreatedOn(audit);
                        auditRepository.save(audit);

                        asset.setStatus(Constants.PENDING);
                    }
                }

                AssetDTO sd = repository.joinByAssetAudit(
                    t.getAuditId(),
                    t.getRoomId(),
                    t.getLocationId(),
                    t.getSiteId()
                );
                if (sd != null) {
                    t.setSiteName(sd.getSite());
                    t.setBuildingName(sd.getBuilding());
                    t.setRoomName(sd.getRoom());
                    t.setDepartmentName(sd.getDepartment());  
                    t.setCategoryName(sd.getCategory());     
                }

            
                Optional<User> auditByUser = userRepository.findById(t.getAuditBy());
                if (auditByUser.isPresent()) {
                    t.setAuditByName(
                        auditByUser.get().getFirstName() + " " + auditByUser.get().getLastName()
                    );
                }


                t.setAssets(assets);

                t.setTotalCount((long) assets.size());
                t.setScannedCount(0L);

                result.setCode("0000");
                result.setMessage(StringIteration.SUCCESSFULLYCREATED);
                result.setData(t);
            }
        }

    } catch (Exception e) {
        result.setCode("1111");
        logger.error(StringIteration.SPACE, e);
    }
    return result;
}
	// @Override
	// public Result<AssetAudit> create(AssetAudit t) {
	// 	Result<AssetAudit> result = new Result<>();
	// 	try {
			
	// 		User user = userRepository.findByEmail(SecurityUtil.getUserName());
			
	// 		if(user!=null) {
	// 			t.setAuditStatus(Constants.SCHEDULED);
	// 			t.setAuditId(CommonUtil.getID("INS", repository.count()));
	// 			CommonUtil.setCreatedOn(t);
	// 			repository.save(t); 
				
	// 			if(t.getSiteId()!=null && t.getLocationId()!=null && t.getRoomId()!=null) {
	// 				DashboardFilterData dashboardFilterData = new DashboardFilterData();
					
	// 				dashboardFilterData.setSiteId(t.getSiteId());
	// 				dashboardFilterData.setLocationId(t.getLocationId());
	// 				dashboardFilterData.setRoomId(t.getRoomId()); 
	// 				List<Asset> assets =assetService.findByFilters(dashboardFilterData); 	
					
	// 				if (!assets.isEmpty()) {
	// 					for (Asset asset : assets) {
	// 						System.err.println("AssetName  " + asset.getAssetName());
	// 						Audit audit = new Audit();
	// 						audit.setAtId(CommonUtil.getID());
	// 						audit.setAuditId(t.getAuditId());
	// 						audit.setAssetId(asset.getAssetId());
	// 						audit.setStatus(Constants.PENDING); 
	// 						CommonUtil.setCreatedOn(audit);
	// 						auditRepository.save(audit);
	// 					}
	// 				}

	// 				result.setCode("0000");
	// 				result.setMessage(StringIteration.SUCCESSFULLYCREATED);
	// 				result.setData(t);
	// 			}	
				
	// 		}
 			
	// 	} catch (Exception e) {
	// 		result.setCode("1111");
	// 		logger.error(StringIteration.SPACE, e);
	// 	}
	// 	return result;
	// }

// 	@Override
// 	public Result<AssetAudit> update(AssetAudit t) {
// 		Result<AssetAudit> result = new Result<>();
// 		try {
// 			Optional<AssetAudit> assetAudit = repository.findById(t.getAuditId());
// 			if (assetAudit.isPresent()) {
// 				AssetAudit asset = assetAudit.get();
// //				List<Audit> list = auditRepository.findByAuditId(t.getAuditId()); 
// //				if (!list.isEmpty()) {
// //					for (Audit audit : list) {
// //						if (!audit.getStatus().equalsIgnoreCase(Constants.SCANNED)) {
// //							result.setCode("1111");
// //							result.setMessage("Please complete your Auditing");
// //							return result;
// //						}
// //					}
// //				}
// 				if(t.getAuditStatus().equalsIgnoreCase(Constants.IN_PROGRESS)) {
// 					asset.setAuditStatus(t.getAuditStatus());  
// 				}	
// 				else {
// 					result.setCode(StringIteration.ERROR_CODE1);
// 					result.setMessage("Status is Invalid");
// 					return result;
// 				}
				
// 				CommonUtil.setModifiedOn(assetAudit.get()); 
// 				repository.save(asset);
// 				result.setCode(StringIteration.SUCCESS_CODE);
// 				result.setMessage(StringIteration.SUCCESSFULLYCREATED);
// 				result.setData(asset);
// 			}

// 		} catch (Exception e) {
// 			result.setCode("1111");
// 			logger.error(StringIteration.SPACE, e);
// 		}
// 		return result;
// 	}


@Override
public Result<AssetAudit> update(AssetAudit t) {
    Result<AssetAudit> result = new Result<>();
    try {
        if (t.getAuditId() == null || t.getAuditId().isEmpty()) {
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage("Audit ID is required");
            return result;
        }

        User user = userRepository.findByEmail(SecurityUtil.getUserName());
        if (user == null) {
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage("Unauthorized");
            return result;
        }

        Optional<AssetAudit> assetAuditOpt = repository.findById(t.getAuditId());
        if (!assetAuditOpt.isPresent()) {
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage("Audit not found for ID: " + t.getAuditId());
            return result;
        }

        AssetAudit asset = assetAuditOpt.get();
        if (t.getAuditStatus() != null && !t.getAuditStatus().isEmpty()) {

            if (t.getAuditStatus().equalsIgnoreCase(Constants.IN_PROGRESS)) {

                if (!asset.getAuditStatus().equalsIgnoreCase(Constants.SCHEDULED)) {
                    result.setCode(StringIteration.ERROR_CODE1);
                    result.setMessage("Audit can only be started from Scheduled status");
                    return result;
                }
                asset.setAuditStatus(Constants.IN_PROGRESS);

            } else if (t.getAuditStatus().equalsIgnoreCase(Constants.COMPLETED)) {

                if (!asset.getAuditStatus().equalsIgnoreCase(Constants.IN_PROGRESS)) {
                    result.setCode(StringIteration.ERROR_CODE1);
                    result.setMessage("Audit can only be completed from In Progress status");
                    return result;
                }

                List<Audit> auditList = auditRepository.findByAuditId(t.getAuditId());
                if (auditList != null && !auditList.isEmpty()) {
                    boolean allScanned = auditList.stream()
                        .allMatch(a -> Constants.SCANNED.equalsIgnoreCase(a.getStatus()));
                    if (!allScanned) {
                        result.setCode(StringIteration.ERROR_CODE1);
                        result.setMessage("Please complete your Auditing — some assets are still Pending");
                        return result;
                    }
                }
                asset.setAuditStatus(Constants.COMPLETED);

            } else {
                result.setCode(StringIteration.ERROR_CODE1);
                result.setMessage("Invalid status — allowed: IN_PROGRESS, COMPLETED");
                return result;
            }
        }

        if (t.getAuditName() != null && !t.getAuditName().isEmpty()) {
            asset.setAuditName(t.getAuditName());
        }
        if (t.getAuditBy() != null && !t.getAuditBy().isEmpty()) {
            asset.setAuditBy(t.getAuditBy());
        }
        if (t.getStartDate() != null) {
            asset.setStartDate(t.getStartDate());
        }
        if (t.getEndDate() != null) {
            asset.setEndDate(t.getEndDate());
        }
        if (t.getExtendDate() != null) {
            asset.setExtendDate(t.getExtendDate());
        }
        if (t.getSiteId() != null && !t.getSiteId().isEmpty()) {
            asset.setSiteId(t.getSiteId());
        }
        if (t.getLocationId() != null && !t.getLocationId().isEmpty()) {
            asset.setLocationId(t.getLocationId());
        }
        if (t.getRoomId() != null && !t.getRoomId().isEmpty()) {
            asset.setRoomId(t.getRoomId());
        }

        CommonUtil.setModifiedOn(asset);
        repository.save(asset);

        AssetDTO sd = repository.joinByAssetAudit(
            asset.getAuditId(),
            asset.getRoomId(),
            asset.getLocationId(),
            asset.getSiteId()
        );
        if (sd != null) {
            asset.setSiteName(sd.getSite());
            asset.setBuildingName(sd.getBuilding());
            asset.setRoomName(sd.getRoom());
            asset.setDepartmentName(sd.getDepartment());
            asset.setCategoryName(sd.getCategory());
        }

    
        Optional<User> auditByUser = userRepository.findById(asset.getAuditBy());
        if (auditByUser.isPresent()) {
            asset.setAuditByName(
                auditByUser.get().getFirstName() + " " + auditByUser.get().getLastName()
            );
        }

   
        List<Audit> audits = auditRepository.findByAuditId(asset.getAuditId());
        if (audits != null && !audits.isEmpty()) {
            asset.setTotalCount((long) audits.size());
            asset.setScannedCount(
                audits.stream()
                    .filter(a -> Constants.SCANNED.equalsIgnoreCase(a.getStatus()))
                    .count()
            );
        } else {
            asset.setTotalCount(0L);
            asset.setScannedCount(0L);
        }

        result.setCode(StringIteration.SUCCESS_CODE);
        result.setMessage(StringIteration.SUCCESSFULLYCREATED);
        result.setData(asset);

    } catch (Exception e) {
        result.setCode("1111");
        logger.error(StringIteration.SPACE, e);
    }
    return result;
}



	@Override
	public Result<AssetAudit> delete(String id) {
		Result<AssetAudit> result = new Result<>();
		try {
			Optional<AssetAudit> assetAudit = repository.findById(id);
			if (assetAudit.isPresent()) {
				repository.delete(assetAudit.get());
				result.setCode("0000");
				result.setMessage(StringIteration.SUCCESSFULLYDELETED);
			}
		} catch (Exception e) {
			result.setCode("1111");
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

	public List<Audit> findByAudit(String auditId) {
		try {
			List<Audit> audit = auditRepository.findByAuditId(auditId); 
			if (!audit.isEmpty()) {
				return audit;
			}
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	public Result<Audit> updateByAuditStatus(Audit audit) {
		Result<Audit> result = new Result<>();
		try {
			Optional<Audit> auds = auditRepository.findById(audit.getAtId());
//			mongoOperations.findOne(new Query(Criteria.where("assetId").is(audit.getAssetId())), Audit.class);
			System.err.println("aud--->"+auds);
			if (auds.isPresent()) {
				Audit aud = auds.get();
				aud.setStatus(Constants.SCANNED);
				aud.setQuestion(audit.getQuestion());
				CommonUtil.setModifiedOn(aud);
				auditRepository.save(aud);
				result.setCode("0000");
				result.setMessage(StringIteration.SUCCESSFULLYCREATED);
				result.setData(aud);
			}
		} catch (Exception e) {
			result.setCode("1111");
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

	public List<AssetAudit> findByAuditList(String assetId) {
		try {
			List<Audit> audit = auditRepository.findByAssetId(assetId);
//			mongoOperations.find(new Query(Criteria.where("assetId").is(assetId)), Audit.class);
			System.err.println("audit--->"+audit);
			if(!audit.isEmpty()) {
				List<AssetAudit> l = new ArrayList<>();
				for (Audit audit2 : audit) {
					AssetAudit list =  repository.findByAuditId(audit2.getAuditId());
//					mongoOperations.findOne(new Query(Criteria.where("auditId").is(audit2.getAuditId())), AssetAudit.class);
					System.err.println("list--->"+list);
					if(list != null) {
						l.add(list);
					}
				}
				
				return l;
			}
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	public Result<AssetAudit> cancelAudit(AssetAudit t) {
		Result<AssetAudit> result = new Result<AssetAudit>();
		AssetAudit assetAudit = null;
		if(t.getAuditId()!=null) {
			assetAudit = repository.findByAuditId(t.getAuditId());
			if(assetAudit!=null){
				assetAudit.setAuditStatus(t.getAuditStatus());
				repository.save(assetAudit); 
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setMessage("Updated");
			}
			else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Audit Not Found");;
			}
			
		}
		else {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Audit Not Found");
		}
		
			
		
		return result;
	}

	public Result<Asset> uploadAttachment(MultipartFile files, Audit audit) {
		
		Result<Asset> result = new Result<Asset>();
		
		
		
		
		
		
		
		return result;
	}

	public Result<Asset> findAssetAuditData(String assetId , String auditId) {
		
		Result<Asset> result = new Result<Asset>();
			
		if(assetId == null || auditId == null) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage("Asset and AuditId required ");	
			return result;
		}
		
		Asset asset = new Asset();
		List<FileResponse> fileResponse = new ArrayList<FileResponse>();
		
		Audit audits = auditRepository.findByAssetIdAndAuditId(assetId,auditId);    

		if(audits!=null) {
			asset = assetService.findById(audits.getAssetId());
			String[] attachments= {};
			if(audits.getAttachments()!=null) {
				attachments = audits.getAttachments().split(",");	
			}	
			
			for (String fileId : attachments) {
				if(fileId != null) {
					Optional<File> file = fileRepository.findById(fileId);
					
					if(file.isPresent()){ 
						fileResponse.add(new FileResponse(file.get().getFileName(), file.get().getUrl()));					
					}
				} 
			}
			asset.setFiles(fileResponse);
			asset.setNotes(audits.getNotes());
			result.setData(asset);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setMessage(StringIteration.SUCCESS);
		}
		
		return result;	
	}

	/**
	 * Create one inspection per asset in the audit scope, linked to this audit.
	 * Request: formId (required), scheduledDate (yyyy-MM-dd), inspectorId (optional).
	 */
	public Result<List<String>> createInspectionsForAudit(String auditId, String formId, String scheduledDateStr, String inspectorId) {
		Result<List<String>> result = new Result<>();
		try {
			Optional<AssetAudit> auditOpt = repository.findById(auditId);
			if (auditOpt.isEmpty()) {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Audit not found");
				return result;
			}
			if (formId == null || formId.isBlank()) {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("formId required");
				return result;
			}
			Date scheduledDate = null;
			if (scheduledDateStr != null && !scheduledDateStr.isBlank()) {
				try {
					scheduledDate = java.sql.Date.valueOf(scheduledDateStr);
				} catch (Exception e) {
					result.setCode(StringIteration.ERROR_CODE1);
					result.setMessage("Invalid scheduledDate (use yyyy-MM-dd)");
					return result;
				}
			} else {
				scheduledDate = new Date();
			}
			AssetAudit audit = auditOpt.get();
			List<Audit> auditRecords = auditRepository.findByAuditId(auditId);
			if (auditRecords == null || auditRecords.isEmpty()) {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("No assets in audit scope");
				return result;
			}
			List<String> createdIds = new ArrayList<>();
			for (Audit a : auditRecords) {
				String assetId = a.getAssetId();
				if (assetId == null || assetId.isBlank()) continue;
				Inspection insp = new Inspection();
				insp.setFormIds(Arrays.asList(formId));
				insp.setScheduledDate(scheduledDate);
				insp.setInspectorId(inspectorId);
				insp.setAssetId(assetId);
				insp.setSiteId(audit.getSiteId());
				insp.setLocationId(audit.getLocationId());
				insp.setAuditId(auditId);
				insp.setStatus("DRAFT");
				com.inspoworks.ats.api.base.model.Result<Inspection> createResult = inspectionService.create(insp);
				if (createResult != null && StringIteration.SUCCESS_CODE.equals(createResult.getCode()) && createResult.getData() != null) {
					createdIds.add(createResult.getData().getInspectionId());
				}
			}
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setMessage("Created " + createdIds.size() + " inspection(s)");
			result.setData(createdIds);
		} catch (Exception e) {
			logger.error("", e);
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(e.getMessage());
		}
		return result;
	}

	// public Page<Audit> auditPagination(PageRequestData t) {
	// 	Pageable pageable = PageRequest.of(
	//             t.getPage(),
	//             t.getSize()
	//     );

	//     if (t.getSearch() != null && !t.getSearch().isEmpty() && !"".equalsIgnoreCase(t.getSearch()) ) {
	//         return auditRepository.findBySearchData(t.getSearch(), pageable);
	//     } else {
	//         return auditRepository.findAllPages(pageable);
	//     }
	// }

	public Page<AssetAudit> assetAuditPagination(PageRequestData t) {
    Pageable pageable = PageRequest.of(
        t.getPage(),
        t.getSize()
    );

    Page<AssetAudit> page;

    if (t.getSearch() != null && !t.getSearch().isEmpty() && !"".equalsIgnoreCase(t.getSearch())) {
        page = repository.findBySearchData(t.getSearch(), pageable);
    } else {
        page = repository.findAllPages(pageable);
    }

 
    if (page != null && page.hasContent()) {
        for (AssetAudit assetAudit : page.getContent()) {

            Optional<User> auditByUser = userRepository.findById(assetAudit.getAuditBy());
            if (auditByUser.isPresent()) {
                assetAudit.setAuditByName(
                    auditByUser.get().getFirstName() + " " + auditByUser.get().getLastName()
                );
            }

         
            AssetDTO sd = repository.joinByAssetAudit(
                assetAudit.getAuditId(),
                assetAudit.getRoomId(),
                assetAudit.getLocationId(),
                assetAudit.getSiteId()
            );
            if (sd != null) {
                assetAudit.setSiteName(sd.getSite());
                assetAudit.setBuildingName(sd.getBuilding());
                assetAudit.setRoomName(sd.getRoom());
                assetAudit.setDepartmentName(sd.getDepartment());
                assetAudit.setCategoryName(sd.getCategory());
            }

          
            List<Audit> audits = auditRepository.findByAuditId(assetAudit.getAuditId());
            if (audits != null && !audits.isEmpty()) {
                assetAudit.setTotalCount((long) audits.size());
                assetAudit.setScannedCount(
                    audits.stream()
                        .filter(a -> Constants.SCANNED.equalsIgnoreCase(a.getStatus()))
                        .count()
                );
            }
        }
    }

    return page;
}
}

class something{
	
	public String description;
	public String buildingName;
	public String departmentName;

	public something() {
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public String getBuildingName() {
		return buildingName;
	}

	public void setBuildingName(String buildingName) {
		this.buildingName = buildingName;
	}

	public String getDepartmentName() {
		return departmentName;
	}

	public void setDepartmentName(String departmentName) {
		this.departmentName = departmentName;
	}

	@Override
	public String toString() {
		return "something{" +
				"description='" + description + '\'' +
				", buildingName='" + buildingName + '\'' +
				", departmentName='" + departmentName + '\'' +
				'}';
	}

}
