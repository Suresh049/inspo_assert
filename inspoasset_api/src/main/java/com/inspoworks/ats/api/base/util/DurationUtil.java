package com.inspoworks.ats.api.base.util;

import java.time.LocalDateTime;
import java.time.Period;

public class DurationUtil {

    public static int calculateMonths(LocalDateTime from, LocalDateTime to) {
        if (from == null || to == null) return 0;
        Period period = Period.between(from.toLocalDate(), to.toLocalDate());
        int months = period.getYears() * 12 + period.getMonths();
        return Math.max(months, 0);
    }

    public static String formatDuration(int totalMonths) {
        if (totalMonths < 0) totalMonths = 0;
        int years = totalMonths / 12;
        int months = totalMonths % 12;

        StringBuilder sb = new StringBuilder();
        if (years > 0) sb.append(years).append(years == 1 ? " Year" : " Years");
        if (months > 0) {
            if (sb.length() > 0) sb.append(" ");
            sb.append(months).append(months == 1 ? " Month" : " Months");
        }
        return sb.length() == 0 ? "0 Months" : sb.toString();
    }
}