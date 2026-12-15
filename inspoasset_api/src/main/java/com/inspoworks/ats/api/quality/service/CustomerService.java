package com.inspoworks.ats.api.quality.service;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.inspoworks.ats.api.almaha.BusinessPartnerDto;
import com.inspoworks.ats.api.almaha.ItemDto;
import com.inspoworks.ats.api.almaha.ODataListResponse;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.dto.Result;
import com.inspoworks.ats.api.masters.service.InsuranceService;
import com.inspoworks.ats.api.quality.Customer;
import com.inspoworks.ats.api.quality.ProductMaster;
import com.inspoworks.ats.api.quality.repository.CustomerRepository;
import com.inspoworks.ats.api.quantity.model.CustomerSummary;
import com.inspoworks.ats.api.quantity.model.ProductSummary;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import java.time.LocalDateTime;
import java.time.LocalDate;


@Service
public class CustomerService {
	private Logger logger = LogManager.getLogger(CustomerService.class);
	
	@Autowired
	private  CustomerRepository customerRepository;

	public Result<Customer> create( Customer t) {
		// TODO Auto-generated method stub
		Result<Customer> result=new Result<Customer>();
//		Optional<Customer> optional =customerRepository.findByEmail(t.getEmail());
//		if(optional.isPresent()) {
//			result.setCode("9999");
//			result.setMessage("Customer email already exists.");
//			return result;
//		}
		CommonUtil.setCreatedOn(t);
		customerRepository.save(t);
		result.setCode("0000");
		return result;
	}

	public Result<Customer> update(Long id, Customer t) {
    Result<Customer> result = new Result<>();
    try {
  
        Optional<Customer> existingOptional = customerRepository.findById(id);
        if (!existingOptional.isPresent()) {
            result.setCode("9999");
            result.setMessage("Customer not found with id: " + id);
            return result;
        }

        Customer existing = existingOptional.get();

       
//        if (t.getEmail() != null && !t.getEmail().equalsIgnoreCase(existing.getEmail())) {
//            Optional<Customer> emailCheck = customerRepository.findByEmail(t.getEmail());
//            if (emailCheck.isPresent() && !emailCheck.get().getId().equals(id)) {
//                result.setCode("9999");
//                result.setMessage("Email already in use by another customer.");
//                return result;
//            }
//        }
//
//    
//        if (t.getFirstName() != null)  existing.setFirstName(t.getFirstName());
//        if (t.getLastName()  != null)  existing.setLastName(t.getLastName());
//        if (t.getEmail()     != null)  existing.setEmail(t.getEmail());
//        if (t.getPhone()     != null)  existing.setPhone(t.getPhone());
//        if (t.getAddress()   != null)  existing.setAddress(t.getAddress());
//        if (t.getCity()      != null)  existing.setCity(t.getCity());
//        if (t.getState()     != null)  existing.setState(t.getState());
//        if (t.getPinCode()   != null)  existing.setPinCode(t.getPinCode());
//        if (t.getCountry()   != null)  existing.setCountry(t.getCountry());
//        if (t.getStatus()    != null)  existing.setStatus(t.getStatus());



        customerRepository.save(existing);

        result.setCode("0000");
        result.setMessage("Customer updated successfully.");
        result.setData(existing);

    } catch (Exception e) {
        result.setCode("9999");
        result.setMessage(e.getMessage());
    }
    return result;
}
	public Result<Customer> getById(Long id) {
		// TODO Auto-generated method stub
		return null;
	}


public Page<Customer> getAll(PageRequestData d) {
    Pageable pageable = PageRequest.of(d.getPage(), d.getSize());

    String search = (d.getSearch() != null && !d.getSearch().isEmpty())
                    ? d.getSearch().toLowerCase() : null;

    String status = (d.getStatus() != null && !d.getStatus().isEmpty())
                    ? d.getStatus() : null;

    LocalDateTime startDate = null;
    LocalDateTime endDate   = null;
    try {
        if (d.getStartDate() != null && !d.getStartDate().isEmpty())
            startDate = LocalDate.parse(d.getStartDate()).atStartOfDay();
        if (d.getEndDate() != null && !d.getEndDate().isEmpty())
            endDate = LocalDate.parse(d.getEndDate()).atTime(23, 59, 59);
    } catch (Exception e) {
        logger.warn("Invalid date: {}", e.getMessage());
    }

    return customerRepository.findByFilters(search, pageable);
}

public Result<Customer> delete(Long id) {
    Result<Customer> result = new Result<>();
    try {
        Optional<Customer> existingOptional = customerRepository.findById(id);
        if (!existingOptional.isPresent()) {
            result.setCode("9999");
            result.setMessage("Customer not found with id: " + id);
            return result;
        }

        Customer existing = existingOptional.get();
       // existing.setStatus(Customer.CustomerStatus.INACTIVE);

        customerRepository.save(existing);

        result.setCode("0000");
        result.setMessage("Customer Inactive successfully.");
        result.setData(existing);

    } catch (Exception e) {
        result.setCode("9999");
        result.setMessage(e.getMessage());
       
    }
    return result;
}
	public CustomerSummary count() {
		CustomerSummary summary =new CustomerSummary();
		summary.setActiveCount(customerRepository.findAllActiveCount());
		return summary;
	}

	public ODataListResponse<BusinessPartnerDto> bulkCreate(ODataListResponse<BusinessPartnerDto> t) {
		// TODO Auto-generated method stub
		if(t != null) {
		List<BusinessPartnerDto> list=	t.getValue();
		if(!list.isEmpty()) {
        	for (BusinessPartnerDto businessPartnerDto : list) {
        		Optional<Customer> optional=customerRepository.findByCardCode(businessPartnerDto.getCardCode());
        		if(!optional.isPresent()) {
        		Customer customer=new Customer();
        		customer.setCardCode(businessPartnerDto.getCardCode());
        		customer.setCardName(businessPartnerDto.getCardName());
        		customer.setCreatedOn(new Date());
        		customerRepository.save(customer);
        		}
			}
        }
		}
		return t;
}

	public List<Customer> getFindAll() {
		// TODO Auto-generated method stub
		return customerRepository.findAll();
	}

}
