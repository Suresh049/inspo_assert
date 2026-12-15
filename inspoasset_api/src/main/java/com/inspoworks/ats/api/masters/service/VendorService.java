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
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.Contract;
import com.inspoworks.ats.api.masters.model.Vendor;
import com.inspoworks.ats.api.masters.repository.ContractRepository;
import com.inspoworks.ats.api.masters.repository.VendorRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;

@Component
public class VendorService implements BaseService<Vendor, String> {
	private Logger logger = LogManager.getLogger(VendorService.class);

	@Autowired
	private VendorRepository repository;

	@Autowired
	private UserRepository userRepository;
	
	@Autowired
	private ContractRepository contractRepository;

	
	@Override
	public List<Vendor> findAll() {
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			 if (user != null) {
            List<Vendor> list = repository.findByStatusNot("DELETE"); 
            if (!list.isEmpty()) {
                return list.stream()
                        .sorted(Comparator.comparing(Vendor::getCreatedOn, Comparator.reverseOrder()))
                        .collect(Collectors.toList());
            }
        }
        return repository.findByStatusNot("Inactive");
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}

	@Override
	public Vendor findById(String id) {
		try {
			Optional<Vendor> vendor = repository.findById(id);
			if (vendor.isPresent()) {
				return vendor.get();
			}
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}

@Override
public Result<Vendor> create(Vendor t) {
    Result<Vendor> result = new Result<>();
    try {
        User user = userRepository.findByEmail(SecurityUtil.getUserName());
        if (user != null) {

            // List<Vendor> existingEmail = repository.findByEmailIdIgnoreCase(t.getEmailId().trim());
            // if (!existingEmail.isEmpty()) {
            //     result.setCode("1111");
            //     result.setMessage("Vendor with this email already exists");
            //     return result;
            // }

            // List<Vendor> existingContact = repository.findByContactNo(t.getContactNo().trim());
            // if (!existingContact.isEmpty()) {
            //     result.setCode("1111");
            //     result.setMessage("Vendor with this contact number already exists");
            //     return result;
            // }

            // List<Vendor> duplicate = repository
            //         .findByContactPersonIgnoreCaseAndEmailIdIgnoreCaseAndContactNo(
            //                 t.getContactPerson().trim(),
            //                 t.getEmailId().trim(),
            //                 t.getContactNo().trim()
            //         );
            // if (!duplicate.isEmpty()) {
            //     result.setCode("1111");
            //     result.setMessage("Vendor with same details already exists");
            //     return result;
            // }
				List<Vendor> duplicate = repository
						.findByContactPersonIgnoreCaseAndEmailIdIgnoreCaseAndContactNoAndStatusIgnoreCase(
								t.getContactPerson().trim(),
								t.getEmailId().trim(),
								t.getContactNo().trim(),
								"Active"
						);
				if (!duplicate.isEmpty()) {
					result.setCode("1111");
					result.setMessage("Vendor with same details already exists");
					return result;
				}
            String newId = generateUniqueVendorId();
            t.setVendorId(newId);

            CommonUtil.setCreatedOn(t);
            // t.setVendorId(CommonUtil.getID("VDR", repository.count() + 1));
			t.setStatus("Active");
            repository.save(t);
            result.setCode("0000");
            result.setMessage("Successfully Created");
            result.setData(t);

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

@Override
	public Result<Vendor> update(Vendor t) {
		Result<Vendor> result = new Result<>();
		try {
			Optional<Vendor> optional = repository.findById(t.getVendorId());
			if (optional.isPresent()) {
				Vendor vendor = optional.get();
				vendor.setName(t.getName());
				vendor.setContactPerson(t.getContactPerson());
				vendor.setContactNo(t.getContactNo());
				vendor.setEmailId(t.getEmailId());
				vendor.setAddress(t.getAddress());
				vendor.setCurrency(t.getCurrency());
				vendor.setDescription(t.getDescription());
				CommonUtil.setModifiedOn(t);
				repository.save(vendor);
				result.setCode("0000");
				result.setMessage("Successfully Created");
				result.setData(t);
			}

		} catch (Exception e) {
			result.setCode("1111");
			logger.error("", e);
		}
		return result;
	}

	@Override
	public Result<Vendor> delete(String id) {
		Result<Vendor> result = new Result<>();
		try {
	    boolean isUsedInContract = contractRepository.existsByVendor(id);
        if (isUsedInContract) {
            result.setCode("1112");
            result.setMessage("Cannot delete vendor. Vendor is already used in a contract.");
            return result;
        }
			// repository.deleteById(id);
			Vendor vendor = repository.findById(id).orElse(null);
        if (vendor == null) {
            result.setCode("1113");
            result.setMessage("Vendor not found.");
            return result;
        }
        vendor.setStatus("DELETE");
		repository.save(vendor);
			result.setCode("0000");
			result.setMessage("Vendor deactivated");
		} catch (Exception e) {
			result.setCode("1111");
			logger.error("", e);
		}
		return result;
	}

	public Vendor findVendorDetails(String contractId) {
		try {
			Optional<Contract> contract = contractRepository.findById(contractId);
			if(contract.isPresent()) {
				Optional<Vendor> vendor = repository.findById(contract.get().getVendor());
				if(vendor.isPresent()) {
					return vendor.get();
				}
			}
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}

	public Page<Vendor> vendorPagination(PageRequestData t) {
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
private String generateUniqueVendorId() {
    List<String> ids = repository.findAllVendorIdsSorted();

    int maxNumber = 0;

    if (ids != null && !ids.isEmpty()) {
        for (String id : ids) {
            if (id == null) continue;
            try {
                int num = Integer.parseInt(id.replaceAll("[^0-9]", ""));
                if (num > maxNumber) {
                    maxNumber = num;
                }
            } catch (NumberFormatException e) {
            
            }
        }
    }

    String newId;
    do {
        maxNumber++;
        newId = CommonUtil.getID("VDR", (long) maxNumber);
    } while (repository.existsByVendorId(newId)); 

    return newId;
}


}
