package com.inspoworks.ats.api.base.service;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Arrays;
import java.util.Optional;
import java.util.stream.Collectors;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Notification;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.repository.NotificationRepository;
import com.inspoworks.ats.api.masters.repository.ContractAssetMappingRepository;
import com.inspoworks.ats.api.masters.repository.InsuranceAssetMappingRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;

@Component
public class NotificationService implements BaseService<Notification, Long> {

	private Logger logger = LogManager.getLogger(NotificationService.class);

	@Autowired(required = true)
	private NotificationRepository repository;

	@Autowired(required = true)
	private UserRepository userRepository;

	@Autowired
	private InsuranceAssetMappingRepository insuranceAssetMappingRepository;

	@Autowired
	private ContractAssetMappingRepository contractAssetMappingRepository;

	//private SimpMessagingTemplate template;
 

	@Override
	public List<Notification> findAll() {
		try {
			return repository.findAll();
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return new ArrayList<>();
	}

	public List<Notification> myNotification() {
		try {
			Optional<User> u = userRepository.email(SecurityUtil.getUserName());
			if (u.isPresent()) {
				return repository.findByUserId(u.get().getUserId());
			}

		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return new ArrayList<>();
	}

	private static final List<String> GLOBAL_EXPIRY_SUBJECTS =
		Arrays.asList("CONTRACT_EXPIRING", "INSURANCE_EXPIRING", "WARRANTY_EXPIRING");
	
		public List<Notification> myNotification(String read) {
		try {

			Optional<User> u = userRepository.email(SecurityUtil.getUserName());
			if (u.isPresent()) {
          
                	// if ("all".equalsIgnoreCase(read)) {
                	// 	return repository.findByUserId(u.get().getUserId());

    				// } else if ("true".equalsIgnoreCase(read)) {
    				// 	return repository.findByUserIdAndRead(u.get().getUserId(),true);
    				// }else {
    				// 	return repository.findByUserIdAndRead(u.get().getUserId(),false);
    				// }
                
			List<Notification> result = new ArrayList<>();

			if ("all".equalsIgnoreCase(read)) {
				result.addAll(repository.findByUserId(u.get().getUserId()));
				result.addAll(repository.findBySubjectIn(GLOBAL_EXPIRY_SUBJECTS));

			} else if ("true".equalsIgnoreCase(read)) {
				result.addAll(repository.findByUserIdAndRead(u.get().getUserId(), true));
				result.addAll(repository.findBySubjectInAndIsRead(GLOBAL_EXPIRY_SUBJECTS, true));

			} else {
				result.addAll(repository.findByUserIdAndRead(u.get().getUserId(), false));
				result.addAll(repository.findBySubjectInAndIsRead(GLOBAL_EXPIRY_SUBJECTS, false));
			}

			Map<Long, Notification> deduped = new LinkedHashMap<>();
			for (Notification n : result) {
				deduped.put(n.getId(), n);
			}
			return new ArrayList<>(deduped.values());

			}
		
//			Optional<User> u = userRepository.email(SecurityUtil.getUserName());
//			if (u.isPresent()) {
//                if(!"USER".equalsIgnoreCase( u.get().getRoleName()) ) {
//                	System.err.println(u.get().getUserId());
//                	if (read) {
//                		return repository.findByUserId(u.get().getUserId(),read);
////    					List<Notification> l = repository.findByEmail(u.get().getEmail(),"INSPECTION_OVERDUE").stream()
////    							.filter(Notification::isRead).collect(Collectors.toList());
////    					if (!l.isEmpty()) {
////    						return l;
////    					}else {
////    						return repository.findByUserId(u.get().getUserId(),"INSPECTION_OVERDUE").stream()
////        							.filter(Notification::isRead).collect(Collectors.toList());
////        					
////    					}
//    				} else {
//    					return repository.findByUserId(u.get().getUserId(),read);
////    					List<Notification> l = repository.findByEmail(u.get().getEmail(),"INSPECTION_OVERDUE").stream().filter(n -> !n.isRead())
////    							.collect(Collectors.toList());
////    					if (!l.isEmpty()) {
////    						return l;
////    					}else {
////    						return repository.findByUserId(u.get().getUserId(),"INSPECTION_OVERDUE").stream()
////        							.filter(Notification::isRead).collect(Collectors.toList());
////        					
////    					}
//    				}
//                }
//				if (read) {
//					List<Notification> l = repository.findByUserId(u.get().getUserId()).stream()
//							.filter(Notification::isRead).collect(Collectors.toList());
//					if (!l.isEmpty()) {
//						return l;
//					}
//				} else {
//					List<Notification> l = repository.findByUserId(u.get().getUserId()).stream().filter(n -> !n.isRead())
//							.collect(Collectors.toList());
//					if (!l.isEmpty()) {
//						return l;
//					}
//				}
//
//			}
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return new ArrayList<>();
	}

	@Override
	public Notification findById(Long id) {
		try {
			Optional<Notification> v = repository.findById(id);
			if (v.isPresent()) {
				return v.get();
			}
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	@Override
	public Result<Notification> create(Notification t) {
		Result<Notification> result = new Result<>();
		try {
			t.setId(System.currentTimeMillis());
			t.setCreatedOn(new Date());

			Notification c = repository.save(t);

			result.setCode(StringIteration.SUCCESS_CODE);
			result.setMessage(StringIteration.NOTIFICATIONCREATEDSUCCESSFULLY);
			result.setData(c);
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

	@Override
	public Result<Notification> update(Notification t) {
		Result<Notification> result = new Result<>();
		try {
			Notification c = repository.save(t);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setMessage(StringIteration.SUCCESSFULLYUPDATED);
			result.setData(c);
			return result;
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(e.getMessage());
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}

	public Result<Notification> updateNotifications(List<Notification> t) {
		Result<Notification> result = new Result<>();
		try {
			for (Notification notification : t) {
				repository.save(notification);
			}
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setMessage(StringIteration.SUCCESSFULLYUPDATED);
			return result;
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(e.getMessage());
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

	public Result<Notification> deleteAll(List<Long> notifications) {
		Result<Notification> result = new Result<>();
		try {
			if (notifications == null) {
				result.setCode(StringIteration.ERROR_CODE1);
				result.setMessage(StringIteration.BADREQUEST);
			}

			for (Long long1 : notifications) {
				Optional<Notification> tr = repository.findById(long1);
				if (tr.isPresent()) {
					repository.delete(tr.get());
				}
			}
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setMessage(StringIteration.DELETEDSUCCESSFULLY);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(e.getMessage());
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

	@Override
	public Result<Notification> delete(Long id) {
		Result<Notification> result = new Result<>();
		try {

			Optional<Notification> tr = repository.findById(id);

			if (tr.isPresent()) {
				repository.delete(tr.get());
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setMessage(id + StringIteration.DELETEDSUCCESSFULLY);

				return result;
			}

		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(e.getMessage());
			logger.error(StringIteration.SPACE, e);
		}
		return result;
	}

	public Result<Notification> notify(String userId, String s, String d) {
		Result<Notification> result = new Result<>();
		try {
			Notification note = new Notification();
			note.setUserId(userId);
			note.setSubject(s);
			note.setDescription(d);
			note.setId(System.currentTimeMillis());
			repository.save(note);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setMessage(StringIteration.SAVEDSUCCESSFULLY);
		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			result.setMessage(e.getLocalizedMessage());
		}
		return result;
	}

	public Result<Notification> updateNotification(Long id) {
		Result<Notification> result = new Result<>();
		try {
			Optional<Notification> optional = repository.findById(id);
			if (optional.isPresent()) {
				optional.get().setRead(true);
				repository.save(optional.get());
				result.setCode(StringIteration.SUCCESS_CODE);
				result.setMessage(StringIteration.SUCCESSFULLYUPDATED);
			}

		} catch (Exception e) {
			result.setCode(StringIteration.ERROR_CODE1);
			logger.error(StringIteration.SPACE, e);
		}
		return result;

	}

	public void notifications(String userId, String subject, String description,String assetId) {
		try {
			Notification notification = new Notification();
			notification.setUserId(userId);
			notification.setSubject(subject);
			notification.setId(System.currentTimeMillis());
			notification.setDescription(description);
			notification.setCreatedOn(new Date());
			notification.setAssetId(assetId);
			repository.save(notification);

				ObjectMapper objectMapper = new ObjectMapper();
				//this.template.convertAndSend("/notifications/" + notification.getUserId(),	objectMapper.writeValueAsString(notification));
		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
	}

	// public List<Notification> findByAssedtId(String assetId) {
	// 	try {
	// 		List<Notification> notify = repository.findByAssetId(assetId);
 	// 		if(!notify.isEmpty()) {
	// 			return notify;
	// 		}
	// 	} catch (Exception e) {
	// 		logger.error(StringIteration.SPACE, e);
	// 	}
	// 	return null;
	// }

	

	public List<Notification> findByAssedtId(String assetId) {
		List<Notification> result = new ArrayList<>();
		try {
			List<Notification> byAsset = repository.findByAssetId(assetId);
			if (byAsset != null && !byAsset.isEmpty()) {
				result.addAll(byAsset);
			}


			List<String> insuranceIds = insuranceAssetMappingRepository.findInsuranceIdsByAssetId(assetId);
			List<String> contractIds = contractAssetMappingRepository.findContractIdsByAssetId(assetId);

			Set<String> transactionIds = new HashSet<>();
			if (insuranceIds != null) transactionIds.addAll(insuranceIds);
			if (contractIds != null) transactionIds.addAll(contractIds);

		
			if (!transactionIds.isEmpty()) {
				List<Notification> byTransaction = repository.findByTransactionIdIn(new ArrayList<>(transactionIds));
				if (byTransaction != null && !byTransaction.isEmpty()) {
					result.addAll(byTransaction);
				}
			}

			
			Map<Long, Notification> deduped = new LinkedHashMap<>();
			for (Notification n : result) {
				deduped.put(n.getId(), n);
			}
			return new ArrayList<>(deduped.values());

		} catch (Exception e) {
			logger.error(StringIteration.SPACE, e);
		}
		return null;
	}
}
