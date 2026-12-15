package com.inspoworks.ats.api.masters.service;

import java.util.List;
import java.util.Optional;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.model.AuditQuestion;
import com.inspoworks.ats.api.masters.repository.AssetClassificationRepository;
import com.inspoworks.ats.api.masters.repository.AssetTypeRepository;
import com.inspoworks.ats.api.masters.repository.AuditQuestionRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;

@Component
public class AuditQuestionService implements BaseService<AuditQuestion, String> {

	private Logger logger = LogManager.getLogger(AuditQuestionService.class);
	
	@Autowired
	private AuditQuestionRepository questionRepository;
	
	@Autowired
	private UserRepository repository;

	@Autowired
private AssetClassificationRepository classificationRepository;
@Autowired
    private AssetTypeRepository assetTypeRepository;
	@Override
	public List<AuditQuestion> findAll() {
		try {
          return questionRepository.findAll();
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@Override
	public AuditQuestion findById(String id) {
		try {
			Optional<AuditQuestion> question = questionRepository.findById(id);
			if(question.isPresent()) {
				return question.get();
			}
			
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	
@Override
public Result<AuditQuestion> create(AuditQuestion t) {
    Result<AuditQuestion> result = new Result<>();
    try {
        User user = repository.findByEmail(SecurityUtil.getUserName());
        if (user != null) {
            List<String> existingIds = questionRepository.findAllQnIdsSorted(
                PageRequest.of(0, 1)
            );
            String newId = CommonUtil.generateSafeID("AQS", existingIds);
            t.setQnId(newId);
            CommonUtil.setCreatedOn(t);
            questionRepository.save(t);
            AuditQuestion saved = questionRepository.findById(newId).orElse(t);
            if (saved.getCategory() != null) {
                classificationRepository.findById(saved.getCategory())
                    .ifPresent(cat -> saved.setCategoryName(cat.getDescription()));
            }
            if (saved.getAssetTypeId() != null) {
                assetTypeRepository.findById(saved.getAssetTypeId())
                    .ifPresent(at -> saved.setAssetType(at));
            }

            result.setCode("0000");
            result.setMessage(StringIteration.SUCCESSFULLYCREATED);
            result.setData(saved);
        }
    } catch (Exception e) {
        result.setCode("1111");
        logger.error(StringIteration.SPACE, e);
    }
    return result;
}
	@Override
	public Result<AuditQuestion> update(AuditQuestion t) {
		Result<AuditQuestion> result = new Result<>();
		try {
			Optional<AuditQuestion> question = questionRepository.findById(t.getQnId());
			if(question.isPresent()) {
				question.get().setCategory(t.getCategory());
				question.get().setQuestion(t.getQuestion());
				question.get().setAssetTypeId(t.getAssetTypeId()); 
				CommonUtil.setModifiedOn(question.get());
				questionRepository.save(question.get());

				 AuditQuestion saved = questionRepository.findById(t.getQnId()).orElse(question.get());

            if (saved.getCategory() != null) {
                classificationRepository.findById(saved.getCategory())
                    .ifPresent(cat -> saved.setCategoryName(cat.getDescription()));
            }
            if (saved.getAssetTypeId() != null) {
                assetTypeRepository.findById(saved.getAssetTypeId())
                    .ifPresent(at -> saved.setAssetType(at));
            }
				result.setCode("0000");
				result.setMessage(StringIteration.SUCCESSFULLYCREATED);
				 result.setData(saved);
			}
		} catch (Exception e) {
			result.setCode("1111");
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

	@Override
	public Result<AuditQuestion> delete(String id) {
		Result<AuditQuestion> result = new Result<>();
		try {
			Optional<AuditQuestion> question = questionRepository.findById(id);
			if(question.isPresent()) {
				questionRepository.delete(question.get());
				result.setCode("0000");
				result.setMessage(StringIteration.DELETEDSUCCESSFULLY);
			}
		} catch (Exception e) {
			result.setCode("1111");
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

	public List<AuditQuestion> findByCategoryId(String category) {
		try {
			List<AuditQuestion> cat = questionRepository.findByCategory(category);
			if(!cat.isEmpty()) {
				return cat;
			}
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}


	public Page<AuditQuestion> getQuestionPagination(PageRequestData t) {
    Pageable pageable = PageRequest.of(
            t.getPage(),
            t.getSize()
    );

    Page<AuditQuestion> page;
    if (t.getSearch() != null && !t.getSearch().isEmpty() && !"".equalsIgnoreCase(t.getSearch())) {
        page = questionRepository.findBySearchData(t.getSearch(), pageable);
    } else {
        page = questionRepository.findAllPages(pageable);
    }

    page.getContent().forEach(question -> {
        if (question.getCategory() != null) {
            classificationRepository.findById(question.getCategory())
                .ifPresent(cat -> question.setCategoryName(cat.getDescription()));
        }
    });

    return page;
}
	

public static String generateSafeID(String prefix, List<String> existingIds) {
    int maxSeq = 0;
    for (String id : existingIds) {
        try {
            int seq = Integer.parseInt(id.replace(prefix, "").trim());
            if (seq > maxSeq) maxSeq = seq;
        } catch (NumberFormatException ignored) {}
    }
    return String.format("%s%03d", prefix, maxSeq + 1);
}
}
