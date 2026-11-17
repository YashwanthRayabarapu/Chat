package com.RealTime.Chat.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Slf4j
public class NotificationService {

    private final ConcurrentHashMap<UUID, Set<SseEmitter>> emittersByUser = new ConcurrentHashMap<>();

    public SseEmitter registerClient(final UUID userId) {
        final SseEmitter emitter = new SseEmitter(300_000L);
        final Set<SseEmitter> userEmitters =
                emittersByUser.computeIfAbsent(userId, ignored -> ConcurrentHashMap.newKeySet());
        userEmitters.add(emitter);

        final Runnable cleanup = () -> removeEmitter(userId, emitter);
        emitter.onCompletion(cleanup);
        emitter.onTimeout(cleanup);
        emitter.onError(error -> cleanup.run());

        log.info("New SSE client connected for user {}", userId);
        return emitter;
    }

    public void notifyUser(final UUID userId, final String message) {
        final Set<SseEmitter> userEmitters = emittersByUser.get(userId);
        if (userEmitters == null) {
            return;
        }

        userEmitters.forEach(emitter -> {
            try {
                emitter.send(SseEmitter.event().name("notification").data(message));
            } catch (final IOException ex) {
                removeEmitter(userId, emitter);
            }
        });
    }

    private void removeEmitter(final UUID userId, final SseEmitter emitter) {
        final Set<SseEmitter> userEmitters = emittersByUser.get(userId);
        if (userEmitters == null) {
            return;
        }
        userEmitters.remove(emitter);
        if (userEmitters.isEmpty()) {
            emittersByUser.remove(userId, userEmitters);
        }
    }
}

