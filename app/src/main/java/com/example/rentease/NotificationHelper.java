package com.example.rentease;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Transaction;

import java.util.HashMap;
import java.util.Map;

public class NotificationHelper {

    // ==========================================
    // NOTIFICATION STATUS CONSTANTS
    // ==========================================

    public static final String PENDING = "Pending";
    public static final String APPROVED = "Approved";
    public static final String REJECTED = "Rejected";
    public static final String CANCELLED = "Cancelled";
    public static final String COMPLETED = "Completed";

    private NotificationHelper() {
    }

    // ==========================================
    // CREATE FIREBASE NOTIFICATION
    // ==========================================

    public static void createNotification(
            Transaction transaction,
            String recipientId,
            String requestId,
            String propertyId,
            String propertyTitle,
            String status
    ) {

        FirebaseFirestore db =
                FirebaseFirestore.getInstance();

        // Unique notification ID

        String notificationId =
                requestId + "_" + status;

        // Notification document reference

        DocumentReference notificationRef =
                db.collection("users")
                        .document(recipientId)
                        .collection("notifications")
                        .document(notificationId);

        // Notification information

        Map<String, Object> notification =
                new HashMap<>();

        notification.put(
                "requestId",
                requestId
        );

        notification.put(
                "propertyId",
                propertyId
        );

        notification.put(
                "propertyTitle",
                propertyTitle
        );

        notification.put(
                "status",
                status
        );

        notification.put(
                "isRead",
                false
        );

        notification.put(
                "createdAt",
                FieldValue.serverTimestamp()
        );

        // Save notification within the
        // existing appointment transaction

        transaction.set(
                notificationRef,
                notification
        );
    }

    // ==========================================
    // GENERATE NOTIFICATION TITLE
    // ==========================================

    public static String getNotificationTitle(
            String status
    ) {

        if (status == null) {
            return "RentEase Notification";
        }

        switch (status) {

            case PENDING:

                return "New Viewing Request";

            case APPROVED:

                return "Viewing Approved";

            case REJECTED:

                return "Viewing Rejected";

            case CANCELLED:

                return "Viewing Cancelled";

            case COMPLETED:

                return "Viewing Completed";

            default:

                return "RentEase Notification";
        }
    }

    // ==========================================
    // GENERATE NOTIFICATION MESSAGE
    // ==========================================

    public static String getNotificationMessage(
            String status,
            String propertyTitle
    ) {

        if (propertyTitle == null
                || propertyTitle.trim().isEmpty()) {

            propertyTitle = "the property";
        }

        if (status == null) {

            return "You have a new update from RentEase.";
        }

        switch (status) {

            case PENDING:

                return "A tenant has requested a viewing for "
                        + propertyTitle
                        + ". Review the request to respond.";

            case APPROVED:

                return "Your viewing request for "
                        + propertyTitle
                        + " has been approved. "
                        + "Please arrive on time.";

            case REJECTED:

                return "Your viewing request for "
                        + propertyTitle
                        + " has been declined by the landlord.";

            case CANCELLED:

                return "The tenant has cancelled the viewing "
                        + "appointment for "
                        + propertyTitle
                        + ".";

            case COMPLETED:

                return "Your viewing appointment for "
                        + propertyTitle
                        + " has been marked as completed.";

            default:

                return "You have a new update from RentEase.";
        }
    }

    // ==========================================
    // NOTIFICATION ICON
    // ==========================================

    public static int getNotificationIcon(
            String status
    ) {

        if (status == null) {

            return R.drawable.ic_notifications;
        }

        switch (status) {

            case PENDING:

                return R.drawable.ic_event;

            case APPROVED:

                return R.drawable.ic_check_circle;

            case REJECTED:

                return R.drawable.ic_notifications;

            case CANCELLED:

                return R.drawable.ic_schedule;

            case COMPLETED:

                return R.drawable.ic_check_circle;

            default:

                return R.drawable.ic_notifications;
        }
    }

    // ==========================================
    // NOTIFICATION ICON COLOUR
    // ==========================================

    public static String getIconColour(
            String status
    ) {

        if (status == null) {

            return "#059669";
        }

        switch (status) {

            case PENDING:

                return "#D97706";

            case APPROVED:

                return "#059669";

            case REJECTED:

                return "#DC2626";

            case CANCELLED:

                return "#6B7280";

            case COMPLETED:

                return "#2563EB";

            default:

                return "#059669";
        }
    }

    // ==========================================
    // NOTIFICATION BACKGROUND COLOUR
    // ==========================================

    public static String getIconBackgroundColour(
            String status
    ) {

        if (status == null) {

            return "#D1FAE5";
        }

        switch (status) {

            case PENDING:

                return "#FEF3C7";

            case APPROVED:

                return "#D1FAE5";

            case REJECTED:

                return "#FEE2E2";

            case CANCELLED:

                return "#E5E7EB";

            case COMPLETED:

                return "#DBEAFE";

            default:

                return "#D1FAE5";
        }
    }
}