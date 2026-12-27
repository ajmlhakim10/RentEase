package com.example.rentease;

import android.widget.ImageView;
import com.bumptech.glide.Glide;
import com.google.firebase.firestore.Blob;
import com.google.firebase.firestore.ListenerRegistration;
import java.util.Calendar;
import java.util.TimeZone;

import com.google.firebase.firestore.DocumentSnapshot;
import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Source;

public class LandlordDashboardActivity extends AppCompatActivity {
    // INTERNET CONNECTION MONITOR

    private NetworkMonitor networkMonitor;
    // DASHBOARD PROFILE PICTURE

    private ImageView ivDashboardProfile;

    private ListenerRegistration dashboardPhotoListener;

    private TextView tvLandlordName;
    private TextView tvTotalProperties;
    private TextView tvAvailableProperties;
    private TextView tvPendingRequests;

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_landlord_dashboard);
        // INITIALIZE INTERNET MONITOR

        networkMonitor = new NetworkMonitor(
                this,
                findViewById(R.id.main)
        );
        // DASHBOARD PROFILE PICTURE

        ivDashboardProfile = findViewById(
                R.id.ivDashboardProfile
        );

        findViewById(R.id.btnDashboardProfile)
                .setOnClickListener(v -> {

                    Intent intent = new Intent(
                            LandlordDashboardActivity.this,
                            ProfileActivity.class
                    );

                    startActivity(intent);
                });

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

        tvLandlordName = findViewById(R.id.tvLandlordName);
        tvTotalProperties = findViewById(R.id.tvTotalProperties);
        tvAvailableProperties = findViewById(R.id.tvAvailableProperties);
        tvPendingRequests = findViewById(R.id.tvPendingRequests);

        FirebaseUser currentUser = auth.getCurrentUser();

        if (currentUser == null) {
            returnToWelcome();
            return;
        }

        loadLandlordProfile();

        tvTotalProperties.setText("-");
        tvAvailableProperties.setText("-");
        tvPendingRequests.setText("0");

        findViewById(R.id.btnAddProperty)
                .setOnClickListener(v -> {

                    Intent intent = new Intent(
                            LandlordDashboardActivity.this,
                            AddPropertyActivity.class
                    );

                    startActivity(intent);
                });

        findViewById(R.id.btnManageListings)
                .setOnClickListener(v -> {

                    Intent intent = new Intent(
                            LandlordDashboardActivity.this,
                            ManageListingsActivity.class
                    );

                    startActivity(intent);
                });

// ==========================================
// VIEWING REQUESTS
// ==========================================

        findViewById(R.id.btnViewingRequests)
                .setOnClickListener(v -> {

                    Intent intent = new Intent(
                            LandlordDashboardActivity.this,
                            ViewingRequestsActivity.class
                    );

                    startActivity(intent);
                });
        findViewById(R.id.btnProfile)
                .setOnClickListener(v -> {

                    Intent intent = new Intent(
                            LandlordDashboardActivity.this,
                            ProfileActivity.class
                    );

                    startActivity(intent);
                });

        // Connect notification centre

        NotificationBadgeHelper.setupButton(this);

        findViewById(R.id.btnLogout)
                .setOnClickListener(v -> showLogoutDialog());
    }
    // ==========================================
// TIME-BASED GREETING
// ==========================================

    private String getTimeGreeting() {

        Calendar calendar = Calendar.getInstance(
                TimeZone.getTimeZone("Asia/Kuala_Lumpur")
        );

        int hour = calendar.get(Calendar.HOUR_OF_DAY);

        if (hour >= 5 && hour < 12) {

            return "Good morning";

        } else if (hour >= 12 && hour < 18) {

            return "Good afternoon";

        } else if (hour >= 18 && hour < 22) {

            return "Good evening";

        } else {

            return "Good night";
        }
    }

// ==========================================
// LOAD DASHBOARD PROFILE PICTURE
// ==========================================

    private void loadDashboardProfilePhoto() {

        FirebaseUser user = FirebaseAuth.getInstance()
                .getCurrentUser();

        if (user == null) {
            return;
        }

        if (dashboardPhotoListener != null) {

            dashboardPhotoListener.remove();
            dashboardPhotoListener = null;
        }

        dashboardPhotoListener = FirebaseFirestore
                .getInstance()
                .collection("users")
                .document(user.getUid())
                .collection("profilePhotos")
                .document("avatar")
                .addSnapshotListener(this, (document, error) -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    if (error != null) {

                        showDefaultDashboardPhoto();
                        return;
                    }

                    if (document != null && document.exists()) {

                        Blob imageData = document.getBlob(
                                "imageData"
                        );

                        if (imageData != null) {

                            ivDashboardProfile.setPadding(
                                    0, 0, 0, 0
                            );

                            Glide.with(this)
                                    .load(imageData.toBytes())
                                    .circleCrop()
                                    .placeholder(R.drawable.ic_person)
                                    .error(R.drawable.ic_person)
                                    .into(ivDashboardProfile);

                            return;
                        }
                    }

                    showDefaultDashboardPhoto();
                });
    }

// ==========================================
// DEFAULT DASHBOARD PROFILE PICTURE
// ==========================================

    private void showDefaultDashboardPhoto() {

        Glide.with(this).clear(ivDashboardProfile);

        int padding = (int) (
                10 * getResources().getDisplayMetrics().density
        );

        ivDashboardProfile.setPadding(
                padding,
                padding,
                padding,
                padding
        );

        ivDashboardProfile.setImageResource(
                R.drawable.ic_person
        );
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (networkMonitor != null) {

            networkMonitor.startMonitoring();
        }
        // UPDATE TIME-BASED GREETING

        TextView tvLandlordGreeting =
                findViewById(R.id.tvLandlordGreeting);

        tvLandlordGreeting.setText(
                getTimeGreeting() + ","
        );
        loadDashboardProfilePhoto();
        NotificationBadgeHelper.listenForUnreadNotifications(this);
        loadPendingViewingCount();

        FirebaseUser user = auth.getCurrentUser();

        if (user == null) {
            returnToWelcome();
            return;
        }

        loadPropertyStatistics(user.getUid());
    }

    private void loadPropertyStatistics(String landlordId) {

        db.collection("properties")
                .whereEqualTo("landlordId", landlordId)
                .addSnapshotListener(this, (snapshots, error) -> {

                    if (error != null) {

                        tvTotalProperties.setText("-");
                        tvAvailableProperties.setText("-");

                        showMessage(
                                "Unable to load property statistics"
                        );

                        return;
                    }

                    if (snapshots == null) {
                        return;
                    }

                    int totalProperties = snapshots.size();

                    int availableProperties = 0;

                    for (DocumentSnapshot document :
                            snapshots.getDocuments()) {

                        String availability =
                                document.getString("availability");

                        if ("Available".equals(availability)) {
                            availableProperties++;
                        }
                    }

                    tvTotalProperties.setText(
                            String.valueOf(totalProperties)
                    );

                    tvAvailableProperties.setText(
                            String.valueOf(availableProperties)
                    );
                });
    }

    private void loadLandlordProfile() {

        FirebaseUser user = auth.getCurrentUser();

        if (user == null) {
            returnToWelcome();
            return;
        }

        db.collection("users")
                .document(user.getUid())
                .get(Source.SERVER)
                .addOnSuccessListener(this, documentSnapshot -> {

                    if (!documentSnapshot.exists()) {
                        showMessage("User profile not found");
                        logoutUser();
                        return;
                    }

                    String fullName =
                            documentSnapshot.getString("fullName");

                    String role =
                            documentSnapshot.getString("role");

                    if (!"Landlord".equals(role)) {
                        showMessage("Access denied");
                        logoutUser();
                        return;
                    }

                    if (fullName != null &&
                            !fullName.trim().isEmpty()) {

                        tvLandlordName.setText(fullName);

                    } else {
                        tvLandlordName.setText("Landlord");
                    }

                })
                .addOnFailureListener(this, e -> {

                    showMessage(
                            "Unable to verify profile. Check your internet connection."
                    );

                    logoutUser();
                });
    }

    private void showLogoutDialog() {

        new AlertDialog.Builder(this)
                .setTitle("Log Out")
                .setMessage(
                        "Are you sure you want to log out of RentEase?"
                )
                .setPositiveButton("Log Out", (dialog, which) -> {

                    showMessage("Logged out successfully");
                    logoutUser();

                })
                .setNegativeButton("Cancel", (dialog, which) -> {
                    dialog.dismiss();
                })
                .show();
    }

    private void logoutUser() {

        auth.signOut();
        returnToWelcome();
    }

    private void returnToWelcome() {

        Intent intent = new Intent(
                LandlordDashboardActivity.this,
                MainActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }

    private void showMessage(String message) {

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }
    // ==========================================
// REAL-TIME PENDING VIEWING COUNTER
// ==========================================

    private void loadPendingViewingCount() {

        FirebaseUser user =
                FirebaseAuth.getInstance().getCurrentUser();

        if (user == null) {
            return;
        }

        TextView pendingCounter =
                findViewById(R.id.tvPendingRequests);

        FirebaseFirestore.getInstance()
                .collection("viewingRequests")
                .whereEqualTo("landlordId", user.getUid())
                .whereEqualTo("status", "Pending")
                .addSnapshotListener(this, (snapshots, error) -> {

                    if (error != null) {

                        android.util.Log.e(
                                "RentEaseDashboard",
                                "Unable to load pending requests",
                                error
                        );

                        pendingCounter.setText("—");

                        return;
                    }

                    if (snapshots != null) {

                        int pendingCount = snapshots.size();

                        pendingCounter.setText(
                                String.valueOf(pendingCount)
                        );
                    }
                });
    }
    // ==========================================
// STOP FIREBASE LISTENERS
// ==========================================

    @Override
    protected void onStop() {

        super.onStop();
        if (networkMonitor != null) {

            networkMonitor.stopMonitoring();
        }

        if (dashboardPhotoListener != null) {

            dashboardPhotoListener.remove();
            dashboardPhotoListener = null;
        }
    }
}