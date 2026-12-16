package com.campusmesh.messaging;

import com.campusmesh.config.KafkaConfig;
import com.campusmesh.repository.ProcessedEventRepository;
import com.campusmesh.repository.UserRepository;
import com.campusmesh.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.mockito.Mockito.*;

class KafkaDeliveryTest {
    private final ProcessedEventRepository processed=mock(ProcessedEventRepository.class);
    private final UserRepository users=mock(UserRepository.class);
    private final NotificationService inbox=mock(NotificationService.class);
    private final KafkaConfig config=new KafkaConfig();
    private final KafkaNotificationConsumer consumer=new KafkaNotificationConsumer(config.objectMapper(),users,inbox,processed);

    @Test
    void replayDoesNotDuplicateInboxEntries() throws Exception {
        var event=new BookingEvent("BOOKING_APPROVED",7L,"owner",5L);
        when(processed.markProcessed(event.eventId())).thenReturn(true,false);
        when(users.findIdByUsername("owner")).thenReturn(4L);
        String json=config.objectMapper().writeValueAsString(event);
        consumer.consume(json);
        consumer.consume(json);
        verify(inbox,times(1)).createNotification(4L,"booking approved (resource 5)","BOOKING_APPROVED");
    }

    @Test
    void createdNotificationNeverCreatesAnotherNotification() throws Exception {
        var event=new BookingEvent("NOTIFICATION_CREATED",null,"owner",null);
        when(processed.markProcessed(event.eventId())).thenReturn(true);
        consumer.consume(config.objectMapper().writeValueAsString(event));
        verifyNoInteractions(users,inbox);
    }

    @Test
    @SuppressWarnings("unchecked")
    void sendFailureLeavesOutboxPendingUntilAcknowledged(){
        var db=mock(JdbcTemplate.class);
        KafkaTemplate<String,String> kafka=mock(KafkaTemplate.class);
        var service=new KafkaProducerService(kafka,config.objectMapper(),db,consumer);
        service.enabled=true;
        var id=java.util.UUID.randomUUID();
        when(db.queryForList(anyString())).thenReturn(List.of(Map.of("event_id",id,"payload","body")));
        when(kafka.send("campusmesh-events",id.toString(),"body"))
            .thenReturn(CompletableFuture.failedFuture(new RuntimeException()),CompletableFuture.completedFuture(null));
        service.publish();
        verify(db,never()).update(anyString(),eq(id));
        service.publish();
        verify(db).update(contains("sent_at=current_timestamp"),eq(id));
    }
}
