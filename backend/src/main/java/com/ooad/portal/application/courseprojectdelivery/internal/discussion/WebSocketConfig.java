package com.ooad.portal.application.courseprojectdelivery.internal.discussion;

import java.util.Arrays;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * Bidirectional Spring WebSocket STOMP configuration exposing {@code /ws} (no
 * SSE) with JWT authentication on {@code CONNECT} (UC15, [8]).
 *
 * @author @Sonsiunhan
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

	private final StompJwtChannelInterceptor stompJwtChannelInterceptor;
	private final String[] allowedOrigins;

	public WebSocketConfig(StompJwtChannelInterceptor stompJwtChannelInterceptor,
			@Value("${app.cors.allowed-origins:http://localhost:3000}") String allowedOriginsCsv) {
		this.stompJwtChannelInterceptor = stompJwtChannelInterceptor;
		this.allowedOrigins = Arrays.stream(allowedOriginsCsv.split(",")).map(String::trim).filter(s -> !s.isEmpty())
				.toArray(String[]::new);
	}

	@Override
	public void configureMessageBroker(MessageBrokerRegistry registry) {
		registry.enableSimpleBroker("/topic");
		registry.setApplicationDestinationPrefixes("/app");
	}

	@Override
	public void registerStompEndpoints(StompEndpointRegistry registry) {
		registry.addEndpoint("/ws").setAllowedOrigins(allowedOrigins);
		registry.addEndpoint("/ws").setAllowedOrigins(allowedOrigins).withSockJS();
	}

	@Override
	public void configureClientInboundChannel(ChannelRegistration registration) {
		registration.interceptors(stompJwtChannelInterceptor);
	}
}
