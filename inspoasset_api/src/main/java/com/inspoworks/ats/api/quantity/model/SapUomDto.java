package com.inspoworks.ats.api.quantity.model;


import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
 
public class SapUomDto {
 
    @JsonProperty("value")
    private List<UomEntry> value;
 
    public List<UomEntry> getValue() { return value; }
    public void setValue(List<UomEntry> value) { this.value = value; }
 
    public static class UomEntry {
        @JsonProperty("AbsEntry")
        private Integer absEntry;
 
        @JsonProperty("Code")
        private String code;
 
        public Integer getAbsEntry() { return absEntry; }
        public void    setAbsEntry(Integer absEntry) { this.absEntry = absEntry; }
        public String  getCode()     { return code; }
        public void    setCode(String code) { this.code = code; }
    }
}
