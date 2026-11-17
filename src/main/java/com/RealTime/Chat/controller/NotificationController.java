package com.RealTime.Chat.controller;

import com.RealTime.Chat.config.AuthContext;
import com.RealTime.Chat.service.NotificationService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final AuthContext authContext;

    @GetMapping("/subscribe")
    public SseEmitter subscribe(final HttpServletRequest request) {
        return notificationService.registerClient(authContext.require(request).getId());
    }
}
