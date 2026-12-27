package com.example.rentease;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {

    private TextInputEditText etFullName, etEmail, etPhone,
            etPassword, etConfirmPassword;

    private TextInputLayout layoutFullName, layoutEmail,
            layoutPhone, layoutPassword, layoutConfirmPassword;

    private RadioGroup rgRole;
    private MaterialButton btnCreateAccount;
    private ProgressBar progressBar;
    private TextView btnBack, tvLogin, tvRoleDescription;

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    private FirebaseUser pendingUser;
    private Map<String, Object> pendingProfile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_register);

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

        etFullName = findViewById(R.id.etFullName);
        etEmail = findViewById(R.id.etEmail);
        etPhone = findViewById(R.id.etPhone);
        etPassword = findViewById(R.id.etPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);

        layoutFullName = findViewById(R.id.layoutFullName);
        layoutEmail = findViewById(R.id.layoutEmail);
        layoutPhone = findViewById(R.id.layoutPhone);
        layoutPassword = findViewById(R.id.layoutPassword);
        layoutConfirmPassword =
                findViewById(R.id.layoutConfirmPassword);

        rgRole = findViewById(R.id.rgRole);
        btnCreateAccount = findViewById(R.id.btnCreateAccount);
        progressBar = findViewById(R.id.progressBar);

        btnBack = findViewById(R.id.btnBack);
        tvLogin = findViewById(R.id.tvLogin);
        tvRoleDescription = findViewById(R.id.tvRoleDescription);

        btnBack.setOnClickListener(v -> finish());

        tvLogin.setOnClickListener(v -> {
            Intent intent = new Intent(
                    RegisterActivity.this,
                    LoginActivity.class
            );

            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP
                    | Intent.FLAG_ACTIVITY_SINGLE_TOP);

            startActivity(intent);
            finish();
        });

        rgRole.setOnCheckedChangeListener((group, checkedId) -> {

            if (checkedId == R.id.rbTenant) {

                tvRoleDescription.setText(
                        "Find rental properties, save favourites " +
                                "and arrange property viewings."
                );

            } else if (checkedId == R.id.rbLandlord) {

                tvRoleDescription.setText(
                        "Advertise your properties, manage listings " +
                                "and receive viewing requests."
                );
            }
        });

        btnCreateAccount.setOnClickListener(v -> {

            if (pendingUser != null && pendingProfile != null) {
                saveUserProfile(pendingUser, pendingProfile);
            } else {
                registerUser();
            }
        });
    }

    private void registerUser() {

        String fullName = getValue(etFullName);
        String email = getValue(etEmail);
        String phone = getValue(etPhone)
                .replaceAll("[\\s-]", "");

        String password = etPassword.getText() == null
                ? "" : etPassword.getText().toString();

        String confirmPassword = etConfirmPassword.getText() == null
                ? "" : etConfirmPassword.getText().toString();

        layoutFullName.setError(null);
        layoutEmail.setError(null);
        layoutPhone.setError(null);
        layoutPassword.setError(null);
        layoutConfirmPassword.setError(null);

        if (fullName.isEmpty()) {
            layoutFullName.setError("Full name is required");
            etFullName.requestFocus();
            return;
        }

        if (fullName.length() < 3) {
            layoutFullName.setError(
                    "Please enter your full name"
            );
            etFullName.requestFocus();
            return;
        }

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

        phone = phone.replace(" ", "").replace("-", "");

        if (phone.startsWith("+60")) {
            phone = "0" + phone.substring(3);
        }

        if (phone.isEmpty()) {
            layoutPhone.setError("Phone number is required");
            etPhone.requestFocus();
            return;
        }

        if (!phone.matches("01[0-9]{8,9}")) {
            layoutPhone.setError(
                    "Enter a valid Malaysian mobile number"
            );
            etPhone.requestFocus();
            return;
        }

        if (password.isEmpty()) {
            layoutPassword.setError("Password is required");
            etPassword.requestFocus();
            return;
        }

        if (password.length() < 8) {
            layoutPassword.setError(
                    "Password must contain at least 8 characters"
            );
            etPassword.requestFocus();
            return;
        }

        if (confirmPassword.isEmpty()) {
            layoutConfirmPassword.setError(
                    "Please confirm your password"
            );
            etConfirmPassword.requestFocus();
            return;
        }

        if (!password.equals(confirmPassword)) {
            layoutConfirmPassword.setError(
                    "Passwords do not match"
            );
            etConfirmPassword.requestFocus();
            return;
        }

        int selectedRole = rgRole.getCheckedRadioButtonId();

        if (selectedRole == -1) {
            Toast.makeText(
                    this,
                    "Please select Tenant or Landlord",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        String role;

        if (selectedRole == R.id.rbTenant) {
            role = "Tenant";
        } else {
            role = "Landlord";
        }

        String finalPhone = phone;

        setLoading(true);

        auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {

                    if (task.isSuccessful()) {

                        FirebaseUser user = auth.getCurrentUser();

                        if (user != null) {

                            Map<String, Object> profile =
                                    new HashMap<>();

                            profile.put("fullName", fullName);
                            profile.put("email", user.getEmail());
                            profile.put("phone", finalPhone);
                            profile.put("role", role);

                            pendingUser = user;
                            pendingProfile = profile;

                            saveUserProfile(user, profile);

                        } else {

                            setLoading(false);

                            Toast.makeText(
                                    RegisterActivity.this,
                                    "Unable to retrieve account.",
                                    Toast.LENGTH_LONG
                            ).show();
                        }

                    } else {

                        setLoading(false);

                        if (task.getException() instanceof
                                FirebaseAuthUserCollisionException) {

                            layoutEmail.setError(
                                    "This email is already registered"
                            );

                            etEmail.requestFocus();

                        } else {

                            String message =
                                    task.getException() != null
                                            ? task.getException()
                                            .getLocalizedMessage()
                                            : "Registration failed.";

                            Toast.makeText(
                                    RegisterActivity.this,
                                    message,
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }
                });
    }

    private void saveUserProfile(
            FirebaseUser user,
            Map<String, Object> profile) {

        setLoading(true);

        db.collection("users")
                .document(user.getUid())
                .set(profile)
                .addOnSuccessListener(unused -> {

                    pendingUser = null;
                    pendingProfile = null;

                    auth.signOut();

                    Toast.makeText(
                            RegisterActivity.this,
                            "Account created successfully!",
                            Toast.LENGTH_LONG
                    ).show();

                    finish();

                })
                .addOnFailureListener(e -> {

                    setLoading(false);

                    btnCreateAccount.setText("Retry Saving Profile");

                    Toast.makeText(
                            RegisterActivity.this,
                            "Account created, but profile could not " +
                                    "be saved. Please retry. " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    private String getValue(TextInputEditText field) {

        if (field.getText() == null) {
            return "";
        }

        return field.getText().toString().trim();
    }

    private void setLoading(boolean loading) {

        progressBar.setVisibility(
                loading ? View.VISIBLE : View.GONE
        );

        btnCreateAccount.setEnabled(!loading);

        boolean editable = !loading && pendingUser == null;

        etFullName.setEnabled(editable);
        etEmail.setEnabled(editable);
        etPhone.setEnabled(editable);
        etPassword.setEnabled(editable);
        etConfirmPassword.setEnabled(editable);

        for (int i = 0; i < rgRole.getChildCount(); i++) {
            rgRole.getChildAt(i).setEnabled(editable);
        }
    }
}