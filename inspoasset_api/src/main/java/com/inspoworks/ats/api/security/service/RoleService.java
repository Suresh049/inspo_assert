package com.inspoworks.ats.api.security.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.base.util.ConfigUtil;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.security.model.Role;
import com.inspoworks.ats.api.security.repository.RoleRepository;
import com.inspoworks.ats.api.security.repository.UserRepository;

@Component
public class RoleService implements BaseService<Role, String> {

	private Logger logger = LogManager.getLogger(RoleService.class);

	@Autowired(required = true)
	private RoleRepository roleRepository;
	
	@Autowired
	private UserRepository userRepository;

	@Override
	public List<Role> findAll() {
		try {

			// return roleRepository.findAll();
			List<Role> roles = roleRepository.findAllRolesSorted();
			return roles;

		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return new ArrayList<>();
	}

	@Override
	public Role findById(String id) {
		try {
			Optional<Role> option = roleRepository.findById(id);
			if (option.isPresent()) {
				return option.get();
			}
			return null;
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	public Role findByRoleId(String id) {
		try {
			Optional<Role> option = roleRepository.findByRoleId(id);
			if (option.isPresent()) {
				return option.get();
			}

		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@Override
	public Result<Role> create(Role t) {
		Result<Role> result = new Result<>();
		try {

			Optional<Role> r = roleRepository.findByRoleName(t.getRoleName());
			if (r.isPresent()) {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage(StringIteration.ROLENAMEALREADYEXIST);
			} else {
				t.setRoleId(CommonUtil.getShortID("RL", roleRepository.count() + 1));
				CommonUtil.setCreatedOn(t);
				if (t.getScreens() != null) {
					t.getScreens().forEach(screen -> {
						screen.setId(null);

					});
				}
				Role role = roleRepository.save(t);
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setMessage(StringIteration.SUCCESSFULLYCREATED);
				result.setData(role);
			}

			return result;
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(e.getMessage());
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

	@Override
	public Result<Role> update(Role t) {
		Result<Role> result = new Result<>();
		try {
			if (t != null) {
				Optional<Role> optional = roleRepository.findById(t.getRoleId());
				if (optional.isPresent()) {
					Role role = optional.get();
					role.setDescription(t.getDescription());
					role.setRoleName(t.getRoleName());
					role.setRoleService(t.getRoleService());
					role.setScreens(t.getScreens());
					CommonUtil.setModifiedOn(role);
					Role roleResult = roleRepository.save(role);
					result.setCode(StringIteration.SUCCESS_CODE);
					result.setMessage(StringIteration.SUCCESSFULLYUPDATED);
					result.setData(roleResult);
				} else {
					result.setCode(StringIteration.ERROR_CODE1);
					result.setMessage(StringIteration.NOTEXISTS);
					result.setData(null);
				}

			} else {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage(StringIteration.SHOULDNOTBEEMPTY);
			}
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(Constants.ERROR);
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

	@Override
	public Result<Role> delete(String id) {
		Result<Role> result = new Result<>();
		try {
			 boolean isRoleInUse = userRepository.existsByRoleId(id);
            if (isRoleInUse) {
                result.setCode(StringIteration.ERROR_CODE1);
                result.setMessage("Cannot delete role. It is assigned to one or more users.");
                return result;
            }
			Optional<Role> tr = roleRepository.findById(id);
			if (tr.isPresent()) {
				roleRepository.delete(tr.get());
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setMessage(id + StringIteration.DELETEDSUCCESSFULLY);
				return result;
			}

		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(e.getMessage());
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

	public Page<Role> rolePagination(PageRequestData t) {
		Pageable pageable = PageRequest.of(
	            t.getPage(),
	            t.getSize()
	    );

	    if (t.getSearch() != null && !t.getSearch().isEmpty() && !"".equalsIgnoreCase(t.getSearch()) ) {
	        return roleRepository.findBySearchData(t.getSearch(), pageable);
	    } else {
	        return roleRepository.findAllPages(pageable);
	    }
	}

	

}
