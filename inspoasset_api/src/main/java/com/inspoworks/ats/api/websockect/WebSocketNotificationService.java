package com.inspoworks.ats.api.websockect;


import com.inspoworks.ats.api.base.model.Notification;
import com.inspoworks.ats.api.base.repository.NotificationRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;
import com.inspoworks.ats.api.websockect.model.ServerMessage;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Service("webSocketNotificationService")
public class WebSocketNotificationService {

    private final SimpMessagingTemplate template;
    
    private final NotificationRepository notifyRepository;
    
    private final UserRepository userRepository;

    public WebSocketNotificationService(
            SimpMessagingTemplate template,
            NotificationRepository notifyRepository,
            UserRepository userRepository) {
        this.template = template;
        this.notifyRepository = notifyRepository;
        this.userRepository=userRepository;
    }

  
    public void notifyAll(String content, String type,String id,String assetId) {
       
        
        Notification notify= new Notification();
        notify.setId(System.currentTimeMillis());
        notify.setAssetId(assetId);
        notify.setCreatedOn(new Date());
        notify.setDescription(content);
        notify.setRead(false);
        notify.setSubject(type);
        notify.setTitle("Inspection Create");
        notify.setUserId(id);
        notifyRepository.save(notify);
        // 2. Push live to all connected clients
        ServerMessage msg = new ServerMessage(content, type);
        template.convertAndSend("/topic/notifications", msg);
    }
    
    /**
     * Save to DB + push live to all connected clients
     *
     * @param subject     Bell dropdown title  
     * @param description Full message        
     * @param userId      Target user (null = broadcast to all)
     * @param assetId     Related asset ID
     * @param inspectionId Related inspection ID
     */
    public void notifyInspection(
            String subject,
            String description,
            String userId,
            String assetId,
            String inspectionId,
            String createdBy) {

      
        Notification notification = new Notification();
        notification.setId(System.currentTimeMillis());
        notification.setSubject(subject);
        notification.setDescription(description);
        notification.setTitle(subject);
        notification.setUserId(userId);
        notification.setAssetId(assetId);
        notification.setRead(false);
        notification.setCreatedOn(new Date());
        notification.setInspectionId(inspectionId);
        notifyRepository.save(notification);
        
     
      
       List<Notification> notifyList =notifyRepository.findByInspectionStatus(notification.getInspectionId(),subject);
       if(!notifyList.isEmpty()) {
    	   if(notifyList.size() == 1) {
    		   if(!"INCIDENT_CREATED".equalsIgnoreCase(subject)) {
    			   ServerMessage msg = new ServerMessage(description, subject);
    	           template.convertAndSend("/topic/notifications", msg);  
    		   }
    	  
    	   }
       }else {
    	   User user = userRepository.findByEmail(SecurityUtil.getUserName());
    	   if(user != null) {
    		   if("TECHNICIAN".equalsIgnoreCase(user.getRoleName())) {
    			   if("INSPECTION_DUE_SOON".equalsIgnoreCase(subject)) {
            		   ServerMessage msg = new ServerMessage(description, subject);
                       template.convertAndSend("/topic/notifications", msg);  
            	   } 
    		   }
    	   }
    	  
       }
       
    }

    // Mark notification as read
    public void markAsRead(Long notificationId) {
    	notifyRepository.findById(notificationId).ifPresent(n -> {
            n.setRead(true);
            notifyRepository.save(n);
        });
    }


public void notifyExpiry(String subject, String description, String assetId, String userId, String warrantyId, String transactionId) {
    Notification notification = new Notification();
    notification.setId(System.currentTimeMillis());
    notification.setSubject(subject);
    notification.setDescription(description);
    notification.setTitle(subject);
    notification.setAssetId(assetId);
    notification.setWarrantyId(warrantyId);
    notification.setTransactionId(transactionId);
    notification.setUserId(userId);
    notification.setRead(false);
    notification.setCreatedOn(new Date());
    notifyRepository.save(notification);

    ServerMessage msg = new ServerMessage(description, subject);
    template.convertAndSend("/topic/notifications", msg);
}

public void notifyExpiry(String subject, String description, String assetId, String userId, String transactionId) {
    notifyExpiry(subject, description, assetId, userId, null, transactionId);
}
}