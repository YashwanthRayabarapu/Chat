package com.RealTime.Chat.dto;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MessageStatusDTO {
    private Long id;
    private Long messageId;
    private Long userId;
    private LocalDateTime messageDeliveryStatus;
    private LocalDateTime readAt;
}
