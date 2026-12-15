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
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import com.amazonaws.util.CollectionUtils;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.masters.model.Model;
import com.inspoworks.ats.api.masters.repository.ModelRepository;
import com.inspoworks.ats.api.model.Asset;
import com.inspoworks.ats.api.repository.AssetRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;
import java.util.Optional;

@Component
public class ModelService implements BaseService<Model, String> {
	private Logger logger = LogManager.getLogger(ModelService.class);

	@Autowired
	private ModelRepository modelRepository;

	@Autowired
	private UserRepository repository;

	@Autowired
    private AssetRepository assetRepository;
	@Override
	public List<Model> findAll() {
		try {
			User user = repository.findByEmail(SecurityUtil.getUserName());
			if (user != null) {
				List<Model> model = modelRepository.findAll();
				if (!model.isEmpty()) {
					return model.stream().sorted(Comparator.comparing(Model::getCreatedOn, Comparator.reverseOrder()))
							.collect(Collectors.toList());
				}
			}

		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}


public List<Model> findActiveModels() {
    try {
        User user = repository.findByEmail(SecurityUtil.getUserName());
        if (user != null) {
            List<Model> models = modelRepository.findByStatusIgnoreCase("Active");
            if (!models.isEmpty()) {
                return models.stream()
                        .sorted(Comparator.comparing(Model::getCreatedOn, Comparator.reverseOrder()))
                        .collect(Collectors.toList());
            }
        }
    } catch (Exception e) {
        logger.error("", e);
    }
    return new ArrayList<>();
}
	@Override
	public Model findById(String id) {
		try {
			Model model = modelRepository.findByModelCode(id);
			if (model != null) {
				return model;
			}
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}

	@Override
public Result<Model> create(Model t) {
    Result<Model> result = new Result<>();
    try {
        User user = repository.findByEmail(SecurityUtil.getUserName());
        if (user != null) {

            String trimmedModelName = t.getModelName().trim();
            // List<Model> list = modelRepository
            //     .findByModelName(trimmedModelName);

            // if (list.isEmpty()) {
                List<Model> list = modelRepository
                        .findByModelNameIgnoreCaseAndStatusIgnoreCase(t.getModelName().trim(), "Active");

                if (!list.isEmpty()) {
                    result.setCode("1111");
                    result.setMessage("Already exist");
                    return result;
                }
                t.setModelName(trimmedModelName);
                CommonUtil.setCreatedOn(t);

                String newCode = generateUniqueModelCode();
                t.setModelCode(newCode);

                modelRepository.save(t);
                result.setCode("0000");
                result.setMessage("Successfully Created");
                result.setData(t);
            // } 
            // else {
            //     result.setCode("1111");
            //     result.setMessage("Already Exist");
            // }
        } else {
            result.setCode("1111");
            result.setMessage("User not found");
        }
    } catch (Exception e) {
        result.setCode("1111");
        result.setMessage(e.getMessage());
        logger.error("", e);
    }
    return result;
}

private String generateUniqueModelCode() {
    List<String> codes = modelRepository.findTopModelCode();

    int maxNumber = 0;

    if (codes != null && !codes.isEmpty()) {
        for (String code : codes) {
            if (code == null) continue;
            try {
                // Extract only digits → "MDL216" → 216
                String digits = code.replaceAll("[^0-9]", "");
                if (!digits.isEmpty()) {
                    int num = Integer.parseInt(digits);
                    if (num > maxNumber) {
                        maxNumber = num;
                    }
                }
            } catch (NumberFormatException e) {
                // skip
            }
        }
    }

    String newCode;
    do {
        maxNumber++;
        newCode = CommonUtil.getShortID("MDL", (long) maxNumber);
    } while (modelRepository.existsByModelCode(newCode)); 
    return newCode;
}
@Override
public Result<Model> update(Model t) {
    Result<Model> result = new Result<>();
    try {
        if (t.getModelCode() == null) {
            result.setCode("1111");
            result.setMessage("Model Code is required");
            return result;
        }

        Optional<Model> existing = modelRepository.findById(t.getModelCode());

        if (existing.isPresent()) {
            Model existingModel = existing.get();

         
            boolean nameChanged = !existingModel.getModelName()
                                    .trim()
                                    .equalsIgnoreCase(t.getModelName().trim());

            if (nameChanged) {
                boolean isDuplicate = modelRepository
                    .findByModelNameIgnoreCase(t.getModelName().trim())
                    .stream()
                    .anyMatch(r -> !r.getModelCode().toString()
                                    .equals(t.getModelCode().toString()));

                if (isDuplicate) {
                    result.setCode("1111");
                    result.setMessage("Model name already exists");
                    return result;
                }
            }

          
            existingModel.setModelName(t.getModelName().trim());
            existingModel.setModelCode(t.getModelCode());
			existingModel.setStatus(t.getStatus());

		
            CommonUtil.setModifiedOn(existingModel);

            modelRepository.save(existingModel);

            result.setCode("0000");
            result.setMessage("Successfully Updated");
			result.setData(existingModel);

        } else {
            result.setCode("1111");
            result.setMessage("Model not found");
        }

    } catch (Exception e) {
        result.setCode("1111");
        result.setMessage(e.getMessage());
        logger.error("", e);
    }
    return result;
}
@Override
	public Result<Model> delete(String id) {
		Result<Model> result = new Result<>();
		try {
			Model model = modelRepository.findByModelCode(id);
			// if (model != null) {
			// 	modelRepository.delete(model);
			// 	result.setCode("0000");
			// 	result.setMessage("Successful Deleted");
			// }
        if (model == null) {
            result.setCode("1111");
            result.setMessage("Model not found");
            return result;
        }

 
        List<Asset> linkedAssets = assetRepository.findByModel(id);
        if (!linkedAssets.isEmpty()) {
            result.setCode("1111");
            result.setMessage("Cannot delete. " + linkedAssets.size() + " asset(s) are linked to this model.");
            return result;
        }

      
        // modelRepository.delete(model);
         model.setStatus("DELETE");
        modelRepository.save(model);
        result.setCode("0000");
        result.setMessage("Successfully Deleted");
		} catch (Exception e) {
			result.setCode("1111");
			logger.error("", e);
		}
		return result;
	}

	public List<Model> findAssetModel(String assetId) {
		try {
			List<Model> model = new ArrayList<>();
			System.err.println("model--->" + model);
			if (!model.isEmpty()) {
				return model;
			}
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}

	public void updateKey(Map<String, BiConsumer<Model, Cell>> columnPropertyMapping) {
		columnPropertyMapping.put("model", (Model, cell) -> Model.setModelName(cell.getStringCellValue()));
	}

	public List<Model> fileReader(MultipartFile file, String sheetIndex) throws FileNotFoundException, IOException {
		User user = repository.findByEmail(SecurityUtil.getUserName());

		if (user != null) {

			FileInputStream fileInputStream = new FileInputStream(convertMultiPartToFile(file));
			XSSFWorkbook workbook = new XSSFWorkbook(fileInputStream);
			List<Model> models = new ArrayList<Model>();
			XSSFSheet sheet = workbook.getSheetAt(Integer.parseInt(sheetIndex));
			Map<String, BiConsumer<Model, Cell>> columnPropertyMapping = new HashMap<>();
			updateKey(columnPropertyMapping);

			int rowIndex = 0;
			for (Row row : sheet) {
				if (rowIndex == 0) {
					rowIndex++;
					continue;
				}
				Model Model = new Model();
				for (Cell cell : row) {
					int columnIndex = cell.getColumnIndex();
					String columnName = sheet.getRow(0).getCell(columnIndex).getStringCellValue();
					System.out.println(columnName);
					if (columnPropertyMapping.containsKey(columnName.trim())) {
						columnPropertyMapping.get(columnName.trim()).accept(Model, cell);
						Model.setCreatedOn(new Date());
					}
				}
				models.add(Model);
				rowIndex++;
			}
			fileInputStream.close();
			workbook.close();

			if (!CollectionUtils.isNullOrEmpty(models)) {
				models.forEach(Model -> {
					Model.setModelCode("MDL" + modelRepository.count() + 1);
				
					modelRepository.save(Model);
				});
			}
			return models;
		}
		return new ArrayList<Model>();
	}

	private File convertMultiPartToFile(MultipartFile file) throws IOException {
		File convFile = new File(file.getOriginalFilename());
		FileOutputStream fos = new FileOutputStream(convFile);
		fos.write(file.getBytes());
		fos.close();
		return convFile;
	}


	public Page<Model> search(String search, Pageable pageable) {
		// TODO Auto-generated method stub
		return modelRepository.search(search,pageable);
	}

	public Model getByModelCode(String modelCode) {
    return modelRepository.findByModelCode(modelCode);
}

}
