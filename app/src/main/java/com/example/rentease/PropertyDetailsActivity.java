package com.example.rentease;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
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
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.Blob;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.Source;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public class PropertyDetailsActivity extends AppCompatActivity {

    // Firebase
    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private FavouriteManager favouriteManager;

    // Property information
    private String propertyId;
    private String propertyTitle = "";
    private String fullAddress = "";
    private String city = "";
    private String state = "";
    private String contactNumber = "";

    private Double latitude;
    private Double longitude;

    private boolean contactConsent = false;
    private boolean propertyLoaded = false;

    private BigDecimal monthlyRent = BigDecimal.ZERO;

    // Image views
    private ImageView ivPropertyImage;
    private LinearLayout layoutNoImage;
    private ProgressBar progressImage;

    // Property details
    private TextView tvPropertyType;
    private TextView tvAvailability;
    private TextView tvPropertyTitle;
    private TextView tvAddress;
    private TextView tvMonthlyRent;
    private TextView tvBedrooms;
    private TextView tvBathrooms;
    private TextView tvFurnishing;
    private TextView tvDescription;

    // Facilities
    private ChipGroup chipGroupFacilities;
    private TextView tvNoFacilities;

    // Rental breakdown
    private TextView tvFirstMonthRent;
    private TextView tvSecurityDeposit;
    private TextView tvUtilityDeposit;
    private TextView tvOtherFees;
    private TextView tvTotalCost;

    // Location
    private TextView tvMapAddress;

    // Landlord information
    private TextView tvLandlordName;
    private TextView tvContactNumber;

    // Buttons
    private MaterialButton btnCall;
    private MaterialButton btnWhatsApp;
    private MaterialButton btnViewMap;
    private MaterialButton btnRequestViewing;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_property_details);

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

        // Initialize Firebase
        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        favouriteManager = new FavouriteManager(this);

        // Retrieve property ID
        propertyId = getIntent().getStringExtra("propertyId");

        if (propertyId == null ||
                propertyId.trim().isEmpty() ||
                propertyId.contains("/")) {

            showMessage("Invalid property information");
            finish();
            return;
        }

        initializeViews();
        setupButtons();
        setActionButtonsEnabled(false);
    }

    // ==========================================
    // ACTIVITY LIFECYCLE
    // ==========================================

    @Override
    protected void onStart() {
        super.onStart();

        if (isFinishing()) {
            return;
        }

        if (auth.getCurrentUser() == null) {

            showMessage("Please log in first");
            finish();
            return;
        }

        favouriteManager.startListening(
                this::refreshFavouriteButton
        );

        loadPropertyDetails();
    }
    // ==========================================
// STOP FAVOURITE LISTENER
// ==========================================

    @Override
    protected void onStop() {
        super.onStop();

        if (favouriteManager != null) {

            favouriteManager.stopListening();
        }
    }

// ==========================================
// REFRESH FAVOURITE BUTTON
// ==========================================

    private void refreshFavouriteButton() {

        ImageView heartButton =
                findViewById(R.id.btnFavourite);

        favouriteManager.updateHeartIcon(
                heartButton,
                propertyId
        );

        if (!propertyLoaded) {
            heartButton.setEnabled(false);
        }
    }

    private void initializeViews() {

        ivPropertyImage =
                findViewById(R.id.ivPropertyImage);

        layoutNoImage =
                findViewById(R.id.layoutNoImage);

        progressImage =
                findViewById(R.id.progressImage);

        tvPropertyType =
                findViewById(R.id.tvPropertyType);

        tvAvailability =
                findViewById(R.id.tvAvailability);

        tvPropertyTitle =
                findViewById(R.id.tvPropertyTitle);

        tvAddress =
                findViewById(R.id.tvAddress);

        tvMonthlyRent =
                findViewById(R.id.tvMonthlyRent);

        tvBedrooms =
                findViewById(R.id.tvBedrooms);

        tvBathrooms =
                findViewById(R.id.tvBathrooms);

        tvFurnishing =
                findViewById(R.id.tvFurnishing);

        tvDescription =
                findViewById(R.id.tvDescription);

        chipGroupFacilities =
                findViewById(R.id.chipGroupFacilities);

        tvNoFacilities =
                findViewById(R.id.tvNoFacilities);

        tvFirstMonthRent =
                findViewById(R.id.tvFirstMonthRent);

        tvSecurityDeposit =
                findViewById(R.id.tvSecurityDeposit);

        tvUtilityDeposit =
                findViewById(R.id.tvUtilityDeposit);

        tvOtherFees =
                findViewById(R.id.tvOtherFees);

        tvTotalCost =
                findViewById(R.id.tvTotalCost);

        tvMapAddress =
                findViewById(R.id.tvMapAddress);

        tvLandlordName =
                findViewById(R.id.tvLandlordName);

        tvContactNumber =
                findViewById(R.id.tvContactNumber);

        btnCall =
                findViewById(R.id.btnCall);

        btnWhatsApp =
                findViewById(R.id.btnWhatsApp);

        btnViewMap =
                findViewById(R.id.btnViewMap);

        btnRequestViewing =
                findViewById(R.id.btnRequestViewing);
    }

    // ==========================================
    // SETUP BUTTONS
    // ==========================================

    private void setupButtons() {

        // Back button
        findViewById(R.id.btnBack)
                .setOnClickListener(v -> finish());

        // Favourite button
        findViewById(R.id.btnFavourite)
                .setOnClickListener(v -> {

                    if (propertyLoaded) {

                        favouriteManager.toggleFavourite(
                                propertyId
                        );
                    }
                });

        // WhatsApp button
        btnWhatsApp.setOnClickListener(v ->
                openWhatsApp()
        );

        // Phone call button
        btnCall.setOnClickListener(v ->
                openPhoneDialer()
        );

        // Google Maps button
        btnViewMap.setOnClickListener(v ->
                openGoogleMaps()
        );


        findViewById(R.id.btnRequestViewing)
                .setOnClickListener(v -> {

                    Intent intent = new Intent(
                            PropertyDetailsActivity.this,
                            RequestViewingActivity.class
                    );

                    intent.putExtra("propertyId", propertyId);

                    startActivity(intent);
                });
    }


    private void loadPropertyDetails() {

        propertyLoaded = false;

        setActionButtonsEnabled(false);

        progressImage.setVisibility(View.VISIBLE);

        layoutNoImage.setVisibility(View.GONE);

        db.collection("properties")
                .document(propertyId)
                .get(Source.SERVER)
                .addOnSuccessListener(this, document -> {

                    if (!document.exists()) {

                        showUnavailableDialog();
                        return;
                    }

                    String availability =
                            getStringValue(
                                    document,
                                    "availability"
                            );

                    if (!"Available".equals(availability)) {

                        showUnavailableDialog();
                        return;
                    }

                    displayPropertyDetails(document);

                    propertyLoaded = true;

                    setActionButtonsEnabled(true);

                })
                .addOnFailureListener(this, e -> {

                    progressImage.setVisibility(View.GONE);

                    if (e instanceof FirebaseFirestoreException) {

                        FirebaseFirestoreException error =
                                (FirebaseFirestoreException) e;

                        if (error.getCode() ==
                                FirebaseFirestoreException.Code
                                        .PERMISSION_DENIED) {

                            showUnavailableDialog();
                            return;
                        }
                    }

                    new AlertDialog.Builder(this)
                            .setTitle("Unable to Load Property")
                            .setMessage(
                                    "Please check your internet " +
                                            "connection and try again."
                            )
                            .setPositiveButton(
                                    "Retry",
                                    (dialog, which) ->
                                            loadPropertyDetails()
                            )
                            .setNegativeButton(
                                    "Back",
                                    (dialog, which) -> finish()
                            )
                            .setCancelable(false)
                            .show();
                });
    }

    // ==========================================
    // DISPLAY PROPERTY INFORMATION
    // ==========================================

    private void displayPropertyDetails(
            DocumentSnapshot document) {

        propertyTitle =
                getStringValue(document, "propertyTitle");

        String propertyType =
                getStringValue(document, "propertyType");

        String description =
                getStringValue(document, "description");

        String address =
                getStringValue(document, "address");

        city =
                getStringValue(document, "city");

        state =
                getStringValue(document, "state");

        String postcode =
                getStringValue(document, "postcode");

        String furnishing =
                getStringValue(document, "furnishing");

        String availability =
                getStringValue(document, "availability");

        String imageUrl =
                getStringValue(document, "imageUrl");

        // Build complete property address
        fullAddress = address + ", " +
                postcode + " " +
                city + ", " +
                state + ", Malaysia";

        // Retrieve GPS coordinates if available
        latitude = document.getDouble("latitude");

        longitude = document.getDouble("longitude");

        // Display basic information
        tvPropertyTitle.setText(propertyTitle);

        tvPropertyType.setText(propertyType);

        tvDescription.setText(description);

        tvAddress.setText(fullAddress);

        tvMapAddress.setText(fullAddress);

        tvFurnishing.setText(furnishing);

        // Availability
        tvAvailability.setText(availability);

        tvAvailability.setBackgroundResource(
                R.drawable.bg_status_available
        );

        tvAvailability.setTextColor(
                Color.parseColor("#064E3B")
        );

        // Bedrooms and bathrooms
        Long bedrooms =
                document.getLong("bedrooms");

        Long bathrooms =
                document.getLong("bathrooms");

        tvBedrooms.setText(
                bedrooms == null
                        ? "-"
                        : String.valueOf(bedrooms)
        );

        tvBathrooms.setText(
                bathrooms == null
                        ? "-"
                        : String.valueOf(bathrooms)
        );

        // Display facilities
        displayFacilities(document);

        // Calculate rental cost
        calculateRentalCost(document);

        // Landlord contact information
        contactConsent = Boolean.TRUE.equals(
                document.getBoolean("contactConsent")
        );

        contactNumber =
                getStringValue(document, "contactNumber");

        tvLandlordName.setText("Property Landlord");

        if (contactConsent && isValidContact()) {

            tvContactNumber.setText(contactNumber);

        } else {

            tvContactNumber.setText(
                    "Contact unavailable"
            );
        }

        // Load property photograph
        if (!imageUrl.isEmpty()) {

            loadPropertyImage();

        } else {

            progressImage.setVisibility(View.GONE);

            layoutNoImage.setVisibility(View.VISIBLE);

            ivPropertyImage.setVisibility(View.GONE);
        }
    }

    // ==========================================
    // RETRIEVE PROPERTY PHOTOGRAPH
    // ==========================================

    private void loadPropertyImage() {

        progressImage.setVisibility(View.VISIBLE);

        layoutNoImage.setVisibility(View.GONE);

        db.collection("properties")
                .document(propertyId)
                .collection("photos")
                .document("cover")
                .get()
                .addOnSuccessListener(this, document -> {

                    progressImage.setVisibility(View.GONE);

                    Object imageData =
                            document.get("imageData");

                    if (document.exists() &&
                            imageData instanceof Blob) {

                        Blob imageBlob =
                                (Blob) imageData;

                        byte[] imageBytes =
                                imageBlob.toBytes();

                        ivPropertyImage.setVisibility(
                                View.VISIBLE
                        );

                        layoutNoImage.setVisibility(
                                View.GONE
                        );

                        Glide.with(this)
                                .load(imageBytes)
                                .centerCrop()
                                .error(R.drawable.ic_gallery)
                                .into(ivPropertyImage);

                    } else {

                        showImagePlaceholder();
                    }

                })
                .addOnFailureListener(this, e -> {

                    showImagePlaceholder();
                });
    }

    private void showImagePlaceholder() {

        progressImage.setVisibility(View.GONE);

        ivPropertyImage.setVisibility(View.GONE);

        layoutNoImage.setVisibility(View.VISIBLE);
    }

    // ==========================================
    // DISPLAY FACILITIES AND AMENITIES
    // ==========================================

    private void displayFacilities(
            DocumentSnapshot document) {

        chipGroupFacilities.removeAllViews();

        Object data = document.get("facilities");

        if (data instanceof List<?>) {

            List<?> facilities = (List<?>) data;

            for (Object facility : facilities) {

                if (!(facility instanceof String)) {
                    continue;
                }

                Chip chip = new Chip(this);

                chip.setText(facility.toString());

                chip.setTextSize(13f);

                chip.setTextColor(
                        Color.parseColor("#064E3B")
                );

                chip.setChipBackgroundColor(
                        ColorStateList.valueOf(
                                Color.parseColor("#D1FAE5")
                        )
                );

                chip.setChipStrokeWidth(0f);

                chip.setCheckable(false);

                chip.setClickable(false);

                chip.setFocusable(false);

                chip.setChipIconResource(
                        R.drawable.ic_check_circle
                );

                chip.setChipIconVisible(true);

                chip.setChipIconTint(
                        ColorStateList.valueOf(
                                Color.parseColor("#059669")
                        )
                );

                chipGroupFacilities.addView(chip);
            }
        }

        if (chipGroupFacilities.getChildCount() == 0) {

            tvNoFacilities.setVisibility(View.VISIBLE);

        } else {

            tvNoFacilities.setVisibility(View.GONE);
        }
    }

    // ==========================================
    // RENTAL COST CALCULATION
    // ==========================================

    private void calculateRentalCost(
            DocumentSnapshot document) {

        monthlyRent =
                getAmount(document, "monthlyRent");

        BigDecimal securityDeposit =
                getAmount(document, "securityDeposit");

        BigDecimal utilityDeposit =
                getAmount(document, "utilityDeposit");

        BigDecimal otherFees =
                getAmount(document, "otherFees");

        // Calculate total move-in cost
        BigDecimal totalCost = monthlyRent
                .add(securityDeposit)
                .add(utilityDeposit)
                .add(otherFees);

        // Display rental amount
        tvMonthlyRent.setText(
                formatMoney(monthlyRent)
        );

        tvFirstMonthRent.setText(
                formatMoney(monthlyRent)
        );

        tvSecurityDeposit.setText(
                formatMoney(securityDeposit)
        );

        tvUtilityDeposit.setText(
                formatMoney(utilityDeposit)
        );

        tvOtherFees.setText(
                formatMoney(otherFees)
        );

        tvTotalCost.setText(
                formatMoney(totalCost)
        );
    }

    // ==========================================
    // WHATSAPP DIRECT CHAT
    // ==========================================

    private void openWhatsApp() {

        if (!propertyLoaded ||
                !contactConsent ||
                !isValidContact()) {

            showMessage(
                    "Landlord contact is unavailable"
            );

            return;
        }

        // Convert Malaysian number to international format
        String whatsappNumber =
                "60" + contactNumber.substring(1);

        // Automatically generate message
        String message =

                "Hi, I found your property on RentEase." +

                        "\n\nProperty: " + propertyTitle +

                        "\nLocation: " + city + ", " + state +

                        "\nMonthly Rental: " +
                        formatMoney(monthlyRent) +

                        "\n\nIs this property still available? " +
                        "I would like to know more details " +
                        "and arrange a viewing." +

                        "\n\nThank you.";

        Uri whatsappUri = Uri.parse(
                        "https://wa.me/" + whatsappNumber
                ).buildUpon()
                .appendQueryParameter("text", message)
                .build();

        Intent intent = new Intent(
                Intent.ACTION_VIEW,
                whatsappUri
        );

        try {

            startActivity(intent);

        } catch (ActivityNotFoundException e) {

            showMessage(
                    "Unable to open WhatsApp or a web browser"
            );
        }
    }

    // ==========================================
    // PHONE DIALLER
    // ==========================================

    private void openPhoneDialer() {

        if (!propertyLoaded ||
                !contactConsent ||
                !isValidContact()) {

            showMessage(
                    "Landlord contact is unavailable"
            );

            return;
        }

        Intent intent = new Intent(
                Intent.ACTION_DIAL
        );

        intent.setData(
                Uri.fromParts(
                        "tel",
                        contactNumber,
                        null
                )
        );

        try {

            startActivity(intent);

        } catch (ActivityNotFoundException e) {

            showMessage(
                    "Phone dialler is unavailable"
            );
        }
    }

    // ==========================================
    // GOOGLE MAPS INTEGRATION
    // ==========================================

    private void openGoogleMaps() {

        if (!propertyLoaded) {
            showMessage("Property information is loading");
            return;
        }

        String query;

        // Prioritize stored coordinates
        if (latitude != null &&
                longitude != null) {

            query = latitude + "," + longitude;

        } else {

            // Search using the property address
            query = fullAddress;
        }

        Uri mapUri = Uri.parse(
                        "https://www.google.com/maps/search/"
                ).buildUpon()
                .appendQueryParameter("api", "1")
                .appendQueryParameter("query", query)
                .build();

        Intent intent = new Intent(
                Intent.ACTION_VIEW,
                mapUri
        );

        try {

            startActivity(intent);

        } catch (ActivityNotFoundException e) {

            showMessage(
                    "Unable to open Google Maps"
            );
        }
    }

    // ==========================================
    // ENABLE OR DISABLE BUTTONS
    // ==========================================

    private void setActionButtonsEnabled(
            boolean enabled) {

        boolean contactAvailable =
                enabled &&
                        contactConsent &&
                        isValidContact();

        btnWhatsApp.setEnabled(contactAvailable);

        btnCall.setEnabled(contactAvailable);

        btnViewMap.setEnabled(enabled);

        btnRequestViewing.setEnabled(enabled);

        if (enabled) {

            refreshFavouriteButton();

        } else {

            findViewById(R.id.btnFavourite)
                    .setEnabled(false);
        }
    }

    // ==========================================
    // PROPERTY UNAVAILABLE
    // ==========================================

    private void showUnavailableDialog() {

        propertyLoaded = false;

        setActionButtonsEnabled(false);

        progressImage.setVisibility(View.GONE);

        new AlertDialog.Builder(this)
                .setTitle("Property Unavailable")
                .setMessage(
                        "This property is no longer available " +
                                "or you do not have permission to view it."
                )
                .setPositiveButton(
                        "Back to Dashboard",
                        (dialog, which) -> finish()
                )
                .setCancelable(false)
                .show();
    }

    // ==========================================
    // HELPER METHODS
    // ==========================================

    private boolean isValidContact() {

        return contactNumber != null &&
                contactNumber.matches("01[0-9]{8,9}");
    }

    private String getStringValue(
            DocumentSnapshot document,
            String field) {

        String value = document.getString(field);

        return value == null ? "" : value;
    }

    private BigDecimal getAmount(
            DocumentSnapshot document,
            String field) {

        Double amount = document.getDouble(field);

        if (amount == null) {
            return BigDecimal.ZERO;
        }

        return BigDecimal.valueOf(amount);
    }

    private String formatMoney(BigDecimal amount) {

        NumberFormat formatter =
                NumberFormat.getNumberInstance(Locale.US);

        formatter.setMinimumFractionDigits(2);
        formatter.setMaximumFractionDigits(2);

        return "RM " + formatter.format(amount);
    }

    private void showMessage(String message) {

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }
}