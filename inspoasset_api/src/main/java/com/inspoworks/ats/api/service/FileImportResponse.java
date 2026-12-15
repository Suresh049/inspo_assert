package com.inspoworks.ats.api.service;

import com.inspoworks.ats.api.model.Asset;
import java.util.List;

public class FileImportResponse {
    private String status;        // "SUCCESS", "PARTIAL", "FAILED"
    private String message;
    private int savedCount;
    private int skippedCount;
    private List<String> duplicateSerialNumbers;
    private List<String> duplicateAssetNames;
    private List<Asset> savedAssets;

    
    public FileImportResponse(String status, String message, int savedCount, int skippedCount,
                               List<String> duplicateSerialNumbers, List<String> duplicateAssetNames,
                               List<Asset> savedAssets) {
        this.status = status;
        this.message = message;
        this.savedCount = savedCount;
        this.skippedCount = skippedCount;
        this.duplicateSerialNumbers = duplicateSerialNumbers;
        this.duplicateAssetNames = duplicateAssetNames;
        this.savedAssets = savedAssets;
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

    public List<String> getDuplicateSerialNumbers() {
        return duplicateSerialNumbers;
    }

    public void setDuplicateSerialNumbers(List<String> duplicateSerialNumbers) {
        this.duplicateSerialNumbers = duplicateSerialNumbers;
    }

    public List<String> getDuplicateAssetNames() {
        return duplicateAssetNames;
    }

    public void setDuplicateAssetNames(List<String> duplicateAssetNames) {
        this.duplicateAssetNames = duplicateAssetNames;
    }

    public List<Asset> getSavedAssets() {
        return savedAssets;
    }

    public void setSavedAssets(List<Asset> savedAssets) {
        this.savedAssets = savedAssets;
    }
   
}
