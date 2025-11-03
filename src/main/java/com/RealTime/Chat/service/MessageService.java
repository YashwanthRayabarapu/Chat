package com.RealTime.Chat.service;

import com.RealTime.Chat.dto.ChatMessage;
import com.RealTime.Chat.entity.Message;
import com.RealTime.Chat.repository.MessageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class MessageService {

    private final MessageRepository messageRepository;

    public void saveMessage(ChatMessage messageDto) {
        Message msg = new Message();
        msg.setContent(messageDto.getContent());
        msg.setTimestamp(LocalDateTime.now());
        messageRepository.save(msg);
    }
}
