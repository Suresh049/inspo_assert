package com.inspoworks.ats.api.masters.service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.dto.AssetDataDto;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.InspectionForm;
import com.inspoworks.ats.api.masters.model.InspectionFormItem;
import com.inspoworks.ats.api.masters.model.Spare;
import com.inspoworks.ats.api.masters.repository.InspectionFormItemRepository;
import com.inspoworks.ats.api.masters.repository.InspectionFormRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import com.inspoworks.ats.api.masters.repository.InspectionRepository;
import com.inspoworks.ats.api.masters.repository.SpareRepository;
import com.inspoworks.ats.api.model.Asset;
import com.inspoworks.ats.api.model.Incident;
import com.inspoworks.ats.api.repository.AssetRepository;
import com.inspoworks.ats.api.repository.IncidentRepository;
@Component
public class InspectionFormService {

	private static final Logger logger = LogManager.getLogger(InspectionFormService.class);

	@Autowired
	private InspectionFormRepository formRepository;

	@Autowired
	private InspectionFormItemRepository itemRepository;

	@Autowired
	private InspectionRepository inspectionRepository;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private AssetRepository assetRepository;
	
	@Autowired
	private InspectionFormItemRepository inspectionFormItemRepository;
	
	@Autowired
	private SpareRepository spareRepository;
	
	@Autowired
	private IncidentRepository incidentRepository;
	public List<InspectionForm> findAll(String status, String name) {
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if (user == null) return List.of();
			List<InspectionForm> list = formRepository.findAll();
			if (status != null && !status.isBlank()) {
				list = list.stream().filter(f -> status.equals(f.getStatus())).toList();
			}
			if (name != null && !name.isBlank()) {
				String n = name.toLowerCase();
				list = list.stream().filter(f -> f.getName() != null && f.getName().toLowerCase().contains(n)).toList();
			}
			list.forEach(f -> {
				f.setVersion(f.getVersion() != null ? f.getVersion() : 1);
				f.setItemCount(itemRepository.findByFormIdOrderBySequenceAsc(f.getFormId()).size());
				 List<InspectionFormItem> inclist=	inspectionFormItemRepository.findByFormIdList(f.getFormId());
					if(!inclist.isEmpty()) {
					f.setItems(inclist);
					}
			});
			return list;
		} catch (Exception e) {
			logger.error("", e);
			return List.of();
		}
	}
public List<InspectionForm> findAllActive() {
    try {
        User user = userRepository.findByEmail(SecurityUtil.getUserName());
        if (user == null) return List.of();

        List<InspectionForm> list = formRepository.findByStatus("ACTIVE");

        list.forEach(f -> {
            f.setVersion(f.getVersion() != null ? f.getVersion() : 1);
            f.setItemCount(itemRepository.findByFormIdOrderBySequenceAsc(f.getFormId()).size());
            List<InspectionFormItem> inclist=	inspectionFormItemRepository.findByFormIdList(f.getFormId());
			if(!inclist.isEmpty()) {
			f.setItems(inclist);
			}
        });

        return list;
    } catch (Exception e) {
        logger.error("", e);
        return List.of();
    }
}
	public InspectionForm findById(String formId) {
		try {
			Optional<InspectionForm> opt = formRepository.findById(formId);
			if(opt.isPresent()) {
				List<InspectionFormItem> inclist=	inspectionFormItemRepository.findByFormIdList(opt.get().getFormId());
				if(!inclist.isEmpty()) {
					inclist.stream().forEach(t->{
					Optional<Spare>	 optional=spareRepository.findById(t.getSpareId());
					if(optional.isPresent()) {
						t.setPartName(optional.get().getPartName());
					}
					});
					opt.get().setItems(inclist);
				}
			}
			return opt.orElse(null);
		} catch (Exception e) {
			logger.error("", e);
			return null;
		}
	}

	public Result<InspectionForm> create(InspectionForm form) {
		Result<InspectionForm> result = new Result<>();
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if (user == null) {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("User not found");
				return result;
			}

			if ("TECHNICIAN".equalsIgnoreCase(user.getRoleName())) {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Access denied: Technicians are not allowed to create inspection forms");
				return result;
			}

		// 	if (formRepository.existsByNameIgnoreCase(form.getName())){
        //     result.setCode(StringIteration.ERROR_CODE1);
        //     result.setMessage("Form with name '" + form.getName() + "' already exists");
        //     return result;
        // }

			InspectionForm existingForm = formRepository.findByNameIgnoreCase(form.getName());

			if (existingForm != null && !"DELETE".equalsIgnoreCase(existingForm.getStatus())) {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Form with name '" + form.getName() + "' already exists");
				return result;
			}
			// if(!form.getAssetIds().isEmpty()) {
			// 	List<InspectionForm> existingAsset = formRepository.findByAssetId(form.getAssetIds().get(0));	
			// 	if(!existingAsset.isEmpty()) {
			// 		result.setCode(StringIteration.ERROR_CODE1);
			// 		result.setMessage("Asset '" + form.getAssetIds().get(0) + "' already exists");
			// 		return result;
			// 	}
			// }
			if (form.getAssetIds() != null && !form.getAssetIds().isEmpty()) {
				List<InspectionForm> existingAsset = formRepository.findByAssetId(form.getAssetIds().get(0));
				if (!existingAsset.isEmpty()) {
					String assetId = form.getAssetIds().get(0);
					String assetName = assetRepository.findById(assetId)
							.map(Asset::getAssetName)
							.orElse(assetId);
					result.setCode(StringIteration.ERROR_CODE1);
					result.setMessage("Asset '" + assetName + "' already exists");
					return result;
				}
			}
//		 if (form.getAssetIds() != null && !form.getAssetIds().isEmpty()) {
//            List<String> existingIds = assetRepository.findExistingIds(form.getAssetIds());
//            List<String> invalidIds = form.getAssetIds().stream()
//                    .filter(id -> !existingIds.contains(id))
//                    .collect(Collectors.toList());
//            if (!invalidIds.isEmpty()) {
//                result.setCode(StringIteration.ERROR_CODE1);
//                result.setMessage("Invalid asset IDs: " + invalidIds);
//                return result;
//            }
//        } else {
//            form.setAssetIds(new ArrayList<>());
//        }
			// form.setFormId(CommonUtil.getID("INF", formRepository.count()));
			Integer maxNumber = formRepository.findMaxFormIdNumber();
			long nextNumber = (maxNumber == null ? 0 : maxNumber) + 1;
			form.setFormId(CommonUtil.getID("INF", nextNumber));
			form.setVersion(form.getVersion() != null ? form.getVersion() : 1);
			CommonUtil.setCreatedOn(form);

			 form.setCreatedBy(user.getUserId());
			 form.setModifiedBy(user.getUserId());
			 InspectionForm incForm=	formRepository.save(form);
			if(!form.getItems().isEmpty()) {
				form.getItems().stream().forEach(t->{
					t.setFormId(incForm.getFormId());
				});
				inspectionFormItemRepository.saveAll(form.getItems());
			}
			
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setMessage(StringIteration.SUCCESSFULLYCREATED);
			result.setData(form);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			logger.error("", e);
		}
		return result;
	}

	public Result<InspectionForm> update(InspectionForm form) {
		Result<InspectionForm> result = new Result<>();
		try {
			User user = userRepository.findByEmail(SecurityUtil.getUserName());
			if (user == null) {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("User not found");
				return result;
			}

			// List<String> allowedRoles = List.of("SuperAdmin", "Manager");
			// if (user.getRoleName() == null || !allowedRoles.contains(user.getRoleName())) {
			// 	result.setCode(StringIteration.ERROR_CODE1);
			// 	result.setMessage("Access denied: Only SuperAdmin and Manager can edit inspection forms");
			// 	return result;
			// }
			List<String> notAllowedRoles = List.of("Technician", "TECHNICIAN", "technician");
			if (user.getRoleName() == null || notAllowedRoles.stream()
					.anyMatch(role -> role.equalsIgnoreCase(user.getRoleName()))) {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage("Access denied: Technician cannot edit inspection forms");
				return result;
			}
			if (form.getFormId() == null || formRepository.findById(form.getFormId()).isEmpty()) {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage(StringIteration.DATANOTFOUND);
				return result;
			}
			if (form.getAssetIds() != null && !form.getAssetIds().isEmpty()) {
            List<String> existingIds = assetRepository.findExistingIds(form.getAssetIds());
            List<String> invalidIds = form.getAssetIds().stream()
                    .filter(id -> !existingIds.contains(id))
                    .collect(Collectors.toList());
            if (!invalidIds.isEmpty()) {
                result.setCode(StringIteration.ERROR_CODE1);
                result.setMessage("Invalid asset IDs: " + invalidIds);
                return result;
            }
        } else {
            form.setAssetIds(new ArrayList<>());
        }
			CommonUtil.setModifiedOn(form);
			formRepository.save(form);
		List<InspectionFormItem> list=	inspectionFormItemRepository.findByFormIdList(form.getFormId());
		if(!list.isEmpty()) {
			inspectionFormItemRepository.deleteAll(list);
		}
			if(!form.getItems().isEmpty()) {
				form.getItems().stream().forEach(t->{
					t.setFormId(form.getFormId());
				});
				inspectionFormItemRepository.saveAll(form.getItems());
			}
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setMessage(StringIteration.SUCCESSFULLYUPDATED);
			result.setData(form);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			logger.error("", e);
		}
		return result;
	}

	public Result<InspectionForm> delete(String formId) {
		Result<InspectionForm> result = new Result<>();
		try {
			InspectionForm form = formRepository.findById(formId).orElse(null);

        if (form == null) {
            result.setCode(StringIteration.ERROR_CODE1);
            return result;
        }
		 List<Incident> activeIncidents = incidentRepository.findActiveIncidentsByFormId(formId);
        if (!activeIncidents.isEmpty()) {
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage("Cannot delete: Form is linked to active incident(s). Only forms linked to Closed or Cancelled incidents can be deleted.");
            return result;
        }
        form.setStatus("DELETE");
		formRepository.save(form);
        result.setCode(StringIteration.SUCCESS_CODE);
        result.setMessage(StringIteration.SUCCESSFULLYUPDATED);

		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			logger.error("", e);
		}
		return result;
	}


	public Result<InspectionForm> toggleStatus(String formId) {
    Result<InspectionForm> result = new Result<>();
    try {
        InspectionForm form = formRepository.findById(formId).orElse(null);

        if (form == null) {
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage("Form not found");
            return result;
        }

        if ("DELETE".equals(form.getStatus())) {
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage("Cannot toggle status of a deleted form");
            return result;
        }

        if ("ACTIVE".equals(form.getStatus())) {
            form.setStatus("INACTIVE");
        } else if ("INACTIVE".equals(form.getStatus())) {
            form.setStatus("ACTIVE");
        } else {
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage("Unknown status: " + form.getStatus());
            return result;
        }

        formRepository.save(form);
        result.setCode(StringIteration.SUCCESS_CODE);
        result.setMessage(StringIteration.SUCCESSFULLYUPDATED);
        result.setData(form);

    } catch (Exception e) {
        result.setCode(StringIteration.ERROR_CODE1);
        logger.error("", e);
    }
    return result;
}
	public List<InspectionFormItem> getFormItems(String formId) {
		List<InspectionFormItem> list=itemRepository.findByFormIdOrderBySequenceAsc(formId);
		if(!list.isEmpty()) {
			list.stream().forEach(t->{
				Optional<Spare>	 optional=spareRepository.findById(t.getSpareId());
				if(optional.isPresent()) {
					t.setPartName(optional.get().getPartName());
				}
				});
		}
		return list;
	}

	@SuppressWarnings("unchecked")
	@Transactional
	public Result<List<InspectionFormItem>> saveFormItems(String formId, Map<String, Object> body) {
		Result<List<InspectionFormItem>> result = new Result<>();
		try {
			Object itemsObj = body.get("items");
			if (!(itemsObj instanceof List)) {
				result.setCode(StringIteration.ERROR_CODE1);
				return result;
			}
			List<Map<String, Object>> itemsList = (List<Map<String, Object>>) itemsObj;
			itemRepository.deleteByFormId(formId);
			List<InspectionFormItem> saved = new ArrayList<>();
			int seq = 1;
			for (Map<String, Object> m : itemsList) {
				InspectionFormItem item = new InspectionFormItem();
				item.setFormId(formId);
				item.setSequence(seq++);
				item.setLabel(getStr(m, "label"));
				item.setItemType(getStr(m, "itemType"));
				item.setRequired(Boolean.TRUE.equals(m.get("required")));
				Object opts = m.get("options");
				if (opts instanceof List) {
					item.setOptions((List<String>) opts);
				
				}
				item.setSpareId(getStr(m, "spareId"));
				itemRepository.save(item);
				saved.add(item);
			}
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(saved);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			logger.error("", e);
		}
		return result;
	}

	private static String getStr(Map<String, Object> m, String key) {
		Object v = m.get(key);
		return v != null ? v.toString() : null;
	}


	public Page<InspectionForm> inspectionFormPagination(PageRequestData t) {
    Pageable pageable = PageRequest.of(t.getPage(), t.getSize());
    try {
        User user = userRepository.findByEmail(SecurityUtil.getUserName());
        if (user == null) {
            return Page.empty(pageable);
        }

        String search = (t.getSearch() != null && !t.getSearch().isEmpty())
                        ? t.getSearch().toLowerCase() : null;
        String status = (t.getStatus() != null && !t.getStatus().isEmpty())
                        ? t.getStatus() : null;

        Page<InspectionForm> page = formRepository.findByFilters(search, status, pageable);

        page.getContent().forEach(f -> {
            f.setVersion(f.getVersion() != null ? f.getVersion() : 1);
            f.setItemCount(itemRepository.findByFormIdOrderBySequenceAsc(f.getFormId()).size());
			 if (f.getAssetIds() != null && !f.getAssetIds().isEmpty()) {
                List<AssetDataDto> assetData = assetRepository.findAssetDataDtosByIds(f.getAssetIds());
                f.setAssetData(assetData);
            }
			 List<InspectionFormItem> list=	inspectionFormItemRepository.findByFormIdList(f.getFormId());
				if(!list.isEmpty()) {
				f.setItems(list);
				}
        });

        return page;

    } catch (Exception e) {
        logger.error("Error in inspectionFormPagination", e);
        return Page.empty(pageable);
    }
}

public Result<List<InspectionForm>> getByAssetId(String assetId) {
    Result<List<InspectionForm>> result = new Result<>();
    try {
    
        if (!assetRepository.existsById(assetId)) {
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage("Asset not found: " + assetId);
            return result;
        }

        List<InspectionForm> forms = formRepository.findByAssetId(assetId);
       
        if (forms.isEmpty()) {
            result.setCode(StringIteration.ERROR_CODE1);
            result.setMessage("No inspection forms found for asset: " + assetId);
            return result;
        }
        forms.stream().forEach(t->{
        	 List<InspectionFormItem> list=	inspectionFormItemRepository.findByFormIdList(t.getFormId());
				if(!list.isEmpty()) {
				t.setItems(list);
				}
        });
        result.setCode(StringIteration.SUCCESS_CODE);
        result.setMessage(StringIteration.SUCCESS);
        result.setData(forms);

    } catch (Exception e) {
        result.setCode(StringIteration.ERROR_CODE1);
        logger.error("", e);
    }
    return result;
}
}
