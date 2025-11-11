package com.luuvanchieu.m_hike_native.utils;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;

import com.google.android.gms.maps.model.LatLng;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;


/**
 * Helper class for interacting with OpenRouteService (ORS) Geocoding API.

 * This class provides autocomplete search functionality for locations using the OpenRouteService Geocoding API. It converts place names or addresses into
 geographic coordinates (latitude and longitude).

 * Features:
 Autocomplete search with suggestions as user types
 Focused on Vietnam locations
 Returns up to 10 matching results
 Uses the same API key as OrsDirectionsHelper

 * FREE tier: 2000 requests per day (shared with Directions API)

 * @author Luu Van Chieu
 * @version 1.0
 * @since 2025-10-25
 */
public class OrsGeocodingHelper {
    private static final String TAG = "OrsGeocoding";

    // ORS Geocoding API endpoint for autocomplete search
    private static final String ORS_GEOCODING_API = "https://api.openrouteservice.org/geocode/autocomplete";
    private final OkHttpClient client; // HTTP client for making API requests
    private final Gson gson; // JSON parser for processing API responses
    private final String apiKey; // API key

    // Constructs a new OrsGeocodingHelper instance.

    public OrsGeocodingHelper(String apiKey) {
        this.client = new OkHttpClient();
        this.gson = new Gson();
        this.apiKey = apiKey;
    }

    /**
     * Searches for locations matching the given query with autocomplete.

     * This method makes an asynchronous HTTP request to search for places
     * that match the search text. Results are filtered to Vietnam locations
     * and limited to 10 suggestions. The callback is invoked on the main thread.

     * @param query The search text. Can be partial text for autocomplete functionality.
     * @param callback The callback to receive search results or error messages. All results are focused on Vietnam locations.

     * @see SearchCallback
     * @see LocationResult
     */
    public void searchLocations(String query, SearchCallback callback) {
        // Build URL with search parameters
        // Bounding box for Vietnam
        String url = ORS_GEOCODING_API +
                "?api_key=" + apiKey +
                "&text=" + query +
                "&boundary.country=VN" + // Limit results to Vietnam
                "&size=10"; // Limit to 10 results for better performance
        Log.d(TAG, "ORS Geocoding URL: " + url);
        // Build HTTP request
        Request request = new Request.Builder()
                .url(url)
                .build();
        // Execute request asynchronously
        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                Log.e(TAG, "ORS Geocoding failed", e);
                runOnMainThread(() -> callback.onError("Search failed: " + e.getMessage()));
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                // Check if response is successful
                if (!response.isSuccessful()) {
                    String error = "API error: " + response.code() + " - " + response.body().string();
                    runOnMainThread(() -> callback.onError(error));
                    return;
                }

                // Read response body (response.body() is @NonNull in successful responses)
                String jsonData = response.body().string();
                Log.d(TAG, "ORS Geocoding Response: " + jsonData);

                try {
                    // Parse JSON response
                    JsonObject jsonObject = gson.fromJson(jsonData, JsonObject.class);
                    // Check for API error in response
                    if (jsonObject.has("error")) {
                        String errorMsg = jsonObject.getAsJsonObject("error").get("message").getAsString();
                        runOnMainThread(() -> callback.onError("ORS Error: " + errorMsg));
                        return;
                    }
                    // Extract features array (search results)
                    JsonArray features = jsonObject.getAsJsonArray("features");
                    List<LocationResult> results = new ArrayList<>();
                    // Parse each feature into LocationResult
                    for (int i = 0; i < features.size(); i++) {
                        JsonObject feature = features.get(i).getAsJsonObject();
                        JsonObject properties = feature.getAsJsonObject("properties");
                        JsonObject geometry = feature.getAsJsonObject("geometry");
                        JsonArray coordinates = geometry.getAsJsonArray("coordinates");
                        // Get display name (prefer 'label' over 'name')
                        String displayName = properties.has("label") ?
                                properties.get("label").getAsString() :
                                properties.get("name").getAsString();
                        // Get coordinates (ORS format: longitude, latitude)
                        double lng = coordinates.get(0).getAsDouble();
                        double lat = coordinates.get(1).getAsDouble();
                        // Create LocationResult and add to list
                        LocationResult result = new LocationResult(
                                displayName,
                                new LatLng(lat, lng)
                        );
                        results.add(result);
                    }
                    runOnMainThread(() -> callback.onSuccess(results));

                } catch (Exception e) {
                    Log.e(TAG, "Parsing error", e);
                    runOnMainThread(() -> callback.onError("Parse failed: " + e.getMessage()));
                }
            }
        });
    }

    /**
     * Executes a runnable on the main UI thread.
     * This is necessary because OkHttp callbacks run on a background thread, but UI updates and most callbacks must run on the main thread.

     * @param runnable The code to execute on the main thread
     */
    private void runOnMainThread(Runnable runnable) {
        new Handler(Looper.getMainLooper()).post(runnable);
    }

    // Represents a single location search result.

    public static class LocationResult {
        public final String displayName;
        public final LatLng latLng;
        public LocationResult(String displayName, LatLng latLng) {
            this.displayName = displayName;
            this.latLng = latLng;
        }
        @NonNull
        @Override
        public String toString() {
            return displayName;
        }
    }

    /**
     * Callback interface for receiving geocoding search results.

     * <p>All callback methods are invoked on the main UI thread, making it safe to update UI elements directly.
     */
    public interface SearchCallback {
        /**
         * Called when the search is successful and results are available.

         * <p>The results list may be empty if no locations match the search query. Results are ordered by relevance, with the most relevant locations first.

         * @param results A list of matching locations, ordered by relevance. May be empty if no matches found. Maximum 10 results.
         */
        void onSuccess(List<LocationResult> results);

        /**
         * Called when an error occurs during the search request or response parsing.

         * @param error A human-readable error message describing what went wrong
         */
        void onError(String error);
    }
}