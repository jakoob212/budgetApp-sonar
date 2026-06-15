package pk.aj.pasir_adamczyk_jakub.websocket;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class GroupNotificationWebSocketHandler extends TextWebSocketHandler {

    private final ConcurrentHashMap<String, Set<WebSocketSession>> sessionsByEmail = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        String email = (String) session.getAttributes().get("email");

        System.out.println("WS connected: " + email);

        if (email != null) {
            sessionsByEmail
                    .computeIfAbsent(email, key -> ConcurrentHashMap.newKeySet())
                    .add(session);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        String email = (String) session.getAttributes().get("email");

        System.out.println("WS disconnected: " + email);

        if (email != null) {
            Set<WebSocketSession> sessions = sessionsByEmail.get(email);

            if (sessions != null) {
                sessions.remove(session);

                if (sessions.isEmpty()) {
                    sessionsByEmail.remove(email);
                }
            }
        }
    }

    public void sendToUser(String email, String message) {
        System.out.println("Trying to send WS notification to: " + email);
        System.out.println("Current connected users: " + sessionsByEmail.keySet());
        System.out.println("Message: " + message);

        Set<WebSocketSession> sessions = sessionsByEmail.get(email);

        if (sessions == null || sessions.isEmpty()) {
            System.out.println("No active WS session for: " + email);
            return;
        }

        for (WebSocketSession session : sessions) {
            try {
                if (session.isOpen()) {
                    session.sendMessage(new TextMessage(message));
                    System.out.println("WS notification sent to: " + email);
                }
            } catch (Exception e) {
                System.out.println("WS send error for " + email + ": " + e.getMessage());
            }
        }
    }
}