package com.inspoworks.ats.api.almaha;


import com.fasterxml.jackson.annotation.JsonProperty;

public class BusinessPartnerDto {

    @JsonProperty("CardCode")
    private String cardCode;

    @JsonProperty("CardName")
    private String cardName;

    public String getCardCode() { return cardCode; }
    public String getCardName() { return cardName; }

    @Override
    public String toString() {
        return "BusinessPartnerDto{cardCode='" + cardCode + "', cardName='" + cardName + "'}";
    }
}
