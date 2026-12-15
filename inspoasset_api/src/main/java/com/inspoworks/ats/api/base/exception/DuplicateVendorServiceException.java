package com.inspoworks.ats.api.base.exception;

import java.util.List;

public class DuplicateVendorServiceException extends RuntimeException {

    private final List<String> duplicates;

    public DuplicateVendorServiceException(List<String> duplicates) {
        super("Duplicate vendor services found");
        this.duplicates = duplicates;
    }

    public List<String> getDuplicates() { return duplicates; }
}