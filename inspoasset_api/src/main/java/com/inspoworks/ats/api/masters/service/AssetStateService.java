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
import com.inspoworks.ats.api.masters.model.AssetState;
import com.inspoworks.ats.api.masters.repository.AssetStateRepository;
import com.inspoworks.ats.api.repository.AssetRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;
import com.inspoworks.ats.api.model.Asset;
@Component
public class AssetStateService implements BaseService<AssetState, String> {
	private Logger logger = LogManager.getLogger(AssetStateService.class);

	@Autowired
	private AssetStateRepository repository;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private AssetStateRepository assetSateRepository;

	@Autowired
	private AssetRepository assetRepository;

	@Override
	public List<AssetState> findAll() {
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if (user != null) {
				List<AssetState> states = assetSateRepository.findByStatusIgnoreCase("active");
//				mongoOperations.
//				find(new Query(Criteria.where(Constants.ORGID).is(user.getOrgId())), AssetState.class);
				if (!states.isEmpty()) {
					return states.stream()
							.sorted(Comparator.comparing(AssetState::getCreatedOn, Comparator.reverseOrder()))
							.collect(Collectors.toList());
				}
			}
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}

	@Override
	public AssetState findById(String id) {
		try {
			Optional<AssetState> optional = repository.findById(id);
			if (optional.isPresent()) {
				return optional.get();
			}
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}

	@Override
	public Result<AssetState> create(AssetState t) {
		Result<AssetState> result = new Result<>();
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			// if (user != null) {
			// 	// List<AssetState> list = repository.findByAssetStateAndOrgId(t.getAssetState(), user.getOrgId());
			// 	 List<AssetState> list = repository.findByAssetStateIgnoreCase(
            //     t.getAssetState().trim()
            // );
			
				List<AssetState> list = repository
						.findByAssetStateIgnoreCaseAndStatusIgnoreCase(t.getAssetState().trim(), "Active");

				if (!list.isEmpty()) {
					result.setCode("1111");
					result.setMessage("Already exist");
					return result;
				}

				if (list.isEmpty()) {
					CommonUtil.setCreatedOn(t);
					t.setAssetStateId(CommonUtil.getID("AST", repository.count()));
					t.setStatus("Active");
					
					repository.save(t);
					result.setCode("0000");
					result.setMessage("successfully Created");
					result.setData(t);
				} 
			// 	else {
			// 		result.setCode("1111");
			// 		result.setMessage("Alresdy exixst");
			// 	}
			// }
		} catch (Exception e) {
			result.setCode("1111");
			result.setMessage(e.getMessage());
			logger.error("", e);
		}
		return result;
	}

	@Override
	public Result<AssetState> update(AssetState t) {
		Result<AssetState> result = new Result<>();
		try {
			 Optional<AssetState> existing = repository.findById(t.getAssetStateId());
        if (!existing.isPresent()) {
            result.setCode("1111");
            result.setMessage("Asset state not found");
            return result;
        }
		List<AssetState> list = repository.findByAssetStateIgnoreCase(t.getAssetState().trim());
        boolean isDuplicate = list.stream()
            .anyMatch(a -> !a.getAssetStateId().equals(t.getAssetStateId()));
			System.err.println(list);
			if (!isDuplicate) {
				existing.get().setAssetState(t.getAssetState());
                existing.get().setAssetStateDescription(t.getAssetStateDescription());
				CommonUtil.setModifiedOn(existing.get());
				repository.save(t);
				result.setCode("0000");
				result.setMessage("successfully Update");
				result.setData(t);
			} else {
				result.setCode("1111");
				result.setMessage("Alresdy exixst");
			}

		} catch (Exception e) {
			result.setCode("1111");
			logger.error("", e);
		}
		return result;
	}

	@Override
	public Result<AssetState> delete(String id) {
		Result<AssetState> result = new Result<>();
		try {

			if (id == null || id.isBlank() || id.equalsIgnoreCase("undefined")) {
            result.setCode("1111");
            result.setMessage("Invalid asset state ID");
            return result;
        }

        Optional<AssetState> existing = repository.findById(id);
        if (!existing.isPresent()) {
            result.setCode("1111");
            result.setMessage("Asset state not found");
            return result;
        }

        List<Asset> linkedAssets = assetRepository.findByAssetState(id);
        if (!linkedAssets.isEmpty()) {
            result.setCode("1111");
            result.setMessage("Cannot delete. " + linkedAssets.size() + " asset(s) are linked to this asset state.");
            return result;
        }
			// repository.deleteById(id);
			AssetState assetState = existing.get();
			CommonUtil.setModifiedOn(assetState); 
			assetState.setStatus("DELETE");        
			repository.save(assetState);

			result.setCode("0000");
			result.setMessage("successfully Inactive");
		} catch (Exception e) {
			result.setCode("1111");
			logger.error("", e);
		}
		return result;
	}

	public void updateKey(Map<String, BiConsumer<AssetState, Cell>> columnPropertyMapping) {
		columnPropertyMapping.put("assetState",
				(AssetState, cell) -> AssetState.setAssetState(cell.getStringCellValue()));
	}

	public List<AssetState> fileReader(MultipartFile file, String sheetIndex)
			throws FileNotFoundException, IOException {
		User user = userRepository.findByEmail(SecurityUtil.getUserName());

		if (user != null) {

			FileInputStream fileInputStream = new FileInputStream(convertMultiPartToFile(file));
			XSSFWorkbook workbook = new XSSFWorkbook(fileInputStream);
			List<AssetState> assetStates = new ArrayList<AssetState>();
			XSSFSheet sheet = workbook.getSheetAt(Integer.parseInt(sheetIndex));
			Map<String, BiConsumer<AssetState, Cell>> columnPropertyMapping = new HashMap<>();
			updateKey(columnPropertyMapping);

			int rowIndex = 0;
			for (Row row : sheet) {
				if (rowIndex == 0) {
					rowIndex++;
					continue;
				}
				AssetState AssetState = new AssetState();
				for (Cell cell : row) {
					int columnIndex = cell.getColumnIndex();
					String columnName = sheet.getRow(0).getCell(columnIndex).getStringCellValue();
					System.out.println(columnName);
					if (columnPropertyMapping.containsKey(columnName.trim())) {
						columnPropertyMapping.get(columnName.trim()).accept(AssetState, cell);
						AssetState.setCreatedOn(new Date());
					}
				}
				assetStates.add(AssetState);
				rowIndex++;
			}
			fileInputStream.close();
			workbook.close();

			if (!CollectionUtils.isNullOrEmpty(assetStates)) {
				assetStates.forEach(AssetState -> {
					AssetState.setAssetStateId("ASS000" + repository.count() + 1);
					repository.save(AssetState);
				});
			}
			return assetStates;
		}
		return new ArrayList<AssetState>();
	}

	private File convertMultiPartToFile(MultipartFile file) throws IOException {
		File convFile = new File(file.getOriginalFilename());
		FileOutputStream fos = new FileOutputStream(convFile);
		fos.write(file.getBytes());
		fos.close();
		return convFile;
	}

	public List<AssetState> findByAssetState(String assetState) {
		List<AssetState> assetStates = new ArrayList<AssetState>();
		if (null != assetState) {
			System.out.println("findByAssetState---assetState:" + assetState);
			assetStates = repository.findByAssetState(assetState);
		} else {
			assetStates = repository.findAll();
		}
		return assetStates;
	}

	public Page<AssetState> assetStatePagination(PageRequestData t) {
		Pageable pageable = PageRequest.of(
	            t.getPage(),
	            t.getSize()
	    );

	    if (t.getSearch() != null && !t.getSearch().isEmpty() && !"".equalsIgnoreCase(t.getSearch()) ) {
	        return repository.findBySearchData(t.getSearch(), pageable);
	    } else {
	        return repository.findAllPages(pageable);
	    }
	}



}
