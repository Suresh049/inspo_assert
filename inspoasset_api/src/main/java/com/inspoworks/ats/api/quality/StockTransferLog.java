package com.inspoworks.ats.api.quality;

import com.inspoworks.ats.api.base.model.BaseModel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

@Entity
@Table(name = "tbl_stock_transfer_log")
public class StockTransferLog extends BaseModel {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** DocEntry / QC id this transfer relates to, for traceability */
    @Column(name = "doc_entry")
    private Integer docEntry;

    /** e.g. "BATCH/Accepted", "SERIAL/Rejected", "NON/Quarantine" — which leg of qcTransfer triggered this call */
    @Column(name = "transfer_context", length = 100)
    private String transferContext;

    @Column(name = "api_url", length = 500)
    private String apiUrl;

    @Lob
    @Column(name = "request_payload")
    private String requestPayload;

    @Lob
    @Column(name = "response_payload")
    private String responsePayload;

    /** Raw HTTP status code returned by SAP, e.g. 201, 400, 500 */
    @Column(name = "http_status_code")
    private Integer httpStatusCode;

    /** SUCCESS / FAILED — outcome as interpreted by our code, not just the HTTP code */
    @Column(name = "status", length = 20)
    private String status;

    @Lob
    @Column(name = "error_message")
    private String errorMessage;

    // ── Getters / setters ──────────────────────────────────────

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Integer getDocEntry() { return docEntry; }
    public void setDocEntry(Integer docEntry) { this.docEntry = docEntry; }

    public String getTransferContext() { return transferContext; }
    public void setTransferContext(String transferContext) { this.transferContext = transferContext; }

    public String getApiUrl() { return apiUrl; }
    public void setApiUrl(String apiUrl) { this.apiUrl = apiUrl; }

    public String getRequestPayload() { return requestPayload; }
    public void setRequestPayload(String requestPayload) { this.requestPayload = requestPayload; }

    public String getResponsePayload() { return responsePayload; }
    public void setResponsePayload(String responsePayload) { this.responsePayload = responsePayload; }

    public Integer getHttpStatusCode() { return httpStatusCode; }
    public void setHttpStatusCode(Integer httpStatusCode) { this.httpStatusCode = httpStatusCode; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
}
