// viewsAndroidJava/app/src/main/java/com/example/dataentry/ui/LoginActivity.java
package com.example.dataentry.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.example.dataentry.R;
import com.example.dataentry.net.ApiClient;
import com.example.dataentry.net.TokenStore;
import org.json.JSONObject;

public class LoginActivity extends AppCompatActivity {
    private EditText emailInput;
    private EditText passwordInput;
    private TextView errorView;
    private Button loginBtn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Already signed in? The dashboard will bounce back here if the token has expired.
        if (TokenStore.get(this) != null) {
            startDashboard();
            return;
        }

        setContentView(R.layout.activity_login);
        emailInput = findViewById(R.id.emailInput);
        passwordInput = findViewById(R.id.passwordInput);
        errorView = findViewById(R.id.loginError);
        loginBtn = findViewById(R.id.loginBtn);

        loginBtn.setOnClickListener(v -> submit());
        passwordInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submit();
                return true;
            }
            return false;
        });
    }

    private void submit() {
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString();
        if (email.isEmpty() || password.isEmpty()) {
            showError("Email and password required");
            return;
        }

        errorView.setVisibility(TextView.GONE);
        loginBtn.setEnabled(false);
        loginBtn.setText("...");

        ApiClient.login(email, password, new ApiClient.Callback<JSONObject>() {
            @Override
            public void onSuccess(JSONObject json) {
                TokenStore.set(LoginActivity.this, json.optString("token"));
                startDashboard();
            }

            @Override
            public void onError(ApiClient.ApiException e) {
                showError(e.getMessage());
                loginBtn.setEnabled(true);
                loginBtn.setText(R.string.continue_label);
            }
        });
    }

    private void showError(String msg) {
        errorView.setText(msg);
        errorView.setVisibility(TextView.VISIBLE);
    }

    private void startDashboard() {
        startActivity(new Intent(this, DashboardActivity.class));
        finish();
    }
}
