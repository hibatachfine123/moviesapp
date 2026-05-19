package com.example.moviesapp_hiba_part2;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginActivity extends AppCompatActivity {
    private FirebaseAuth mAuth;
    private EditText etEmail, etPassword;
    private Button btnLogin;
    private TextView tvCountdown;
    private CountDownTimer blockTimer;
    private ApiService apiService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        mAuth = FirebaseAuth.getInstance();
        apiService = RetrofitClient.getClient().create(ApiService.class);
        
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        tvCountdown = findViewById(R.id.tvCountdown);

        // La redirection automatique a été supprimée pour forcer l'affichage
        // de la page de connexion après la vérification de l'âge.
        /*
        if (mAuth.getCurrentUser() != null) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
        }
        */

        btnLogin.setOnClickListener(v -> {
            String email = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString().trim();

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            // 1. Check Backend Block
            apiService.checkBlockStatus(email).enqueue(new Callback<ResponseBody>() {
                @Override
                public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                    if (response.code() == 403) { // Assume 403 means blocked by backend
                        Toast.makeText(LoginActivity.this, "Blocked by backend security", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    
                    // 2. Check Firebase Block
                    FirebaseManager.getInstance().checkLoginBlock(email, new FirebaseManager.LoginBlockListener() {
                        @Override
                        public void onBlocked(long blockUntil) {
                            startBlockCountdown(blockUntil);
                        }

                        @Override
                        public void onNotBlocked() {
                            performLogin(email, password);
                        }
                    });
                }

                @Override
                public void onFailure(Call<ResponseBody> call, Throwable t) {
                    // If backend is down, we still check Firebase for local safety
                    FirebaseManager.getInstance().checkLoginBlock(email, new FirebaseManager.LoginBlockListener() {
                        @Override
                        public void onBlocked(long blockUntil) {
                            startBlockCountdown(blockUntil);
                        }

                        @Override
                        public void onNotBlocked() {
                            performLogin(email, password);
                        }
                    });
                }
            });
        });

        findViewById(R.id.tvGoToSignup).setOnClickListener(v -> {
            startActivity(new Intent(this, SignupActivity.class));
        });
    }

    private void performLogin(String email, String password) {
        mAuth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener(this, task -> {
                if (task.isSuccessful()) {
                    String uid = mAuth.getCurrentUser().getUid();
                    
                    // Update Firebase
                    FirebaseManager.getInstance().recordLoginAttempt(email, true, null);
                    
                    // Update Backend Session
                    Map<String, String> sessionData = new HashMap<>();
                    sessionData.put("userId", uid);
                    sessionData.put("email", email);
                    apiService.syncUserSession(sessionData).enqueue(new Callback<ResponseBody>() {
                        @Override
                        public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                            Log.d("Backend", "Session synced");
                        }
                        @Override
                        public void onFailure(Call<ResponseBody> call, Throwable t) {
                            Log.e("Backend", "Session sync failed", t);
                        }
                    });

                    startActivity(new Intent(LoginActivity.this, MainActivity.class));
                    finish();
                } else {
                    // Record Failure in Firebase
                    FirebaseManager.getInstance().recordLoginAttempt(email, false, (failedAttempts, blockUntil) -> {
                        runOnUiThread(() -> {
                            if (blockUntil > 0) {
                                Toast.makeText(LoginActivity.this, "Account blocked for 5 minutes", Toast.LENGTH_SHORT).show();
                                startBlockCountdown(blockUntil);
                            } else if (failedAttempts == 1) {
                                Toast.makeText(LoginActivity.this, "Wrong password. 2 attempts remaining", Toast.LENGTH_SHORT).show();
                            } else if (failedAttempts == 2) {
                                Toast.makeText(LoginActivity.this, "Wrong password. 1 attempt remaining", Toast.LENGTH_SHORT).show();
                            } else {
                                Toast.makeText(LoginActivity.this, "Authentication failed.", Toast.LENGTH_SHORT).show();
                            }
                        });
                    });

                    // Record Failure in Backend
                    Map<String, String> failedData = new HashMap<>();
                    failedData.put("email", email);
                    apiService.reportFailedAttempt(failedData).enqueue(new Callback<ResponseBody>() {
                        @Override
                        public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                            Log.d("Backend", "Failed attempt reported");
                        }
                        @Override
                        public void onFailure(Call<ResponseBody> call, Throwable t) {
                            Log.e("Backend", "Failed to report attempt", t);
                        }
                    });
                }
            });
    }

    private void startBlockCountdown(long blockUntil) {
        long millisInFuture = blockUntil - System.currentTimeMillis();
        if (millisInFuture <= 0) {
            btnLogin.setEnabled(true);
            tvCountdown.setVisibility(View.GONE);
            return;
        }

        btnLogin.setEnabled(false);
        tvCountdown.setVisibility(View.VISIBLE);

        if (blockTimer != null) {
            blockTimer.cancel();
        }

        blockTimer = new CountDownTimer(millisInFuture, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                int minutes = (int) (millisUntilFinished / 1000) / 60;
                int seconds = (int) (millisUntilFinished / 1000) % 60;
                String timeLeft = String.format(Locale.getDefault(), "Try again in %d:%02d", minutes, seconds);
                tvCountdown.setText(timeLeft);
            }

            @Override
            public void onFinish() {
                btnLogin.setEnabled(true);
                tvCountdown.setVisibility(View.GONE);
            }
        }.start();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (blockTimer != null) {
            blockTimer.cancel();
        }
    }
}
