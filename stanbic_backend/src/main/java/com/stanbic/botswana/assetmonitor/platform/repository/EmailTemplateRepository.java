package com.stanbic.botswana.assetmonitor.platform.repository;

import com.stanbic.botswana.assetmonitor.platform.config.MultiTenantDslContextFactory;
import com.stanbic.botswana.assetmonitor.platform.model.EmailTemplate;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Repository
public class EmailTemplateRepository {

    private static final org.jooq.Table<?> TBL = table("public.email_templates");
    private final MultiTenantDslContextFactory dslFactory;

    public EmailTemplateRepository(MultiTenantDslContextFactory dslFactory) {
        this.dslFactory = dslFactory;
    }

    private DSLContext dsl() {
        return dslFactory.getPlatformContext();
    }

    public EmailTemplate save(EmailTemplate et) {
        Instant now = Instant.now();
        if (et.getCreatedAt() == null) et.setCreatedAt(now);
        et.setUpdatedAt(now);
        if (et.getId() == null) {
            Record rec = dsl().insertInto(TBL)
                    .columns(field("template_name"), field("template_subject"), field("template_body"),
                            field("category"), field("variables"), field("active"),
                            field("created_at"), field("updated_at"))
                    .values(et.getTemplateName(), et.getTemplateSubject(), et.getTemplateBody(),
                            et.getCategory(), et.getVariables(), et.isActive(),
                            PlatformJooqHelper.toTimestamp(et.getCreatedAt()),
                            PlatformJooqHelper.toTimestamp(et.getUpdatedAt()))
                    .returningResult(field("id", Long.class))
                    .fetchOne();
            if (rec != null) {
                et.setId(rec.get(0, Long.class));
            }
        } else {
            dsl().update(TBL)
                    .set(field("template_name"), et.getTemplateName())
                    .set(field("template_subject"), et.getTemplateSubject())
                    .set(field("template_body"), et.getTemplateBody())
                    .set(field("category"), et.getCategory())
                    .set(field("variables"), et.getVariables())
                    .set(field("active"), et.isActive())
                    .set(field("updated_at"), PlatformJooqHelper.toTimestamp(et.getUpdatedAt()))
                    .where(field("id").eq(et.getId()))
                    .execute();
        }
        return et;
    }

    public Optional<EmailTemplate> findByTemplateNameAndActiveTrue(String templateName) {
        return dsl().selectFrom(TBL)
                .where(field("template_name").eq(templateName).and(field("active").isTrue()))
                .fetchOptional(this::map);
    }

    public Optional<EmailTemplate> findByTemplateName(String templateName) {
        return dsl().selectFrom(TBL).where(field("template_name").eq(templateName)).fetchOptional(this::map);
    }

    public List<EmailTemplate> findAllByOrderByTemplateNameAsc() {
        return dsl().selectFrom(TBL).orderBy(field("template_name").asc()).fetch(this::map);
    }

    private EmailTemplate map(Record r) {
        EmailTemplate et = new EmailTemplate();
        et.setId(PlatformJooqHelper.toLong(r, "id"));
        et.setTemplateName(PlatformJooqHelper.str(r, "template_name"));
        et.setTemplateSubject(PlatformJooqHelper.str(r, "template_subject"));
        et.setTemplateBody(PlatformJooqHelper.str(r, "template_body"));
        et.setCategory(PlatformJooqHelper.str(r, "category"));
        et.setVariables(PlatformJooqHelper.str(r, "variables"));
        et.setActive(PlatformJooqHelper.toBool(r, "active"));
        et.setCreatedAt(PlatformJooqHelper.toInstant(r, "created_at"));
        et.setUpdatedAt(PlatformJooqHelper.toInstant(r, "updated_at"));
        return et;
    }
}
