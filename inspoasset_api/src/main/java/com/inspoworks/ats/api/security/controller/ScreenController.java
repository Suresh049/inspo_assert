package com.inspoworks.ats.api.security.controller;

import java.util.List;
import java.util.stream.Stream;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.security.model.Screen;
import com.inspoworks.ats.api.security.model.ScreenWidgetRequest;
import com.inspoworks.ats.api.security.service.ScreenService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
@RestController()
public class ScreenController implements BaseCrudController<Screen, String> {

	private Logger logger = LogManager.getLogger(ScreenController.class);

	@Autowired(required = true)
	private ScreenService screenService;

	
	@Override
	public Iterable<Screen> findAll() {
		try {
			return screenService.findAll();
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}
	 @GetMapping(value = "/all/screens")
	 public List<Screen> findAllDetails() {
	 	try {
	 		return screenService.findAllDetails();
	 	} catch (Exception e) {
	 		logger.error(StringIteration.SPACE, e);
	 	}
	 	return null;
	 }

	@GetMapping(value = "/screen/{id}")
	@Override
	public Screen findById(@PathVariable String id) {
		try {
			return screenService.findById(id);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@PostMapping(value = "/screen")
	@Override
	@ResponseBody
	public Result<Screen> create(@RequestBody Screen t) {
		try {
			return screenService.create(t);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}
	@GetMapping(value = "/screens")
public ResponseEntity<List<Screen>> findAllDetails(HttpServletRequest request) {
    try {
      
        String email = SecurityContextHolder.getContext()
                .getAuthentication().getName();

        List<Screen> screens = screenService.findScreensByUserEmail(email);
        return ResponseEntity.ok(screens);
    } catch (Exception e) {
        logger.error(StringIteration.SPACE, e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    }
}
	@PostMapping(value = "/CreateScreens") 
	@ResponseBody
	public Result<List<Screen>> createScreens(@RequestBody List<Screen> t) {
		try {
			return screenService.createScreens(t);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}
 
	@PutMapping(value = "/screen")
	@ResponseBody
	@Override
	public Result<Screen> update(@RequestBody Screen t) {
		try {
			return screenService.update(t);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}
	
	
	


	
	@DeleteMapping(value = "/screen/{id}")
	@Override
	public Result<Screen> delete(@PathVariable String id) {
		Result<Screen> result = new Result<>();
		try {
			screenService.delete(id);
			result.setCode(StringIteration.SUCCESS_CODE);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}


	@PatchMapping(value = "/screens/widgets")
@ResponseBody
public Result<List<Screen>> updateWidgets(@RequestBody ScreenWidgetRequest request) {
    try {
        return screenService.updateWidgets(request);
    } catch (Exception e) {
        logger.error(StringIteration.SPACE, e);
    }
    return null;
}
}
