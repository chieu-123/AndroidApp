package com.luuvanchieu.m_hike_native.utils;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.util.Log;

import androidx.core.app.ActivityCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.model.LatLng;

/**
 * Utility class for retrieving the user's current GPS coordinates.
 *
 * <p>This helper provides methods to:
 * <ul>
 *      Check location permission</li>
 *      Request runtime location permission</li>
 *      Retrieve the current location (latitude & longitude)</li>
 * </ul>
 *
 * <p>Usage example:
 * <pre>
 * LocationHelper locationHelper = new LocationHelper(context);
 * if (locationHelper.hasLocationPermission()) {
 *     locationHelper.getCurrentLocation(new LocationHelper.LocationCallback() {
 *         public void onSuccess(LatLng location) {
 *             // Handle location
 *         }
 *         public void onError(String error) {
 *             // Handle error
 *         }
 *     });
 * }
 * </pre>
 *
 * @author Luu Van Chieu
 * @version 1.0
 * @since 2025-10-25
 */
public class LocationHelper {
    private static final String TAG = "LocationHelper"; // Tag used for logging purposes
    public static final int LOCATION_PERMISSION_REQUEST_CODE = 1002; // code used for location permission requests
    private final Context context;
    private final FusedLocationProviderClient fusedLocationClient;
    // Constructs a new LocationHelper instance
    public LocationHelper(Context context) {
        this.context = context;
        this.fusedLocationClient = LocationServices.getFusedLocationProviderClient(context);
    }

    /**
     * Retrieves the device's current location if permission is granted.

     * This method uses the Fused Location Provider to get the last known location.
     * If permission is not granted, the callback's onError method will be invoked.

     * @param callback The callback to receive location result or error
     * @throws SecurityException if location permission is not granted (suppressed by annotation)
     */
    @SuppressWarnings("MissingPermission")
    public void getCurrentLocation(LocationCallback callback) {
        // Check if location permission has been granted
        if (hasLocationPermission()) {
            // Request the last known location from the device
            fusedLocationClient.getLastLocation()
                    .addOnSuccessListener(location -> {
                        if (location != null) {
                            // Convert location to LatLng object
                            LatLng latLng = new LatLng(location.getLatitude(), location.getLongitude());
                            callback.onSuccess(latLng);
                        } else {
                            // Location is null (GPS may be off or no cached location)
                            Log.e(TAG, "Location is null");
                            callback.onError("Cannot get current location");
                        }
                    })
                    .addOnFailureListener(e -> {
                        // Failed to retrieve location
                        Log.e(TAG, "Failed to get location", e);
                        callback.onError("Failed to get location: " + e.getMessage());
                    });
        } else {
            // Permission not granted
            Log.e(TAG, "Location permission not granted");
            callback.onError("Location permission not granted");
        }
    }

    // Checks if the app has been granted location permissions
    public boolean hasLocationPermission() {
        return ActivityCompat.checkSelfPermission(context,
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    // Requests location permissions from the user at runtime
    public void requestLocationPermission(Activity activity) {
        ActivityCompat.requestPermissions(activity,
                new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                },
                LOCATION_PERMISSION_REQUEST_CODE);
    }

    // Callback interface for receiving location retrieval results
    public interface LocationCallback {
        // Called when location retrieval is successful
        void onSuccess(LatLng location);
        // Called when an error occurs during location retrieval
        void onError(String error);
    }
}