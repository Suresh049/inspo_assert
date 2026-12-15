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
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.InspectionSchedule;
import com.inspoworks.ats.api.masters.service.InspectionScheduleService;
import org.springframework.data.domain.Page;


@RestController
@CrossOrigin
@RequestMapping("/rest/api/v1")
public class InspectionScheduleController {

	@Autowired
	private InspectionScheduleService inspectionScheduleService;

	@GetMapping("/inspection-schedules")
	public List<InspectionSchedule> findAll() {
		return inspectionScheduleService.findAll();
	}

	@PostMapping("/inspection-schedule")
	public Result<InspectionSchedule> create(@RequestBody InspectionSchedule schedule) {
		return inspectionScheduleService.create(schedule);
	}

	@PutMapping("/inspection-schedule")
	public Result<InspectionSchedule> update(@RequestBody InspectionSchedule schedule) {
		return inspectionScheduleService.update(schedule);
	}

	@DeleteMapping("/inspection-schedule/{scheduleId}")
	public Result<InspectionSchedule> delete(@PathVariable String scheduleId) {
		return inspectionScheduleService.delete(scheduleId);
	}

//	@PutMapping("/inspection-schedules/generate-due")
//	public Result<Integer> generateDue(@RequestBody(required = false) Map<String, Object> body) {
//		return inspectionScheduleService.generateDueInspections();
//	}

	@PostMapping("/inspection-schedules/page")
	public Page<InspectionSchedule> inspectionSchedulePagination(@RequestBody PageRequestData t) {
		return inspectionScheduleService.inspectionSchedulePagination(t);
	}
}
