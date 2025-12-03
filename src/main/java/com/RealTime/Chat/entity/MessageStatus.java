package com.RealTime.Chat.entity;

import com.RealTime.Chat.model.MessageState;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Table(name = "message_status", uniqueConstraints = @UniqueConstraint(columnNames = {"message_id", "user_id"}))
@Entity
@NoArgsConstructor
@AllArgsConstructor
public class MessageStatus {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "message_id", nullable = false)
    private Message message;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    private LocalDateTime deliveredAt;

    @Enumerated(EnumType.STRING)
    private MessageState state;

    private LocalDateTime readAt;
}
