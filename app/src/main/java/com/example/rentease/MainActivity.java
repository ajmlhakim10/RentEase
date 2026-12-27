package com.example.rentease;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.splashscreen.SplashScreen;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Source;

public class MainActivity extends AppCompatActivity {

    private MaterialButton btnLogin, btnRegister;

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    private boolean checkingSession = false;
    private boolean keepSplashScreen = true;
    private boolean navigating = false;

    private int verificationVersion = 0;

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private AlertDialog sessionDialog;

    // ==========================================
    // ON CREATE
    // ==========================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        SplashScreen splashScreen =
                SplashScreen.installSplashScreen(this);

        super.onCreate(savedInstanceState);

        splashScreen.setKeepOnScreenCondition(
                () -> keepSplashScreen
        );

        EdgeToEdge.enable(this);

        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main),
                (v, insets) -> {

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

        // Initialize Firebase

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Initialize buttons

        btnLogin = findViewById(R.id.btnLogin);
        btnRegister = findViewById(R.id.btnRegister);

        setupButtons();

        // Check existing session

        checkUserSession();
    }

    // ==========================================
    // WELCOME SCREEN BUTTONS
    // ==========================================

    private void setupButtons() {

        btnRegister.setOnClickListener(v -> {

            Intent intent = new Intent(
                    MainActivity.this,
                    RegisterActivity.class
            );

            startActivity(intent);
        });

        btnLogin.setOnClickListener(v -> {

            Intent intent = new Intent(
                    MainActivity.this,
                    LoginActivity.class
            );

            startActivity(intent);
        });
    }

    // ==========================================
    // CHECK EXISTING USER SESSION
    // ==========================================

    private void checkUserSession() {

        if (checkingSession || navigating) {
            return;
        }

        FirebaseUser user = auth.getCurrentUser();

        // No existing session

        if (user == null) {

            showWelcomeScreen();
            return;
        }

        checkingSession = true;

        btnLogin.setEnabled(false);
        btnRegister.setEnabled(false);

        int version = ++verificationVersion;

        // Prevent indefinite splash screen

        handler.postDelayed(() -> {

            if (!isCurrentCheck(version)) {
                return;
            }

            showSessionError(
                    "Connection Timeout",
                    "Unable to verify your account. " +
                            "Please check your internet connection."
            );

        }, 12000);

        // Verify that the account is still valid

        user.reload()
                .addOnSuccessListener(unused -> {

                    if (!isCurrentCheck(version)) {
                        return;
                    }

                    FirebaseUser currentUser =
                            auth.getCurrentUser();

                    if (currentUser == null ||
                            !currentUser.getUid()
                                    .equals(user.getUid())) {

                        showWelcomeScreen();
                        return;
                    }

                    retrieveUserRole(
                            currentUser.getUid(),
                            version
                    );
                })
                .addOnFailureListener(error -> {

                    if (!isCurrentCheck(version)) {
                        return;
                    }

                    if (error instanceof
                            FirebaseAuthInvalidUserException) {

                        auth.signOut();

                        showWelcomeScreen();

                        showMessage(
                                "Your session has expired. " +
                                        "Please log in again."
                        );

                    } else {

                        showSessionError(
                                "Unable to Verify Account",
                                "Please check your internet " +
                                        "connection and try again."
                        );
                    }
                });
    }

    // ==========================================
    // RETRIEVE USER ROLE
    // ==========================================

    private void retrieveUserRole(
            String userId,
            int version) {

        db.collection("users")
                .document(userId)
                .get(Source.SERVER)
                .addOnSuccessListener(document -> {

                    if (!isCurrentCheck(version)) {
                        return;
                    }

                    FirebaseUser user = auth.getCurrentUser();

                    if (user == null ||
                            !userId.equals(user.getUid())) {

                        showWelcomeScreen();
                        return;
                    }

                    if (!document.exists()) {

                        showSessionError(
                                "Profile Unavailable",
                                "Your account profile could not " +
                                        "be found. Please try again or log out."
                        );

                        return;
                    }

                    String role = document.getString("role");

                    if ("Tenant".equals(role)) {

                        openDashboard(
                                TenantDashboardActivity.class
                        );

                    } else if ("Landlord".equals(role)) {

                        openDashboard(
                                LandlordDashboardActivity.class
                        );

                    } else {

                        showSessionError(
                                "Invalid Account Role",
                                "Unable to determine your account type."
                        );
                    }
                })
                .addOnFailureListener(error -> {

                    if (!isCurrentCheck(version)) {
                        return;
                    }

                    showSessionError(
                            "Unable to Load Profile",
                            "Please check your internet connection " +
                                    "and try again."
                    );
                });
    }

    // ==========================================
    // OPEN CORRECT DASHBOARD
    // ==========================================

    private void openDashboard(Class<?> dashboardClass) {

        if (navigating || isFinishing() || isDestroyed()) {
            return;
        }

        navigating = true;
        checkingSession = false;

        verificationVersion++;

        handler.removeCallbacksAndMessages(null);

        Intent intent = new Intent(
                MainActivity.this,
                dashboardClass
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }

    // ==========================================
    // SHOW WELCOME SCREEN
    // ==========================================

    private void showWelcomeScreen() {

        checkingSession = false;
        keepSplashScreen = false;

        verificationVersion++;

        handler.removeCallbacksAndMessages(null);

        btnLogin.setEnabled(true);
        btnRegister.setEnabled(true);

        findViewById(R.id.main)
                .setVisibility(View.VISIBLE);
    }

    // ==========================================
    // SESSION VERIFICATION ERROR
    // ==========================================

    private void showSessionError(
            String title,
            String message) {

        if (isFinishing() || isDestroyed()) {
            return;
        }

        checkingSession = false;
        keepSplashScreen = false;

        verificationVersion++;

        handler.removeCallbacksAndMessages(null);

        if (sessionDialog != null &&
                sessionDialog.isShowing()) {

            sessionDialog.dismiss();
        }

        sessionDialog = new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setCancelable(false)

                .setPositiveButton("Retry", (dialog, which) -> {

                    checkUserSession();
                })

                .setNegativeButton("Log Out", (dialog, which) -> {

                    auth.signOut();

                    showWelcomeScreen();

                    showMessage("Logged out successfully");
                })

                .create();

        sessionDialog.show();
    }

    // ==========================================
    // CHECK VALID CALLBACK
    // ==========================================

    private boolean isCurrentCheck(int version) {

        return checkingSession
                && !navigating
                && version == verificationVersion
                && !isFinishing()
                && !isDestroyed();
    }

    // ==========================================
    // DISPLAY MESSAGE
    // ==========================================

    private void showMessage(String message) {

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_LONG
        ).show();
    }

    // ==========================================
    // CLEAN UP
    // ==========================================

    @Override
    protected void onDestroy() {

        verificationVersion++;

        handler.removeCallbacksAndMessages(null);

        if (sessionDialog != null &&
                sessionDialog.isShowing()) {

            sessionDialog.dismiss();
        }

        super.onDestroy();
    }
}