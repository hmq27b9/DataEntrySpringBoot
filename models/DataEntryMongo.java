// models/DataEntryMongo.java
package models;

import java.time.Instant;
import java.util.Date;
import org.bson.Document;
import org.bson.types.ObjectId;

public record DataEntryMongo(String id, String fieldA, String fieldB, String fieldC,
        Instant createdAt, Instant updatedAt) {

    public Document toDocument() {
        var doc = new Document("_id", new ObjectId(id)).append("field_a", fieldA).append("field_b", fieldB);
        if (fieldC != null) doc.append("field_c", fieldC);
        return doc.append("created_at", Date.from(createdAt)).append("updated_at", Date.from(updatedAt));
    }

    public static DataEntryMongo fromDocument(Document d) {
        return new DataEntryMongo(d.getObjectId("_id").toHexString(), d.getString("field_a"),
                d.getString("field_b"), d.getString("field_c"),
                d.getDate("created_at").toInstant(), d.getDate("updated_at").toInstant());
    }
}
