package com.inspoworks.ats.api.almaha;


import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

/**
 * Encapsulates all SAP XSJS REST API calls.
 *
 * XSJS endpoints use HTTP Basic Auth (stateless), so no session management is needed.
 * All requests include the Authorization header directly.
 */
@Service
public class SapXsjsService {

    private static final Logger log = LoggerFactory.getLogger(SapXsjsService.class);
    private static final String GRN_PATH = "/QCServices/grn.xsjs";

    private final SapApiMasterRepository apiMasterRepository;
    
    private final SapConfig config;
    private final String basicAuthHeader;
 
    public SapXsjsService(SapConfig config,SapApiMasterRepository apiMasterRepository) {
        this.config = config;
        this.apiMasterRepository=apiMasterRepository;
        this.basicAuthHeader = buildBasicAuth(config.getXsjsUsername(), config.getXsjsPassword());
    }

    // ─────────────────────────────────────────────────────────────
    // getSerial
    // ─────────────────────────────────────────────────────────────

    /**
     * GET /QCServices/grn.xsjs?action=getSerial&docEntry={docEntry}
     *
     * Returns serial numbers assigned to items of the given GRN document.
     *
     * @param docEntry the GRN DocEntry (e.g. 479)
     * @return list of SerialDto
     */
//    public List<SerialDto> getSerials(int docEntry) {
//    	
//    	 SapApiMaster cfg = apiMasterRepository.findByService("GET_SERIAL")
//                 .orElseThrow(() -> new RuntimeException("SAP GET_SERIAL config not found in sapt_api_master."));
//
////        String url = config.getXsjsBaseUrl()  + GRN_PATH
////                + "?action=getSerial&docEntry=" + docEntry;
//    	 String url = cfg.getApiUrl()
//              + "?action=getSerial&docEntry=" + docEntry;
//        log.debug("GET {}", url);
//        RestTemplate restTemplate=new RestTemplate();
//        ResponseEntity<XsjsResponse<SerialDto>> response = restTemplate.exchange(
//                url,
//                HttpMethod.GET,
//                new HttpEntity<>(basicAuthHeaders()),
//                new ParameterizedTypeReference<XsjsResponse<SerialDto>>() {}
//        );
//
//        XsjsResponse<SerialDto> body = requireSuccess(response);
//        return body.getDataAsList();
//    }
    public List<SerialDto> getSerials(int docEntry) {

        SapApiMaster cfg = apiMasterRepository.findByService("GET_SERIAL")
                .orElseThrow(() ->
                        new RuntimeException("SAP GET_SERIAL config not found"));

        String url = cfg.getApiUrl() + docEntry;

        RestTemplate restTemplate = new RestTemplate();

        ResponseEntity<XsjsResponse<SerialDto>> response =
                restTemplate.exchange(
                        url,
                        HttpMethod.GET,
                        new HttpEntity<>(basicAuthHeaders(cfg)),
                        new ParameterizedTypeReference<XsjsResponse<SerialDto>>() {
                        });

        XsjsResponse<SerialDto> body = requireSuccess(response);
        return body.getDataAsList();
    }
    // ─────────────────────────────────────────────────────────────
    // getBatch
    // ─────────────────────────────────────────────────────────────

    /**
     * GET /QCServices/grn.xsjs?action=getBatch&docEntry={docEntry}
     *
     * Returns batch numbers assigned to items of the given GRN document.
     *
     * @param docEntry the GRN DocEntry (e.g. 528)
     * @return list of BatchDto
     */
//    public List<BatchDto> getBatches(int docEntry) {
//        String url = config.getXsjsBaseUrl() + GRN_PATH
//                + "?action=getBatch&docEntry=" + docEntry;
//
//        log.debug("GET {}", url);
//        RestTemplate restTemplate=new RestTemplate();
//        ResponseEntity<XsjsResponse<BatchDto>> response = restTemplate.exchange(
//                url,
//                HttpMethod.GET,
//                new HttpEntity<>(basicAuthHeaders()),
//                new ParameterizedTypeReference<XsjsResponse<BatchDto>>() {}
//        );
//
//        XsjsResponse<BatchDto> body = requireSuccess(response);
//        return body.getDataAsList();
//    }
    public List<BatchDto> getBatches(int docEntry) {

        SapApiMaster cfg = apiMasterRepository.findByService("GET_BATCH")
                .orElseThrow(() ->
                        new RuntimeException("SAP GET_BATCH config not found"));

        String url = cfg.getApiUrl() + docEntry;

        RestTemplate restTemplate = new RestTemplate();

        ResponseEntity<XsjsResponse<BatchDto>> response =
                restTemplate.exchange(
                        url,
                        HttpMethod.GET,
                        new HttpEntity<>(basicAuthHeaders(cfg)),
                        new ParameterizedTypeReference<XsjsResponse<BatchDto>>() {
                        });

        XsjsResponse<BatchDto> body = requireSuccess(response);
        return body.getDataAsList();
    }
    // ─────────────────────────────────────────────────────────────
    // Helpers
    // ─────────────────────────────────────────────────────────────

 

	private HttpHeaders basicAuthHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.AUTHORIZATION, basicAuthHeader);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    private static String buildBasicAuth(String username, String password) {
        String credentials = username + ":" + password;
        return "Basic " + Base64.getEncoder()
                .encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
    }

    private <T> XsjsResponse<T> requireSuccess(ResponseEntity<XsjsResponse<T>> response) {
        if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
            throw new RuntimeException("XSJS API error: " + response.getStatusCode());
        }
        XsjsResponse<T> body = response.getBody();
        if (!body.isSuccess()) {
            throw new RuntimeException("XSJS API returned success=false");
        }
        return body;
    }
    
    private HttpHeaders buildHeadersFromMaster(String service) {

        SapApiMaster cfg = apiMasterRepository.findByService(service)
                .orElseThrow(() ->
                        new RuntimeException("SAP Config not found : " + service));

        HttpHeaders headers = new HttpHeaders();
        headers.setBasicAuth(cfg.getUsername(), cfg.getPassword());
        headers.setContentType(MediaType.APPLICATION_JSON);

        return headers;
    }
    private HttpHeaders basicAuthHeaders(SapApiMaster cfg) {

        HttpHeaders headers = new HttpHeaders();

        String auth = buildBasicAuth(
                cfg.getUsername(),
                cfg.getPassword());

        headers.set(HttpHeaders.AUTHORIZATION, auth);
        headers.setContentType(MediaType.APPLICATION_JSON);

        return headers;
    }
}
