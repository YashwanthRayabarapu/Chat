package com.RealTime.Chat.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MessageUserVisibilityDTO {
    private Long id;
    private Long messageId;
    private Long userId;
    private LocalDateTime deletedAt;
}