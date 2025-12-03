package com.RealTime.Chat.entity;

import com.RealTime.Chat.model.MessageType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.GenericGenerator;
import org.hibernate.annotations.Type;
import com.vladmihalcea.hibernate.type.json.JsonType;


import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "messages")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Message {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO, generator = "uuid")
    @GenericGenerator(name = "uuid", strategy = "uuid2")
    private UUID id;

    @Column(nullable = false, unique = true, updatable = false)
    private String uuid; // for Kafka and client ordering

    @ManyToOne
    @JoinColumn(name = "chat_room_id", nullable = false)
    private ChatRoom chatRoom;

    @ManyToOne
    @JoinColumn(name = "sender_id", nullable = false)
    private User sender;

    @Column(columnDefinition = "TEXT")
    private String content;

    private MessageType type;

    private LocalDateTime timestamp;

    private LocalDateTime editedAt;

    private boolean deletedForEveryone;

    @Type(JsonType.class)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> metadata;

    @OneToMany(mappedBy = "message", cascade = CascadeType.ALL)
    private List<MessageStatus> messageStatuses;

    @OneToMany(mappedBy = "message", cascade = CascadeType.ALL)
    private List<MessageUserVisibility> userVisibility;

    private Long sequenceNumber;

    private boolean systemMessage; // added for message like "Added user, removed User"
}