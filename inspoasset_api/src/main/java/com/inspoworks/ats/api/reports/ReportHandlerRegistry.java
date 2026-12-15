package com.inspoworks.ats.api.reports;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;

@Component
public class ReportHandlerRegistry {
    private final List<ReportHandler> handlers;
    private Map<String, ReportHandler> mapByType;

    public ReportHandlerRegistry(List<ReportHandler> handlers) {
        this.handlers = handlers;
    }

    @PostConstruct
    public void init() {
        this.mapByType = handlers == null ? Map.of() : handlers.stream()
            .collect(Collectors.toMap(ReportHandler::getReportType, h -> h, (a, b) -> a));
    }

    public ReportHandler getHandler(String reportType) {
        return mapByType == null ? null : mapByType.get(reportType);
    }
}
