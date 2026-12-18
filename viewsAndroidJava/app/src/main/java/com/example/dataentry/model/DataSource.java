// viewsAndroidJava/app/src/main/java/com/example/dataentry/model/DataSource.java
package com.example.dataentry.model;

/** The two backends exposed by the Spring Boot server. */
public enum DataSource {
    MONGO("/api/data-entry-mongo", "MongoDB"),
    POSTGRES("/api/data-entry-postgres", "Postgres");

    public final String apiPath;
    public final String title;

    DataSource(String apiPath, String title) {
        this.apiPath = apiPath;
        this.title = title;
    }
}
