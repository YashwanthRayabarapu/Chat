package com.RealTime.Chat.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.lang.NonNull;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import org.springframework.beans.factory.annotation.Value;
import java.util.Arrays;

@Configuration
@EnableWebSocketMessageBroker   //tells Spring Boot to enable WebSocket messaging using STOMP protocol.
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final JwtHandshakeInterceptor jwtHandshakeInterceptor;
    private final JwtStompChannelInterceptor jwtStompChannelInterceptor;
    private final String allowedOrigins;

    public WebSocketConfig(
            final JwtHandshakeInterceptor jwtHandshakeInterceptor,
            final JwtStompChannelInterceptor jwtStompChannelInterceptor,
            @Value("${app.cors.allowed-origins:http://localhost:4200}") final String allowedOrigins) {
        this.jwtHandshakeInterceptor = jwtHandshakeInterceptor;
        this.jwtStompChannelInterceptor = jwtStompChannelInterceptor;
        this.allowedOrigins = allowedOrigins;
    }

    @Override
    public void registerStompEndpoints(@NonNull final StompEndpointRegistry registry) {
        registry.addEndpoint("/chatBox")
                .addInterceptors(jwtHandshakeInterceptor)
                .setAllowedOriginPatterns(Arrays.stream(allowedOrigins.split(","))
                        .map(String::trim)
                        .filter(origin -> !origin.isEmpty())
                        .toArray(String[]::new))
                .withSockJS();
    }

    @Override
    public void configureMessageBroker(@NonNull final MessageBrokerRegistry registry) {
        registry.setApplicationDestinationPrefixes("/app"); //prefix for messages sent from client to server
        registry.enableSimpleBroker("/topic", "/queue");  //prefix for messages broadcasted from server to clients
        registry.setUserDestinationPrefix("/user");
    }

    @Override
    public void configureClientInboundChannel(@NonNull final ChannelRegistration registration) {
        registration.interceptors(jwtStompChannelInterceptor);
    }
}
