package com.RealTime.Chat.model;

import io.micrometer.common.util.StringUtils;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;

@Getter
@RequiredArgsConstructor
public enum MessageType {
    TEXT("Text"),
    IMAGE("Image"),
    VIDEO("Video"),
    FILE("File"),
    GIF("Gif"),
    STICKER("Sticker");

    private final String value;

    public static MessageType of(final String value) {
        if (StringUtils.isBlank(value)) {
            return TEXT;
        }
        return Arrays.stream(MessageType.values())
                .filter(v -> v.value.equalsIgnoreCase(value))
                .findFirst()
                .orElse(TEXT);
    }

}

