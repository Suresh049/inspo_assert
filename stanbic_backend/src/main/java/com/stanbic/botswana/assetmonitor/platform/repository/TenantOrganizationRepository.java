package com.stanbic.botswana.assetmonitor.platform.repository;

import com.stanbic.botswana.assetmonitor.platform.config.MultiTenantDslContextFactory;
import com.stanbic.botswana.assetmonitor.platform.model.TenantOrganization;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.lower;
import static org.jooq.impl.DSL.table;

@Repository
public class TenantOrganizationRepository {

    private static final org.jooq.Table<?> TBL = table("public.tenant_organizations");
    private final MultiTenantDslContextFactory dslFactory;

    public TenantOrganizationRepository(MultiTenantDslContextFactory dslFactory) {
        this.dslFactory = dslFactory;
    }

    private DSLContext dsl() {
        return dslFactory.getPlatformContext();
    }

    public TenantOrganization save(TenantOrganization o) {
        if (o.getCreatedAt() == null) o.setCreatedAt(Instant.now());
        int updated = dsl().update(TBL)
                .set(field("org_name"), o.getOrgName())
                .set(field("description"), o.getDescription())
                .set(field("email"), o.getEmail())
                .set(field("phone_no"), o.getPhoneNo())
                .set(field("website"), o.getWebsite())
                .set(field("industry"), o.getIndustry())
                .set(field("employee_range"), o.getEmployeeRange())
                .set(field("plan"), o.getPlan())
                .set(field("status"), o.getStatus())
                .set(field("currency"), o.getCurrency())
                .set(field("date_format"), o.getDateFormat())
                .set(field("timezone"), o.getTimezone())
                .set(field("address_line"), o.getAddressLine())
                .set(field("city"), o.getCity())
                .set(field("country"), o.getCountry())
                .set(field("agree_to_terms"), o.isAgreeToTerms())
                .set(field("active"), o.isActive())
                .set(field("trial_ends_at"), PlatformJooqHelper.toTimestamp(o.getTrialEndsAt()))
                .where(field("org_id").eq(o.getOrgId()))
                .execute();
        if (updated == 0) {
            dsl().insertInto(TBL)
                    .columns(field("org_id"), field("org_name"), field("description"), field("email"),
                            field("phone_no"), field("website"), field("industry"), field("employee_range"),
                            field("plan"), field("status"), field("currency"), field("date_format"),
                            field("timezone"), field("address_line"), field("city"), field("country"),
                            field("agree_to_terms"), field("active"), field("trial_ends_at"), field("created_at"))
                    .values(o.getOrgId(), o.getOrgName(), o.getDescription(), o.getEmail(),
                            o.getPhoneNo(), o.getWebsite(), o.getIndustry(), o.getEmployeeRange(),
                            o.getPlan(), o.getStatus(), o.getCurrency(), o.getDateFormat(),
                            o.getTimezone(), o.getAddressLine(), o.getCity(), o.getCountry(),
                            o.isAgreeToTerms(), o.isActive(), PlatformJooqHelper.toTimestamp(o.getTrialEndsAt()),
                            PlatformJooqHelper.toTimestamp(o.getCreatedAt()))
                    .execute();
        }
        return o;
    }

    public boolean existsById(String orgId) {
        if (orgId == null) return false;
        Integer cnt = dsl().selectCount().from(TBL)
                .where(field("org_id").eq(orgId))
                .fetchOne(0, Integer.class);
        return cnt != null && cnt > 0;
    }

    public Optional<TenantOrganization> findById(String orgId) {
        return findByOrgId(orgId);
    }

    public Optional<TenantOrganization> findByOrgId(String orgId) {
        if (orgId == null) return Optional.empty();
        return dsl().selectFrom(TBL).where(field("org_id").eq(orgId)).fetchOptional(this::map);
    }

    public boolean existsByOrgNameIgnoreCase(String orgName) {
        if (orgName == null) return false;
        Integer cnt = dsl().selectCount().from(TBL)
                .where(lower(field("org_name", String.class)).eq(orgName.trim().toLowerCase()))
                .fetchOne(0, Integer.class);
        return cnt != null && cnt > 0;
    }

    public List<TenantOrganization> findAllByOrderByOrgNameAsc() {
        return dsl().selectFrom(TBL).orderBy(field("org_name").asc()).fetch(this::map);
    }

    public List<TenantOrganization> findByActiveTrueOrderByOrgNameAsc() {
        return dsl().selectFrom(TBL)
                .where(field("active").isTrue())
                .orderBy(field("org_name").asc())
                .fetch(this::map);
    }

    private TenantOrganization map(Record r) {
        TenantOrganization o = new TenantOrganization();
        o.setOrgId(PlatformJooqHelper.str(r, "org_id"));
        o.setOrgName(PlatformJooqHelper.str(r, "org_name"));
        o.setDescription(PlatformJooqHelper.str(r, "description"));
        o.setEmail(PlatformJooqHelper.str(r, "email"));
        o.setPhoneNo(PlatformJooqHelper.str(r, "phone_no"));
        o.setWebsite(PlatformJooqHelper.str(r, "website"));
        o.setIndustry(PlatformJooqHelper.str(r, "industry"));
        o.setEmployeeRange(PlatformJooqHelper.str(r, "employee_range"));
        o.setPlan(PlatformJooqHelper.str(r, "plan"));
        o.setStatus(PlatformJooqHelper.str(r, "status"));
        o.setCurrency(PlatformJooqHelper.str(r, "currency"));
        o.setDateFormat(PlatformJooqHelper.str(r, "date_format"));
        o.setTimezone(PlatformJooqHelper.str(r, "timezone"));
        o.setAddressLine(PlatformJooqHelper.str(r, "address_line"));
        o.setCity(PlatformJooqHelper.str(r, "city"));
        o.setCountry(PlatformJooqHelper.str(r, "country"));
        o.setAgreeToTerms(PlatformJooqHelper.toBool(r, "agree_to_terms"));
        o.setActive(PlatformJooqHelper.toBool(r, "active"));
        o.setTrialEndsAt(PlatformJooqHelper.toInstant(r, "trial_ends_at"));
        o.setCreatedAt(PlatformJooqHelper.toInstant(r, "created_at"));
        return o;
    }
}
