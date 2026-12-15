package com.inspoworks.ats.api;

import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.security.model.SendMail;
import com.inspoworks.ats.api.security.service.EmailService;

@Component
public class NotificationManager {

	public final EmailService emailService;	

	public final EmailNotification emailnotification;


	NotificationManager(EmailService emailService, EmailNotification emailnotification) {
		this.emailService = emailService;
		this.emailnotification = emailnotification;
	}


	@Scheduled(fixedDelay = 5000, initialDelay = 5000)
	public void emailJob() {
		List<SendMail> list = emailService.findByStatus(Constants.PENDING);
		for (int i = 0; i < list.size(); i++) {
			emailnotification.doNotification(list.get(i));
		}
	}
}