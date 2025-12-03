package com.RealTime.Chat.service;

import com.RealTime.Chat.dto.ChatMessage;
import com.RealTime.Chat.entity.Message;
import com.RealTime.Chat.model.MessageType;
import com.RealTime.Chat.repository.ChatRoomRepository;
import com.RealTime.Chat.repository.MessageRepository;
import com.RealTime.Chat.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class MessageService {

    private final MessageRepository messageRepository;
    private final ChatRoomRepository chatRoomRepository;
    private final UserRepository userRepository;

    public Message storeIncomingMessage(ChatMessage dto, long kafkaOffSet) {
        Message msg = new Message();
        msg.setUuid(dto.getUuid());
        msg.setSequenceNumber(kafkaOffSet);  // ORDERING
        msg.setContent(dto.getContent());
        msg.setType(MessageType.of(dto.getType()));
        msg.setTimestamp(LocalDateTime.now());
        msg.setMetadata(dto.getMetadata());

        msg.setChatRoom(chatRoomRepository.getReferenceById(dto.getChatRoomId()));
        msg.setSender(userRepository.getReferenceById(dto.getSenderId()));

        return messageRepository.save(msg);
    }
}
