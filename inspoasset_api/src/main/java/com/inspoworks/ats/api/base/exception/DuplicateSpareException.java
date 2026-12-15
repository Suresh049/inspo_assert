package com.inspoworks.ats.api.base.exception;

import java.util.List;

public class DuplicateSpareException extends RuntimeException {

    private final List<String> duplicates;

    public DuplicateSpareException(List<String> duplicates) {
        super("Duplicate spare parts found");
        this.duplicates = duplicates;
    }

    public List<String> getDuplicates() { return duplicates; }
}