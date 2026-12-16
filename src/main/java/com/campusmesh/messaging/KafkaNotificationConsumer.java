package com.campusmesh.messaging;

import com.campusmesh.repository.UserRepository;
import com.campusmesh.repository.ProcessedEventRepository;
import com.campusmesh.service.NotificationService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Converts booking-domain Kafka events into persisted user notifications. */
@Service
public class KafkaNotificationConsumer {
    private static final Logger log = LoggerFactory.getLogger(KafkaNotificationConsumer.class);

    private final ObjectMapper objectMapper;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final ProcessedEventRepository processedEventRepository;

    public KafkaNotificationConsumer(ObjectMapper objectMapper, UserRepository userRepository,
                                     NotificationService notificationService,
                                     ProcessedEventRepository processedEventRepository) {
        this.objectMapper = objectMapper;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.processedEventRepository = processedEventRepository;
    }

    @KafkaListener(topics = "campusmesh-events", groupId = "campusmesh-notifications")
    @Transactional
    public void consume(String payload) {
        try {
            BookingEvent event = objectMapper.readValue(payload, BookingEvent.class);
            if (event.eventId() == null || event.eventType() == null) {
                log.warn("Ignoring booking event without eventType");
                return;
            }
            if (!processedEventRepository.markProcessed(event.eventId())) {
                log.debug("Ignoring duplicate booking event {}", event.eventId());
                return;
            }
            if ("NOTIFICATION_CREATED".equals(event.eventType())) return;
            Long userId = event.userId();
            if (userId == null && event.username() != null) {
                userId = userRepository.findIdByUsername(event.username());
            }
            if (userId != null) {
                notificationService.createNotification(userId,
                        event.eventType().toLowerCase(java.util.Locale.ROOT).replace('_', ' ') +
                                " (resource " + event.resourceId() + ")", event.eventType());
            } else {
                log.warn("Ignoring booking event {} because no user id could be resolved", event.eventType());
            }
        } catch (JsonProcessingException ignored) {
            log.warn("Ignoring non-CampusMesh Kafka event payload");
        }
    }
}
