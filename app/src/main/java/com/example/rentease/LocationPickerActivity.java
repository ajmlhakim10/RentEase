package com.example.rentease;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.location.LocationManagerCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import org.maplibre.android.MapLibre;
import org.maplibre.android.camera.CameraUpdateFactory;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.maps.MapLibreMap;
import org.maplibre.android.maps.MapView;

import java.util.Locale;

public class LocationPickerActivity extends AppCompatActivity {

    // ==========================================
    // VARIABLES
    // ==========================================

    private MapView mapView;
    private MapLibreMap mapLibreMap;

    private TextView tvSelectedAddress;
    private TextView tvCoordinates;

    private MaterialButton btnConfirmLocation;
    private FloatingActionButton btnCurrentLocation;
    private ProgressBar progressBar;

    private LocationManager locationManager;
    private CancellationSignal locationRequest;

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private double selectedLatitude;
    private double selectedLongitude;

    private boolean mapReady = false;
    private boolean locationSelected = false;

    // Default map centre: Shah Alam
    private static final double DEFAULT_LATITUDE = 3.0738;
    private static final double DEFAULT_LONGITUDE = 101.5183;

    private static final String MAP_STYLE =
            "https://tiles.openfreemap.org/styles/liberty";

    // ==========================================
    // LOCATION PERMISSION REQUEST
    // ==========================================

    private final ActivityResultLauncher<String[]>
            locationPermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts
                            .RequestMultiplePermissions(),
                    result -> {

                        if (hasLocationPermission()) {

                            getCurrentLocation();

                        } else {

                            showMessage(
                                    "Location permission denied. "
                                            + "You can still select a location manually."
                            );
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

        setContentView(R.layout.activity_location_picker);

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

        initializeViews();

        locationManager = (LocationManager)
                getSystemService(LOCATION_SERVICE);

        mapView.onCreate(savedInstanceState);

        setupButtons();

        initializeMap(savedInstanceState);
    }

    // ==========================================
    // INITIALIZE VIEWS
    // ==========================================

    private void initializeViews() {

        mapView = findViewById(R.id.mapView);

        tvSelectedAddress =
                findViewById(R.id.tvSelectedAddress);

        tvCoordinates =
                findViewById(R.id.tvCoordinates);

        btnConfirmLocation =
                findViewById(R.id.btnConfirmLocation);

        btnCurrentLocation =
                findViewById(R.id.btnCurrentLocation);

        progressBar =
                findViewById(R.id.progressBar);

        btnConfirmLocation.setEnabled(false);
        btnCurrentLocation.setEnabled(false);

        progressBar.setVisibility(View.VISIBLE);
    }

    // ==========================================
    // INITIALIZE INTERACTIVE MAP
    // ==========================================

    private void initializeMap(Bundle savedInstanceState) {

        mapView.addOnDidFailLoadingMapListener(error -> {

            if (isFinishing() || isDestroyed()) {
                return;
            }

            progressBar.setVisibility(View.GONE);

            tvSelectedAddress.setText(
                    "Unable to load map. Check your internet connection."
            );

            showMessage("Unable to load map");
        });

        mapView.getMapAsync(map -> {

            mapLibreMap = map;

            mapLibreMap.getUiSettings()
                    .setZoomGesturesEnabled(true);

            mapLibreMap.getUiSettings()
                    .setScrollGesturesEnabled(true);

            mapLibreMap.getUiSettings()
                    .setRotateGesturesEnabled(false);

            mapLibreMap.getUiSettings()
                    .setTiltGesturesEnabled(false);

            mapLibreMap.setStyle(MAP_STYLE, style -> {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                mapReady = true;

                progressBar.setVisibility(View.GONE);

                btnCurrentLocation.setEnabled(true);

                double latitude = DEFAULT_LATITUDE;
                double longitude = DEFAULT_LONGITUDE;

                double zoomLevel = 13.0;

                // Restore previous selection
                if (savedInstanceState != null) {

                    latitude = savedInstanceState.getDouble(
                            "latitude",
                            DEFAULT_LATITUDE
                    );

                    longitude = savedInstanceState.getDouble(
                            "longitude",
                            DEFAULT_LONGITUDE
                    );

                    zoomLevel = savedInstanceState.getDouble(
                            "zoom",
                            13.0
                    );

                    locationSelected =
                            savedInstanceState.getBoolean(
                                    "locationSelected",
                                    false
                            );

                } else if (
                        getIntent().hasExtra("latitude")
                                && getIntent().hasExtra("longitude")
                ) {

                    // Existing property location
                    latitude = getIntent().getDoubleExtra(
                            "latitude",
                            DEFAULT_LATITUDE
                    );

                    longitude = getIntent().getDoubleExtra(
                            "longitude",
                            DEFAULT_LONGITUDE
                    );

                    if (isValidLocation(latitude, longitude)) {

                        zoomLevel = 17.0;
                        locationSelected = true;

                    } else {

                        latitude = DEFAULT_LATITUDE;
                        longitude = DEFAULT_LONGITUDE;
                    }
                }

                LatLng startingPosition =
                        new LatLng(latitude, longitude);

                mapLibreMap.moveCamera(
                        CameraUpdateFactory.newLatLngZoom(
                                startingPosition,
                                zoomLevel
                        )
                );

                updateSelectedLocation();

                // Detect manual map movement
                mapLibreMap.addOnCameraMoveStartedListener(
                        reason -> {

                            if (reason ==
                                    MapLibreMap
                                            .OnCameraMoveStartedListener
                                            .REASON_API_GESTURE) {

                                cancelLocationRequest();

                                locationSelected = true;
                            }

                            btnConfirmLocation.setEnabled(false);
                        }
                );

                // Update coordinates after movement
                mapLibreMap.addOnCameraIdleListener(
                        this::updateSelectedLocation
                );

                // Allow tapping directly on the map
                mapLibreMap.addOnMapClickListener(point -> {

                    cancelLocationRequest();

                    locationSelected = true;

                    mapLibreMap.animateCamera(
                            CameraUpdateFactory.newLatLng(point),
                            500
                    );

                    return true;
                });
            });
        });
    }

    // ==========================================
    // SETUP BUTTONS
    // ==========================================

    private void setupButtons() {

        findViewById(R.id.btnBack)
                .setOnClickListener(v -> finish());

        btnCurrentLocation.setOnClickListener(v -> {

            requestCurrentLocation();
        });

        btnConfirmLocation.setOnClickListener(v -> {

            confirmLocation();
        });
    }

    // ==========================================
    // UPDATE SELECTED LOCATION
    // ==========================================

    private void updateSelectedLocation() {

        if (!mapReady || mapLibreMap == null) {
            return;
        }

        LatLng centre =
                mapLibreMap.getCameraPosition().target;

        if (centre == null) {
            return;
        }

        selectedLatitude = centre.getLatitude();

        selectedLongitude = centre.getLongitude();

        String coordinates = String.format(
                Locale.US,
                "Latitude: %.6f  |  Longitude: %.6f",
                selectedLatitude,
                selectedLongitude
        );

        tvCoordinates.setText(coordinates);

        if (locationSelected) {

            tvSelectedAddress.setText(
                    "Location selected. Adjust the pin if necessary."
            );

        } else {

            tvSelectedAddress.setText(
                    "Tap or move the map to select your location."            );
        }

        btnConfirmLocation.setEnabled(
                locationSelected
                        && locationRequest == null
                        && isValidLocation(
                        selectedLatitude,
                        selectedLongitude
                )
        );
    }

    // ==========================================
    // CHECK LOCATION PERMISSION
    // ==========================================

    private boolean hasLocationPermission() {

        return ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

                ||

                ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;
    }

    // ==========================================
    // REQUEST CURRENT LOCATION
    // ==========================================

    private void requestCurrentLocation() {

        if (!mapReady) {

            showMessage("Please wait for the map to load");

            return;
        }

        if (hasLocationPermission()) {

            getCurrentLocation();

        } else {

            locationPermissionLauncher.launch(
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    }
            );
        }
    }

    // ==========================================
    // GET CURRENT GPS LOCATION
    // ==========================================

    private void getCurrentLocation() {

        if (locationManager == null || !mapReady) {

            showMessage("Location service unavailable");

            return;
        }

        boolean finePermission =
                ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        boolean coarsePermission =
                ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        if (!finePermission && !coarsePermission) {
            return;
        }

        if (!LocationManagerCompat.isLocationEnabled(
                locationManager
        )) {

            showLocationSettingsDialog();

            return;
        }

        try {

            String provider;

            if (finePermission &&
                    locationManager.isProviderEnabled(
                            LocationManager.GPS_PROVIDER
                    )) {

                provider = LocationManager.GPS_PROVIDER;

            } else if (
                    locationManager.isProviderEnabled(
                            LocationManager.NETWORK_PROVIDER
                    )
            ) {

                provider = LocationManager.NETWORK_PROVIDER;

            } else {

                showMessage(
                        "Location unavailable. Select your location manually."
                );

                return;
            }

            cancelLocationRequest();

            CancellationSignal request =
                    new CancellationSignal();

            locationRequest = request;

            setLocationLoading(true);

            tvSelectedAddress.setText(
                    "Detecting your current location..."
            );

            handler.postDelayed(() -> {

                if (locationRequest == request) {

                    cancelLocationRequest();

                    updateSelectedLocation();

                    showMessage(
                            "Location request timed out. "
                                    + "Please try again or select manually."
                    );
                }

            }, 20000);

            LocationManagerCompat.getCurrentLocation(
                    locationManager,
                    provider,
                    request,
                    ContextCompat.getMainExecutor(this),
                    location -> {

                        if (locationRequest != request
                                || isFinishing()
                                || isDestroyed()) {

                            return;
                        }

                        locationRequest = null;

                        handler.removeCallbacksAndMessages(null);

                        setLocationLoading(false);

                        if (location != null) {

                            LatLng currentPosition =
                                    new LatLng(
                                            location.getLatitude(),
                                            location.getLongitude()
                                    );

                            locationSelected = true;

                            mapLibreMap.animateCamera(
                                    CameraUpdateFactory.newLatLngZoom(
                                            currentPosition,
                                            17.0
                                    ),
                                    1000
                            );

                            if (finePermission) {

                                showMessage(
                                        "Current location detected"
                                );

                            } else {

                                showMessage(
                                        "Approximate location detected. "
                                                + "Please adjust the pin."
                                );
                            }

                        } else {

                            updateSelectedLocation();

                            showMessage(
                                    "Unable to detect location. "
                                            + "Please select manually."
                            );
                        }
                    }
            );

        } catch (SecurityException | IllegalArgumentException e) {

            cancelLocationRequest();

            updateSelectedLocation();

            showMessage(
                    "Unable to access your current location"
            );
        }
    }

    // ==========================================
    // LOCATION SETTINGS DIALOG
    // ==========================================

    private void showLocationSettingsDialog() {

        new AlertDialog.Builder(this)

                .setTitle("Enable Location")

                .setMessage(
                        "Please enable location services "
                                + "to detect your current position."
                )

                .setPositiveButton(
                        "Open Settings",
                        (dialog, which) -> {

                            Intent intent = new Intent(
                                    Settings.ACTION_LOCATION_SOURCE_SETTINGS
                            );

                            startActivity(intent);
                        }
                )

                .setNegativeButton("Cancel", null)

                .show();
    }

    // ==========================================
    // CONFIRM LOCATION
    // ==========================================

    private void confirmLocation() {

        if (!mapReady || !locationSelected
                || locationRequest != null) {

            showMessage("Please select a location first");

            return;
        }

        updateSelectedLocation();

        if (!isValidLocation(
                selectedLatitude,
                selectedLongitude
        )) {

            showMessage("Invalid location selected");

            return;
        }

        Intent resultIntent = new Intent();

        resultIntent.putExtra(
                "latitude",
                selectedLatitude
        );

        resultIntent.putExtra(
                "longitude",
                selectedLongitude
        );

        setResult(RESULT_OK, resultIntent);

        finish();
    }

    // ==========================================
    // VALIDATE COORDINATES
    // ==========================================

    private boolean isValidLocation(
            double latitude,
            double longitude
    ) {

        return latitude >= -90
                && latitude <= 90
                && longitude >= -180
                && longitude <= 180;
    }

    // ==========================================
    // LOADING STATE
    // ==========================================

    private void setLocationLoading(boolean loading) {

        progressBar.setVisibility(
                loading ? View.VISIBLE : View.GONE
        );

        btnCurrentLocation.setEnabled(
                !loading && mapReady
        );

        btnConfirmLocation.setEnabled(
                !loading && locationSelected && mapReady
        );
    }

    // ==========================================
    // CANCEL LOCATION REQUEST
    // ==========================================

    private void cancelLocationRequest() {

        handler.removeCallbacksAndMessages(null);

        if (locationRequest != null) {

            locationRequest.cancel();

            locationRequest = null;

            setLocationLoading(false);
        }
    }

    // ==========================================
    // DISPLAY MESSAGE
    // ==========================================

    private void showMessage(String message) {

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_LONG
        ).show();
    }

    // ==========================================
    // MAP LIFECYCLE
    // ==========================================

    @Override
    protected void onStart() {

        super.onStart();

        mapView.onStart();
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

        cancelLocationRequest();

        if (mapReady) {
            updateSelectedLocation();
        }

        mapView.onStop();

        super.onStop();
    }

    @Override
    protected void onDestroy() {

        cancelLocationRequest();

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

        if (mapReady && mapLibreMap != null) {

            LatLng centre =
                    mapLibreMap.getCameraPosition().target;

            if (centre != null) {

                outState.putDouble(
                        "latitude",
                        centre.getLatitude()
                );

                outState.putDouble(
                        "longitude",
                        centre.getLongitude()
                );
            }

            outState.putDouble(
                    "zoom",
                    mapLibreMap.getCameraPosition().zoom
            );
        }

        outState.putBoolean(
                "locationSelected",
                locationSelected
        );

        mapView.onSaveInstanceState(outState);
    }
}