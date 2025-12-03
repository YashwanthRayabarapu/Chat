package com.RealTime.Chat.model;

import com.fasterxml.jackson.annotation.JsonValue;
import io.micrometer.common.util.StringUtils;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;

@RequiredArgsConstructor
public enum MessageType {
    TEXT("Text"),
    IMAGE("Image"),
    VIDEO("Video"),
    FILE("File"),
    GIF("Gif"),
    STICKER("Sticker");

    private final String value;

    public static MessageType of(String value) {
        if (StringUtils.isBlank(value)) {
            return TEXT;
        }
        return Arrays.stream(MessageType.values())
                .filter(v -> v.value.equalsIgnoreCase(value))
                .findFirst()
                .orElse(TEXT);
    }
    public String getValue() {
        return value;
    }
}

