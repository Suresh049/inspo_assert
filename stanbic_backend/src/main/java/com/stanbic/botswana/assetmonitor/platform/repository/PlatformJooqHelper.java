package com.stanbic.botswana.assetmonitor.platform.repository;

import org.jooq.Field;
import org.jooq.Record;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

final class PlatformJooqHelper {

    private PlatformJooqHelper() {
    }

    private static Field<?> resolveField(Record r, String col) {
        Field<?> f = r.field(col);
        if (f != null) return f;
        f = r.field(col.toUpperCase());
        if (f != null) return f;
        for (Field<?> candidate : r.fields()) {
            if (candidate.getName().equalsIgnoreCase(col)) {
                return candidate;
            }
        }
        return null;
    }

    static String str(Record r, String col) {
        Field<?> f = resolveField(r, col);
        return f != null ? r.get(f, String.class) : null;
    }

    static Timestamp toTimestamp(Instant instant) {
        return instant != null ? Timestamp.from(instant) : null;
    }

    static Instant toInstant(Record r, String col) {
        Field<?> f = resolveField(r, col);
        if (f == null) return null;
        Object val = r.get(f);
        if (val == null) return null;
        if (val instanceof Timestamp ts) return ts.toInstant();
        if (val instanceof LocalDateTime ldt) return ldt.toInstant(ZoneOffset.UTC);
        if (val instanceof Instant inst) return inst;
        return null;
    }

    static Long toLong(Record r, String col) {
        Field<?> f = resolveField(r, col);
        if (f == null) return null;
        Object val = r.get(f);
        if (val == null) return null;
        return val instanceof Number n ? n.longValue() : Long.valueOf(val.toString());
    }

    static int toInt(Record r, String col) {
        Field<?> f = resolveField(r, col);
        if (f == null) return 0;
        Object val = r.get(f);
        if (val == null) return 0;
        return val instanceof Number n ? n.intValue() : Integer.parseInt(val.toString());
    }

    static boolean toBool(Record r, String col) {
        Field<?> f = resolveField(r, col);
        if (f == null) return false;
        Boolean b = r.get(f, Boolean.class);
        return Boolean.TRUE.equals(b);
    }
}
