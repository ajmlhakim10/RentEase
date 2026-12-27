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
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TimeZone;

public class MyViewingsActivity extends AppCompatActivity {

    // ==========================================
    // FIREBASE VARIABLES
    // ==========================================

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    private ListenerRegistration viewingListener;

    private String tenantId;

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

    private final Set<String> cancellingRequests =
            new HashSet<>();

    private String selectedStatus = "All";

    private int renderVersion = 0;

    private boolean dataLoaded = false;

    private final TimeZone malaysiaTimeZone =
            TimeZone.getTimeZone("Asia/Kuala_Lumpur");

    // ==========================================
    // ON CREATE
    // ==========================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);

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

        FirebaseUser currentUser = auth.getCurrentUser();

        if (currentUser == null) {

            showMessage("Please log in first");

            finish();

            return;
        }

        tenantId = currentUser.getUid();

        initializeViews();

        setupButtons();

        setupStatusFilters();
    }

    // ==========================================
    // INITIALIZE VIEWS
    // ==========================================

    private void initializeViews() {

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

                        displayViewings();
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
             i < chipGroupStatus.getChildCount();
             i++) {

            View child = chipGroupStatus.getChildAt(i);

            if (child instanceof Chip) {

                Chip chip = (Chip) child;

                if (chip.isChecked()) {

                    chip.setChipBackgroundColor(
                            android.content.res.ColorStateList.valueOf(
                                    Color.parseColor("#064E3B")
                            )
                    );

                    chip.setTextColor(Color.WHITE);

                } else {

                    chip.setChipBackgroundColor(
                            android.content.res.ColorStateList.valueOf(
                                    Color.WHITE
                            )
                    );

                    chip.setTextColor(
                            Color.parseColor("#374151")
                    );
                }
            }
        }
    }

    // ==========================================
    // LOAD TENANT APPOINTMENTS
    // ==========================================

    private void loadViewings() {

        if (viewingListener != null) {
            return;
        }

        progressBar.setVisibility(View.VISIBLE);

        viewingListener = db.collection("viewingRequests")
                .whereEqualTo("tenantId", tenantId)
                .addSnapshotListener((snapshots, error) -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    progressBar.setVisibility(View.GONE);

                    if (error != null || snapshots == null) {

                        Log.e(
                                "RentEaseViewings",
                                "Failed to load appointments",
                                error
                        );

                        dataLoaded = false;

                        viewingList.clear();

                        viewingContainer.removeAllViews();

                        tvViewingCount.setText("0 Requests");

                        showEmptyState(
                                "Unable to load appointments",
                                "Please check your internet connection."
                        );

                        return;
                    }

                    viewingList.clear();

                    viewingList.addAll(
                            snapshots.getDocuments()
                    );

                    // Newest requests first

                    Collections.sort(
                            viewingList,
                            (first, second) -> {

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

                    displayViewings();
                });
    }

    // ==========================================
    // DISPLAY APPOINTMENTS
    // ==========================================

    private void displayViewings() {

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

            View card = createViewingCard(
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
                        "No viewings yet",
                        "Explore available properties and "
                                + "request your first viewing."
                );

            } else {

                showEmptyState(
                        "No " + selectedStatus.toLowerCase(
                                Locale.ROOT
                        ) + " viewings",

                        "There are no appointments "
                                + "with this status."
                );
            }
        }
    }

    // ==========================================
    // CREATE APPOINTMENT CARD
    // ==========================================

    private View createViewingCard(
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

        TextView tvMessage =
                card.findViewById(R.id.tvMessage);

        TextView tvStatusDescription =
                card.findViewById(R.id.tvStatusDescription);

        LinearLayout layoutMessage =
                card.findViewById(R.id.layoutMessage);

        MaterialButton btnCancelViewing =
                card.findViewById(R.id.btnCancelViewing);

        // Hide landlord-only components

        card.findViewById(R.id.layoutTenantDetails)
                .setVisibility(View.GONE);

        card.findViewById(R.id.layoutLandlordActions)
                .setVisibility(View.GONE);

        card.findViewById(R.id.btnComplete)
                .setVisibility(View.GONE);

        // Retrieve appointment information

        String propertyTitle =
                getStringValue(document, "propertyTitle");

        String propertyId =
                getStringValue(document, "propertyId");

        String status =
                getStringValue(document, "status");

        String message =
                getStringValue(document, "message");

        Timestamp viewingAt =
                document.getTimestamp("viewingAt");

        tvPropertyTitle.setText(propertyTitle);

        tvPropertyLocation.setText("Loading location...");

        // Display appointment status

        applyStatusStyle(
                tvStatus,
                tvStatusDescription,
                status
        );

        // Display appointment time

        if (viewingAt != null) {

            Date startDate = viewingAt.toDate();

            Date endDate = new Date(
                    startDate.getTime()
                            + 30L * 60L * 1000L
            );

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

        // Display optional message

        if (message.trim().isEmpty()) {

            layoutMessage.setVisibility(View.GONE);

        } else {

            layoutMessage.setVisibility(View.VISIBLE);

            tvMessage.setText(message);
        }

        // Load property information

        loadPropertyInformation(
                propertyId,
                tvPropertyLocation,
                ivPropertyPhoto,
                currentVersion
        );

        // Cancellation button

        if ("Pending".equals(status)
                || "Approved".equals(status)) {

            btnCancelViewing.setVisibility(View.VISIBLE);

            boolean cancelling =
                    cancellingRequests.contains(
                            document.getId()
                    );

            btnCancelViewing.setEnabled(!cancelling);

            btnCancelViewing.setText(
                    cancelling
                            ? "Cancelling..."
                            : "Cancel Appointment"
            );

            btnCancelViewing.setOnClickListener(v -> {

                showCancellationDialog(
                        document,
                        btnCancelViewing
                );
            });

        } else {

            btnCancelViewing.setVisibility(View.GONE);
        }

        return card;
    }

    // ==========================================
    // LOAD PROPERTY LOCATION AND PHOTO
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

                    // Retrieve property photo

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
                                            photo.getBlob(
                                                    "imageData"
                                            );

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
    // APPOINTMENT STATUS DESIGN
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
                        "Waiting for landlord approval.";

                break;

            case "Approved":

                backgroundColour = "#D1FAE5";
                textColour = "#047857";

                description =
                        "Your viewing has been approved. "
                                + "Please arrive on time.";

                break;

            case "Rejected":

                backgroundColour = "#FEE2E2";
                textColour = "#B91C1C";

                description =
                        "The landlord declined this request.";

                break;

            case "Cancelled":

                backgroundColour = "#E5E7EB";
                textColour = "#4B5563";

                description =
                        "You cancelled this appointment.";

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
    // CANCELLATION CONFIRMATION
    // ==========================================

    private void showCancellationDialog(
            DocumentSnapshot document,
            MaterialButton button
    ) {

        String title =
                getStringValue(document, "propertyTitle");

        String message =
                "Are you sure you want to cancel "
                        + "your viewing appointment for "
                        + title
                        + "?\n\nYou can submit a new "
                        + "request afterwards.";

        new AlertDialog.Builder(this)

                .setTitle("Cancel Appointment")

                .setMessage(message)

                .setPositiveButton(
                        "Yes, Cancel",
                        (dialog, which) -> {

                            cancelAppointment(
                                    document,
                                    button
                            );
                        }
                )

                .setNegativeButton(
                        "Keep Appointment",
                        null
                )

                .show();
    }

    // ==========================================
    // CANCEL APPOINTMENT IN FIREBASE
    // ==========================================

    private void cancelAppointment(
            DocumentSnapshot document,
            MaterialButton button
    ) {

        String requestId = document.getId();

        if (cancellingRequests.contains(requestId)) {
            return;
        }

        FirebaseUser user = auth.getCurrentUser();

        if (user == null
                || !tenantId.equals(user.getUid())) {

            showMessage("Please log in again");

            finish();

            return;
        }

        String propertyId =
                getStringValue(document, "propertyId");

        String slotId =
                getStringValue(document, "slotId");

        if (propertyId.isEmpty()
                || slotId.isEmpty()
                || propertyId.contains("/")
                || slotId.contains("/")) {

            showMessage("Invalid appointment information");

            return;
        }

        cancellingRequests.add(requestId);

        button.setEnabled(false);

        button.setText("Cancelling...");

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

        db.runTransaction(transaction -> {

            // Retrieve latest appointment status

            DocumentSnapshot current =
                    transaction.get(requestRef);

            if (!current.exists()) {

                return "NOT_FOUND";
            }

            if (!tenantId.equals(
                    current.getString("tenantId")
            )) {

                return "UNAUTHORIZED";
            }

            String status = current.getString("status");

            if (!"Pending".equals(status)
                    && !"Approved".equals(status)) {

                return "INACTIVE";
            }

            // Verify active request record

            DocumentSnapshot active =
                    transaction.get(activeRef);

            if (!active.exists()
                    || !requestId.equals(
                    active.getString("requestId")
            )) {

                return "INVALID_RECORD";
            }

            // Verify approved time slot

            if ("Approved".equals(status)) {

                DocumentSnapshot slot =
                        transaction.get(slotRef);

                if (!slot.exists()
                        || !requestId.equals(
                        slot.getString("requestId")
                )) {

                    return "INVALID_RECORD";
                }
            }

            // Update appointment status

            transaction.update(
                    requestRef,
                    "status",
                    "Cancelled",
                    "updatedAt",
                    FieldValue.serverTimestamp()
            );

            // Release active request

            transaction.delete(activeRef);

            // Release approved viewing slot

            if ("Approved".equals(status)) {

                transaction.delete(slotRef);
            }

// Notify landlord of cancellation

            NotificationHelper.createNotification(
                    transaction,
                    current.getString("landlordId"),
                    requestId,
                    propertyId,
                    current.getString("propertyTitle"),
                    NotificationHelper.CANCELLED
            );

            return "SUCCESS";

        }).addOnCompleteListener(task -> {

            cancellingRequests.remove(requestId);

            if (isFinishing() || isDestroyed()) {
                return;
            }

            button.setEnabled(true);

            button.setText("Cancel Appointment");

            if (!task.isSuccessful()) {

                Log.e(
                        "RentEaseViewings",
                        "Cancellation failed",
                        task.getException()
                );

                showMessage(
                        "Unable to cancel appointment. "
                                + "Please try again."
                );

                if (dataLoaded) {
                    displayViewings();
                }

                return;
            }

            String result = task.getResult();

            if ("SUCCESS".equals(result)) {

                showMessage(
                        "Appointment cancelled successfully"
                );

            } else if ("INACTIVE".equals(result)) {

                showMessage(
                        "This appointment is no longer active"
                );

            } else if ("UNAUTHORIZED".equals(result)) {

                showMessage("Access denied");

            } else if ("INVALID_RECORD".equals(result)) {

                showMessage(
                        "Appointment records do not match. "
                                + "Please refresh and try again."
                );

            } else {

                showMessage("Appointment not found");
            }

            if (dataLoaded) {
                displayViewings();
            }
        });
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
    // REAL-TIME LISTENER LIFECYCLE
    // ==========================================

    @Override
    protected void onStart() {

        super.onStart();

        FirebaseUser user = auth.getCurrentUser();

        if (user == null
                || !user.getUid().equals(tenantId)) {

            finish();

            return;
        }

        loadViewings();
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