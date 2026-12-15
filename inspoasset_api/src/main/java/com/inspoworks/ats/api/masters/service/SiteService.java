package com.inspoworks.ats.api.masters.service;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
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

@Component
public class SiteService implements BaseService<Site, String> {
	private Logger logger = LogManager.getLogger(SiteService.class);

	@Autowired
	private SiteRepository siteRepository;

	@Autowired
	private UserRepository repository;

	@Autowired
    private AssetRepository assetRepository;
	@Autowired	
	private BuildingRepository buildingRepository;

	@Override
	public List<Site> findAll() {
		try {
			User user = repository.findByEmail(SecurityUtil.getUserName());
			if(user != null) {
				List<Site> branchs = siteRepository.findByStatusIgnoreCase("active");
//				mongoOperations.find(new Query(Criteria.where(Constants.ORGID).is(user.getOrgId())), Site.class);
				if(!branchs.isEmpty()) {
					return branchs.stream().sorted(Comparator.comparing(Site::getCreatedOn,Comparator.reverseOrder())).collect(Collectors.toList());
				}
			}
		} catch (Exception e) {
			logger.error("", e);
			return new ArrayList<Site>();
		}
		// return null;
		return new ArrayList<>();
	}

	@Override
	public Site findById(String id) {
		try {
			Optional<Site> branch = siteRepository.findById(id);
			if (branch.isPresent()) {
				return branch.get();
			}
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}

	
	@Override
public Result<Site> create(Site t) {
    Result<Site> result = new Result<>();
    try {
        User user = repository.findByEmail(SecurityUtil.getUserName());
        if (user == null) {
            result.setCode("1111");
            result.setMessage("Unauthorized user");
            return result;
        }

        // List<Site> existing = siteRepository.findBySiteNameIgnoreCase(t.getSiteName().trim());
        // if (!existing.isEmpty()) {
        //     result.setCode("1111");
        //     result.setMessage("Site name already exists");
        //     return result;
        // }
        List<Site> existing = siteRepository.findBySiteNameIgnoreCase(t.getSiteName().trim());

        if (!existing.isEmpty()) {
            boolean hasActiveRecord = existing.stream()
                    .anyMatch(s -> s.getStatus() != null && 
                                  !s.getStatus().trim().equalsIgnoreCase("DELETE"));

            if (hasActiveRecord) {
                // Active record exists — block creation
                result.setCode("1111");
                result.setMessage("Site name already exists");
                return result;
            }
            // All existing records are DELETE — allow creating new
        }
        int maxSeq = siteRepository.findMaxSiteSequence();
        long nextSeq = (long) maxSeq + 1;
        String newSiteId;

        do {
            newSiteId = CommonUtil.getID("SIT", nextSeq);
            nextSeq++;
        } while (siteRepository.existsBySiteId(newSiteId));

        t.setSiteId(newSiteId);
        t.setStatus("Active");
        CommonUtil.setCreatedOn(t);
        siteRepository.save(t);

        result.setCode("0000");
        result.setMessage("Successfully Created");
        result.setData(t);

    } catch (Exception e) {
        result.setCode("1111");
        result.setMessage("Something went wrong");
        logger.error("Error creating site: ", e);
    }
    return result;
}
	
@Override
    public Result<Site> update(Site t) {
        Result<Site> result = new Result<>();
        try {
         
            Optional<Site> existing = siteRepository.findById(t.getSiteId());
            if (!existing.isPresent()) {
                result.setCode("1111");
                result.setMessage("Site not found");
                return result;
            }
            List<Site> list = siteRepository.findBySiteName(t.getSiteName());
            if (list.isEmpty() || list.get(0).getSiteId().equals(t.getSiteId())) {
                CommonUtil.setModifiedOn(t);
                siteRepository.save(t);
                result.setCode("0000");
                result.setMessage("Successfully Updated");
                result.setData(t);
            } else {
                result.setCode("1111");
                result.setMessage("Site name already exists");
            }

        } catch (Exception e) {
            result.setCode("1111");
            result.setMessage(e.getMessage());
            logger.error("", e);
        }
        return result;
    }

	
	public Result<Site> delete(String id) {
		Result<Site> result = new Result<>();
		try {
		// 	 Optional<Site> existing = siteRepository.findById(id);
        // if (!existing.isPresent()) {
        //     result.setCode("1111");
        //     result.setMessage("Site not found");
        //     return result;
        // }
         Site site = siteRepository.findBySiteIdAndStatus(id, "Active")
        .orElse(null);

        if (site == null) {
            result.setCode("1111");
            result.setMessage("Site not found or already inactive.");
            return result;
        }

		// Site site = existing.get();
        List<Asset> linkedAssets = assetRepository.findBySite(id);
        if (!linkedAssets.isEmpty()) {
            result.setCode("1111");
            result.setMessage("Cannot delete. " + linkedAssets.size() + " asset(s) are linked to this site.");
            return result;
        }
		 List<Building> linkedBuildings = buildingRepository.findBySiteIdOrSiteName(id, site.getSiteName());
        if (!linkedBuildings.isEmpty()) {
            result.setCode("1111");
            result.setMessage("Cannot delete. " + linkedBuildings.size() + " building(s) are linked to this site.");
            return result;
        }
        
            site.setStatus("DELETE");
            siteRepository.save(site);
            result.setCode("0000");
            result.setMessage(id + " marked as Delete successfully.");
		} catch (Exception e) {
			result.setCode("1111");
			logger.error("", e);
		}
		return result;
	}

	public void updateKey(Map<String, BiConsumer<Site, Cell>> columnPropertyMapping) {
		columnPropertyMapping.put("site", (Site, cell) -> Site.setSiteName(cell.getStringCellValue()));
  	}
	
	
	public List<Site> fileReader(MultipartFile file, String sheetIndex) throws FileNotFoundException, IOException {
        User user = repository.findByEmail(SecurityUtil.getUserName());

        if (user != null) {
            FileInputStream fileInputStream = new FileInputStream(convertMultiPartToFile(file));
            XSSFWorkbook workbook = new XSSFWorkbook(fileInputStream);
            List<Site> sites = new ArrayList<>();
            XSSFSheet sheet = workbook.getSheetAt(Integer.parseInt(sheetIndex));
            Map<String, BiConsumer<Site, Cell>> columnPropertyMapping = new HashMap<>();
            updateKey(columnPropertyMapping);

            int rowIndex = 0;
            for (Row row : sheet) {
                if (rowIndex == 0) {
                    rowIndex++;
                    continue; // skip header row
                }

               
                Site site = new Site();

                for (Cell cell : row) {
                    int columnIndex = cell.getColumnIndex();
                    String columnName = sheet.getRow(0).getCell(columnIndex).getStringCellValue();
                    if (columnPropertyMapping.containsKey(columnName.trim())) {
                        columnPropertyMapping.get(columnName.trim()).accept(site, cell);
                        site.setCreatedOn(new Date());
                    }
                }

                
                if (site.getSiteName() != null && !site.getSiteName().isEmpty()) {
                    site.setSiteId(CommonUtil.getID("SIT", siteRepository.count() + rowIndex));
                    sites.add(site);
                }
                

                rowIndex++;
            }

            fileInputStream.close();
            workbook.close();

            if (!CollectionUtils.isNullOrEmpty(sites)) {
                sites.forEach(site -> {
                    siteRepository.save(site);
                });
            }

            return sites;
        }

        return new ArrayList<>();
    }


	
	
	
	private File convertMultiPartToFile(MultipartFile file ) throws IOException {
	    File convFile = new File( file.getOriginalFilename() );
	    FileOutputStream fos = new FileOutputStream( convFile );
	    fos.write(file.getBytes());
	    fos.close();
	    return convFile;
	}

	public Page<Site> sitePagination(PageRequestData t) {
		Pageable pageable = PageRequest.of(
	            t.getPage(),
	            t.getSize()
	    );

	    if (t.getSearch() != null && !t.getSearch().isEmpty() && !"".equalsIgnoreCase(t.getSearch()) ) {
	        return siteRepository.findBySearchData(t.getSearch(), pageable);
	    } else {
	        return siteRepository.findAllPages(pageable);
	    }
	}

    public List<Site> findAllSites() {
        try {
            User user = repository.findByEmail(SecurityUtil.getUserName());
            if (user != null) {
                return siteRepository.findAll();
            }
        } catch (Exception e) {
            logger.error("Error fetching sites: ", e);
        }
        return new ArrayList<>();
    }


}
