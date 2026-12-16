// models/EntryDto.java
package models;

public record EntryDto(String fieldA, String fieldB, String fieldC) {
    public boolean hasRequired() {
        return fieldA != null && !fieldA.isBlank() && fieldB != null && !fieldB.isBlank();
    }
}
