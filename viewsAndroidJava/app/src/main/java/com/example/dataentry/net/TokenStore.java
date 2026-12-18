// viewsAndroidJava/app/src/main/java/com/example/dataentry/net/TokenStore.java
package com.example.dataentry.net;

import android.content.Context;
import android.content.SharedPreferences;

/** Keeps the JWT in app-private storage (the Android counterpart of localStorage "token"). */
public final class TokenStore {
    private static final String PREFS = "auth";
    private static final String KEY = "token";

    private TokenStore() {}

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static String get(Context ctx) {
        return prefs(ctx).getString(KEY, null);
    }

    public static void set(Context ctx, String token) {
        prefs(ctx).edit().putString(KEY, token).apply();
    }

    public static void clear(Context ctx) {
        prefs(ctx).edit().remove(KEY).apply();
    }
}
