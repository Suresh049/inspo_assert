package com.stanbic.botswana.assetmonitor.platform.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "email_templates", indexes = {
        @Index(name = "idx_email_templates_name", columnList = "templateName", unique = true)
})
public class EmailTemplate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 128)
    private String templateName;

    @Column(nullable = false, length = 256)
    private String templateSubject;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String templateBody;

    @Column(length = 64)
    private String category;

    @Column(columnDefinition = "TEXT")
    private String variables;

    private boolean active = true;

    private Instant createdAt;
    private Instant updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTemplateName() { return templateName; }
    public void setTemplateName(String templateName) { this.templateName = templateName; }

    public String getTemplateSubject() { return templateSubject; }
    public void setTemplateSubject(String templateSubject) { this.templateSubject = templateSubject; }

    public String getTemplateBody() { return templateBody; }
    public void setTemplateBody(String templateBody) { this.templateBody = templateBody; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getVariables() { return variables; }
    public void setVariables(String variables) { this.variables = variables; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
