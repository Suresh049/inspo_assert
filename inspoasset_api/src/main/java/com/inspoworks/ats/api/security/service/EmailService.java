package com.inspoworks.ats.api.security.service;

import java.io.StringWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Properties;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.velocity.Template;
import org.apache.velocity.VelocityContext;
import org.apache.velocity.app.VelocityEngine;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.base.util.ConfigUtil;
import com.inspoworks.ats.api.security.model.SMSData;
import com.inspoworks.ats.api.security.model.SendMail;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.model.UserAuth;
import com.inspoworks.ats.api.security.repository.EmailRepository;
import com.inspoworks.ats.api.security.repository.UserRepository;




@Service("emailService")
public class EmailService {

	private Logger logger = LogManager.getLogger(EmailService.class);

	
	@Autowired
	private EmailRepository emailRepository;
	
	@Autowired
	private UserRepository userRepository;
	
	
	
	@Autowired
    private JavaMailSender emailSender;
	@Autowired
	EmailTemplateService emailTemplateService;
	
	public List<SendMail> findAll() {
		
		return emailRepository.findAll();
	}
	
	
	
	public SendMail update(SendMail mail) {
		return emailRepository.save(mail);
	}
	
	public SendMail findById(String id) {
		
		Optional<SendMail> ct	=emailRepository.findById(id);
		if(ct.isPresent()) {
			return ct.get();
			}
		return null;
		
	}
	
	
	public List<SendMail> findByStatus(String status) {
		 return emailRepository.findByStatus(status);
	}
	
	
	
	
	public String sendEmail(SendMail emailData){
		 try {
			SimpleMailMessage message = new SimpleMailMessage(); 
		
		    message.setTo(emailData.getFrom()); 
		    message.setSubject(emailData.getMessage());
		    message.setText(emailData.getMessage());
		    
	        emailSender.send(message);
		 }catch(MailSendException e) {
			 
			 logger.error(StringIteration.SENDEMAILERROR, e);
	         return StringIteration.ERROR_CODE1;
		 }
		 return StringIteration.SUCCESS_CODE;
		
	}
	



	public List<SMSData> pendingSMSList() {
		return new ArrayList<>();
		 
		
	}

	
	
	public void constructResendVerificationTokenEmail(final String token, final UserAuth user, final String language) {

		User u = userRepository.findByEmail(user.getEmailId());

		SendMail mail = new SendMail();
		mail.setFrom(ConfigUtil.getFromEmail());
		mail.setSubject("Welldercare - New User Activation");
		
		String[] s = {u.getEmail()};
		mail.setTo(s);
		mail.setToName(u.getFirstName());
		mail.setStatus(Constants.PENDING);
		mail.setId(CommonUtil.getID());

		Properties p = new Properties();
		p.setProperty("resource.loader", "class");
		p.setProperty("class.resource.loader.class",
				"org.apache.velocity.runtime.resource.loader.ClasspathResourceLoader");

		VelocityEngine ve = new VelocityEngine();
		ve.init(p);

		VelocityContext context = new VelocityContext();
		context.put(Constants.USER, u);
		context.put(Constants.TOKEN, token);
		context.put(Constants.LANGUAGE, language);
		context.put(Constants.ORIGIN, ConfigUtil.getAppLink());
		context.put(Constants.NAME, u.getFirstName() + StringIteration.SPACE+ u.getLastName());

		Template temp = ve.getTemplate("templates/email_html.vm");
		
 
		 StringWriter writer = new StringWriter();
		temp.merge(context, writer);
		mail.setMessage(writer.toString());

		emailRepository.save(mail);

		logger.info(Constants.DONE);

	}	
	
	
	/*
	 * common method for send mail
	 * 
	 */
	public void sendEmails(String[] emailId, String message, String subject) {
		SendMail mail = new SendMail();
		mail.setFrom(ConfigUtil.getFromEmail());
		mail.setStatus(Constants.PENDING);
		mail.setId(CommonUtil.getID());
		mail.setSubject(subject);
		mail.setMessage(message);
		mail.setTo(emailId);
		emailRepository.save(mail);
	}	
	
}
