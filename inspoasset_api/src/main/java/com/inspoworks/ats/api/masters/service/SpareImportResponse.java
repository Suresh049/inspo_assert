package com.inspoworks.ats.api.masters.service;

import com.inspoworks.ats.api.masters.model.Spare;
import java.util.List;
public class SpareImportResponse {
    private String status;
    private String message;
    private int savedCount;
    private int skippedCount;
    private List<String> duplicateRecords;
    private List<Spare> savedSpares;

    public SpareImportResponse(String status, String message, int savedCount,
                                int skippedCount, List<String> duplicateRecords,
                                List<Spare> savedSpares) {
        this.status = status;
        this.message = message;
        this.savedCount = savedCount;
        this.skippedCount = skippedCount;
        this.duplicateRecords = duplicateRecords;
        this.savedSpares = savedSpares;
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

    public List<Spare> getSavedSpares() {
        return savedSpares;
    }

    public void setSavedSpares(List<Spare> savedSpares) {
        this.savedSpares = savedSpares;
    }
   
}