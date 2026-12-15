package com.inspoworks.ats.api.quality;

import java.util.List;
import org.springframework.data.domain.Page;

import com.inspoworks.ats.api.quantity.model.ProductRuleList;
import com.inspoworks.ats.api.quantity.model.ProductRuleProjection;

public class ProductRulesPageResponse {

    private long totalElements;
    private int totalPages;
    private int size;
    private int number;
    private boolean first;
    private boolean last;
    private int numberOfElements;
    private List<ProductRuleProjection> content;
    private long totalNumeric;  
    private long totalVisual;   

    public ProductRulesPageResponse(Page<ProductRuleProjection> page,
                                    long totalNumeric,
                                    long totalVisual) {
        this.totalElements    = page.getTotalElements();
        this.totalPages       = page.getTotalPages();
        this.size             = page.getSize();
        this.number           = page.getNumber();
        this.first            = page.isFirst();
        this.last             = page.isLast();
        this.numberOfElements = page.getNumberOfElements();
        this.content          = page.getContent();
        this.totalNumeric     = totalNumeric;
        this.totalVisual      = totalVisual;
    }

    public long getTotalElements()        { return totalElements; }
    public int  getTotalPages()           { return totalPages; }
    public int  getSize()                 { return size; }
    public int  getNumber()               { return number; }
    public boolean isFirst()              { return first; }
    public boolean isLast()               { return last; }
    public int  getNumberOfElements()     { return numberOfElements; }
    public List<ProductRuleProjection> getContent(){ return content; }
    public long getTotalNumeric()         { return totalNumeric; }
    public long getTotalVisual()          { return totalVisual; }
}