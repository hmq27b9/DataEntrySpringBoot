// viewsAndroidJava/app/src/main/java/com/example/dataentry/ui/DashboardActivity.java
package com.example.dataentry.ui;

import android.os.Bundle;
import android.widget.TextView;
import com.example.dataentry.R;
import com.example.dataentry.net.ApiClient;
import org.json.JSONObject;

public class DashboardActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);
        setTitle(R.string.dashboard);

        TextView username = findViewById(R.id.username);
        TextView email = findViewById(R.id.email);

        ApiClient.me(this, new ApiClient.Callback<JSONObject>() {
            @Override
            public void onSuccess(JSONObject user) {
                username.setText(user.optString("username"));
                email.setText(user.optString("email"));
            }

            @Override
            public void onError(ApiClient.ApiException e) {
                if (e.isUnauthorized()) goToLogin();
                else email.setText(e.getMessage());
            }
        });
    }
}
