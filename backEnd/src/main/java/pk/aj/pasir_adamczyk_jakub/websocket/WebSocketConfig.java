package pk.aj.pasir_adamczyk_jakub.websocket;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final GroupNotificationWebSocketHandler groupNotificationWebSocketHandler;
    private final JwtHandshakeInterceptor jwtHandshakeInterceptor;

    public WebSocketConfig(
            GroupNotificationWebSocketHandler groupNotificationWebSocketHandler,
            JwtHandshakeInterceptor jwtHandshakeInterceptor) {
        this.groupNotificationWebSocketHandler = groupNotificationWebSocketHandler;
        this.jwtHandshakeInterceptor = jwtHandshakeInterceptor;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        System.out.println("Registering WebSocket endpoint: /ws/group-notifications");

        registry.addHandler(groupNotificationWebSocketHandler, "/ws/group-notifications")
                .addInterceptors(jwtHandshakeInterceptor)
                .setAllowedOriginPatterns("*");
    }
}