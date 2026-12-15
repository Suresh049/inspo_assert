package com.inspoworks.ats.api.websockect;

import java.security.Principal;

import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import com.inspoworks.ats.api.websockect.model.ClientMessage;
import com.inspoworks.ats.api.websockect.model.ServerMessage;

@Controller
public class WebSocketController {

    private final SimpMessagingTemplate messagingTemplate;

    public WebSocketController(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    // ─── BROADCAST ────────────────────────────────────────────────────────────
    // Client sends to: /app/chat
    // All subscribers of /topic/chat receive the response
    @MessageMapping("/chat")
    @SendTo("/topic/chat")
    public ServerMessage handleBroadcast(ClientMessage message) {
        return new ServerMessage("Broadcast: " + message.getContent());
    }

    // ─── USER-SPECIFIC (private message) ──────────────────────────────────────
    // Client sends to: /app/private
    // Only the sender receives it at: /user/{username}/queue/reply
    @MessageMapping("/private")
    public void handlePrivate(ClientMessage message, Principal principal) {
        messagingTemplate.convertAndSendToUser(
            principal.getName(),
            "/queue/reply",
            new ServerMessage("Private reply to " + principal.getName())
        );
    }

    // ─── SERVER-INITIATED PUSH ────────────────────────────────────────────────
    // Call this from any @Service to push to all subscribers on demand
    public void pushToAll(String payload) {
        messagingTemplate.convertAndSend("/topic/notifications", new ServerMessage(payload));
    }
    
    // Client sends to /app/inspection.notify
    // All subscribers on /topic/notifications receive it
    @MessageMapping("/inspection.notify")
    @SendTo("/topic/notifications")
    public ServerMessage handleInspectionMessage(ClientMessage message) {
        return new ServerMessage(message.getContent(), "INSPECTION_EVENT");
    }
}
