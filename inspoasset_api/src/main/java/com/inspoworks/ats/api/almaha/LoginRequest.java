package com.inspoworks.ats.api.almaha;


import com.fasterxml.jackson.annotation.JsonProperty;

public class LoginRequest {

    @JsonProperty("CompanyDB")
    private String companyDB;

    @JsonProperty("UserName")
    private String userName;

    @JsonProperty("Password")
    private String password;

    public LoginRequest() {}

    public LoginRequest(String companyDB, String userName, String password) {
        this.companyDB = companyDB;
        this.userName = userName;
        this.password = password;
    }

    public String getCompanyDB() { return companyDB; }
    public String getUserName() { return userName; }
    public String getPassword() { return password; }
}
