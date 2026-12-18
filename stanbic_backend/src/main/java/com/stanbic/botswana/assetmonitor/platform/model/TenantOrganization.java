package com.stanbic.botswana.assetmonitor.platform.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "tenant_organizations")
public class TenantOrganization {

    @Id
    @Column(length = 64)
    private String orgId;

    @Column(nullable = false)
    private String orgName;

    @Column(length = 1000)
    private String description;

    private String email;
    private String phoneNo;
    private String website;
    private String industry;
    private String employeeRange;

    @Column(nullable = false)
    private String plan = "ENTERPRISE"; // TRIAL, STANDARD, ENTERPRISE

    @Column(nullable = false, length = 50)
    private String status = "ACTIVE"; // PENDING_ACTIVATION, ACTIVE, SUSPENDED

    private String currency = "BWP";
    private String dateFormat = "YYYY-MM-DD";
    private String timezone = "Africa/Gaborone";

    private String addressLine;
    private String city;
    private String country = "Botswana";

    @Column(name = "agree_to_terms", nullable = false)
    private boolean agreeToTerms = true;

    private boolean active = true;
    private Instant trialEndsAt;
    private Instant createdAt;

    @PrePersist
    public void prePersist() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public String getOrgId() { return orgId; }
    public void setOrgId(String orgId) { this.orgId = orgId; }

    public String getOrgName() { return orgName; }
    public void setOrgName(String orgName) { this.orgName = orgName; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhoneNo() { return phoneNo; }
    public void setPhoneNo(String phoneNo) { this.phoneNo = phoneNo; }

    public String getWebsite() { return website; }
    public void setWebsite(String website) { this.website = website; }

    public String getIndustry() { return industry; }
    public void setIndustry(String industry) { this.industry = industry; }

    public String getEmployeeRange() { return employeeRange; }
    public void setEmployeeRange(String employeeRange) { this.employeeRange = employeeRange; }

    public String getPlan() { return plan; }
    public void setPlan(String plan) { this.plan = plan; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public boolean isAgreeToTerms() { return agreeToTerms; }
    public void setAgreeToTerms(boolean agreeToTerms) { this.agreeToTerms = agreeToTerms; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public String getDateFormat() { return dateFormat; }
    public void setDateFormat(String dateFormat) { this.dateFormat = dateFormat; }

    public String getTimezone() { return timezone; }
    public void setTimezone(String timezone) { this.timezone = timezone; }

    public String getAddressLine() { return addressLine; }
    public void setAddressLine(String addressLine) { this.addressLine = addressLine; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public Instant getTrialEndsAt() { return trialEndsAt; }
    public void setTrialEndsAt(Instant trialEndsAt) { this.trialEndsAt = trialEndsAt; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
