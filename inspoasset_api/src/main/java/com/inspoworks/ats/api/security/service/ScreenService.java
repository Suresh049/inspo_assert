package com.inspoworks.ats.api.security.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.security.model.RoleServices;
import com.inspoworks.ats.api.security.model.Screen;
import com.inspoworks.ats.api.security.model.ScreenWidgetRequest;
import com.inspoworks.ats.api.security.model.UserAuth;
import com.inspoworks.ats.api.security.repository.RoleRepository;
import com.inspoworks.ats.api.security.repository.ScreenRepository;
import com.inspoworks.ats.api.security.repository.UserAuthRepository;
import com.inspoworks.ats.api.security.repository.UserRepository;
import java.util.Collections;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.model.Role;


@Component
public class ScreenService implements BaseService<Screen, String> {

	private Logger logger = LogManager.getLogger(ScreenService.class);


	
	@Autowired(required=true)
	private ScreenRepository screenRepository;
	
    @Autowired
	private UserAuthRepository userAuthRepository;

	 @Autowired
	private UserRepository userRepository;

	@Autowired
	private RoleRepository roleRepository;

	
	
	@Override
	public List<Screen> findAll() {
		try {
			return  screenRepository.findAll();
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return new ArrayList<>();
	}

	
	
	@Override
	public Screen findById(String id) {
		try {
			Optional<Screen> option=screenRepository.findById(id);
			if(option.isPresent()) {
				return option.get();
			}
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	
	
	@Override
	public Result<Screen> create(Screen t) {
		Result<Screen> result = new Result<>();
		try {
			t.setCreatedOn(new Date());
			t.setScreenId(System.currentTimeMillis()+"");
			Screen s = screenRepository.save(t);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setMessage(StringIteration.SUCCESSFULLYCREATED);
			result.setData(s);
			return  result;
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}
	
	

	@Override
	public Result<Screen> update(Screen t) {
		Result<Screen> result = new Result<>();
		try {
			Screen s = screenRepository.save(t);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setMessage(StringIteration.SUCCESSFULLYUPDATED);
			result.setData(s);
			return result;
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}
	

	@Override
	public Result<Screen> delete(String id) {
		Result<Screen> result=new Result<>();
		try {
		      Optional<Screen> tr=screenRepository.findById(id);
				if(tr.isPresent()) {
					screenRepository.delete(tr.get());
					result.setCode(StringIteration.SUCCESS_CODE);
					result.setMessage(id +StringIteration.DELETEDSUCCESSFULLY);
					return result; 
				}
			} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
			result.setCode(StringIteration.ERROR_CODE1);
		}
		return result;
	}



	public List<Screen> findAllDetails() {

		try {
			return screenRepository.findAll();
			
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		
		return null;
	}



	public Result<List<Screen>> createScreens(List<Screen> screens) {
		Result<List<Screen>> result = new Result<>();
		List<Screen> list = new ArrayList<Screen>();
		if(!screens.isEmpty()) {
			for(Screen screen : screens) {
				Screen update = screenRepository.save(screen);
				list.add(update);
			}
			result.setCode(Constants.SUCCESS);
			result.setMessage(Constants.SUCCESSFULLYUPDATED);
			result.setData(list);
		}
 		return result;
	}

 
public List<Screen> findScreensByUserEmail(String email) {
    try {
       
        Optional<UserAuth> authOpt = userAuthRepository.findByEmailId(email);
        if (authOpt.isEmpty()) {
            logger.warn("No auth found for email: {}", email);
            return Collections.emptyList();
        }

        
        Optional<User> userOpt = userRepository.findById(authOpt.get().getUserId());
        if (userOpt.isEmpty()) {
            logger.warn("No user found for userId: {}", authOpt.get().getUserId());
            return Collections.emptyList();
        }

        String roleId = userOpt.get().getRoleId();
        Optional<Role> roleOpt = roleRepository.findByRoleId(roleId);
        if (roleOpt.isEmpty()) {
            logger.warn("No role found for roleId: {}", roleId);
            return Collections.emptyList();
        }
        List<RoleServices> roleServices = roleOpt.get().getScreens();
        if (roleServices == null || roleServices.isEmpty()) {
            logger.warn("No screens assigned for roleId: {}", roleId);
            return Collections.emptyList();
        }
        List<String> screenIds = roleServices.stream()
                .map(RoleServices::getScreenId)
                .filter(id -> id != null && !id.isBlank())
                .collect(Collectors.toList());

        logger.info("Role {} has screenIds: {}", roleId, screenIds);
        List<Screen> screens = screenRepository.findAllById(screenIds);

        return screens.stream()
                .sorted(Comparator.comparing(Screen::getCreatedOn,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toList());

    } catch (Exception e) {
        logger.error("Error fetching screens for user: {}", email, e);
        return Collections.emptyList();
    }
}

	public Result<List<Screen>> updateWidgets(ScreenWidgetRequest request) {
    Result<List<Screen>> result = new Result<>();
    try {
        if (request.getScreenIds() == null || request.getScreenIds().isEmpty()) {
            result.setCode("ERROR");
            result.setMessage("screenIds must not be empty");
            return result;
        }

        int updatedCount = screenRepository.updateWidgetsByScreenIds(
                request.getScreenIds(),
                request.isWidgets()
        );

     
        List<Screen> updatedScreens = screenRepository.findAllById(request.getScreenIds());

        result.setCode("SUCCESS");
        result.setMessage(updatedCount + " screen(s) updated");
        result.setData(updatedScreens);

    } catch (Exception e) {
        logger.error(StringIteration.SPACE, e);
        result.setCode("ERROR");
        result.setMessage("Failed to update widgets");
    }
    return result;
}	
		
		
	
	
	
	
}
