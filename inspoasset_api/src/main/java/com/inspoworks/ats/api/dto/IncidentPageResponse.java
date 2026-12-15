package com.inspoworks.ats.api.dto;
import org.springframework.data.domain.Page;
import com.inspoworks.ats.api.model.Incident;
import java.util.List;
import java.util.Map;

public class IncidentPageResponse {

    private List<Incident> content;
    private long totalElements;
    private int totalPages;
    private int size;
    private int number;
    private int numberOfElements;
    private boolean first;
    private boolean last;
    private boolean empty;
    private Map<String, Long> statusSummary;

    public IncidentPageResponse(Page<Incident> page, Map<String, Long> statusSummary) {
        this.content          = page.getContent();
        this.totalElements    = page.getTotalElements();
        this.totalPages       = page.getTotalPages();
        this.size             = page.getSize();
        this.number           = page.getNumber();
        this.numberOfElements = page.getNumberOfElements();
        this.first             = page.isFirst();
        this.last              = page.isLast();
        this.empty             = page.isEmpty();
        this.statusSummary    = statusSummary;
    }

    public List<Incident> getContent() { return content; }
    public long getTotalElements() { return totalElements; }
    public int getTotalPages() { return totalPages; }
    public int getSize() { return size; }
    public int getNumber() { return number; }
    public int getNumberOfElements() { return numberOfElements; }
    public boolean isFirst() { return first; }
    public boolean isLast() { return last; }
    public boolean isEmpty() { return empty; }
    public Map<String, Long> getStatusSummary() { return statusSummary; }
    public void setStatusSummary(Map<String, Long> statusSummary) { this.statusSummary = statusSummary; }
}