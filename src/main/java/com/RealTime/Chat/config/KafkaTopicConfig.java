package com.RealTime.Chat.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
public class KafkaTopicConfig {

    @Value("${chat-room.num-partitions}")
    private int partitions;

    @Value("${chat-room.replication-factor}")
    private int replicationFactor;

    @Bean
    public NewTopic chatRoomTopic() {
        return new NewTopic("chat-room", partitions, (short) replicationFactor);
    }
}
