// viewsAndroidJava/app/src/main/java/com/example/dataentry/net/ApiClient.java
package com.example.dataentry.net;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import com.example.dataentry.BuildConfig;
import com.example.dataentry.model.DataSource;
import com.example.dataentry.model.Entry;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Talks to the Spring Boot REST API. All public methods are async and call back on the main thread. */
public final class ApiClient {
    private static final ExecutorService IO = Executors.newFixedThreadPool(4);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private ApiClient() {}

    public interface Callback<T> {
        void onSuccess(T result);
        void onError(ApiException error);
    }

    public static class ApiException extends Exception {
        public final int status; // 0 = network problem

        public ApiException(int status, String message) {
            super(message);
            this.status = status;
        }

        public boolean isUnauthorized() {
            return status == 401 || status == 403;
        }
    }

    private static final class Response {
        final int status;
        final String body;

        Response(int status, String body) {
            this.status = status;
            this.body = body;
        }
    }

    private static <T> void async(Callable<T> job, Callback<T> cb) {
        IO.execute(() -> {
            try {
                T result = job.call();
                MAIN.post(() -> cb.onSuccess(result));
            } catch (ApiException e) {
                MAIN.post(() -> cb.onError(e));
            } catch (Exception e) {
                MAIN.post(() -> cb.onError(new ApiException(0, String.valueOf(e.getMessage()))));
            }
        });
    }

    // ---------- auth ----------

    /** Returns the JWT; the caller stores it in TokenStore. */
    public static void login(String email, String password, Callback<JSONObject> cb) {
        async(() -> {
            JSONObject body = new JSONObject().put("email", email).put("password", password);
            Response r = request(null, "POST", "/api/auth/login", body);
            JSONObject json = parse(r);
            if (r.status != 200 || !json.has("token")) {
                throw new ApiException(r.status, json.optString("error", "Login failed"));
            }
            return json;
        }, cb);
    }

    public static void me(Context ctx, Callback<JSONObject> cb) {
        String token = TokenStore.get(ctx);
        async(() -> {
            Response r = request(token, "GET", "/api/auth/me", null);
            if (r.status != 200) throw new ApiException(r.status, "Not signed in");
            return parse(r).getJSONObject("user");
        }, cb);
    }

    public static void logout(Context ctx, Callback<Void> cb) {
        String token = TokenStore.get(ctx);
        async(() -> {
            try {
                request(token, "POST", "/api/auth/logout", null);
            } catch (ApiException ignored) {
                // still clear the token locally
            }
            return null;
        }, cb);
    }

    // ---------- data entry ----------

    public static void list(Context ctx, DataSource src, Callback<List<Entry>> cb) {
        String token = TokenStore.get(ctx);
        async(() -> {
            Response r = request(token, "GET", src.apiPath, null);
            if (r.status != 200) throw new ApiException(r.status, "Failed to load");
            JSONArray arr = parse(r).getJSONArray("entries");
            List<Entry> out = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) out.add(toEntry(arr.getJSONObject(i)));
            return out;
        }, cb);
    }

    /** Creates (id == null) or updates the entry; returns the stored id. */
    public static void save(Context ctx, DataSource src, String id, String a, String b, String c,
            Callback<String> cb) {
        String token = TokenStore.get(ctx);
        async(() -> {
            JSONObject body = new JSONObject()
                    .put("fieldA", a)
                    .put("fieldB", b)
                    .put("fieldC", (c == null || c.isEmpty()) ? JSONObject.NULL : c);
            Response r = id == null
                    ? request(token, "POST", src.apiPath, body)
                    : request(token, "PUT", src.apiPath + "/" + id, body);
            if (r.status != 200 && r.status != 201) throw new ApiException(r.status, "Save failed");
            return parse(r).getJSONObject("entry").getString("id");
        }, cb);
    }

    public static void delete(Context ctx, DataSource src, String id, Callback<Void> cb) {
        String token = TokenStore.get(ctx);
        async(() -> {
            Response r = request(token, "DELETE", src.apiPath + "/" + id, null);
            if (r.status < 200 || r.status >= 300) throw new ApiException(r.status, "Delete failed");
            return null;
        }, cb);
    }

    // ---------- plumbing ----------

    private static Entry toEntry(JSONObject o) {
        Entry e = new Entry();
        e.id = o.optString("id", null);
        e.fieldA = o.isNull("fieldA") ? "" : o.optString("fieldA", "");
        e.fieldB = o.isNull("fieldB") ? "" : o.optString("fieldB", "");
        e.fieldC = o.isNull("fieldC") ? "" : o.optString("fieldC", "");
        return e;
    }

    private static JSONObject parse(Response r) throws JSONException {
        return (r.body == null || r.body.isEmpty()) ? new JSONObject() : new JSONObject(r.body);
    }

    private static Response request(String token, String method, String path, JSONObject body)
            throws ApiException {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(BuildConfig.API_BASE_URL + path).openConnection();
            conn.setRequestMethod(method);
            conn.setConnectTimeout(10_000);
            conn.setReadTimeout(15_000);
            conn.setRequestProperty("Accept", "application/json");
            if (token != null) conn.setRequestProperty("Authorization", "Bearer " + token);
            if (body != null) {
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json");
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(body.toString().getBytes(StandardCharsets.UTF_8));
                }
            }
            int status = conn.getResponseCode();
            InputStream is = status >= 400 ? conn.getErrorStream() : conn.getInputStream();
            return new Response(status, is == null ? "" : readAll(is));
        } catch (IOException e) {
            throw new ApiException(0, "Network error: " + e.getMessage());
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static String readAll(InputStream is) throws IOException {
        try (InputStream in = is; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return out.toString("UTF-8");
        }
    }
}
