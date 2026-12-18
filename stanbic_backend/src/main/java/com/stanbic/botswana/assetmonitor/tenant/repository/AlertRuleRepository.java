package com.stanbic.botswana.assetmonitor.tenant.repository;

import com.stanbic.botswana.assetmonitor.platform.config.MultiTenantDslContextFactory;
import com.stanbic.botswana.assetmonitor.tenant.model.AlertRule;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Repository
public class AlertRuleRepository {

    private static final org.jooq.Table<?> TBL = table("alert_rules");
    private final MultiTenantDslContextFactory dslFactory;

    public AlertRuleRepository(MultiTenantDslContextFactory dslFactory) {
        this.dslFactory = dslFactory;
    }

    private DSLContext dsl() {
        return dslFactory.getCurrentTenantContext();
    }

    public AlertRule save(AlertRule r) {
        if (r.getId() == null) {
            Record rec = dsl().insertInto(TBL)
                    .columns(field("org_id"), field("rule_type"), field("name"), field("description"),
                            field("severity"), field("enabled"), field("threshold_seconds"),
                            field("notify_security_desk"), field("notify_custodian"))
                    .values(r.getOrgId(), r.getRuleType(), r.getName(), r.getDescription(),
                            r.getSeverity(), r.isEnabled(), r.getThresholdSeconds(),
                            r.isNotifySecurityDesk(), r.isNotifyCustodian())
                    .returningResult(field("id", Long.class))
                    .fetchOne();
            if (rec != null) {
                r.setId(rec.get(0, Long.class));
            }
        } else {
            dsl().update(TBL)
                    .set(field("org_id"), r.getOrgId())
                    .set(field("rule_type"), r.getRuleType())
                    .set(field("name"), r.getName())
                    .set(field("description"), r.getDescription())
                    .set(field("severity"), r.getSeverity())
                    .set(field("enabled"), r.isEnabled())
                    .set(field("threshold_seconds"), r.getThresholdSeconds())
                    .set(field("notify_security_desk"), r.isNotifySecurityDesk())
                    .set(field("notify_custodian"), r.isNotifyCustodian())
                    .where(field("id").eq(r.getId()))
                    .execute();
        }
        return r;
    }

    public List<AlertRule> saveAll(Iterable<AlertRule> items) {
        List<AlertRule> res = new ArrayList<>();
        for (AlertRule r : items) {
            res.add(save(r));
        }
        return res;
    }

    public Optional<AlertRule> findById(Long id) {
        if (id == null) return Optional.empty();
        return dsl().selectFrom(TBL).where(field("id").eq(id)).fetchOptional(this::map);
    }

    public Optional<AlertRule> findFirstByRuleType(String ruleType) {
        return dsl().selectFrom(TBL).where(field("rule_type").eq(ruleType)).limit(1).fetchOptional(this::map);
    }

    public List<AlertRule> findAllForTenant(String orgId) {
        return dsl().selectFrom(TBL)
                .where(field("org_id").eq(orgId).or(field("org_id").isNull()))
                .orderBy(field("id").asc())
                .fetch(this::map);
    }

    public Optional<AlertRule> findByRuleTypeForTenant(String ruleType, String orgId) {
        return dsl().selectFrom(TBL)
                .where(field("rule_type").eq(ruleType)
                        .and(field("org_id").eq(orgId).or(field("org_id").isNull())))
                .fetchOptional(this::map);
    }

    private AlertRule map(Record r) {
        AlertRule rule = new AlertRule();
        rule.setId(JooqRecordHelper.toLong(r, "id"));
        rule.setOrgId(JooqRecordHelper.str(r, "org_id"));
        rule.setRuleType(JooqRecordHelper.str(r, "rule_type"));
        rule.setName(JooqRecordHelper.str(r, "name"));
        rule.setDescription(JooqRecordHelper.str(r, "description"));
        rule.setSeverity(JooqRecordHelper.str(r, "severity"));
        rule.setEnabled(JooqRecordHelper.toBool(r, "enabled"));
        rule.setThresholdSeconds(JooqRecordHelper.toInt(r, "threshold_seconds"));
        rule.setNotifySecurityDesk(JooqRecordHelper.toBool(r, "notify_security_desk"));
        rule.setNotifyCustodian(JooqRecordHelper.toBool(r, "notify_custodian"));
        return rule;
    }
}
