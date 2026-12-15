package com.inspoworks.ats.api.masters.service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.masters.dto.AssetAttributeValueDTO;
import com.inspoworks.ats.api.masters.dto.AssetAttributeValueUpsertDTO;
import com.inspoworks.ats.api.masters.model.AssetAttributeDefinition;
import com.inspoworks.ats.api.masters.model.AssetAttributeValue;
import com.inspoworks.ats.api.masters.model.AuditLog;
import com.inspoworks.ats.api.masters.repository.AssetAttributeDefinitionRepository;
import com.inspoworks.ats.api.masters.repository.AssetAttributeValueRepository;
import com.inspoworks.ats.api.model.Asset;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;
import com.inspoworks.ats.api.service.AssetService;

@Service
public class AssetAttributeValueService {

    private static final Logger logger = LogManager.getLogger(AssetAttributeValueService.class);
    private static final String ENTITY_TYPE = "ATTRIBUTE_VALUE";

    @Autowired
    private AssetAttributeValueRepository valueRepository;

    @Autowired
    private AssetAttributeDefinitionRepository definitionRepository;

    @Autowired
    private AssetService assetService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AuditLogService auditLogService;

    /**
     * Get all attribute values for an asset with definition details. Enforces asset org access.
     */
    public List<AssetAttributeValueDTO> getByAssetId(String assetId) {
        List<AssetAttributeValueDTO> out = new ArrayList<>();
        try {
            Asset asset = assetService.findById(assetId);
            if (asset == null) {
                return out;
            }
            List<AssetAttributeValue> values = valueRepository.findByAssetId(assetId);
            for (AssetAttributeValue v : values) {
                AssetAttributeDefinition def = definitionRepository.findById(v.getAttributeDefinitionId()).orElse(null);
                AssetAttributeValueDTO dto = toDTO(v, def);
                if (dto != null) {
                    out.add(dto);
                }
            }
        } catch (Exception e) {
            logger.error("Error getting attributes for asset: " + assetId, e);
        }
        return out;
    }

    @Transactional
    public Result<List<AssetAttributeValueDTO>> upsert(String assetId, List<AssetAttributeValueUpsertDTO> items) {
        Result<List<AssetAttributeValueDTO>> result = new Result<>();
        try {
            User user = userRepository.findByEmail(SecurityUtil.getUserName());
            if (user == null) {
                result.setCode("1111");
                result.setMessage("User not found");
                return result;
            }
            Asset asset = assetService.findById(assetId);
            if (asset == null) {
                result.setCode("1111");
                result.setMessage("Asset not found or access denied");
                return result;
            }
            if (items == null || items.isEmpty()) {
                result.setCode("0000");
                result.setMessage("No attributes to save");
                result.setData(getByAssetId(assetId));
                return result;
            }
            Date now = new Date();
            String userName = user.getUserId();
            for (AssetAttributeValueUpsertDTO item : items) {
                if (item.getAttributeDefinitionId() == null || item.getAttributeDefinitionId().isBlank()) {
                    continue;
                }
                Optional<AssetAttributeDefinition> optDef = definitionRepository.findById(item.getAttributeDefinitionId());
                if (optDef.isEmpty()) {
                    continue;
                }
                AssetAttributeDefinition def = optDef.get();
                if (!AssetAttributeDefinition.STATUS_ACTIVE.equals(def.getStatus())) {
                    continue;
                }
                String validationError = validateValue(def, item.getValue());
                if (validationError != null) {
                    result.setCode("1111");
                    result.setMessage("Validation failed for " + def.getDisplayName() + ": " + validationError);
                    return result;
                }
                Optional<AssetAttributeValue> optVal = valueRepository.findByAssetIdAndAttributeDefinitionId(assetId, item.getAttributeDefinitionId());
                AssetAttributeValue val = optVal.orElse(new AssetAttributeValue());
                val.setAssetId(assetId);
                val.setAttributeDefinitionId(def.getAttributeDefinitionId());
                setValueByType(val, def.getDataType(), item.getValue());
                if (optVal.isEmpty()) {
                    val.setCreatedOn(now);
                    val.setCreatedBy(userName);
                }
                val.setModifiedOn(now);
                val.setModifiedBy(userName);
                valueRepository.save(val);
            }
            AuditLog log = new AuditLog();
            log.setAction("UPDATE");
            log.setEntityType(ENTITY_TYPE);
            log.setEntityId(assetId);
            log.setEntityName(asset.getAssetName());
            log.setTimestamp(now);
            log.setResult("SUCCESS");
            auditLogService.create(log);

            result.setCode("0000");
            result.setMessage("Attributes saved successfully");
            result.setData(getByAssetId(assetId));
        } catch (Exception e) {
            logger.error("Error upserting attributes for asset: " + assetId, e);
            result.setCode("1111");
            result.setMessage(e.getMessage());
        }
        return result;
    }

    /**
     * Validates value against definition type and allowedValues. Returns null if valid, error message otherwise.
     */
    private String validateValue(AssetAttributeDefinition def, Object value) {
        if (def.getIsRequired() != null && def.getIsRequired() && (value == null || (value instanceof String && ((String) value).isBlank()))) {
            return "Value is required";
        }
        if (value == null || (value instanceof String && ((String) value).isBlank())) {
            return null;
        }
        String dataType = def.getDataType();
        if (AssetAttributeDefinition.DATA_TYPE_NUMBER.equals(dataType)) {
            if (value instanceof Number) {
                return null;
            }
            try {
                Double.parseDouble(value.toString());
                return null;
            } catch (NumberFormatException e) {
                return "Must be a number";
            }
        }
        if (AssetAttributeDefinition.DATA_TYPE_DATE.equals(dataType)) {
            if (value instanceof Date || value instanceof Long) {
                return null;
            }
            try {
                java.sql.Timestamp.valueOf(value.toString());
                return null;
            } catch (Exception e) {
                return "Invalid date format";
            }
        }
        if (AssetAttributeDefinition.DATA_TYPE_BOOLEAN.equals(dataType)) {
            if (value instanceof Boolean) {
                return null;
            }
            String s = value.toString().trim().toLowerCase();
            if ("true".equals(s) || "false".equals(s) || "1".equals(s) || "0".equals(s)) {
                return null;
            }
            return "Must be true or false";
        }
        if (AssetAttributeDefinition.DATA_TYPE_LIST.equals(dataType)) {
            String allowed = def.getAllowedValues();
            if (allowed == null || allowed.isBlank()) {
                return null;
            }
            List<String> allowedList = Arrays.stream(allowed.split("[,;]"))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .collect(Collectors.toList());
            String v = value.toString().trim();
            if (allowedList.contains(v)) {
                return null;
            }
            return "Value must be one of: " + String.join(", ", allowedList);
        }
        return null;
    }

    private void setValueByType(AssetAttributeValue val, String dataType, Object value) {
        val.setValueText(null);
        val.setValueNumber(null);
        val.setValueDate(null);
        val.setValueBoolean(null);
        if (value == null) {
            return;
        }
        if (AssetAttributeDefinition.DATA_TYPE_TEXT.equals(dataType) || AssetAttributeDefinition.DATA_TYPE_LIST.equals(dataType)) {
            val.setValueText(value.toString());
        } else if (AssetAttributeDefinition.DATA_TYPE_NUMBER.equals(dataType)) {
            if (value instanceof Number) {
                val.setValueNumber(((Number) value).doubleValue());
            } else {
                try {
                    val.setValueNumber(Double.parseDouble(value.toString()));
                } catch (NumberFormatException e) {
                    val.setValueText(value.toString());
                }
            }
        } else if (AssetAttributeDefinition.DATA_TYPE_DATE.equals(dataType)) {
            if (value instanceof Date) {
                val.setValueDate((Date) value);
            } else if (value instanceof Long) {
                val.setValueDate(new Date((Long) value));
            } else {
                try {
                    val.setValueDate(java.sql.Timestamp.valueOf(value.toString()));
                } catch (Exception e) {
                    val.setValueText(value.toString());
                }
            }
        } else if (AssetAttributeDefinition.DATA_TYPE_BOOLEAN.equals(dataType)) {
            if (value instanceof Boolean) {
                val.setValueBoolean((Boolean) value);
            } else {
                val.setValueBoolean(Boolean.parseBoolean(value.toString()));
            }
        } else {
            val.setValueText(value.toString());
        }
    }

    private AssetAttributeValueDTO toDTO(AssetAttributeValue v, AssetAttributeDefinition def) {
        AssetAttributeValueDTO dto = new AssetAttributeValueDTO();
        dto.setId(v.getId());
        dto.setAttributeDefinitionId(v.getAttributeDefinitionId());
        if (def != null) {
            dto.setAttributeCode(def.getAttributeCode());
            dto.setDisplayName(def.getDisplayName());
            dto.setDataType(def.getDataType());
            dto.setUnit(def.getUnit());
        }
        Object value = getValueFromEntity(v, def != null ? def.getDataType() : null);
        dto.setValue(value);
        return dto;
    }

    private Object getValueFromEntity(AssetAttributeValue v, String dataType) {
        if (v.getValueText() != null) {
            return v.getValueText();
        }
        if (v.getValueNumber() != null) {
            return v.getValueNumber();
        }
        if (v.getValueDate() != null) {
            return v.getValueDate();
        }
        if (v.getValueBoolean() != null) {
            return v.getValueBoolean();
        }
        return null;
    }
}
