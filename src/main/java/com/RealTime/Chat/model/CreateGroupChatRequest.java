package com.RealTime.Chat.model;

import lombok.Data;

import java.util.List;

@Data
public class CreateGroupChatRequest {
    private Long creatorId;
    private String name;
    private List<Long> members;
}
