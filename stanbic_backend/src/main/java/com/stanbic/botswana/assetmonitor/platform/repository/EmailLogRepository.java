package com.stanbic.botswana.assetmonitor.platform.repository;

import com.stanbic.botswana.assetmonitor.platform.config.MultiTenantDslContextFactory;
import com.stanbic.botswana.assetmonitor.platform.model.EmailLog;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Repository;

import java.util.List;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.table;

@Repository
public class EmailLogRepository {

    private static final org.jooq.Table<?> TBL = table("public.email_logs");
    private final MultiTenantDslContextFactory dslFactory;

    public EmailLogRepository(MultiTenantDslContextFactory dslFactory) {
        this.dslFactory = dslFactory;
    }

    private DSLContext dsl() {
        return dslFactory.getPlatformContext();
    }

    public EmailLog save(EmailLog el) {
        if (el.getId() == null) {
            Record rec = dsl().insertInto(TBL)
                    .columns(field("recipient_email"), field("template_name"), field("subject"),
                            field("status"), field("error_message"), field("sent_at"))
                    .values(el.getRecipientEmail(), el.getTemplateName(), el.getSubject(),
                            el.getStatus(), el.getErrorMessage(), PlatformJooqHelper.toTimestamp(el.getSentAt()))
                    .returningResult(field("id", Long.class))
                    .fetchOne();
            if (rec != null) {
                el.setId(rec.get(0, Long.class));
            }
        }
        return el;
    }

    public List<EmailLog> findTop50ByOrderBySentAtDesc() {
        return dsl().selectFrom(TBL)
                .orderBy(field("sent_at").desc())
                .limit(50)
                .fetch(this::map);
    }

    private EmailLog map(Record r) {
        EmailLog el = new EmailLog();
        el.setId(PlatformJooqHelper.toLong(r, "id"));
        el.setRecipientEmail(PlatformJooqHelper.str(r, "recipient_email"));
        el.setTemplateName(PlatformJooqHelper.str(r, "template_name"));
        el.setSubject(PlatformJooqHelper.str(r, "subject"));
        el.setStatus(PlatformJooqHelper.str(r, "status"));
        el.setErrorMessage(PlatformJooqHelper.str(r, "error_message"));
        el.setSentAt(PlatformJooqHelper.toInstant(r, "sent_at"));
        return el;
    }
}
