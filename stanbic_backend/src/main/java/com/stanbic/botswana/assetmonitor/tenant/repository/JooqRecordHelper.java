package com.stanbic.botswana.assetmonitor.tenant.repository;

import org.jooq.Field;
import org.jooq.Record;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

final class JooqRecordHelper {

    private JooqRecordHelper() {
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

    static Integer toInt(Record r, String col) {
        Field<?> f = resolveField(r, col);
        if (f == null) return null;
        Object val = r.get(f);
        if (val == null) return null;
        return val instanceof Number n ? n.intValue() : Integer.valueOf(val.toString());
    }

    static boolean toBool(Record r, String col) {
        Field<?> f = resolveField(r, col);
        if (f == null) return false;
        Boolean b = r.get(f, Boolean.class);
        return Boolean.TRUE.equals(b);
    }

    static BigDecimal toBigDecimal(Record r, String col) {
        Field<?> f = resolveField(r, col);
        return f != null ? r.get(f, BigDecimal.class) : null;
    }
}
