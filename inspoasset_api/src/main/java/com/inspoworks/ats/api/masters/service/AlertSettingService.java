package com.inspoworks.ats.api.masters.service;

import java.io.StringWriter;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.apache.velocity.VelocityContext;
import org.apache.velocity.app.Velocity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.service.BaseService;
import com.inspoworks.ats.api.base.service.NotificationService;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.base.util.ConfigUtil;
import com.inspoworks.ats.api.masters.model.AlertSetting;
import com.inspoworks.ats.api.masters.model.Contract;
import com.inspoworks.ats.api.masters.model.Insurance;
import com.inspoworks.ats.api.masters.model.Warranty;
import com.inspoworks.ats.api.masters.repository.AlertSettingRepository;
import com.inspoworks.ats.api.masters.repository.ContractRepository;
import com.inspoworks.ats.api.masters.repository.InsuranceRepository;
import com.inspoworks.ats.api.masters.repository.WarrantyRepository;
import com.inspoworks.ats.api.model.Asset;
import com.inspoworks.ats.api.repository.AssetRepository;
import com.inspoworks.ats.api.security.model.EmailTemplate;
import com.inspoworks.ats.api.security.model.NotificationTemplate;
import com.inspoworks.ats.api.security.model.SendMail;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.EmailRepository;
import com.inspoworks.ats.api.security.repository.EmailTemplateRepository;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.service.NotificationTemplateService;

@Service
public class AlertSettingService implements BaseService<AlertSetting, String> {

	@Autowired
	private AlertSettingRepository repository;

	@Autowired
	private UserRepository userRepository;

	// TODO: Use userService if needed
	// @Autowired
	// private UserService userService;

	@Autowired
	private WarrantyRepository warrantyRepository;

	@Autowired
	private AssetRepository assetRepository;

	// TODO: Use fundRepository if needed
	// @Autowired
	// private SourceFundRepository fundRepository;

	@Autowired
	private InsuranceRepository insuranceRepository;

	@Autowired
	private ContractRepository contractRepository; 

	@Autowired
	private EmailTemplateRepository emailTemplateRepository;

	@Autowired
	private EmailRepository emailRepository;

	@Autowired
	private NotificationTemplateService notificationTemplateService;

	@Autowired
	private NotificationService notificationService;

	@Override
	public List<AlertSetting> findAll() {
		return repository.findAll();
	}

	@Override
	public AlertSetting findById(String id) {
		Optional<AlertSetting> alert = repository.findById(id);
		return alert.isPresent() ? alert.get() : null;
	}

	@Override
	public Result<AlertSetting> create(AlertSetting t) {

		Result<AlertSetting> result = new Result<AlertSetting>();
		t.setId(CommonUtil.getID("ALR", repository.count()));

		AlertSetting r = repository.save(t);

		result.setCode(StringIteration.SUCCESS_CODE);
		result.setData(r);
		result.setMessage(StringIteration.CREATEDSUCCESSFULLY);

		return result;
	}

	@Override
	public Result<AlertSetting> update(AlertSetting t) {
		Result<AlertSetting> result = new Result<AlertSetting>();
		Optional<AlertSetting> r = repository.findById(t.getId());

		if (r.isPresent()) {
			AlertSetting alert = repository.save(t);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(alert);
			result.setMessage(StringIteration.CREATEDSUCCESSFULLY);
		} else {
			result.setCode(StringIteration.NOTFOUND);
			result.setData(null);
			result.setMessage(StringIteration.NOTEXISTS);
		}

		return result;
	}

	@Override
	public Result<AlertSetting> delete(String id) {

		Result<AlertSetting> result = new Result<AlertSetting>();
		Optional<AlertSetting> r = repository.findById(id);

		if (r.isPresent()) {
			repository.deleteById(id);
			result.setCode(StringIteration.SUCCESS_CODE);
			result.setData(r.get());
			result.setMessage(StringIteration.DELETEDSUCCESSFULLY);
		} else {
			result.setCode(StringIteration.NOTFOUND);
			result.setData(null);
			result.setMessage(StringIteration.NOTEXISTS);
		}

		return result;
	}

	@Scheduled(initialDelay = 2000, fixedDelay = Long.MAX_VALUE)
	public void alertTrigger() {

		try {
			List<AlertSetting> remainders = repository.findAll(); 
			
 			List<User> users = userRepository.findAll();
			if(!users.isEmpty()) {
				for(User u : users) {
					System.err.println("Hello" + remainders);
					System.err.println(u);
					if (!remainders.isEmpty() && u!=null) {

						remainders.stream().forEach(remainder -> {
							String eTemp =remainder.getEmailTemplateId();
							String nTemp = remainder.getNotificationTemplateId();
							int days = remainder.getLeadTime();
							
							if (eTemp.equalsIgnoreCase("INSURANCE")) {

								List<Insurance> insurance = insuranceRepository.findExpiringInsurance(days);
								System.err.println(insurance);
								if (!insurance.isEmpty()) {
									insurance.stream().forEach(data -> {
										System.err.println("Hello");
										sendAlertEmail(remainder, u, data);
										sendAlertNotification(remainder, u, data); 
									});
								}

							}
							else if(eTemp.equalsIgnoreCase("CONTRACT")) {
								
								List<Contract> contracts = contractRepository.findExpiringContract(days);
								System.err.println(contracts);
								if (!contracts.isEmpty()) {
									contracts.stream().forEach(data -> { 
										sendAlertEmail(remainder, u, data);
										sendAlertNotification(remainder, u, data);
									});
								} 
								
							}
							else if(eTemp.equalsIgnoreCase("WARRANTY")) {
								
								List<Warranty> warranty = warrantyRepository.findExpiredAssetWarranty(days);
								System.err.println(warranty);
								if(!warranty.isEmpty()){
									warranty.stream().forEach(warr->{
											
										if(warr.getAssetId()!=null) {
											Optional<Asset> asset = assetRepository.findById(warr.getAssetId());
											
											if(asset.isPresent()){
												sendAlertEmail(remainder, u, asset.get());
												sendAlertNotification(remainder, u, asset.get());
											} 
										}		 
									});		
								}
								
							} 
							else if(eTemp.equalsIgnoreCase("FUNDS")
									|| nTemp.equalsIgnoreCase("FUNDS")) {
}

						}); 
					}
				}
			}
			 
			
		} catch (Exception e) {
			System.err.println(e.getMessage());	
		} 

	}

	public void sendAlertEmail(AlertSetting alert, User u, Object data) {
		String mailFor = alert.getEmailTemplateId();
		Optional<EmailTemplate> email = emailTemplateRepository.findById(mailFor);
		if (email.isPresent()) {

			SendMail mail = new SendMail();
			mail.setFrom(ConfigUtil.getFromEmail());
			mail.setSubject(mailFor);
			String[] s = { u.getEmail() };
			mail.setTo(s);
			mail.setToName(u.getFirstName());
			mail.setStatus(Constants.PENDING);
			mail.setId(CommonUtil.getID());

			VelocityContext context = getDataBasedOnType(alert , data);
			StringWriter swOut = new StringWriter();
			String templateStr = email.get().getMailTemplate();
			Velocity.evaluate(context, swOut, Constants.LOGTAGNAME, templateStr);
			mail.setMessage(swOut.toString());
			emailRepository.save(mail);

  		}
	}

	public void sendAlertNotification(AlertSetting alert, User user, Object data) {
		String mailFor = alert.getEmailTemplateId();

		NotificationTemplate notification = notificationTemplateService.findById(mailFor);

		VelocityContext context = getDataBasedOnType(alert, data);
		StringWriter swOut = new StringWriter();

		if (notification != null) {

			String templateStr = notification.getNotificationTemplate();
			Velocity.evaluate(context, swOut, "log tag name", templateStr);
			notificationService.notifications(user.getUserId(), notification.getSubject(), swOut.toString(), " ");
		}
	}

	public VelocityContext getDataBasedOnType(AlertSetting alert , Object data) {
		VelocityContext context = new VelocityContext();
		// days variable not used, using alert.getLeadTime() directly
		String mailFor = alert.getEmailTemplateId();
		
		context.put("days", alert.getLeadTime()); 
		
		switch (mailFor) {
		case "ASSET":
			Asset asset = (Asset)data;
			context.put("assetName", asset.getAssetName());
			break;
		case "INSURANCE":
			Insurance insurance = (Insurance)data;
			context.put("insurance", insurance.getInsuranceCompany());
			break;
		case "FUNDS":
			context.put("fundName", data);
			break;
		case "CONTRACT":
			Contract contract = (Contract)data;
			context.put("contractPerson", contract.getVendor());
			context.put("contract", contract.getName());
			break;
		case "WARRANTY":
			Asset assets = (Asset) data;
			context.put("asset", assets.getAssetName());
			break;
		default:
			break;
		}

		return context;
	}

}
