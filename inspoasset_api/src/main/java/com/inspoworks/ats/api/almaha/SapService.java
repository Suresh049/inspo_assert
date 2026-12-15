package com.inspoworks.ats.api.almaha;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class SapService {

  

    public String getItems() {

        String loginUrl = "https://192.168.1.116:50000/b1s/v1/Login";

        Map<String, String> loginReq = new HashMap<>();
        loginReq.put("CompanyDB", "COMPANY_DB");
        loginReq.put("UserName", "manager");
        loginReq.put("Password", "password");

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<Map<String, String>> loginEntity =
                new HttpEntity<>(loginReq, headers);
        RestTemplate restTemplate=new RestTemplate();
        ResponseEntity<String> loginResponse =
                restTemplate.exchange(
                        loginUrl,
                        HttpMethod.POST,
                        loginEntity,
                        String.class);

        String sessionCookie = loginResponse.getHeaders()
                .get("Set-Cookie")
                .stream()
                .filter(cookie -> cookie.startsWith("B1SESSION"))
                .findFirst()
                .orElseThrow();

        HttpHeaders itemHeaders = new HttpHeaders();
        itemHeaders.add("Cookie", sessionCookie);

        HttpEntity<String> itemEntity =
                new HttpEntity<>(itemHeaders);

        ResponseEntity<String> itemResponse =
                restTemplate.exchange(
                        "https://192.168.1.116:50000/b1s/v1/Items?$select=ItemCode,ItemName",
                        HttpMethod.GET,
                        itemEntity,
                        String.class);

        return itemResponse.getBody();
    }
}
