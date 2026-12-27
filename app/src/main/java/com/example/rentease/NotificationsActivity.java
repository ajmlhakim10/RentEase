package com.example.rentease;

import android.Manifest;
import android.os.Build;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

public class NotificationsActivity extends AppCompatActivity {

    // ==========================================
    // FIREBASE VARIABLES
    // ==========================================

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    private ListenerRegistration notificationListener;

    private String userId;

    // ==========================================
    // INTERFACE VARIABLES
    // ==========================================

    private LinearLayout notificationContainer;
    private LinearLayout layoutEmpty;

    private TextView tvUnreadCount;
    private TextView btnMarkAllRead;
    private TextView tvEmptyTitle;
    private TextView tvEmptyDescription;

    private ProgressBar progressBar;

    private ChipGroup chipGroupNotifications;

    // ==========================================
    // NOTIFICATION VARIABLES
    // ==========================================

    private final List<DocumentSnapshot> notificationList =
            new ArrayList<>();

    private String selectedFilter = "All";

    private boolean dataLoaded = false;
    private boolean markingAll = false;

    private final ActivityResultLauncher<String>
            notificationPermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    granted -> {

                        if (granted) {

                            showMessage(
                                    "Notification permission granted"
                            );

                            sendTestNotification();

                        } else {

                            showMessage(
                                    "You can still view notifications "
                                            + "inside RentEase."
                            );
                        }
                    }
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);

        setContentView(R.layout.activity_notifications);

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
                }
        );

        auth = FirebaseAuth.getInstance();

        db = FirebaseFirestore.getInstance();

        FirebaseUser user = auth.getCurrentUser();

        if (user == null) {

            showMessage("Please log in first");

            finish();

            return;
        }

        userId = user.getUid();

        initializeViews();

        setupButtons();

        setupFilters();
    }

    // ==========================================
    // INITIALIZE VIEWS
    // ==========================================

    private void initializeViews() {

        notificationContainer =
                findViewById(R.id.notificationContainer);

        layoutEmpty =
                findViewById(R.id.layoutEmpty);

        tvUnreadCount =
                findViewById(R.id.tvUnreadCount);

        btnMarkAllRead =
                findViewById(R.id.btnMarkAllRead);

        tvEmptyTitle =
                findViewById(R.id.tvEmptyTitle);

        tvEmptyDescription =
                findViewById(R.id.tvEmptyDescription);

        progressBar =
                findViewById(R.id.progressBar);

        chipGroupNotifications =
                findViewById(R.id.chipGroupNotifications);

        progressBar.setVisibility(View.VISIBLE);

        layoutEmpty.setVisibility(View.GONE);

        btnMarkAllRead.setEnabled(false);
    }
    // ==========================================
// ENABLE SYSTEM NOTIFICATIONS
// ==========================================

    private void enableSystemNotifications() {

        SystemNotificationHelper
                .createNotificationChannel(this);

        if (Build.VERSION.SDK_INT >=
                Build.VERSION_CODES.TIRAMISU
                && !SystemNotificationHelper
                .hasPermission(this)) {

            notificationPermissionLauncher.launch(
                    Manifest.permission.POST_NOTIFICATIONS
            );

        } else {

            sendTestNotification();
        }
    }
    private void sendTestNotification() {

        SystemNotificationHelper.showNotification(
                this,
                "rentease_test_notification",
                "Welcome to RentEase!",
                "Your notifications are enabled. "
                        + "Stay updated with your viewing "
                        + "requests and appointments."
        );
    }

    private void setupButtons() {
        findViewById(R.id.btnEnableNotifications)
                .setOnClickListener(v -> {

                    enableSystemNotifications();
                });

        findViewById(R.id.btnBack)
                .setOnClickListener(v -> finish());

        btnMarkAllRead.setOnClickListener(v -> {

            markAllAsRead();
        });
    }

    // ==========================================
    // NOTIFICATION FILTERS
    // ==========================================

    private void setupFilters() {

        chipGroupNotifications.setOnCheckedStateChangeListener(
                (group, checkedIds) -> {

                    if (checkedIds.isEmpty()) {
                        return;
                    }

                    int selectedId = checkedIds.get(0);

                    if (selectedId == R.id.chipUnread) {

                        selectedFilter = "Unread";

                    } else if (selectedId == R.id.chipRead) {

                        selectedFilter = "Read";

                    } else {

                        selectedFilter = "All";
                    }

                    updateChipColours();

                    if (dataLoaded) {

                        displayNotifications();
                    }
                }
        );

        updateChipColours();
    }

    // ==========================================
    // FILTER CHIP COLOURS
    // ==========================================

    private void updateChipColours() {

        for (int i = 0;
             i < chipGroupNotifications.getChildCount();
             i++) {

            View child =
                    chipGroupNotifications.getChildAt(i);

            if (child instanceof Chip) {

                Chip chip = (Chip) child;

                int backgroundColour = chip.isChecked()
                        ? Color.parseColor("#064E3B")
                        : Color.WHITE;

                int textColour = chip.isChecked()
                        ? Color.WHITE
                        : Color.parseColor("#374151");

                chip.setChipBackgroundColor(
                        android.content.res.ColorStateList.valueOf(
                                backgroundColour
                        )
                );

                chip.setTextColor(textColour);
            }
        }
    }

    // ==========================================
    // LOAD REAL-TIME NOTIFICATIONS
    // ==========================================

    private void loadNotifications() {

        if (notificationListener != null) {
            return;
        }

        progressBar.setVisibility(View.VISIBLE);

        notificationListener = db.collection("users")
                .document(userId)
                .collection("notifications")
                .orderBy(
                        "createdAt",
                        Query.Direction.DESCENDING
                )
                .addSnapshotListener((snapshots, error) -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    progressBar.setVisibility(View.GONE);

                    if (error != null || snapshots == null) {

                        Log.e(
                                "RentEaseNotifications",
                                "Unable to load notifications",
                                error
                        );

                        dataLoaded = false;

                        notificationList.clear();

                        notificationContainer.removeAllViews();

                        tvUnreadCount.setText("0 unread");

                        btnMarkAllRead.setEnabled(false);

                        showEmptyState(
                                "Unable to load notifications",
                                "Please check your internet connection."
                        );

                        return;
                    }

                    notificationList.clear();

                    notificationList.addAll(
                            snapshots.getDocuments()
                    );

                    dataLoaded = true;

                    displayNotifications();
                });
    }

    // ==========================================
    // DISPLAY NOTIFICATIONS
    // ==========================================

    private void displayNotifications() {

        notificationContainer.removeAllViews();

        layoutEmpty.setVisibility(View.GONE);

        int unreadCount = 0;
        int visibleCount = 0;

        for (DocumentSnapshot document : notificationList) {

            boolean isRead = Boolean.TRUE.equals(
                    document.getBoolean("isRead")
            );

            if (!isRead) {

                unreadCount++;
            }

            if ("Unread".equals(selectedFilter) && isRead) {
                continue;
            }

            if ("Read".equals(selectedFilter) && !isRead) {
                continue;
            }

            View card = createNotificationCard(document);

            notificationContainer.addView(card);

            visibleCount++;
        }

        tvUnreadCount.setText(
                unreadCount + " unread"
        );

        boolean canMarkAll =
                unreadCount > 0 && !markingAll;

        btnMarkAllRead.setEnabled(canMarkAll);

        btnMarkAllRead.setAlpha(
                canMarkAll ? 1.0f : 0.4f
        );

        if (visibleCount == 0) {

            switch (selectedFilter) {

                case "Unread":

                    showEmptyState(
                            "You're all caught up!",
                            "You have no unread notifications."
                    );

                    break;

                case "Read":

                    showEmptyState(
                            "No read notifications",
                            "Notifications you have read "
                                    + "will appear here."
                    );

                    break;

                default:

                    showEmptyState(
                            "No notifications yet",
                            "Your viewing requests and "
                                    + "appointment updates will appear here."
                    );

                    break;
            }
        }
    }

    // ==========================================
    // CREATE NOTIFICATION CARD
    // ==========================================

    private View createNotificationCard(
            DocumentSnapshot document
    ) {

        View card = LayoutInflater.from(this)
                .inflate(
                        R.layout.item_notification,
                        notificationContainer,
                        false
                );

        MaterialCardView cardNotification =
                card.findViewById(R.id.cardNotification);

        FrameLayout layoutNotificationIcon =
                card.findViewById(R.id.layoutNotificationIcon);

        ImageView ivNotificationIcon =
                card.findViewById(R.id.ivNotificationIcon);

        TextView tvNotificationTitle =
                card.findViewById(R.id.tvNotificationTitle);

        TextView tvNotificationMessage =
                card.findViewById(R.id.tvNotificationMessage);

        TextView tvNotificationTime =
                card.findViewById(R.id.tvNotificationTime);

        View viewUnreadDot =
                card.findViewById(R.id.viewUnreadDot);

        // Retrieve Firebase data

        String status =
                document.getString("status");

        String propertyTitle =
                document.getString("propertyTitle");

        Timestamp createdAt =
                document.getTimestamp("createdAt");

        boolean isRead = Boolean.TRUE.equals(
                document.getBoolean("isRead")
        );

        // Generate notification title

        tvNotificationTitle.setText(
                NotificationHelper.getNotificationTitle(
                        status
                )
        );

        // Generate notification message

        tvNotificationMessage.setText(
                NotificationHelper.getNotificationMessage(
                        status,
                        propertyTitle
                )
        );

        // Generate relative timestamp

        tvNotificationTime.setText(
                getRelativeTime(createdAt)
        );

        // Notification icon

        ivNotificationIcon.setImageResource(
                NotificationHelper.getNotificationIcon(
                        status
                )
        );

        ivNotificationIcon.setImageTintList(
                android.content.res.ColorStateList.valueOf(
                        Color.parseColor(
                                NotificationHelper.getIconColour(
                                        status
                                )
                        )
                )
        );

        // Circular icon background

        GradientDrawable iconBackground =
                new GradientDrawable();

        iconBackground.setShape(
                GradientDrawable.OVAL
        );

        iconBackground.setColor(
                Color.parseColor(
                        NotificationHelper
                                .getIconBackgroundColour(status)
                )
        );

        layoutNotificationIcon.setBackground(
                iconBackground
        );

        // Read and unread design

        if (isRead) {

            cardNotification.setCardBackgroundColor(
                    Color.WHITE
            );

            cardNotification.setStrokeColor(
                    Color.parseColor("#E5E7EB")
            );

            viewUnreadDot.setVisibility(View.GONE);

            tvNotificationTitle.setTypeface(
                    Typeface.DEFAULT,
                    Typeface.NORMAL
            );

            tvNotificationTime.setTextColor(
                    Color.parseColor("#6B7280")
            );

        } else {

            cardNotification.setCardBackgroundColor(
                    Color.parseColor("#ECFDF5")
            );

            cardNotification.setStrokeColor(
                    Color.parseColor("#A7F3D0")
            );

            viewUnreadDot.setVisibility(View.VISIBLE);

            tvNotificationTitle.setTypeface(
                    Typeface.DEFAULT,
                    Typeface.BOLD
            );

            tvNotificationTime.setTextColor(
                    Color.parseColor("#047857")
            );
        }

        // Open notification

        cardNotification.setOnClickListener(v -> {

            if (!isRead) {

                markAsRead(document);
            }

            openRelatedAppointment(status);
        });

        return card;
    }

    // ==========================================
    // MARK SINGLE NOTIFICATION AS READ
    // ==========================================

    private void markAsRead(
            DocumentSnapshot document
    ) {

        document.getReference()
                .update("isRead", true)

                .addOnFailureListener(error -> {

                    Log.e(
                            "RentEaseNotifications",
                            "Failed to mark notification as read",
                            error
                    );

                    if (!isFinishing() && !isDestroyed()) {

                        showMessage(
                                "Unable to mark notification as read"
                        );
                    }
                });
    }

    // ==========================================
    // MARK ALL NOTIFICATIONS AS READ
    // ==========================================

    private void markAllAsRead() {

        if (markingAll) {
            return;
        }

        List<DocumentSnapshot> unreadDocuments =
                new ArrayList<>();

        for (DocumentSnapshot document : notificationList) {

            boolean isRead = Boolean.TRUE.equals(
                    document.getBoolean("isRead")
            );

            if (!isRead) {

                unreadDocuments.add(document);
            }
        }

        if (unreadDocuments.isEmpty()) {

            showMessage("All notifications are already read");

            return;
        }

        markingAll = true;

        btnMarkAllRead.setEnabled(false);

        btnMarkAllRead.setText("Updating...");

        updateReadBatch(unreadDocuments, 0);
    }

    // ==========================================
    // UPDATE NOTIFICATIONS IN GROUPS
    // ==========================================

    private void updateReadBatch(
            List<DocumentSnapshot> documents,
            int start
    ) {

        if (start >= documents.size()) {

            markingAll = false;

            if (!isFinishing() && !isDestroyed()) {

                btnMarkAllRead.setText("Mark all as read");

                displayNotifications();

                showMessage(
                        "All notifications marked as read"
                );
            }

            return;
        }

        int end = Math.min(
                start + 100,
                documents.size()
        );

        com.google.firebase.firestore.WriteBatch batch =
                db.batch();

        for (int i = start; i < end; i++) {

            batch.update(
                    documents.get(i).getReference(),
                    "isRead",
                    true
            );
        }

        batch.commit()

                .addOnSuccessListener(unused -> {

                    updateReadBatch(documents, end);
                })

                .addOnFailureListener(error -> {

                    markingAll = false;

                    Log.e(
                            "RentEaseNotifications",
                            "Failed to update notifications",
                            error
                    );

                    if (!isFinishing() && !isDestroyed()) {

                        btnMarkAllRead.setText(
                                "Mark all as read"
                        );

                        displayNotifications();

                        showMessage(
                                "Some notifications could not be updated."
                        );
                    }
                });
    }

    // ==========================================
    // OPEN RELATED APPOINTMENT SCREEN
    // ==========================================

    private void openRelatedAppointment(
            String status
    ) {

        if (status == null) {
            return;
        }

        Intent intent;

        switch (status) {

            case NotificationHelper.PENDING:

            case NotificationHelper.CANCELLED:

                intent = new Intent(
                        NotificationsActivity.this,
                        ViewingRequestsActivity.class
                );

                break;

            case NotificationHelper.APPROVED:

            case NotificationHelper.REJECTED:

            case NotificationHelper.COMPLETED:

                intent = new Intent(
                        NotificationsActivity.this,
                        MyViewingsActivity.class
                );

                break;

            default:

                return;
        }

        startActivity(intent);
    }

    // ==========================================
    // RELATIVE NOTIFICATION TIME
    // ==========================================

    private String getRelativeTime(
            Timestamp timestamp
    ) {

        if (timestamp == null) {
            return "Just now";
        }

        long currentTime = System.currentTimeMillis();

        long notificationTime =
                timestamp.toDate().getTime();

        long difference = Math.max(
                0,
                currentTime - notificationTime
        );

        long minutes = difference / (60 * 1000);

        long hours = difference / (60 * 60 * 1000);

        long days = difference / (24 * 60 * 60 * 1000);

        if (minutes < 1) {

            return "Just now";

        } else if (minutes < 60) {

            return minutes
                    + (minutes == 1
                    ? " minute ago"
                    : " minutes ago");

        } else if (hours < 24) {

            return hours
                    + (hours == 1
                    ? " hour ago"
                    : " hours ago");

        } else if (days < 7) {

            return days
                    + (days == 1
                    ? " day ago"
                    : " days ago");
        }

        SimpleDateFormat formatter =
                new SimpleDateFormat(
                        "dd MMM yyyy, h:mm a",
                        Locale.ENGLISH
                );

        formatter.setTimeZone(
                TimeZone.getTimeZone(
                        "Asia/Kuala_Lumpur"
                )
        );

        return formatter.format(
                new Date(notificationTime)
        );
    }

    // ==========================================
    // EMPTY STATE
    // ==========================================

    private void showEmptyState(
            String title,
            String description
    ) {

        layoutEmpty.setVisibility(View.VISIBLE);

        tvEmptyTitle.setText(title);

        tvEmptyDescription.setText(description);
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
    // REAL-TIME FIREBASE LISTENER LIFECYCLE
    // ==========================================

    @Override
    protected void onStart() {

        super.onStart();

        FirebaseUser user = auth.getCurrentUser();

        if (user == null
                || !user.getUid().equals(userId)) {

            finish();

            return;
        }

        loadNotifications();
    }

    @Override
    protected void onStop() {

        super.onStop();

        if (notificationListener != null) {

            notificationListener.remove();

            notificationListener = null;
        }
    }
}