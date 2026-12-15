package com.inspoworks.ats.api.quantity.model;

import java.math.BigDecimal;

public interface ProductRuleReportProjection {

	 String     getProductCode();
	    String     getProductName();
	    Integer    getRuleId();
	    String     getCheckPoint();
	    String     getInspectionType();
	    BigDecimal getFloorValue();
	    BigDecimal getStandardValue();
	    BigDecimal getCeilingValue();
	    String     getUnit();
	    String     getRemark();
	    String     getStatus();
}
