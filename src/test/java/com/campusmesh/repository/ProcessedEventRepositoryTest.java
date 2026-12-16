package com.campusmesh.repository;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

class ProcessedEventRepositoryTest {

    @Test
    void duplicateDeliveryIsIgnoredWithoutAConstraintException() {
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        ProcessedEventRepository repository = new ProcessedEventRepository(jdbcTemplate);
        UUID eventId = UUID.randomUUID();
        when(jdbcTemplate.update(contains("ON CONFLICT DO NOTHING"), eq(eventId)))
                .thenReturn(1, 0);

        assertTrue(repository.markProcessed(eventId));
        assertFalse(repository.markProcessed(eventId));
    }
}
