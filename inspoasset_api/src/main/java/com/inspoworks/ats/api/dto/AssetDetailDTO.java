package com.inspoworks.ats.api.dto;

import java.util.ArrayList;
import java.util.List;

import com.inspoworks.ats.api.masters.model.Contract;
import com.inspoworks.ats.api.masters.model.Insurance;
import com.inspoworks.ats.api.masters.model.Spare;
import com.inspoworks.ats.api.masters.model.VendorServiceType;
import com.inspoworks.ats.api.masters.model.Warranty;
import com.inspoworks.ats.api.model.Asset;

public class AssetDetailDTO {

	private List<Asset> assets;
	private List<Insurance> insurance;
	private List<Contract> contract;
	private List<Spare> spare;
	private List<Warranty> warranty;
	private List<Insurance> availableInsurance;
	private List<Contract> availableContract;
	private List<Spare> availableSpare;
	private List<Warranty> availableWarranty;
	private List<VendorServiceType> service;
	private List<VendorServiceType> availableService;
	public AssetDetailDTO() {
		assets = new ArrayList<Asset>();
		insurance = new ArrayList<Insurance>();
		contract = new ArrayList<Contract>();
		spare = new ArrayList<Spare>();
		warranty = new ArrayList<Warranty>();
		availableInsurance = new ArrayList<Insurance>();
		availableContract = new ArrayList<Contract>();
		availableSpare = new ArrayList<Spare>();
		availableWarranty = new ArrayList<Warranty>();
		service = new ArrayList<>();
		availableService = new ArrayList<>();
	}
public List<VendorServiceType> getService() { return service; }
public void setService(List<VendorServiceType> service) { this.service = service; }
public List<VendorServiceType> getAvailableService() { return availableService; }
public void setAvailableService(List<VendorServiceType> availableService) { this.availableService = availableService; }
	public List<Asset> getAssets() {
		return assets;
	}

	public void setAssets(List<Asset> assets) {
		this.assets = assets;
	}

	public List<Insurance> getInsurance() {
		return insurance;
	}

	public void setInsurance(List<Insurance> insurance) {
		this.insurance = insurance;
	}

	public List<Contract> getContract() {
		return contract;
	}

	public void setContract(List<Contract> contract) {
		this.contract = contract;
	}

	public List<Spare> getSpare() {
		return spare;
	}

	public void setSpare(List<Spare> spare) {
		this.spare = spare;
	}

	public List<Warranty> getWarranty() {
		return warranty;
	}

	public void setWarranty(List<Warranty> warranty) {
		this.warranty = warranty;
	}

	public List<Insurance> getAvailableInsurance() {
		return availableInsurance;
	}

	public void setAvailableInsurance(List<Insurance> availableInsurance) {
		this.availableInsurance = availableInsurance;
	}

	public List<Contract> getAvailableContract() {
		return availableContract;
	}

	public void setAvailableContract(List<Contract> availableContract) {
		this.availableContract = availableContract;
	}

	public List<Spare> getAvailableSpare() {
		return availableSpare;
	}

	public void setAvailableSpare(List<Spare> availableSpare) {
		this.availableSpare = availableSpare;
	}

	public List<Warranty> getAvailableWarranty() {
		return availableWarranty;
	}

	public void setAvailableWarranty(List<Warranty> availableWarranty) {
		this.availableWarranty = availableWarranty;
	}

}
