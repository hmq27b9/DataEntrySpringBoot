// viewsAndroidKotlin/app/src/main/java/com/example/dataentry/model/Entry.kt
package com.example.dataentry.model

/** One editable row. id is null until the server has stored it. */
class Entry {
    var id: String? = null
    var fieldA: String = ""
    var fieldB: String = ""
    var fieldC: String = ""
    var dirty: Boolean = false
    var saving: Boolean = false

    fun hasRequired(): Boolean = fieldA.isNotBlank() && fieldB.isNotBlank()
}
