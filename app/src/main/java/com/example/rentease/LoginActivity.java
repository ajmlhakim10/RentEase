package com.example.rentease;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.util.Patterns;
import android.view.View;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Source;

public class LoginActivity extends AppCompatActivity {

    private TextInputEditText etEmail, etPassword;

    private TextInputLayout layoutEmail, layoutPassword;

    private MaterialButton btnLogin;
    private TextView btnBack, tvRegister, tvForgotPassword;
    private ProgressBar progressBar;

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);

        setContentView(R.layout.activity_login);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main), (v, insets) -> {

                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    v.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom
                    );

                    return insets;
                });

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);

        layoutEmail = findViewById(R.id.layoutEmail);
        layoutPassword = findViewById(R.id.layoutPassword);

        btnLogin = findViewById(R.id.btnLogin);
        btnBack = findViewById(R.id.btnBack);

        tvRegister = findViewById(R.id.tvRegister);

        tvForgotPassword =
                findViewById(R.id.tvForgotPassword);

        progressBar = findViewById(R.id.progressBar);

        btnBack.setOnClickListener(v -> finish());

        tvRegister.setOnClickListener(v -> {

            Intent intent = new Intent(
                    LoginActivity.this,
                    RegisterActivity.class
            );

            startActivity(intent);
        });

        btnLogin.setOnClickListener(v -> loginUser());

        tvForgotPassword.setOnClickListener(v ->
                showForgotPasswordDialog()
        );
    }

    private void loginUser() {

        String email = etEmail.getText() == null
                ? "" : etEmail.getText().toString().trim();

        String password = etPassword.getText() == null
                ? "" : etPassword.getText().toString();

        layoutEmail.setError(null);
        layoutPassword.setError(null);

        if (email.isEmpty()) {

            layoutEmail.setError("Email address is required");
            etEmail.requestFocus();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {

            layoutEmail.setError(
                    "Please enter a valid email address"
            );

            etEmail.requestFocus();
            return;
        }

        if (password.isEmpty()) {

            layoutPassword.setError("Password is required");
            etPassword.requestFocus();
            return;
        }

        setLoading(true);

        auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    if (task.isSuccessful()) {

                        FirebaseUser user =
                                auth.getCurrentUser();

                        if (user != null) {

                            checkUserRole(user.getUid());

                        } else {

                            setLoading(false);

                            Toast.makeText(
                                    LoginActivity.this,
                                    "Unable to retrieve account.",
                                    Toast.LENGTH_LONG
                            ).show();
                        }

                    } else {

                        setLoading(false);

                        Toast.makeText(
                                LoginActivity.this,
                                "Login failed. Check your email, "
                                        + "password and internet connection.",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    private void checkUserRole(String userId) {

        db.collection("users")
                .document(userId)
                .get(Source.SERVER)
                .addOnSuccessListener(documentSnapshot -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    setLoading(false);

                    if (documentSnapshot.exists()) {

                        String role =
                                documentSnapshot.getString("role");

                        String fullName =
                                documentSnapshot.getString("fullName");

                        Intent intent;

                        if ("Tenant".equals(role)) {

                            intent = new Intent(
                                    LoginActivity.this,
                                    TenantDashboardActivity.class
                            );

                        }

                        else if ("Landlord".equals(role)) {

                            intent = new Intent(
                                    LoginActivity.this,
                                    LandlordDashboardActivity.class
                            );

                        }

                        else {

                            auth.signOut();

                            Toast.makeText(
                                    LoginActivity.this,
                                    "Invalid account role.",
                                    Toast.LENGTH_LONG
                            ).show();

                            return;
                        }

                        Toast.makeText(
                                LoginActivity.this,
                                "Welcome back, "
                                        + (fullName == null
                                        ? "User" : fullName) + "!",
                                Toast.LENGTH_SHORT
                        ).show();

                        intent.putExtra("fullName", fullName);
                        intent.putExtra("role", role);

                        intent.setFlags(
                                Intent.FLAG_ACTIVITY_NEW_TASK
                                        | Intent.FLAG_ACTIVITY_CLEAR_TASK
                        );

                        startActivity(intent);
                        finish();

                    } else {

                        auth.signOut();

                        Toast.makeText(
                                LoginActivity.this,
                                "User profile not found. "
                                        + "Please contact the project team.",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                })
                .addOnFailureListener(e -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    setLoading(false);

                    auth.signOut();

                    Toast.makeText(
                            LoginActivity.this,
                            "Unable to load your profile. "
                                    + "Check your internet connection.",
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    private void showForgotPasswordDialog() {

        EditText inputEmail = new EditText(this);

        inputEmail.setHint("Enter your registered email");

        inputEmail.setInputType(
                InputType.TYPE_CLASS_TEXT
                        | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        );

        if (etEmail.getText() != null) {

            inputEmail.setText(
                    etEmail.getText().toString().trim()
            );
        }

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Reset Password")
                .setMessage(
                        "Enter your email address to request "
                                + "a password reset link."
                )
                .setView(inputEmail)
                .setPositiveButton("Send Link", null)
                .setNegativeButton("Cancel", null)
                .create();

        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {

                    String email = inputEmail.getText()
                            .toString().trim();

                    if (email.isEmpty()) {

                        inputEmail.setError(
                                "Email address is required"
                        );

                        return;
                    }

                    if (!Patterns.EMAIL_ADDRESS
                            .matcher(email).matches()) {

                        inputEmail.setError(
                                "Enter a valid email address"
                        );

                        return;
                    }

                    dialog.dismiss();

                    sendPasswordReset(email);
                });
    }

    private void sendPasswordReset(String email) {

        setLoading(true);

        auth.sendPasswordResetEmail(email)
                .addOnCompleteListener(task -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    setLoading(false);

                    if (task.isSuccessful()) {

                        Toast.makeText(
                                LoginActivity.this,
                                "If an account exists, a password "
                                        + "reset link will be sent. "
                                        + "Check your inbox.",
                                Toast.LENGTH_LONG
                        ).show();

                    } else {

                        Toast.makeText(
                                LoginActivity.this,
                                "Unable to complete the request. "
                                        + "Please try again later.",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    private void setLoading(boolean loading) {

        progressBar.setVisibility(
                loading ? View.VISIBLE : View.GONE
        );

        btnLogin.setEnabled(!loading);
        etEmail.setEnabled(!loading);
        etPassword.setEnabled(!loading);
        tvRegister.setEnabled(!loading);
        tvForgotPassword.setEnabled(!loading);
        btnBack.setEnabled(!loading);
    }
}