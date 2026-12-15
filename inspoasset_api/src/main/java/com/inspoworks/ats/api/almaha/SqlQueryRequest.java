package com.inspoworks.ats.api.almaha;

import com.fasterxml.jackson.annotation.JsonProperty;

public class SqlQueryRequest {

    @JsonProperty("ParamList")
    private String paramList;

    public SqlQueryRequest() {}

    public SqlQueryRequest(String paramList) {
        this.paramList = paramList;
    }

    public String getParamList() { return paramList; }
    public void setParamList(String paramList) { this.paramList = paramList; }
}
