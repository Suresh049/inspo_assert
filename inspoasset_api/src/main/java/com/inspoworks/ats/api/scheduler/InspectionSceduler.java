package com.inspoworks.ats.api.scheduler;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.support.CronExpression;

import com.inspoworks.ats.api.almaha.SapB1Service;
import com.inspoworks.ats.api.base.model.Notification;
import com.inspoworks.ats.api.base.repository.NotificationRepository;
import com.inspoworks.ats.api.masters.model.Inspection;
import com.inspoworks.ats.api.masters.model.InspectionSchedule;
import com.inspoworks.ats.api.masters.repository.InspectionFormRepository;
import com.inspoworks.ats.api.masters.repository.InspectionRepository;
import com.inspoworks.ats.api.masters.repository.InspectionScheduleRepository;
import com.inspoworks.ats.api.model.Asset;
import com.inspoworks.ats.api.model.Incident;
import com.inspoworks.ats.api.repository.AssetRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.service.IncidentService;
import com.inspoworks.ats.api.websockect.WebSocketNotificationService;

@Configuration
public class InspectionSceduler {

    
    private static final int[] DAILY_REMINDER_HOURS = {10, 13, 17}; // 10 AM, 1 PM, 5 PM

    @Autowired
    private InspectionScheduleRepository scheduleRepository;

    @Autowired
    private InspectionRepository inspectionRepository;

    @Autowired
    private AssetRepository assetRepository;

    @Autowired
    private WebSocketNotificationService webSocketNotificationService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private InspectionFormRepository inspectionFormRepository;

    @Autowired
    private NotificationRepository notifyRepository;

    @Autowired
    private IncidentService incidentService;

    @Autowired
    private SapB1Service sapB1Service;
   
	@Scheduled(cron = "0 */1 * * * ?")
    public void generateDue() {

        List<InspectionSchedule> dueSchedules = new ArrayList<>();
        dueSchedules.addAll(scheduleRepository.findDueSchedules(new Date()));
        dueSchedules.addAll(scheduleRepository.findNeverRunSchedules()); // first-run

        if (!dueSchedules.isEmpty()) {

            for (InspectionSchedule inspectionSchedule : dueSchedules) {
                Date date = calculateNextDue(inspectionSchedule);
                List<String> assetIds = inspectionSchedule.getAssetIds();

                if (!assetIds.isEmpty()) {
                    
                    List<Incident> incident = incidentService.checkCurrentDateData(new Date(), "SCHEDULED",assetIds.get(0),inspectionSchedule.getCreatedBy());
                   
                    if (incident.isEmpty()) {
                        Incident inc = incidentService.findById(inspectionSchedule.getIncidentId());
                        
                        Incident c = incidentService.scheduleCreate(inc);
                       
                        Inspection inspect = buildInspection(inspectionSchedule, c, assetIds.get(0), date);
                        Inspection inspect1 = inspectionRepository.save(inspect);

                        sendCreatedNotification(inspect1, inspectionSchedule,c.getCreatedBy());

                        inspectionSchedule.setIncidentId(c.getIncidentId());
                        inspectionSchedule.setLastRun(inspectionSchedule.getNextDue());
                        inspectionSchedule.setNextDue(date);
                        scheduleRepository.save(inspectionSchedule);

                    } else {
                        List<Inspection> list = inspectionRepository.findByIncidentId(incident.get(0).getIncidentId());
                        if (list.isEmpty()) {
                            Inspection inspect = buildInspectionFromIncident(inspectionSchedule, incident.get(0),
                                    assetIds.get(0), date);
                            Inspection inspect1 = inspectionRepository.save(inspect);

                            sendCreatedNotification(inspect1, inspectionSchedule,incident.get(0).getCreatedBy());

                            inspectionSchedule.setIncidentId(incident.get(0).getIncidentId());
                            inspectionSchedule.setLastRun(inspectionSchedule.getNextDue());
                            inspectionSchedule.setNextDue(date);
                            scheduleRepository.save(inspectionSchedule);
                        }
                    }
                }
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // 2.  STATUS + REMINDER NOTIFICATIONS  (every minute)
    // ─────────────────────────────────────────────────────────────────────────────

    @Scheduled(cron = "0 */1 * * * ?")
    public void statusModified() {
        List<Inspection> inspections = inspectionRepository.findAllpendingstatus();
        if (inspections.isEmpty()) return;

        for (Inspection s : inspections) {

            LocalDate today     = LocalDate.now();
            LocalDate scheduled = s.getScheduledDate()
                    .toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
       
            if (today.isAfter(scheduled)) {
                handleOverdue(s);
                System.out.println( "todayyy iss" + today);
                System.out.println( "scheduled iss" + scheduled);
            } else {
                handleReminder(s, today, scheduled);
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // OVERDUE HANDLING
    // ─────────────────────────────────────────────────────────────────────────────

    private void handleOverdue(Inspection s) {
       

        s.setStatus("OVERDUE");
        inspectionRepository.save(s);

        String assetName      = resolveAssetName(s.getAssetId());
        String username       = resolveUsername(s.getInspectorId());
        String inspectionName = inspectionFormRepository.findByFormName(s.getFormIds());
        List<Notification> notify = notifyRepository.findByInspectionIdAndType(
                s.getInspectionId(), "INSPECTION_OVERDUE");

        if (!notify.isEmpty()) return; // already sent
        String msg = "Inspection is OVERDUE for asset: " + assetName
                + " | Inspection Forms: " + inspectionName
                + " | Inspector: " + username
                + " | Was due: " + new Date();

        webSocketNotificationService.notifyInspection("INSPECTION_OVERDUE", msg,
                s.getInspectorId(), s.getAssetId(), s.getInspectionId(), s.getCreatedBy());
        Optional<User> user =userRepository.email(s.getCreatedBy());
        if(user.isPresent()) {
        	webSocketNotificationService.notifyInspection("INSPECTION_OVERDUE",
                    msg.replace("Inspection Forms:", "Inspection Form:"),
                    user.get().getUserId(), s.getAssetId(), s.getInspectionId(), s.getCreatedBy());	
        }
        
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // REMINDER ROUTING
    // ─────────────────────────────────────────────────────────────────────────────

    private void handleReminder(Inspection s, LocalDate today, LocalDate scheduled) {
        if (s.getScheduledId() == null) {
            // Non-scheduled (ad-hoc) inspection — use hour-based window
            long diffHours = hoursBetween(new Date(), s.getScheduledDate());
            createDueSoon(s, diffHours, "hour");
            return;
        }

        Optional<InspectionSchedule> optional = scheduleRepository.findById(s.getScheduledId());
        if (optional.isEmpty()) return;

        String cronExpr = optional.get().getCronExpression();
        ScheduleFrequency freq = detectFrequency(cronExpr);

       
        long daysRemaining = today.until(scheduled, java.time.temporal.ChronoUnit.DAYS);

        switch (freq) {

            case DAILY:
                // Remind on the scheduled day itself at 10:00, 13:00, 17:00
       
                if (today.isEqual(scheduled)) {
                    handleDailyReminder(s);
                }
                break;

            case WEEKLY:
                // Remind during the last 3 days before (daysRemaining: 1, 2, 3)
                if (daysRemaining >= 1 && daysRemaining <= 3) {
                    createDueSoon(s, daysRemaining, "day");
                }
                break;

            case MONTHLY:
                // Remind during the last 7 days before (daysRemaining: 1 – 7)
                if (daysRemaining >= 1 && daysRemaining <= 7) {
                    createDueSoon(s, daysRemaining, "day");
                }
                break;

            case QUARTERLY:
                // Remind during the last 7 days of the final month (daysRemaining: 1 – 7)
                if (daysRemaining >= 1 && daysRemaining <= 7) {
                    createDueSoon(s, daysRemaining, "day");
                }
                break;

            case YEARLY:
                // Remind during the last 3 months (~90 days)
                if (daysRemaining >= 1 && daysRemaining <= 90) {
                    // Send one reminder per day — deduplication handled inside createDueSoon
                    createDueSoon(s, daysRemaining, "day");
                }
                break;

            default:
                // Fallback: treat like daily
                long diffHours = hoursBetween(new Date(), s.getScheduledDate());
                createDueSoon(s, diffHours, "hour");
                break;
        }
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // DAILY REMINDER — fires at 10 AM, 1 PM, 5 PM on the scheduled day
    // ─────────────────────────────────────────────────────────────────────────────

    private void handleDailyReminder(Inspection s) {
        int currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);

        // Is the current hour one of the designated reminder slots?
        boolean isReminderSlot = false;
        for (int slot : DAILY_REMINDER_HOURS) {
            if (currentHour == slot) {
                isReminderSlot = true;
                break;
            }
        }
        if (!isReminderSlot) return;

        // Guard: at most one notification per reminder-hour slot today
        DateRange today = todayRange();
        List<Notification> todayNotifications = notifyRepository.findByInspectionIdAndTypeAndCreatedOn(
                s.getInspectionId(), "INSPECTION_DUE_SOON", today.start, today.end);

        boolean alreadySentThisHour = todayNotifications.stream().anyMatch(n -> {
            Calendar c = Calendar.getInstance();
            c.setTime(n.getCreatedOn());
            return c.get(Calendar.HOUR_OF_DAY) == currentHour;
        });

        if (alreadySentThisHour) return;
        int  viewHours =24 - currentHour;
        sendNotification(s, viewHours, "hour");
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // GENERIC DUE-SOON CREATION  (day-unit or hour-unit)
    // ─────────────────────────────────────────────────────────────────────────────

    private void createDueSoon(Inspection s, long diff, String unit) {

        DateRange today = todayRange();
        List<Notification> todayNotifications = notifyRepository.findByInspectionIdAndTypeAndCreatedOn(
                s.getInspectionId(), "INSPECTION_DUE_SOON", today.start, today.end);

        if ("day".equalsIgnoreCase(unit)) {
            // One reminder per calendar day
            if (!todayNotifications.isEmpty()) return;
            sendNotification(s, diff, unit);
        }

        if ("hour".equalsIgnoreCase(unit)) {
            // At most 3 per day; no duplicate within the same hour
            if (todayNotifications.size() >= 3) return;

            int currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
            boolean alreadySentThisHour = todayNotifications.stream().anyMatch(n -> {
                Calendar c = Calendar.getInstance();
                c.setTime(n.getCreatedOn());
                return c.get(Calendar.HOUR_OF_DAY) == currentHour;
            });

            if (alreadySentThisHour) return;
            diff =24 - diff;
            sendNotification(s, diff, unit);
        }
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // FREQUENCY DETECTION FROM CRON EXPRESSION
    // ─────────────────────────────────────────────────────────────────────────────

    /**
     * Infers a human-readable frequency from a Spring/Quartz 6-field cron string.
     *
     * Field layout (Spring CronExpression):
     *   0=seconds  1=minutes  2=hours  3=day-of-month  4=month  5=day-of-week
     *
     * Detection rules (order matters — most-specific first):
     *   YEARLY    → month field is a single fixed value  (e.g. "0 0 8 1 3 ?")
     *   QUARTERLY → month field lists exactly 4 values   (e.g. "0 0 8 1 1,4,7,10 ?")
     *   MONTHLY   → month field is "*" AND dom is fixed  (e.g. "0 0 8 15 * ?")
     *   WEEKLY    → day-of-week field is specific        (e.g. "0 0 8 ? * MON")
     *   DAILY     → dom="*" or "?" AND dow="*" or "?"   (e.g. "0 0 8 * * ?")
     */
    private ScheduleFrequency detectFrequency(String cronExpression) {
        if (cronExpression == null || cronExpression.isBlank()) return ScheduleFrequency.DAILY;

        String[] parts = cronExpression.trim().split("\\s+");
        if (parts.length < 6) return ScheduleFrequency.DAILY;

        String dom = parts[3]; // day-of-month
        String mon = parts[4]; // month
        String dow = parts[5]; // day-of-week

        boolean monthIsWildcard = mon.equals("*") || mon.equals("?");
        boolean domIsWildcard   = dom.equals("*") || dom.equals("?");
        boolean dowIsWildcard   = dow.equals("*") || dow.equals("?");

        // YEARLY: month is a single fixed number/name (not wildcard, no comma, no slash)
        if (!monthIsWildcard && !mon.contains(",") && !mon.contains("/") && !mon.contains("-")) {
            return ScheduleFrequency.YEARLY;
        }

        // QUARTERLY: month lists exactly 4 comma-separated values
        if (mon.contains(",")) {
            String[] months = mon.split(",");
            if (months.length == 4) return ScheduleFrequency.QUARTERLY;
        }

        // MONTHLY: month is wildcard, dom is a fixed value
        if (monthIsWildcard && !domIsWildcard && dowIsWildcard) {
            return ScheduleFrequency.MONTHLY;
        }

        // WEEKLY: day-of-week is a specific value (not wildcard)
        if (!dowIsWildcard) {
            return ScheduleFrequency.WEEKLY;
        }

        // DAILY: everything else (dom and dow are wildcards)
        return ScheduleFrequency.DAILY;
    }

    private enum ScheduleFrequency {
        DAILY, WEEKLY, MONTHLY, QUARTERLY, YEARLY
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // NEXT-DUE CALCULATION
    // ─────────────────────────────────────────────────────────────────────────────

    private Date calculateNextDue(InspectionSchedule schedule) {
        CronExpression cron = CronExpression.parse(schedule.getCronExpression());

        ZonedDateTime baseTime;
        if (schedule.getNextDue() != null) {
            baseTime = schedule.getNextDue().toInstant().atZone(ZoneId.systemDefault());
        } else if (schedule.getStartDate() != null) {
            baseTime = schedule.getStartDate().toInstant().atZone(ZoneId.systemDefault());
        } else {
            baseTime = ZonedDateTime.now();
        }

        ZonedDateTime nextRun = cron.next(baseTime);
        return Date.from(nextRun.toInstant());
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // NOTIFICATION DISPATCH
    // ─────────────────────────────────────────────────────────────────────────────

    private void sendNotification(Inspection s, long diff, String unit) {
        String inspectionName = inspectionFormRepository.findByFormName(s.getFormIds());
        String username       = resolveUsername(s.getInspectorId());
        String assetName      = resolveAssetName(s.getAssetId());

        webSocketNotificationService.notifyInspection(
                "INSPECTION_DUE_SOON",
                "Inspection due in " + diff + " " + unit + "(s) for asset: " + assetName
                        + " | Inspection Forms: " + inspectionName
                        + " | Inspector: " + username
                        + " | Due: " + s.getScheduledDate(),
                s.getInspectorId(), s.getAssetId(), s.getInspectionId(), s.getCreatedBy());
    }

    private void sendCreatedNotification(Inspection inspect1, InspectionSchedule schedule, String createdBy) {
        String assetName      = resolveAssetName(inspect1.getAssetId());
        String inspectionName = inspectionFormRepository.findByFormName(inspect1.getFormIds());

        webSocketNotificationService.notifyInspection(
                "INSPECTION_CREATED",
                "New inspection created for asset: " + assetName
                        + " | Inspection Forms: " + inspectionName
                        + " | Date: " + new Date(),
                inspect1.getInspectorId(), inspect1.getAssetId(),
                inspect1.getInspectionId(), schedule.getCreatedBy());
        Optional<User> user =userRepository.email(createdBy);
        if(user.isPresent()) {
        	 webSocketNotificationService.notifyInspection(
                     "INSPECTION_CREATED",
                     "New inspection created for asset: " + assetName
                             + " | Inspection Forms: " + inspectionName
                             + " | Date: " + new Date(),
                     user.get().getUserId(), inspect1.getAssetId(),
                     inspect1.getInspectionId(), schedule.getCreatedBy());
        }
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // INSPECTION BUILDERS  (reduce duplication in generateDue)
    // ─────────────────────────────────────────────────────────────────────────────

    private Inspection buildInspection(InspectionSchedule schedule, Incident incident,
                                       String assetId, Date scheduledDate) {
        Inspection inspect = new Inspection();
        inspect.setInspectionId(generateInspectionId());
        inspect.setCreatedBy(schedule.getCreatedBy());
        inspect.setCreatedOn(new Date());
        inspect.setAssetId(assetId);
        inspect.setAuditId(null);
        if (!incident.getFormIds().isEmpty()) {
            inspect.setFormIds(incident.getFormIds());
        }
        inspect.setFormVersion(0);
        inspect.setInspectorId(schedule.getInspectorId());
        inspect.setScheduledDate(scheduledDate);
        inspect.setLocationId(null);
        inspect.setScheduled(true);
        inspect.setScheduledId(schedule.getScheduleId());
        inspect.setVersionNo(0);
        inspect.setIncidentId(incident.getIncidentId());
        return inspect;
    }

    private Inspection buildInspectionFromIncident(InspectionSchedule schedule, Incident incident,
                                                   String assetId, Date scheduledDate) {
        Inspection inspect = buildInspection(schedule, incident, assetId, scheduledDate);
        inspect.setFormIds(incident.getFormIds());
        return inspect;
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // HELPERS
    // ─────────────────────────────────────────────────────────────────────────────

    private String generateInspectionId() {
        String lastId = inspectionRepository.findLastInspectionId();
        if (lastId == null || lastId.isEmpty()) return "INSP001";
        try {
            String numericPart = lastId.replaceAll("[^0-9]", "");
            int nextNumber = Integer.parseInt(numericPart) + 1;
            return String.format("INSP%03d", nextNumber);
        } catch (NumberFormatException e) {
            return String.format("INSP%03d", inspectionRepository.count() + 1);
        }
    }

    private String resolveAssetName(String assetId) {
        return assetRepository.findById(assetId)
                .map(Asset::getAssetName).orElse(null);
    }

    private String resolveUsername(String userId) {
        return userRepository.findById(userId)
                .map(u -> u.getFirstName() + " " + u.getLastName()).orElse(null);
    }

    private long hoursBetween(Date from, Date to) {
        long diffMillis = to.getTime() - from.getTime();
        return TimeUnit.HOURS.convert(diffMillis, TimeUnit.MILLISECONDS);
    }

    /** Returns today's start (00:00:00.000) and end (23:59:59.999) as Date objects. */
    private DateRange todayRange() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        Date start = cal.getTime();

        cal.set(Calendar.HOUR_OF_DAY, 23);
        cal.set(Calendar.MINUTE, 59);
        cal.set(Calendar.SECOND, 59);
        cal.set(Calendar.MILLISECOND, 999);
        Date end = cal.getTime();

        return new DateRange(start, end);
    }

    private static class DateRange {
        final Date start;
        final Date end;
        DateRange(Date start, Date end) { this.start = start; this.end = end; }
    }
    
    @Scheduled(cron = "0 */3 * * * ?")
    public void getSapDocument() {
    	sapB1Service.getGrnDocuments("RM");
    }

    @Scheduled(cron = "0 */3 * * * ?")
    public void getSapProductionDocument() {
    	sapB1Service.getProductionDocuments();
    }
}