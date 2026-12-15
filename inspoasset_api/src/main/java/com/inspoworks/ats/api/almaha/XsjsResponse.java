package com.inspoworks.ats.api.almaha;

import java.util.Map;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Wrapper for XSJS responses that use indexed-map format:
 * { "success": true, "data": { "0": {...}, "1": {...} } }
 *
 * Usage: XsjsResponse<SerialDto>
 */
public class XsjsResponse<T> {

    @JsonProperty("success")
    private boolean success;

    @JsonProperty("data")
    private Map<String, T> data;

    public boolean isSuccess() { return success; }
    public Map<String, T> getData() { return data; }

    /** Convenience: returns data values as ordered list */
    public java.util.List<T> getDataAsList() {
        if (data == null) return java.util.Collections.emptyList();
        return new java.util.ArrayList<>(data.values());
    }
}
