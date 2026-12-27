package com.example.rentease;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.bumptech.glide.Glide;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.Blob;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;

public class ViewingRequestsActivity extends AppCompatActivity {

    // ==========================================
    // FIREBASE VARIABLES
    // ==========================================

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    private ListenerRegistration viewingListener;

    private String landlordId;

    // ==========================================
    // INTERFACE VARIABLES
    // ==========================================

    private LinearLayout viewingContainer;
    private LinearLayout layoutEmpty;

    private TextView tvViewingCount;
    private TextView tvEmptyTitle;
    private TextView tvEmptyDescription;

    private ProgressBar progressBar;

    private ChipGroup chipGroupStatus;

    // ==========================================
    // APPOINTMENT VARIABLES
    // ==========================================

    private final List<DocumentSnapshot> viewingList =
            new ArrayList<>();

    private final Set<String> processingRequests =
            new HashSet<>();

    private String selectedStatus = "All";

    private boolean dataLoaded = false;

    private int renderVersion = 0;

    private final TimeZone malaysiaTimeZone =
            TimeZone.getTimeZone("Asia/Kuala_Lumpur");

    // ==========================================
    // ON CREATE
    // ==========================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);

        // Reuse existing viewing layout

        setContentView(R.layout.activity_my_viewings);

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

        landlordId = user.getUid();

        initializeViews();

        setupButtons();

        setupStatusFilters();
    }

    // ==========================================
    // INITIALIZE VIEWS
    // ==========================================

    private void initializeViews() {

        TextView tvPageTitle =
                findViewById(R.id.tvPageTitle);

        TextView tvPageSubtitle =
                findViewById(R.id.tvPageSubtitle);

        tvPageTitle.setText("Viewing Requests");

        tvPageSubtitle.setText(
                "Manage viewing appointments for your properties."
        );

        viewingContainer =
                findViewById(R.id.viewingContainer);

        layoutEmpty =
                findViewById(R.id.layoutEmpty);

        tvViewingCount =
                findViewById(R.id.tvViewingCount);

        tvEmptyTitle =
                findViewById(R.id.tvEmptyTitle);

        tvEmptyDescription =
                findViewById(R.id.tvEmptyDescription);

        progressBar =
                findViewById(R.id.progressBar);

        chipGroupStatus =
                findViewById(R.id.chipGroupStatus);

        layoutEmpty.setVisibility(View.GONE);

        progressBar.setVisibility(View.VISIBLE);
    }

    // ==========================================
    // SETUP BUTTONS
    // ==========================================

    private void setupButtons() {

        findViewById(R.id.btnBack)
                .setOnClickListener(v -> finish());
    }

    // ==========================================
    // STATUS FILTERS
    // ==========================================

    private void setupStatusFilters() {

        chipGroupStatus.setOnCheckedStateChangeListener(
                (group, checkedIds) -> {

                    if (checkedIds.isEmpty()) {
                        return;
                    }

                    int selectedId = checkedIds.get(0);

                    if (selectedId == R.id.chipPending) {

                        selectedStatus = "Pending";

                    } else if (selectedId == R.id.chipApproved) {

                        selectedStatus = "Approved";

                    } else if (selectedId == R.id.chipRejected) {

                        selectedStatus = "Rejected";

                    } else if (selectedId == R.id.chipCancelled) {

                        selectedStatus = "Cancelled";

                    } else if (selectedId == R.id.chipCompleted) {

                        selectedStatus = "Completed";

                    } else {

                        selectedStatus = "All";
                    }

                    updateChipColours();

                    if (dataLoaded) {

                        displayRequests();
                    }
                }
        );

        updateChipColours();
    }

    // ==========================================
    // CHIP COLOUR DESIGN
    // ==========================================

    private void updateChipColours() {

        for (int i = 0;
             i < chipGroupStatus.getChildCount();
             i++) {

            View child = chipGroupStatus.getChildAt(i);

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
    // LOAD LANDLORD VIEWING REQUESTS
    // ==========================================

    private void loadViewingRequests() {

        if (viewingListener != null) {
            return;
        }

        progressBar.setVisibility(View.VISIBLE);

        viewingListener = db.collection("viewingRequests")
                .whereEqualTo("landlordId", landlordId)
                .addSnapshotListener((snapshots, error) -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    progressBar.setVisibility(View.GONE);

                    if (error != null || snapshots == null) {

                        Log.e(
                                "RentEaseLandlord",
                                "Failed to retrieve requests",
                                error
                        );

                        dataLoaded = false;

                        viewingList.clear();

                        viewingContainer.removeAllViews();

                        tvViewingCount.setText("0 Requests");

                        showEmptyState(
                                "Unable to load requests",
                                "Check your internet connection."
                        );

                        return;
                    }

                    viewingList.clear();

                    viewingList.addAll(
                            snapshots.getDocuments()
                    );

                    // Pending requests appear first

                    Collections.sort(
                            viewingList,
                            (first, second) -> {

                                String firstStatus =
                                        first.getString("status");

                                String secondStatus =
                                        second.getString("status");

                                boolean firstPending =
                                        "Pending".equals(firstStatus);

                                boolean secondPending =
                                        "Pending".equals(secondStatus);

                                if (firstPending && !secondPending) {
                                    return -1;
                                }

                                if (!firstPending && secondPending) {
                                    return 1;
                                }

                                Timestamp firstDate =
                                        first.getTimestamp("createdAt");

                                Timestamp secondDate =
                                        second.getTimestamp("createdAt");

                                if (firstDate == null
                                        && secondDate == null) {

                                    return 0;
                                }

                                if (firstDate == null) {
                                    return 1;
                                }

                                if (secondDate == null) {
                                    return -1;
                                }

                                return secondDate.compareTo(firstDate);
                            }
                    );

                    dataLoaded = true;

                    displayRequests();
                });
    }

    // ==========================================
    // DISPLAY VIEWING REQUESTS
    // ==========================================

    private void displayRequests() {

        int currentVersion = ++renderVersion;

        viewingContainer.removeAllViews();

        layoutEmpty.setVisibility(View.GONE);

        int count = 0;

        for (DocumentSnapshot document : viewingList) {

            String status =
                    getStringValue(document, "status");

            if (!selectedStatus.equals("All")
                    && !selectedStatus.equals(status)) {

                continue;
            }

            View card = createRequestCard(
                    document,
                    currentVersion
            );

            viewingContainer.addView(card);

            count++;
        }

        tvViewingCount.setText(
                count + (count == 1
                        ? " Request"
                        : " Requests")
        );

        if (count == 0) {

            if (selectedStatus.equals("All")) {

                showEmptyState(
                        "No viewing requests yet",
                        "Requests from interested tenants "
                                + "will appear here."
                );

            } else {

                showEmptyState(
                        "No " + selectedStatus.toLowerCase(
                                Locale.ROOT
                        ) + " requests",

                        "There are no requests "
                                + "with this status."
                );
            }
        }
    }

    // ==========================================
    // CREATE LANDLORD APPOINTMENT CARD
    // ==========================================

    private View createRequestCard(
            DocumentSnapshot document,
            int currentVersion
    ) {

        View card = LayoutInflater.from(this)
                .inflate(
                        R.layout.item_viewing,
                        viewingContainer,
                        false
                );

        ImageView ivPropertyPhoto =
                card.findViewById(R.id.ivPropertyPhoto);

        TextView tvPropertyTitle =
                card.findViewById(R.id.tvPropertyTitle);

        TextView tvPropertyLocation =
                card.findViewById(R.id.tvPropertyLocation);

        TextView tvStatus =
                card.findViewById(R.id.tvStatus);

        TextView tvViewingDate =
                card.findViewById(R.id.tvViewingDate);

        TextView tvViewingTime =
                card.findViewById(R.id.tvViewingTime);

        TextView tvTenantName =
                card.findViewById(R.id.tvTenantName);

        TextView tvTenantPhone =
                card.findViewById(R.id.tvTenantPhone);

        TextView tvMessageLabel =
                card.findViewById(R.id.tvMessageLabel);

        TextView tvMessage =
                card.findViewById(R.id.tvMessage);

        TextView tvStatusDescription =
                card.findViewById(R.id.tvStatusDescription);

        LinearLayout layoutMessage =
                card.findViewById(R.id.layoutMessage);

        LinearLayout layoutTenantDetails =
                card.findViewById(R.id.layoutTenantDetails);

        LinearLayout layoutLandlordActions =
                card.findViewById(R.id.layoutLandlordActions);

        MaterialButton btnApprove =
                card.findViewById(R.id.btnApprove);

        MaterialButton btnReject =
                card.findViewById(R.id.btnReject);

        MaterialButton btnComplete =
                card.findViewById(R.id.btnComplete);

        // Hide tenant cancellation button

        card.findViewById(R.id.btnCancelViewing)
                .setVisibility(View.GONE);

        // Show tenant information

        layoutTenantDetails.setVisibility(View.VISIBLE);

        String propertyTitle =
                getStringValue(document, "propertyTitle");

        String propertyId =
                getStringValue(document, "propertyId");

        String tenantName =
                getStringValue(document, "tenantName");

        String tenantPhone =
                getStringValue(document, "tenantPhone");

        String status =
                getStringValue(document, "status");

        String message =
                getStringValue(document, "message");

        Timestamp viewingAt =
                document.getTimestamp("viewingAt");

        tvPropertyTitle.setText(propertyTitle);

        tvPropertyLocation.setText("Loading location...");

        tvTenantName.setText(tenantName);

        tvTenantPhone.setText(tenantPhone);

        tvMessageLabel.setText("Tenant Message");

        // Display appointment status

        applyStatusStyle(
                tvStatus,
                tvStatusDescription,
                status
        );

        // Display date and time

        boolean appointmentPassed = false;

        if (viewingAt != null) {

            Date startDate = viewingAt.toDate();

            Date endDate = new Date(
                    startDate.getTime()
                            + 30L * 60L * 1000L
            );

            appointmentPassed =
                    startDate.getTime()
                            <= System.currentTimeMillis();

            tvViewingDate.setText(
                    formatDate(startDate)
            );

            tvViewingTime.setText(
                    formatTime(startDate)
                            + " – "
                            + formatTime(endDate)
                            + " MYT"
            );

        } else {

            tvViewingDate.setText("Date unavailable");

            tvViewingTime.setText("");
        }

        // Display optional tenant message

        if (message.trim().isEmpty()) {

            layoutMessage.setVisibility(View.GONE);

        } else {

            layoutMessage.setVisibility(View.VISIBLE);

            tvMessage.setText(message);
        }

        // Load property image and location

        loadPropertyInformation(
                propertyId,
                tvPropertyLocation,
                ivPropertyPhoto,
                currentVersion
        );

        // Configure action buttons

        boolean processing =
                processingRequests.contains(
                        document.getId()
                );

        layoutLandlordActions.setVisibility(View.GONE);

        btnComplete.setVisibility(View.GONE);

        if ("Pending".equals(status)) {

            layoutLandlordActions.setVisibility(View.VISIBLE);

            btnApprove.setEnabled(
                    !processing
                            && !appointmentPassed
                            && viewingAt != null
            );

            btnReject.setEnabled(!processing);

            if (appointmentPassed) {

                tvStatusDescription.setText(
                        "The requested time has passed. "
                                + "Please reject this request."
                );
            }

            btnApprove.setOnClickListener(v -> {

                showActionDialog(
                        document,
                        "Approved"
                );
            });

            btnReject.setOnClickListener(v -> {

                showActionDialog(
                        document,
                        "Rejected"
                );
            });

        } else if ("Approved".equals(status)) {

            btnComplete.setVisibility(View.VISIBLE);

            btnComplete.setEnabled(!processing);

            btnComplete.setOnClickListener(v -> {

                if (viewingAt == null) {

                    showMessage("Appointment time unavailable");

                    return;
                }

                if (viewingAt.toDate().getTime()
                        > System.currentTimeMillis()) {

                    showMessage(
                            "You can complete this appointment "
                                    + "once the scheduled time has arrived."
                    );

                    return;
                }

                showActionDialog(
                        document,
                        "Completed"
                );
            });
        }

        return card;
    }

    // ==========================================
    // LOAD PROPERTY INFORMATION
    // ==========================================

    private void loadPropertyInformation(
            String propertyId,
            TextView locationView,
            ImageView imageView,
            int currentVersion
    ) {

        imageView.setImageResource(
                R.drawable.ic_apartment
        );

        if (propertyId.isEmpty()
                || propertyId.contains("/")) {

            locationView.setText("Location unavailable");

            return;
        }

        DocumentReference propertyRef =
                db.collection("properties")
                        .document(propertyId);

        propertyRef.get()

                .addOnSuccessListener(document -> {

                    if (isFinishing()
                            || isDestroyed()
                            || currentVersion != renderVersion) {

                        return;
                    }

                    if (!document.exists()) {

                        locationView.setText(
                                "Property unavailable"
                        );

                        return;
                    }

                    String city =
                            getStringValue(document, "city");

                    String state =
                            getStringValue(document, "state");

                    locationView.setText(
                            city + ", " + state
                    );

                    propertyRef.collection("photos")
                            .document("cover")
                            .get()

                            .addOnSuccessListener(photo -> {

                                if (isFinishing()
                                        || isDestroyed()
                                        || currentVersion
                                        != renderVersion) {

                                    return;
                                }

                                if (photo.exists()) {

                                    Blob imageData =
                                            photo.getBlob("imageData");

                                    if (imageData != null) {

                                        Glide.with(this)
                                                .load(
                                                        imageData.toBytes()
                                                )
                                                .centerCrop()
                                                .placeholder(
                                                        R.drawable.ic_apartment
                                                )
                                                .error(
                                                        R.drawable.ic_apartment
                                                )
                                                .into(imageView);
                                    }
                                }
                            });
                })

                .addOnFailureListener(error -> {

                    if (isFinishing()
                            || isDestroyed()
                            || currentVersion != renderVersion) {

                        return;
                    }

                    locationView.setText(
                            "Property details unavailable"
                    );
                });
    }

    // ==========================================
    // CONFIRM LANDLORD ACTION
    // ==========================================

    private void showActionDialog(
            DocumentSnapshot document,
            String newStatus
    ) {

        String tenantName =
                getStringValue(document, "tenantName");

        String propertyTitle =
                getStringValue(document, "propertyTitle");

        String title;
        String message;
        String buttonText;

        switch (newStatus) {

            case "Approved":

                title = "Approve Viewing";

                message = "Approve the viewing request from "
                        + tenantName
                        + " for "
                        + propertyTitle
                        + "?";

                buttonText = "Approve";

                break;

            case "Rejected":

                title = "Reject Viewing";

                message = "Reject the viewing request from "
                        + tenantName
                        + " for "
                        + propertyTitle
                        + "?";

                buttonText = "Reject";

                break;

            case "Completed":

                title = "Complete Viewing";

                message = "Confirm that the property viewing "
                        + "with "
                        + tenantName
                        + " has been completed?";

                buttonText = "Complete";

                break;

            default:

                return;
        }

        new AlertDialog.Builder(this)

                .setTitle(title)

                .setMessage(message)

                .setPositiveButton(
                        buttonText,
                        (dialog, which) -> {

                            updateAppointmentStatus(
                                    document,
                                    newStatus
                            );
                        }
                )

                .setNegativeButton("Cancel", null)

                .show();
    }

    // ==========================================
    // UPDATE APPOINTMENT STATUS
    // ==========================================

    private void updateAppointmentStatus(
            DocumentSnapshot document,
            String newStatus
    ) {

        String requestId = document.getId();

        if (processingRequests.contains(requestId)) {
            return;
        }

        FirebaseUser user = auth.getCurrentUser();

        if (user == null
                || !landlordId.equals(user.getUid())) {

            showMessage("Please log in again");

            finish();

            return;
        }

        String propertyId =
                getStringValue(document, "propertyId");

        String tenantId =
                getStringValue(document, "tenantId");

        String slotId =
                getStringValue(document, "slotId");

        if (propertyId.isEmpty()
                || tenantId.isEmpty()
                || slotId.isEmpty()
                || propertyId.contains("/")
                || tenantId.contains("/")
                || slotId.contains("/")) {

            showMessage("Invalid appointment information");

            return;
        }

        processingRequests.add(requestId);

        displayRequests();

        DocumentReference requestRef =
                db.collection("viewingRequests")
                        .document(requestId);

        DocumentReference activeRef =
                db.collection("activeViewings")
                        .document(propertyId)
                        .collection("tenants")
                        .document(tenantId);

        DocumentReference slotRef =
                db.collection("viewingSlots")
                        .document(propertyId)
                        .collection("times")
                        .document(slotId);

        DocumentReference propertyRef =
                db.collection("properties")
                        .document(propertyId);

        // Firebase atomic transaction

        db.runTransaction(transaction -> {

            DocumentSnapshot current =
                    transaction.get(requestRef);

            if (!current.exists()) {

                return "NOT_FOUND";
            }

            if (!landlordId.equals(
                    current.getString("landlordId")
            )) {

                return "UNAUTHORIZED";
            }

            String currentStatus =
                    current.getString("status");

            Timestamp appointment =
                    current.getTimestamp("viewingAt");

            if (appointment == null) {

                return "INVALID";
            }

            long appointmentTime =
                    appointment.toDate().getTime();

            // ==================================
            // APPROVE REQUEST
            // ==================================

            if ("Approved".equals(newStatus)) {

                if (!"Pending".equals(currentStatus)) {

                    return "CHANGED";
                }

                if (appointmentTime
                        <= System.currentTimeMillis()) {

                    return "EXPIRED";
                }

                DocumentSnapshot property =
                        transaction.get(propertyRef);

                if (!property.exists()
                        || !"Available".equals(
                        property.getString("availability")
                )) {

                    return "UNAVAILABLE";
                }

                if (!landlordId.equals(
                        property.getString("landlordId")
                )) {

                    return "UNAUTHORIZED";
                }

                String currentTitle =
                        property.getString("propertyTitle");

                if (currentTitle == null
                        || !currentTitle.equals(
                        current.getString("propertyTitle")
                )) {

                    return "PROPERTY_CHANGED";
                }

                // Prevent double booking

                DocumentSnapshot slot =
                        transaction.get(slotRef);

                if (slot.exists()) {

                    return "BOOKED";
                }

                Map<String, Object> reservation =
                        new HashMap<>();

                reservation.put("requestId", requestId);

                transaction.set(
                        slotRef,
                        reservation
                );

                transaction.update(
                        requestRef,
                        "status",
                        "Approved",
                        "updatedAt",
                        FieldValue.serverTimestamp()
                );
                // Notify tenant of approval

                NotificationHelper.createNotification(
                        transaction,
                        tenantId,
                        requestId,
                        propertyId,
                        current.getString("propertyTitle"),
                        NotificationHelper.APPROVED
                );

                return "SUCCESS";
            }

            // ==================================
            // REJECT REQUEST
            // ==================================

            if ("Rejected".equals(newStatus)) {

                if (!"Pending".equals(currentStatus)) {

                    return "CHANGED";
                }

                transaction.update(
                        requestRef,
                        "status",
                        "Rejected",
                        "updatedAt",
                        FieldValue.serverTimestamp()
                );

                transaction.delete(activeRef);
                // Notify tenant of rejection

                NotificationHelper.createNotification(
                        transaction,
                        tenantId,
                        requestId,
                        propertyId,
                        current.getString("propertyTitle"),
                        NotificationHelper.REJECTED
                );

                return "SUCCESS";
            }

            // ==================================
            // COMPLETE APPOINTMENT
            // ==================================

            if ("Completed".equals(newStatus)) {

                if (!"Approved".equals(currentStatus)) {

                    return "CHANGED";
                }

                if (appointmentTime
                        > System.currentTimeMillis()) {

                    return "TOO_EARLY";
                }

                DocumentSnapshot slot =
                        transaction.get(slotRef);

                if (!slot.exists()
                        || !requestId.equals(
                        slot.getString("requestId")
                )) {

                    return "INVALID";
                }

                transaction.update(
                        requestRef,
                        "status",
                        "Completed",
                        "updatedAt",
                        FieldValue.serverTimestamp()
                );

                transaction.delete(activeRef);

                transaction.delete(slotRef);
                // Notify tenant of completed viewing

                NotificationHelper.createNotification(
                        transaction,
                        tenantId,
                        requestId,
                        propertyId,
                        current.getString("propertyTitle"),
                        NotificationHelper.COMPLETED
                );

                return "SUCCESS";
            }

            return "INVALID";

        }).addOnCompleteListener(task -> {

            processingRequests.remove(requestId);

            if (isFinishing() || isDestroyed()) {
                return;
            }

            if (dataLoaded) {
                displayRequests();
            }

            if (!task.isSuccessful()) {

                Log.e(
                        "RentEaseLandlord",
                        "Appointment update failed",
                        task.getException()
                );

                showMessage(
                        "Unable to update appointment. "
                                + "Please check your connection."
                );

                return;
            }

            String result = task.getResult();

            if ("SUCCESS".equals(result)) {

                showMessage(
                        "Appointment "
                                + newStatus.toLowerCase(
                                Locale.ROOT
                        )
                                + " successfully"
                );

            } else if ("BOOKED".equals(result)) {

                showMessage(
                        "This time slot has already been booked "
                                + "by another tenant."
                );

            } else if ("EXPIRED".equals(result)) {

                showMessage(
                        "This appointment time has already passed."
                );

            } else if ("TOO_EARLY".equals(result)) {

                showMessage(
                        "The appointment has not started yet."
                );

            } else if ("UNAVAILABLE".equals(result)) {

                showMessage(
                        "This property is no longer available."
                );

            } else if ("PROPERTY_CHANGED".equals(result)) {

                showMessage(
                        "The property title has changed. "
                                + "Please reject this request and "
                                + "ask the tenant to submit a new one."
                );

            } else if ("CHANGED".equals(result)) {

                showMessage(
                        "This appointment has already been updated."
                );

            } else if ("UNAUTHORIZED".equals(result)) {

                showMessage("Access denied");

            } else {

                showMessage("Invalid appointment record");
            }
        });
    }

    // ==========================================
    // STATUS BADGE DESIGN
    // ==========================================

    private void applyStatusStyle(
            TextView statusView,
            TextView descriptionView,
            String status
    ) {

        String backgroundColour;
        String textColour;
        String description;

        switch (status) {

            case "Pending":

                backgroundColour = "#FEF3C7";
                textColour = "#B45309";

                description =
                        "Waiting for your approval.";

                break;

            case "Approved":

                backgroundColour = "#D1FAE5";
                textColour = "#047857";

                description =
                        "You have approved this appointment.";

                break;

            case "Rejected":

                backgroundColour = "#FEE2E2";
                textColour = "#B91C1C";

                description =
                        "You rejected this viewing request.";

                break;

            case "Cancelled":

                backgroundColour = "#E5E7EB";
                textColour = "#4B5563";

                description =
                        "The tenant cancelled this appointment.";

                break;

            case "Completed":

                backgroundColour = "#DBEAFE";
                textColour = "#1D4ED8";

                description =
                        "This property viewing has been completed.";

                break;

            default:

                backgroundColour = "#E5E7EB";
                textColour = "#4B5563";

                description = "Appointment status unavailable.";

                break;
        }

        GradientDrawable badge =
                new GradientDrawable();

        badge.setShape(GradientDrawable.RECTANGLE);

        badge.setColor(
                Color.parseColor(backgroundColour)
        );

        badge.setCornerRadius(
                24 * getResources()
                        .getDisplayMetrics().density
        );

        statusView.setBackground(badge);

        statusView.setText(status);

        statusView.setTextColor(
                Color.parseColor(textColour)
        );

        descriptionView.setText(description);

        descriptionView.setTextColor(
                Color.parseColor(textColour)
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
    // DATE AND TIME FORMATTING
    // ==========================================

    private String formatDate(Date date) {

        SimpleDateFormat formatter =
                new SimpleDateFormat(
                        "EEEE, dd MMM yyyy",
                        Locale.ENGLISH
                );

        formatter.setTimeZone(malaysiaTimeZone);

        return formatter.format(date);
    }

    private String formatTime(Date date) {

        SimpleDateFormat formatter =
                new SimpleDateFormat(
                        "h:mm a",
                        Locale.ENGLISH
                );

        formatter.setTimeZone(malaysiaTimeZone);

        return formatter.format(date);
    }

    // ==========================================
    // HELPER METHODS
    // ==========================================

    private String getStringValue(
            DocumentSnapshot document,
            String key
    ) {

        String value = document.getString(key);

        return value != null ? value : "";
    }

    private void showMessage(String message) {

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_LONG
        ).show();
    }

    // ==========================================
    // FIREBASE LISTENER LIFECYCLE
    // ==========================================

    @Override
    protected void onStart() {

        super.onStart();

        FirebaseUser user = auth.getCurrentUser();

        if (user == null
                || !user.getUid().equals(landlordId)) {

            finish();

            return;
        }

        loadViewingRequests();
    }

    @Override
    protected void onStop() {

        super.onStop();

        if (viewingListener != null) {

            viewingListener.remove();

            viewingListener = null;
        }
    }
}