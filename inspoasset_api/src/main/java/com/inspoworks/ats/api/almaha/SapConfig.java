package com.inspoworks.ats.api.almaha;


import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SapConfig {

    @Value("${sap.b1.base-url}")
    private String b1BaseUrl;

    @Value("${sap.xsjs.base-url}")
    private String xsjsBaseUrl;

    @Value("${sap.b1.company-db}")
    private String companyDb;

    @Value("${sap.b1.username}")
    private String b1Username;

    @Value("${sap.b1.password}")
    private String b1Password;

    @Value("${sap.xsjs.username}")
    private String xsjsUsername;

    @Value("${sap.xsjs.password}")
    private String xsjsPassword;

    public String getB1BaseUrl() { return b1BaseUrl; }
    public String getXsjsBaseUrl() { return xsjsBaseUrl; }
    public String getCompanyDb() { return companyDb; }
    public String getB1Username() { return b1Username; }
    public String getB1Password() { return b1Password; }
    public String getXsjsUsername() { return xsjsUsername; }
    public String getXsjsPassword() { return xsjsPassword; }

   
}
