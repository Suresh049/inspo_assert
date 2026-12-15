package com.inspoworks.ats.api.masters.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.masters.model.ConflictOfInterest;
import com.inspoworks.ats.api.masters.service.ConflictOfInterestService;

@RestController
@CrossOrigin
@RequestMapping("/rest/api/v1/conflict-of-interest")
public class ConflictOfInterestController implements BaseCrudController<ConflictOfInterest, String> {

	@Autowired
	private ConflictOfInterestService service;

	@PostMapping("/declare")
	@Override
	public Result<ConflictOfInterest> create(@RequestBody ConflictOfInterest coi) {
		return service.create(coi);
	}

	@GetMapping("/user/{userId}")
	public List<ConflictOfInterest> getUserConflicts(@PathVariable String userId) {
		return service.getUserConflicts(userId);
	}

	@GetMapping("/check")
	public Map<String, Object> checkConflict(@RequestParam String userId, @RequestParam String entityType,
			@RequestParam String entityId) {
		return service.checkConflict(userId, entityType, entityId);
	}

	@PostMapping("/review/{id}")
	public Result<ConflictOfInterest> reviewConflict(@PathVariable String id, @RequestParam String status,
			@RequestParam(required = false) String reviewComments) {
		return service.reviewConflict(id, status, reviewComments);
	}

	@GetMapping("/pending")
	public List<ConflictOfInterest> getPendingReviews() {
		return service.getPendingReviews();
	}

	@GetMapping("/filter")
	public List<ConflictOfInterest> findWithFilters(@RequestParam(required = false) String userId,
			@RequestParam(required = false) String status, @RequestParam(required = false) String entityType) {
		return service.findWithFilters(userId, status, entityType);
	}

	@GetMapping("/all")
	@Override
	public Iterable<ConflictOfInterest> findAll() {
		return service.findAll();
	}

	@GetMapping("/{id}")
	@Override
	public ConflictOfInterest findById(@PathVariable String id) {
		return service.findById(id);
	}

	@Override
    public Result<ConflictOfInterest> update(@RequestBody ConflictOfInterest t) {
        return service.update(t);
    }

    @PutMapping("/update/{id}")
    public Result<ConflictOfInterest> updateById(
            @PathVariable String id,
            @RequestBody ConflictOfInterest t) {
        t.setId(id);
        return service.update(t);
    }
@DeleteMapping("/delete/{id}")
	public Result<ConflictOfInterest> delete(@PathVariable String id) {
		return service.delete(id);
	}

}
