package com.RealTime.Chat.model;

import lombok.Data;

import java.util.List;
import java.util.UUID;

@Data
public class CreateGroupChatRequest {
    private UUID creatorId;
    private String name;
    private List<UUID> members;
}
