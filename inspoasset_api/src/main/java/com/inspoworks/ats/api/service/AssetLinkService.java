package com.inspoworks.ats.api.service;


import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;
import com.inspoworks.ats.api.model.AssetLink;
import com.inspoworks.ats.api.base.model.Result;

import com.inspoworks.ats.api.repository.AssetLinkRepository;
import com.inspoworks.ats.api.repository.AssetRepository;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import com.inspoworks.ats.api.model.Asset;


@Service
public class AssetLinkService {

    @Autowired
    private AssetLinkRepository assetLinkRepository;

    @Autowired
    private AssetRepository assetRepository;

    @Transactional
    public Result<AssetLink> linkAssets(String assetId, String linkedAssetId) {
        Result<AssetLink> result = new Result<>();
        try {
            if (assetId.equals(linkedAssetId)) {
                result.setCode("1111");
                result.setMessage("An asset cannot be linked to itself");
                return result;
            }

            if (!assetRepository.existsById(assetId) || !assetRepository.existsById(linkedAssetId)) {
                result.setCode("1111");
                result.setMessage("One or both assets not found");
                return result;
            }

            // check either direction to avoid duplicate/reverse-duplicate links
            AssetLink existing = assetLinkRepository.findByAssetIdAndLinkedAssetId(assetId, linkedAssetId);
            if (existing == null) {
                existing = assetLinkRepository.findByAssetIdAndLinkedAssetId(linkedAssetId, assetId);
            }
            if (existing != null) {
                result.setCode("1111");
                result.setMessage("These assets are already linked");
                return result;
            }

            AssetLink link = new AssetLink();
            link.setLinkId(UUID.randomUUID().toString());
            link.setAssetId(assetId);
            link.setLinkedAssetId(linkedAssetId);

            assetLinkRepository.save(link);

            result.setCode("0000");
            result.setMessage("Assets linked successfully");
            result.setData(link);

        } catch (Exception e) {
            result.setCode("1111");
            result.setMessage("Error while linking assets: " + e.getMessage());
        }
        return result;
    }

    public Result<List<Asset>> getLinkedAssets(String assetId) {
        Result<List<Asset>> result = new Result<>();
        try {
            List<AssetLink> links = assetLinkRepository.findAllLinksForAsset(assetId);

            List<String> linkedIds = links.stream()
                    .map(l -> l.getAssetId().equals(assetId) ? l.getLinkedAssetId() : l.getAssetId())
                    .distinct()
                    .collect(Collectors.toList());

            List<Asset> linkedAssets = assetRepository.findAllById(linkedIds);

            result.setCode("0000");
            result.setMessage("Success");
            result.setData(linkedAssets);

        } catch (Exception e) {
            result.setCode("1111");
            result.setMessage("Error while fetching linked assets: " + e.getMessage());
        }
        return result;
    }

    @Transactional
    public Result<String> unlinkAssets(String assetId, String linkedAssetId) {
        Result<String> result = new Result<>();
        try {
            AssetLink link = assetLinkRepository.findByAssetIdAndLinkedAssetId(assetId, linkedAssetId);
            if (link == null) {
                link = assetLinkRepository.findByAssetIdAndLinkedAssetId(linkedAssetId, assetId);
            }
            if (link == null) {
                result.setCode("1111");
                result.setMessage("Link not found between these assets");
                return result;
            }

            assetLinkRepository.delete(link);

            result.setCode("0000");
            result.setMessage("Assets unlinked successfully");
            result.setData(link.getLinkId());

        } catch (Exception e) {
            result.setCode("1111");
            result.setMessage("Error while unlinking assets: " + e.getMessage());
        }
        return result;
    }
}
