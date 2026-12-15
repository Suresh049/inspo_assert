package com.inspoworks.ats.api.masters.service;

import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.Inspection;
import com.inspoworks.ats.api.masters.model.InspectionSchedule;
import com.inspoworks.ats.api.masters.repository.InspectionRepository;
import com.inspoworks.ats.api.masters.repository.InspectionScheduleRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.LocalDate;
import com.inspoworks.ats.api.masters.repository.InspectionFormRepository;
import com.inspoworks.ats.api.repository.AssetRepository;
import com.inspoworks.ats.api.model.Asset;

@Component
public class InspectionScheduleService {

	private static final Logger logger = LogManager.getLogger(InspectionScheduleService.class);

	@Autowired
	private InspectionScheduleRepository scheduleRepository;

	@Autowired
	private InspectionRepository inspectionRepository;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private InspectionFormRepository inspectionFormRepository;

	@Autowired
	private AssetRepository assetRepository;

	public List<InspectionSchedule> findAll() {
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if (user == null)
				return List.of();
			// return scheduleRepository.findAll();
			List<InspectionSchedule> schedules = scheduleRepository.findAll();
			schedules.forEach(s -> {
				if (s.getInspectorId() != null) {
					User inspector = userRepository.findById(s.getInspectorId()).orElse(null);
					if (inspector != null) {
						s.setInspectorName(inspector.getFirstName() + " " + inspector.getLastName());
					}
				}
				enrichSchedule(s);
			});

			return schedules;
		} catch (Exception e) {
			logger.error("", e);
			return List.of();
		}
	}

	public Result<InspectionSchedule> create(InspectionSchedule schedule) {
		Result<InspectionSchedule> result = new Result<>();
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if (user == null) {
				result.setCode(StringIteration.ERROR_CODE1);
				return result;
			}

//			List<InspectionSchedule> existing = scheduleRepository
//				.findByFormIdAndSiteId(schedule.getFormId(), schedule.getSiteId());
//
//			boolean isDuplicate = existing.stream().anyMatch(s ->
//				s.getAssetIds() != null &&
//				schedule.getAssetIds() != null &&
//				new HashSet<>(s.getAssetIds()).equals(new HashSet<>(schedule.getAssetIds()))
//			);

//			if (isDuplicate) {
//				result.setCode(StringIteration.ERROR_CODE1);
//				result.setMessage("Schedule already exists for the same form, site and assets");
//				return result;
//			}
			schedule.setScheduleId(generateId());
			schedule.setActive(schedule.getActive() != null ? schedule.getActive() : true);

//			Date now = new Date();
//			schedule.setLastRun(now);
			// schedule.setNextDue(computeNextDue(now, schedule.getFrequency()));

			schedule.setNextDue(schedule.getStartDate());
			schedule.setLastRun(schedule.getStartDate());
			CommonUtil.setCreatedOn(schedule);
			CommonUtil.setModifiedOn(schedule);
			scheduleRepository.save(schedule);
			enrichSchedule(schedule);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setMessage(StringIteration.SUCCESSFULLYCREATED);
			result.setData(schedule);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			logger.error("", e);
		}
		return result;
	}

	private String generateId() {
		String lastId = scheduleRepository.findByLastId();

		if (lastId == null || lastId.isEmpty()) {
			return "INSCH001";
		}

		try {
			String numericPart = lastId.replaceAll("[^0-9]", "");
			int nextNumber = Integer.parseInt(numericPart) + 1;

			return String.format("INSCH%03d", nextNumber);
		} catch (NumberFormatException e) {
			return String.format("INSCH%03d", scheduleRepository.count() + 1);
		}
	}

	public Result<InspectionSchedule> update(InspectionSchedule schedule) {
		Result<InspectionSchedule> result = new Result<>();
		try {
			if (schedule.getScheduleId() == null || scheduleRepository.findById(schedule.getScheduleId()).isEmpty()) {
				result.setCode(StringIteration.ERROR_CODE1);
				return result;
			}
//				List<InspectionSchedule> existing = scheduleRepository
//				.findByFormIdAndSiteId(schedule.getFormId(), schedule.getSiteId());
//
//			boolean isDuplicate = existing.stream().anyMatch(s ->
//				s.getAssetIds() != null &&
//				schedule.getAssetIds() != null &&
//				new HashSet<>(s.getAssetIds()).equals(new HashSet<>(schedule.getAssetIds()))
//			);
//
//			if (isDuplicate) {
//				result.setCode(StringIteration.ERROR_CODE1);
//				result.setMessage("Schedule already exists for the same form, site and assets");
//				return result;
//			}

			schedule.setNextDue(schedule.getStartDate());
			schedule.setLastRun(schedule.getStartDate());
			CommonUtil.setModifiedOn(schedule);
			scheduleRepository.save(schedule);
			enrichSchedule(schedule);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(schedule);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			logger.error("", e);
		}
		return result;
	}

	public Result<InspectionSchedule> delete(String scheduleId) {
		Result<InspectionSchedule> result = new Result<>();
		try {
			scheduleRepository.deleteById(scheduleId);
			result.setCode(StringIteration.SUCCESS_CODE);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			logger.error("", e);
		}
		return result;
	}

//	/**
//	 * Create inspection instances for schedules that are due (nextDue <= today,
//	 * active)
//	 */
//	public Result<Integer> generateDueInspections() {
//		Result<Integer> result = new Result<>();
//		try {
//			User user = userRepository.findByEmail(SecurityUtil.getUserName());
//			if (user == null) {
//				result.setCode(StringIteration.ERROR_CODE1);
//				return result;
//			}
//			List<InspectionSchedule> schedules = scheduleRepository.findAll();
//			Calendar today = Calendar.getInstance();
//			today.set(Calendar.HOUR_OF_DAY, 23);
//			today.set(Calendar.MINUTE, 59);
//			today.set(Calendar.SECOND, 59);
//			Date now = today.getTime();
//			int created = 0;
//			for (InspectionSchedule s : schedules) {
//				if (!Boolean.TRUE.equals(s.getActive()))
//					continue;
//				Date nextDue = s.getNextDue();
//				if (nextDue == null)
//					continue;
//				if (nextDue.after(now))
//					continue;
//				Inspection insp = new Inspection();
//				insp.setFormIds(s.getFormId());
//				//insp.setSiteId(s.getSiteId());
//				insp.setScheduledDate(nextDue);
//				// insp.setStatus("DRAFT");
//				insp.setStatus("SCHEDULED");
//				insp.setInspectionId(CommonUtil.getID("INSP", inspectionRepository.count()));
//				CommonUtil.setCreatedOn(insp);
//				inspectionRepository.save(insp);
//				created++;
//				s.setLastRun(new Date());
//				s.setNextDue(computeNextDue(nextDue, s.getFrequency()));
//				CommonUtil.setModifiedOn(s);
//				scheduleRepository.save(s);
//			}
//			result.setCode(StringIteration.SUCCESS_CODE);
//			result.setData(created);
//		} catch (Exception e) {
//			result.setCode(StringIteration.ERROR_CODE1);
//			logger.error("", e);
//		}
//		return result;
//	}

	private static Date computeNextDue(Date from, String frequency) {
		Calendar c = Calendar.getInstance();
		c.setTime(from);
		if ("DAILY".equals(frequency)) {
			c.add(Calendar.DAY_OF_MONTH, 1);
		} else if ("WEEKLY".equals(frequency)) {
			c.add(Calendar.WEEK_OF_YEAR, 1);
		} else if ("MONTHLY".equals(frequency)) {
			c.add(Calendar.MONTH, 1);
		} else {
			c.add(Calendar.DAY_OF_MONTH, 1);
		}
		return c.getTime();
	}

	public Page<InspectionSchedule> inspectionSchedulePagination(PageRequestData t) {
		Pageable pageable = PageRequest.of(t.getPage(), t.getSize());
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if (user == null) {
				return Page.empty(pageable);
			}

			String search = (t.getSearch() != null && !t.getSearch().isEmpty()) ? t.getSearch().toLowerCase() : null;

			Boolean active = null;
			if (t.getStatus() != null && !t.getStatus().isEmpty()) {
				active = t.getStatus().equalsIgnoreCase("ACTIVE") || t.getStatus().equalsIgnoreCase("true");
			}

			LocalDateTime startDate = null;
			LocalDateTime endDate = null;
			try {
				if (t.getStartDate() != null && !t.getStartDate().isEmpty())
					startDate = LocalDate.parse(t.getStartDate()).atStartOfDay();
				if (t.getEndDate() != null && !t.getEndDate().isEmpty())
					endDate = LocalDate.parse(t.getEndDate()).atTime(23, 59, 59);
			} catch (Exception e) {
				logger.warn("Invalid date format: {}", e.getMessage());
			}

			// Page<InspectionSchedule> page = scheduleRepository.findByFilters(
			// search, active, startDate, endDate, pageable);
			String email = user.getEmail();
			String userId = user.getUserId();

			Page<InspectionSchedule> page;

			if (user.getRoleName().equalsIgnoreCase("ADMIN") || user.getRoleName().equalsIgnoreCase("SuperAdmin")) {

				page = scheduleRepository.findByFiltersForAdmin(search, active, startDate, endDate, pageable);

			} else if (user.getRoleName().equalsIgnoreCase("Manager")) {

				page = scheduleRepository.findByFiltersForManager(search, active, startDate, endDate, email, userId,
						pageable);

			} else {

				page = scheduleRepository.findByFiltersForUser(search, active, startDate, endDate, email, userId,
						pageable);
			}

			page.getContent().forEach(this::enrichSchedule);

			return page;

		} catch (Exception e) {
			logger.error("Error in inspectionSchedulePagination", e);
			return Page.empty(pageable);
		}
	}

	private void enrichSchedule(InspectionSchedule s) {

		if (s.getInspectorId() != null) {
			userRepository.findById(s.getInspectorId()).ifPresent(
					inspector -> s.setInspectorName(inspector.getFirstName() + " " + inspector.getLastName()));
		}

		// if (s.getFormId() != null) {
		// inspectionFormRepository.findById(s.getFormId())
		// .ifPresent(form -> s.setFormName(form.getName()));
		// }
		if (s.getFormId() != null) {
			String cleanFormId = s.getFormId().replace("[", "").replace("]", "").replace("\"", "").trim();

			inspectionFormRepository.findById(cleanFormId).ifPresent(form -> s.setFormName(form.getName()));
		}
		if (s.getAssetIds() != null && !s.getAssetIds().isEmpty()) {
			List<String> names = s.getAssetIds().stream().map(id -> assetRepository.findById(id).orElse(null))
					.filter(a -> a != null).map(Asset::getAssetName).collect(Collectors.toList());
			s.setAssetNames(names);

		}
	}

	public InspectionSchedule findByIncidentId(String incidentId) {
		// TODO Auto-generated method stub
		Optional<InspectionSchedule> optional = scheduleRepository.findByIncidentId(incidentId);
		if (optional.isPresent()) {
			return optional.get();
		}
		return null;
	}

	public void deleteIncident(String id) {
		Optional<InspectionSchedule> optional = scheduleRepository.findByIncidentId(id);
		if (optional.isPresent()) {
			optional.get().setActive(false);
			scheduleRepository.save(optional.get());
		}
	}

	public List<InspectionSchedule> findByAssetId(String assetId) {
		// TODO Auto-generated method stub
		return scheduleRepository.findByAssetId(assetId);
	}

	public void deleteByIncidentId(String incidentId) {
		scheduleRepository.deleteByIncidentId(incidentId);
	}

	public void updateCron(InspectionSchedule schedule) {

		scheduleRepository.save(schedule);

	}

	public List<InspectionSchedule> findByAssetIdAndInspectorId(String assetId, String assignTo) {
		// TODO Auto-generated method stub
		return scheduleRepository.findByAssetIdAndInspectorId(assetId,assignTo);
	}
}
