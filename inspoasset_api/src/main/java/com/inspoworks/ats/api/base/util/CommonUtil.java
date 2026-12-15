 
package com.inspoworks.ats.api.base.util;

import java.sql.Timestamp;
import java.text.DateFormat;
import java.text.DecimalFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.TimeUnit;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.BaseModel;
import com.inspoworks.ats.api.masters.model.Spare;
import com.inspoworks.ats.api.masters.repository.SpareRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;
import java.util.List;

public class CommonUtil {
	@Autowired
	private SpareRepository spareRepo;

	private static final String PATTERN = "yyyy-MM-dd HH:mm:ss";
	private static SimpleDateFormat format = new SimpleDateFormat(PATTERN);
	
 
	public static final String DATEPATTERN = "yyyy-MM-dd";

	public static String formateToString(Date date) {
		return formateToString(date);
	}

	static Logger logger = LogManager.getLogger(CommonUtil.class);

	public static String formateToString(Date date, String pattern) {
		SimpleDateFormat simpleDateFormat = new SimpleDateFormat(pattern);
		return simpleDateFormat.format(date);
	}

	public static Date addHoursToJavaUtilDate() {
		Date date = new Date();
		Calendar calendar = Calendar.getInstance();
		calendar.setTime(date);
		calendar.add(Calendar.HOUR_OF_DAY, 5);
		calendar.add(Calendar.MINUTE, 30);
		return calendar.getTime();
	}

	public static Date parse(String date) {
		return parse(date, PATTERN);
	}

	public static Date parse(String date, String pattern) {
		try {
			SimpleDateFormat simpleDateFormat = new SimpleDateFormat(pattern);
			return simpleDateFormat.parse(date);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return null;
	}

	public static String datePlus(String date, int days) {
		return datePlus(parse(date), days);
	}

	public static String datePlus(Date date, int days) {
		Calendar c = Calendar.getInstance();
		c.setTime(date);
		c.add(Calendar.DATE, days);
		Date currentDatePlusOne = c.getTime();
		return format.format(currentDatePlusOne);
	}

	public static void setCreatedOn(BaseModel baseModel) {
		baseModel.setCreatedBy(SecurityUtil.getUserName());
		baseModel.setCreatedOn(new Date());
		baseModel.setVersionNo(0);
	}
	public static String getNextSpareId(SpareRepository spareRepo) {
		String lastId = spareRepo.findTopByOrderBySpareIdDesc()
								.map(Spare::getSpareId)
								.orElse("SPR000");
		
		int lastNumber = Integer.parseInt(lastId.replace("SPR", ""));
		int nextNumber = lastNumber + 1;
		
		return String.format("SPR%03d", nextNumber); 
	}
	public static void setModifiedOn(BaseModel baseModel) {
		baseModel.setModifiedBy(SecurityUtil.getUserName());
		baseModel.setModifiedOn(new Date());
	}

	public static Date getPasswordExpiryDate() {

		Date date = new Date();
		Calendar calendar = Calendar.getInstance();
		calendar.setTime(date);
		calendar.add(Calendar.DAY_OF_MONTH, 90);
		return calendar.getTime();

	}

	public static int dateDifferance(Date passwordExpiryDate) {

		Date currentDate = new Date();
		logger.info(currentDate);
		long date1 = currentDate.getTime();
		long date2 = passwordExpiryDate.getTime();

		long difference = date2 - date1;
		int daysBetween = (int) (difference / (1000 * 60 * 60 * 24));
		logger.info(StringIteration.DATEDIFFERANCE, daysBetween);
		return daysBetween;

	}

	public static long getDateDiff(final LocalDateTime date1, final LocalDateTime date2, final TimeUnit timeUnit) {
		long date1MilliSeconds = Timestamp.valueOf(date1).getTime();
		long date2MilliSeconds = Timestamp.valueOf(date2).getTime();
		long diffInMillies = date2MilliSeconds - date1MilliSeconds;
		return timeUnit.convert(diffInMillies, TimeUnit.MILLISECONDS);
	}

	public static String getTodayDateAsString() {
		LocalDate date = LocalDate.now();
		logger.info(date);
		logger.info(date.getYear());
		return date.getYear() + "" + date.getMonthValue() + "" + date.getDayOfMonth();
	}

	public static void main(String[] args) throws ParseException {
		logger.info(getPasswordExpiryDate());
		logger.info(getTodayDateAsString());
		logger.info(getMonth(new Date()));
		logger.info(lastdate());
		logger.info("localdate---->"+(getLocalDateTime()));
	}

	public static String getMonth(Date date) {
		SimpleDateFormat simpleformat = new SimpleDateFormat("MMM");
		return simpleformat.format(date);

	}

	public static String getStandardDate(Date date) {
		SimpleDateFormat simpleformat = new SimpleDateFormat("MMM dd, yyyy");
		return simpleformat.format(date);

	}

	public static String gethours() {
		LocalDateTime date1 = LocalDateTime.now();

		return date1.getDayOfWeek() + " " + date1.getHour();

	}

	public static String firstLetterCapital(String text) {
		if (text != null && !text.isEmpty() && !text.trim().isEmpty()) {
			text = text.toLowerCase();
			return text.substring(0, 1).toUpperCase() + text.substring(1);
		}
		return text;
	}

	public static String getDateTime(String time) {
		try {

			DateFormat inputFormat = new SimpleDateFormat("E MMM dd yyyy HH:mm:ss 'GMT'z", Locale.ENGLISH);
			Date date = inputFormat.parse(time);
			SimpleDateFormat formatter = new SimpleDateFormat("dd-MM-yyyy");

			return formatter.format(date);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return null;

	}

	public static String timeFormate(Date time) {
		SimpleDateFormat formatTime = new SimpleDateFormat("hh:mm aa");
		return formatTime.format(time);
	}

	public static String getID() {
		return System.currentTimeMillis() + StringIteration.SPACE.trim();
	}
	
	
	
	public static String getID(String prefix, Long number) {
		String sequence = String.format("%03d", number); 
		return prefix  + sequence;
	}
	
	public static String getLongID(String prefix, Long number) {
		String sequence = String.format("%06d", number); 
		return prefix  + sequence;
	}
	
	
	public static String getShortID(String prefix, Long number) {
		String sequence = String.format("%03d", number); 
		return prefix + sequence;
	}
	

	public static Long getID1() throws ParseException {
		String time1 = "16:00:00";
		String time2 = "19:00:00";

		SimpleDateFormat format = new SimpleDateFormat("HH:mm:ss");
		Date date1 = format.parse(time1);
		Date date2 = format.parse(time2);
		return date2.getTime() - date1.getTime();
	}

	public static int lastdate() {
		Calendar cal = Calendar.getInstance();
		return cal.getActualMaximum(Calendar.DATE) - 1;
	}

	public static String getDay(int day) {

		if (day == 0) {
			return "Sunday";
		}
		if (day == 1) {
			return "Monday";
		}
		if (day == 2) {
			return "Tuesday";
		}
		if (day == 3) {
			return "Wednesday";
		}
		if (day == 4) {
			return "Thursday";
		}
		if (day == 5) {
			return "Friday";
		}
		if (day == 6) {
			return "Saturday";
		}

		return null;

	}

	public static int getDate(String day) {

		if (day.equals("sun")) {
			return 0;
		}
		if (day.equals("mon")) {
			return 1;
		}
		if (day.equals("tue")) {
			return 2;
		}
		if (day.equals("wed")) {
			return 3;
		}
		if (day.equals("thu")) {
			return 4;
		}
		if (day.equals("fri")) {
			return 5;
		}
		if (day.equals("sat")) {
			return 6;
		}
	
		return 0;

	}
	
	
	
	public static Date getCurrentUtcTime() throws ParseException, java.text.ParseException {  // handling ParseException  
        // create an instance of the SimpleDateFormat class  
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MMM-dd HH:mm:ss");  
        // set UTC time zone by using SimpleDateFormat class  
        sdf.setTimeZone(TimeZone.getTimeZone("UTC"));  
        //create another instance of the SimpleDateFormat class for local date format  
        SimpleDateFormat ldf = new SimpleDateFormat("yyyy-MMM-dd HH:mm:ss");  
        // declare and initialize a date variable which we return to the main method  
        Date d1 = null;
        d1 = ldf.parse( sdf.format(new Date()));  

        // Use Calendar instead of deprecated Date methods
        Calendar cal = Calendar.getInstance();
        cal.setTime(d1);
        int hr = cal.get(Calendar.HOUR_OF_DAY) + 5;
        int min = cal.get(Calendar.MINUTE) + 30;
        cal.set(Calendar.HOUR_OF_DAY, hr);
        cal.set(Calendar.MINUTE, min);
        d1 = cal.getTime();

		return d1;  

 }
	
	public static LocalDateTime getLocalDateTime() {
		return LocalDateTime.now();
	}

	
	public static LocalDateTime getLocalDateTime(String email) {

//		User user = mongoTemplate().findOne(new Query(Criteria.where(Constants.EMAIL).is(email)), User.class);
//		if (user != null) {
//			UserPreference preference = mongoTemplate.findOne(
//					new Query(Criteria.where(Constants.USERID).is(user.getUserId())), UserPreference.class);
//			if (preference != null) {
//				LocalDateTime ldt = LocalDateTime.now();
//				ZonedDateTime ldtZoned = ldt.atZone(ZoneId.systemDefault());
//				ZonedDateTime utcZoned = ldtZoned.withZoneSameInstant(ZoneId.of(preference.getTimeZone()));
//				return utcZoned.toLocalDateTime();
//			}
//		}
		return LocalDateTime.now(); 
	}
	


	
	public static Double demicalFormate(Double value) {
		DecimalFormat numberFormat = new DecimalFormat("#.00");
		return Double.valueOf(numberFormat.format(value));
		
	}

		public static String generateSafeID(String prefix, List<String> existingIds) {
    int maxSeq = 0;
    for (String id : existingIds) {
        try {
            int seq = Integer.parseInt(id.replace(prefix, "").trim());
            if (seq > maxSeq) maxSeq = seq;
        } catch (NumberFormatException ignored) {}
    }
    return String.format("%s%03d", prefix, maxSeq + 1);
}

public static String getNextID(String prefix, String maxId) {
    if (maxId == null || maxId.isEmpty()) {
        return prefix + "001";
    }
    int lastNum = Integer.parseInt(maxId.replace(prefix, "").trim());
    return String.format("%s%03d", prefix, lastNum + 1);
}
}
