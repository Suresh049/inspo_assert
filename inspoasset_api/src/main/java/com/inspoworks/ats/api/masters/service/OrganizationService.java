package com.inspoworks.ats.api.masters.service;

import java.util.List;
import java.util.Optional;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.masters.model.Organization;
import com.inspoworks.ats.api.masters.repository.OrganizationRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;

@Component
public class OrganizationService implements BaseService<Organization, String> {

	public Logger logger = LogManager.getLogger(OrganizationService.class);

	@Autowired
	private OrganizationRepository repository;

	@Autowired
	private UserRepository userRepository;

	@Override
	public List<Organization> findAll() {
		try {
			return repository.findAll();
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}

	public Organization findMyOrganization() {
		try {
			List<Organization> orgList = repository.findAll();
			if (!orgList.isEmpty()) {
				return orgList.get(0);
			}
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}

	@Override
	public Organization findById(String id) {
		try {
			Optional<Organization> optional = repository.findById(id);
			if (optional.isPresent()) {
				return optional.get();
			}
		} catch (Exception e) {
			logger.error("", e);
		}
		return null;
	}

	@Override
	public Result<Organization> create(Organization t) {
		Result<Organization> result = new Result<>();
		try {
			t.setOrgId(CommonUtil.getID("ORG", repository.count()));
			repository.save(t);
			result.setCode("0000");
			result.setMessage("Successfully Created");
			result.setData(t);
		} catch (Exception e) {
			result.setCode("1111");
			logger.error("", e);
		}
		return result;
	}

	@Override
	public Result<Organization> update(Organization t) {
		Result<Organization> result = new Result<>();
		try {

			Optional<Organization> optional = repository.findById(t.getOrgId());
			if (optional.isPresent()) {
				Organization organization = optional.get();
				organization.setOrgName(t.getOrgName());
				organization.setDescription(t.getDescription());
				organization.setAddress(t.getAddress());
				organization.setEmail(t.getEmail());
				organization.setPhoneNo(t.getPhoneNo());
				organization.setWebsite(t.getWebsite());
				organization.setLogo(t.getLogo());
				organization.setIndustry(t.getIndustry());
				organization.setEmployes(t.getEmployes());
				organization.setPlan(t.getPlan());
				repository.save(organization);
				result.setCode("0000");
				result.setMessage("Successfully Updated");
				result.setData(organization);
			}
		} catch (Exception e) {
			result.setCode("1111");
			logger.error("", e);
		}
		return result;
	}

	@Override
	public Result<Organization> delete(String id) {
		Result<Organization> result = new Result<>();
		try {
			repository.deleteById(id);
			result.setCode("0000");
			result.setMessage("Successfully Deleted");
		} catch (Exception e) {
			result.setCode("1111");
			logger.error("", e);
		}
		return result;
	}

	public Result<Organization> onboard(Organization t) {
		Result<Organization> result = new Result<>();
		try {

			Optional<User> user = userRepository.email(SecurityUtil.getUserName());
			
			// Optional<User> user = userRepository.findById(t.getUserId());
			Optional<Organization> optional = repository.findById(t.getOrgId());
			System.err.println("user-->" + optional.get().getOrgId());
			if (optional.isPresent()) {
				Organization organization = optional.get();
//				organization.setOrgName(t.getOrgName());	
				organization.setDescription(t.getDescription());
				organization.setAddress(t.getAddress());
//				organization.setEmail(t.getEmail());
				organization.setPhoneNo(t.getPhoneNo());
				organization.setWebsite(t.getWebsite());
//				organization.setLogo(t.getLogo());
				organization.setIndustry(t.getIndustry());
				organization.setEmployes(t.getEmployes());
				organization.setPlan(t.getPlan());
				repository.save(organization);
				System.err.println("organization----->" + organization);
				result.setCode("0000");
				result.setMessage("Successfully Updated");
				result.setData(organization);
			}

		} catch (Exception e) {
			result.setCode("1111");
			logger.error("", e);
		}
		return result;
	}

//	public Organization findOrgDetails() {
//		try {
//			User user = userRepository.findByEmail(SecurityUtil.getUserName());
//			if (user != null) {
//				Optional<Organization> optional = repository.findById(user.getOrgId());
//				if (optional.isPresent()) {
//					return optional.get();
//				}
//			}
//		} catch (Exception e) {
//			logger.error("", e);
//		}
//		return null;
//	}

}
