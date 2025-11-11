package com.luuvanchieu.m_hike_native.utils;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.google.android.gms.maps.model.LatLng;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Helper class for interacting with OpenRouteService (ORS) Directions API.

 * This class provides methods to calculate walking routes between two points
 * using the OpenRouteService API. It handles API requests, response parsing,
 * and converts the route data into a usable format.
 * FREE tier: 2000 requests per day

 * @author Luu Van Chieu
 * @version 1.0
 * @since 2025-10-25
 */
public class OrsDirectionsHelper {

    private static final String TAG = "OrsDirectionsHelper";
    // OpenRouteService API endpoint for walking directions
    private static final String ORS_API_URL = "https://api.openrouteservice.org/v2/directions/foot-walking";
    private final OkHttpClient client; // HTTP client for making API requests
    private final Gson gson; // JSON parser for processing API responses
    private final String apiKey;

    // Constructs a new OrsDirectionsHelper instance
    public OrsDirectionsHelper(String apiKey) {
        this.client = new OkHttpClient();
        this.gson = new Gson();
        this.apiKey = apiKey;
    }
    // Requests a walking route between two locations.
    public void getWalkingRoute(LatLng origin, LatLng destination, DirectionsCallback callback) {
        // ORS format: longitude,latitude
        String url = ORS_API_URL +
                "?start=" + origin.longitude + "," + origin.latitude +
                "&end=" + destination.longitude + "," + destination.latitude;

        Log.d(TAG, "ORS API URL: " + url);
        // Build HTTP request with authorization header
        Request request = new Request.Builder()
                .url(url)
                .addHeader("Authorization", apiKey)
                .build();
        // Execute request asynchronously
        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@NotNull Call call, @NotNull IOException e) {
                Log.e(TAG, "ORS API failed", e);
                runOnMainThread(() -> callback.onError("Failed: " + e.getMessage()));
            }

            @Override
            public void onResponse(@NotNull Call call, @NotNull Response response) throws IOException {
                // Check if response is successful
                if (!response.isSuccessful()) {
                    String error = "API error: " + response.code() + " - " + response.body().string();
                    runOnMainThread(() -> callback.onError(error));
                    return;
                }
                // Read response body
                String jsonData = response.body().string();
                Log.d(TAG, "ORS Response: " + jsonData);

                try {
                    // Parse JSON response
                    JsonObject jsonObject = gson.fromJson(jsonData, JsonObject.class);
                    // Check for API error in response
                    if (jsonObject.has("error")) {
                        String errorMsg = jsonObject.getAsJsonObject("error").get("message").getAsString();
                        runOnMainThread(() -> callback.onError("ORS Error: " + errorMsg));
                        return;
                    }
                    // Extract route features
                    JsonArray features = jsonObject.getAsJsonArray("features");
                    if (features.isEmpty()) {
                        runOnMainThread(() -> callback.onError("No route found"));
                        return;
                    }
                    // Get first route (best route)
                    JsonObject feature = features.get(0).getAsJsonObject();
                    JsonObject geometry = feature.getAsJsonObject("geometry");
                    JsonObject properties = feature.getAsJsonObject("properties");
                    // Extract coordinates and convert to LatLng list
                    JsonArray coordinates = geometry.getAsJsonArray("coordinates");
                    List<LatLng> path = new ArrayList<>();

                    for (int i = 0; i < coordinates.size(); i++) {
                        JsonArray coordinate = coordinates.get(i).getAsJsonArray();
                        double lng = coordinate.get(0).getAsDouble();
                        double lat = coordinate.get(1).getAsDouble();
                        path.add(new LatLng(lat, lng));
                    }
                    // Extract distance and convert to kilometers
                    JsonObject summary = properties.getAsJsonObject("summary");
                    double distanceInMeters = summary.get("distance").getAsDouble();
                    double distanceInKm = distanceInMeters / 1000.0;

                    runOnMainThread(() -> callback.onSuccess(path, distanceInKm));
                    // Return result on main thread
                } catch (Exception e) {
                    Log.e(TAG, "Parsing error", e);
                    runOnMainThread(() -> callback.onError("Parse failed: " + e.getMessage()));
                }
            }
        });
    }

    private void runOnMainThread(Runnable runnable) {
        new Handler(Looper.getMainLooper()).post(runnable);
    }
    // Callback interface for receiving directions API results.
    public interface DirectionsCallback {
        void onSuccess(List<LatLng> path, double distanceInKm);
        void onError(String error);
    }
}