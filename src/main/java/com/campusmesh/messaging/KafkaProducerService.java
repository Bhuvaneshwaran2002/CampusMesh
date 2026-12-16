package com.campusmesh.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@org.springframework.scheduling.annotation.EnableScheduling
public class KafkaProducerService {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public KafkaProducerService(
            KafkaTemplate<String, String> kafkaTemplate,
            ObjectMapper objectMapper, org.springframework.jdbc.core.JdbcTemplate db, KafkaNotificationConsumer consumer) {

        this.db=db; this.consumer=consumer;
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;

    }

    private final org.springframework.jdbc.core.JdbcTemplate db;
    private final KafkaNotificationConsumer consumer;
    @org.springframework.beans.factory.annotation.Value("${app.events.publish:true}") boolean enabled;
    @org.springframework.beans.factory.annotation.Value("${app.events.outbox-enabled:true}")
    private boolean outboxEnabled = true;

    @org.springframework.scheduling.annotation.Scheduled(fixedDelayString="${app.events.interval:5000}",initialDelay=5000)
    public void publish(){
        if(!enabled) return;
        for(var row: db.queryForList("select event_id,payload from booking_outbox where sent_at is null order by created_at limit 25")){
            try {
                kafkaTemplate.send("campusmesh-events",row.get("event_id").toString(),row.get("payload").toString()).get(5,java.util.concurrent.TimeUnit.SECONDS);
                db.update("update booking_outbox set sent_at=current_timestamp where event_id=?",row.get("event_id"));
            } catch(InterruptedException ex){Thread.currentThread().interrupt();return;}
            catch(Exception ex){org.slf4j.LoggerFactory.getLogger(getClass()).warn("Booking event pending retry");return;}
        }
    }
    public void resourceChanged(long id,String action){
        var recipients=db.queryForList("""
            select username from users where active and (role='ADMIN' or username in
              (select requester_name from booking_requests where resource_id=? and end_at>localtimestamp
                and status in ('PENDING','APPROVED','CONFIRMED')
               union select requester_name from resource_requests where resource_id=? and status in ('PENDING','APPROVED')))
            """,String.class,id,id);
        for(String name:recipients) sendBookingEvent(new BookingEvent(action,null,name,id));
    }
    @org.springframework.transaction.annotation.Transactional
    public void sendBookingEvent(BookingEvent event) {
        try {
            String json = objectMapper.writeValueAsString(event);

            if (outboxEnabled) {
                db.update("insert into booking_outbox(event_id,payload) values (?,?)",event.eventId(),json);
            }
            // The inbox is delivered in the caller's transaction even without Kafka.
            consumer.consume(json);

        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException(
                    "Could not serialize booking event",
                    exception
            );
        }
    }
}
