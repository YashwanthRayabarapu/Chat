package com.RealTime.Chat.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class RateLimitingInterceptor implements HandlerInterceptor {

    private static final Duration MIN_GAP = Duration.ofSeconds(5);
    public static final int SC_TOO_MANY_REQUESTS = 429;

    /**
     * Key: personId + '|' + method + ' ' + path
     * Value: last request time.
     */
    private final Map<String, Instant> lastRequestByKey = new ConcurrentHashMap<>();

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String personId = resolvePersonId(request);
        String apiKey = request.getMethod() + " " + request.getRequestURI();
        String key = personId + "|" + apiKey;

        Instant now = Instant.now();
        Instant last = lastRequestByKey.get(key);
        if (last != null && Duration.between(last, now).compareTo(MIN_GAP) < 0) {
            response.setStatus(SC_TOO_MANY_REQUESTS);
            response.sendError(SC_TOO_MANY_REQUESTS, "Rate limit exceeded");
            response.getWriter().write("Too many requests. Please wait a few seconds before trying again.");
            return false;
        }

        lastRequestByKey.put(key, now);
        return true;
    }

    private String resolvePersonId(HttpServletRequest request) {
        Object authUserId = request.getAttribute("authUserId");
        if (authUserId != null) {
            return authUserId.toString();
        }
        String ip = request.getRemoteAddr();
        return ip != null ? ip : "unknown";
    }
}


