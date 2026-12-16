package com.campusmesh;

import com.campusmesh.messaging.BookingEvent;
import com.campusmesh.messaging.KafkaProducerService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.cache.support.NoOpCacheManager;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ActiveProfiles("demo")
@SpringBootTest(properties = {
        "spring.sql.init.mode=never", "DB_URL=jdbc:postgresql://localhost/unused",
        "DB_USERNAME=unused", "DB_PASSWORD=unused", "JWT_SECRET=demo-profile-test-only-32-byte-key",
        "CORS_ALLOWED_ORIGIN=https://ui.example.org"
})
class DemoProfileTest {
    @MockitoBean JdbcTemplate db;
    @MockitoBean PlatformTransactionManager transactions;

    @Test
    void demoDeliversInboxWithoutCacheBrokerOrOutbox(
            @Autowired CacheManager cache, @Autowired KafkaListenerEndpointRegistry listeners,
            @Autowired KafkaProducerService events) {
        assertThat(cache).isInstanceOf(NoOpCacheManager.class);
        assertThat(listeners.getListenerContainers()).isNotEmpty()
                .allMatch(listener -> !listener.isRunning());
        when(db.update(startsWith("INSERT INTO processed_events"), any(java.util.UUID.class)))
                .thenReturn(1);
        events.sendBookingEvent(new BookingEvent("BOOKING_APPROVED", 1L, 7L, "student", 5L, "APPROVED"));
        verify(db).update(contains("INSERT INTO notifications"), eq(7L), anyString(), eq("BOOKING_APPROVED"));
        verify(db, never()).update(contains("booking_outbox"), any(Object[].class));
    }
}
