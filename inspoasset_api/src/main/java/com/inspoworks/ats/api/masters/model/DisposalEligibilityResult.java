package com.inspoworks.ats.api.masters.model;

import java.util.ArrayList;
import java.util.List;

public class DisposalEligibilityResult {
	private boolean isEligible;
	private String reason;
	private List<String> requiredActions;
	private String assetLegalStatus;
	private String assetLifecycleStatus;
	private String disposalMethodName;

	public DisposalEligibilityResult() {
		this.requiredActions = new ArrayList<>();
	}

	public DisposalEligibilityResult(boolean isEligible, String reason) {
		this();
		this.isEligible = isEligible;
		this.reason = reason;
	}

	public boolean isEligible() {
		return isEligible;
	}

	public void setEligible(boolean isEligible) {
		this.isEligible = isEligible;
	}

	public String getReason() {
		return reason;
	}

	public void setReason(String reason) {
		this.reason = reason;
	}

	public List<String> getRequiredActions() {
		return requiredActions;
	}

	public void setRequiredActions(List<String> requiredActions) {
		this.requiredActions = requiredActions;
	}

	public void addRequiredAction(String action) {
		if (this.requiredActions == null) {
			this.requiredActions = new ArrayList<>();
		}
		this.requiredActions.add(action);
	}

	public String getAssetLegalStatus() {
		return assetLegalStatus;
	}

	public void setAssetLegalStatus(String assetLegalStatus) {
		this.assetLegalStatus = assetLegalStatus;
	}

	public String getAssetLifecycleStatus() {
		return assetLifecycleStatus;
	}

	public void setAssetLifecycleStatus(String assetLifecycleStatus) {
		this.assetLifecycleStatus = assetLifecycleStatus;
	}

	public String getDisposalMethodName() {
		return disposalMethodName;
	}

	public void setDisposalMethodName(String disposalMethodName) {
		this.disposalMethodName = disposalMethodName;
	}

}
