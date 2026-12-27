package com.example.rentease;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.location.Location;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.bumptech.glide.Glide;
import com.google.android.material.card.MaterialCardView;

import com.google.firebase.firestore.Blob;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import org.maplibre.android.MapLibre;
import org.maplibre.android.annotations.Icon;
import org.maplibre.android.annotations.IconFactory;
import org.maplibre.android.annotations.Marker;
import org.maplibre.android.annotations.MarkerOptions;
import org.maplibre.android.camera.CameraUpdateFactory;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.geometry.LatLngBounds;
import org.maplibre.android.maps.MapLibreMap;
import org.maplibre.android.maps.MapView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ExploreMapActivity extends AppCompatActivity {

    // ==========================================
    // MAP VARIABLES
    // ==========================================

    private MapView mapView;
    private MapLibreMap mapLibreMap;

    private FirebaseFirestore db;

    private ListenerRegistration propertyListener;

    private boolean mapReady = false;
    private boolean activityStarted = false;
    private boolean initialCameraSet = false;

    private Double tenantLatitude;
    private Double tenantLongitude;

    private static final double DEFAULT_LATITUDE = 3.0738;
    private static final double DEFAULT_LONGITUDE = 101.5183;

    private static final String MAP_STYLE =
            "https://tiles.openfreemap.org/styles/liberty";

    // ==========================================
    // INTERFACE VARIABLES
    // ==========================================

    private EditText etSearch;

    private TextView tvPropertyCount;
    private TextView tvEmptyState;
    private TextView tvPropertyType;
    private TextView tvPropertyTitle;
    private TextView tvPropertyLocation;
    private TextView tvDistance;
    private TextView tvMonthlyRent;

    private ImageView ivPropertyPhoto;

    private ProgressBar progressBar;

    private MaterialCardView cardPropertyPreview;

    private DocumentSnapshot selectedProperty;

    private int photoRequestVersion = 0;

    // ==========================================
    // PROPERTY COLLECTIONS
    // ==========================================

    private final List<DocumentSnapshot> propertyList =
            new ArrayList<>();

    private final Map<Marker, DocumentSnapshot> markerProperties =
            new HashMap<>();

    private final Map<String, Icon> priceIcons =
            new HashMap<>();

    // ==========================================
    // LOCATION PICKER RESULT
    // ==========================================

    private final ActivityResultLauncher<Intent>
            locationLauncher =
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

                            if (!isValidCoordinate(
                                    latitude,
                                    longitude
                            )) {
                                return;
                            }

                            tenantLatitude = latitude;
                            tenantLongitude = longitude;

                            hidePropertyPreview();

                            if (mapReady) {

                                initialCameraSet = true;

                                mapLibreMap.animateCamera(
                                        CameraUpdateFactory.newLatLngZoom(
                                                new LatLng(
                                                        tenantLatitude,
                                                        tenantLongitude
                                                ),
                                                14.0
                                        ),
                                        800
                                );
                            }

                            showMessage("Location updated");
                        }
                    }
            );

    // ==========================================
    // ON CREATE
    // ==========================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        MapLibre.getInstance(this);

        EdgeToEdge.enable(this);

        setContentView(R.layout.activity_explore_map);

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

        db = FirebaseFirestore.getInstance();

        initializeViews();

        receiveTenantLocation(savedInstanceState);

        mapView.onCreate(savedInstanceState);

        setupButtons();

        setupSearch();

        initializeMap();
    }

    // ==========================================
    // INITIALIZE VIEWS
    // ==========================================

    private void initializeViews() {

        mapView = findViewById(R.id.mapView);

        etSearch = findViewById(R.id.etSearch);

        tvPropertyCount =
                findViewById(R.id.tvPropertyCount);

        tvEmptyState =
                findViewById(R.id.tvEmptyState);

        tvPropertyType =
                findViewById(R.id.tvPropertyType);

        tvPropertyTitle =
                findViewById(R.id.tvPropertyTitle);

        tvPropertyLocation =
                findViewById(R.id.tvPropertyLocation);

        tvDistance =
                findViewById(R.id.tvDistance);

        tvMonthlyRent =
                findViewById(R.id.tvMonthlyRent);

        ivPropertyPhoto =
                findViewById(R.id.ivPropertyPhoto);

        progressBar =
                findViewById(R.id.progressBar);

        cardPropertyPreview =
                findViewById(R.id.cardPropertyPreview);

        cardPropertyPreview.setVisibility(View.GONE);

        tvEmptyState.setVisibility(View.GONE);
    }

    // ==========================================
    // RECEIVE TENANT LOCATION
    // ==========================================

    private void receiveTenantLocation(Bundle savedState) {

        Bundle data = savedState != null
                ? savedState
                : getIntent().getExtras();

        if (data != null
                && data.containsKey("latitude")
                && data.containsKey("longitude")) {

            double latitude = data.getDouble("latitude");

            double longitude = data.getDouble("longitude");

            if (isValidCoordinate(latitude, longitude)) {

                tenantLatitude = latitude;
                tenantLongitude = longitude;
            }
        }

        if (savedState != null) {

            initialCameraSet = savedState.getBoolean(
                    "initialCameraSet",
                    false
            );
        }
    }

    // ==========================================
    // INITIALIZE MAP
    // ==========================================

    private void initializeMap() {

        progressBar.setVisibility(View.VISIBLE);

        mapView.addOnDidFailLoadingMapListener(error -> {

            if (isFinishing() || isDestroyed()) {
                return;
            }

            progressBar.setVisibility(View.GONE);

            tvPropertyCount.setText("Map unavailable");

            tvEmptyState.setText(
                    "Unable to load map. Check your internet connection."
            );

            tvEmptyState.setVisibility(View.VISIBLE);
        });

        mapView.getMapAsync(map -> {

            mapLibreMap = map;

            mapLibreMap.getUiSettings()
                    .setRotateGesturesEnabled(false);

            mapLibreMap.getUiSettings()
                    .setTiltGesturesEnabled(false);

            mapLibreMap.getUiSettings()
                    .setZoomGesturesEnabled(true);

            mapLibreMap.getUiSettings()
                    .setScrollGesturesEnabled(true);

            mapLibreMap.setStyle(MAP_STYLE, style -> {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                mapReady = true;

                if (!initialCameraSet) {

                    double latitude =
                            tenantLatitude != null
                                    ? tenantLatitude
                                    : DEFAULT_LATITUDE;

                    double longitude =
                            tenantLongitude != null
                                    ? tenantLongitude
                                    : DEFAULT_LONGITUDE;

                    mapLibreMap.moveCamera(
                            CameraUpdateFactory.newLatLngZoom(
                                    new LatLng(latitude, longitude),
                                    13.0
                            )
                    );
                }

                setupMarkerClick();

                if (activityStarted) {
                    loadAvailableProperties();
                }
            });
        });
    }

    // ==========================================
    // LOAD AVAILABLE PROPERTIES FROM FIREBASE
    // ==========================================

    private void loadAvailableProperties() {

        if (!mapReady || propertyListener != null) {
            return;
        }

        progressBar.setVisibility(View.VISIBLE);

        propertyListener = db.collection("properties")
                .whereEqualTo("availability", "Available")
                .addSnapshotListener((snapshots, error) -> {

                    if (!activityStarted
                            || isFinishing()
                            || isDestroyed()) {

                        return;
                    }

                    progressBar.setVisibility(View.GONE);

                    if (error != null || snapshots == null) {

                        propertyList.clear();

                        clearPropertyMarkers();

                        hidePropertyPreview();

                        tvEmptyState.setText(
                                "Unable to load properties"
                        );

                        tvEmptyState.setVisibility(View.VISIBLE);

                        tvPropertyCount.setText(
                                "Properties unavailable"
                        );

                        return;
                    }

                    propertyList.clear();

                    for (DocumentSnapshot document :
                            snapshots.getDocuments()) {

                        Double latitude =
                                document.getDouble("latitude");

                        Double longitude =
                                document.getDouble("longitude");

                        if (isValidCoordinate(
                                latitude,
                                longitude
                        )) {

                            propertyList.add(document);
                        }
                    }

                    displayPropertyMarkers(!initialCameraSet);
                });
    }

    // ==========================================
    // DISPLAY PROPERTY MARKERS
    // ==========================================

    private void displayPropertyMarkers(boolean adjustCamera) {

        if (!mapReady) {
            return;
        }

        clearPropertyMarkers();

        hidePropertyPreview();

        String keyword = etSearch.getText()
                .toString()
                .trim()
                .toLowerCase(Locale.ROOT);

        List<LatLng> positions = new ArrayList<>();

        for (DocumentSnapshot document : propertyList) {

            String title = getStringValue(
                    document,
                    "propertyTitle"
            );

            String city = getStringValue(
                    document,
                    "city"
            );

            String state = getStringValue(
                    document,
                    "state"
            );

            String address = getStringValue(
                    document,
                    "address"
            );

            String type = getStringValue(
                    document,
                    "propertyType"
            );

            String searchableText =
                    (title + " " + city + " "
                            + state + " " + address
                            + " " + type)
                            .toLowerCase(Locale.ROOT);

            if (!searchableText.contains(keyword)) {
                continue;
            }

            Double latitude =
                    document.getDouble("latitude");

            Double longitude =
                    document.getDouble("longitude");

            Double rent =
                    document.getDouble("monthlyRent");

            if (!isValidCoordinate(latitude, longitude)
                    || rent == null) {

                continue;
            }

            LatLng position =
                    new LatLng(latitude, longitude);

            String price = String.format(
                    Locale.US,
                    "RM %,.0f",
                    rent
            );

            Icon priceIcon = createPriceMarker(price);

            Marker marker = mapLibreMap.addMarker(
                    new MarkerOptions()
                            .position(position)
                            .icon(priceIcon)
            );

            markerProperties.put(marker, document);

            positions.add(position);
        }

        int count = positions.size();

        tvPropertyCount.setText(
                count + (count == 1
                        ? " property available"
                        : " properties available")
        );

        if (count == 0) {

            tvEmptyState.setText(
                    keyword.isEmpty()
                            ? "No available properties with a map location"
                            : "No matching properties found"
            );

            tvEmptyState.setVisibility(View.VISIBLE);

        } else {

            tvEmptyState.setVisibility(View.GONE);

            if (adjustCamera) {

                fitPropertiesOnMap(positions);

                initialCameraSet = true;
            }
        }
    }

    // ==========================================
    // CREATE CUSTOM RENTAL PRICE MARKER
    // ==========================================

    private Icon createPriceMarker(String price) {

        if (priceIcons.containsKey(price)) {

            return priceIcons.get(price);
        }

        float density =
                getResources().getDisplayMetrics().density;

        Paint textPaint =
                new Paint(Paint.ANTI_ALIAS_FLAG);

        textPaint.setColor(Color.WHITE);

        textPaint.setTextSize(13 * density);

        textPaint.setTypeface(Typeface.DEFAULT_BOLD);

        textPaint.setTextAlign(Paint.Align.CENTER);

        int width = (int) Math.ceil(
                textPaint.measureText(price)
                        + 28 * density
        );

        int height = (int) (38 * density);

        Bitmap bitmap = Bitmap.createBitmap(
                width,
                height,
                Bitmap.Config.ARGB_8888
        );

        bitmap.setDensity(
                getResources().getDisplayMetrics().densityDpi
        );

        Canvas canvas = new Canvas(bitmap);

        Paint backgroundPaint =
                new Paint(Paint.ANTI_ALIAS_FLAG);

        backgroundPaint.setColor(
                Color.parseColor("#064E3B")
        );

        RectF rectangle = new RectF(
                2 * density,
                2 * density,
                width - 2 * density,
                height - 2 * density
        );

        canvas.drawRoundRect(
                rectangle,
                18 * density,
                18 * density,
                backgroundPaint
        );

        Paint borderPaint =
                new Paint(Paint.ANTI_ALIAS_FLAG);

        borderPaint.setStyle(Paint.Style.STROKE);

        borderPaint.setStrokeWidth(2 * density);

        borderPaint.setColor(Color.WHITE);

        canvas.drawRoundRect(
                rectangle,
                18 * density,
                18 * density,
                borderPaint
        );

        float textY = height / 2f
                - (textPaint.descent()
                + textPaint.ascent()) / 2f;

        canvas.drawText(
                price,
                width / 2f,
                textY,
                textPaint
        );

        Icon icon = IconFactory.getInstance(this)
                .fromBitmap(bitmap);

        priceIcons.put(price, icon);

        return icon;
    }

    // ==========================================
    // FIT PROPERTIES ON MAP
    // ==========================================

    private void fitPropertiesOnMap(
            List<LatLng> positions
    ) {

        if (positions.isEmpty()) {
            return;
        }

        LatLng first = positions.get(0);

        boolean samePosition = true;

        for (LatLng position : positions) {

            if (position.getLatitude() != first.getLatitude()
                    || position.getLongitude()
                    != first.getLongitude()) {

                samePosition = false;

                break;
            }
        }

        if (samePosition) {

            mapLibreMap.animateCamera(
                    CameraUpdateFactory.newLatLngZoom(
                            first,
                            15.0
                    ),
                    700
            );

            return;
        }

        LatLngBounds.Builder builder =
                new LatLngBounds.Builder();

        for (LatLng position : positions) {

            builder.include(position);
        }

        int padding = (int) (
                75 * getResources()
                        .getDisplayMetrics().density
        );

        mapLibreMap.animateCamera(
                CameraUpdateFactory.newLatLngBounds(
                        builder.build(),
                        padding
                ),
                700
        );
    }

    // ==========================================
    // MARKER CLICK
    // ==========================================

    private void setupMarkerClick() {

        mapLibreMap.setOnMarkerClickListener(marker -> {

            DocumentSnapshot document =
                    markerProperties.get(marker);

            if (document != null) {

                showPropertyPreview(document);

                mapLibreMap.animateCamera(
                        CameraUpdateFactory.newLatLng(
                                marker.getPosition()
                        ),
                        500
                );
            }

            return true;
        });

        mapLibreMap.addOnMapClickListener(point -> {

            hidePropertyPreview();

            hideKeyboard();

            return false;
        });
    }

    // ==========================================
    // SHOW PROPERTY PREVIEW
    // ==========================================

    private void showPropertyPreview(
            DocumentSnapshot document
    ) {

        selectedProperty = document;

        String title = getStringValue(
                document,
                "propertyTitle"
        );

        String type = getStringValue(
                document,
                "propertyType"
        );

        String city = getStringValue(
                document,
                "city"
        );

        String state = getStringValue(
                document,
                "state"
        );

        Double rent =
                document.getDouble("monthlyRent");

        tvPropertyTitle.setText(title);

        tvPropertyType.setText(
                type.toUpperCase(Locale.ROOT)
        );

        tvPropertyLocation.setText(
                city + ", " + state
        );

        tvMonthlyRent.setText(
                String.format(
                        Locale.US,
                        "RM %,.0f",
                        rent != null ? rent : 0.0
                )
        );

        displayDistance(document);

        loadPropertyPhoto(document);

        cardPropertyPreview.setVisibility(View.VISIBLE);

        hideKeyboard();
    }

    // ==========================================
    // LOAD PROPERTY PHOTO
    // ==========================================

    private void loadPropertyPhoto(
            DocumentSnapshot document
    ) {

        int requestVersion = ++photoRequestVersion;

        Glide.with(this).clear(ivPropertyPhoto);

        ivPropertyPhoto.setImageResource(
                R.drawable.ic_apartment
        );

        db.collection("properties")
                .document(document.getId())
                .collection("photos")
                .document("cover")
                .get()
                .addOnSuccessListener(photoDocument -> {

                    if (isFinishing()
                            || isDestroyed()
                            || requestVersion != photoRequestVersion) {

                        return;
                    }

                    if (photoDocument.exists()) {

                        Blob imageData =
                                photoDocument.getBlob("imageData");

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
                .addOnFailureListener(error -> {

                    if (!isFinishing()
                            && !isDestroyed()
                            && requestVersion == photoRequestVersion) {

                        ivPropertyPhoto.setImageResource(
                                R.drawable.ic_apartment
                        );
                    }
                });
    }

    // ==========================================
    // CALCULATE DISTANCE
    // ==========================================

    private void displayDistance(
            DocumentSnapshot document
    ) {

        Double latitude =
                document.getDouble("latitude");

        Double longitude =
                document.getDouble("longitude");

        if (!isValidCoordinate(
                tenantLatitude,
                tenantLongitude
        ) || !isValidCoordinate(
                latitude,
                longitude
        )) {

            tvDistance.setVisibility(View.GONE);

            return;
        }

        float[] results = new float[1];

        Location.distanceBetween(
                tenantLatitude,
                tenantLongitude,
                latitude,
                longitude,
                results
        );

        float metres = results[0];

        String distance;

        if (metres < 1000) {

            distance = String.format(
                    Locale.US,
                    "%.0f m away",
                    metres
            );

        } else {

            distance = String.format(
                    Locale.US,
                    "%.1f km away",
                    metres / 1000
            );
        }

        tvDistance.setText(distance);

        tvDistance.setVisibility(View.VISIBLE);
    }

    // ==========================================
    // SEARCH FUNCTION
    // ==========================================

    private void setupSearch() {

        etSearch.addTextChangedListener(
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

                        if (mapReady) {

                            displayPropertyMarkers(false);
                        }
                    }

                    @Override
                    public void afterTextChanged(
                            Editable s
                    ) {
                    }
                }
        );

        etSearch.setOnEditorActionListener(
                (v, actionId, event) -> {

                    if (actionId ==
                            EditorInfo.IME_ACTION_SEARCH) {

                        performSearch();

                        return true;
                    }

                    return false;
                }
        );
    }

    private void performSearch() {

        hideKeyboard();

        displayPropertyMarkers(true);
    }

    // ==========================================
    // BUTTON FUNCTIONS
    // ==========================================

    private void setupButtons() {

        findViewById(R.id.btnBack)
                .setOnClickListener(v -> finish());

        findViewById(R.id.btnSearch)
                .setOnClickListener(v -> performSearch());

        findViewById(R.id.btnClosePreview)
                .setOnClickListener(v -> hidePropertyPreview());

        findViewById(R.id.btnCurrentLocation)
                .setOnClickListener(v -> {

                    Intent intent = new Intent(
                            ExploreMapActivity.this,
                            LocationPickerActivity.class
                    );

                    if (isValidCoordinate(
                            tenantLatitude,
                            tenantLongitude
                    )) {

                        intent.putExtra(
                                "latitude",
                                tenantLatitude.doubleValue()
                        );

                        intent.putExtra(
                                "longitude",
                                tenantLongitude.doubleValue()
                        );
                    }

                    locationLauncher.launch(intent);
                });

        findViewById(R.id.btnViewDetails)
                .setOnClickListener(v -> {

                    if (selectedProperty == null) {
                        return;
                    }

                    Intent intent = new Intent(
                            ExploreMapActivity.this,
                            PropertyDetailsActivity.class
                    );

                    intent.putExtra(
                            "propertyId",
                            selectedProperty.getId()
                    );

                    startActivity(intent);
                });
    }

    // ==========================================
    // HELPER METHODS
    // ==========================================

    private void clearPropertyMarkers() {

        for (Marker marker : markerProperties.keySet()) {

            mapLibreMap.removeMarker(marker);
        }

        markerProperties.clear();
    }

    private void hidePropertyPreview() {

        selectedProperty = null;

        photoRequestVersion++;

        cardPropertyPreview.setVisibility(View.GONE);
    }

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

    private String getStringValue(
            DocumentSnapshot document,
            String key
    ) {

        String value = document.getString(key);

        return value != null ? value : "";
    }

    private void hideKeyboard() {

        InputMethodManager manager =
                (InputMethodManager)
                        getSystemService(INPUT_METHOD_SERVICE);

        if (manager != null) {

            manager.hideSoftInputFromWindow(
                    etSearch.getWindowToken(),
                    0
            );
        }

        etSearch.clearFocus();
    }

    private void showMessage(String message) {

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }

    // ==========================================
    // MAP LIFECYCLE
    // ==========================================

    @Override
    protected void onStart() {

        super.onStart();

        activityStarted = true;

        mapView.onStart();

        if (mapReady) {

            loadAvailableProperties();
        }
    }

    @Override
    protected void onResume() {

        super.onResume();

        mapView.onResume();
    }

    @Override
    protected void onPause() {

        mapView.onPause();

        super.onPause();
    }

    @Override
    protected void onStop() {

        activityStarted = false;

        if (propertyListener != null) {

            propertyListener.remove();

            propertyListener = null;
        }

        mapView.onStop();

        super.onStop();
    }

    @Override
    protected void onDestroy() {

        photoRequestVersion++;

        mapView.onDestroy();

        super.onDestroy();
    }

    @Override
    public void onLowMemory() {

        super.onLowMemory();

        mapView.onLowMemory();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {

        super.onSaveInstanceState(outState);

        if (isValidCoordinate(
                tenantLatitude,
                tenantLongitude
        )) {

            outState.putDouble(
                    "latitude",
                    tenantLatitude
            );

            outState.putDouble(
                    "longitude",
                    tenantLongitude
            );
        }

        outState.putBoolean(
                "initialCameraSet",
                initialCameraSet
        );

        mapView.onSaveInstanceState(outState);
    }
}