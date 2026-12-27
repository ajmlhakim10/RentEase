package com.example.rentease;

import androidx.appcompat.app.AlertDialog;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.WriteBatch;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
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

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.Blob;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ManageListingsActivity extends AppCompatActivity {

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    private ListenerRegistration propertyListener;

    private LinearLayout propertyContainer;
    private LinearLayout layoutEmpty;

    private EditText etSearchProperty;

    private TextView tvPropertyCount;
    private TextView tvEmptyTitle;
    private TextView tvEmptyMessage;

    private ProgressBar progressBar;

    private final List<DocumentSnapshot> propertyList =
            new ArrayList<>();

    private boolean dataLoaded = false;

    private int renderVersion = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_manage_listings);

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

        initializeViews();

        setupButtons();

        setupSearch();
    }


    private void initializeViews() {

        propertyContainer =
                findViewById(R.id.propertyContainer);

        layoutEmpty =
                findViewById(R.id.layoutEmpty);

        etSearchProperty =
                findViewById(R.id.etSearchProperty);

        tvPropertyCount =
                findViewById(R.id.tvPropertyCount);

        tvEmptyTitle =
                findViewById(R.id.tvEmptyTitle);

        tvEmptyMessage =
                findViewById(R.id.tvEmptyMessage);

        progressBar =
                findViewById(R.id.progressBar);
    }


    @Override
    protected void onStart() {
        super.onStart();

        FirebaseUser user = auth.getCurrentUser();

        if (user == null) {

            showMessage("Please log in first");
            finish();
            return;
        }

        loadProperties(user.getUid());
    }

    @Override
    protected void onStop() {
        super.onStop();

        if (propertyListener != null) {

            propertyListener.remove();
            propertyListener = null;
        }

        renderVersion++;
    }


    private void setupButtons() {

        findViewById(R.id.btnBack)
                .setOnClickListener(v -> finish());

        findViewById(R.id.btnAddProperty)
                .setOnClickListener(v -> openAddProperty());

        findViewById(R.id.btnAddFirstProperty)
                .setOnClickListener(v -> openAddProperty());
    }

    private void openAddProperty() {

        Intent intent = new Intent(
                ManageListingsActivity.this,
                AddPropertyActivity.class
        );

        startActivity(intent);
    }


    private void loadProperties(String landlordId) {

        progressBar.setVisibility(View.VISIBLE);

        layoutEmpty.setVisibility(View.GONE);

        dataLoaded = false;

        propertyListener = db.collection("properties")
                .whereEqualTo("landlordId", landlordId)
                .addSnapshotListener((snapshots, error) -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    progressBar.setVisibility(View.GONE);

                    if (error != null || snapshots == null) {

                        showLoadError();
                        return;
                    }

                    propertyList.clear();

                    propertyList.addAll(
                            snapshots.getDocuments()
                    );

                    propertyList.sort((first, second) -> {

                        com.google.firebase.Timestamp firstDate =
                                first.getTimestamp("createdAt");

                        com.google.firebase.Timestamp secondDate =
                                second.getTimestamp("createdAt");

                        if (firstDate == null &&
                                secondDate == null) {
                            return 0;
                        }

                        if (firstDate == null) {
                            return 1;
                        }

                        if (secondDate == null) {
                            return -1;
                        }

                        return secondDate.compareTo(firstDate);
                    });

                    dataLoaded = true;

                    displayProperties();
                });
    }


    private void displayProperties() {

        renderVersion++;

        propertyContainer.removeAllViews();

        layoutEmpty.setVisibility(View.GONE);

        for (DocumentSnapshot document : propertyList) {

            createPropertyCard(document, renderVersion);
        }

        filterProperties();
    }


    private void createPropertyCard(
            DocumentSnapshot document,
            int currentVersion) {

        View card = getLayoutInflater().inflate(
                R.layout.item_landlord_property,
                propertyContainer,
                false
        );

        ImageView ivPropertyImage =
                card.findViewById(R.id.ivPropertyImage);

        LinearLayout layoutNoImage =
                card.findViewById(R.id.layoutNoImage);

        ProgressBar progressImage =
                card.findViewById(R.id.progressImage);

        TextView tvPropertyTitle =
                card.findViewById(R.id.tvPropertyTitle);

        TextView tvPropertyType =
                card.findViewById(R.id.tvPropertyType);

        TextView tvPropertyLocation =
                card.findViewById(R.id.tvPropertyLocation);

        TextView tvMonthlyRent =
                card.findViewById(R.id.tvMonthlyRent);

        TextView tvBedrooms =
                card.findViewById(R.id.tvBedrooms);

        TextView tvBathrooms =
                card.findViewById(R.id.tvBathrooms);

        TextView tvAvailability =
                card.findViewById(R.id.tvAvailability);

        String title = getStringValue(
                document, "propertyTitle"
        );

        String type = getStringValue(
                document, "propertyType"
        );

        String city = getStringValue(
                document, "city"
        );

        String state = getStringValue(
                document, "state"
        );

        String availability = getStringValue(
                document, "availability"
        );

        String imageUrl = getStringValue(
                document, "imageUrl"
        );

        Double monthlyRent =
                document.getDouble("monthlyRent");

        Long bedrooms =
                document.getLong("bedrooms");

        Long bathrooms =
                document.getLong("bathrooms");

        tvPropertyTitle.setText(title);

        tvPropertyType.setText(type);

        tvPropertyLocation.setText(
                city + ", " + state
        );

        NumberFormat numberFormat =
                NumberFormat.getNumberInstance(Locale.US);

        numberFormat.setMaximumFractionDigits(2);

        if (monthlyRent != null) {

            tvMonthlyRent.setText(
                    "RM " + numberFormat.format(monthlyRent)
            );

        } else {

            tvMonthlyRent.setText("RM -");
        }

        if (bedrooms != null) {

            tvBedrooms.setText(
                    bedrooms + (bedrooms == 1
                            ? " Bedroom"
                            : " Bedrooms")
            );
        }

        if (bathrooms != null) {

            tvBathrooms.setText(
                    bathrooms + (bathrooms == 1
                            ? " Bathroom"
                            : " Bathrooms")
            );
        }

        if ("Available".equals(availability)) {

            tvAvailability.setText("Available");

            tvAvailability.setBackgroundResource(
                    R.drawable.bg_status_available
            );

            tvAvailability.setTextColor(
                    Color.parseColor("#064E3B")
            );

        } else {

            tvAvailability.setText("Rented");

            tvAvailability.setBackgroundResource(
                    R.drawable.bg_status_rented
            );

            tvAvailability.setTextColor(
                    Color.parseColor("#B91C1C")
            );
        }

        if (!imageUrl.isEmpty()) {

            loadPropertyImage(
                    document,
                    ivPropertyImage,
                    layoutNoImage,
                    progressImage,
                    currentVersion
            );

        } else {

            ivPropertyImage.setVisibility(View.GONE);
            layoutNoImage.setVisibility(View.VISIBLE);
            progressImage.setVisibility(View.GONE);
        }

        card.findViewById(R.id.btnEditProperty)
                .setOnClickListener(v -> {

                    Intent intent = new Intent(
                            ManageListingsActivity.this,
                            AddPropertyActivity.class
                    );

                    intent.putExtra(
                            "propertyId",
                            document.getId()
                    );

                    startActivity(intent);
                });

        card.findViewById(R.id.btnDeleteProperty)
                .setOnClickListener(v -> {

                    showDeleteConfirmation(document);

                });

        propertyContainer.addView(card);
    }


    private void loadPropertyImage(
            DocumentSnapshot property,
            ImageView imageView,
            LinearLayout placeholder,
            ProgressBar imageProgress,
            int currentVersion) {

        imageProgress.setVisibility(View.VISIBLE);
        placeholder.setVisibility(View.GONE);
        imageView.setVisibility(View.GONE);

        property.getReference()
                .collection("photos")
                .document("cover")
                .get()
                .addOnSuccessListener(this, photoDocument -> {

                    if (currentVersion != renderVersion) {
                        return;
                    }

                    imageProgress.setVisibility(View.GONE);

                    Object imageData =
                            photoDocument.get("imageData");

                    if (photoDocument.exists()
                            && imageData instanceof Blob) {

                        Blob imageBlob = (Blob) imageData;

                        byte[] imageBytes =
                                imageBlob.toBytes();

                        imageView.setVisibility(View.VISIBLE);

                        placeholder.setVisibility(View.GONE);

                        Glide.with(this)
                                .load(imageBytes)
                                .centerCrop()
                                .error(R.drawable.ic_gallery)
                                .into(imageView);

                    } else {

                        placeholder.setVisibility(View.VISIBLE);
                        imageView.setVisibility(View.GONE);
                    }

                })
                .addOnFailureListener(this, e -> {

                    if (currentVersion != renderVersion) {
                        return;
                    }

                    imageProgress.setVisibility(View.GONE);

                    placeholder.setVisibility(View.VISIBLE);

                    imageView.setVisibility(View.GONE);
                });
    }
    // ==========================================
// DELETE PROPERTY CONFIRMATION
// ==========================================

    private void showDeleteConfirmation(
            DocumentSnapshot document) {

        String propertyTitle =
                document.getString("propertyTitle");

        AlertDialog dialog =
                new AlertDialog.Builder(this)
                        .setTitle("Delete Property?")
                        .setMessage(
                                "Are you sure you want to delete " +
                                        "this property?" +

                                        "\n\n" + propertyTitle +

                                        "\n\nThe property information and " +
                                        "photograph will be permanently deleted." +

                                        "\n\nThis action cannot be undone."
                        )
                        .setPositiveButton(
                                "Delete",
                                (dialogInterface, which) ->
                                        deleteProperty(document)
                        )
                        .setNegativeButton(
                                "Cancel",
                                null
                        )
                        .create();

        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setTextColor(
                        Color.parseColor("#DC2626")
                );

        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
                .setTextColor(
                        Color.parseColor("#064E3B")
                );
    }

// ==========================================
// DELETE PROPERTY FROM FIRESTORE
// ==========================================

    private void deleteProperty(
            DocumentSnapshot document) {

        FirebaseUser user = auth.getCurrentUser();

        // Check login session
        if (user == null) {

            showMessage("Please log in again");
            finish();
            return;
        }

        // Verify property ownership
        String landlordId =
                document.getString("landlordId");

        if (!user.getUid().equals(landlordId)) {

            showMessage(
                    "You cannot delete another landlord's property"
            );

            return;
        }

        // Property document reference
        DocumentReference propertyRef =
                document.getReference();

        // Property photograph reference
        DocumentReference photoRef =
                propertyRef.collection("photos")
                        .document("cover");

        // Create Firebase batch
        WriteBatch batch = db.batch();

        // Delete associated photo document
        batch.delete(photoRef);

        // Delete property document
        batch.delete(propertyRef);

        // Execute both operations together
        batch.commit()
                .addOnSuccessListener(this, unused -> {

                    showMessage(
                            "Property deleted successfully"
                    );

                })
                .addOnFailureListener(this, e -> {

                    showMessage(
                            "Unable to delete property. " +
                                    "Please try again."
                    );

                });
    }

    private void setupSearch() {

        etSearchProperty.addTextChangedListener(
                new TextWatcher() {

                    @Override
                    public void beforeTextChanged(
                            CharSequence s,
                            int start,
                            int count,
                            int after) {
                    }

                    @Override
                    public void onTextChanged(
                            CharSequence s,
                            int start,
                            int before,
                            int count) {

                        if (dataLoaded) {
                            filterProperties();
                        }
                    }

                    @Override
                    public void afterTextChanged(
                            Editable s) {
                    }
                }
        );
    }


    private void filterProperties() {

        String keyword = etSearchProperty.getText()
                .toString()
                .trim()
                .toLowerCase(Locale.ROOT);

        int resultCount = 0;

        for (int i = 0; i < propertyList.size(); i++) {

            DocumentSnapshot document =
                    propertyList.get(i);

            View card = propertyContainer.getChildAt(i);

            String searchableText = (

                    getStringValue(
                            document, "propertyTitle"
                    ) + " " +

                            getStringValue(
                                    document, "propertyType"
                            ) + " " +

                            getStringValue(
                                    document, "city"
                            ) + " " +

                            getStringValue(
                                    document, "state"
                            ) + " " +

                            getStringValue(
                                    document, "address"
                            ) + " " +

                            getStringValue(
                                    document, "availability"
                            )

            ).toLowerCase(Locale.ROOT);

            if (searchableText.contains(keyword)) {

                card.setVisibility(View.VISIBLE);

                resultCount++;

            } else {

                card.setVisibility(View.GONE);
            }
        }

        tvPropertyCount.setText(
                resultCount + (resultCount == 1
                        ? " Listing"
                        : " Listings")
        );

        if (resultCount == 0) {

            layoutEmpty.setVisibility(View.VISIBLE);

            if (propertyList.isEmpty()) {

                tvEmptyTitle.setText(
                        "No properties yet"
                );

                tvEmptyMessage.setText(
                        "Start advertising your rental property today."
                );

                findViewById(R.id.btnAddFirstProperty)
                        .setVisibility(View.VISIBLE);

            } else {

                tvEmptyTitle.setText(
                        "No properties found"
                );

                tvEmptyMessage.setText(
                        "Try searching with another keyword."
                );

                findViewById(R.id.btnAddFirstProperty)
                        .setVisibility(View.GONE);
            }

        } else {

            layoutEmpty.setVisibility(View.GONE);
        }
    }


    private void showLoadError() {

        dataLoaded = false;
        renderVersion++;

        propertyList.clear();

        propertyContainer.removeAllViews();

        layoutEmpty.setVisibility(View.VISIBLE);

        tvPropertyCount.setText("- Listings");

        tvEmptyTitle.setText("Unable to load properties");

        tvEmptyMessage.setText(
                "Check your internet connection and reopen this page."
        );

        findViewById(R.id.btnAddFirstProperty)
                .setVisibility(View.GONE);
    }


    private String getStringValue(
            DocumentSnapshot document,
            String field) {

        String value = document.getString(field);

        return value == null ? "" : value;
    }

    private void showMessage(String message) {

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }
}