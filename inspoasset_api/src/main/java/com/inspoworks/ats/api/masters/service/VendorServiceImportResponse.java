package com.inspoworks.ats.api.masters.service;

import com.inspoworks.ats.api.masters.model.VendorService;
import java.util.List;

public class VendorServiceImportResponse {
    private String status;
    private String message;
    private int savedCount;
    private int skippedCount;
    private List<String> duplicateRecords;
    private List<VendorService> savedServices;

    public VendorServiceImportResponse(String status, String message, int savedCount,
                                        int skippedCount, List<String> duplicateRecords,
                                        List<VendorService> savedServices) {
        this.status = status;
        this.message = message;
        this.savedCount = savedCount;
        this.skippedCount = skippedCount;
        this.duplicateRecords = duplicateRecords;
        this.savedServices = savedServices;
    }
    

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public int getSavedCount() {
        return savedCount;
    }

    public void setSavedCount(int savedCount) {
        this.savedCount = savedCount;
    }

    public int getSkippedCount() {
        return skippedCount;
    }

    public void setSkippedCount(int skippedCount) {
        this.skippedCount = skippedCount;
    }

    public List<String> getDuplicateRecords() {
        return duplicateRecords;
    }

    public void setDuplicateRecords(List<String> duplicateRecords) {
        this.duplicateRecords = duplicateRecords;
    }

    public List<VendorService> getSavedServices() {
        return savedServices;
    }

    public void setSavedServices(List<VendorService> savedServices) {
        this.savedServices = savedServices;
    }

    }
