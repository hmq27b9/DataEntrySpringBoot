// models/DataEntryMongoJson.java
package models;

public record DataEntryMongoJson(String id, String fieldA, String fieldB, String fieldC,
        String createdAt, String updatedAt) {

    public static DataEntryMongoJson from(DataEntryMongo m) {
        return new DataEntryMongoJson(m.id().toHexString(), m.fieldA(), m.fieldB(), m.fieldC(),
                m.createdAt().toInstant().toString(), m.updatedAt().toInstant().toString());
    }
}
