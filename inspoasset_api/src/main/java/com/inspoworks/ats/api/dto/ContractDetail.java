package com.inspoworks.ats.api.dto;

import java.util.List;

import com.inspoworks.ats.api.masters.dto.AssetDTO;
import com.inspoworks.ats.api.masters.model.Contract;
import com.inspoworks.ats.api.model.File;

public class ContractDetail {

	private Contract contract;
	private List<File> attachments;
	private List<AssetDTO> assets;

	public Contract getContract() {
		return contract;
	}

	public void setContract(Contract contract) {
		this.contract = contract;
	}

	public List<File> getAttachments() {
		return attachments;
	}

	public void setAttachments(List<File> attachments) {
		this.attachments = attachments;
	}

	public List<AssetDTO> getAssets() {
		return assets;
	}

	public void setAssets(List<AssetDTO> assets) {
		this.assets = assets;
	}

}
