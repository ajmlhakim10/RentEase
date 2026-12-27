package com.example.rentease;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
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

import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.Blob;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Source;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

public class RequestViewingActivity extends AppCompatActivity {

    // ==========================================
    // FIREBASE VARIABLES
    // ==========================================

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    private String propertyId;
    private String landlordId;
    private String tenantId;

    private String tenantName;
    private String tenantPhone;
    private String propertyTitle;

    // ==========================================
    // INTERFACE VARIABLES
    // ==========================================

    private ImageView ivPropertyPhoto;

    private TextView tvPropertyType;
    private TextView tvPropertyTitle;
    private TextView tvPropertyLocation;
    private TextView tvMonthlyRent;

    private TextView tvSelectedDate;
    private TextView tvSelectedTime;

    private TextView tvTenantName;
    private TextView tvTenantPhone;
    private TextView tvCharacterCount;

    private EditText etMessage;

    private MaterialButton btnSubmitRequest;
    private MaterialButton btnCancel;

    private ProgressBar progressBar;

    // ==========================================
    // APPOINTMENT VARIABLES
    // ==========================================

    private final TimeZone malaysiaTimeZone =
            TimeZone.getTimeZone("Asia/Kuala_Lumpur");

    private Calendar selectedDate;

    private Long selectedTimeMillis;

    private boolean tenantLoaded = false;
    private boolean propertyLoaded = false;
    private boolean submitting = false;

    // ==========================================
    // ON CREATE
    // ==========================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);

        setContentView(R.layout.activity_request_viewing);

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

        propertyId = getIntent().getStringExtra("propertyId");

        if (currentUser == null) {

            showMessage("Please log in first");

            finish();

            return;
        }

        if (propertyId == null
                || propertyId.trim().isEmpty()
                || propertyId.contains("/")) {

            showMessage("Invalid property");

            finish();

            return;
        }

        tenantId = currentUser.getUid();

        initializeViews();

        setupButtons();

        setupCharacterCounter();

        restoreAppointment(savedInstanceState);

        loadTenantInformation();

        loadPropertyInformation();
    }

    // ==========================================
    // INITIALIZE VIEWS
    // ==========================================

    private void initializeViews() {

        ivPropertyPhoto =
                findViewById(R.id.ivPropertyPhoto);

        tvPropertyType =
                findViewById(R.id.tvPropertyType);

        tvPropertyTitle =
                findViewById(R.id.tvPropertyTitle);

        tvPropertyLocation =
                findViewById(R.id.tvPropertyLocation);

        tvMonthlyRent =
                findViewById(R.id.tvMonthlyRent);

        tvSelectedDate =
                findViewById(R.id.tvSelectedDate);

        tvSelectedTime =
                findViewById(R.id.tvSelectedTime);

        tvTenantName =
                findViewById(R.id.tvTenantName);

        tvTenantPhone =
                findViewById(R.id.tvTenantPhone);

        tvCharacterCount =
                findViewById(R.id.tvCharacterCount);

        etMessage =
                findViewById(R.id.etMessage);

        btnSubmitRequest =
                findViewById(R.id.btnSubmitRequest);

        btnCancel =
                findViewById(R.id.btnCancel);

        progressBar =
                findViewById(R.id.progressBar);

        btnSubmitRequest.setEnabled(false);

        progressBar.setVisibility(View.VISIBLE);
    }

    // ==========================================
    // SETUP BUTTONS
    // ==========================================

    private void setupButtons() {

        findViewById(R.id.btnBack)
                .setOnClickListener(v -> {

                    if (!submitting) {
                        finish();
                    }
                });

        btnCancel.setOnClickListener(v -> finish());

        findViewById(R.id.btnSelectDate)
                .setOnClickListener(v -> {

                    showDatePicker();
                });

        findViewById(R.id.btnSelectTime)
                .setOnClickListener(v -> {

                    showTimePicker();
                });

        btnSubmitRequest.setOnClickListener(v -> {

            validateRequest();
        });
    }

    // ==========================================
    // LOAD TENANT INFORMATION
    // ==========================================

    private void loadTenantInformation() {

        db.collection("users")
                .document(tenantId)
                .get(Source.SERVER)
                .addOnSuccessListener(this, document -> {

                    if (!document.exists()) {

                        showMessage("Tenant profile not found");

                        finish();

                        return;
                    }

                    String role = document.getString("role");

                    if (!"Tenant".equals(role)) {

                        showMessage(
                                "Only tenants can request viewings"
                        );

                        finish();

                        return;
                    }

                    tenantName =
                            document.getString("fullName");

                    tenantPhone =
                            document.getString("phone");

                    if (tenantName == null
                            || tenantName.trim().isEmpty()
                            || tenantPhone == null
                            || tenantPhone.trim().isEmpty()) {

                        showMessage(
                                "Please complete your profile first"
                        );

                        finish();

                        return;
                    }

                    tvTenantName.setText(tenantName);

                    tvTenantPhone.setText(tenantPhone);

                    tenantLoaded = true;

                    updateLoadingState();
                })
                .addOnFailureListener(this, error -> {

                    showMessage(
                            "Unable to load tenant information"
                    );

                    finish();
                });
    }

    // ==========================================
    // LOAD PROPERTY INFORMATION
    // ==========================================

    private void loadPropertyInformation() {

        db.collection("properties")
                .document(propertyId)
                .get(Source.SERVER)
                .addOnSuccessListener(this, document -> {

                    if (!document.exists()) {

                        showMessage("Property not found");

                        finish();

                        return;
                    }

                    String availability =
                            document.getString("availability");

                    if (!"Available".equals(availability)) {

                        showMessage(
                                "This property is no longer available"
                        );

                        finish();

                        return;
                    }

                    landlordId =
                            document.getString("landlordId");

                    propertyTitle =
                            document.getString("propertyTitle");

                    if (landlordId == null
                            || propertyTitle == null
                            || landlordId.equals(tenantId)) {

                        showMessage("Invalid property information");

                        finish();

                        return;
                    }

                    String propertyType =
                            getStringValue(
                                    document,
                                    "propertyType"
                            );

                    String city =
                            getStringValue(document, "city");

                    String state =
                            getStringValue(document, "state");

                    Double rent =
                            document.getDouble("monthlyRent");

                    tvPropertyType.setText(
                            propertyType.toUpperCase(Locale.ROOT)
                    );

                    tvPropertyTitle.setText(propertyTitle);

                    tvPropertyLocation.setText(
                            city + ", " + state
                    );

                    tvMonthlyRent.setText(
                            String.format(
                                    Locale.US,
                                    "RM %,.0f / month",
                                    rent != null ? rent : 0.0
                            )
                    );

                    loadPropertyPhoto();

                    propertyLoaded = true;

                    updateLoadingState();
                })
                .addOnFailureListener(this, error -> {

                    showMessage(
                            "Unable to load property information"
                    );

                    finish();
                });
    }

    // ==========================================
    // LOAD PROPERTY PHOTO
    // ==========================================

    private void loadPropertyPhoto() {

        db.collection("properties")
                .document(propertyId)
                .collection("photos")
                .document("cover")
                .get()
                .addOnSuccessListener(this, document -> {

                    if (document.exists()) {

                        Blob imageData =
                                document.getBlob("imageData");

                        if (imageData != null) {

                            Glide.with(this)
                                    .load(imageData.toBytes())
                                    .centerCrop()
                                    .placeholder(
                                            R.drawable.ic_apartment
                                    )
                                    .error(
                                            R.drawable.ic_apartment
                                    )
                                    .into(ivPropertyPhoto);
                        }
                    }
                })
                .addOnFailureListener(this, error -> {

                    ivPropertyPhoto.setImageResource(
                            R.drawable.ic_apartment
                    );
                });
    }

    // ==========================================
    // DATE PICKER
    // ==========================================

    private void showDatePicker() {

        Calendar today =
                Calendar.getInstance(malaysiaTimeZone);

        Calendar initialDate = selectedDate != null
                ? selectedDate
                : today;

        DatePickerDialog dialog =
                new DatePickerDialog(
                        this,
                        (view, year, month, day) -> {

                            Calendar chosen =
                                    Calendar.getInstance(
                                            malaysiaTimeZone
                                    );

                            chosen.clear();

                            chosen.set(
                                    year,
                                    month,
                                    day,
                                    0,
                                    0,
                                    0
                            );

                            Calendar startOfToday =
                                    Calendar.getInstance(
                                            malaysiaTimeZone
                                    );

                            startOfToday.set(
                                    Calendar.HOUR_OF_DAY,
                                    0
                            );

                            startOfToday.set(Calendar.MINUTE, 0);
                            startOfToday.set(Calendar.SECOND, 0);
                            startOfToday.set(Calendar.MILLISECOND, 0);

                            if (chosen.before(startOfToday)) {

                                showMessage(
                                        "Past dates are not allowed"
                                );

                                return;
                            }

                            selectedDate = chosen;

                            selectedTimeMillis = null;

                            tvSelectedDate.setText(
                                    formatDate(
                                            selectedDate.getTime()
                                    )
                            );

                            tvSelectedDate.setTextColor(
                                    getColor(R.color.primary_dark)
                            );

                            tvSelectedTime.setText(
                                    "Select viewing time"
                            );

                            tvSelectedTime.setTextColor(
                                    getColor(R.color.text_secondary)
                            );
                        },
                        initialDate.get(Calendar.YEAR),
                        initialDate.get(Calendar.MONTH),
                        initialDate.get(Calendar.DAY_OF_MONTH)
                );

        Calendar minimumDate = Calendar.getInstance();

        minimumDate.clear();

        minimumDate.set(
                today.get(Calendar.YEAR),
                today.get(Calendar.MONTH),
                today.get(Calendar.DAY_OF_MONTH)
        );

        dialog.getDatePicker().setMinDate(
                minimumDate.getTimeInMillis()
        );

        dialog.show();
    }

    // ==========================================
    // TIME SLOT PICKER
    // ==========================================

    private void showTimePicker() {

        if (selectedDate == null) {

            showMessage("Please select a date first");

            return;
        }

        List<String> timeLabels = new ArrayList<>();

        List<Long> timeValues = new ArrayList<>();

        // Viewing hours: 9:00 AM to 6:00 PM
        // Last appointment starts at 5:30 PM

        for (int hour = 9; hour < 18; hour++) {

            for (int minute = 0;
                 minute < 60;
                 minute += 30) {

                Calendar slot =
                        (Calendar) selectedDate.clone();

                slot.set(Calendar.HOUR_OF_DAY, hour);
                slot.set(Calendar.MINUTE, minute);
                slot.set(Calendar.SECOND, 0);
                slot.set(Calendar.MILLISECOND, 0);

                if (slot.getTimeInMillis()
                        <= System.currentTimeMillis()) {

                    continue;
                }

                timeLabels.add(
                        formatTime(slot.getTime())
                );

                timeValues.add(
                        slot.getTimeInMillis()
                );
            }
        }

        if (timeLabels.isEmpty()) {

            showMessage(
                    "No remaining time slots. Select another date."
            );

            return;
        }

        String[] options =
                timeLabels.toArray(new String[0]);

        new AlertDialog.Builder(this)
                .setTitle("Select Viewing Time")

                .setItems(options, (dialog, which) -> {

                    selectedTimeMillis =
                            timeValues.get(which);

                    tvSelectedTime.setText(
                            timeLabels.get(which)
                    );

                    tvSelectedTime.setTextColor(
                            getColor(R.color.primary_dark)
                    );
                })

                .setNegativeButton("Cancel", null)

                .show();
    }

    // ==========================================
    // MESSAGE CHARACTER COUNTER
    // ==========================================

    private void setupCharacterCounter() {

        etMessage.addTextChangedListener(
                new TextWatcher() {

                    @Override
                    public void beforeTextChanged(
                            CharSequence s,
                            int start,
                            int count,
                            int after
                    ) {
                    }

                    @Override
                    public void onTextChanged(
                            CharSequence s,
                            int start,
                            int before,
                            int count
                    ) {

                        tvCharacterCount.setText(
                                s.length() + "/500"
                        );
                    }

                    @Override
                    public void afterTextChanged(
                            Editable s
                    ) {
                    }
                }
        );
    }

    // ==========================================
    // VALIDATE APPOINTMENT
    // ==========================================

    private void validateRequest() {

        if (submitting || !tenantLoaded || !propertyLoaded) {
            return;
        }

        if (selectedDate == null) {

            showMessage("Please select a viewing date");

            return;
        }

        if (selectedTimeMillis == null) {

            showMessage("Please select a viewing time");

            return;
        }

        if (selectedTimeMillis <= System.currentTimeMillis()) {

            showMessage(
                    "Please select a future appointment"
            );

            return;
        }

        String message =
                etMessage.getText().toString().trim();

        if (message.length() > 500) {

            etMessage.setError(
                    "Maximum 500 characters allowed"
            );

            return;
        }

        showConfirmationDialog(message);
    }

    // ==========================================
    // CONFIRM APPOINTMENT
    // ==========================================

    private void showConfirmationDialog(
            String message
    ) {

        String details =
                "Property: " + propertyTitle
                        + "\n\nDate: "
                        + formatDate(
                        new Date(selectedTimeMillis)
                )
                        + "\nTime: "
                        + formatTime(
                        new Date(selectedTimeMillis)
                )
                        + " MYT"
                        + "\n\nYour name and phone number "
                        + "will be shared with the landlord."
                        + "\n\nSubmit this viewing request?";

        new AlertDialog.Builder(this)

                .setTitle("Confirm Viewing Request")

                .setMessage(details)

                .setPositiveButton(
                        "Submit",
                        (dialog, which) -> {

                            submitViewingRequest(message);
                        }
                )

                .setNegativeButton("Cancel", null)

                .show();
    }

    // ==========================================
    // SUBMIT APPOINTMENT TO FIREBASE
    // ==========================================

    private void submitViewingRequest(
            String message
    ) {

        if (submitting || selectedTimeMillis == null) {
            return;
        }

        if (selectedTimeMillis <= System.currentTimeMillis()) {

            showMessage("Selected time has already passed");

            return;
        }

        FirebaseUser user = auth.getCurrentUser();

        if (user == null
                || !tenantId.equals(user.getUid())) {

            showMessage("Please log in again");

            finish();

            return;
        }

        submitting = true;

        updateLoadingState();

        long appointmentTime = selectedTimeMillis;

        String slotId = String.valueOf(appointmentTime);

        // Main appointment document

        DocumentReference requestRef =
                db.collection("viewingRequests")
                        .document();

        // Prevent duplicate active requests

        DocumentReference activeRef =
                db.collection("activeViewings")
                        .document(propertyId)
                        .collection("tenants")
                        .document(tenantId);

        // Check approved appointment slot

        DocumentReference slotRef =
                db.collection("viewingSlots")
                        .document(propertyId)
                        .collection("times")
                        .document(slotId);

        // Property reference

        DocumentReference propertyRef =
                db.collection("properties")
                        .document(propertyId);

        // Appointment information

        Map<String, Object> appointment =
                new HashMap<>();

        appointment.put("propertyId", propertyId);

        appointment.put("propertyTitle", propertyTitle);

        appointment.put("landlordId", landlordId);

        appointment.put("tenantId", tenantId);

        appointment.put("tenantName", tenantName);

        appointment.put("tenantPhone", tenantPhone);

        appointment.put(
                "viewingAt",
                new Timestamp(new Date(appointmentTime))
        );

        appointment.put("slotId", slotId);

        appointment.put("message", message);

        appointment.put("status", "Pending");

        appointment.put(
                "createdAt",
                FieldValue.serverTimestamp()
        );

        appointment.put(
                "updatedAt",
                FieldValue.serverTimestamp()
        );

        Map<String, Object> activeRequest =
                new HashMap<>();

        activeRequest.put(
                "requestId",
                requestRef.getId()
        );

        // Atomic Firebase transaction

        db.runTransaction(transaction -> {

            DocumentSnapshot activeDocument =
                    transaction.get(activeRef);

            if (activeDocument.exists()) {

                return "DUPLICATE";
            }

            DocumentSnapshot slotDocument =
                    transaction.get(slotRef);

            if (slotDocument.exists()) {

                return "BOOKED";
            }

            DocumentSnapshot propertyDocument =
                    transaction.get(propertyRef);

            if (!propertyDocument.exists()
                    || !"Available".equals(
                    propertyDocument.getString("availability")
            )) {

                return "UNAVAILABLE";
            }

            if (!landlordId.equals(
                    propertyDocument.getString("landlordId")
            ) || !propertyTitle.equals(
                    propertyDocument.getString("propertyTitle")
            )) {

                return "CHANGED";
            }

            transaction.set(requestRef, appointment);

            transaction.set(activeRef, activeRequest);
            // Notify landlord of new viewing request

            NotificationHelper.createNotification(
                    transaction,
                    landlordId,
                    requestRef.getId(),
                    propertyId,
                    propertyTitle,
                    NotificationHelper.PENDING
            );

            return "SUCCESS";

        }).addOnCompleteListener(task -> {

            if (isFinishing() || isDestroyed()) {
                return;
            }

            submitting = false;

            updateLoadingState();

            if (!task.isSuccessful()) {

                showMessage(
                        "Unable to submit request. "
                                + "Check your connection and property availability."
                );

                android.util.Log.e(
                        "RentEaseViewing",
                        "Viewing request failed",
                        task.getException()
                );

                return;
            }

            String result = task.getResult();

            if ("SUCCESS".equals(result)) {

                showSuccessDialog();

            } else if ("DUPLICATE".equals(result)) {

                showMessage(
                        "You already have an active viewing "
                                + "request for this property."
                );

            } else if ("BOOKED".equals(result)) {

                showMessage(
                        "This time slot has already been booked. "
                                + "Please select another time."
                );

                selectedTimeMillis = null;

                tvSelectedTime.setText(
                        "Select viewing time"
                );

            } else if ("UNAVAILABLE".equals(result)) {

                showMessage(
                        "This property is no longer available"
                );

            } else if ("CHANGED".equals(result)) {

                showMessage(
                        "Property details have changed. "
                                + "Please reopen the property."
                );

                finish();
            }
        });
    }

    // ==========================================
    // SUCCESS DIALOG
    // ==========================================

    private void showSuccessDialog() {

        btnSubmitRequest.setEnabled(false);

        new AlertDialog.Builder(this)

                .setTitle("Viewing Request Submitted")

                .setMessage(
                        "Your viewing request has been sent "
                                + "to the landlord successfully."
                                + "\n\nStatus: Pending"
                                + "\n\nYou can track your request "
                                + "through My Viewings."
                )

                .setCancelable(false)

                .setPositiveButton(
                        "Done",
                        (dialog, which) -> {

                            setResult(RESULT_OK);

                            finish();
                        }
                )

                .show();
    }

    // ==========================================
    // LOADING STATE
    // ==========================================

    private void updateLoadingState() {

        boolean loading =
                !tenantLoaded || !propertyLoaded || submitting;

        progressBar.setVisibility(
                loading ? View.VISIBLE : View.GONE
        );

        btnSubmitRequest.setEnabled(!loading);

        btnSubmitRequest.setText(
                submitting
                        ? "Submitting..."
                        : "Submit Viewing Request"
        );

        btnCancel.setEnabled(!submitting);

        etMessage.setEnabled(!submitting);

        findViewById(R.id.btnSelectDate)
                .setEnabled(!submitting);

        findViewById(R.id.btnSelectTime)
                .setEnabled(!submitting);
    }

    // ==========================================
    // DATE AND TIME FORMATTING
    // ==========================================

    private String formatDate(Date date) {

        SimpleDateFormat formatter =
                new SimpleDateFormat(
                        "EEE, dd MMM yyyy",
                        Locale.ENGLISH
                );

        formatter.setTimeZone(malaysiaTimeZone);

        return formatter.format(date);
    }

    private String formatTime(Date date) {

        SimpleDateFormat formatter =
                new SimpleDateFormat(
                        "hh:mm a",
                        Locale.ENGLISH
                );

        formatter.setTimeZone(malaysiaTimeZone);

        return formatter.format(date);
    }

    // ==========================================
    // SAVE AND RESTORE APPOINTMENT
    // ==========================================

    @Override
    protected void onSaveInstanceState(Bundle outState) {

        super.onSaveInstanceState(outState);

        if (selectedDate != null) {

            outState.putLong(
                    "selectedDate",
                    selectedDate.getTimeInMillis()
            );
        }

        if (selectedTimeMillis != null) {

            outState.putLong(
                    "selectedTime",
                    selectedTimeMillis
            );
        }
    }

    private void restoreAppointment(Bundle savedState) {

        if (savedState == null) {
            return;
        }

        if (savedState.containsKey("selectedDate")) {

            selectedDate =
                    Calendar.getInstance(malaysiaTimeZone);

            selectedDate.setTimeInMillis(
                    savedState.getLong("selectedDate")
            );

            tvSelectedDate.setText(
                    formatDate(selectedDate.getTime())
            );

            tvSelectedDate.setTextColor(
                    getColor(R.color.primary_dark)
            );
        }

        if (savedState.containsKey("selectedTime")) {

            selectedTimeMillis =
                    savedState.getLong("selectedTime");

            tvSelectedTime.setText(
                    formatTime(new Date(selectedTimeMillis))
            );

            tvSelectedTime.setTextColor(
                    getColor(R.color.primary_dark)
            );
        }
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
}