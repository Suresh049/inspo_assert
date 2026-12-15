package com.inspoworks.ats.api.masters.service;

import java.util.Comparator;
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
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.SourceFund;
import com.inspoworks.ats.api.masters.repository.SourceFundRepository;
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
public class SourceFundService implements BaseService<SourceFund, String> {
	private Logger logger = LogManager.getLogger(SourceFundService.class);

	@Autowired
	private SourceFundRepository fundRepository;

	@Autowired
	private UserRepository repository;

	@Autowired
	private AssetRepository assetRepository;
	@Override
	public List<SourceFund> findAll() {
		try {
			User user = repository.findByEmail(SecurityUtil.getUserName());
			if (user != null) {
				List<SourceFund> fund = fundRepository.findByStatus("Active");
//				mongoOperations.find(new Query(Criteria.where(Constants.ORGID).is(user.getOrgId())), SourceFund.class);
				if(!fund.isEmpty()) {
					for (SourceFund sourceFund : fund) {
						Optional<User> u = repository.findById(sourceFund.getOwner());
						if(u.isPresent()) {
							sourceFund.setOwner(u.get().getFirstName()+" "+u.get().getLastName());
						}
					}
					return fund.stream().sorted(Comparator.comparing(SourceFund::getCreatedOn,Comparator.reverseOrder())).collect(Collectors.toList());
				}
			}
			return fundRepository.findByStatusIgnoreCase("Active");
		} catch (Exception e) {
			logger.error(Constants.SPACE, e);
		}
		return null;
	}

	@Override
	public SourceFund findById(String id) {
		try {
			Optional<SourceFund> fund = fundRepository.findById(id);
			if (fund.isPresent()) {
				return fund.get();
			}
		} catch (Exception e) {
			logger.error(Constants.SPACE, e);
		}
		return null;
	}

	@Override
	public Result<SourceFund> create(SourceFund t) {
		Result<SourceFund> result = new Result<>();
		try {
			  User user = repository.findByEmail(SecurityUtil.getUserName());
        if (user != null) {
            // boolean isDuplicate = fundRepository.existsByFundNameIgnoreCaseAndOwner(
            //     t.getFundName(), t.getOwner()
            // );
            List<SourceFund> list = fundRepository
                    .findByFundNameIgnoreCaseAndStatusNot(t.getFundName().trim(), "DELETE");

            if (!list.isEmpty()) {
                result.setCode("1111");
                result.setMessage("Fund name already exists.");
                return result;
            }

            CommonUtil.setCreatedOn(t);
			t.setStatus("Active");
            t.setFundId(CommonUtil.getID("FUN", fundRepository.count()));
            fundRepository.save(t);
            result.setCode("0000");
            result.setMessage("Successfully Created");
            result.setData(t);
        }

		} catch (Exception e) {
			logger.error(Constants.SPACE, e);
		}
		return result;
	}

@Override
public Result<SourceFund> update(SourceFund t) {
    Result<SourceFund> result = new Result<>();
    try {
        Optional<SourceFund> fund = fundRepository.findById(t.getFundId());
        if (fund.isPresent()) {
            List<SourceFund> list = fundRepository.findByFundName(t.getFundName());

       
            boolean isDuplicate = list.stream()
                .anyMatch(f -> !f.getFundId().equals(t.getFundId()));

            if (!isDuplicate) {
                fund.get().setFundName(t.getFundName());
                fund.get().setOwner(t.getOwner());
                fund.get().setDescription(t.getDescription());
                fundRepository.save(fund.get());
                result.setCode("0000");
                result.setMessage("Successfully Updated"); 
                result.setData(fund.get());
            } else {
                result.setCode("1111");
                result.setMessage("Already exist");
            }
        } else {
            result.setCode("4040");
            result.setMessage("Fund not found");
        }

    } catch (Exception e) {
        logger.error(Constants.SPACE, e);
    }
    return result;
}
	@Override
	public Result<SourceFund> delete(String id) {
		Result<SourceFund> result = new Result<>();
		try {
			 boolean isUsedInAsset = assetRepository.existsByFundingSource(id);
        if (isUsedInAsset) {
            result.setCode("1112");
            result.setMessage("Cannot delete. This fund is already used in an asset.");
            return result;
        }
			Optional<SourceFund> fund = fundRepository.findById(id);
			if (fund.isPresent()) {
				// fundRepository.delete(fund.get());
				 SourceFund sourceFund = fund.get();
				CommonUtil.setModifiedOn(sourceFund); 
				sourceFund.setStatus("DELETE");      
				fundRepository.save(sourceFund);
				result.setCode("0000");
				result.setMessage("Successfully Deleted");
			}

		} catch (Exception e) {
			logger.error(Constants.SPACE, e);
		}
		return result;
	}
	
	public void updateKey(Map<String, BiConsumer<SourceFund, Cell>> columnPropertyMapping) {
		columnPropertyMapping.put("costCenter", (SourceFund, cell) -> SourceFund.setFundName(cell.getStringCellValue()));
		columnPropertyMapping.put("user", (SourceFund, cell) -> SourceFund.setOwner(cell.getStringCellValue())); 
		columnPropertyMapping.put("description", (SourceFund, cell) -> SourceFund.setDescription(cell.getStringCellValue()));  
	}
	

	public List<SourceFund> fileReader(MultipartFile file , String sheetIndex) throws FileNotFoundException, IOException { 
		 User user = repository.findByEmail(SecurityUtil.getUserName());
		
			if(user!=null) {
			
			FileInputStream fileInputStream = new FileInputStream(convertMultiPartToFile(file));		
			XSSFWorkbook workbook = new XSSFWorkbook(fileInputStream); 
			List<SourceFund> funds = new ArrayList<SourceFund>(); 
			XSSFSheet sheet = workbook.getSheetAt(Integer.parseInt(sheetIndex));   
			Map<String, BiConsumer<SourceFund, Cell>> columnPropertyMapping = new HashMap<>();  
			updateKey(columnPropertyMapping);
	 
			int rowIndex = 0;  
			for (Row row : sheet) { 
			    if (rowIndex == 0) {
	 		        rowIndex++;
			        continue;
			    } 
			    SourceFund SourceFund = new SourceFund();
 			    for (Cell cell : row) {
			        int columnIndex = cell.getColumnIndex();
			        String columnName = sheet.getRow(0).getCell(columnIndex).getStringCellValue();   
			        System.out.println(columnName);
			        if (columnPropertyMapping.containsKey(columnName.trim())) {  
				        columnPropertyMapping.get(columnName.trim()).accept(SourceFund, cell);
				        SourceFund.setCreatedOn(new Date());
				      }
			    }
 			   funds.add(SourceFund); 
			    rowIndex++;  
			} 
	        fileInputStream.close();  
	        workbook.close(); 
	        
			if(!CollectionUtils.isNullOrEmpty(funds)) {
				funds.forEach(SourceFund->{
					SourceFund.setFundId("SF000" + fundRepository.count()+1);
 					fundRepository.save(SourceFund);
				});	
			} 
			 return funds;
		}
		return new ArrayList<SourceFund>();
	}
	
	private File convertMultiPartToFile(MultipartFile file ) throws IOException {
	    File convFile = new File( file.getOriginalFilename() );
	    FileOutputStream fos = new FileOutputStream( convFile );
	    fos.write(file.getBytes());
	    fos.close();
	    return convFile;
	}

	public Page<SourceFund> fundPagination(PageRequestData t) {
		Pageable pageable = PageRequest.of(
	            t.getPage(),
	            t.getSize()
	    );

	    if (t.getSearch() != null && !t.getSearch().isEmpty() && !"".equalsIgnoreCase(t.getSearch()) ) {
	        return fundRepository.findBySearchData(t.getSearch(), pageable);
	    } else {
	        return fundRepository.findAllPages(pageable);
	    }
	}

	

}
