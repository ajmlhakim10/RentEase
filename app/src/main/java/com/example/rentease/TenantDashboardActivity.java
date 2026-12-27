package com.example.rentease;

import androidx.activity.OnBackPressedCallback;

import java.util.Calendar;
import java.util.TimeZone;

import java.util.Collections;
import android.graphics.Color;
import android.content.Intent;
import android.location.Location;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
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
import androidx.core.widget.NestedScrollView;

import com.bumptech.glide.Glide;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.chip.ChipGroup;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.Blob;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Source;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TenantDashboardActivity extends AppCompatActivity {
    // INTERNET CONNECTION MONITOR

    private NetworkMonitor networkMonitor;
    // DASHBOARD PROFILE PICTURE

    private ImageView ivDashboardProfile;

    private ListenerRegistration dashboardPhotoListener;
    // ==========================================
// TENANT LOCATION VARIABLES
// ==========================================

    private Double tenantLatitude = null;
    private Double tenantLongitude = null;

    // Dashboard views
    private TextView tvTenantName;
    private TextView tvLocation;
    private EditText etSearch;
    private ChipGroup chipGroupCategory;
    private BottomNavigationView bottomNavigation;
    private NestedScrollView scrollView;

    // Property listing views
    private LinearLayout propertyContainer;
    private LinearLayout layoutEmpty;
    private TextView tvEmptyTitle;
    private TextView tvEmptyMessage;
    private ProgressBar progressBar;

    // Firebase
    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private FavouriteManager favouriteManager;

    private ListenerRegistration propertyListener;

    // User information
    private String fullName = "";
    private String email = "";
    private String phone = "";

    private String selectedCategory = "All";
    // Saved properties mode
    private boolean showingSavedProperties = false;
    // BACK NAVIGATION

    private OnBackPressedCallback dashboardBackCallback;

    private TextView tvPropertySectionTitle;

    private TextView tvDashboardSubtitle;

    private boolean profileLoaded = false;
    private boolean propertiesLoaded = false;

    // Property data
    private final List<DocumentSnapshot> propertyList =
            new ArrayList<>();

    private int renderVersion = 0;
    // ==========================================
// TENANT LOCATION PICKER RESULT
// ==========================================

    private final ActivityResultLauncher<Intent>
            tenantLocationLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {

                        if (result.getResultCode() == RESULT_OK
                                && result.getData() != null) {

                            Intent data = result.getData();

                            double latitude = data.getDoubleExtra(
                                    "latitude",
                                    Double.NaN
                            );

                            double longitude = data.getDoubleExtra(
                                    "longitude",
                                    Double.NaN
                            );

                            if (!isValidCoordinate(latitude, longitude)) {

                                showMessage("Invalid location selected");

                                return;
                            }

                            tenantLatitude = latitude;
                            tenantLongitude = longitude;

                            updateTenantLocationDisplay();

                            displayProperties();

                            showMessage(
                                    "Location updated successfully"
                            );
                        }
                    }
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_tenant_dashboard);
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
                            TenantDashboardActivity.this,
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
                            0
                    );

                    return insets;
                });

        // Initialize Firebase
        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        favouriteManager = new FavouriteManager(this);

        initializeViews();
        // Restore tenant location

        if (savedInstanceState != null
                && savedInstanceState.containsKey("tenantLatitude")
                && savedInstanceState.containsKey("tenantLongitude")) {

            tenantLatitude = savedInstanceState.getDouble(
                    "tenantLatitude"
            );

            tenantLongitude = savedInstanceState.getDouble(
                    "tenantLongitude"
            );
        }

        updateTenantLocationDisplay();

        if (auth.getCurrentUser() == null) {

            returnToWelcome();
            return;
        }
        setupBackNavigation();

        setupBottomNavigation();
        setupCategoryFilter();
        setupSearch();
        setupButtons();
        if (savedInstanceState != null &&
                savedInstanceState.getBoolean("showingSaved", false)) {

            bottomNavigation.setSelectedItemId(R.id.nav_saved);
        }
    }
    // ==========================================
// SHOW HOME PAGE
// ==========================================

    private void showHomePage() {

        showingSavedProperties = false;
        dashboardBackCallback.setEnabled(false);

        tvPropertySectionTitle.setText(
                "Recommended for you"
        );

        tvDashboardSubtitle.setText(
                "Where would you like to live?"
        );

        etSearch.setHint(
                "Search city, area or property"
        );

        // Show home page components
        findViewById(R.id.btnCalculator)
                .setVisibility(View.VISIBLE);

        findViewById(R.id.btnLocation)
                .setVisibility(View.VISIBLE);

        findViewById(R.id.btnSeeAll)
                .setVisibility(View.VISIBLE);

        // Reset filters
        selectedCategory = "All";

        chipGroupCategory.check(R.id.chipAll);

        etSearch.setText("");

        etSearch.clearFocus();

        if (propertiesLoaded) {

            filterProperties();
        }

        scrollView.smoothScrollTo(0, 0);
    }

// ==========================================
// SHOW SAVED PROPERTIES PAGE
// ==========================================

    private void showSavedPage() {

        showingSavedProperties = true;
        dashboardBackCallback.setEnabled(true);

        tvPropertySectionTitle.setText(
                "Saved Properties"
        );

        tvDashboardSubtitle.setText(
                "Your favourite rental properties."
        );

        etSearch.setHint(
                "Search saved properties..."
        );

        // Hide unnecessary home components
        findViewById(R.id.btnCalculator)
                .setVisibility(View.GONE);

        findViewById(R.id.btnLocation)
                .setVisibility(View.GONE);

        findViewById(R.id.btnSeeAll)
                .setVisibility(View.GONE);

        // Reset filters
        selectedCategory = "All";

        chipGroupCategory.check(R.id.chipAll);

        etSearch.setText("");

        etSearch.clearFocus();

        if (propertiesLoaded) {

            filterProperties();
        }

        scrollView.smoothScrollTo(0, 0);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {

        super.onSaveInstanceState(outState);
        if (tenantLatitude != null
                && tenantLongitude != null) {

            outState.putDouble(
                    "tenantLatitude",
                    tenantLatitude
            );

            outState.putDouble(
                    "tenantLongitude",
                    tenantLongitude
            );
        }

        outState.putBoolean(
                "showingSaved",
                showingSavedProperties
        );
    }

    // ==========================================
    // INITIALIZE VIEWS
    // ==========================================

    private void initializeViews() {
        tvPropertySectionTitle =
                findViewById(R.id.tvPropertySectionTitle);

        tvDashboardSubtitle =
                findViewById(R.id.tvDashboardSubtitle);

        tvTenantName =
                findViewById(R.id.tvTenantName);

        tvLocation =
                findViewById(R.id.tvLocation);

        etSearch =
                findViewById(R.id.etSearch);

        chipGroupCategory =
                findViewById(R.id.chipGroupCategory);

        bottomNavigation =
                findViewById(R.id.bottomNavigation);

        scrollView =
                findViewById(R.id.scrollView);

        propertyContainer =
                findViewById(R.id.propertyContainer);

        layoutEmpty =
                findViewById(R.id.layoutEmpty);

        tvEmptyTitle =
                findViewById(R.id.tvEmptyTitle);

        tvEmptyMessage =
                findViewById(R.id.tvEmptyMessage);

        progressBar =
                findViewById(R.id.progressBar);

        layoutEmpty.setVisibility(View.GONE);
        progressBar.setVisibility(View.VISIBLE);
    }

    // ==========================================
    // ACTIVITY LIFECYCLE
    // ==========================================

    @Override
    protected void onStart() {
        super.onStart();
        if (networkMonitor != null) {

            networkMonitor.startMonitoring();
        }
        loadDashboardProfilePhoto();
        NotificationBadgeHelper.listenForUnreadNotifications(this);

        FirebaseUser user = auth.getCurrentUser();

        if (user == null) {

            returnToWelcome();
            return;
        }

        if (!profileLoaded) {

            loadTenantProfile();

        } else {

            refreshTenantGreeting();

            favouriteManager.startListening(
                    this::refreshFavouriteIcons
            );

            loadAvailableProperties();
        }
    }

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
        if (favouriteManager != null) {

            favouriteManager.stopListening();
        }

        if (propertyListener != null) {

            propertyListener.remove();
            propertyListener = null;
        }

        renderVersion++;
    }
    // ==========================================
// REFRESH TENANT DASHBOARD GREETING
// ==========================================

    private void refreshTenantGreeting() {

        FirebaseUser user = auth.getCurrentUser();

        if (user == null) {
            return;
        }

        db.collection("users")
                .document(user.getUid())
                .get()
                .addOnSuccessListener(this, document -> {

                    if (!document.exists()) {
                        return;
                    }

                    fullName = getStringValue(
                            document,
                            "fullName"
                    );

                    phone = getStringValue(
                            document,
                            "phone"
                    );

                    if (fullName.trim().isEmpty()) {

                        fullName = "Tenant";
                    }

                    String firstName =
                            fullName.trim().split("\\s+")[0];

                    tvTenantName.setText(
                            getTimeGreeting() + ", "
                                    + firstName + "!"
                    );
                });
    }

    // ==========================================
    // LOAD TENANT PROFILE
    // ==========================================

    private void loadTenantProfile() {

        FirebaseUser user = auth.getCurrentUser();

        if (user == null) {

            returnToWelcome();
            return;
        }

        db.collection("users")
                .document(user.getUid())
                .get(Source.SERVER)
                .addOnSuccessListener(this, document -> {

                    if (!document.exists()) {

                        showMessage("User profile not found");

                        logoutUser();
                        return;
                    }

                    String role = document.getString("role");

                    if (!"Tenant".equals(role)) {

                        showMessage("Access denied");

                        logoutUser();
                        return;
                    }

                    fullName = getStringValue(
                            document,
                            "fullName"
                    );

                    email = getStringValue(
                            document,
                            "email"
                    );

                    phone = getStringValue(
                            document,
                            "phone"
                    );

                    if (fullName.trim().isEmpty()) {

                        fullName = "Tenant";
                    }

                    String firstName =
                            fullName.trim().split("\\s+")[0];

                    tvTenantName.setText(
                            getTimeGreeting() + ", " + firstName + "!"
                    );

                    profileLoaded = true;

                    favouriteManager.startListening(
                            this::refreshFavouriteIcons
                    );

                    loadAvailableProperties();

                })
                .addOnFailureListener(this, e -> {

                    progressBar.setVisibility(View.GONE);

                    new AlertDialog.Builder(this)
                            .setTitle("Connection Error")
                            .setMessage(
                                    "Unable to load your profile. " +
                                            "Please check your internet connection."
                            )
                            .setPositiveButton(
                                    "Retry",
                                    (dialog, which) ->
                                            loadTenantProfile()
                            )
                            .setNegativeButton(
                                    "Log Out",
                                    (dialog, which) ->
                                            logoutUser()
                            )
                            .setCancelable(false)
                            .show();
                });
    }

    // ==========================================
    // LOAD AVAILABLE PROPERTIES
    // ==========================================

    private void loadAvailableProperties() {

        if (propertyListener != null) {

            propertyListener.remove();
        }

        progressBar.setVisibility(View.VISIBLE);

        layoutEmpty.setVisibility(View.GONE);

        propertiesLoaded = false;

        propertyListener = db.collection("properties")

                // Only retrieve available properties
                .whereEqualTo("availability", "Available")

                .addSnapshotListener((snapshots, error) -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    progressBar.setVisibility(View.GONE);

                    if (error != null || snapshots == null) {

                        showPropertyError();
                        return;
                    }

                    propertyList.clear();

                    propertyList.addAll(
                            snapshots.getDocuments()
                    );

                    // Show newest properties first
                    propertyList.sort((first, second) -> {

                        Timestamp firstDate =
                                first.getTimestamp("createdAt");

                        Timestamp secondDate =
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

                    propertiesLoaded = true;

                    displayProperties();
                });
    }
    // ==========================================
// UPDATE TENANT LOCATION DISPLAY
// ==========================================

    private void updateTenantLocationDisplay() {

        TextView locationLabel =
                findViewById(R.id.tvLocation);

        if (tenantLatitude != null
                && tenantLongitude != null) {

            locationLabel.setText("Selected location");

        } else {

            locationLabel.setText("Select your location");
        }
    }

// ==========================================
// VALIDATE GPS COORDINATES
// ==========================================

    private boolean isValidCoordinate(
            Double latitude,
            Double longitude
    ) {

        return latitude != null
                && longitude != null
                && latitude >= -90
                && latitude <= 90
                && longitude >= -180
                && longitude <= 180;
    }

// ==========================================
// CALCULATE PROPERTY DISTANCE
// ==========================================

    private String getPropertyDistance(
            DocumentSnapshot document
    ) {

        Double propertyLatitude =
                document.getDouble("latitude");

        Double propertyLongitude =
                document.getDouble("longitude");

        if (!isValidCoordinate(
                tenantLatitude,
                tenantLongitude
        ) || !isValidCoordinate(
                propertyLatitude,
                propertyLongitude
        )) {

            return "";
        }

        float[] results = new float[1];

        Location.distanceBetween(
                tenantLatitude,
                tenantLongitude,
                propertyLatitude,
                propertyLongitude,
                results
        );

        float distanceInMetres = results[0];

        if (distanceInMetres < 1000) {

            return String.format(
                    Locale.US,
                    "%.0f m away",
                    distanceInMetres
            );
        }

        return String.format(
                Locale.US,
                "%.1f km away",
                distanceInMetres / 1000.0
        );
    }
    // ==========================================
// GET NUMERIC PROPERTY DISTANCE
// ==========================================

    private double getDistanceInMetres(
            DocumentSnapshot document
    ) {

        Double propertyLatitude =
                document.getDouble("latitude");

        Double propertyLongitude =
                document.getDouble("longitude");

        if (!isValidCoordinate(
                tenantLatitude,
                tenantLongitude
        ) || !isValidCoordinate(
                propertyLatitude,
                propertyLongitude
        )) {

            return Double.MAX_VALUE;
        }

        float[] results = new float[1];

        Location.distanceBetween(
                tenantLatitude,
                tenantLongitude,
                propertyLatitude,
                propertyLongitude,
                results
        );

        return results[0];
    }

// ==========================================
// SORT PROPERTIES BY NEAREST DISTANCE
// ==========================================

    private void sortPropertiesByDistance() {

        if (!isValidCoordinate(
                tenantLatitude,
                tenantLongitude
        )) {

            return;
        }

        Collections.sort(
                propertyList,
                (property1, property2) -> {

                    double distance1 =
                            getDistanceInMetres(property1);

                    double distance2 =
                            getDistanceInMetres(property2);

                    return Double.compare(
                            distance1,
                            distance2
                    );
                }
        );
    }

    private void displayProperties() {

        sortPropertiesByDistance();

        renderVersion++;

        propertyContainer.removeAllViews();

        layoutEmpty.setVisibility(View.GONE);

        for (DocumentSnapshot document : propertyList) {

            createPropertyCard(document, renderVersion);
        }

        filterProperties();
    }

    // ==========================================
    // CREATE TENANT PROPERTY CARD
    // ==========================================

    private void createPropertyCard(
            DocumentSnapshot document,
            int currentVersion) {

        View card = getLayoutInflater().inflate(
                R.layout.item_tenant_property,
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

        TextView tvFurnishing =
                card.findViewById(R.id.tvFurnishing);

        // Retrieve property details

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

        String furnishing = getStringValue(
                document, "furnishing"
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

        // Display property information

        tvPropertyTitle.setText(title);

        tvPropertyType.setText(type);

        // Display property location and distance

        String distance = getPropertyDistance(document);

        String locationText = city + ", " + state;

        if (!distance.isEmpty()) {

            locationText += " • " + distance;
        }

        tvPropertyLocation.setText(locationText);

        tvFurnishing.setText(furnishing);

        // Format rental price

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

        // Bedrooms

        if (bedrooms != null) {

            tvBedrooms.setText(
                    bedrooms +
                            (bedrooms == 1
                                    ? " Bedroom"
                                    : " Bedrooms")
            );
        }

        // Bathrooms

        if (bathrooms != null) {

            tvBathrooms.setText(
                    bathrooms +
                            (bathrooms == 1
                                    ? " Bathroom"
                                    : " Bathrooms")
            );
        }

        // Retrieve property photograph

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

        // Favourite button

        ImageView btnFavourite =
                card.findViewById(R.id.btnFavourite);

        favouriteManager.updateHeartIcon(
                btnFavourite,
                document.getId()
        );

        btnFavourite.setOnClickListener(v -> {

            favouriteManager.toggleFavourite(
                    document.getId()
            );
        });

        // Open full property details page

        card.findViewById(R.id.btnViewDetails)
                .setOnClickListener(v -> {

                    Intent intent = new Intent(
                            TenantDashboardActivity.this,
                            PropertyDetailsActivity.class
                    );

                    intent.putExtra(
                            "propertyId",
                            document.getId()
                    );

                    startActivity(intent);
                });

        // Add card to dashboard

        propertyContainer.addView(card);
    }

    // ==========================================
    // RETRIEVE PROPERTY PHOTOGRAPH
    // ==========================================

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
// REFRESH FAVOURITE HEART ICONS
// ==========================================

    private void refreshFavouriteIcons() {

        int count = Math.min(
                propertyList.size(),
                propertyContainer.getChildCount()
        );

        for (int i = 0; i < count; i++) {

            DocumentSnapshot document =
                    propertyList.get(i);

            View card =
                    propertyContainer.getChildAt(i);

            ImageView heartButton =
                    card.findViewById(R.id.btnFavourite);

            favouriteManager.updateHeartIcon(
                    heartButton,
                    document.getId()
            );
        }

        // Automatically refresh saved properties
        if (propertiesLoaded) {

            filterProperties();
        }
    }
    private void setupSearch() {

        etSearch.addTextChangedListener(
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

                        if (propertiesLoaded) {

                            filterProperties();
                        }
                    }

                    @Override
                    public void afterTextChanged(Editable s) {
                    }
                }
        );

        // Hide keyboard when search is pressed

        etSearch.setOnEditorActionListener(
                (v, actionId, event) -> {

                    if (actionId == EditorInfo.IME_ACTION_SEARCH) {

                        InputMethodManager keyboard =
                                (InputMethodManager)
                                        getSystemService(
                                                INPUT_METHOD_SERVICE
                                        );

                        if (keyboard != null) {

                            keyboard.hideSoftInputFromWindow(
                                    etSearch.getWindowToken(),
                                    0
                            );
                        }

                        etSearch.clearFocus();

                        return true;
                    }

                    return false;
                });
    }

    // ==========================================
    // PROPERTY CATEGORY SELECTION
    // ==========================================

    private void setupCategoryFilter() {

        chipGroupCategory.setOnCheckedStateChangeListener(
                (group, checkedIds) -> {

                    if (checkedIds.isEmpty()) {
                        return;
                    }

                    int checkedId = checkedIds.get(0);

                    if (checkedId == R.id.chipAll) {

                        selectedCategory = "All";

                    } else if (checkedId == R.id.chipHouse) {

                        selectedCategory = "House";

                    } else if (checkedId == R.id.chipRoom) {

                        selectedCategory = "Room";

                    } else if (checkedId == R.id.chipApartment) {

                        selectedCategory = "Apartment";

                    } else if (checkedId == R.id.chipCondo) {

                        selectedCategory = "Condominium";
                    }

                    if (propertiesLoaded) {

                        filterProperties();
                    }
                });
    }
    // ==========================================
// DISPLAY DYNAMIC EMPTY STATE
// ==========================================

    private void showEmptyState(
            int iconResource,
            String title,
            String message,
            String buttonText,
            View.OnClickListener action) {

        ImageView ivEmptyIcon =
                findViewById(R.id.ivEmptyIcon);

        android.widget.Button btnEmptyAction =
                findViewById(R.id.btnEmptyAction);

        propertyContainer.setVisibility(View.GONE);

        layoutEmpty.setVisibility(View.VISIBLE);

        ivEmptyIcon.setImageResource(iconResource);

        tvEmptyTitle.setText(title);

        tvEmptyMessage.setText(message);

        if (buttonText != null && action != null) {

            btnEmptyAction.setText(buttonText);

            btnEmptyAction.setVisibility(View.VISIBLE);

            btnEmptyAction.setOnClickListener(action);

        } else {

            btnEmptyAction.setVisibility(View.GONE);

            btnEmptyAction.setOnClickListener(null);
        }
    }

    // ==========================================
    // COMBINED SEARCH AND CATEGORY FILTER
    // ==========================================

    private void filterProperties() {

        String keyword = etSearch.getText()
                .toString()
                .trim()
                .toLowerCase(Locale.ROOT);

        // Wait for favourites to load
        // WAIT FOR SAVED PROPERTIES TO LOAD

        if (showingSavedProperties &&
                !favouriteManager.isLoaded()) {

            showEmptyState(
                    R.drawable.ic_favourite,
                    "Loading your favourites",
                    "Please wait while we retrieve your saved properties.",
                    null,
                    null
            );

            return;
        }

        propertyContainer.setVisibility(View.VISIBLE);

        int resultCount = 0;

        int totalSavedAvailable = 0;

        for (int i = 0; i < propertyList.size(); i++) {

            DocumentSnapshot document =
                    propertyList.get(i);

            View card =
                    propertyContainer.getChildAt(i);

            if (card == null) {
                continue;
            }

            String propertyId = document.getId();

            String propertyType =
                    getStringValue(
                            document,
                            "propertyType"
                    );

            // Check favourite status
            boolean isFavourite =
                    favouriteManager.isFavourite(propertyId);

            if (isFavourite) {

                totalSavedAvailable++;
            }

            // Combine searchable information
            String searchableText = (

                    getStringValue(
                            document, "propertyTitle"
                    ) + " " +

                            getStringValue(
                                    document, "propertyType"
                            ) + " " +

                            getStringValue(
                                    document, "address"
                            ) + " " +

                            getStringValue(
                                    document, "city"
                            ) + " " +

                            getStringValue(
                                    document, "state"
                            ) + " " +

                            getStringValue(
                                    document, "postcode"
                            ) + " " +

                            getStringValue(
                                    document, "furnishing"
                            )

            ).toLowerCase(Locale.ROOT);

            // Search condition
            boolean matchesSearch =
                    searchableText.contains(keyword);

            // Category condition
            boolean matchesCategory =
                    selectedCategory.equals("All") ||
                            selectedCategory.equalsIgnoreCase(
                                    propertyType
                            );

            // Saved properties condition
            boolean matchesSaved =
                    !showingSavedProperties || isFavourite;

            // Apply all conditions
            if (matchesSearch &&
                    matchesCategory &&
                    matchesSaved) {

                card.setVisibility(View.VISIBLE);

                resultCount++;

            } else {

                card.setVisibility(View.GONE);
            }
        }

        // Update section title
        if (showingSavedProperties) {

            tvPropertySectionTitle.setText(
                    "Saved Properties (" + resultCount + ")"
            );

        } else if (!keyword.isEmpty() ||
                !selectedCategory.equals("All")) {

            tvPropertySectionTitle.setText(
                    "Search Results (" + resultCount + ")"
            );

        } else {

            tvPropertySectionTitle.setText(
                    "Recommended for you"
            );
        }

        // Handle empty results
        if (resultCount == 0) {

            layoutEmpty.setVisibility(View.VISIBLE);

            if (showingSavedProperties &&
                    totalSavedAvailable == 0) {

                showEmptyState(
                        R.drawable.ic_favourite,
                        "No available saved properties",
                        "Found a place you like? Tap the heart icon " +
                                "to save it here.",
                        "Explore Properties",
                        v -> {

                            com.google.android.material.bottomnavigation
                                    .BottomNavigationView navigation =
                                    findViewById(R.id.bottomNavigation);

                            navigation.setSelectedItemId(R.id.nav_home);
                        }
                );

            } else if (propertyList.isEmpty()) {

                showEmptyState(
                        R.drawable.ic_apartment,
                        "No properties available yet",
                        "New rental listings will appear here " +
                                "as soon as landlords publish them.",
                        null,
                        null
                );

            } else {

                showEmptyState(
                        R.drawable.ic_search,
                        "No matching properties",
                        "Try another location, keyword or property type.",
                        "Clear Filters",
                        v -> {

                            etSearch.setText("");

                            selectedCategory = "All";

                            chipGroupCategory.check(R.id.chipAll);

                            etSearch.clearFocus();

                            if (propertiesLoaded) {
                                filterProperties();
                            }
                        }
                );
            }

        } else {

            layoutEmpty.setVisibility(View.GONE);
        }
    }

    // ==========================================
    // QUICK PROPERTY DETAILS
    // ==========================================

    private void showQuickPropertyDetails(
            DocumentSnapshot document) {

        String title = getStringValue(
                document, "propertyTitle"
        );

        String description = getStringValue(
                document, "description"
        );

        String address = getStringValue(
                document, "address"
        );

        String city = getStringValue(
                document, "city"
        );

        String state = getStringValue(
                document, "state"
        );

        Double rent = document.getDouble("monthlyRent");

        NumberFormat formatter =
                NumberFormat.getNumberInstance(Locale.US);

        String formattedRent = rent == null
                ? "-"
                : formatter.format(rent);

        String details =

                "Monthly Rent\nRM " +
                        formattedRent +

                        "\n\nLocation\n" +
                        address + ", " +
                        city + ", " +
                        state +

                        "\n\nDescription\n" +
                        description;

        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(details)
                .setPositiveButton("Close", null)
                .show();
    }

    // ==========================================
    // DASHBOARD BUTTONS
    // ==========================================

    private void setupButtons() {

        // Connect notification centre

        NotificationBadgeHelper.setupButton(this);

        findViewById(R.id.btnLocation)
                .setOnClickListener(v -> {

                    Intent intent = new Intent(
                            TenantDashboardActivity.this,
                            LocationPickerActivity.class
                    );

                    if (tenantLatitude != null
                            && tenantLongitude != null) {

                        intent.putExtra(
                                "latitude",
                                tenantLatitude.doubleValue()
                        );

                        intent.putExtra(
                                "longitude",
                                tenantLongitude.doubleValue()
                        );
                    }

                    tenantLocationLauncher.launch(intent);
                });

        // Open Rental Cost Calculator
        findViewById(R.id.btnCalculator)
                .setOnClickListener(v -> {

                    Intent intent = new Intent(
                            TenantDashboardActivity.this,
                            RentalCalculatorActivity.class
                    );

                    startActivity(intent);
                });

        // Reset search and filters

        findViewById(R.id.btnSeeAll)
                .setOnClickListener(v -> {

                    etSearch.setText("");

                    selectedCategory = "All";

                    chipGroupCategory.check(R.id.chipAll);

                    if (propertiesLoaded) {

                        filterProperties();
                    }

                    etSearch.clearFocus();
                });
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
    // ==========================================
// DASHBOARD BACK NAVIGATION
// ==========================================

    private void setupBackNavigation() {

        dashboardBackCallback =
                new OnBackPressedCallback(false) {

                    @Override
                    public void handleOnBackPressed() {

                        bottomNavigation.setSelectedItemId(
                                R.id.nav_home
                        );
                    }
                };

        getOnBackPressedDispatcher().addCallback(
                this,
                dashboardBackCallback
        );
    }

    // ==========================================
    // BOTTOM NAVIGATION
    // ==========================================

    private void setupBottomNavigation() {

        bottomNavigation.setSelectedItemId(R.id.nav_home);

        bottomNavigation.setOnItemSelectedListener(item -> {

            int id = item.getItemId();

            // HOME PAGE
            if (id == R.id.nav_home) {

                showHomePage();
                return true;
            }

            // EXPLORE MAP
         else if (id == R.id.nav_explore) {

            Intent intent = new Intent(
                    TenantDashboardActivity.this,
                    ExploreMapActivity.class
            );

            // Pass the tenant's selected location
            if (tenantLatitude != null
                    && tenantLongitude != null) {

                intent.putExtra(
                        "latitude",
                        tenantLatitude.doubleValue()
                );

                intent.putExtra(
                        "longitude",
                        tenantLongitude.doubleValue()
                );
            }

            startActivity(intent);

            return false;
        }

            // SAVED PROPERTIES
            else if (id == R.id.nav_saved) {

                showSavedPage();
                return true;
            }

            // VIEWING APPOINTMENTS
            else if (id == R.id.nav_viewings) {

                Intent intent = new Intent(
                        TenantDashboardActivity.this,
                        MyViewingsActivity.class
                );

                startActivity(intent);

                return false;
            }

            // USER PROFILE
            else if (id == R.id.nav_profile) {

                Intent intent = new Intent(
                        TenantDashboardActivity.this,
                        ProfileActivity.class
                );

                startActivity(intent);

                return false;
            }

            return false;
        });

        // Scroll to the top when selected again
        bottomNavigation.setOnItemReselectedListener(item -> {

            scrollView.smoothScrollTo(0, 0);
        });
    }

    // ==========================================
    // ERROR HANDLING
    // ==========================================

    private void showPropertyError() {

        propertiesLoaded = false;

        renderVersion++;

        propertyList.clear();

        propertyContainer.removeAllViews();

        progressBar.setVisibility(View.GONE);

        showEmptyState(
                R.drawable.ic_apartment,
                "Unable to load properties",
                "Check your internet connection and try again.",
                "Retry",
                v -> loadAvailableProperties()
        );
    }

    // ==========================================
    // USER PROFILE
    // ==========================================

    private void showProfileDialog() {

        String profileDetails =
                "Full Name\n" + fullName +
                        "\n\nEmail Address\n" + email +
                        "\n\nPhone Number\n" + phone +
                        "\n\nAccount Type\nTenant";

        new AlertDialog.Builder(this)
                .setTitle("My Profile")
                .setMessage(profileDetails)
                .setPositiveButton("Close", null)
                .setNegativeButton("Log Out", (dialog, which) -> {

                    showLogoutDialog();

                })
                .show();
    }

    // ==========================================
    // LOGOUT CONFIRMATION
    // ==========================================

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
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void logoutUser() {

        if (propertyListener != null) {

            propertyListener.remove();
            propertyListener = null;
        }

        auth.signOut();

        returnToWelcome();
    }

    private void returnToWelcome() {

        Intent intent = new Intent(
                this,
                MainActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }

    // ==========================================
    // HELPER METHODS
    // ==========================================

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