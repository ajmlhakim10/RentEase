package com.example.rentease;

import android.content.Intent;
import android.util.Log;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.MetadataChanges;

import java.util.HashSet;
import java.util.Set;

public class NotificationBadgeHelper {

    private NotificationBadgeHelper() {
    }

    // ==========================================
    // CONNECT NOTIFICATION BUTTON
    // ==========================================

    public static void setupButton(
            AppCompatActivity activity
    ) {

        View notificationButton =
                activity.findViewById(
                        R.id.btnNotifications
                );

        notificationButton.setOnClickListener(v -> {

            Intent intent = new Intent(
                    activity,
                    NotificationsActivity.class
            );

            activity.startActivity(intent);
        });
    }

    // ==========================================
    // LISTEN FOR FIREBASE NOTIFICATIONS
    // ==========================================

    public static void listenForUnreadNotifications(
            AppCompatActivity activity
    ) {

        FirebaseUser user =
                FirebaseAuth.getInstance().getCurrentUser();

        TextView badge =
                activity.findViewById(
                        R.id.tvNotificationBadge
                );

        View notificationButton =
                activity.findViewById(
                        R.id.btnNotifications
                );

        badge.setVisibility(View.GONE);

        notificationButton.setContentDescription(
                "Notifications"
        );

        if (user == null) {
            return;
        }

        String userId = user.getUid();

        // Track notifications already loaded

        Set<String> knownNotifications =
                new HashSet<>();

        boolean[] initialLoadComplete = {false};

        // Create Android notification channel

        SystemNotificationHelper
                .createNotificationChannel(activity);

        FirebaseFirestore.getInstance()
                .collection("users")
                .document(userId)
                .collection("notifications")
                .whereEqualTo("isRead", false)
                .addSnapshotListener(
                        activity,
                        MetadataChanges.INCLUDE,
                        (snapshots, error) -> {

                            if (activity.isFinishing()
                                    || activity.isDestroyed()) {

                                return;
                            }

                            FirebaseUser currentUser =
                                    FirebaseAuth.getInstance()
                                            .getCurrentUser();

                            if (currentUser == null
                                    || !userId.equals(
                                    currentUser.getUid()
                            )) {

                                badge.setVisibility(View.GONE);

                                return;
                            }

                            if (error != null) {

                                Log.e(
                                        "RentEaseBadge",
                                        "Unable to load notifications",
                                        error
                                );

                                return;
                            }

                            if (snapshots == null) {
                                return;
                            }

                            // ==========================
                            // UPDATE UNREAD BADGE
                            // ==========================

                            int unreadCount =
                                    snapshots.size();

                            updateBadge(
                                    badge,
                                    notificationButton,
                                    unreadCount
                            );

                            // Wait for confirmed server data

                            if (snapshots.getMetadata()
                                    .isFromCache()) {

                                return;
                            }

                            // ==========================
                            // CHECK NEW NOTIFICATIONS
                            // ==========================

                            for (DocumentSnapshot document :
                                    snapshots.getDocuments()) {

                                String notificationId =
                                        document.getId();

                                if (knownNotifications.contains(
                                        notificationId
                                )) {

                                    continue;
                                }

                                knownNotifications.add(
                                        notificationId
                                );

                                // Avoid displaying old notifications
                                // when opening the dashboard

                                if (!initialLoadComplete[0]) {

                                    continue;
                                }

                                String status =
                                        document.getString(
                                                "status"
                                        );

                                String propertyTitle =
                                        document.getString(
                                                "propertyTitle"
                                        );

                                if (status == null) {
                                    continue;
                                }

                                String title =
                                        NotificationHelper
                                                .getNotificationTitle(
                                                        status
                                                );

                                String message =
                                        NotificationHelper
                                                .getNotificationMessage(
                                                        status,
                                                        propertyTitle
                                                );

                                // ==========================
                                // DISPLAY ANDROID ALERT
                                // ==========================

                                SystemNotificationHelper
                                        .showNotification(
                                                activity,
                                                userId + "_"
                                                        + notificationId,
                                                title,
                                                message
                                        );
                            }

                            initialLoadComplete[0] = true;
                        }
                );
    }

    // ==========================================
    // UPDATE RED NOTIFICATION BADGE
    // ==========================================

    private static void updateBadge(
            TextView badge,
            View notificationButton,
            int unreadCount
    ) {

        if (unreadCount > 0) {

            badge.setVisibility(View.VISIBLE);

            if (unreadCount > 99) {

                badge.setText("99+");

            } else {

                badge.setText(
                        String.valueOf(unreadCount)
                );
            }

            notificationButton.setContentDescription(
                    "Notifications, "
                            + unreadCount
                            + " unread"
            );

        } else {

            badge.setVisibility(View.GONE);

            notificationButton.setContentDescription(
                    "Notifications"
            );
        }
    }
}