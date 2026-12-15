package com.inspoworks.ats.api.masters.service;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;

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
import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.GeneralLedger;
import com.inspoworks.ats.api.masters.model.Make;
import com.inspoworks.ats.api.masters.repository.GeneralLedgerRepository;
import com.inspoworks.ats.api.masters.repository.VendorServiceRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;

@Component
public class GeneralLedgerService implements BaseService<GeneralLedger, String> {
	private Logger logger = LogManager.getLogger(GeneralLedgerService.class);

	@Autowired
	private GeneralLedgerRepository generalLedgerRepository;

	@Autowired
	private UserRepository repository;

	@Autowired
	private VendorServiceRepository vendorServiceRepository;

	@Override
	public List<GeneralLedger> findAll() {
		try {
		return generalLedgerRepository.findByStatusIgnoreCase("active");
//
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}

	@Override
	public GeneralLedger findById(String id) {
		try {
			Optional<GeneralLedger> optional = generalLedgerRepository.findById(id);
			if (optional.isPresent()) {
				return optional.get();
			}

		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}

	@Override
public Result<GeneralLedger> create(GeneralLedger t) {
    Result<GeneralLedger> result = new Result<>();
    try {
        User user = repository.findByEmail(SecurityUtil.getUserName());
        if (user != null) {

            // Check for case-insensitive duplicate glName
            // Optional<GeneralLedger> duplicate = generalLedgerRepository.findByGlNameIgnoreCase(t.getGlName());
            // if (duplicate.isPresent()) {
            //     result.setCode("1111");
            //     result.setMessage("General Ledger with name '" + t.getGlName() + "' already exists.");
            //     return result;
            // }
            List<GeneralLedger> duplicate = generalLedgerRepository
                    .findByGlNameIgnoreCaseAndStatusIgnoreCase(t.getGlName().trim(), "Active");
            if (!duplicate.isEmpty()) {
                result.setCode("1111");
                result.setMessage("General Ledger with name '" + t.getGlName() + "' already exists.");
                return result;
            }

            CommonUtil.setCreatedOn(t);

            // Use max sequence from DB to avoid ID collision after deletions
            Long maxSeq = generalLedgerRepository.findMaxSequence();
            long nextSeq = (maxSeq == null ? 0L : maxSeq) + 1;
            t.setGlId(CommonUtil.getID("GLA", nextSeq));
            t.setStatus("Active");
            generalLedgerRepository.save(t);
            result.setCode("0000");
            result.setMessage(StringIteration.SUCCESSFULLYCREATED);
            result.setData(t);
        }
    } catch (Exception e) {
        result.setCode("1111");
        logger.error("", e);
    }
    return result;
}

	@Override
	public Result<GeneralLedger> update(GeneralLedger t) {
		Result<GeneralLedger> result = new Result<>();
		try {
			Optional<GeneralLedger> optional = generalLedgerRepository.findById(t.getGlId());
			if (optional.isPresent()) {
				optional.get().setGlName(t.getGlName());
				optional.get().setDescription(t.getDescription());
				CommonUtil.setModifiedOn(optional.get());
				generalLedgerRepository.save(optional.get());
				result.setCode("0000");
				result.setMessage(StringIteration.SUCCESSFULLYCREATED);
				result.setData(optional.get());
			}

		} catch (Exception e) {
			result.setCode("1111");
			logger.error("", e);
		}
		return result;
	}

	@Override
	public Result<GeneralLedger> delete(String id) {
		Result<GeneralLedger> result = new Result<>();
		try {
			 boolean isUsedInVendorService = vendorServiceRepository.existsByGlAccount(id);
        if (isUsedInVendorService) {
            result.setCode("1112");
            result.setMessage("Cannot delete. This GL account is already used in a vendor service.");
            return result;
        }
			Optional<GeneralLedger> optional = generalLedgerRepository.findById(id);
			if (optional.isPresent()) {
				// generalLedgerRepository.delete(optional.get());
				GeneralLedger generalLedger = optional.get();
				generalLedger.setStatus("DELETE");
				generalLedgerRepository.save(generalLedger);
				result.setCode("0000");
				result.setMessage(StringIteration.SUCCESSFULLYDELETED);
			}
		} catch (Exception e) {
			result.setCode("1111");
			logger.error("", e);
		}
		return result;
	}

	public void updateKey(Map<String, BiConsumer<GeneralLedger, Cell>> columnPropertyMapping) {
		columnPropertyMapping.put("glAccountName",
				(GeneralLedger, cell) -> GeneralLedger.setGlName(cell.getStringCellValue()));
		columnPropertyMapping.put("description",
				(GeneralLedger, cell) -> GeneralLedger.setDescription(cell.getStringCellValue()));
	}

	public List<GeneralLedger> fileReader(MultipartFile file, String sheetIndex)
			throws FileNotFoundException, IOException {
		User user = repository.findByEmail(SecurityUtil.getUserName());

		if (user != null) {

			FileInputStream fileInputStream = new FileInputStream(convertMultiPartToFile(file));
			XSSFWorkbook workbook = new XSSFWorkbook(fileInputStream);
			List<GeneralLedger> ledgers = new ArrayList<GeneralLedger>();
			XSSFSheet sheet = workbook.getSheetAt(Integer.parseInt(sheetIndex));
			Map<String, BiConsumer<GeneralLedger, Cell>> columnPropertyMapping = new HashMap<>();
			updateKey(columnPropertyMapping);

			int rowIndex = 0;
			for (Row row : sheet) {
				if (rowIndex == 0) {
					rowIndex++;
					continue;
				}
				GeneralLedger GeneralLedger = new GeneralLedger();
				for (Cell cell : row) {
					int columnIndex = cell.getColumnIndex();
					String columnName = sheet.getRow(0).getCell(columnIndex).getStringCellValue();
					System.out.println(columnName);
					if (columnPropertyMapping.containsKey(columnName.trim())) {
						columnPropertyMapping.get(columnName.trim()).accept(GeneralLedger, cell);
						GeneralLedger.setCreatedOn(new Date());
					}
				}
				ledgers.add(GeneralLedger);
				rowIndex++;
			}
			fileInputStream.close();
			workbook.close();

			if (!CollectionUtils.isNullOrEmpty(ledgers)) {
				ledgers.forEach(GeneralLedger -> {
					GeneralLedger.setGlId("GL000" + generalLedgerRepository.count() + 1);
					
					generalLedgerRepository.save(GeneralLedger);
				});
			}
			return ledgers;
		}
		return new ArrayList<GeneralLedger>();
	}

	private File convertMultiPartToFile(MultipartFile file) throws IOException {
		File convFile = new File(file.getOriginalFilename());
		FileOutputStream fos = new FileOutputStream(convFile);
		fos.write(file.getBytes());
		fos.close();
		return convFile;
	}

	public Page<GeneralLedger> generalLedgerPagination(PageRequestData t) {
		Pageable pageable = PageRequest.of(
	            t.getPage(),
	            t.getSize()
	    );

	    if (t.getSearch() != null && !t.getSearch().isEmpty() && !"".equalsIgnoreCase(t.getSearch()) ) {
	        return generalLedgerRepository.findBySearchData(t.getSearch(), pageable);
	    } else {
	        return generalLedgerRepository.findAllPages(pageable);
	    }
	}

}
