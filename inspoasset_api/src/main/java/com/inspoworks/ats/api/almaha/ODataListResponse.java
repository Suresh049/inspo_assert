package com.inspoworks.ats.api.almaha;


import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Generic wrapper for SAP B1 OData collection responses.
 * Usage: ODataListResponse<ItemDto>
 */
public class ODataListResponse<T> {

    @JsonProperty("odata.metadata")
    private String metadata;

    @JsonProperty("value")
    private List<T> value;

    @JsonProperty("odata.nextLink")
    private String nextLink;

    public String getMetadata() { return metadata; }
    public List<T> getValue() { return value; }
    public String getNextLink() { return nextLink; }
}
