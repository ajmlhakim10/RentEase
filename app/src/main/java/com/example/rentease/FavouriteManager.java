package com.example.rentease;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.core.widget.ImageViewCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class FavouriteManager {

    private final Activity activity;

    private final FirebaseAuth auth;
    private final FirebaseFirestore db;

    private ListenerRegistration favouriteListener;

    private final Set<String> favouriteIds =
            new HashSet<>();

    private final Set<String> pendingIds =
            new HashSet<>();

    private Runnable onFavouritesChanged;

    private boolean favouritesLoaded = false;

    private String activeUserId;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public FavouriteManager(Activity activity) {

        this.activity = activity;

        auth = FirebaseAuth.getInstance();

        db = FirebaseFirestore.getInstance();
    }

    // ==========================================
    // GET FAVOURITES COLLECTION
    // ==========================================

    private CollectionReference getFavouritesCollection(
            String userId) {

        return db.collection("users")
                .document(userId)
                .collection("favourites");
    }

    // ==========================================
    // LISTEN FOR FAVOURITE CHANGES
    // ==========================================

    public void startListening(Runnable callback) {

        stopListening();

        FirebaseUser user = auth.getCurrentUser();

        if (user == null) {
            return;
        }

        activeUserId = user.getUid();

        onFavouritesChanged = callback;

        favouritesLoaded = false;

        favouriteListener =
                getFavouritesCollection(activeUserId)

                        .addSnapshotListener(
                                (snapshots, error) -> {

                                    if (activity.isFinishing() ||
                                            activity.isDestroyed()) {

                                        return;
                                    }

                                    if (error != null || snapshots == null) {

                                        favouritesLoaded = false;

                                        favouriteIds.clear();

                                        notifyChanges();

                                        showMessage(
                                                "Unable to load favourites"
                                        );

                                        return;
                                    }

                                    favouriteIds.clear();

                                    for (DocumentSnapshot document :
                                            snapshots.getDocuments()) {

                                        favouriteIds.add(
                                                document.getId()
                                        );
                                    }

                                    favouritesLoaded = true;

                                    notifyChanges();
                                });
    }

    // ==========================================
    // STOP FIREBASE LISTENER
    // ==========================================

    public void stopListening() {

        if (favouriteListener != null) {

            favouriteListener.remove();

            favouriteListener = null;
        }

        onFavouritesChanged = null;

        favouritesLoaded = false;

        favouriteIds.clear();

        activeUserId = null;
    }

    // ==========================================
    // CHECK FAVOURITE STATUS
    // ==========================================

    public boolean isFavourite(String propertyId) {

        return favouriteIds.contains(propertyId);
    }

    public boolean isLoaded() {

        return favouritesLoaded;
    }

    // ==========================================
    // SAVE OR REMOVE FAVOURITE
    // ==========================================

    public void toggleFavourite(String propertyId) {

        FirebaseUser user = auth.getCurrentUser();

        if (user == null ||
                !user.getUid().equals(activeUserId)) {

            showMessage("Please log in again");

            return;
        }

        if (!favouritesLoaded) {

            showMessage("Please wait for favourites to load");

            return;
        }

        if (propertyId == null ||
                propertyId.trim().isEmpty()) {

            showMessage("Invalid property information");

            return;
        }

        // Prevent repeated clicks
        if (pendingIds.contains(propertyId)) {
            return;
        }

        pendingIds.add(propertyId);

        notifyChanges();

        if (isFavourite(propertyId)) {

            removeFavourite(
                    user.getUid(),
                    propertyId
            );

        } else {

            saveFavourite(
                    user.getUid(),
                    propertyId
            );
        }
    }

    // ==========================================
    // SAVE PROPERTY TO FAVOURITES
    // ==========================================

    private void saveFavourite(
            String userId,
            String propertyId) {

        Map<String, Object> favourite =
                new HashMap<>();

        favourite.put(
                "propertyId",
                propertyId
        );

        favourite.put(
                "savedAt",
                FieldValue.serverTimestamp()
        );

        getFavouritesCollection(userId)
                .document(propertyId)
                .set(favourite)
                .addOnCompleteListener(task -> {

                    pendingIds.remove(propertyId);

                    if (!userId.equals(activeUserId)) {
                        return;
                    }

                    if (task.isSuccessful()) {

                        showMessage(
                                "Property saved to favourites"
                        );

                    } else {

                        showMessage(
                                "Unable to save this property"
                        );
                    }

                    notifyChanges();
                });
    }

    // ==========================================
    // REMOVE PROPERTY FROM FAVOURITES
    // ==========================================

    private void removeFavourite(
            String userId,
            String propertyId) {

        getFavouritesCollection(userId)
                .document(propertyId)
                .delete()
                .addOnCompleteListener(task -> {

                    pendingIds.remove(propertyId);

                    if (!userId.equals(activeUserId)) {
                        return;
                    }

                    if (task.isSuccessful()) {

                        showMessage(
                                "Property removed from favourites"
                        );

                    } else {

                        showMessage(
                                "Unable to remove favourite"
                        );
                    }

                    notifyChanges();
                });
    }

    // ==========================================
    // UPDATE HEART ICON
    // ==========================================

    public void updateHeartIcon(
            ImageView heartButton,
            String propertyId) {

        boolean saved = isFavourite(propertyId);

        if (saved) {

            heartButton.setImageResource(
                    R.drawable.ic_favourite
            );

            ImageViewCompat.setImageTintList(
                    heartButton,
                    ColorStateList.valueOf(
                            Color.parseColor("#E11D48")
                    )
            );

            heartButton.setContentDescription(
                    "Remove from favourites"
            );

        } else {

            heartButton.setImageResource(
                    R.drawable.ic_favourite_outline
            );

            ImageViewCompat.setImageTintList(
                    heartButton,
                    ColorStateList.valueOf(
                            Color.parseColor("#6B7280")
                    )
            );

            heartButton.setContentDescription(
                    "Save to favourites"
            );
        }

        boolean enabled =
                favouritesLoaded &&
                        !pendingIds.contains(propertyId);

        heartButton.setEnabled(enabled);

        heartButton.setAlpha(enabled ? 1.0f : 0.6f);
    }

    // ==========================================
    // REFRESH USER INTERFACE
    // ==========================================

    private void notifyChanges() {

        if (onFavouritesChanged != null &&
                !activity.isFinishing() &&
                !activity.isDestroyed()) {

            onFavouritesChanged.run();
        }
    }

    // ==========================================
    // DISPLAY MESSAGE
    // ==========================================

    private void showMessage(String message) {

        if (!activity.isFinishing() &&
                !activity.isDestroyed()) {

            Toast.makeText(
                    activity,
                    message,
                    Toast.LENGTH_SHORT
            ).show();
        }
    }
}