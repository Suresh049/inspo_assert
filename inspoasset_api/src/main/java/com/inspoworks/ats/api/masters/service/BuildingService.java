package com.inspoworks.ats.api.masters.service;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import com.amazonaws.util.CollectionUtils;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.Building;
import com.inspoworks.ats.api.masters.model.Site;
import com.inspoworks.ats.api.masters.repository.BuildingRepository;
import com.inspoworks.ats.api.masters.repository.SiteRepository;
import com.inspoworks.ats.api.model.Asset;
import com.inspoworks.ats.api.repository.AssetRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;
import com.inspoworks.ats.api.masters.model.Room;
import com.inspoworks.ats.api.masters.repository.RoomRepository;

@Component
public class BuildingService implements BaseService<Building, String> {

	private Logger logger = LogManager.getLogger(BuildingService.class);

	@Autowired
	private BuildingRepository repository;

	@Autowired
	private SiteRepository siteRepository;

	@Autowired
	private UserRepository userRepository;

	 @Autowired
    private AssetRepository assetRepository;
	@Autowired	
	private RoomRepository roomRepository;
	@Override
	public List<Building> findAll() {
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if (user != null) {
				List<Building> buildings = repository.findByStatusIgnoreCase("active");
				if (!buildings.isEmpty()) {
					for (Building building : buildings) {
						Site branch = siteRepository.findBySiteId(building.getSiteId());
						if (branch != null) {
							building.setSiteId(branch.getSiteName());
						}
					}
					return buildings.stream()
							.sorted(Comparator.comparing(Building::getCreatedOn, Comparator.reverseOrder()))
							.collect(Collectors.toList());
				}
			}
		} catch (Exception e) {
			logger.error("", e);
			return new ArrayList<Building>();
		}
		return Collections.emptyList();
	}

	@Override
	public Building findById(String id) {
		try {
			Optional<Building> option = repository.findById(id);
			if (option.isPresent()) {
				Site site = siteRepository.findBySiteId(option.get().getSiteId());
//				mongoOperations.findOne(new Query(Criteria.where("siteId").is(option.get().getSiteId())), Site.class);

				if (site != null) {
					option.get().setSiteId(site.getSiteName());
				}
				return option.get();
			}
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}


	public List<Building> findBySiteIds(List<String> inputIds) {
    try {
      
        List<Building> buildings = repository.findBySiteIdOrSiteNameAndStatusIgnoreCase(inputIds, "active");

        return !buildings.isEmpty() ? buildings : new ArrayList<>();

    } catch (Exception e) {
        logger.error("", e);
    }
    return new ArrayList<>();
}
	
@Override
public Result<Building> create(Building t) {
    Result<Building> result = new Result<>();
    try {
        User user = userRepository.findByEmail(SecurityUtil.getUserName());
        if (user != null) {

           
            String originalSiteId = t.getSiteId();
            String resolvedSiteName = originalSiteId; 

            Optional<Site> site = siteRepository.findById(originalSiteId);
            if (site.isPresent()) {
                resolvedSiteName = site.get().getSiteName().trim();
            }

          
            // boolean exists = repository.existsByBuildingNameIgnoreCaseAndSiteIdIgnoreCase(
            List<Building> existing = repository.findByBuildingNameIgnoreCaseAndSiteIdIgnoreCase(
                    t.getBuildingName().trim(),
                    originalSiteId
            );
            System.err.println("Existing count: " + existing.size());
            existing.forEach(b -> System.err.println("ID: " + b.getBuildingId() + " Status: '" + b.getStatus() + "'"));

            // if (!exists) {
             if (!existing.isEmpty()) {
                boolean hasActiveRecord = existing.stream()
                        .anyMatch(b -> b.getStatus() != null &&
                                      !b.getStatus().trim().equalsIgnoreCase("DELETE"));

                if (hasActiveRecord) {
                    // Active record exists — block creation
                    result.setCode("1111");
                    result.setMessage("Building '" + t.getBuildingName() + "' already exists in this site");
                    return result;
                }
                // All existing are DELETE — allow creating new
            }
                CommonUtil.setCreatedOn(t);

                
                Integer maxNumber = repository.getMaxBuildingNumber();
                int nextNumber = (maxNumber == null ? 0 : maxNumber) + 1;
               t.setBuildingId(CommonUtil.getID("BUL", (long) nextNumber));

				t.setStatus("Active");

                Building saved = repository.save(t);

          
                saved.setSiteId(originalSiteId);
                if (site.isPresent()) {
                    saved.setSiteName(site.get().getSiteName().trim());
                }


                result.setCode("0000");
                result.setMessage("Successfully Created");
                result.setData(saved);
                return result;

            // } else {
            //     result.setCode("1111");
            //     result.setMessage("Building '" + t.getBuildingName() + "' already exists in this site");
            // }
        }
    } catch (Exception e) {
        result.setCode("1111");
        result.setMessage(e.getMessage());
        logger.error("Error creating building", e);
    }
    return result;
}


@Override
public Result<Building> update(Building t) {
    Result<Building> result = new Result<>();
    try {
        Optional<Building> unit = repository.findById(t.getBuildingId());

        if (!unit.isPresent()) {
            result.setCode("1111");
            result.setMessage("Building not found");
            return result; 
        }

        // List<Building> list = repository.findByBuildingName(t.getBuildingName());
List<Building> list = repository.findByBuildingNameAndSiteId(
            t.getBuildingName().trim(),
            t.getSiteId().trim()
        );

        boolean isDuplicate = list.stream()
            .anyMatch(b -> !b.getBuildingId().equals(t.getBuildingId()));
        if (!isDuplicate) {
            CommonUtil.setModifiedOn(t);
            Building saved  = repository.save(t);
			 Optional<Site> site = siteRepository.findById(saved.getSiteId());
            if (site.isPresent()) {
                saved.setSiteName(site.get().getSiteName().trim());
            }
            result.setCode("0000");
            result.setMessage("Successfully Updated");
            result.setData(saved);
        } else {
            result.setCode("1111");
            result.setMessage("Already exist");
            
        }

    } catch (Exception e) {
        result.setCode("1111");
        result.setMessage(e.getMessage());
        logger.error("", e);
    }

    return result; 
}

@Override
public Result<Building> delete(String id) {
    Result<Building> result = new Result<>();
    try {
        
        // Optional<Building> dr = repository.findById(id);
        // if (!dr.isPresent()) {
        //     result.setCode("1111");
        //     result.setMessage("Building not found");
        //     return result;
        // }


Building building = repository.findByBuildingIdAndStatus(id, "Active")
        .orElse(null);

        if (building == null) {
            result.setCode("1111");
            result.setMessage("Building not found or already inactive.");
            return result;
        }

       
        List<Asset> linkedAssets = assetRepository.findByBuilding(id);
        if (!linkedAssets.isEmpty()) {
            result.setCode("1111");
            result.setMessage("Cannot delete. " + linkedAssets.size() + " asset(s) are linked to this building.");
            return result;
        }
       List<Room> linkedRooms = roomRepository.findByBuildingId(id);
        if (!linkedRooms.isEmpty()) {
            result.setCode("1111");
            result.setMessage("Cannot delete. " + linkedRooms.size() + " room(s) are linked to this building.");
            return result;
        }
      
       building.setStatus("DELETE");
        repository.save(building);

        result.setCode("0000");
        result.setMessage(id + " marked as Delete successfully.");

    } catch (Exception e) {
        result.setCode("1111");
        result.setMessage(e.getMessage());
        logger.error("", e);
    }
    return result;
}
	public List<Building> findByBranchId(String site) {
		try {
			// TODO: Implement building retrieval by branch
			// List<Building> building = mongoOperations.find(new
			// Query(Criteria.where("branch").is(site)), Building.class);
			// if(!building.isEmpty()) {
			// return building;
			// }

		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}

	public void updateKey(Map<String, BiConsumer<Building, Cell>> columnPropertyMapping) {
		columnPropertyMapping.put("site", (Building, cell) -> Building.setSiteId(cell.getStringCellValue()));
		columnPropertyMapping.put("building", (Building, cell) -> Building.setBuildingName(cell.getStringCellValue()));
	}

	public List<Building> fileReader(MultipartFile file, String sheetIndex) throws FileNotFoundException, IOException {
		User user = userRepository.findByEmail(SecurityUtil.getUserName());

		if (user != null) {

			FileInputStream fileInputStream = new FileInputStream(convertMultiPartToFile(file));
			XSSFWorkbook workbook = new XSSFWorkbook(fileInputStream);
			List<Building> buidlings = new ArrayList<Building>();
			XSSFSheet sheet = workbook.getSheetAt(Integer.parseInt(sheetIndex));
			Map<String, BiConsumer<Building, Cell>> columnPropertyMapping = new HashMap<>();
			updateKey(columnPropertyMapping);

			int rowIndex = 0;
			for (Row row : sheet) {
				if (rowIndex == 0) {
					rowIndex++;
					continue;
				}
				Building Building = new Building();
				for (Cell cell : row) {
					int columnIndex = cell.getColumnIndex();
					String columnName = sheet.getRow(0).getCell(columnIndex).getStringCellValue();
					System.out.println(columnName);
					if (columnPropertyMapping.containsKey(columnName.trim())) {
						columnPropertyMapping.get(columnName.trim()).accept(Building, cell);
						Building.setCreatedOn(new Date());
					}
				}
				buidlings.add(Building);
				rowIndex++;
			}
			fileInputStream.close();
			workbook.close();

			if (!CollectionUtils.isNullOrEmpty(buidlings)) {
				buidlings.forEach(Building -> {
					Building.setBuildingId("B0000" + repository.count() + 1);
					repository.save(Building);
				});
			}
			return buidlings;
		}
		return new ArrayList<Building>();
	}

	private File convertMultiPartToFile(MultipartFile file) throws IOException {
		File convFile = new File(file.getOriginalFilename());
		FileOutputStream fos = new FileOutputStream(convFile);
		fos.write(file.getBytes());
		fos.close();
		return convFile;
	}

	public List<Building> findBySiteIdAndBuildingId(String locationId, String siteId) {
		List<Building> locations = new ArrayList<Building>();
		if (null != locationId && null != siteId) {
			locations = repository.findBySiteIdAndBuildingId(locationId, siteId);
		} else if (null != siteId) {
			locations = repository.findBySiteId(siteId);
		} else {
			locations = repository.findByAll();
		}
		
		return locations;
	}

	
public Page<Building> buildingPagination(PageRequestData t) {
    Pageable pageable = PageRequest.of(t.getPage(), t.getSize());

    Page<Building> page;
    if (t.getSearch() != null && !t.getSearch().isEmpty() && !"".equalsIgnoreCase(t.getSearch())) {
        page = repository.findBySearchData(t.getSearch(), pageable);
    } else {
        page = repository.findAllPages(pageable);
    }

    page.getContent().forEach(building -> {
        if (building.getSiteId() != null) {
            Optional<Site> site = siteRepository.findById(building.getSiteId());
            if (site.isPresent()) {
                building.setSiteName(site.get().getSiteName().trim());
            }
        }
    });

    return page;
}
	

}
