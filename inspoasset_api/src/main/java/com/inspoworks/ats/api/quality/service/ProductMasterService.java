package com.inspoworks.ats.api.quality.service;


import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.inspoworks.ats.api.almaha.ItemDto;
import com.inspoworks.ats.api.almaha.ODataListResponse;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.quality.ProductMaster;
import com.inspoworks.ats.api.quality.repository.ProductMasterRepository;
import com.inspoworks.ats.api.quality.repository.ProductRulesRepository;
import com.inspoworks.ats.api.quantity.model.CheckPointSummary;
import com.inspoworks.ats.api.quantity.model.ProductSummary;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import java.time.LocalDateTime;
import java.time.LocalDate;
import com.inspoworks.ats.api.dto.Result;


@Service
public class ProductMasterService {

    private Logger logger = LogManager.getLogger(ProductMasterService.class);
	@Autowired
    private  ProductMasterRepository productMasterRepository;

    @Autowired
    private  ProductRulesRepository productRulesRepository;

 
    public List<ProductMaster> getAll() {
        return productMasterRepository.findAll();
    }

    public Optional<ProductMaster> getById(Long id) {
        return productMasterRepository.findById(id);
    }


    public Result<ProductMaster> create(ProductMaster productMaster) {
    Result<ProductMaster> result = new Result<>();
    try {
       
        if (productMasterRepository.existsByProductCode(productMaster.getProductCode())) {
            result.setCode("9999");
            result.setMessage("Product code already exists.");
            return result;
        }

      
        if (productMasterRepository.existsByProductName(productMaster.getProductName())) {
            result.setCode("9999");
            result.setMessage("Product name already exists.");
            return result;
        }

        productMasterRepository.save(productMaster);

        result.setCode("0000");
        result.setMessage("Product created successfully.");
        result.setData(productMaster);

    } catch (Exception e) {
        result.setCode("9999");
        result.setMessage(e.getMessage());
        logger.error("Error creating product: ", e);
    }
    return result;
}
public Result<ProductMaster> update(ProductMaster request) {
    Result<ProductMaster> result = new Result<>();
    try {
       
        ProductMaster existing = productMasterRepository.findById(request.getId())
                .orElseThrow(() -> new RuntimeException("Product not found with id: " + request.getId()));
        
      
        if (request.getProductCode()  != null) existing.setProductCode(request.getProductCode());
        if (request.getProductName()  != null) existing.setProductName(request.getProductName());
//        if (request.getDescription()  != null) existing.setDescription(request.getDescription());
//        if (request.getCategory()     != null) existing.setCategory(request.getCategory());
//        if (request.getUom()          != null) existing.setUom(request.getUom());
//       // if (request.getStandardPrice()!= null) existing.setStandardPrice(request.getStandardPrice());
//        if (request.getStatus()       != null) existing.setStatus(request.getStatus());

        productMasterRepository.save(existing);

        result.setCode("0000");
        result.setMessage("Product updated successfully.");
        result.setData(existing);

    } catch (Exception e) {
        result.setCode("9999");
        result.setMessage(e.getMessage());
        logger.error("Error updating product: ", e);
    }
    return result;
}

// public Result<ProductMaster> delete(Long id) {
//     Result<ProductMaster> result = new Result<>();
//     try {
//         ProductMaster existing = productMasterRepository.findById(id)
//                 .orElseThrow(() -> new RuntimeException("Product not found with id: " + id));

//         existing.setStatus("INACTIVE");
//         productMasterRepository.save(existing);

//         result.setCode("0000");
//         result.setMessage("Product deleted successfully.");
//         result.setData(existing);

//     } catch (Exception e) {
//         result.setCode("9999");
//         result.setMessage(e.getMessage());
//         logger.error("Error deleting product: ", e);
//     }
//     return result;
// }
    
public Result<ProductMaster> delete(Long id) {
    Result<ProductMaster> result = new Result<>();
    try {
        ProductMaster existing = productMasterRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Product not found with id: " + id));

        boolean hasRules = productRulesRepository.existsByProductCode(existing.getProductCode());
        
        if (hasRules) {
            result.setCode("9999");
            result.setMessage("Cannot delete product. It is associated with existing product rules.");
            return result;
        }

       
        productMasterRepository.delete(existing);

        result.setCode("0000");
        result.setMessage("Product deleted successfully.");
        result.setData(existing);

    } catch (Exception e) {
        result.setCode("9999");
        result.setMessage(e.getMessage());
        logger.error("Error deleting product: ", e);
    }
    return result;
}
public Page<ProductMaster> pageData(PageRequestData d) {
    Pageable pageable = PageRequest.of(d.getPage(), d.getSize());

    String search = (d.getSearch() != null && !d.getSearch().isEmpty())
                    ? d.getSearch().toLowerCase() : null;


    return productMasterRepository.findByFilters(search, pageable);
}

public ProductSummary count() {
		// TODO Auto-generated method stub
		
		ProductSummary summary =new ProductSummary();
		summary.setActiveCount(productMasterRepository.findAllActiveCount());
//		summary.setInactiveCount(productMasterRepository.findAllInActiveCount());
//		summary.setTotalCount(productMasterRepository.findAllCount());
//		summary.setCategoryCount(productMasterRepository.findAllCategoryCount());
		return summary;
	}

public ODataListResponse<ItemDto> bulkCreate(ODataListResponse<ItemDto> t) {
	// TODO Auto-generated method stub
	if(t != null) {
	List<ItemDto> list=	t.getValue();
	if(!list.isEmpty()) {

    	for (ItemDto itemDto : list) {
    		Optional<ProductMaster> optional=productMasterRepository.findByProductCode(itemDto.getItemCode());
    		if(!optional.isPresent()) {
    		ProductMaster product=new ProductMaster();
    		product.setProductCode(itemDto.getItemCode());
    		product.setProductName(itemDto.getItemName());
    		productMasterRepository.save(product);
    		}
		}
    
	}
	}
	return t;
}

public List<ProductMaster> getRuleProductAll() {
	// TODO Auto-generated method stub
	return productMasterRepository.getRuleProductAll();
}
}
