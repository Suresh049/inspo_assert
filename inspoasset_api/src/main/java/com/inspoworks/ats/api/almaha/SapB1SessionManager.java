package com.inspoworks.ats.api.almaha;


import java.time.Instant;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

/**
 * Manages SAP Business One session lifecycle.
 *
 * SAP B1 Service Layer uses cookie-based sessions (B1SESSION cookie).
 * Sessions expire after SessionTimeout minutes of inactivity (default 30 min).
 * This manager caches the session cookie and re-authenticates transparently.
 */
@Component
public class SapB1SessionManager {

    private static final Logger log = LoggerFactory.getLogger(SapB1SessionManager.class);
    private static final String LOGIN_PATH = "/b1s/v1/Login";
    // Refresh 2 minutes before actual expiry to avoid race conditions
    private static final long EXPIRY_BUFFER_SECONDS = 120;

    private final SapConfig config;
    private final ReentrantLock lock = new ReentrantLock();

    private String sessionCookie;
    private Instant sessionExpiry = Instant.EPOCH;

    public SapB1SessionManager(SapConfig config) {
        this.config = config;
    }

    /**
     * Returns a valid B1SESSION cookie string, logging in if necessary.
     */
    public String getSessionCookie() {
        if (isSessionValid()) {
            return sessionCookie;
        }
        lock.lock();
        try {
            if (!isSessionValid()) {
                login();
            }
            return sessionCookie;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Build HttpHeaders pre-populated with the session cookie and JSON content type.
     */
    public HttpHeaders authenticatedHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set(HttpHeaders.COOKIE, getSessionCookie());
        return headers;
    }

    private boolean isSessionValid() {
        return sessionCookie != null && Instant.now().isBefore(sessionExpiry);
    }

    private void login() {
        log.info("Authenticating with SAP B1 Service Layer...");
        String url = config.getB1BaseUrl() + LOGIN_PATH;

        LoginRequest body = new LoginRequest(
                config.getCompanyDb(),
                config.getB1Username(),
                config.getB1Password()
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        RestTemplate restTemplate=new RestTemplate();
        ResponseEntity<LoginResponse> response = restTemplate.exchange(
                url, HttpMethod.POST, new HttpEntity<>(body, headers), LoginResponse.class
        );

        if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
            throw new SapAuthException("SAP B1 login failed: " + response.getStatusCode());
        }

        // Extract Set-Cookie header
        List<String> cookies = response.getHeaders().get(HttpHeaders.SET_COOKIE);
        if (cookies == null || cookies.isEmpty()) {
            throw new SapAuthException("SAP B1 login succeeded but no Set-Cookie header returned");
        }

        // The B1SESSION cookie looks like: B1SESSION=<value>; path=/; HttpOnly
        String b1Cookie = cookies.stream()
                .filter(c -> c.startsWith("B1SESSION"))
                .findFirst()
                .orElseThrow(() -> new SapAuthException("B1SESSION cookie not found in response"));

        sessionCookie = b1Cookie.split(";")[0]; // e.g. "B1SESSION=PTRzIjYK-..."

        int timeoutMinutes = response.getBody().getSessionTimeout();
        sessionExpiry = Instant.now().plusSeconds((long) timeoutMinutes * 60 - EXPIRY_BUFFER_SECONDS);

        log.info("SAP B1 session established. SessionId={}, expires in ~{} min",
                response.getBody().getSessionId(), timeoutMinutes - 2);
    }

    public static class SapAuthException extends RuntimeException {
        public SapAuthException(String message) { super(message); }
    }
}
