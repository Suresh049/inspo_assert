package com.inspoworks.ats.api.masters.service;

import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.masters.model.AssetAttributeDefinition;
import com.inspoworks.ats.api.masters.model.AuditLog;
import com.inspoworks.ats.api.masters.repository.AssetAttributeDefinitionRepository;
import com.inspoworks.ats.api.masters.repository.AssetClassificationRepository;
import com.inspoworks.ats.api.masters.repository.AssetTypeRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;

@Service
public class AssetAttributeDefinitionService {

    private static final Logger logger = LogManager.getLogger(AssetAttributeDefinitionService.class);
    private static final String ENTITY_TYPE = "ATTRIBUTE_DEFINITION";

    @Autowired
    private AssetAttributeDefinitionRepository repository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AuditLogService auditLogService;
    @Autowired
private AssetClassificationRepository classificationRepository;
@Autowired
private AssetTypeRepository assetTypeRepository; 
    public List<AssetAttributeDefinition> findAll(String categoryId, String status) {
        try {
            User user = userRepository.findByEmail(SecurityUtil.getUserName());
            if (user != null) {
                if (categoryId != null && !categoryId.isBlank()) {
                    return repository.findByApplicableToCategory(categoryId);
                }
                if (status != null && !status.isBlank()) {
                    return repository.findByStatus(status);
                }
                return repository.findAll();
            }
        } catch (Exception e) {
            logger.error("Error finding attribute definitions", e);
        }
        return List.of();
    }

    public AssetAttributeDefinition findById(String id) {
        try {
            User user = userRepository.findByEmail(SecurityUtil.getUserName());
            if (user != null) {
                Optional<AssetAttributeDefinition> opt = repository.findById(id);
                if (opt.isPresent()) {
                    return opt.get();
                }
            }
        } catch (Exception e) {
            logger.error("Error finding attribute definition by id: " + id, e);
        }
        return null;
    }

    @Transactional
    public Result<AssetAttributeDefinition> create(AssetAttributeDefinition t) {
        Result<AssetAttributeDefinition> result = new Result<>();
        try {
            User user = userRepository.findByEmail(SecurityUtil.getUserName());
            if (user == null) {
                result.setCode(StringIteration.ERROR_CODE1);
                result.setMessage("User not found");
                return result;
            }
            // if (repository.existsByAttributeCodeAndAssetTypeIdAndCategoryId(
        // t.getAttributeCode(), t.getAssetTypeId(), t.getCategoryId()))  {
        //         result.setCode(StringIteration.ERROR_CODE1);
        //         result.setMessage("Attribute code already exists for this organization");
        //         return result;
        //     }
            boolean exists = repository.existsByAttributeCodeAndAssetTypeIdAndCategoryIdAndStatusIgnoreCase(
                t.getAttributeCode(), t.getAssetTypeId(), t.getCategoryId(), "Active"
            );

            if (exists) {
                result.setCode("1111");
                result.setMessage("Already Exist");
                return result;
            }
            
            t.setAttributeDefinitionId(CommonUtil.getLongID("ATD", repository.count() + 1));
            if (t.getStatus() == null || t.getStatus().isBlank()) {
                t.setStatus(AssetAttributeDefinition.STATUS_ACTIVE);
            }
            CommonUtil.setCreatedOn(t);
            repository.save(t);
if (t.getCategoryId() != null) {
    classificationRepository.findById(t.getCategoryId())
        .ifPresent(cat -> t.setCategoryName(cat.getDescription()));
}
if (t.getAssetTypeId() != null) {
    assetTypeRepository.findById(t.getAssetTypeId())
        .ifPresent(at -> t.setAssetType(at));
}
if (t.getAssetTypeId() != null) {
            assetTypeRepository.findByIdAndStatus(t.getAssetTypeId(), "Active") 
                .ifPresent(at -> t.setAssetType(at));
        }
            AuditLog log = new AuditLog();
            log.setAction("CREATE");
            log.setEntityType(ENTITY_TYPE);
            log.setEntityId(t.getAttributeDefinitionId());
            log.setEntityName(t.getDisplayName());
            log.setTimestamp(new Date());
            log.setResult("SUCCESS");
            auditLogService.create(log);

            result.setCode(StringIteration.SUCCESS_CODE);
            result.setMessage("Created successfully");
            result.setData(t);
        } catch (Exception e) {
            logger.error("Error creating attribute definition", e);
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage(e.getMessage());
        }
        return result;
    }

    @Transactional
    public Result<AssetAttributeDefinition> update(AssetAttributeDefinition t) {
        Result<AssetAttributeDefinition> result = new Result<>();
        try {
            User user = userRepository.findByEmail(SecurityUtil.getUserName());
            if (user == null) {
                result.setCode(StringIteration.ERROR_CODE1);
                result.setMessage("User not found");
                return result;
            }
            Optional<AssetAttributeDefinition> opt = repository.findById(t.getAttributeDefinitionId());
            if (opt.isEmpty()) {
                result.setCode(StringIteration.ERROR_CODE1);
                result.setMessage("Definition not found or access denied");
                return result;
            }
            AssetAttributeDefinition existing = opt.get();
            if (repository.existsByAttributeCodeAndAttributeDefinitionIdNot(t.getAttributeCode(), t.getAttributeDefinitionId())) {
                result.setCode(StringIteration.ERROR_CODE1);
                result.setMessage("Attribute code already exists for this organization");
                return result;
            }
            existing.setDisplayName(t.getDisplayName());
            existing.setDescription(t.getDescription());
            existing.setUnit(t.getUnit());
            existing.setAllowedValues(t.getAllowedValues());
            existing.setCategoryId(t.getCategoryId());
            existing.setIsRequired(t.getIsRequired() != null ? t.getIsRequired() : false);
            existing.setSortOrder(t.getSortOrder() != null ? t.getSortOrder() : 0);
            existing.setStatus(t.getStatus() != null ? t.getStatus() : AssetAttributeDefinition.STATUS_ACTIVE);
            CommonUtil.setModifiedOn(existing);
            repository.save(existing);
if (existing.getCategoryId() != null) {
    classificationRepository.findById(existing.getCategoryId())
        .ifPresent(cat -> existing.setCategoryName(cat.getDescription()));
}
if (t.getAssetTypeId() != null) {
    assetTypeRepository.findById(t.getAssetTypeId())
        .ifPresent(at -> t.setAssetType(at));
}
            AuditLog log = new AuditLog();
            log.setAction("UPDATE");
            log.setEntityType(ENTITY_TYPE);
            log.setEntityId(existing.getAttributeDefinitionId());
            log.setEntityName(existing.getDisplayName());
            log.setTimestamp(new Date());
            log.setResult("SUCCESS");
            auditLogService.create(log);

            result.setCode(StringIteration.SUCCESS_CODE);
            result.setMessage("Updated successfully");
            result.setData(existing);
        } catch (Exception e) {
            logger.error("Error updating attribute definition", e);
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage(e.getMessage());
        }
        return result;
    }

    @Transactional
    public Result<AssetAttributeDefinition> delete(String id) {
        Result<AssetAttributeDefinition> result = new Result<>();
        try {
            User user = userRepository.findByEmail(SecurityUtil.getUserName());
            if (user == null) {
                result.setCode(StringIteration.ERROR_CODE1);
                result.setMessage("User not found");
                return result;
            }
            Optional<AssetAttributeDefinition> opt = repository.findById(id);
            if (opt.isEmpty()) {
                result.setCode(StringIteration.ERROR_CODE1);
                result.setMessage("Definition not found or access denied");
                return result;
            }
            AssetAttributeDefinition def = opt.get();
            def.setStatus(AssetAttributeDefinition.STATUS_DEPRECATED);
            CommonUtil.setModifiedOn(def);
            repository.save(def);

            AuditLog log = new AuditLog();
            log.setAction("DELETE");
            log.setEntityType(ENTITY_TYPE);
            log.setEntityId(id);
            log.setEntityName(def.getDisplayName());
            log.setTimestamp(new Date());
            log.setResult("SUCCESS");
            auditLogService.create(log);

            result.setCode(StringIteration.SUCCESS_CODE);
            result.setMessage("Deprecated successfully");
            result.setData(def);
        } catch (Exception e) {
            logger.error("Error deleting attribute definition", e);
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage(e.getMessage());
        }
        return result;
    }


//    public Page<AssetAttributeDefinition> attributeDefinitionsPagination(PageRequestData t) {
//        Pageable pageable = PageRequest.of(t.getPage(), t.getSize());
//
//        String search = (t.getSearch() != null && !t.getSearch().trim().isEmpty()) ? t.getSearch() : null;
//        String assetTypeId = (t.getAssetTypeId() != null && !t.getAssetTypeId().trim().isEmpty()) ? t.getAssetTypeId() : null;
//        String categoryId = (t.getCategoryId() != null && !t.getCategoryId().trim().isEmpty()) ? t.getCategoryId() : null;
//        String status = (t.getStatus() != null && !t.getStatus().trim().isEmpty()) ? t.getStatus() : null;
//
//        return repository.findWithFilters(search, assetTypeId, categoryId, status, pageable);
//    }


public Page<AssetAttributeDefinition> attributeDefinitionsPagination(PageRequestData t) {
    Pageable pageable = PageRequest.of(
            t.getPage(),
            t.getSize()
    );

    Page<AssetAttributeDefinition> page;
    if (t.getSearch() != null && !t.getSearch().isEmpty() && !"".equalsIgnoreCase(t.getSearch())) {
        page = repository.findBySearchData(t.getSearch(), pageable);
    } else {
        page = repository.findAllPages(pageable);
    }

    page.getContent().forEach(attribute -> {
        if (attribute.getCategoryId() != null) {
            classificationRepository.findById(attribute.getCategoryId())
                .ifPresent(cat -> attribute.setCategoryName(cat.getDescription()));
        }
        if (attribute.getAssetTypeId() != null) {
            assetTypeRepository.findById(attribute.getAssetTypeId())
                .ifPresent(at -> attribute.setAssetType(at));
        }
    });

    return page;
}

}
