package com.inspoworks.ats.api.base.exception;


import java.util.List;


public class DuplicateAssetException extends RuntimeException {

    private final List<String> duplicateSerials;
    private final List<String> duplicateNames;

    public DuplicateAssetException(List<String> duplicateSerials, List<String> duplicateNames) {
        super("Duplicate assets found");
        this.duplicateSerials = duplicateSerials;
        this.duplicateNames = duplicateNames;
    }

    public List<String> getDuplicateSerials() { return duplicateSerials; }
    public List<String> getDuplicateNames()   { return duplicateNames; }
}