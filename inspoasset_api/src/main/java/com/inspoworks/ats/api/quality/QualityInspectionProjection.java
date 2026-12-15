package com.inspoworks.ats.api.quality;


import java.util.Date;

public interface QualityInspectionProjection {
    Integer getId();
    String getDocumentNumber();
    String getDocumentType();
    String getQcCheckerId();
    Date getPostingDate();
    Date getDocumentDate();
    String getCreatedBy();
    Date getCreatedOn();
    String getModifiedBy();
    Date getModifiedOn();
    Integer getVersionNo();
}