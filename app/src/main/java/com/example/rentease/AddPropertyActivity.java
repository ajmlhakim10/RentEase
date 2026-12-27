package com.example.rentease;

import android.content.Intent;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import java.util.Locale;

import android.widget.TextView;

import com.google.firebase.firestore.DocumentSnapshot;

import java.util.List;
import java.util.Collections;
import java.math.BigDecimal;

import android.content.Context;
import android.graphics.Bitmap;

import com.bumptech.glide.request.FutureTarget;

import com.google.android.gms.tasks.Tasks;

import com.google.firebase.firestore.Blob;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.WriteBatch;

import java.io.ByteArrayOutputStream;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import android.net.Uri;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.FileProvider;

import com.bumptech.glide.Glide;

import java.io.File;
import java.io.IOException;

import android.os.Bundle;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.gms.tasks.Task;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.Source;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class AddPropertyActivity extends AppCompatActivity {

    private EditText etPropertyTitle;
    private EditText etDescription;
    private Spinner spPropertyType;

    private EditText etMonthlyRent;
    private EditText etSecurityDeposit;
    private EditText etUtilityDeposit;
    private EditText etOtherFees;

    private EditText etAddress;
    private EditText etCity;
    private EditText etPostcode;
    private Spinner spState;

    private EditText etBedrooms;
    private EditText etBathrooms;
    private Spinner spFurnishing;

    private CheckBox cbWifi;
    private CheckBox cbParking;
    private CheckBox cbAirConditioning;
    private CheckBox cbWashingMachine;
    private CheckBox cbRefrigerator;
    private CheckBox cbSwimmingPool;
    private CheckBox cbGym;
    private CheckBox cbSecurity;
    private CheckBox cbLift;
    private CheckBox cbPublicTransport;

    private EditText etContactNumber;
    private CheckBox cbContactConsent;
    private Spinner spAvailability;

    private Double selectedLatitude = null;
    private Double selectedLongitude = null;

    private TextView tvSelectedLocation;

    private boolean locationChanged = false;

    private MaterialButton btnPublishProperty;
    private MaterialButton btnCancel;
    private ProgressBar progressBar;

    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private FirebaseUser currentUser;

    private boolean profileVerified = false;
    private boolean isEditMode = false;
    private boolean editLoaded = false;

    private String propertyId;
    private String existingImageUrl = "";

    private TextView tvPageTitle;
    private TextView tvPageSubtitle;
    private ImageView ivPropertyPhoto;
    private LinearLayout layoutPhotoPlaceholder;

    private Uri selectedImageUri;
    private Uri cameraImageUri;
    private static final int MAX_IMAGE_SIZE = 250 * 1024;

    private static final int MAX_IMAGE_DIMENSION = 1280;

    private static final ExecutorService IMAGE_EXECUTOR =
            Executors.newSingleThreadExecutor();

    private ActivityResultLauncher<Uri> cameraLauncher;

    private ActivityResultLauncher<PickVisualMediaRequest>
            galleryLauncher;

    public static class PublishState extends ViewModel {
        Task<Void> pendingWrite;
    }

    private PublishState publishState;
    // ==========================================
// LOCATION PICKER RESULT
// ==========================================

    private final ActivityResultLauncher<Intent>
            locationPickerLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {

                        if (result.getResultCode() == RESULT_OK
                                && result.getData() != null) {

                            Intent data = result.getData();

                            if (!data.hasExtra("latitude")
                                    || !data.hasExtra("longitude")) {

                                showMessage("Invalid location received");

                                return;
                            }

                            double latitude = data.getDoubleExtra(
                                    "latitude",
                                    Double.NaN
                            );

                            double longitude = data.getDoubleExtra(
                                    "longitude",
                                    Double.NaN
                            );

                            if (Double.isNaN(latitude)
                                    || Double.isNaN(longitude)
                                    || latitude < -90
                                    || latitude > 90
                                    || longitude < -180
                                    || longitude > 180) {

                                showMessage("Invalid coordinates");

                                return;
                            }

                            selectedLatitude = latitude;
                            selectedLongitude = longitude;

                            locationChanged = true;

                            updateLocationDisplay();

                            showMessage(
                                    "Property location selected successfully"
                            );
                        }
                    }
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_add_property);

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

        currentUser = auth.getCurrentUser();

        if (currentUser == null) {
            showMessage("Please log in first");
            finish();
            return;
        }

        publishState = new ViewModelProvider(this)
                .get(PublishState.class);

        initializeViews();
        // Restore previously selected location
        if (savedInstanceState != null) {

            locationChanged = savedInstanceState.getBoolean(
                    "locationChanged",
                    false
            );

            if (savedInstanceState.containsKey("selectedLatitude")
                    && savedInstanceState.containsKey("selectedLongitude")) {

                selectedLatitude = savedInstanceState.getDouble(
                        "selectedLatitude"
                );

                selectedLongitude = savedInstanceState.getDouble(
                        "selectedLongitude"
                );

                updateLocationDisplay();
            }
        }
        setupImageLaunchers();
        setupButtons();

        tvPageTitle = findViewById(R.id.tvPageTitle);
        tvPageSubtitle = findViewById(R.id.tvPageSubtitle);

        propertyId = getIntent().getStringExtra("propertyId");

        if (propertyId != null && !propertyId.trim().isEmpty()) {

            isEditMode = true;

            tvPageTitle.setText("Edit Property");

            tvPageSubtitle.setText(
                    "Update your rental property information."
            );

            btnPublishProperty.setText("Save Changes");

        } else {

            isEditMode = false;

            tvPageTitle.setText("Add Property");

            tvPageSubtitle.setText(
                    "List your property and reach potential tenants."
            );

            btnPublishProperty.setText("Publish Property");
        }

// Restore selected image after screen rotation
        if (savedInstanceState != null) {

            String savedImage =
                    savedInstanceState.getString("selectedImageUri");

            String savedCamera =
                    savedInstanceState.getString("cameraImageUri");

            if (savedCamera != null) {
                cameraImageUri = Uri.parse(savedCamera);
            }

            if (savedImage != null) {
                selectedImageUri = Uri.parse(savedImage);
                displaySelectedImage();
            }
        }

        btnPublishProperty.setEnabled(false);
    }

    @Override
    protected void onStart() {
        super.onStart();

        if (currentUser == null || publishState == null) {
            return;
        }

        if (auth.getCurrentUser() == null ||
                !currentUser.getUid().equals(
                        auth.getCurrentUser().getUid())) {

            finish();
            return;
        }

        if (publishState.pendingWrite != null) {

            setLoading(true);
            observePublishTask();

        } else if (!profileVerified) {

            loadLandlordDetails();

        } else if (isEditMode && !editLoaded) {

            loadExistingProperty();
        }
    }


    private void initializeViews() {
        tvSelectedLocation = findViewById(R.id.tvSelectedLocation);
        ivPropertyPhoto = findViewById(R.id.ivPropertyPhoto);

        layoutPhotoPlaceholder =
                findViewById(R.id.layoutPhotoPlaceholder);

        etPropertyTitle = findViewById(R.id.etPropertyTitle);
        etDescription = findViewById(R.id.etDescription);
        spPropertyType = findViewById(R.id.spPropertyType);

        etMonthlyRent = findViewById(R.id.etMonthlyRent);
        etSecurityDeposit = findViewById(R.id.etSecurityDeposit);
        etUtilityDeposit = findViewById(R.id.etUtilityDeposit);
        etOtherFees = findViewById(R.id.etOtherFees);

        etAddress = findViewById(R.id.etAddress);
        etCity = findViewById(R.id.etCity);
        etPostcode = findViewById(R.id.etPostcode);
        spState = findViewById(R.id.spState);

        etBedrooms = findViewById(R.id.etBedrooms);
        etBathrooms = findViewById(R.id.etBathrooms);
        spFurnishing = findViewById(R.id.spFurnishing);

        cbWifi = findViewById(R.id.cbWifi);
        cbParking = findViewById(R.id.cbParking);
        cbAirConditioning = findViewById(R.id.cbAirConditioning);
        cbWashingMachine = findViewById(R.id.cbWashingMachine);
        cbRefrigerator = findViewById(R.id.cbRefrigerator);
        cbSwimmingPool = findViewById(R.id.cbSwimmingPool);
        cbGym = findViewById(R.id.cbGym);
        cbSecurity = findViewById(R.id.cbSecurity);
        cbLift = findViewById(R.id.cbLift);
        cbPublicTransport = findViewById(R.id.cbPublicTransport);

        etContactNumber = findViewById(R.id.etContactNumber);
        cbContactConsent = findViewById(R.id.cbContactConsent);
        spAvailability = findViewById(R.id.spAvailability);

        btnPublishProperty =
                findViewById(R.id.btnPublishProperty);

        btnCancel = findViewById(R.id.btnCancel);
        progressBar = findViewById(R.id.progressBar);
    }


    private void loadLandlordDetails() {

        btnPublishProperty.setEnabled(false);

        db.collection("users")
                .document(currentUser.getUid())
                .get(Source.SERVER)
                .addOnSuccessListener(this, document -> {

                    if (!document.exists()) {
                        showMessage("User profile not found");
                        finish();
                        return;
                    }

                    String role = document.getString("role");

                    if (!"Landlord".equals(role)) {
                        showMessage(
                                "Only landlords can add properties"
                        );
                        finish();
                        return;
                    }

                    String phone = document.getString("phone");

                    if (phone != null &&
                            getTextValue(etContactNumber).isEmpty()) {

                        etContactNumber.setText(
                                normalizePhone(phone)
                        );
                    }

                    profileVerified = true;

                    if (isEditMode) {

                        btnPublishProperty.setEnabled(false);

                        loadExistingProperty();

                    } else {

                        btnPublishProperty.setEnabled(true);
                    }

                })
                .addOnFailureListener(this, e -> {

                    new AlertDialog.Builder(this)
                            .setTitle("Connection Error")
                            .setMessage(
                                    "Unable to load your landlord profile. " +
                                            "Please check your internet connection."
                            )
                            .setPositiveButton(
                                    "Retry",
                                    (dialog, which) ->
                                            loadLandlordDetails()
                            )
                            .setNegativeButton(
                                    "Cancel",
                                    (dialog, which) -> finish()
                            )
                            .setCancelable(false)
                            .show();
                });
    }
    // ==========================================
// LOAD EXISTING PROPERTY INFORMATION
// ==========================================

    private void loadExistingProperty() {

        if (propertyId == null || editLoaded) {
            return;
        }

        progressBar.setVisibility(View.VISIBLE);

        db.collection("properties")
                .document(propertyId)
                .get(Source.SERVER)
                .addOnSuccessListener(this, document -> {

                    progressBar.setVisibility(View.GONE);

                    // Check whether property exists
                    if (!document.exists()) {

                        showMessage("Property not found");
                        finish();
                        return;
                    }

                    // Verify property ownership
                    String ownerId =
                            document.getString("landlordId");

                    if (!currentUser.getUid().equals(ownerId)) {

                        showMessage(
                                "You cannot edit this property"
                        );

                        finish();
                        return;
                    }

                    // Basic information
                    etPropertyTitle.setText(
                            document.getString("propertyTitle")
                    );

                    etDescription.setText(
                            document.getString("description")
                    );

                    setSpinnerValue(
                            spPropertyType,
                            document.getString("propertyType")
                    );

                    // Rental information
                    etMonthlyRent.setText(
                            getAmountValue(
                                    document,
                                    "monthlyRent"
                            )
                    );

                    etSecurityDeposit.setText(
                            getAmountValue(
                                    document,
                                    "securityDeposit"
                            )
                    );

                    etUtilityDeposit.setText(
                            getAmountValue(
                                    document,
                                    "utilityDeposit"
                            )
                    );

                    etOtherFees.setText(
                            getAmountValue(
                                    document,
                                    "otherFees"
                            )
                    );

                    // Location information
                    etAddress.setText(
                            document.getString("address")
                    );

                    etCity.setText(
                            document.getString("city")
                    );

                    etPostcode.setText(
                            document.getString("postcode")
                    );

                    setSpinnerValue(
                            spState,
                            document.getString("state")
                    );

                    // Bedroom and bathroom information
                    Long bedrooms =
                            document.getLong("bedrooms");

                    Long bathrooms =
                            document.getLong("bathrooms");

                    if (bedrooms != null) {

                        etBedrooms.setText(
                                String.valueOf(bedrooms)
                        );
                    }

                    if (bathrooms != null) {

                        etBathrooms.setText(
                                String.valueOf(bathrooms)
                        );
                    }

                    // Furnishing
                    setSpinnerValue(
                            spFurnishing,
                            document.getString("furnishing")
                    );

                    // Contact number
                    etContactNumber.setText(
                            document.getString("contactNumber")
                    );

                    // Contact consent
                    Boolean consent =
                            document.getBoolean("contactConsent");

                    cbContactConsent.setChecked(
                            Boolean.TRUE.equals(consent)
                    );

                    // Property availability
                    setSpinnerValue(
                            spAvailability,
                            document.getString("availability")
                    );

                    // Restore facilities
                    restoreFacilities(document);
                    // ==========================================
// RESTORE EXISTING PROPERTY LOCATION
// ==========================================

                    if (!locationChanged) {

                        selectedLatitude =
                                document.getDouble("latitude");

                        selectedLongitude =
                                document.getDouble("longitude");

                        updateLocationDisplay();
                    }

                    // Retrieve existing photograph
                    existingImageUrl =
                            document.getString("imageUrl");

                    if (existingImageUrl == null) {
                        existingImageUrl = "";
                    }

                    if (!existingImageUrl.isEmpty()
                            && selectedImageUri == null) {

                        loadExistingPhoto();
                    }

                    editLoaded = true;

                    // Enable saving in the next development step
                    btnPublishProperty.setEnabled(true);

                })
                .addOnFailureListener(this, e -> {

                    progressBar.setVisibility(View.GONE);

                    showMessage(
                            "Unable to retrieve property information"
                    );

                    finish();
                });
    }

// ==========================================
// RESTORE DROPDOWN VALUES
// ==========================================

    private void setSpinnerValue(
            Spinner spinner,
            String savedValue) {

        if (savedValue == null) {
            return;
        }

        for (int i = 0; i < spinner.getCount(); i++) {

            String item = spinner.getItemAtPosition(i)
                    .toString();

            if (item.equalsIgnoreCase(savedValue)) {

                spinner.setSelection(i);
                break;
            }
        }
    }

// ==========================================
// FORMAT SAVED RENTAL AMOUNTS
// ==========================================

    private String getAmountValue(
            DocumentSnapshot document,
            String field) {

        Double amount = document.getDouble(field);

        if (amount == null) {
            return "";
        }

        return BigDecimal.valueOf(amount)
                .stripTrailingZeros()
                .toPlainString();
    }

// ==========================================
// RESTORE SELECTED FACILITIES
// ==========================================

    private void restoreFacilities(
            DocumentSnapshot document) {

        Object facilitiesObject =
                document.get("facilities");

        List<?> facilities;

        if (facilitiesObject instanceof List<?>) {

            facilities = (List<?>) facilitiesObject;

        } else {

            facilities = Collections.emptyList();
        }

        cbWifi.setChecked(
                facilities.contains("Wi-Fi")
        );

        cbParking.setChecked(
                facilities.contains("Car Parking")
        );

        cbAirConditioning.setChecked(
                facilities.contains("Air Conditioning")
        );

        cbWashingMachine.setChecked(
                facilities.contains("Washing Machine")
        );

        cbRefrigerator.setChecked(
                facilities.contains("Refrigerator")
        );

        cbSwimmingPool.setChecked(
                facilities.contains("Swimming Pool")
        );

        cbGym.setChecked(
                facilities.contains("Gymnasium")
        );

        cbSecurity.setChecked(
                facilities.contains("24-Hour Security")
        );

        cbLift.setChecked(
                facilities.contains("Lift")
        );

        cbPublicTransport.setChecked(
                facilities.contains("Nearby Public Transport")
        );
    }


    private void loadExistingPhoto() {

        db.collection("properties")
                .document(propertyId)
                .collection("photos")
                .document("cover")
                .get()
                .addOnSuccessListener(this, photoDocument -> {

                    // Avoid replacing a newly selected photo
                    if (selectedImageUri != null) {
                        return;
                    }

                    if (!photoDocument.exists()) {

                        showMessage(
                                "Existing photograph not found"
                        );

                        return;
                    }

                    Object imageData =
                            photoDocument.get("imageData");

                    if (imageData instanceof Blob) {

                        Blob imageBlob = (Blob) imageData;

                        byte[] imageBytes =
                                imageBlob.toBytes();

                        layoutPhotoPlaceholder.setVisibility(
                                View.GONE
                        );

                        ivPropertyPhoto.setVisibility(
                                View.VISIBLE
                        );

                        Glide.with(this)
                                .load(imageBytes)
                                .centerCrop()
                                .error(R.drawable.ic_gallery)
                                .into(ivPropertyPhoto);
                    }

                })
                .addOnFailureListener(this, e -> {

                    showMessage(
                            "Unable to load existing photograph"
                    );
                });
    }

    private void setupButtons() {

        findViewById(R.id.btnBack)
                .setOnClickListener(v -> showCancelDialog());

        btnCancel.setOnClickListener(v ->
                showCancelDialog()
        );

        btnPublishProperty.setOnClickListener(v ->
                validateAndPublish()
        );

        findViewById(R.id.btnCamera)
                .setOnClickListener(v -> openCamera());

        findViewById(R.id.btnGallery)
                .setOnClickListener(v -> openGallery());

        ivPropertyPhoto.setOnClickListener(v ->
                showImageOptions()
        );

        layoutPhotoPlaceholder.setOnClickListener(v ->
                showImageOptions()
        );

        findViewById(R.id.btnSelectLocation)
                .setOnClickListener(v -> {

                    if (isEditMode && !editLoaded) {

                        showMessage(
                                "Please wait for property details to load"
                        );

                        return;
                    }

                    Intent intent = new Intent(
                            AddPropertyActivity.this,
                            LocationPickerActivity.class
                    );

                    if (selectedLatitude != null
                            && selectedLongitude != null) {

                        intent.putExtra(
                                "latitude",
                                selectedLatitude.doubleValue()
                        );

                        intent.putExtra(
                                "longitude",
                                selectedLongitude.doubleValue()
                        );
                    }

                    locationPickerLauncher.launch(intent);
                });
    }
    // ==========================================
// INITIALIZE IMAGE LAUNCHERS
// ==========================================

    private void setupImageLaunchers() {

        // Camera result
        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(),
                success -> {

                    if (success && cameraImageUri != null) {

                        selectedImageUri = cameraImageUri;

                        displaySelectedImage();

                        showMessage(
                                "Photo captured successfully"
                        );
                    }
                }
        );

        // Gallery result
        galleryLauncher = registerForActivityResult(
                new ActivityResultContracts.PickVisualMedia(),
                uri -> {

                    if (uri != null) {

                        selectedImageUri = uri;

                        displaySelectedImage();

                        showMessage(
                                "Photo selected successfully"
                        );
                    }
                }
        );
    }

// ==========================================
// OPEN CAMERA
// ==========================================

    private void openCamera() {

        try {

            File imageDirectory = new File(
                    getCacheDir(),
                    "property_images"
            );

            if (!imageDirectory.exists()
                    && !imageDirectory.mkdirs()) {

                showMessage(
                        "Unable to create image folder"
                );

                return;
            }

            File imageFile = File.createTempFile(
                    "RentEase_",
                    ".jpg",
                    imageDirectory
            );

            cameraImageUri = FileProvider.getUriForFile(
                    this,
                    getPackageName() + ".fileprovider",
                    imageFile
            );

            cameraLauncher.launch(cameraImageUri);

        } catch (IOException e) {

            showMessage(
                    "Unable to create photo file"
            );

        } catch (RuntimeException e) {

            showMessage(
                    "Unable to open camera. Check your device settings."
            );
        }
    }

// ==========================================
// OPEN GALLERY
// ==========================================

    private void openGallery() {

        try {

            PickVisualMediaRequest request =
                    new PickVisualMediaRequest.Builder()
                            .setMediaType(
                                    ActivityResultContracts
                                            .PickVisualMedia
                                            .ImageOnly.INSTANCE
                            )
                            .build();

            galleryLauncher.launch(request);

        } catch (RuntimeException e) {

            showMessage(
                    "Unable to open image gallery"
            );
        }
    }

// ==========================================
// DISPLAY SELECTED IMAGE
// ==========================================

    private void displaySelectedImage() {

        if (selectedImageUri == null) {
            return;
        }

        layoutPhotoPlaceholder.setVisibility(View.GONE);

        ivPropertyPhoto.setVisibility(View.VISIBLE);

        Glide.with(this)
                .load(selectedImageUri)
                .centerCrop()
                .error(R.drawable.ic_gallery)
                .into(ivPropertyPhoto);
    }

// ==========================================
// IMAGE SELECTION OPTIONS
// ==========================================

    private void showImageOptions() {

        String[] options;

        if (selectedImageUri == null) {

            options = new String[]{
                    "Take Photo",
                    "Choose from Gallery"
            };

        } else {

            options = new String[]{
                    "Take New Photo",
                    "Choose from Gallery",
                    "Remove Photo"
            };
        }

        new AlertDialog.Builder(this)
                .setTitle("Property Photo")
                .setItems(options, (dialog, which) -> {

                    if (which == 0) {

                        openCamera();

                    } else if (which == 1) {

                        openGallery();

                    } else if (which == 2) {

                        removeSelectedImage();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void removeSelectedImage() {

        selectedImageUri = null;

        Glide.with(this).clear(ivPropertyPhoto);

        ivPropertyPhoto.setImageDrawable(null);

        ivPropertyPhoto.setVisibility(View.GONE);

        layoutPhotoPlaceholder.setVisibility(View.VISIBLE);

        // Restore the original photo when editing
        if (isEditMode && !existingImageUrl.isEmpty()) {

            loadExistingPhoto();

            showMessage("Original photograph restored");

        } else {

            showMessage("Photo removed");
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {

        super.onSaveInstanceState(outState);
        // Save selected property location
        if (selectedLatitude != null
                && selectedLongitude != null) {

            outState.putDouble(
                    "selectedLatitude",
                    selectedLatitude
            );

            outState.putDouble(
                    "selectedLongitude",
                    selectedLongitude
            );
        }

        outState.putBoolean(
                "locationChanged",
                locationChanged
        );

        if (selectedImageUri != null) {

            outState.putString(
                    "selectedImageUri",
                    selectedImageUri.toString()
            );
        }

        if (cameraImageUri != null) {

            outState.putString(
                    "cameraImageUri",
                    cameraImageUri.toString()
            );
        }
    }

    private static byte[] compressImage(
            Context context,
            Uri imageUri) throws Exception {

        FutureTarget<Bitmap> target = Glide.with(context)
                .asBitmap()
                .load(imageUri)
                .disallowHardwareConfig()
                .fitCenter()
                .submit(
                        MAX_IMAGE_DIMENSION,
                        MAX_IMAGE_DIMENSION
                );

        try {

            Bitmap bitmap = target.get();

            if (bitmap == null) {
                throw new IOException(
                        "Unable to read selected image"
                );
            }

            ByteArrayOutputStream outputStream =
                    new ByteArrayOutputStream();

            int quality = 85;

            while (quality >= 25) {

                outputStream.reset();

                boolean success = bitmap.compress(
                        Bitmap.CompressFormat.JPEG,
                        quality,
                        outputStream
                );

                if (!success) {
                    throw new IOException(
                            "Image compression failed"
                    );
                }

                if (outputStream.size() <= MAX_IMAGE_SIZE) {
                    return outputStream.toByteArray();
                }

                quality -= 10;
            }

            int width = bitmap.getWidth();
            int height = bitmap.getHeight();

            while (width > 200 || height > 200) {

                width = Math.max(1, (int) (width * 0.75));
                height = Math.max(1, (int) (height * 0.75));

                Bitmap resizedBitmap =
                        Bitmap.createScaledBitmap(
                                bitmap,
                                width,
                                height,
                                true
                        );

                outputStream.reset();

                boolean success = resizedBitmap.compress(
                        Bitmap.CompressFormat.JPEG,
                        65,
                        outputStream
                );

                if (resizedBitmap != bitmap) {
                    resizedBitmap.recycle();
                }

                if (!success) {
                    throw new IOException(
                            "Image compression failed"
                    );
                }

                if (outputStream.size() <= MAX_IMAGE_SIZE) {
                    return outputStream.toByteArray();
                }
            }

            throw new IOException(
                    "Image is too large to upload"
            );

        } finally {

            Glide.with(context).clear(target);
        }
    }
    // ==========================================
// DISPLAY SELECTED PROPERTY LOCATION
// ==========================================

    private void updateLocationDisplay() {

        if (selectedLatitude != null
                && selectedLongitude != null) {

            String locationText = String.format(
                    Locale.US,
                    "✓ Location selected\n"
                            + "Latitude: %.6f\n"
                            + "Longitude: %.6f",
                    selectedLatitude,
                    selectedLongitude
            );

            tvSelectedLocation.setText(locationText);

            tvSelectedLocation.setTextColor(
                    getColor(R.color.primary_dark)
            );

        } else {

            tvSelectedLocation.setText(
                    "No map location selected"
            );

            tvSelectedLocation.setTextColor(
                    getColor(R.color.text_secondary)
            );
        }
    }

    private void validateAndPublish() {

        if (isEditMode && !editLoaded) {

            showMessage("Please wait for property details to load");
            return;
        }

        if (!profileVerified ||
                publishState.pendingWrite != null) {
            return;
        }
        if (selectedImageUri == null &&
                (!isEditMode || existingImageUrl.isEmpty())) {

            showMessage(
                    "Please upload a property photo"
            );

            return;
        }

        String title = getTextValue(etPropertyTitle);
        String description = getTextValue(etDescription);

        String monthlyRent = getTextValue(etMonthlyRent);
        String securityDeposit = getTextValue(etSecurityDeposit);
        String utilityDeposit = getTextValue(etUtilityDeposit);
        String otherFees = getTextValue(etOtherFees);

        String address = getTextValue(etAddress);
        String city = getTextValue(etCity);
        String postcode = getTextValue(etPostcode);

        String bedrooms = getTextValue(etBedrooms);
        String bathrooms = getTextValue(etBathrooms);

        String contactNumber =
                normalizePhone(getTextValue(etContactNumber));

        if (title.isEmpty()) {

            showError(
                    etPropertyTitle,
                    "Property title is required"
            );
            return;
        }

        if (spPropertyType.getSelectedItemPosition() <= 0) {

            showMessage("Please select a property type");
            spPropertyType.performClick();
            return;
        }

        if (description.isEmpty()) {

            showError(
                    etDescription,
                    "Property description is required"
            );
            return;
        }

        if (!isValidAmount(monthlyRent)) {

            showError(
                    etMonthlyRent,
                    "Enter a valid monthly rental"
            );
            return;
        }

        if (Double.parseDouble(monthlyRent) <= 0) {

            showError(
                    etMonthlyRent,
                    "Monthly rent must be greater than RM0"
            );
            return;
        }

        if (!isValidAmount(securityDeposit)) {

            showError(
                    etSecurityDeposit,
                    "Enter a valid security deposit"
            );
            return;
        }

        if (!isValidAmount(utilityDeposit)) {

            showError(
                    etUtilityDeposit,
                    "Enter a valid utility deposit"
            );
            return;
        }

        if (otherFees.isEmpty()) {
            otherFees = "0";
        }

        if (!isValidAmount(otherFees)) {

            showError(
                    etOtherFees,
                    "Enter a valid amount"
            );
            return;
        }

        if (address.isEmpty()) {

            showError(
                    etAddress,
                    "Property address is required"
            );
            return;
        }

        if (city.isEmpty()) {

            showError(
                    etCity,
                    "City is required"
            );
            return;
        }

        if (spState.getSelectedItemPosition() <= 0) {

            showMessage("Please select a state");
            spState.performClick();
            return;
        }

        if (!postcode.matches("[0-9]{5}")) {

            showError(
                    etPostcode,
                    "Enter a valid 5-digit postcode"
            );
            return;
        }

        if (!bedrooms.matches("[0-9]{1,2}")) {

            showError(
                    etBedrooms,
                    "Enter a valid number of bedrooms"
            );
            return;
        }

        if (!bathrooms.matches("[0-9]{1,2}")) {

            showError(
                    etBathrooms,
                    "Enter a valid number of bathrooms"
            );
            return;
        }

        if (spFurnishing.getSelectedItemPosition() <= 0) {

            showMessage("Please select furnishing");
            spFurnishing.performClick();
            return;
        }

        if (!contactNumber.matches("01[0-9]{8,9}")) {

            showError(
                    etContactNumber,
                    "Enter a valid Malaysian mobile number"
            );
            return;
        }

        if (!cbContactConsent.isChecked()) {

            showMessage(
                    "Please agree to display your contact " +
                            "number before publishing"
            );

            cbContactConsent.requestFocus();
            return;
        }

        // Retrieve dropdown selections
        String propertyType =
                spPropertyType.getSelectedItem().toString();

        String state =
                spState.getSelectedItem().toString();

        String furnishing =
                spFurnishing.getSelectedItem().toString();

        String availability =
                spAvailability.getSelectedItem().toString();

        Map<String, Object> property = new HashMap<>();

        property.put("landlordId", currentUser.getUid());

        property.put("propertyTitle", title);
        property.put("propertyType", propertyType);
        property.put("description", description);

        property.put(
                "monthlyRent",
                Double.parseDouble(monthlyRent)
        );

        property.put(
                "securityDeposit",
                Double.parseDouble(securityDeposit)
        );

        property.put(
                "utilityDeposit",
                Double.parseDouble(utilityDeposit)
        );

        property.put(
                "otherFees",
                Double.parseDouble(otherFees)
        );

        property.put("address", address);
        property.put("city", city);
        property.put("state", state);
        property.put("postcode", postcode);

        property.put(
                "bedrooms",
                Integer.parseInt(bedrooms)
        );

        property.put(
                "bathrooms",
                Integer.parseInt(bathrooms)
        );

        property.put("furnishing", furnishing);
        property.put("facilities", getSelectedFacilities());

        property.put("contactNumber", contactNumber);
        property.put("contactConsent", true);
        property.put("availability", availability);
        // Save selected GPS coordinates
        property.put("latitude", selectedLatitude);
        property.put("longitude", selectedLongitude);

        // Camera and GPS will be added later
        // ==========================================
// DETERMINE ADD OR EDIT MODE
// ==========================================

        if (isEditMode) {

            // Preserve existing photo and GPS information
            // unless explicitly updated

            property.put(
                    "updatedAt",
                    FieldValue.serverTimestamp()
            );

            showUpdateConfirmation(property);

        } else {

            // New property information
            property.put("imageUrl", "");

            property.put(
                    "createdAt",
                    FieldValue.serverTimestamp()
            );

            property.put(
                    "updatedAt",
                    FieldValue.serverTimestamp()
            );

            showPublishConfirmation(property);
        }
    }


    private ArrayList<String> getSelectedFacilities() {

        ArrayList<String> facilities = new ArrayList<>();

        if (cbWifi.isChecked()) {
            facilities.add("Wi-Fi");
        }

        if (cbParking.isChecked()) {
            facilities.add("Car Parking");
        }

        if (cbAirConditioning.isChecked()) {
            facilities.add("Air Conditioning");
        }

        if (cbWashingMachine.isChecked()) {
            facilities.add("Washing Machine");
        }

        if (cbRefrigerator.isChecked()) {
            facilities.add("Refrigerator");
        }

        if (cbSwimmingPool.isChecked()) {
            facilities.add("Swimming Pool");
        }

        if (cbGym.isChecked()) {
            facilities.add("Gymnasium");
        }

        if (cbSecurity.isChecked()) {
            facilities.add("24-Hour Security");
        }

        if (cbLift.isChecked()) {
            facilities.add("Lift");
        }

        if (cbPublicTransport.isChecked()) {
            facilities.add("Nearby Public Transport");
        }

        return facilities;
    }
    // ==========================================
// UPDATE PROPERTY CONFIRMATION
// ==========================================

    private void showUpdateConfirmation(
            Map<String, Object> property) {

        new AlertDialog.Builder(this)
                .setTitle("Save Changes")
                .setMessage(
                        "Are you sure you want to update " +
                                "this property?" +

                                "\n\nProperty: " +
                                property.get("propertyTitle") +

                                "\n\nMonthly Rental: RM " +
                                property.get("monthlyRent") +

                                "\n\nAvailability: " +
                                property.get("availability") +

                                "\n\nContact: " +
                                property.get("contactNumber")
                )
                .setPositiveButton(
                        "Save Changes",
                        (dialog, which) ->
                                updateProperty(property)
                )
                .setNegativeButton("Cancel", null)
                .show();
    }

// ==========================================
// UPDATE EXISTING PROPERTY
// ==========================================

    private void updateProperty(
            Map<String, Object> property) {

        if (publishState.pendingWrite != null) {
            return;
        }

        if (!isEditMode ||
                !editLoaded ||
                propertyId == null ||
                propertyId.trim().isEmpty()) {

            showMessage("Invalid property information");
            return;
        }

        if (auth.getCurrentUser() == null ||
                !currentUser.getUid().equals(
                        auth.getCurrentUser().getUid())) {

            showMessage("Please log in again");
            finish();
            return;
        }

        setLoading(true);

        final FirebaseFirestore firestore = db;

        final String landlordId =
                currentUser.getUid();

        final DocumentReference propertyRef =
                firestore.collection("properties")
                        .document(propertyId);

        final DocumentReference photoRef =
                propertyRef.collection("photos")
                        .document("cover");

        // Prevent changes to ownership and creation time
        property.remove("createdAt");
        property.remove("landlordId");

        // ======================================
        // UPDATE WITHOUT REPLACING PHOTO
        // ======================================

        if (selectedImageUri == null) {

            publishState.pendingWrite =
                    propertyRef.update(property);

            observePublishTask();

            return;
        }

        // ======================================
        // UPDATE WITH NEW PHOTO
        // ======================================

        final Context context =
                getApplicationContext();

        final Uri imageUri = selectedImageUri;

        publishState.pendingWrite = Tasks.call(
                IMAGE_EXECUTOR,
                () -> compressImage(context, imageUri)

        ).onSuccessTask(imageBytes -> {

            Map<String, Object> photoData =
                    new HashMap<>();

            photoData.put(
                    "imageData",
                    Blob.fromBytes(imageBytes)
            );

            photoData.put(
                    "landlordId",
                    landlordId
            );

            photoData.put(
                    "updatedAt",
                    FieldValue.serverTimestamp()
            );

            // Update photo reference
            property.put(
                    "imageUrl",
                    photoRef.getPath()
            );

            WriteBatch batch = firestore.batch();

            // Update existing document
            batch.update(propertyRef, property);

            // Replace existing photograph
            batch.set(photoRef, photoData);

            return batch.commit();

        });

        observePublishTask();
    }

    private void showPublishConfirmation(
            Map<String, Object> property) {

        new AlertDialog.Builder(this)
                .setTitle("Publish Property")
                .setMessage(
                        "Property: " +
                                property.get("propertyTitle") +

                                "\n\nMonthly Rent: RM " +
                                property.get("monthlyRent") +

                                "\n\nContact: " +
                                property.get("contactNumber") +

                                "\n\nAvailable listings will display " +
                                "your address and contact number " +
                                "to signed-in users." +

                                "\n\nDo you want to publish this property?"
                )
                .setPositiveButton("Publish", (dialog, which) -> {

                    publishProperty(property);

                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void publishProperty(
            Map<String, Object> property) {

        if (publishState.pendingWrite != null) {
            return;
        }

        if (auth.getCurrentUser() == null ||
                !currentUser.getUid().equals(
                        auth.getCurrentUser().getUid())) {

            showMessage("Please log in again");
            finish();
            return;
        }

        if (selectedImageUri == null) {

            showMessage("Please select a property photo");
            return;
        }

        setLoading(true);

        final Context context = getApplicationContext();

        final Uri imageUri = selectedImageUri;

        final String landlordId = currentUser.getUid();

        final FirebaseFirestore firestore = db;

        final DocumentReference propertyRef =
                firestore.collection("properties")
                        .document();

        final DocumentReference photoRef =
                propertyRef.collection("photos")
                        .document("cover");

        publishState.pendingWrite = Tasks.call(
                IMAGE_EXECUTOR,
                () -> compressImage(context, imageUri)

        ).onSuccessTask(imageBytes -> {

            Map<String, Object> photoData = new HashMap<>();

            photoData.put(
                    "imageData",
                    Blob.fromBytes(imageBytes)
            );

            photoData.put(
                    "landlordId",
                    landlordId
            );

            photoData.put(
                    "updatedAt",
                    FieldValue.serverTimestamp()
            );

            property.put(
                    "imageUrl",
                    photoRef.getPath()
            );

            WriteBatch batch = firestore.batch();

            batch.set(propertyRef, property);

            batch.set(photoRef, photoData);

            return batch.commit();

        });

        observePublishTask();
    }

    private void observePublishTask() {

        Task<Void> task = publishState.pendingWrite;

        if (task == null) {
            return;
        }

        task.addOnCompleteListener(this, result -> {

            if (publishState.pendingWrite != task) {
                return;
            }

            publishState.pendingWrite = null;

            setLoading(false);

            if (result.isSuccessful()) {

                showSuccessDialog();

            } else {

                Exception error = result.getException();

                String message =
                        "Unable to publish property. Please try again.";
                if (error instanceof IOException ||
                        error instanceof java.util.concurrent.ExecutionException ||
                        error instanceof SecurityException) {

                    message = "Unable to process the selected photo. " +
                            "Please choose another image.";
                }

                if (error instanceof FirebaseFirestoreException) {

                    FirebaseFirestoreException firestoreError =
                            (FirebaseFirestoreException) error;

                    if (firestoreError.getCode() ==
                            FirebaseFirestoreException.Code.PERMISSION_DENIED) {

                        message =
                                "Permission denied. Please check your " +
                                        "landlord account and Firestore rules.";
                    }
                }

                showMessage(message);

                if (!profileVerified) {
                    loadLandlordDetails();
                }
            }
        });
    }

    private void showSuccessDialog() {

        btnPublishProperty.setEnabled(false);

        String title;
        String message;
        String buttonText;

        if (isEditMode) {

            title = "Property Updated";

            message = "Your property information " +
                    "has been successfully updated.";

            buttonText = "Back to Listings";

        } else {

            title = "Property Published";

            message = "Your property has been " +
                    "successfully saved to RentEase.";

            buttonText = "Back to Dashboard";
        }

        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(
                        buttonText,
                        (dialog, which) -> finish()
                )
                .setCancelable(false)
                .show();
    }

    private void showCancelDialog() {

        if (publishState.pendingWrite != null) {
            showMessage("Publishing is still in progress");
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Discard Changes?")
                .setMessage(
                        "Any unsaved property information " +
                                "will be lost."
                )
                .setPositiveButton(
                        "Discard",
                        (dialog, which) -> finish()
                )
                .setNegativeButton("Continue Editing", null)
                .show();
    }


    private boolean isValidAmount(String value) {

        return value.matches(
                "[0-9]+(\\.[0-9]{1,2})?"
        );
    }


    private String normalizePhone(String phone) {

        phone = phone.replaceAll("[\\s()-]", "");

        if (phone.startsWith("+60")) {

            phone = "0" + phone.substring(3);

        } else if (phone.startsWith("60")) {

            phone = "0" + phone.substring(2);
        }

        return phone;
    }

    private void setLoading(boolean loading) {

        progressBar.setVisibility(
                loading ? View.VISIBLE : View.GONE
        );

        btnPublishProperty.setEnabled(
                !loading &&
                        profileVerified &&
                        (!isEditMode || editLoaded)
        );

        btnCancel.setEnabled(!loading);

        findViewById(R.id.btnBack)
                .setEnabled(!loading);

        if (isEditMode) {

            btnPublishProperty.setText(
                    loading
                            ? "Updating Property..."
                            : "Save Changes"
            );

        } else {

            btnPublishProperty.setText(
                    loading
                            ? "Uploading Property..."
                            : "Publish Property"
            );
        }

        findViewById(R.id.btnCamera)
                .setEnabled(!loading);

        findViewById(R.id.btnGallery)
                .setEnabled(!loading);

        ivPropertyPhoto.setEnabled(!loading);

        layoutPhotoPlaceholder.setEnabled(!loading);
    }

    private String getTextValue(EditText field) {

        return field.getText().toString().trim();
    }

    private void showError(
            EditText field,
            String message) {

        field.setError(message);
        field.requestFocus();
    }

    private void showMessage(String message) {

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_LONG
        ).show();
    }
}