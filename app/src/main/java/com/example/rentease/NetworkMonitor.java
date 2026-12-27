package com.example.rentease;

import android.content.Context;
import android.graphics.Color;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import com.google.android.material.snackbar.Snackbar;

public class NetworkMonitor {

    private final ConnectivityManager connectivityManager;

    private final View rootView;

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private Snackbar networkSnackbar;

    private Boolean previousStatus = null;

    private volatile boolean monitoring = false;

    private final Runnable checkConnection =
            this::updateConnectionStatus;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public NetworkMonitor(Context context, View rootView) {

        this.rootView = rootView;

        connectivityManager =
                (ConnectivityManager) context
                        .getApplicationContext()
                        .getSystemService(
                                Context.CONNECTIVITY_SERVICE
                        );
    }

    // ==========================================
    // NETWORK CALLBACK
    // ==========================================

    private final ConnectivityManager.NetworkCallback
            networkCallback =
            new ConnectivityManager.NetworkCallback() {

                @Override
                public void onAvailable(Network network) {

                    scheduleConnectionCheck();
                }

                @Override
                public void onLost(Network network) {

                    scheduleConnectionCheck();
                }

                @Override
                public void onCapabilitiesChanged(
                        Network network,
                        NetworkCapabilities capabilities) {

                    scheduleConnectionCheck();
                }
            };

    // ==========================================
    // START MONITORING
    // ==========================================

    public void startMonitoring() {

        if (monitoring || connectivityManager == null) {
            return;
        }

        monitoring = true;

        connectivityManager.registerDefaultNetworkCallback(
                networkCallback
        );

        updateConnectionStatus();
    }

    // ==========================================
    // STOP MONITORING
    // ==========================================

    public void stopMonitoring() {

        if (!monitoring) {
            return;
        }

        monitoring = false;

        connectivityManager.unregisterNetworkCallback(
                networkCallback
        );

        handler.removeCallbacks(checkConnection);

        if (networkSnackbar != null) {

            networkSnackbar.dismiss();
            networkSnackbar = null;
        }

        previousStatus = null;
    }

    // ==========================================
    // SCHEDULE CONNECTION CHECK
    // ==========================================

    private void scheduleConnectionCheck() {

        if (!monitoring) {
            return;
        }

        handler.removeCallbacks(checkConnection);

        handler.postDelayed(checkConnection, 500);
    }

    // ==========================================
    // CHECK INTERNET CONNECTION
    // ==========================================

    public boolean isConnected() {

        if (connectivityManager == null) {
            return false;
        }

        Network network =
                connectivityManager.getActiveNetwork();

        if (network == null) {
            return false;
        }

        NetworkCapabilities capabilities =
                connectivityManager.getNetworkCapabilities(
                        network
                );

        return capabilities != null

                && capabilities.hasCapability(
                NetworkCapabilities
                        .NET_CAPABILITY_INTERNET
        )

                && capabilities.hasCapability(
                NetworkCapabilities
                        .NET_CAPABILITY_VALIDATED
        );
    }

    // ==========================================
    // UPDATE CONNECTION STATUS
    // ==========================================

    private void updateConnectionStatus() {

        if (!monitoring) {
            return;
        }

        boolean connected = isConnected();

        if (previousStatus != null
                && previousStatus == connected) {
            return;
        }

        if (!connected) {

            showOfflineBanner();

        } else if (Boolean.FALSE.equals(previousStatus)) {

            showOnlineBanner();
        }

        previousStatus = connected;
    }

    // ==========================================
    // OFFLINE BANNER
    // ==========================================

    private void showOfflineBanner() {

        if (networkSnackbar != null) {

            networkSnackbar.dismiss();
        }

        networkSnackbar = Snackbar.make(
                rootView,
                "No internet connection",
                Snackbar.LENGTH_INDEFINITE
        );

        networkSnackbar.setBackgroundTint(
                Color.parseColor("#B91C1C")
        );

        networkSnackbar.setTextColor(Color.WHITE);

        networkSnackbar.setAction(
                "CHECK",
                v -> {

                    previousStatus = null;

                    if (isConnected()) {

                        previousStatus = false;
                    }

                    updateConnectionStatus();
                }
        );

        networkSnackbar.setActionTextColor(Color.WHITE);

        networkSnackbar.show();
    }

    // ==========================================
    // ONLINE BANNER
    // ==========================================

    private void showOnlineBanner() {

        if (networkSnackbar != null) {

            networkSnackbar.dismiss();
        }

        networkSnackbar = Snackbar.make(
                rootView,
                "Back online",
                3000
        );

        networkSnackbar.setBackgroundTint(
                Color.parseColor("#047857")
        );

        networkSnackbar.setTextColor(Color.WHITE);

        networkSnackbar.show();
    }
}