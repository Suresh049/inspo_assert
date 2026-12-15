package com.inspoworks.ats.api.masters.service;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.masters.model.Country;
import com.inspoworks.ats.api.masters.model.Make;
import com.inspoworks.ats.api.masters.repository.CountryRepository;
import com.inspoworks.ats.api.masters.repository.MakeRepository;
import com.inspoworks.ats.api.repository.AssetRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import com.amazonaws.util.CollectionUtils;

@Component
public class MakeService implements BaseService<Make, String> {
	private Logger logger = LogManager.getLogger(MakeService.class);

	@Autowired
	private MakeRepository makeRepository;

	@Autowired
	private UserRepository repository;

	 @Autowired
    private AssetRepository assetRepository;

	@Autowired
private CountryRepository countryRepository;

	@Override
	public List<Make> findAll() {
		try {
			User user = repository.findByEmail(SecurityUtil.getUserName());
			if (user != null) {
				List<Make> manufacturer = makeRepository.findByStatusIgnoreCase("active");
				enrichWithCountryName(manufacturer);
				if (!manufacturer.isEmpty()) {
					return manufacturer.stream()
							.sorted(Comparator.comparing(Make::getCreatedOn, Comparator.reverseOrder()))
							.collect(Collectors.toList());
				}
			}

		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}


public List<Make> findAllActive() {
    try {
        User user = repository.findByEmail(SecurityUtil.getUserName());
        if (user != null) {
            List<Make> manufacturers = makeRepository.findByStatus("Active");
            if (!manufacturers.isEmpty()) {
                return manufacturers.stream()
                        .sorted(Comparator.comparing(Make::getCreatedOn, Comparator.reverseOrder()))
                        .collect(Collectors.toList());
            }
        }
    } catch (Exception e) {
        logger.error("", e);
    }
    return new ArrayList<>();
}
	@Override
	public Make findById(String id) {
		try {
			Optional<Make> optional = makeRepository.findById(id);
			enrichWithCountryName(List.of(optional.get()));
			if (optional.isPresent()) {
				return optional.get();
			}
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}

	@Override
	public Result<Make> create(Make t) {
		Result<Make> result = new Result<>();
		try {
			User user = repository.findByEmail(SecurityUtil.getUserName());
			if (user != null) {

				// List<Make> list = makeRepository.findByMakeNameAndOrgId(t.getMakeName(), user.getOrgId());
				// List<Make> list = makeRepository.findByMakeName(t.getMakeName().trim());

				    List<Make> list = makeRepository
                    .findByMakeNameIgnoreCaseAndStatusIgnoreCase(t.getMakeName().trim(), "Active");

					if (!list.isEmpty()) {
						result.setCode("1111");
						result.setMessage("Already exist");
						return result;
					}
					CommonUtil.setCreatedOn(t);
					// t.setMakeCode(CommonUtil.getID("MK", makeRepository.count()));
					String maxCode = makeRepository.findMaxMakeCode();
					long nextNumber = 1;
					if (maxCode != null) {
						nextNumber = Long.parseLong(maxCode.replace("MK", "")) + 1;
					}
					t.setMakeCode(CommonUtil.getID("MK", nextNumber));
					// t.setStatus("Active");
					makeRepository.save(t);
					enrichWithCountryName(List.of(t));
					result.setCode("0000");
					result.setMessage("Successful Created");
					result.setData(t);
				} 
			// 	else {
			// 		result.setCode("1111");
			// 		result.setMessage("Already exist");
			// 	}
			// }
		} catch (Exception e) {
			result.setCode("1111");
			logger.error("", e);
		}
		return result;
	}

	@Override
	public Result<Make> update(Make t) {
		Result<Make> result = new Result<>();
		try {
			Optional<Make> existing = makeRepository.findById(t.getMakeCode());

        if (!existing.isPresent()) {
            result.setCode("1111");
            result.setMessage("Manufacturer not found");
            return result;
        }

        List<Make> list = makeRepository.findByMakeName(t.getMakeName());

        if (list.isEmpty() || list.get(0).getMakeCode().equals(t.getMakeCode())) {
            
            Make make = existing.get();
            make.setCountry(t.getCountry());
            make.setMakeName(t.getMakeName());
            make.setStatus(t.getStatus());
            CommonUtil.setModifiedOn(make);
            makeRepository.save(make);
            result.setCode("0000");
            result.setMessage("Successfully Updated");
            result.setData(make);
        } else {
            result.setCode("1111");
            result.setMessage("Manufacturer name already exists");
        }
		} catch (Exception e) {
			result.setCode("1111");
			logger.error("", e);
		}
		return result;
	}

	@Override
	public Result<Make> delete(String id) {
		Result<Make> result = new Result<>();
		try {
			Optional<Make> optional = makeRepository.findById(id);
			if (optional.isPresent()) {
				boolean isUsedInAsset = assetRepository.existsByManufacturer(optional.get().getMakeCode());

				if (isUsedInAsset) {
					result.setCode("1111");
					result.setMessage("Cannot delete. This make is already in use in Assets");
					return result;
				}
				// makeRepository.deleteById(optional.get().getMakeCode());
				Make make = optional.get();
				make.setStatus("DELETE");
				makeRepository.save(make);

				result.setCode("0000");
				result.setMessage("Successful deleted");
			}
		} catch (Exception e) {
			result.setCode("1111");
			logger.error("", e);
		}
		return result;
	}

	public void updateKey(Map<String, BiConsumer<Make, Cell>> columnPropertyMapping) {
		columnPropertyMapping.put("manufacturer",(Manufacturer, cell) -> Manufacturer.setMakeName(cell.getStringCellValue()));
	columnPropertyMapping.put("country",      (make, cell) -> make.setCountry(cell.getStringCellValue()));
        columnPropertyMapping.put("status",       (make, cell) -> make.setStatus(cell.getStringCellValue()));
	}

	public List<Make> fileReader(MultipartFile file, String sheetIndex) throws FileNotFoundException, IOException {
		User user = repository.findByEmail(SecurityUtil.getUserName());

		if (user != null) {

			FileInputStream fileInputStream = new FileInputStream(convertMultiPartToFile(file));
			XSSFWorkbook workbook = new XSSFWorkbook(fileInputStream);
			List<Make> manufacturers = new ArrayList<Make>();
			XSSFSheet sheet = workbook.getSheetAt(Integer.parseInt(sheetIndex));
			Map<String, BiConsumer<Make, Cell>> columnPropertyMapping = new HashMap<>();
			updateKey(columnPropertyMapping);

			int rowIndex = 0;
			for (Row row : sheet) {
				if (rowIndex == 0) {
					rowIndex++;
					continue;
				}
				Make Manufacturer = new Make();
				for (Cell cell : row) {
					int columnIndex = cell.getColumnIndex();
					String columnName = sheet.getRow(0).getCell(columnIndex).getStringCellValue();
					System.out.println(columnName);
					if (columnPropertyMapping.containsKey(columnName.trim())) {
						columnPropertyMapping.get(columnName.trim()).accept(Manufacturer, cell);
						Manufacturer.setCreatedOn(new Date());
					}
				}
				manufacturers.add(Manufacturer);
				rowIndex++;
			}
			fileInputStream.close();
			workbook.close();

			if (!CollectionUtils.isNullOrEmpty(manufacturers)) {
				manufacturers.forEach(Manufacturer -> {
					Manufacturer.setMakeCode("MF000" + makeRepository.count() + 1);
					makeRepository.save(Manufacturer);
				});
			}
			return manufacturers;
		}
		return new ArrayList<Make>();
	}

	private File convertMultiPartToFile(MultipartFile file) throws IOException {
		File convFile = new File(file.getOriginalFilename());
		FileOutputStream fos = new FileOutputStream(convFile);
		fos.write(file.getBytes());
		fos.close();
		return convFile;
	}



	private void enrichWithCountryName(List<Make> makes) {
  
    List<String> countryCodes = makes.stream()
        .map(Make::getCountry)
        .filter(c -> c != null)
        .distinct()
        .collect(Collectors.toList());

    Map<String, String> countryNameMap = countryRepository.findByCountryCodeIn(countryCodes)
        .stream()
        .collect(Collectors.toMap(
            Country::getCountryCode,
            Country::getCountryName,
			(existing, replacement) -> existing
        ));

    
    makes.forEach(make ->
        make.setCountryName(countryNameMap.getOrDefault(make.getCountry(), make.getCountry()))
    );
}


	public Page<Make> search(String search, Pageable pageable) {
		// TODO Auto-generated method stub
		Page<Make> page = makeRepository.search(search, pageable);
		enrichWithCountryName(page.getContent());
		
		return page;

	}
}
