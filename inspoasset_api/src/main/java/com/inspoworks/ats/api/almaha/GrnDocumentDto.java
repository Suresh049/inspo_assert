package com.inspoworks.ats.api.almaha;

import com.fasterxml.jackson.annotation.JsonProperty;

public class GrnDocumentDto {

    @JsonProperty("DocEntry")
    private Integer docEntry;

    @JsonProperty("DocNum")
    private Integer docNum;

    @JsonProperty("CardName")
    private String cardName;

    @JsonProperty("DocDate")
    private String docDate;

    public Integer getDocEntry() { return docEntry; }
    public Integer getDocNum() { return docNum; }
    public String getCardName() { return cardName; }
    public String getDocDate() { return docDate; }

    @Override
    public String toString() {
        return "GrnDocumentDto{docEntry=" + docEntry + ", docNum=" + docNum
                + ", cardName='" + cardName + "', docDate='" + docDate + "'}";
    }
}
