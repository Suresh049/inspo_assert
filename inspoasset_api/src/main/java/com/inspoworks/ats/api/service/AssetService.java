package com.inspoworks.ats.api.service;
import java.util.Objects;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import com.amazonaws.util.CollectionUtils;
import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.dto.AssetDTO;
import com.inspoworks.ats.api.dto.AssetDetailDTO;
import com.inspoworks.ats.api.dto.DashboardFilterData;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.AssetAudit;
import com.inspoworks.ats.api.masters.model.AssetClassification;
import com.inspoworks.ats.api.masters.model.AssetHistory;
import com.inspoworks.ats.api.masters.model.AssetState;
import com.inspoworks.ats.api.masters.model.AssetType;
import com.inspoworks.ats.api.masters.model.Building;
import com.inspoworks.ats.api.masters.model.Contract;
import com.inspoworks.ats.api.masters.model.Department;
import com.inspoworks.ats.api.masters.model.Depreciation;
import com.inspoworks.ats.api.masters.model.DepreciationChart;
import com.inspoworks.ats.api.masters.model.Insurance;
import com.inspoworks.ats.api.masters.model.InsuranceAssetMapping;
import com.inspoworks.ats.api.masters.model.Make;
import com.inspoworks.ats.api.masters.model.Model;
import com.inspoworks.ats.api.masters.model.Site;
import com.inspoworks.ats.api.masters.model.Spare;
import com.inspoworks.ats.api.masters.model.SpareAssetMapping;
import com.inspoworks.ats.api.masters.model.Vendor;
import com.inspoworks.ats.api.masters.model.VendorServiceType;
import com.inspoworks.ats.api.masters.model.Warranty;
import com.inspoworks.ats.api.masters.repository.AssetClassificationRepository;
import com.inspoworks.ats.api.masters.repository.AssetHistoryRepository;
import com.inspoworks.ats.api.masters.repository.AssetStateRepository;
import com.inspoworks.ats.api.masters.repository.AssetTypeRepository;
import com.inspoworks.ats.api.masters.repository.BuildingRepository;
import com.inspoworks.ats.api.masters.repository.ContractRepository;
import com.inspoworks.ats.api.masters.repository.DepartmentRepository;
import com.inspoworks.ats.api.masters.repository.DepreciationRepository;
import com.inspoworks.ats.api.masters.repository.InsuranceAssetMappingRepository;
import com.inspoworks.ats.api.masters.repository.InsuranceRepository;
import com.inspoworks.ats.api.masters.repository.ModelRepository;
import com.inspoworks.ats.api.masters.repository.SiteRepository;
import com.inspoworks.ats.api.masters.repository.SpareAssetMappingRepository;
import com.inspoworks.ats.api.masters.repository.SpareRepository;
import com.inspoworks.ats.api.masters.repository.VendorRepository;
import com.inspoworks.ats.api.masters.repository.WarrantyRepository;
import com.inspoworks.ats.api.masters.service.AssetClassificationService;
import com.inspoworks.ats.api.masters.service.AssetStateService;
import com.inspoworks.ats.api.masters.service.BuildingService;
import com.inspoworks.ats.api.masters.service.DepartmentService;
import com.inspoworks.ats.api.masters.service.MakeService;
import com.inspoworks.ats.api.masters.service.ModelService;
import com.inspoworks.ats.api.masters.service.RoomService;
import com.inspoworks.ats.api.masters.service.SiteService;
import com.inspoworks.ats.api.masters.service.SourceFundService;
import com.inspoworks.ats.api.masters.service.WorkflowService;
import com.inspoworks.ats.api.model.Asset;
import com.inspoworks.ats.api.model.AssetsByDepreciationMethodResponse;
import com.inspoworks.ats.api.model.DepreciationMethodStat;
import com.inspoworks.ats.api.model.Incident;
import com.inspoworks.ats.api.repository.AssetRepository;
import com.inspoworks.ats.api.repository.DepreciationMethodCount;
import com.inspoworks.ats.api.repository.IncidentRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;
import com.inspoworks.ats.api.masters.repository.VendorServiceTypeRepository;
import com.inspoworks.ats.api.base.exception.DuplicateAssetException;
import com.inspoworks.ats.api.masters.repository.SpareAssetMappingRepository;
import com.inspoworks.ats.api.masters.repository.ModelRepository;
import org.apache.poi.ss.usermodel.CellType;
import com.inspoworks.ats.api.service.FileImportResponse;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AssetService implements BaseService<Asset, String> {

	private Logger logger = LogManager.getLogger(AssetService.class);

	@Autowired(required = true)
	private AssetRepository repository;

	@Autowired
	private com.inspoworks.ats.api.masters.service.VendorService vendorRepository;

	@Autowired
	private SourceFundService fundRepository;

	@Autowired
	private WorkflowService workflowService;

	@Autowired
	private AssetClassificationRepository assetClassificationRepository;

	@Autowired
	private DepartmentService departmentRepository;
	@Autowired
	private DepartmentRepository departmentRepo;

	@Autowired
	private IncidentRepository incidentRepository;

	@Autowired
	private MakeService manufacturerRepository;

	@Autowired
	private ModelService modelService;
	

	@Autowired
	private RoomService roomRepository;

	@Autowired
	private BuildingService buildingRepository;

	@Autowired
	private AssetClassificationService classificationRepository;

	@Autowired
	private SpareAssetMappingRepository spareAssetMappingRepository;

	@Autowired(required = false)
	private com.inspoworks.ats.api.masters.service.AssetAttributeDefinitionService attributeDefinitionService;

	@Autowired
	private SiteService branchRepository;

	@Autowired
	private AssetStateService assetStateRepository;

	@Autowired
    private AssetStateRepository assetStateRepo;

	@Autowired
    private BuildingRepository buildingrepo;

	@Autowired
	private AssetHistoryRepository assetHistoryRepository;

	@Autowired
	private AssetHistoryRepository lineRepository;

	@Autowired
	private DepreciationRepository depreciationRepository;

	@Autowired
	private InsuranceRepository insuranceService;

	@Autowired
	private ContractRepository contractService;

	@Autowired
	private WarrantyRepository warrantyService;

	@Autowired
	private SpareRepository spareService;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private AssetRepository assetRepository;

	@Autowired
	private InsuranceAssetMappingRepository assetMappingRepository;

	@Autowired
	private VendorServiceTypeRepository serviceTypeRepository;
	
	@Autowired
    private ModelRepository modelRepository;

	@Autowired 
	private AssetTypeRepository assetTypeRepository;

	@Autowired 
	private SiteRepository siteRepository;
	@Autowired 
	private VendorRepository vendorRepo;


	@Override
	public List<Asset> findAll() {
		try {
			User u = userRepository.findByEmail(SecurityUtil.getUserName());
			if (u != null) {
				List<Asset> list = repository.findAll();
				ArrayList<Asset> l = new ArrayList<>();

				if (!list.isEmpty()) {
					for (Asset asset : list) {
						AssetDTO assetdto = repository.joinValueByAssets(asset.getAssetId());
						joinValues(asset, assetdto);
						l.add(asset);
					}
				}
				return l.stream().sorted(Comparator.comparing(Asset::getCreatedOn, Comparator.reverseOrder()))
						.collect(Collectors.toList());
			}

		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return new ArrayList<>();
	}

	public void joinValues(Asset asset, AssetDTO assetdto) {
		asset.setCategoryName(assetdto.getCategory());
		asset.setModelName(assetdto.getModel());
		asset.setManfacturerName(assetdto.getManufacturer());
		asset.setVendorName(assetdto.getVendor());
		asset.setSiteName(assetdto.getSite());
		asset.setDepartmentName(assetdto.getDepartment());
		asset.setBuildingName(assetdto.getBuilding());
		asset.setRoomName(assetdto.getRoom());
		asset.setSourceName(assetdto.getFundingSource());
		asset.setStateName(assetdto.getAssetState());
		asset.setAssetTypeName(assetdto.getAssetTypeName());
	}

	public Map<String, List<?>> masterDataList() {
		Map<String, List<?>> map = new HashMap<>();
		try {

			User u = userRepository.findByEmail(SecurityUtil.getUserName());

			if (u != null) {
				map.put("vendor", vendorRepository.findAll());
				map.put("category", classificationRepository.findAll());
				map.put("state", assetStateRepository.findAll());
				map.put("manufacturer", manufacturerRepository.findAll());
				map.put("building", buildingRepository.findAll());
				map.put("room", roomRepository.findAll());
				map.put("model", modelRepository.findAll());
				map.put("assignedTo", userRepository.findByStatusIgnoreCase("active"));
				map.put("fundingSource", fundRepository.findAll());
				map.put("site", branchRepository.findAll());
				map.put("department", departmentRepo.findByStatusIgnoreCase("active"));
				if (attributeDefinitionService != null) {
					map.put("attributeDefinitions", attributeDefinitionService.findAll(null, null));
				}
			}

		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return map;
	}

	@Override
	public Asset findById(String id) {
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if (user != null) {
				Optional<Asset> v = repository.findById(id);
				if (v.isPresent()) {
					Asset asset = v.get();
					AssetDTO assetDto = repository.joinValueByAssets(id);
					joinValues(asset, assetDto);
					return asset;
				}
			}

		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@Override
	public Result<Asset> create(Asset t) {
		Result<Asset> result = new Result<>();
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if (user != null) {
				 if (t.getAssetName() != null && !t.getAssetName().isBlank()
							&& repository.existsByAssetNameIgnoreCase(t.getAssetName().trim())) {
						result.setCode(StringIteration.ERROR_CODE1);  
						result.setMessage("Asset Name already exists. Asset Name must be unique.");
						return result;
					}

        
					if (t.getSerialNumber() != null && !t.getSerialNumber().isBlank()
							&& repository.existsBySerialNumber(t.getSerialNumber().trim())) {
						result.setCode(StringIteration.ERROR_CODE1);
						result.setMessage("Serial Number already exists. Serial Number must be unique.");
						return result;
					}
				CommonUtil.setCreatedOn(t);
				t.setAssetId(CommonUtil.getLongID("AST", (repository.count() + 1)));
				Asset c = repository.save(t);
			    logAssetCreation(c);

				if (c.isDepreciation()) {
					depreciationCalculation(c);
				}
				AssetDTO assetDto = repository.joinValueByAssets(c.getAssetId());
				if (assetDto != null) {
					joinValues(c, assetDto);
				}
				
				if (c.getAssetStateObj() != null) {
								c.setStateName(c.getAssetStateObj().getAssetState());
							}
				if (c.getCategory() != null) {
					assetClassificationRepository.findById(c.getCategory())
						.ifPresent(classification -> c.setCategoryName(classification.getDescription()));
				}
				if (c.getModel() != null) {
					Model model = modelService.getByModelCode(c.getModel());
					if (model != null) {
						c.setModelName(model.getModelName());
						c.setManfacturerName(model.getMakeCode());
					}
				}			
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setMessage(StringIteration.CREATEDSUCCESSFULLY);
				result.setData(c);
			}
			return result;
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}
    
	@Transactional
	@Override
	public Result<Asset> update(Asset t) {
		Result<Asset> result = new Result<>();
		try {
			Optional<Asset> asset = repository.findById(t.getAssetId());
			if (asset.isPresent()) {

				Asset dbRow = asset.get();

				// Integrate workflow: Check if state change requires approval
				// if (t.getAssetState() != null &&
				// !t.getAssetState().equals(dbRow.getAssetState())) {
				// boolean isValidTransition =
				// workflowService.validateStateTransition(t.getAssetId(),
				// dbRow.getAssetState(), t.getAssetState());
				// if (!isValidTransition) {
				// result.setCode(StringIteration.ERROR_CODE1);
				// result.setMessage("Invalid state transition. This change may require
				// approval.");
				// return result;
				// }
				// }

				if (t.getAssetState() != null && !t.getAssetState().equals(dbRow.getAssetState())) {
					boolean requiresApproval = workflowService.validateTransitionRequiresApproval(
							t.getAssetId(), dbRow.getAssetState(), t.getAssetState());
					if (requiresApproval) {
						result.setCode(StringIteration.ERROR_CODE1);
						result.setMessage("This state change requires approval before it can be applied.");
						return result;
					}

				}
		            // if (t.getAssetName() != null && !t.getAssetName().isBlank()
					// 		&& repository.existsByAssetNameIgnoreCase(t.getAssetName().trim())) {
					// 	result.setCode(StringIteration.ERROR_CODE1);  
					// 	result.setMessage("Asset Name already exists. Asset Name must be unique.");
					// 	return result;
					// }

        
					// if (t.getSerialNumber() != null && !t.getSerialNumber().isBlank()
					// 		&& repository.existsBySerialNumber(t.getSerialNumber().trim())) {
					// 	result.setCode(StringIteration.ERROR_CODE1);
					// 	result.setMessage("Serial Number already exists. Serial Number must be unique.");
					// 	return result;
					// }
					if (t.getAssetName() != null && !t.getAssetName().isBlank()
							&& repository.existsByAssetNameIgnoreCaseAndAssetIdNot(t.getAssetName().trim(), t.getAssetId())) {
						result.setCode(StringIteration.ERROR_CODE1);
						result.setMessage("Asset Name already exists. Asset Name must be unique.");
						return result;
					}

					if (t.getSerialNumber() != null && !t.getSerialNumber().isBlank()
							&& repository.existsBySerialNumberAndAssetIdNot(t.getSerialNumber().trim(), t.getAssetId())) {
						result.setCode(StringIteration.ERROR_CODE1);
						result.setMessage("Serial Number already exists. Serial Number must be unique.");
						return result;
					}
				getAssetTimeLine(asset.get(), t);
				CommonUtil.setModifiedOn(t);

				dbRow.setAssetImage(t.getAssetImage());
				dbRow.setAssetLife(t.getAssetLife());
				dbRow.setAssetName(t.getAssetName());
				dbRow.setAssetState(t.getAssetState());

				// Update lifecycle status fields if provided
				if (t.getLifecycleStatus() != null) {
					dbRow.setLifecycleStatus(t.getLifecycleStatus());
				}
				if (t.getSeizedDate() != null) {
					dbRow.setSeizedDate(t.getSeizedDate());
				}
				if (t.getForfeitedDate() != null) {
					dbRow.setForfeitedDate(t.getForfeitedDate());
				}
				if (t.getDisposalApprovedDate() != null) {
					dbRow.setDisposalApprovedDate(t.getDisposalApprovedDate());
				}
				if (t.getLifecycleStatusNotes() != null) {
					dbRow.setLifecycleStatusNotes(t.getLifecycleStatusNotes());
				}

				dbRow.setAssignedTo(t.getAssignedTo());
				dbRow.setDateAcquired(t.getDateAcquired());

				dbRow.setBuilding(t.getBuilding());
				dbRow.setCategory(t.getCategory());
				dbRow.setCost(t.getCost());
				dbRow.setDepartment(t.getDepartment());
				dbRow.setVendor(t.getVendor());
				dbRow.setSite(t.getSite());
				dbRow.setSerialNumber(t.getSerialNumber());
				dbRow.setSalvageValue(t.getSalvageValue());
				dbRow.setRoom(t.getRoom());
				dbRow.setPurchasedOn(t.getPurchasedOn());
				dbRow.setModel(t.getModel());
				dbRow.setManufacturer(t.getManufacturer());
				dbRow.setDepreciation(t.isDepreciation());
				dbRow.setDepreciationMethod(t.getDepreciationMethod());
				dbRow.setDescription(t.getDescription());
				dbRow.setDisposedDate(t.getDisposedDate());
				dbRow.setFundingSource(t.getFundingSource());
				dbRow.setDepreciateRate(t.getDepreciateRate());
				if (t.getAssociate() != null) {
					dbRow.setAssociate(t.getAssociate());
				}

				Asset c = repository.save(dbRow);

		
		
				depreciationRepository.deleteByAssetId(c.getAssetId());
					if (c.isDepreciation()) {
						depreciationCalculation(c);
				}
				AssetDTO assetDto = repository.joinValueByAssets(c.getAssetId());
				if (assetDto != null) {
					joinValues(c, assetDto);
				}
				 if (c.getAssetStateObj() != null) {
                c.setStateName(c.getAssetStateObj().getAssetState());
                }
				if (c.getCategory() != null) {
					assetClassificationRepository.findById(c.getCategory())
						.ifPresent(classification -> c.setCategoryName(classification.getDescription()));
				}
				if (c.getModel() != null) {
					Model model = modelService.getByModelCode(c.getModel());
					if (model != null) {
						c.setModelName(model.getModelName());
						c.setManfacturerName(model.getMakeCode());
					}
				}
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setMessage(StringIteration.SUCCESSFULLYUPDATED);
				result.setData(c);
				return result;
			}
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(e.getMessage());
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

	
// 	@Override
// public Result<Asset> delete(String id) {
//     Result<Asset> result = new Result<>();
//     try {
//         Optional<Asset> tr = repository.findById(id);
//         if (tr.isPresent()) {
//             Asset asset = tr.get();
//             if (asset.getAssetState().equals("INACTIVE")) {
//                 asset.setAssetState("ACTIVE");
//                 result.setMessage("Asset Activated Successfully");
//             } else {
//                 asset.setAssetState("INACTIVE");
//                 result.setMessage("Asset Deactivated Successfully");
//             }
//             repository.save(asset);
//             result.setCode(StringIteration.SUCCESS_CODE);
//             return result;
//         } else {
//             result.setCode(StringIteration.ERROR_CODE1);
//             result.setMessage("Asset not found");
//         }
//     } catch (Exception e) {
//         result.setCode(StringIteration.ERROR_CODE1);
//         result.setMessage(e.getMessage());
//         logger.error(StringIteration.SPACE, e);
//     }
//     return result;
// }
@Override
public Result<Asset> delete(String id) {
    Result<Asset> result = new Result<>();
    try {
        Optional<Asset> tr = repository.findById(id);
        if (tr.isPresent()) {
            Asset asset = tr.get();
            String currentState = asset.getAssetState();

            if ("ST_RET".equals(currentState)) {
                asset.setAssetState("ST_ACT");
                result.setMessage("Asset Activated Successfully");
            } else {
                asset.setAssetState("ST_RET");
                result.setMessage("Asset Deactivated Successfully");
            }

            repository.save(asset);
            result.setCode(StringIteration.SUCCESS_CODE);
            return result;
        } else {
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage("Asset not found");
        }
    } catch (Exception e) {
        result.setCode(StringIteration.ERROR_CODE1);
        result.setMessage(e.getMessage());
        logger.error(StringIteration.SPACE, e);
    }
    return result;
}

public List<Asset> assetDetails() {
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
//			if (user != null) {
//				List<Incident> incident = incidentRepository.findByUserId(user.getUserId());
//				ArrayList<Asset> list = new ArrayList<>();
//				ArrayList<String> l = new ArrayList<>();
//				for (Incident inc : incident) {
//					Optional<Asset> asset = repository.findById(inc.getAssetId());
//					if (asset.isPresent() && !l.contains(asset.get().getAssetId())) {
//						l.add(asset.get().getAssetId());
//						list.add(asset.get());
//					}
//				}
//				return list;
//			}
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	public Result<Asset> findByAssetId(String id) {
		try {
			Result<Asset> result = new Result<>();
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if (user != null) {
				Optional<Asset> v = repository.findById(id);
				if (v.isPresent()) {

					Optional<AssetClassification> ac = assetClassificationRepository.findById(v.get().getCategory());
					if (ac.isPresent()) {
						v.get().setCategory(ac.get().getDescription());
					}
					Make manufacturer = manufacturerRepository.findById(v.get().getManufacturer());
					if (manufacturer != null) {
						v.get().setManufacturer(manufacturer.getMakeName());
					}
					Model model = modelService.findById(v.get().getModel());
					if (model != null) {
						v.get().setModel(model.getModelName());
					}
					Department department = departmentRepository.findById(v.get().getDepartment());
					if (department != null) {
						v.get().setDepartment(department.getDepartmentName());
					}
					AssetState assetState = assetStateRepository.findById(v.get().getAssetState());
					if (assetState != null) {
						v.get().setAssetState(assetState.getAssetState());
					}
					Vendor vendor = vendorRepository.findById(v.get().getVendor());
					if (vendor != null) {
						v.get().setVendor(vendor.getName());
					}

					result.setCode("0000");
					result.setData(v.get());
				} else {
					result.setCode("1111");
					result.setMessage(StringIteration.DATANOTFOUND);
				}
				return result;
			}

		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	public List<AssetAudit> assetAuditDetails(String assetId) {
		try {
			List<AssetAudit> audit = new ArrayList<>();

			if (!audit.isEmpty()) {
				return audit.stream().sorted(Comparator.comparing(AssetAudit::getCreatedOn, Comparator.reverseOrder()))
						.collect(Collectors.toList());
			}
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	public Result<Asset> serialNoExits(Asset asset) {
		Result<Asset> result = new Result<>();
		try {
			Asset assets = repository.findBySerialNumber(asset.getSerialNumber());
			if (assets != null) {
				result.setCode("1111");
				result.setMessage(StringIteration.ALREADYEXIST);
			} else {
				result.setCode("0000");
				result.setMessage(StringIteration.NOTEXISTS);
			}
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

	// public void getAssetTimeLine(Asset asset, Asset t) {
	// 	try {
	// 		if (asset != null && t != null) {
	// 			if (asset.getBuilding() != null && !asset.getBuilding().equals(t.getBuilding())) {
	// 				updateAssetHistory(asset.getAssetId(), asset.getBuilding(), t.getBuilding(), "Building");
	// 			}
	// 			if (asset.getDepartment() != null && !asset.getDepartment().equals(t.getDepartment())) {
	// 				updateAssetHistory(asset.getAssetId(), asset.getDepartment(), t.getDepartment(), "Department");
	// 			}
	// 			if (asset.getRoom() != null && !asset.getRoom().equals(t.getRoom())) {
	// 				updateAssetHistory(asset.getAssetId(), asset.getRoom(), t.getRoom(), "Room");
	// 			}
	// 			if (asset.getFundingSource() != null && !asset.getFundingSource().equals(t.getFundingSource())) {
	// 				updateAssetHistory(asset.getAssetId(), asset.getFundingSource(), t.getFundingSource(),
	// 						"FundingSource");
	// 			}
	// 			if (asset.getAssetState() != null && !asset.getAssetState().equals(t.getAssetState())) {
	// 				updateAssetHistory(asset.getAssetId(), asset.getAssetState(), t.getAssetState(), "Asset State");
	// 			}
	// 			if (asset.getAssignedTo() != null && !asset.getAssignedTo().equals(t.getAssignedTo())) {
	// 				updateAssetHistory(asset.getAssetId(), asset.getAssignedTo(), t.getAssignedTo(), "Assigned To");
	// 			}
	// 			if (asset.getLastScannedDate() != null && !asset.getLastScannedDate().equals(t.getLastScannedDate())) {
	// 				updateAssetHistory(asset.getAssetId(), asset.getLastScannedDate() + "", t.getLastScannedDate() + "",
	// 						"Last Scanned Date");
	// 			}
	// 			if (asset.getVendor() != null && !asset.getVendor().equals(t.getVendor())) {
	// 				updateAssetHistory(asset.getAssetId(), asset.getVendor(), t.getVendor(), "Vendor");
	// 			}
	// 			if (asset.getCost() == t.getCost()) {
	// 				updateAssetHistory(asset.getAssetId(), asset.getCost() + "", t.getCost() + "", "Cost");
	// 			}

	// 		}

	// 	} catch (Exception e) {
	// 		logger.error(StringIteration.SPACE, e);
	// 	}

	// }


	public void getAssetTimeLine(Asset asset, Asset t) {
    try {
        if (asset != null && t != null) {

            if (!Objects.equals(asset.getAssetTag(), t.getAssetTag())) {
                updateAssetHistory(asset.getAssetId(), asset.getAssetTag(), t.getAssetTag(), "Asset Tag");
            }
            if (!Objects.equals(asset.getAssetName(), t.getAssetName())) {
                updateAssetHistory(asset.getAssetId(), asset.getAssetName(), t.getAssetName(), "Asset Name");
            }
            if (!Objects.equals(asset.getDescription(), t.getDescription())) {
                updateAssetHistory(asset.getAssetId(), asset.getDescription(), t.getDescription(), "Description");
            }
            if (!Objects.equals(asset.getAssetImage(), t.getAssetImage())) {
                updateAssetHistory(asset.getAssetId(), asset.getAssetImage(), t.getAssetImage(), "Asset Image");
            }
            if (!Objects.equals(asset.getCategory(), t.getCategory())) {
                updateAssetHistory(asset.getAssetId(), asset.getCategory(), t.getCategory(), "Category");
            }
            if (!Objects.equals(asset.getAssetState(), t.getAssetState())) {
                updateAssetHistory(asset.getAssetId(), asset.getAssetState(), t.getAssetState(), "Asset State");
            }
            if (!Objects.equals(asset.getSite(), t.getSite())) {
                updateAssetHistory(asset.getAssetId(), asset.getSite(), t.getSite(), "Site");
            }
            if (!Objects.equals(asset.getModel(), t.getModel())) {
                updateAssetHistory(asset.getAssetId(), asset.getModel(), t.getModel(), "Model");
            }
            if (!Objects.equals(asset.getManufacturer(), t.getManufacturer())) {
                updateAssetHistory(asset.getAssetId(), asset.getManufacturer(), t.getManufacturer(), "Manufacturer");
            }
            if (!Objects.equals(asset.getSerialNumber(), t.getSerialNumber())) {
                updateAssetHistory(asset.getAssetId(), asset.getSerialNumber(), t.getSerialNumber(), "Serial Number");
            }
            if (!Objects.equals(asset.getPurchasedOn(), t.getPurchasedOn())) {
                updateAssetHistory(asset.getAssetId(),
                        asset.getPurchasedOn() + "", t.getPurchasedOn() + "", "Purchased On");
            }
            if (!Objects.equals(asset.getVendor(), t.getVendor())) {
                updateAssetHistory(asset.getAssetId(), asset.getVendor(), t.getVendor(), "Vendor");
            }
            if (!Objects.equals(asset.getDepartment(), t.getDepartment())) {
                updateAssetHistory(asset.getAssetId(), asset.getDepartment(), t.getDepartment(), "Department");
            }
            if (!Objects.equals(asset.getBuilding(), t.getBuilding())) {
                updateAssetHistory(asset.getAssetId(), asset.getBuilding(), t.getBuilding(), "Building");
            }
            if (!Objects.equals(asset.getRoom(), t.getRoom())) {
                updateAssetHistory(asset.getAssetId(), asset.getRoom(), t.getRoom(), "Room");
            }
            if (!Objects.equals(asset.getAssignedTo(), t.getAssignedTo())) {
                updateAssetHistory(asset.getAssetId(), asset.getAssignedTo(), t.getAssignedTo(), "Assigned To");
            }
            if (!Objects.equals(asset.getFundingSource(), t.getFundingSource())) {
                updateAssetHistory(asset.getAssetId(), asset.getFundingSource(), t.getFundingSource(), "FundingSource");
            }
            if (!Objects.equals(asset.getDueDate(), t.getDueDate())) {
                updateAssetHistory(asset.getAssetId(), asset.getDueDate() + "", t.getDueDate() + "", "Due Date");
            }
            if (!Objects.equals(asset.getLastScannedDate(), t.getLastScannedDate())) {
                updateAssetHistory(asset.getAssetId(),
                        asset.getLastScannedDate() + "", t.getLastScannedDate() + "", "Last Scanned Date");
            }
            if (!Objects.equals(asset.getDisposedDate(), t.getDisposedDate())) {
                updateAssetHistory(asset.getAssetId(),
                        asset.getDisposedDate() + "", t.getDisposedDate() + "", "Disposed Date");
            }
            if (!Objects.equals(asset.getLifecycleStatus(), t.getLifecycleStatus())) {
                updateAssetHistory(asset.getAssetId(),
                        asset.getLifecycleStatus(), t.getLifecycleStatus(), "Lifecycle Status");
            }
            if (!Objects.equals(asset.getSeizedDate(), t.getSeizedDate())) {
                updateAssetHistory(asset.getAssetId(),
                        asset.getSeizedDate() + "", t.getSeizedDate() + "", "Seized Date");
            }
            if (!Objects.equals(asset.getForfeitedDate(), t.getForfeitedDate())) {
                updateAssetHistory(asset.getAssetId(),
                        asset.getForfeitedDate() + "", t.getForfeitedDate() + "", "Forfeited Date");
            }
            if (!Objects.equals(asset.getDisposalApprovedDate(), t.getDisposalApprovedDate())) {
                updateAssetHistory(asset.getAssetId(),
                        asset.getDisposalApprovedDate() + "", t.getDisposalApprovedDate() + "", "Disposal Approved Date");
            }
            if (!Objects.equals(asset.getLifecycleStatusNotes(), t.getLifecycleStatusNotes())) {
                updateAssetHistory(asset.getAssetId(),
                        asset.getLifecycleStatusNotes(), t.getLifecycleStatusNotes(), "Lifecycle Status Notes");
            }
            if (!Objects.equals(asset.getDateAcquired(), t.getDateAcquired())) {
                updateAssetHistory(asset.getAssetId(),
                        asset.getDateAcquired() + "", t.getDateAcquired() + "", "Date Acquired");
            }
            if (!Objects.equals(asset.getDepreciationMethod(), t.getDepreciationMethod())) {
                updateAssetHistory(asset.getAssetId(),
                        asset.getDepreciationMethod(), t.getDepreciationMethod(), "Depreciation Method");
            }
            if (!Objects.equals(asset.getSalvageValue(), t.getSalvageValue())) {
                updateAssetHistory(asset.getAssetId(),
                        asset.getSalvageValue() + "", t.getSalvageValue() + "", "Salvage Value");
            }
            if (!Objects.equals(asset.getAssetLife(), t.getAssetLife())) {
                updateAssetHistory(asset.getAssetId(),
                        asset.getAssetLife() + "", t.getAssetLife() + "", "Asset Life");
            }
            if (!Objects.equals(asset.getDepreciateRate(), t.getDepreciateRate())) {
                updateAssetHistory(asset.getAssetId(),
                        asset.getDepreciateRate() + "", t.getDepreciateRate() + "", "Depreciate Rate");
            }
            if (!Objects.equals(asset.getCost(), t.getCost())) {
                updateAssetHistory(asset.getAssetId(), asset.getCost() + "", t.getCost() + "", "Cost");
            }
            if (asset.isDepreciation() != t.isDepreciation()) {
                updateAssetHistory(asset.getAssetId(),
                        asset.isDepreciation() + "", t.isDepreciation() + "", "Depreciation Enabled");
            }
            if (!Objects.equals(asset.getAssociate(), t.getAssociate())) {
                updateAssetHistory(asset.getAssetId(),
                        asset.getAssociate() + "", t.getAssociate() + "", "Associate");
            }
            if (!Objects.equals(asset.getAssetTypeId(), t.getAssetTypeId())) {
                updateAssetHistory(asset.getAssetId(), asset.getAssetTypeId(), t.getAssetTypeId(), "Asset Type");
            }
        }
    } catch (Exception e) {
        logger.error("Error building asset timeline for assetId={}", asset != null ? asset.getAssetId() : null, e);
    }
}

// public void updateAssetHistory1(String assetId, String chFrom, String chTo, String modified) {
	// 	User user = userRepository.findByEmail(SecurityUtil.getUserName());
	// 	if (user != null) {
	// 		AssetHistory line = new AssetHistory();
	// 		line.setChangeFrom(chFrom + "");
	// 		line.setChangeTo(chTo + "");
	// 		line.setModified(modified);
	// 		line.setTimelineId(CommonUtil.getID());
	// 		line.setAssetId(assetId);
	// 		line.setActionBy(user.getFirstName() + " " + user.getLastName());
	// 		line.setChangeOn(CommonUtil.getLocalDateTime());
	// 		line.setEvent("Asset edit");
	// 		lineRepository.save(line);
	// 	}
	// }
public void updateAssetHistory(String assetId, String chFrom, String chTo, String modified, String event) {
    User user = userRepository.findByEmail(SecurityUtil.getUserName());
    if (user != null) {
        AssetHistory line = new AssetHistory();
        line.setChangeFrom(chFrom + "");
        line.setChangeTo(chTo + "");
        line.setModified(modified);
        line.setTimelineId(CommonUtil.getID());
        line.setAssetId(assetId);
        line.setActionBy(user.getFirstName() + " " + user.getLastName());
        line.setChangeOn(CommonUtil.getLocalDateTime());
        line.setEvent(event);
        lineRepository.save(line);
    } else {
        logger.warn("Could not record asset history for assetId={} — no user found for '{}'",
                assetId, SecurityUtil.getUserName());
    }
}

public void updateAssetHistory(String assetId, String chFrom, String chTo, String modified) {
    updateAssetHistory(assetId, chFrom, chTo, modified, "Asset Edit");
}

public void logAssetCreation(Asset asset) {
    try {
        updateAssetHistory(asset.getAssetId(), null, null, "Asset Created", "Asset Create");
    } catch (Exception e) {
        logger.error("Error logging asset creation for assetId={}", asset.getAssetId(), e);
    }
}
	public void depreciationCalculation(Asset asset) {
		try {
			if (asset != null) {
				int cost = asset.getCost();
				Double salvageValue = asset.getSalvageValue();
				int life = asset.getAssetLife();
				// String lastyear = (LocalDate.now().getYear()) + "";/

				int mon = 12;
				Double val;
				Double dep;
				int remind;
				Double l;
				// Calendar dateCal = Calendar.getInstance();
				
				// dateCal.setTime(asset.getDateAcquired());
				// int month = 12 - dateCal.get(Calendar.MONTH);
				Calendar dateCal = Calendar.getInstance();
				dateCal.setTime(asset.getDateAcquired());
				int month = 12 - dateCal.get(Calendar.MONTH);
				int acquiredYear = dateCal.get(Calendar.YEAR);  
				String lastyear = acquiredYear + ""; 
				Calendar cal = Calendar.getInstance();
				if (asset.getDepreciationMethod().equals("Straight Line")) {
					if (asset.getAssetLife() != 0) {
						val = ((cost - salvageValue) / life);
						int dayOfMonth = dateCal.get(Calendar.DAY_OF_MONTH);
						if (dayOfMonth > 1) {
							double mondep = val * (month - 1);
							double oneday = val / cal.getActualMaximum(Calendar.DATE);
							Double res = oneday * (cal.getActualMaximum(Calendar.DATE) - dayOfMonth);
							dep = mondep + res;
						} else {
							dep = val * month;
						}
						remind = asset.getAssetLife() - month;
					} else {
						val = ((cost - salvageValue) / asset.getDepreciateRate());
						Double res = val / 12;
						l = ((cost - salvageValue) / val) * 12;
						int dayOfMonth = dateCal.get(Calendar.DAY_OF_MONTH);
						if (dayOfMonth > 1) {
							double mondep = res * (month - 1);
							double oneday = res / cal.getActualMaximum(Calendar.DATE);
							Double res1 = oneday * (cal.getActualMaximum(Calendar.DATE) - dayOfMonth);
							dep = res1 + mondep;
						} else {
							dep = res * month;
						}
						int s = (int) Math.round(l);
						remind = s - month;
					}
					Double assetValue = asset.getCost() - dep;

					// depreciate(asset.getAssetId(), dep, assetValue, dep, remind, LocalDateTime.now().getYear() + "");
                    depreciate(asset.getAssetId(), dep, assetValue, dep, remind, acquiredYear + "");
					Depreciation depreciations = depreciationRepository.findByAssetIdAndYear(asset.getAssetId(),
							lastyear);

					if (depreciations != null) {
						Double value = depreciations.getAssetValue();
						for (depreciations.getAssetValue(); depreciations != null && value != null
								&& value > asset.getSalvageValue() && depreciations.getRemainderLife() != 0;) {

							if (asset.getAssetLife() != 0) {
								val = ((cost - salvageValue) / life);

								dep = val * mon;
							} else {
								val = (cost - salvageValue) / asset.getDepreciateRate();
								dep = (val / 12) * mon;
							}
							Double acc = dep + depreciations.getAccDepreciation();
							Double assetValue1 = asset.getCost() - acc;
							int remind1 = depreciations.getRemainderLife() - mon;
							int y = Integer.parseInt(depreciations.getYear());
							if (assetValue1 > asset.getSalvageValue()) {
								depreciate(asset.getAssetId(), dep, assetValue1, acc, remind1, (y + 1) + "");
							}

							depreciations = depreciationRepository.findByAssetIdAndYear(asset.getAssetId(), y + 1 + "");

							if (depreciations != null) {
								value = depreciations.getAssetValue();

								if (depreciations.getRemainderLife() < mon) {

									System.err.println("---work---");
									if (asset.getAssetLife() != 0) {
										val = ((cost - salvageValue) / life);
										System.err.println("val--last-->" + val);
										dep = val * depreciations.getRemainderLife();
										System.err.println("dep--last-->" + dep);
									} else {
										val = (cost - salvageValue) / asset.getDepreciateRate();
										System.err.println("val--last-->" + val);
										dep = (val / 12) * depreciations.getRemainderLife();
										System.err.println("dep--last-->" + dep);
									}
									acc = dep + depreciations.getAccDepreciation();
									assetValue1 = asset.getCost() - acc;
									System.err.println("assetValue1--last-->" + assetValue1);
									remind1 = 0;
									System.err.println("remind1--last-->" + remind1);
									int as = (int) Math.round(assetValue1);
									System.err.println("as---------->" + as);
									int s = (int) Math.round(salvageValue);
									System.err.println("s----->" + s);
									y = Integer.parseInt(depreciations.getYear());
									if (as == (s) && dep != 0) {
										System.err.println("depreciate----final--->");
										depreciate(asset.getAssetId(), dep, assetValue1, acc, remind1, (y + 1) + "");
									}
								}
							}

						}
					}
				}
				if (asset.getDepreciationMethod().equals("Double Declining Balance")
						|| asset.getDepreciationMethod().equals("150% Declining Balance")) {

					System.err.println("asset---->" + asset);
					if (asset.getDepreciationMethod().equals("Double Declining Balance")) {
						val = (double) ((cost / life) * 2);
					} else {

						if (asset.getAssetLife() != 0) {
							val = (double) (cost / life);
						} else {
							val = (double) (cost / life);
							System.err.println("val---->" + val);
							Double res = val / 12;
							System.err.println("res---->" + res);

						}

					}

					System.err.println("val--->" + val);
					int dayOfMonth = dateCal.get(Calendar.DAY_OF_MONTH);
					if (dayOfMonth > 1) {
						double mondep = val * (month - 1);
						double oneday = val / cal.getActualMaximum(Calendar.DATE);
						Double res = oneday * (cal.getActualMaximum(Calendar.DATE) - dayOfMonth);
						dep = mondep + res;
						System.err.println("dep--->" + dep);
					} else {
						dep = val * month;
						System.err.println("dep--->" + dep);
					}
					Double assetValue = asset.getCost() - dep;
					System.err.println("assetValue---->" + assetValue);
					remind = asset.getAssetLife() - month;
					System.err.println("remind---->" + remind);
					depreciate(asset.getAssetId(), dep, assetValue, dep, remind, LocalDateTime.now().getYear() + "");

					Depreciation depreciations = depreciationRepository.findByAssetIdAndYear(asset.getAssetId(),
							lastyear);

					if (depreciations != null) {
						Double value = depreciations.getAssetValue();
						int asvalue = (int) Math.round(value);
						int salvalue = (int) Math.round(salvageValue);
						for (depreciations.getAssetValue(); depreciations != null && value != null
								&& asvalue > salvalue;) {
							// cost = depreciations.getAssetValue();
							if (asset.getDepreciationMethod().equals("Double Declining Balance")) {
								val = (double) ((cost / life) * 2);
							} else {
								val = (double) (cost / life);
							}

							System.err.println("val---->" + val);

							dep = val * mon;

							System.err.println("dep---->" + dep);

							Double acc = dep + depreciations.getAccDepreciation();
							Double assetValue1 = asset.getCost() - acc;
							System.err.println("value---2-->" + assetValue1);
							System.err.println("salvage---2-->" + asset.getSalvageValue());
							if (assetValue1 < asset.getSalvageValue()) {
								Double v = 0.0;
								Double ac = 0.0;
								Double av = 0.0;
								assetValue1 = value;
								System.err.println("value ---3-->" + value);
								for (int i = 1; assetValue1 > asset.getSalvageValue(); i++) {
									System.err.println("assetValue1--1--->" + assetValue1);
									v = dep;
									ac = acc;
									av = assetValue1;

									dep = val * i;
									acc = dep + depreciations.getAccDepreciation();
									assetValue1 = asset.getCost() - acc;

								}
								dep = v;
								acc = ac;
								assetValue1 = av;
								System.err.println("dep-5-->" + dep);
								System.err.println("acc--5-->" + acc);
								System.err.println("assetValue1--5-->" + assetValue1);
							}
							System.err.println("assetValue1---->" + assetValue1);
							int remind1 = depreciations.getRemainderLife() - mon;
							System.err.println("remind1---->" + remind1);
							int y = Integer.parseInt(depreciations.getYear());
							if (assetValue1 > asset.getSalvageValue()) {
								depreciate(asset.getAssetId(), dep, assetValue1, acc, remind1, (y + 1) + "");
							}

							depreciations = depreciationRepository.findByAssetIdAndYear(asset.getAssetId(), y + 1 + "");

							if (depreciations != null) {
								value = depreciations.getAssetValue();
								System.err.println("value--->" + value);
								System.err.println("asset.getSalvageValue()--" + asset.getSalvageValue());

								if (depreciations.getAssetValue() > asset.getSalvageValue()
										&& depreciations.getRemainderLife() < mon) {

									System.err.println("---work---");

									val = (double) ((cost / life) * 2);
									System.err.println("val--last-->" + val);
									dep = val * depreciations.getRemainderLife();
									System.err.println("dep--last-->" + dep);

									acc = dep + depreciations.getAccDepreciation();
									assetValue1 = asset.getCost() - acc;
									System.err.println("assetValue1--last-->" + assetValue1);
									remind1 = 0;
									System.err.println("remind1--last-->" + remind1);
									y = Integer.parseInt(depreciations.getYear());
									if (assetValue1.equals(asset.getSalvageValue()) && dep != 0) {
										depreciate(asset.getAssetId(), dep, assetValue1, acc, remind1, (y + 1) + "");
									}
								}
							}
							asvalue = assetValue1.intValue();
						}
					}
				}
				if (asset.getDepreciationMethod().equals("Sum of the Year's Digits")) {
					System.err.println("asset---->" + asset);
					life = life * mon;
					val = (double) (cost / life);
					int dayOfMonth = dateCal.get(Calendar.DAY_OF_MONTH);
					if (dayOfMonth > 1) {
						double mondep = val * (month - 1);
						double oneday = val / cal.getActualMaximum(Calendar.DATE);
						Double res = oneday * (cal.getActualMaximum(Calendar.DATE) - dayOfMonth);
						dep = mondep + res;
						System.err.println("dep---->" + dep);
					} else {
						dep = val * month;
						System.err.println("dep---->" + dep);
					}
					remind = (asset.getAssetLife() * mon) - month;
					Double assetValue = asset.getCost() - dep;
					System.err.println("assetValue---->" + assetValue);

					System.err.println("remind---->" + remind);
					depreciate(asset.getAssetId(), dep, assetValue, dep, remind, LocalDateTime.now().getYear() + "");

					Depreciation depreciations = depreciationRepository.findByAssetIdAndYear(asset.getAssetId(),
							lastyear);
					System.err.println("depreciations---->" + depreciations);
					if (depreciations != null) {
						Double value = depreciations.getAssetValue();
						int asvalue = (int) Math.round(value);
						int salvalue = (int) Math.round(salvageValue);
						Double assetValue1 = 0.0;
						Double acc = 0.0;
						int y = 0;
						for (depreciations.getAssetValue(); depreciations != null && value != null && asvalue > salvalue
								&& depreciations.getRemainderLife() != 0;) {
							System.err.println("assetval-1-->" + value);
							val = value / life;
							dep = val * mon;
							System.err.println("dep---1->" + dep);

							acc = dep + depreciations.getAccDepreciation();
							assetValue1 = asset.getCost() - acc;
							System.err.println("assetValue1---1->" + assetValue1);
							int remind1 = depreciations.getRemainderLife() - mon;
							System.err.println("remind1--1-->" + remind1);
							y = Integer.parseInt(depreciations.getYear());
							if (assetValue1 > asset.getSalvageValue()) {
								depreciate(asset.getAssetId(), dep, assetValue1, acc, remind1, (y + 1) + "");
							}

							depreciations = depreciationRepository.findByAssetIdAndYear(asset.getAssetId(), y + 1 + "");
							if (depreciations != null) {
								value = depreciations.getAssetValue();

							}
						}
						System.err.println("dep---fnl-->" + dep);
						System.err.println("acc--fnl--->" + acc);
						System.err.println("assetValue1---fnl-->" + assetValue1);
						System.err.println("y---fnl-->" + y);
						if (assetValue1 < salvalue) {
							depreciations = depreciationRepository.findByAssetIdAndYear(asset.getAssetId(), y + "");
							// Depreciation.class);
							System.err.println("----------deprecia---------" + depreciations);
							if (depreciations != null) {
								Double v = 0.0;
								Double ac = 0.0;
								Double av = 0.0;
								System.err.println("dep--val-------->" + depreciations.getAssetValue());
								assetValue1 = depreciations.getAssetValue();
								for (int i = 1; assetValue1 > asset.getSalvageValue(); i++) {
									v = dep;
									ac = acc;
									av = assetValue1;
									val = depreciations.getAssetValue() / life;
									dep = val * i;
									acc = dep + depreciations.getAccDepreciation();
									assetValue1 = asset.getCost() - acc;
									System.err.println("dep-5-->" + dep);
									System.err.println("acc--5-->" + acc);
									System.err.println("assetValue1--5-->" + assetValue1);
									System.err.println("-----------------------------------------");
								}
								dep = v;
								acc = ac;
								assetValue1 = av;

								System.err.println("dep--4-->" + dep);
								System.err.println("acc--4-->" + acc);
								System.err.println("assetValue1--4-->" + assetValue1);
								depreciate(asset.getAssetId(), dep, assetValue1, acc, 0, (y + 1) + "");
							}
						}
					}
				}
			}
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
	}

	public void depreciate(String assetId, Double dep, Double val, Double acc, int life, String year) {
		try {
			Depreciation depreciation = new Depreciation();
			depreciation.setDepreciationId(CommonUtil.getID());
			depreciation.setAssetId(assetId);
			depreciation.setDepreciation(CommonUtil.demicalFormate(dep));
			depreciation.setAssetValue(CommonUtil.demicalFormate(val));
			depreciation.setAccDepreciation(CommonUtil.demicalFormate(acc));
			depreciation.setYear(year);
			depreciation.setRemainderLife(life);
			depreciationRepository.save(depreciation);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}

	}

	public DepreciationChart getDepreciations(String assetId) {
		try {
			DepreciationChart dep = new DepreciationChart();
			List<Depreciation> list = new ArrayList<>();
			List<String> year = new ArrayList<>();
			List<Integer> value = new ArrayList<>();
			List<Depreciation> depreciations = depreciationRepository.findByAssetId(assetId);
			if (!depreciations.isEmpty()) {
				for (Depreciation depreciation : depreciations) {
					list.add(depreciation);
					year.add(depreciation.getYear());
					Double deps = depreciation.getAssetValue();
					value.add(deps.intValue());
				}
			}
			dep.setDepreciations(list);
			dep.setValues(value);
			dep.setYear(year);

			return dep;
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	public List<Asset> getAssociates(String assetId) {
		try {
			Optional<Asset> asset = repository.findById(assetId);
			if (asset.isPresent()) {
				List<Asset> assetList = new ArrayList<>();
				List<String> list = asset.get().getAssociate();
				if (!list.isEmpty()) {
					for (String l : list) {
						Optional<Asset> as = repository.findById(l);
						if (as.isPresent()) {
							assetList.add(as.get());
						}
					}
				}
				return assetList;
			}
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	public List<AssetHistory> assetAuditTimelineHistory(String assetId) {
		try {
			List<AssetHistory> assetHistories = assetHistoryRepository.findByAssetId(assetId);
			if (!assetHistories.isEmpty()) {
				return assetHistories;
			}
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	public List<Asset> getAssetList(String branchId) {
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if (user != null) {
				List<Asset> list = repository.findBySite(branchId);
				if (!list.isEmpty()) {
					return list;
				}
				List<Asset> list1 = repository.findByBuilding(branchId);
				if (!list1.isEmpty()) {
					return list1;
				}
				List<Asset> l = repository.findByRoom(branchId);
				if (!l.isEmpty()) {
					return l;
				}
			}

		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	public void updateKey(Map<String, BiConsumer<Asset, Cell>> columnPropertyMapping) {
		columnPropertyMapping.put("assetName", (asset, cell) -> asset.setAssetName(cell.getStringCellValue()));
		// columnPropertyMapping.put("serialNumber",
		// 		(asset, cell) -> asset.setSerialNumber(String.valueOf(cell.getNumericCellValue())));
		
		 columnPropertyMapping.put("serialNumber", (asset, cell) -> {
        String val = cell.getCellType() == CellType.NUMERIC
            ? String.valueOf((long) cell.getNumericCellValue())
            : cell.getStringCellValue();
        asset.setSerialNumber(val);
    });
		columnPropertyMapping.put("description", (asset, cell) -> asset.setDescription(cell.getStringCellValue()));
		// columnPropertyMapping.put("assetState", (asset, cell) -> asset.setAssetState(cell.getStringCellValue()));
		columnPropertyMapping.put("assetState", (asset, cell) -> {
			String stateName = cell.getStringCellValue().trim();
			List<AssetState> matches = assetStateRepo.findByAssetStateIgnoreCase(stateName);
			if (!matches.isEmpty()) {
				asset.setAssetState(matches.get(0).getAssetStateId());
			}
		});
		// columnPropertyMapping.put("site", (asset, cell) -> asset.setSite(cell.getStringCellValue()));
					
			columnPropertyMapping.put("site", (asset, cell) -> {
				String siteName = cell.getStringCellValue().trim();
				List<Site> matches = siteRepository.findBySiteNameIgnoreCase(siteName);
				System.out.println("SITE lookup=[" + siteName + "] matches=" + matches.size());
				if (!matches.isEmpty()) asset.setSite(matches.get(0).getSiteId());
			});
		// columnPropertyMapping.put("model", (asset, cell) -> asset.setModel(cell.getStringCellValue()));
		columnPropertyMapping.put("model", (asset, cell) -> {
			List<Model> matches = modelRepository.findByModelNameIgnoreCase(cell.getStringCellValue().trim());
			if (!matches.isEmpty()) asset.setModel(matches.get(0).getModelCode());
		});
		columnPropertyMapping.put("manufacturer", (asset, cell) -> asset.setManufacturer(cell.getStringCellValue()));
		columnPropertyMapping.put("purchasedOn", (asset, cell) -> asset.setPurchasedOn(LocalDateTime.now()));
		// columnPropertyMapping.put("vendor", (asset, cell) -> asset.setVendor(cell.getStringCellValue()));
		columnPropertyMapping.put("vendor", (asset, cell) -> {
			List<Vendor> matches = vendorRepo.findByNameIgnoreCase(cell.getStringCellValue().trim());
			if (!matches.isEmpty()) asset.setVendor(matches.get(0).getVendorId());
		});
		columnPropertyMapping.put("cost", (asset, cell) -> asset.setCost((int) cell.getNumericCellValue()));
		// columnPropertyMapping.put("department", (asset, cell) -> asset.setDepartment(cell.getStringCellValue()));
		columnPropertyMapping.put("department", (asset, cell) -> {
			String deptName = cell.getStringCellValue().trim();
			List<Department> matches = departmentRepo.findByDepartmentNameIgnoreCase(deptName);
			System.out.println("DEPT lookup=[" + deptName + "] matches=" + matches.size());
			if (!matches.isEmpty()) asset.setDepartment(matches.get(0).getDepartmentId());
		});

		// columnPropertyMapping.put("building", (asset, cell) -> asset.setBuilding(cell.getStringCellValue()));
		columnPropertyMapping.put("building", (asset, cell) -> {
			List<Building> matches = buildingrepo.findByBuildingNameIgnoreCase(cell.getStringCellValue().trim());
			if (!matches.isEmpty()) asset.setBuilding(matches.get(0).getBuildingId());
		});
		columnPropertyMapping.put("room", (asset, cell) -> asset.setRoom(cell.getStringCellValue()));
		columnPropertyMapping.put("assignedTo", (asset, cell) -> asset.setAssignedTo(cell.getStringCellValue()));
		columnPropertyMapping.put("fundingSource", (asset, cell) -> asset.setFundingSource(cell.getStringCellValue()));
		columnPropertyMapping.put("dueDate", (asset, cell) -> asset.setDueDate(new Date()));
		columnPropertyMapping.put("depreciationMethod",
				(asset, cell) -> asset.setDepreciationMethod(cell.getStringCellValue()));
		columnPropertyMapping.put("salvageValue", (asset, cell) -> asset.setSalvageValue(cell.getNumericCellValue()));
		columnPropertyMapping.put("assetLife", (asset, cell) -> asset.setAssetLife((int) cell.getNumericCellValue()));
		columnPropertyMapping.put("depreciation", (asset, cell) -> asset.setDepreciation(cell.getBooleanCellValue()));
		columnPropertyMapping.put("depreciateRate",
				(asset, cell) -> asset.setDepreciateRate((int) cell.getNumericCellValue()));
		// columnPropertyMapping.put("category", (asset, cell) -> asset.setCategory(cell.getStringCellValue()));
		columnPropertyMapping.put("assetType", (asset, cell) -> {
			String typeName = cell.getStringCellValue().trim();
			List<AssetType> matches = assetTypeRepository.findByAssetTypeIgnoreCase(typeName);
			if (!matches.isEmpty()) {
				asset.setAssetTypeId(matches.get(0).getId()); // confirm getId() matches actual PK getter
			}
		});
		columnPropertyMapping.put("category", (asset, cell) -> {
		List<AssetClassification> matches = assetClassificationRepository.findByDescriptionIgnoreCase(cell.getStringCellValue().trim());
			if (!matches.isEmpty()) asset.setCategory(matches.get(0).getCategoryId());
		});

	}


	
	public ResponseEntity<FileImportResponse> fileReader(MultipartFile file, String sheetIndex)
        throws FileNotFoundException, IOException {

    User user = userRepository.findByEmail(SecurityUtil.getUserName());

    if (user != null) {

        FileInputStream fileInputStream = new FileInputStream(convertMultiPartToFile(file));
        XSSFWorkbook workbook = new XSSFWorkbook(fileInputStream);
        List<Asset> assets = new ArrayList<>();
		
        XSSFSheet sheet = workbook.getSheetAt(Integer.parseInt(sheetIndex));
        Map<String, BiConsumer<Asset, Cell>> columnPropertyMapping = new HashMap<>();
        updateKey(columnPropertyMapping);

        int rowIndex = 0;
        for (Row row : sheet) {
            if (rowIndex == 0) { rowIndex++; continue; }

            Asset asset = new Asset();
            for (Cell cell : row) {
                int columnIndex = cell.getColumnIndex();
                String columnName = sheet.getRow(0).getCell(columnIndex).getStringCellValue();
                if (columnPropertyMapping.containsKey(columnName.trim())) {
                    columnPropertyMapping.get(columnName).accept(asset, cell);
                    asset.setCreatedOn(new Date());
                }
            }

            
            // if (asset.getAssetName() == null || asset.getAssetName().isBlank() ||
            //     asset.getSerialNumber() == null || asset.getSerialNumber().isBlank()) {
            //     rowIndex++;
            //     continue;
            // }
			if (asset.getAssetName() == null || asset.getAssetName().isBlank() ||
				asset.getAssetState() == null || asset.getAssetState().isBlank() ||
				asset.getAssetTypeId() == null || asset.getAssetTypeId().isBlank() ||
				asset.getCategory() == null || asset.getCategory().isBlank() ||
				asset.getSerialNumber() == null || asset.getSerialNumber().isBlank() ||
				asset.getDepartment() == null || asset.getDepartment().isBlank() ||
				asset.getSite() == null || asset.getSite().isBlank() ||
				asset.getBuilding() == null || asset.getBuilding().isBlank() ||
				asset.getFundingSource() == null || asset.getFundingSource().isBlank() ||
				asset.getCost() == null) {
				rowIndex++;
				continue;
			}

            assets.add(asset);
            rowIndex++;
        }
        fileInputStream.close();
        workbook.close();

        if (!CollectionUtils.isNullOrEmpty(assets)) {

            List<String> duplicateSerials = new ArrayList<>();
            List<String> duplicateNames   = new ArrayList<>();
            List<Asset>  newAssets        = new ArrayList<>();

            for (Asset asset : assets) {
                boolean isDuplicateSerial = asset.getSerialNumber() != null &&
                        repository.existsBySerialNumber(asset.getSerialNumber());
                boolean isDuplicateName = asset.getAssetName() != null &&
                        repository.existsByAssetNameIgnoreCase(asset.getAssetName());

                if (isDuplicateSerial) duplicateSerials.add(asset.getSerialNumber());
                if (isDuplicateName)   duplicateNames.add(asset.getAssetName());

                if (!isDuplicateSerial && !isDuplicateName) {
                    newAssets.add(asset);
                }
            }

           
            if (newAssets.isEmpty()) {
                return ResponseEntity.status(HttpStatus.CONFLICT).body(
                    new FileImportResponse(
                        "FAILED",
                        "Import failed. All " + assets.size() + " records already exist. No data was saved.",
                        0,
                        assets.size(),
                        duplicateSerials,
                        duplicateNames,
                        new ArrayList<>()
                    )
                );
            }

            
            for (Asset asset : newAssets) {
			    CommonUtil.setCreatedOn(asset);
				// asset.setCreatedBy(user.getUserId());
				// asset.setModifiedBy(user.getUserId());
				asset.setCreatedBy(user.getEmail());  
                asset.setModifiedBy(user.getEmail());
                asset.setAssetId(generateAssetId());
                repository.save(asset);
            }

         
            if (!duplicateSerials.isEmpty() || !duplicateNames.isEmpty()) {
                return ResponseEntity.status(HttpStatus.OK).body(
                    new FileImportResponse(
                        "PARTIAL",
                        newAssets.size() + " record(s) saved successfully. " +
                        duplicateSerials.size() + " duplicate record(s) were skipped.",
                        newAssets.size(),
                        duplicateSerials.size(),
                        duplicateSerials,
                        duplicateNames,
                        newAssets
                    )
                );
            }

            
            return ResponseEntity.status(HttpStatus.OK).body(
                new FileImportResponse(
                    "SUCCESS",
                    "Import successful. All " + newAssets.size() + " records saved.",
                    newAssets.size(),
                    0,
                    new ArrayList<>(),
                    new ArrayList<>(),
                    newAssets
                )
            );
        }
    }

    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
        new FileImportResponse(
            "FAILED", "No valid data found in the uploaded file.",
            0, 0, new ArrayList<>(), new ArrayList<>(), new ArrayList<>()
        )
    );
}
	private String generateAssetId() {
    String maxId = repository.findMaxAssetId();
    if (maxId == null) {
        return "AST000001"; 
    }
   
    String numericPart = maxId.replaceAll("[^0-9]", "");
    int nextNumber = Integer.parseInt(numericPart) + 1;
    return String.format("AST%06d", nextNumber); 
}
			
	private File convertMultiPartToFile(MultipartFile file) throws IOException {
		File convFile = new File(file.getOriginalFilename());
		FileOutputStream fos = new FileOutputStream(convFile);
		fos.write(file.getBytes());
		fos.close();
		return convFile;
	}

	public Result<AssetDetailDTO> mappedByAsset(String assetId) {
		Result<AssetDetailDTO> result = new Result<AssetDetailDTO>();
		AssetDetailDTO assetDetail = new AssetDetailDTO();
		List<String> tuples = repository.findAssetDetails(assetId);
		if (!tuples.isEmpty()) {
			for (String data : tuples) {
				if (data.contains("_IA") || data.contains("_CN") || data.contains("_SP") || data.contains("_WA")|| data.contains("_SV")) {
					String serviceTypeId = data.contains("_SV") ? data.split("_")[0] : null;
					String insuranceId = data.contains("_IA") ? data.split("_")[0] : null;
					String contractId = data.contains("_CN") ? data.split("_")[0] : null;
					String spareId = data.contains("_SP") ? data.split("_")[0] : null;
					String warrantyId = data.contains("_WA") ? data.split("_")[0] : null;
					if (contractId != null) {
						Optional<Contract> contracts = contractService.findById(contractId);
						assetDetail.getContract().add(contracts.isPresent() ? contracts.get() : null);
					}
					// if (spareId != null) {
					// 	Optional<Spare> spares = spareService.findById(spareId);
					// 	assetDetail.getSpare().add(spares.isPresent() ? spares.get() : null);
					// }
					
					if (spareId != null) {
						Optional<Spare> spares = spareService.findById(spareId);
						if (spares.isPresent()) {
							Spare spare = spares.get();

						
							SpareAssetMapping mapping = spareAssetMappingRepository
															.findBySpareIdAndAssetId(spareId, assetId);
							if (mapping != null && mapping.getPartQuantity() != null) {
								spare.setPartQuantity(mapping.getPartQuantity()); 
							}

							assetDetail.getSpare().add(spare);
						} else {
							assetDetail.getSpare().add(null);
						}
					}
					if (insuranceId != null) {
						Optional<Insurance> insurance = insuranceService.findById(insuranceId);
						assetDetail.getInsurance().add(insurance.isPresent() ? insurance.get() : null);
					}
					if (warrantyId != null) {
						Optional<Warranty> warranty = warrantyService.findById(warrantyId);
						assetDetail.getWarranty().add(warranty.isPresent() ? warranty.get() : null);
					}
					 if (serviceTypeId != null) {
                    Optional<VendorServiceType> serviceType = serviceTypeRepository.findById(serviceTypeId);
                    assetDetail.getService().add(serviceType.isPresent() ? serviceType.get() : null);
                }
					result.setCode(StringIteration.SUCCESS_CODE2);
					result.setMessage(StringIteration.SUCCESS_MESSAGE);
					result.setData(assetDetail);
				}
			}
		} else {
			result.setMessage("Something went wrong");
			result.setCode(StringIteration.ERROR_CODE1);
		}

		return result;
	}

	public Result<AssetDetailDTO> findAvailableListByAssetId() {
		Result<AssetDetailDTO> result = new Result<AssetDetailDTO>();
		AssetDetailDTO assetDetail = new AssetDetailDTO();
		List<Asset> assets = findAll();
		assetDetail.getAssets().addAll(CollectionUtils.isNullOrEmpty(assets) ? new ArrayList<Asset>() : assets);
		List<Spare> spares = spareService.findAll();
		assetDetail.getAvailableSpare().addAll(CollectionUtils.isNullOrEmpty(spares) ? new ArrayList<Spare>() : spares);
		List<Contract> contracts = contractService.findAll();
		assetDetail.getAvailableContract()
				.addAll(CollectionUtils.isNullOrEmpty(contracts) ? new ArrayList<Contract>() : contracts);
		List<Insurance> insurances = insuranceService.findAll();
		assetDetail.getAvailableInsurance()
				.addAll(CollectionUtils.isNullOrEmpty(insurances) ? new ArrayList<Insurance>() : insurances);
		List<Warranty> warranty = warrantyService.findAll();
		assetDetail.getAvailableWarranty()
				.addAll(CollectionUtils.isNullOrEmpty(warranty) ? new ArrayList<Warranty>() : warranty);
		result.setCode(StringIteration.SUCCESS_CODE2);
		result.setMessage(StringIteration.SUCCESS_MESSAGE);
		result.setData(assetDetail);

		return result;
	}

	public Result<AssetDetailDTO> findAvailableListByAssetId(String assetId) {
    Result<AssetDetailDTO> result = new Result<AssetDetailDTO>();
    AssetDetailDTO assetDetail = new AssetDetailDTO();


   List<String> mappedInsuranceIds = assetMappingRepository
        .findByAssetId(assetId)
        .stream()
        .map(InsuranceAssetMapping::getInsuranceId)
        .collect(Collectors.toList());

    List<Asset> assets = findAll();
    assetDetail.getAssets()
            .addAll(CollectionUtils.isNullOrEmpty(assets) ? new ArrayList<>() : assets);

    List<Spare> spares = spareService.findAll();
    assetDetail.getAvailableSpare()
            .addAll(CollectionUtils.isNullOrEmpty(spares) ? new ArrayList<>() : spares);

    List<Contract> contracts = contractService.findAll();
    assetDetail.getAvailableContract()
            .addAll(CollectionUtils.isNullOrEmpty(contracts) ? new ArrayList<>() : contracts);

   
    List<Insurance> insurances = insuranceService.findAll();
    assetDetail.getAvailableInsurance()
            .addAll(CollectionUtils.isNullOrEmpty(insurances) ? new ArrayList<>() :
            insurances.stream()
                    .filter(i -> !mappedInsuranceIds.contains(i.getInsuranceId()))
                    .collect(Collectors.toList()));

    List<Warranty> warranty = warrantyService.findAll();
    assetDetail.getAvailableWarranty()
            .addAll(CollectionUtils.isNullOrEmpty(warranty) ? new ArrayList<>() : warranty);

    result.setCode(StringIteration.SUCCESS_CODE2);
    result.setMessage(StringIteration.SUCCESS_MESSAGE);
    result.setData(assetDetail);
    return result;
}
	// @Scheduled(initialDelay = 2000, fixedDelay = Long.MAX_VALUE)
	// public void notifyUserWarranty() {
	//
	// NotificationTemplate notification =
	// notificationRepository.findById("ASSET_EXPIRY");
	//
	// if (notification != null) {
	// User u = userRepository.findByEmail("rajirajsabari15@gmail.com");
	// if (u != null) {
	// List<Warranty> warr = warrantyRepository.findByOrgId(u.getOrgId());
	// if (!warr.isEmpty()) {
	//
	// warr.stream().forEach(data -> {
	//
	// long daysDifference = ChronoUnit.DAYS.between(LocalDateTime.now(),
	// data.getExpiryDate());
	// System.err.println(daysDifference);
	//
	// if (daysDifference == 7) {
	// Optional<Asset> asset = assetRepository.findById(data.getAssetId());
	//
	// if (asset.isPresent()) {
	// DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd
	// HH:mm:ss");
	// VelocityContext context = new VelocityContext();
	// context.put("assetId", asset.get().getAssetId());
	// context.put("assetName", asset.get().getAssetName());
	// context.put("days", data.getDuration());
	// context.put("expiryDate", data.getExpiryDate().format(formatter));
	// StringWriter swOut = new StringWriter();
	// String templateStr = notification.getNotificationTemplate();
	// Velocity.evaluate(context, swOut, "log tag name", templateStr);
	// notificationService.notifications(u.getUserId(), notification.getSubject(),
	// swOut.toString(), " ");
	// System.err.println("email print " + swOut.toString());
	// }
	//
	// }
	// System.err.println("NOT TRIGGERED");
	// });
	//
	// }
	//
	// }
	// }
	//
	// }

	public List<Asset> findByFilters(DashboardFilterData filterData) {
		List<Asset> assets = assetRepository.findByFilters(filterData);
		return assets;
	}

	public int getActiveAssetCount(DashboardFilterData filterData) {
		return assetRepository.countOfActiveAssetByFilters(filterData);
	}

	public Result<Asset> mapBarcodeToAsset(Asset data) {
		User user = userRepository.findByEmail(SecurityUtil.getUserName());
		Result<Asset> result = new Result<Asset>();
		;

		if (user != null) {
			Asset asset = assetRepository.findByAssetTag(data.getAssetTag());

			if (asset != null) {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage(StringIteration.ALREADYEXIST);
				result.setData(null);
				return result;
			}

			Asset asset1 = assetRepository.findBySerialNumber(data.getSerialNumber());

			if (asset1 != null) {

				asset1.setAssetTag(data.getAssetTag());
				assetRepository.save(asset1);
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setMessage(StringIteration.UPDATEDSUCCESSFULLY);
				result.setData(asset1);
				return result;
			}

		}

		return result;
	}

	// public Page<Asset> assetPagination(PageRequestData t) {
	// 	  Pageable pageable = PageRequest.of(
	// 	            t.getPage(),
	// 	            t.getSize()
	// 	    );

	// 	    if (t.getSearch() != null && !t.getSearch().isEmpty() && !"".equalsIgnoreCase(t.getSearch()) ) {
	// 	        return assetRepository.findBySearchData(t.getSearch(), pageable);
	// 	    } else {
	// 	        return assetRepository.findAllPages(pageable);
	// 	    }
			
	// }


// public Page<Asset> assetPagination(PageRequestData t) {
//     Pageable pageable = PageRequest.of(
//             t.getPage(),
//             t.getSize()
//     );

//     Page<Asset> assetPage;

//     if (t.getSearch() != null && !t.getSearch().isEmpty() && !"".equalsIgnoreCase(t.getSearch())) {
//         assetPage = assetRepository.findBySearchData(t.getSearch(), pageable);
//     } else {
//         assetPage = assetRepository.findAllPages(pageable);
//     }

//     assetPage.getContent().forEach(asset -> {
      
//         if (asset.getAssetStateObj() != null) {
//             asset.setStateName(asset.getAssetStateObj().getAssetState());
//         }
//         if (asset.getCategory() != null) {
//             // assetClassificationRepository.findById(asset.getCategory())
//             //     .ifPresent(classification -> asset.setCategoryName(classification.getDescription()));
// 			assetClassificationRepository.findFirstByCategoryId(asset.getCategory())
//     .ifPresent(c -> asset.setCategoryName(c.getDescription()));
//         }
// 		if (asset.getModel() != null) {
// 			Model model = modelService.getByModelCode(asset.getModel());
// 			if (model != null) {
// 				asset.setModelName(model.getModelName());
// 				asset.setManfacturerName(model.getMakeCode());
// 			}
// 		}
//     });

//     return assetPage;
// }
public Page<Asset> assetPagination(PageRequestData t) {
    Pageable pageable = PageRequest.of(t.getPage(), t.getSize());

    
    String search      = (t.getSearch()      != null && !t.getSearch().trim().isEmpty())      ? t.getSearch().trim()      : null;
    String categoryId  = (t.getCategoryId()  != null && !t.getCategoryId().trim().isEmpty())  ? t.getCategoryId().trim()  : null;
    String assetStateId = (t.getAssetStateId() != null && !t.getAssetStateId().trim().isEmpty()) ? t.getAssetStateId().trim() : null;

    Page<Asset> assetPage = assetRepository.findByFilters(search, categoryId, assetStateId, pageable);

    assetPage.getContent().forEach(asset -> {
        if (asset.getAssetStateObj() != null) {
            asset.setStateName(asset.getAssetStateObj().getAssetState());
        }
        if (asset.getCategory() != null) {
            assetClassificationRepository.findFirstByCategoryId(asset.getCategory())
                .ifPresent(c -> asset.setCategoryName(c.getDescription()));
        }
        if (asset.getModel() != null) {
            Model model = modelService.getByModelCode(asset.getModel());
            if (model != null) {
                asset.setModelName(model.getModelName());
                asset.setManfacturerName(model.getMakeCode());
            }
        }
    });

    return assetPage;
}


public AssetsByDepreciationMethodResponse getAssetsByDepreciationMethod() {

    List<DepreciationMethodCount> rawCounts = assetRepository.getAssetCountByDepreciationMethod();

    long total = rawCounts.stream()
            .mapToLong(DepreciationMethodCount::getCount)
            .sum();

    List<DepreciationMethodStat> stats = rawCounts.stream()
            .map(r -> {
                double pct = total == 0 ? 0.0 : (r.getCount() * 100.0) / total;
                double rounded = Math.round(pct * 100.0) / 100.0; 
                return new DepreciationMethodStat(r.getDepreciationMethod(), r.getCount(), rounded);
            })
            .sorted((a, b) -> Long.compare(b.getCount(), a.getCount())) 
            .collect(Collectors.toList());

    return new AssetsByDepreciationMethodResponse(total, stats);
}
}
