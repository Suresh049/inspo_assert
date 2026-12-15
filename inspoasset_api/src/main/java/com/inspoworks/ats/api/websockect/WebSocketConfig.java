package com.inspoworks.ats.api.websockect;


import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

//WebSocketConfig.java
@Configuration
@EnableWebSocketMessageBroker  // ⚠️ Don't forget this — without it, @MessageMapping methods never fire
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

 @Override
 public void configureMessageBroker(MessageBrokerRegistry config) {
     // Clients subscribe to topics under /topic (broadcast) or /queue (user-specific)
     config.enableSimpleBroker("/topic", "/queue");

     // Messages sent FROM client to server must be prefixed with /app
     config.setApplicationDestinationPrefixes("/app");

     // Prefix for user-specific destinations (for SimpMessagingTemplate.convertAndSendToUser)
     config.setUserDestinationPrefix("/user");
 }

 @Override
 public void registerStompEndpoints(StompEndpointRegistry registry) {
     // This matches: this.auth.HOST_URL + "socket" in your Angular service
     registry.addEndpoint("/socket")
             .setAllowedOriginPatterns("*")  // Lock this down in production
             .withSockJS();                  // Enables SockJS fallback
 }
}