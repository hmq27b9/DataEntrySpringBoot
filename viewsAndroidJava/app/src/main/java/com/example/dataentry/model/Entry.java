// viewsAndroidJava/app/src/main/java/com/example/dataentry/model/Entry.java
package com.example.dataentry.model;

/** One editable row. id is null until the server has stored it. */
public class Entry {
    public String id;
    public String fieldA = "";
    public String fieldB = "";
    public String fieldC = "";
    public boolean dirty;
    public boolean saving;

    public boolean hasRequired() {
        return !fieldA.trim().isEmpty() && !fieldB.trim().isEmpty();
    }
}
