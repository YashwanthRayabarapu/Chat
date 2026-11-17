package com.RealTime.Chat.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.lang.NonNull;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker   //tells Spring Boot to enable WebSocket messaging using STOMP protocol.
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final JwtHandshakeInterceptor jwtHandshakeInterceptor;
    private final JwtStompChannelInterceptor jwtStompChannelInterceptor;

    public WebSocketConfig(
            final JwtHandshakeInterceptor jwtHandshakeInterceptor,
            final JwtStompChannelInterceptor jwtStompChannelInterceptor) {
        this.jwtHandshakeInterceptor = jwtHandshakeInterceptor;
        this.jwtStompChannelInterceptor = jwtStompChannelInterceptor;
    }

    @Override
    public void registerStompEndpoints(@NonNull final StompEndpointRegistry registry) {
        registry.addEndpoint("/chatBox")
                .addInterceptors(jwtHandshakeInterceptor)
                .setAllowedOriginPatterns("http://localhost:4200", "http://localhost:3000")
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