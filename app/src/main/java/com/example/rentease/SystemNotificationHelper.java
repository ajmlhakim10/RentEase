package com.example.rentease;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

public class SystemNotificationHelper {

    private static final String CHANNEL_ID =
            "rentease_viewing_notifications";

    private static final String CHANNEL_NAME =
            "RentEase Appointments";

    private SystemNotificationHelper() {
    }

    // ==========================================
    // CREATE NOTIFICATION CHANNEL
    // ==========================================

    public static void createNotificationChannel(
            Context context
    ) {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            NotificationChannel channel =
                    new NotificationChannel(
                            CHANNEL_ID,
                            CHANNEL_NAME,
                            NotificationManager.IMPORTANCE_HIGH
                    );

            channel.setDescription(
                    "Viewing requests and appointment updates"
            );

            channel.enableVibration(true);

            channel.enableLights(true);

            channel.setLightColor(
                    Color.parseColor("#059669")
            );

            NotificationManager manager =
                    context.getSystemService(
                            NotificationManager.class
                    );

            if (manager != null) {

                manager.createNotificationChannel(channel);
            }
        }
    }

    // ==========================================
    // CHECK NOTIFICATION PERMISSION
    // ==========================================

    public static boolean hasPermission(
            Context context
    ) {

        if (Build.VERSION.SDK_INT >=
                Build.VERSION_CODES.TIRAMISU) {

            return ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED;
        }

        return true;
    }

    // ==========================================
    // DISPLAY SYSTEM NOTIFICATION
    // ==========================================

    public static void showNotification(
            Context context,
            String notificationId,
            String title,
            String message
    ) {

        if (!hasPermission(context)) {
            return;
        }

        createNotificationChannel(context);

        NotificationManagerCompat manager =
                NotificationManagerCompat.from(context);

        if (!manager.areNotificationsEnabled()) {
            return;
        }

        Intent intent = new Intent(
                context,
                NotificationsActivity.class
        );

        intent.addFlags(
                Intent.FLAG_ACTIVITY_CLEAR_TOP
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP
        );

        PendingIntent pendingIntent =
                PendingIntent.getActivity(
                        context,
                        notificationId.hashCode(),
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT
                                | PendingIntent.FLAG_IMMUTABLE
                );

        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(
                        context,
                        CHANNEL_ID
                )

                        .setSmallIcon(
                                R.drawable.ic_notifications
                        )

                        .setContentTitle(title)

                        .setContentText(message)

                        .setStyle(
                                new NotificationCompat
                                        .BigTextStyle()
                                        .bigText(message)
                        )

                        .setColor(
                                Color.parseColor("#059669")
                        )

                        .setPriority(
                                NotificationCompat.PRIORITY_HIGH
                        )

                        .setCategory(
                                NotificationCompat.CATEGORY_EVENT
                        )

                        .setVisibility(
                                NotificationCompat.VISIBILITY_PRIVATE
                        )

                        .setAutoCancel(true)

                        .setContentIntent(pendingIntent)

                        .setOnlyAlertOnce(true);

        try {

            manager.notify(
                    notificationId,
                    0,
                    builder.build()
            );

        } catch (SecurityException error) {

            android.util.Log.e(
                    "RentEaseSystemNotification",
                    "Notification permission unavailable",
                    error
            );
        }
    }
}