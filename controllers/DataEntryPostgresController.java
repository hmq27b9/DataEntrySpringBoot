// controllers/DataEntryPostgresController.java
package controllers;

import org.springframework.jdbc.core.simple.JdbcClient;
import models.DataEntryPostgres;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Component
public class DataEntryPostgresController {
    public record EntryDto(String fieldA, String fieldB, String fieldC) {
        boolean hasRequired() {
            return fieldA != null && !fieldA.isBlank() && fieldB != null && !fieldB.isBlank();
        }
    }

    private static final String COLUMNS = "id, field_a, field_b, field_c, created_at, updated_at";
    private final JdbcClient pg;

    public DataEntryPostgresController(JdbcClient pg) {
        this.pg = pg;
    }

    public ResponseEntity<Object> list() {
        try {
            var entries = pg
                    .sql("SELECT " + COLUMNS + " FROM data_entry_postgres ORDER BY created_at DESC")
                    .query((rs, n) -> map(rs))
                    .list();
            return ResponseEntity.ok(Map.of("entries", entries));
        } catch (DataAccessException e) {
            return error(500, e.getMessage());
        }
    }

    public ResponseEntity<Object> create(EntryDto dto) {
        if (!dto.hasRequired()) return error(400, "field_a and field_b are required");

        var now = LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
        var entry = new DataEntryPostgres(
                UUID.randomUUID(), dto.fieldA(), dto.fieldB(), dto.fieldC(), now, now);
        try {
            pg
                    .sql("INSERT INTO data_entry_postgres (" + COLUMNS + ") VALUES (?, ?, ?, ?, ?, ?)")
                    .params(entry.id(), entry.fieldA(), entry.fieldB(), entry.fieldC(), now, now)
                    .update();
            return ResponseEntity.status(201).body(Map.of("entry", entry));
        } catch (DataAccessException e) {
            return error(500, e.getMessage());
        }
    }

    public ResponseEntity<Object> update(UUID id, EntryDto dto) {
        if (!dto.hasRequired()) return error(400, "field_a and field_b are required");
        try {
            var row = pg
                    .sql("UPDATE data_entry_postgres SET field_a=?, field_b=?, field_c=?, "
                            + "updated_at=NOW() AT TIME ZONE 'utc' WHERE id=? RETURNING " + COLUMNS)
                    .params(dto.fieldA(), dto.fieldB(), dto.fieldC(), id)
                    .query((rs, n) -> map(rs))
                    .optional();
            return row.isPresent()
                    ? ResponseEntity.ok(Map.of("entry", row.get()))
                    : error(404, "Entry not found");
        } catch (DataAccessException e) {
            return error(500, e.getMessage());
        }
    }

    public ResponseEntity<Object> remove(UUID id) {
        try {
            pg.sql("DELETE FROM data_entry_postgres WHERE id=?").param(id).update();
            return ResponseEntity.noContent().build();
        } catch (DataAccessException e) {
            return error(500, e.getMessage());
        }
    }

    private static DataEntryPostgres map(ResultSet rs) throws SQLException {
        return new DataEntryPostgres(
                rs.getObject("id", UUID.class),
                rs.getString("field_a"),
                rs.getString("field_b"),
                rs.getString("field_c"),
                rs.getObject("created_at", LocalDateTime.class),
                rs.getObject("updated_at", LocalDateTime.class));
    }

    private static ResponseEntity<Object> error(int status, String message) {
        return ResponseEntity.status(status).body(Map.of("error", String.valueOf(message)));
    }
}
