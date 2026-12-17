// controllers/DataEntryMongoController.java
package controllers;

import com.mongodb.client.MongoDatabase;
import models.DataEntryMongo;
import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.ReturnDocument;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Date;
import java.util.Map;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Component
public class DataEntryMongoController {
    public record EntryDto(String fieldA, String fieldB, String fieldC) {
        boolean hasRequired() {
            return fieldA != null && !fieldA.isBlank() && fieldB != null && !fieldB.isBlank();
        }
    }

    private static final String COLLECTION_NAME = "data_entry_mongo";
    private final MongoDatabase mongo;

    public DataEntryMongoController(MongoDatabase mongo) {
        this.mongo = mongo;
    }

    public ResponseEntity<Object> list() {
        try {
            var entries = collection().find().map(DataEntryMongo::fromDocument).into(new ArrayList<>());
            return ResponseEntity.ok(Map.of("entries", entries));
        } catch (MongoException e) {
            return error(500, e.getMessage());
        }
    }

    public ResponseEntity<Object> create(EntryDto dto) {
        if (!dto.hasRequired()) return error(400, "field_a and field_b are required");

        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        var entry = new DataEntryMongo(new ObjectId().toHexString(), dto.fieldA(), dto.fieldB(), dto.fieldC(), now, now);
        try {
            collection().insertOne(entry.toDocument());
            return ResponseEntity.status(201).body(Map.of("entry", entry));
        } catch (MongoException e) {
            return error(500, e.getMessage());
        }
    }

    public ResponseEntity<Object> update(String id, EntryDto dto) {
        if (!ObjectId.isValid(id)) return error(400, "Invalid id");
        if (!dto.hasRequired()) return error(400, "field_a and field_b are required");

        var set = new Document("field_a", dto.fieldA())
                .append("field_b", dto.fieldB())
                .append("field_c", dto.fieldC())
                .append("updated_at", new Date());
        try {
            Document updated = collection().findOneAndUpdate(
                    Filters.eq("_id", new ObjectId(id)),
                    new Document("$set", set),
                    new FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER));
            return updated == null
                    ? error(404, "Entry not found")
                    : ResponseEntity.ok(Map.of("entry", DataEntryMongo.fromDocument(updated)));
        } catch (MongoException e) {
            return error(500, e.getMessage());
        }
    }

    public ResponseEntity<Object> remove(String id) {
        if (!ObjectId.isValid(id)) return error(400, "Invalid id");
        try {
            collection().deleteOne(Filters.eq("_id", new ObjectId(id)));
            return ResponseEntity.noContent().build();
        } catch (MongoException e) {
            return error(500, e.getMessage());
        }
    }

    private MongoCollection<Document> collection() {
        return mongo.getCollection(COLLECTION_NAME);
    }

    private static ResponseEntity<Object> error(int status, String message) {
        return ResponseEntity.status(status).body(Map.of("error", String.valueOf(message)));
    }
}
