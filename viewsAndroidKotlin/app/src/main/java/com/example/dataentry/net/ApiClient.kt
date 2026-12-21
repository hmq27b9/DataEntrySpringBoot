// viewsAndroidKotlin/app/src/main/java/com/example/dataentry/net/ApiClient.kt
package com.example.dataentry.net

import android.content.Context
import com.example.dataentry.BuildConfig
import com.example.dataentry.model.DataSource
import com.example.dataentry.model.Entry
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** Thrown for any failed call. status 0 means a network problem. */
class ApiException(val status: Int, message: String) : Exception(message) {
    val isUnauthorized: Boolean get() = status == 401 || status == 403
}

/**
 * Talks to the Spring Boot REST API. Every function is a suspend function that runs its blocking
 * HTTP work on Dispatchers.IO and throws ApiException on failure.
 */
object ApiClient {
    private class Response(val status: Int, val body: String)

    // ---------- auth ----------

    /** Returns the login JSON (contains "token"); the caller stores it in TokenStore. */
    suspend fun login(email: String, password: String): JSONObject = withContext(Dispatchers.IO) {
        val body = JSONObject().put("email", email).put("password", password)
        val r = request(null, "POST", "/api/auth/login", body)
        val json = parse(r)
        if (r.status != 200 || !json.has("token")) {
            throw ApiException(r.status, json.optString("error", "Login failed"))
        }
        json
    }

    suspend fun me(ctx: Context): JSONObject {
        val token = TokenStore.get(ctx)
        return withContext(Dispatchers.IO) {
            val r = request(token, "GET", "/api/auth/me", null)
            if (r.status != 200) throw ApiException(r.status, "Not signed in")
            parse(r).getJSONObject("user")
        }
    }

    suspend fun logout(ctx: Context) {
        val token = TokenStore.get(ctx)
        withContext(Dispatchers.IO) {
            try {
                request(token, "POST", "/api/auth/logout", null)
            } catch (_: ApiException) {
                // still clear the token locally
            }
        }
    }

    // ---------- data entry ----------

    suspend fun list(ctx: Context, src: DataSource): List<Entry> {
        val token = TokenStore.get(ctx)
        return withContext(Dispatchers.IO) {
            val r = request(token, "GET", src.apiPath, null)
            if (r.status != 200) throw ApiException(r.status, "Failed to load")
            val arr = parse(r).getJSONArray("entries")
            List(arr.length()) { toEntry(arr.getJSONObject(it)) }
        }
    }

    /** Creates (id == null) or updates the entry; returns the stored id. */
    suspend fun save(
        ctx: Context,
        src: DataSource,
        id: String?,
        a: String,
        b: String,
        c: String,
    ): String {
        val token = TokenStore.get(ctx)
        return withContext(Dispatchers.IO) {
            val body = JSONObject()
                .put("fieldA", a)
                .put("fieldB", b)
                .put("fieldC", if (c.isEmpty()) JSONObject.NULL else c)
            val r = if (id == null) request(token, "POST", src.apiPath, body)
            else request(token, "PUT", "${src.apiPath}/$id", body)
            if (r.status != 200 && r.status != 201) throw ApiException(r.status, "Save failed")
            parse(r).getJSONObject("entry").getString("id")
        }
    }

    suspend fun delete(ctx: Context, src: DataSource, id: String) {
        val token = TokenStore.get(ctx)
        withContext(Dispatchers.IO) {
            val r = request(token, "DELETE", "${src.apiPath}/$id", null)
            if (r.status !in 200..299) throw ApiException(r.status, "Delete failed")
        }
    }

    // ---------- plumbing ----------

    private fun toEntry(o: JSONObject): Entry = Entry().apply {
        id = if (o.isNull("id")) null else o.optString("id")
        fieldA = if (o.isNull("fieldA")) "" else o.optString("fieldA", "")
        fieldB = if (o.isNull("fieldB")) "" else o.optString("fieldB", "")
        fieldC = if (o.isNull("fieldC")) "" else o.optString("fieldC", "")
    }

    private fun parse(r: Response): JSONObject =
        if (r.body.isEmpty()) JSONObject() else JSONObject(r.body)

    private fun request(token: String?, method: String, path: String, body: JSONObject?): Response {
        var conn: HttpURLConnection? = null
        try {
            conn = URL(BuildConfig.API_BASE_URL + path).openConnection() as HttpURLConnection
            conn.requestMethod = method
            conn.connectTimeout = 10_000
            conn.readTimeout = 15_000
            conn.setRequestProperty("Accept", "application/json")
            if (token != null) conn.setRequestProperty("Authorization", "Bearer $token")
            if (body != null) {
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
            val status = conn.responseCode
            val stream = if (status >= 400) conn.errorStream else conn.inputStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            return Response(status, text)
        } catch (e: IOException) {
            throw ApiException(0, "Network error: ${e.message}")
        } finally {
            conn?.disconnect()
        }
    }
}
