// viewsAndroidJava/app/src/main/java/com/example/dataentry/ui/BaseActivity.java
package com.example.dataentry.ui;

import android.content.Intent;
import android.view.Menu;
import android.view.MenuItem;
import androidx.appcompat.app.AppCompatActivity;
import com.example.dataentry.R;
import com.example.dataentry.model.DataSource;
import com.example.dataentry.net.ApiClient;
import com.example.dataentry.net.TokenStore;

/** Shared overflow menu: the Android version of the web header component. */
public abstract class BaseActivity extends AppCompatActivity {

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_dashboard) {
            open(DashboardActivity.class, null);
        } else if (id == R.id.action_mongo) {
            open(DataEntryActivity.class, DataSource.MONGO);
        } else if (id == R.id.action_postgres) {
            open(DataEntryActivity.class, DataSource.POSTGRES);
        } else if (id == R.id.action_logout) {
            logout();
        } else {
            return super.onOptionsItemSelected(item);
        }
        return true;
    }

    private void open(Class<?> target, DataSource source) {
        String key = target.getSimpleName() + (source == null ? "" : ":" + source.name());
        if (key.equals(screenKey())) return; // already on this screen

        Intent intent = new Intent(this, target);
        if (source != null) intent.putExtra(DataEntryActivity.EXTRA_SOURCE, source.name());
        startActivity(intent);
        finish(); // menu switches screens instead of stacking them
    }

    /** Identifies the current screen so the menu can ignore taps on it. */
    protected String screenKey() {
        return getClass().getSimpleName();
    }

    protected void logout() {
        ApiClient.logout(this, new ApiClient.Callback<Void>() {
            @Override public void onSuccess(Void r) { goToLogin(); }
            @Override public void onError(ApiClient.ApiException e) { goToLogin(); }
        });
    }

    protected void goToLogin() {
        TokenStore.clear(this);
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}