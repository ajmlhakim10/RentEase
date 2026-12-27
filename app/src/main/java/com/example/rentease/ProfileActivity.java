package com.example.rentease;

import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;

import android.graphics.Bitmap;
import android.net.Uri;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.FileProvider;

import com.bumptech.glide.request.FutureTarget;
import com.google.firebase.firestore.FieldValue;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;

import com.google.firebase.firestore.FieldValue;

import java.util.HashMap;
import java.util.Map;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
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
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.Blob;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public class ProfileActivity extends AppCompatActivity {

    // FIREBASE

    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private FirebaseUser currentUser;

    private ListenerRegistration profileListener;
    private ListenerRegistration photoListener;

    // USER INTERFACE

    private ImageView ivProfilePhoto;

    private TextView tvProfileName;
    private TextView tvProfileEmail;
    private TextView tvProfileRole;

    private TextView tvFullName;
    private TextView tvEmail;
    private TextView tvPhone;
    private TextView tvMemberSince;

    private ProgressBar progressBar;

    // USER INFORMATION

    private String fullName = "";
    private String phone = "";
    private String role = "";

    private boolean profileLoaded = false;
    // PROFILE PHOTO MANAGEMENT

    private Uri cameraImageUri;
    private File cameraImageFile;

    private boolean photoUploading = false;

    private static final int MAX_PHOTO_BYTES = 200000;

    private final ExecutorService imageExecutor =
            Executors.newSingleThreadExecutor();

    private ActivityResultLauncher<Uri> cameraLauncher;

    private ActivityResultLauncher<PickVisualMediaRequest>
            galleryLauncher;

    // ==========================================
    // ON CREATE
    // ==========================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);

        setContentView(R.layout.activity_profile);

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

        currentUser = auth.getCurrentUser();

        if (currentUser == null) {
            returnToMain();
            return;
        }

        initializeViews();
        setupImageLaunchers();
        setupButtons();
        displayMemberSince();

        if (savedInstanceState != null) {

            String cameraPath = savedInstanceState
                    .getString("profileCameraPath");

            if (cameraPath != null) {

                cameraImageFile = new File(cameraPath);

                cameraImageUri = FileProvider.getUriForFile(
                        this,
                        getPackageName() + ".fileprovider",
                        cameraImageFile
                );
            }
        }
    }

    // ==========================================
    // INITIALIZE VIEWS
    // ==========================================

    private void initializeViews() {

        ivProfilePhoto = findViewById(R.id.ivProfilePhoto);

        tvProfileName = findViewById(R.id.tvProfileName);
        tvProfileEmail = findViewById(R.id.tvProfileEmail);
        tvProfileRole = findViewById(R.id.tvProfileRole);

        tvFullName = findViewById(R.id.tvFullName);
        tvEmail = findViewById(R.id.tvEmail);
        tvPhone = findViewById(R.id.tvPhone);
        tvMemberSince = findViewById(R.id.tvMemberSince);

        progressBar = findViewById(R.id.progressBar);
    }

    // ==========================================
    // SETUP BUTTONS
    // ==========================================

    private void setupButtons() {

        findViewById(R.id.btnBack)
                .setOnClickListener(v -> finish());

        findViewById(R.id.btnEditProfile)
                .setOnClickListener(v -> showEditProfileDialog());

        findViewById(R.id.btnEditInformation)
                .setOnClickListener(v -> showEditProfileDialog());

        findViewById(R.id.btnChangePhoto)
                .setOnClickListener(v ->
                        showPhotoOptions());

        ivProfilePhoto.setOnClickListener(v ->
                showPhotoOptions());

        findViewById(R.id.btnChangePassword)
                .setOnClickListener(v ->
                        showChangePasswordDialog());

        findViewById(R.id.btnProfileNotifications)
                .setOnClickListener(v -> {

                    Intent intent = new Intent(
                            ProfileActivity.this,
                            NotificationsActivity.class
                    );

                    startActivity(intent);
                });

        findViewById(R.id.btnLogout)
                .setOnClickListener(v -> confirmLogout());
    }

    // ==========================================
    // LOAD USER PROFILE
    // ==========================================

    private void loadUserProfile() {

        progressBar.setVisibility(View.VISIBLE);

        profileListener = db.collection("users")
                .document(currentUser.getUid())
                .addSnapshotListener(this, (document, error) -> {

                    progressBar.setVisibility(View.GONE);

                    if (error != null) {

                        showMessage("Failed to load profile");
                        return;
                    }

                    if (document == null || !document.exists()) {

                        showMessage("Profile not found");
                        return;
                    }

                    fullName = document.getString("fullName");
                    phone = document.getString("phone");
                    role = document.getString("role");

                    String email = currentUser.getEmail();

                    if (fullName == null) fullName = "";
                    if (phone == null) phone = "";
                    if (role == null) role = "";
                    if (email == null) email = "";

                    tvProfileName.setText(fullName);
                    tvProfileEmail.setText(email);
                    tvProfileRole.setText(role);

                    tvFullName.setText(fullName);
                    tvEmail.setText(email);
                    tvPhone.setText(phone);

                    profileLoaded = true;
                });
    }

    // ==========================================
    // LOAD PROFILE PHOTO
    // ==========================================

    private void loadProfilePhoto() {

        photoListener = db.collection("users")
                .document(currentUser.getUid())
                .collection("profilePhotos")
                .document("avatar")
                .addSnapshotListener(this, (document, error) -> {

                    if (error != null) {

                        showMessage("Failed to load profile photo");
                        return;
                    }

                    if (document != null && document.exists()) {

                        Blob imageData = document.getBlob("imageData");

                        if (imageData != null) {

                            Glide.with(this)
                                    .load(imageData.toBytes())
                                    .circleCrop()
                                    .placeholder(R.drawable.ic_person)
                                    .error(R.drawable.ic_person)
                                    .into(ivProfilePhoto);

                            return;
                        }
                    }

                    Glide.with(this).clear(ivProfilePhoto);

                    ivProfilePhoto.setImageResource(
                            R.drawable.ic_person
                    );
                });
    }

    // ==========================================
    // DISPLAY ACCOUNT CREATION DATE
    // ==========================================

    private void displayMemberSince() {

        if (currentUser.getMetadata() == null) {

            tvMemberSince.setText("Unavailable");
            return;
        }

        long creationTime = currentUser.getMetadata()
                .getCreationTimestamp();

        SimpleDateFormat dateFormat = new SimpleDateFormat(
                "dd MMMM yyyy",
                Locale.ENGLISH
        );

        dateFormat.setTimeZone(
                TimeZone.getTimeZone("Asia/Kuala_Lumpur")
        );

        tvMemberSince.setText(
                dateFormat.format(new Date(creationTime))
        );
    }
    // ==========================================
// CHANGE PASSWORD DIALOG
// ==========================================

    private void showChangePasswordDialog() {

        LinearLayout container = new LinearLayout(this);

        container.setOrientation(LinearLayout.VERTICAL);

        int padding = (int) (
                24 * getResources().getDisplayMetrics().density
        );

        container.setPadding(
                padding,
                padding / 2,
                padding,
                0
        );

        // CURRENT PASSWORD

        EditText inputCurrentPassword =
                createPasswordField("Current Password");

        container.addView(inputCurrentPassword);

        // NEW PASSWORD

        EditText inputNewPassword =
                createPasswordField("New Password");

        container.addView(inputNewPassword);

        // CONFIRM PASSWORD

        EditText inputConfirmPassword =
                createPasswordField("Confirm New Password");

        container.addView(inputConfirmPassword);

        // CREATE DIALOG

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Change Password")
                .setView(container)
                .setPositiveButton("Save Changes", null)
                .setNegativeButton("Cancel", null)
                .create();

        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {

                    String currentPassword = inputCurrentPassword
                            .getText().toString();

                    String newPassword = inputNewPassword
                            .getText().toString();

                    String confirmPassword = inputConfirmPassword
                            .getText().toString();

                    // VALIDATE CURRENT PASSWORD

                    if (currentPassword.isEmpty()) {

                        inputCurrentPassword.setError(
                                "Current password is required"
                        );

                        inputCurrentPassword.requestFocus();
                        return;
                    }

                    // VALIDATE NEW PASSWORD

                    if (newPassword.isEmpty()) {

                        inputNewPassword.setError(
                                "New password is required"
                        );

                        inputNewPassword.requestFocus();
                        return;
                    }

                    if (newPassword.length() < 8) {

                        inputNewPassword.setError(
                                "Password must contain at least 8 characters"
                        );

                        inputNewPassword.requestFocus();
                        return;
                    }

                    if (newPassword.equals(currentPassword)) {

                        inputNewPassword.setError(
                                "Please choose a different password"
                        );

                        inputNewPassword.requestFocus();
                        return;
                    }

                    // VALIDATE CONFIRM PASSWORD

                    if (confirmPassword.isEmpty()) {

                        inputConfirmPassword.setError(
                                "Please confirm your new password"
                        );

                        inputConfirmPassword.requestFocus();
                        return;
                    }

                    if (!newPassword.equals(confirmPassword)) {

                        inputConfirmPassword.setError(
                                "Passwords do not match"
                        );

                        inputConfirmPassword.requestFocus();
                        return;
                    }

                    changePassword(
                            currentPassword,
                            newPassword,
                            inputCurrentPassword,
                            dialog
                    );
                });
    }

// ==========================================
// CREATE PASSWORD INPUT FIELD
// ==========================================

    private EditText createPasswordField(String hint) {

        EditText input = new EditText(this);

        input.setHint(hint);

        input.setInputType(
                InputType.TYPE_CLASS_TEXT
                        | InputType.TYPE_TEXT_VARIATION_PASSWORD
        );

        input.setSingleLine(true);

        return input;
    }

// ==========================================
// VERIFY AND CHANGE PASSWORD
// ==========================================

    private void changePassword(
            String currentPassword,
            String newPassword,
            EditText inputCurrentPassword,
            AlertDialog dialog) {

        FirebaseUser user = auth.getCurrentUser();

        if (user == null || user.getEmail() == null
                || !user.getUid().equals(currentUser.getUid())) {

            showMessage("Please log in again");
            return;
        }

        setPasswordLoading(dialog, true);

        AuthCredential credential =
                EmailAuthProvider.getCredential(
                        user.getEmail(),
                        currentPassword
                );

        // VERIFY CURRENT PASSWORD

        user.reauthenticate(credential)
                .addOnSuccessListener(unused -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    // UPDATE PASSWORD

                    user.updatePassword(newPassword)
                            .addOnSuccessListener(result -> {

                                if (isFinishing() || isDestroyed()) {
                                    return;
                                }

                                dialog.dismiss();

                                showMessage(
                                        "Password changed successfully"
                                );
                            })
                            .addOnFailureListener(error -> {

                                if (isFinishing() || isDestroyed()) {
                                    return;
                                }

                                setPasswordLoading(dialog, false);

                                if (error instanceof
                                        FirebaseAuthWeakPasswordException) {

                                    showMessage(
                                            "Please choose a stronger password"
                                    );

                                } else {

                                    showMessage(
                                            "Unable to update password. Please try again."
                                    );
                                }
                            });
                })
                .addOnFailureListener(error -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    setPasswordLoading(dialog, false);

                    if (error instanceof
                            FirebaseAuthInvalidCredentialsException) {

                        inputCurrentPassword.setError(
                                "Incorrect current password"
                        );

                        inputCurrentPassword.requestFocus();

                    } else {

                        showMessage(
                                "Unable to verify your password. Please try again."
                        );
                    }
                });
    }

// ==========================================
// PASSWORD LOADING STATE
// ==========================================

    private void setPasswordLoading(
            AlertDialog dialog,
            boolean loading) {

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setEnabled(!loading);

        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
                .setEnabled(!loading);

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setText(
                        loading ? "Updating..." : "Save Changes"
                );

        dialog.setCancelable(!loading);
    }

    // ==========================================
    // LOGOUT CONFIRMATION
    // ==========================================

    private void confirmLogout() {

        new AlertDialog.Builder(this)
                .setTitle("Log Out")
                .setMessage(
                        "Are you sure you want to log out of RentEase?"
                )
                .setPositiveButton("Log Out", (dialog, which) -> {

                    auth.signOut();

                    returnToMain();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void returnToMain() {

        Intent intent = new Intent(
                ProfileActivity.this,
                MainActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }
    // ==========================================
// SETUP IMAGE LAUNCHERS
// ==========================================

    private void setupImageLaunchers() {

        // CAMERA

        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(),
                success -> {

                    if (success && cameraImageUri != null) {

                        uploadProfilePhoto(cameraImageUri);

                    } else {

                        clearCameraFile();
                    }
                }
        );

        // GALLERY

        galleryLauncher = registerForActivityResult(
                new ActivityResultContracts.PickVisualMedia(),
                uri -> {

                    if (uri != null) {

                        uploadProfilePhoto(uri);
                    }
                }
        );
    }

// ==========================================
// PROFILE PHOTO OPTIONS
// ==========================================

    private void showPhotoOptions() {

        if (photoUploading) {

            showMessage("Please wait for the upload to finish");
            return;
        }

        String[] options = {

                "Take New Photo",
                "Choose from Gallery",
                "Remove Photo"
        };

        new AlertDialog.Builder(this)
                .setTitle("Profile Picture")
                .setItems(options, (dialog, which) -> {

                    if (which == 0) {

                        openProfileCamera();

                    } else if (which == 1) {

                        openProfileGallery();

                    } else if (which == 2) {

                        confirmRemovePhoto();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

// ==========================================
// OPEN CAMERA
// ==========================================

    private void openProfileCamera() {

        try {

            File directory = new File(
                    getCacheDir(),
                    "property_images"
            );

            if (!directory.exists() && !directory.mkdirs()) {

                showMessage("Unable to prepare camera folder");
                return;
            }

            cameraImageFile = File.createTempFile(
                    "profile_",
                    ".jpg",
                    directory
            );

            cameraImageUri = FileProvider.getUriForFile(
                    this,
                    getPackageName() + ".fileprovider",
                    cameraImageFile
            );

            cameraLauncher.launch(cameraImageUri);

        } catch (IOException | RuntimeException e) {

            clearCameraFile();

            showMessage("Unable to open camera");
        }
    }

// ==========================================
// OPEN GALLERY
// ==========================================

    private void openProfileGallery() {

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

            showMessage("Unable to open gallery");
        }
    }

// ==========================================
// CLEAR TEMPORARY CAMERA FILE
// ==========================================

    private void clearCameraFile() {

        if (cameraImageFile != null
                && cameraImageFile.exists()) {

            cameraImageFile.delete();
        }

        cameraImageFile = null;
        cameraImageUri = null;
    }

// ==========================================
// SAVE CAMERA STATE
// ==========================================

    @Override
    protected void onSaveInstanceState(Bundle outState) {

        if (cameraImageFile != null) {

            outState.putString(
                    "profileCameraPath",
                    cameraImageFile.getAbsolutePath()
            );
        }

        super.onSaveInstanceState(outState);
    }
    // ==========================================
// UPLOAD PROFILE PHOTO
// ==========================================

    private void uploadProfilePhoto(Uri imageUri) {

        if (photoUploading) {
            return;
        }

        if (imageUri == null) {

            showMessage("Please select a valid image");
            return;
        }

        setPhotoLoading(true);

        boolean fromCamera = imageUri.equals(cameraImageUri);

        imageExecutor.execute(() -> {

            try {

                byte[] imageBytes = compressProfilePhoto(imageUri);

                if (imageBytes == null
                        || imageBytes.length == 0
                        || imageBytes.length > MAX_PHOTO_BYTES) {

                    runOnUiThread(() -> {

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        setPhotoLoading(false);

                        showMessage(
                                "Unable to compress image. Please choose another photo."
                        );
                    });

                    return;
                }

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    FirebaseUser user = auth.getCurrentUser();

                    if (user == null
                            || !user.getUid().equals(currentUser.getUid())) {

                        setPhotoLoading(false);
                        return;
                    }

                    Map<String, Object> photoData = new HashMap<>();

                    photoData.put(
                            "imageData",
                            Blob.fromBytes(imageBytes)
                    );

                    photoData.put(
                            "updatedAt",
                            FieldValue.serverTimestamp()
                    );

                    db.collection("users")
                            .document(currentUser.getUid())
                            .collection("profilePhotos")
                            .document("avatar")
                            .set(photoData)
                            .addOnSuccessListener(unused -> {

                                if (isFinishing() || isDestroyed()) {
                                    return;
                                }

                                setPhotoLoading(false);

                                showMessage(
                                        "Profile picture updated successfully"
                                );
                            })
                            .addOnFailureListener(error -> {

                                if (isFinishing() || isDestroyed()) {
                                    return;
                                }

                                setPhotoLoading(false);

                                showMessage(
                                        "Failed to upload profile picture"
                                );
                            });
                });

            } catch (Exception e) {

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    setPhotoLoading(false);

                    showMessage("Unable to process selected image");
                });

            } finally {

                if (fromCamera) {

                    runOnUiThread(this::clearCameraFile);
                }
            }
        });
    }

// ==========================================
// COMPRESS PROFILE PHOTO
// ==========================================

    private byte[] compressProfilePhoto(Uri imageUri)
            throws Exception {

        FutureTarget<Bitmap> target = Glide
                .with(getApplicationContext())
                .asBitmap()
                .load(imageUri)
                .centerCrop()
                .submit(600, 600);

        try {

            Bitmap bitmap = target.get();

            ByteArrayOutputStream outputStream =
                    new ByteArrayOutputStream();

            int quality = 90;

            while (quality >= 30) {

                outputStream.reset();

                boolean success = bitmap.compress(
                        Bitmap.CompressFormat.JPEG,
                        quality,
                        outputStream
                );

                if (!success) {
                    return null;
                }

                if (outputStream.size() <= MAX_PHOTO_BYTES) {

                    return outputStream.toByteArray();
                }

                quality -= 10;
            }

            return null;

        } finally {

            Glide.with(getApplicationContext())
                    .clear(target);
        }
    }

// ==========================================
// CONFIRM REMOVE PROFILE PHOTO
// ==========================================

    private void confirmRemovePhoto() {

        new AlertDialog.Builder(this)
                .setTitle("Remove Profile Picture")
                .setMessage(
                        "Are you sure you want to remove your profile picture?"
                )
                .setPositiveButton("Remove", (dialog, which) -> {

                    removeProfilePhoto();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

// ==========================================
// REMOVE PROFILE PHOTO
// ==========================================

    private void removeProfilePhoto() {

        if (photoUploading) {
            return;
        }

        setPhotoLoading(true);

        db.collection("users")
                .document(currentUser.getUid())
                .collection("profilePhotos")
                .document("avatar")
                .delete()
                .addOnSuccessListener(unused -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    setPhotoLoading(false);

                    Glide.with(this).clear(ivProfilePhoto);

                    ivProfilePhoto.setImageResource(
                            R.drawable.ic_person
                    );

                    showMessage(
                            "Profile picture removed successfully"
                    );
                })
                .addOnFailureListener(error -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    setPhotoLoading(false);

                    showMessage(
                            "Failed to remove profile picture"
                    );
                });
    }

// ==========================================
// PROFILE PHOTO LOADING STATE
// ==========================================

    private void setPhotoLoading(boolean loading) {

        photoUploading = loading;

        progressBar.setVisibility(
                loading ? View.VISIBLE : View.GONE
        );

        findViewById(R.id.btnChangePhoto)
                .setEnabled(!loading);

        ivProfilePhoto.setEnabled(!loading);
    }
    // ==========================================
// EDIT PROFILE INFORMATION
// ==========================================

    private void showEditProfileDialog() {

        if (!profileLoaded) {

            showMessage("Please wait for your profile to load");
            return;
        }

        LinearLayout container = new LinearLayout(this);

        container.setOrientation(LinearLayout.VERTICAL);

        int padding = (int) (
                24 * getResources().getDisplayMetrics().density
        );

        container.setPadding(
                padding,
                padding / 2,
                padding,
                0
        );

        // FULL NAME

        EditText inputName = new EditText(this);

        inputName.setHint("Full Name");
        inputName.setText(fullName);

        inputName.setInputType(
                InputType.TYPE_CLASS_TEXT
                        | InputType.TYPE_TEXT_FLAG_CAP_WORDS
                        | InputType.TYPE_TEXT_VARIATION_PERSON_NAME
        );

        inputName.setSingleLine(true);

        container.addView(inputName);

        // PHONE NUMBER

        EditText inputPhone = new EditText(this);

        inputPhone.setHint("Phone Number");
        inputPhone.setText(phone);

        inputPhone.setInputType(
                InputType.TYPE_CLASS_PHONE
        );

        inputPhone.setSingleLine(true);

        container.addView(inputPhone);

        // CREATE DIALOG

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Edit Personal Information")
                .setView(container)
                .setPositiveButton("Save Changes", null)
                .setNegativeButton("Cancel", null)
                .create();

        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {

                    String newName = inputName.getText()
                            .toString().trim();

                    String newPhone = inputPhone.getText()
                            .toString().trim()
                            .replaceAll("[\\s-]", "");

                    // VALIDATE NAME

                    if (newName.isEmpty()) {

                        inputName.setError(
                                "Full name is required"
                        );

                        inputName.requestFocus();
                        return;
                    }

                    if (newName.length() < 2
                            || newName.length() > 100) {

                        inputName.setError(
                                "Name must contain 2 to 100 characters"
                        );

                        inputName.requestFocus();
                        return;
                    }

                    // VALIDATE PHONE

                    if (newPhone.isEmpty()) {

                        inputPhone.setError(
                                "Phone number is required"
                        );

                        inputPhone.requestFocus();
                        return;
                    }

                    if (!newPhone.matches("^01[0-9]{8,9}$")) {

                        inputPhone.setError(
                                "Enter a valid Malaysian phone number"
                        );

                        inputPhone.requestFocus();
                        return;
                    }

                    // CHECK FOR CHANGES

                    if (newName.equals(fullName)
                            && newPhone.equals(phone)) {

                        showMessage("No changes detected");
                        return;
                    }

                    // SAVE CHANGES

                    updateProfileInformation(
                            newName,
                            newPhone,
                            dialog
                    );
                });
    }

// ==========================================
// UPDATE PROFILE IN FIRESTORE
// ==========================================

    private void updateProfileInformation(
            String newName,
            String newPhone,
            AlertDialog dialog) {

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setEnabled(false);

        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
                .setEnabled(false);

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setText("Saving...");

        dialog.setCancelable(false);

        Map<String, Object> updates = new HashMap<>();

        updates.put("fullName", newName);
        updates.put("phone", newPhone);

        db.collection("users")
                .document(currentUser.getUid())
                .update(updates)
                .addOnSuccessListener(unused -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    dialog.dismiss();

                    showMessage(
                            "Profile updated successfully"
                    );
                })
                .addOnFailureListener(error -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                            .setEnabled(true);

                    dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
                            .setEnabled(true);

                    dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                            .setText("Save Changes");

                    dialog.setCancelable(true);

                    showMessage(
                            "Failed to update profile. Please try again."
                    );
                });
    }

    // ==========================================
    // HELPER METHOD
    // ==========================================

    private void showMessage(String message) {

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }

    // ==========================================
    // ACTIVITY LIFECYCLE
    // ==========================================

    @Override
    protected void onStart() {

        super.onStart();

        FirebaseUser user = auth.getCurrentUser();

        if (user == null || currentUser == null
                || !user.getUid().equals(currentUser.getUid())) {

            if (!isFinishing()) {
                returnToMain();
            }

            return;
        }

        loadUserProfile();
        loadProfilePhoto();
    }

    @Override
    protected void onStop() {

        super.onStop();

        if (profileListener != null) {

            profileListener.remove();
            profileListener = null;
        }

        if (photoListener != null) {

            photoListener.remove();
            photoListener = null;
        }
    }
    @Override
    protected void onDestroy() {

        imageExecutor.shutdown();

        super.onDestroy();
    }
}