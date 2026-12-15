package com.inspoworks.ats.api.reports.handlers;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.inspoworks.ats.api.masters.model.AssetCustodyTransfer;
import com.inspoworks.ats.api.masters.service.AssetCustodyTransferService;
import com.inspoworks.ats.api.model.Asset;
import com.inspoworks.ats.api.service.AssetService;
import com.inspoworks.ats.api.reports.ReportHandler;
import com.inspoworks.ats.api.reports.dto.ReportFilterDto;
import com.inspoworks.ats.api.reports.dto.ReportResult;

@Component
public class ChainOfCustodyReportHandler implements ReportHandler {

    private final AssetCustodyTransferService custodyTransferService;
    private final AssetService assetService;

    public ChainOfCustodyReportHandler(AssetCustodyTransferService custodyTransferService, AssetService assetService) {
        this.custodyTransferService = custodyTransferService;
        this.assetService = assetService;
    }

    @Override
    public String getReportType() {
        return "CHAIN_OF_CUSTODY";
    }

    @Override
    public ReportResult generate(ReportFilterDto filter) {
        List<AssetCustodyTransfer> list = custodyTransferService.findAll();
        if (list == null) list = new ArrayList<>();

        List<Map<String, Object>> data = new ArrayList<>();
        for (AssetCustodyTransfer t : list) {
            String assetName = t.getAssetId();
            Asset asset = assetService.findById(t.getAssetId());
            if (asset != null && asset.getAssetName() != null) assetName = asset.getAssetName();
            Map<String, Object> row = new HashMap<>();
            row.put("transferId", t.getTransferId());
            row.put("assetId", t.getAssetId());
            row.put("assetName", assetName);
            row.put("transferDate", t.getTransferDate());
            row.put("fromCustodian", t.getFromCustodianName() != null ? t.getFromCustodianName() : t.getFromCustodian());
            row.put("toCustodian", t.getToCustodianName() != null ? t.getToCustodianName() : t.getToCustodian());
            row.put("locationFrom", t.getLocationFrom());
            row.put("locationTo", t.getLocationTo());
            row.put("transferReason", t.getTransferReason());
            row.put("transferType", "CUSTODY");
            data.add(row);
        }

        Map<String, Object> summary = new HashMap<>();
        summary.put("totalRecords", Integer.valueOf(data.size()));

        ReportResult result = new ReportResult();
        result.setReportType(getReportType());
        result.setTitle("Chain of Custody");
        result.setGeneratedDate(Instant.now());
        result.setFilter(filter);
        result.setData(data);
        result.setSummary(summary);
        return result;
    }
}
