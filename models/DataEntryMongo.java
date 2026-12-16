// models/DataEntryMongo.java
package models;

import java.util.Date;
import org.bson.Document;
import org.bson.types.ObjectId;

public record DataEntryMongo(ObjectId id, String fieldA, String fieldB, String fieldC,
        Date createdAt, Date updatedAt) {

    public Document toDocument() {
        var doc = new Document("_id", id).append("field_a", fieldA).append("field_b", fieldB);
        if (fieldC != null) doc.append("field_c", fieldC);
        return doc.append("created_at", createdAt).append("updated_at", updatedAt);
    }

    public static DataEntryMongo fromDocument(Document d) {
        return new DataEntryMongo(d.getObjectId("_id"), d.getString("field_a"), d.getString("field_b"),
                d.getString("field_c"), d.getDate("created_at"), d.getDate("updated_at"));
    }
}
