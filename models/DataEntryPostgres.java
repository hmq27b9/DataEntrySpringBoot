// models/DataEntryPostgres.java
package models;

import java.time.LocalDateTime;
import java.util.UUID;

public record DataEntryPostgres(UUID id, String fieldA, String fieldB, String fieldC,
        LocalDateTime createdAt, LocalDateTime updatedAt) {}
