package com.RealTime.Chat.entity;

import com.RealTime.Chat.model.MessageType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "messages")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Message {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(unique = true, updatable = false, length = 64)
    private String uuid;

    @ManyToOne
    @JoinColumn(name = "chat_room_id", nullable = false)
    private ChatRoom chatRoom;

    @ManyToOne
    @JoinColumn(name = "sender_id", nullable = false)
    private User sender;

    @Column(columnDefinition = "TEXT")
    private String content;

    @Enumerated(EnumType.STRING)
    private MessageType type;

    @Column(name = "created_at")
    private LocalDateTime timestamp;

    private LocalDateTime editedAt;

    private boolean deletedForEveryone;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> metadata;

    @OneToMany(mappedBy = "message", cascade = CascadeType.ALL)
    private List<MessageStatus> messageStatuses;

    @OneToMany(mappedBy = "message", cascade = CascadeType.ALL)
    private List<MessageUserVisibility> userVisibility;

    @Column(name = "sequence_number", nullable = false)
    private long sequenceNumber;

    private boolean systemMessage; // added for message like "Added user, removed User"
}