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

    public static final int SC_TOO_MANY_REQUESTS = 429;
    private static final Duration MIN_GAP = Duration.ofSeconds(5);
    /**
     * Key: personId + '|' + method + ' ' + path
     * Value: last request time.
     */
    private final Map<String, Instant> lastRequestByKey = new ConcurrentHashMap<>();

    @Override
    public boolean preHandle(final HttpServletRequest request, final HttpServletResponse response, final Object handler) throws Exception {
        final String personId = resolvePersonId(request);
        final String apiKey = request.getMethod() + " " + request.getRequestURI();
        final String key = personId + "|" + apiKey;

        final Instant now = Instant.now();
        final Instant last = lastRequestByKey.get(key);
        if (last != null && Duration.between(last, now).compareTo(MIN_GAP) < 0) {
            response.setStatus(SC_TOO_MANY_REQUESTS);
            response.sendError(SC_TOO_MANY_REQUESTS, "Rate limit exceeded");
            response.getWriter().write("Too many requests. Please wait a few seconds before trying again.");
            return false;
        }

        lastRequestByKey.put(key, now);
        return true;
    }

    private String resolvePersonId(final HttpServletRequest request) {
        final Object authUserId = request.getAttribute("authUserId");
        if (authUserId != null) {
            return authUserId.toString();
        }
        final String ip = request.getRemoteAddr();
        return ip != null ? ip : "unknown";
    }
}


