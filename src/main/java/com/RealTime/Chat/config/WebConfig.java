package com.RealTime.Chat.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.beans.factory.annotation.Value;
import java.util.Arrays;

@Configuration
public class WebConfig {

    private final RateLimitingInterceptor rateLimitingInterceptor;
    private final String allowedOrigins;

    public WebConfig(
            final RateLimitingInterceptor rateLimitingInterceptor,
            @Value("${app.cors.allowed-origins:http://localhost:4200}") final String allowedOrigins) {
        this.rateLimitingInterceptor = rateLimitingInterceptor;
        this.allowedOrigins = allowedOrigins;
    }

    @Bean
    public WebMvcConfigurer corsConfigurer() {
        return new WebMvcConfigurer() {
            @Override
            public void addInterceptors(
                    final org.springframework.web.servlet.config.annotation.InterceptorRegistry registry) {
                registry.addInterceptor(rateLimitingInterceptor)
                        .addPathPatterns("/auth/login", "/auth/register");
            }

            @Override
            public void addCorsMappings(final CorsRegistry registry) {
                registry.addMapping("/**")
                        .allowedOriginPatterns(Arrays.stream(allowedOrigins.split(","))
                                .map(String::trim)
                                .filter(origin -> !origin.isEmpty())
                                .toArray(String[]::new))
                        .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                        .allowedHeaders("*")
                        .allowCredentials(true);
            }
        };
    }
}
