package pk.aj.pasir_adamczyk_jakub.websocket;

import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;
import pk.aj.pasir_adamczyk_jakub.security.JwtUtil;

import java.net.URI;
import java.util.Map;

@Component
public class JwtHandshakeInterceptor implements HandshakeInterceptor {

    private final JwtUtil jwtUtil;

    public JwtHandshakeInterceptor(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public boolean beforeHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Map<String, Object> attributes) {

        System.out.println("WS handshake URI: " + request.getURI());

        String token = extractToken(request.getURI());

        System.out.println("WS token exists: " + (token != null));

        if (token == null) {
            System.out.println("WS rejected: token is null");
            return false;
        }

        boolean valid = jwtUtil.validateToken(token);
        System.out.println("WS token valid: " + valid);

        if (!valid) {
            System.out.println("WS rejected: invalid token");
            return false;
        }

        String email = jwtUtil.extractUsername(token);
        System.out.println("WS email from token: " + email);

        attributes.put("email", email);

        return true;
    }

    @Override
    public void afterHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Exception exception) {

        System.out.println("WS afterHandshake, exception: " + exception);
    }

    private String extractToken(URI uri) {
        String query = uri.getQuery();

        if (query == null || query.isBlank()) {
            return null;
        }

        for (String param : query.split("&")) {
            String[] pair = param.split("=", 2);

            if (pair.length == 2 && pair[0].equals("token")) {
                return pair[1];
            }
        }

        return null;
    }
}