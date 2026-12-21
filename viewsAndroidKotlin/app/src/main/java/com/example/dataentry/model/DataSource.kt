// viewsAndroidKotlin/app/src/main/java/com/example/dataentry/model/DataSource.kt
package com.example.dataentry.model

/** The two backends exposed by the Spring Boot server. */
enum class DataSource(val apiPath: String, val title: String) {
    MONGO("/api/data-entry-mongo", "MongoDB"),
    POSTGRES("/api/data-entry-postgres", "Postgres"),
}
