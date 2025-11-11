package com.luuvanchieu.m_hike_native.adapters;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.MapView;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.PolylineOptions;
import com.luuvanchieu.m_hike_native.R;
import com.luuvanchieu.m_hike_native.database.ObservationDAO;
import com.luuvanchieu.m_hike_native.models.Hike;
import com.luuvanchieu.m_hike_native.models.Observation;
import com.luuvanchieu.m_hike_native.utils.DrawableUtils;
import com.luuvanchieu.m_hike_native.utils.ImageStorageHelper;
import com.luuvanchieu.m_hike_native.utils.OrsDirectionsHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView Adapter for displaying hiking trips in a list

 - Basic information (name, location, difficulty, length, duration, status, date)
 - Interactive mini-map showing route between start and end points
 - Photo gallery from associated observations
 - Color-coded difficulty and status indicators

 * Each hike item integrates a MapView for route visualization using the
 * OpenRouteService (ORS) API for walking directions. Photos from all observations
 * associated with the hike are displayed in a horizontal scrollable gallery

 * @author Luu Van Chieu
 * @version 1.0
 * @since 2025-10-25
 */
public class HikeAdapter extends RecyclerView.Adapter<HikeAdapter.HikeViewHolder> {

    // API key ORS
    private static final String ORS_API_KEY = "eyJvcmciOiI1YjNjZTM1OTc4NTExMTAwMDFjZjYyNDgiLCJpZCI6ImYyMWQwZGZkOWZmNTQ4ZjNhZDkxMDFhOTI5MTQ0NDg5IiwiaCI6Im11cm11cjY0In0=";
    private final Context context;
    private final List<Hike> hikeList;
    private final OnHikeClickListener listener;
    private final ObservationDAO observationDAO;
    private final ImageStorageHelper imageStorageHelper;

    /**
     * Interface for handling hike item click events.
     */
    public interface OnHikeClickListener {
        /**
         * Called when a hike item is clicked.

         * @param hike The clicked hike
         */
        void onHikeClick(Hike hike);
    }

    /**
     * Constructs a new HikeAdapter.

     * @param context The application context
     * @param hikeList The list of hikes to display
     * @param listener The listener for hike click events
     */
    public HikeAdapter(Context context, List<Hike> hikeList, OnHikeClickListener listener) {
        this.context = context;
        this.hikeList = hikeList;
        this.listener = listener;
        this.observationDAO = new ObservationDAO(context);
        this.imageStorageHelper = new ImageStorageHelper(context);
    }

    /**
     * Creates a new ViewHolder for hike items.

     * @param parent The parent ViewGroup
     * @param viewType The type of view (unused in this adapter)
     * @return A new HikeViewHolder instance
     */
    @NonNull
    @Override
    public HikeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_hike, parent, false);
        return new HikeViewHolder(view);
    }

    /**
     * Binds hike data to the ViewHolder at the specified position.

     * @param holder The ViewHolder to bind data to
     * @param position The position in the adapter
     */
    @Override
    public void onBindViewHolder(@NonNull HikeViewHolder holder, int position) {
        Hike hike = hikeList.get(position);
        holder.bind(hike);
    }

    /**
     * Returns the total number of hikes in the adapter.

     * @return The hike count
     */
    @Override
    public int getItemCount() {
        return hikeList.size();
    }

    /**
     * Updates the adapter with a new list of hikes.
     * Efficiently notifies the adapter of range changes for smooth animations.

     * @param newHikeList The new list of hikes
     */
    public void updateData(List<Hike> newHikeList) {
        int oldSize = hikeList.size();
        hikeList.clear();
        notifyItemRangeRemoved(0, oldSize);

        hikeList.addAll(newHikeList);
        notifyItemRangeInserted(0, newHikeList.size());
    }


    /**
     * ViewHolder for displaying individual hike items.
     * This ViewHolder implements OnMapReadyCallback to handle Google Maps integration.
     Each item includes:
     - Basic hike information display
     - Interactive mini-map with route visualization
     - Horizontal scrollable photo gallery from observations
     - Color-coded status and difficulty indicators
     */
    public class HikeViewHolder extends RecyclerView.ViewHolder implements OnMapReadyCallback {
        /** Container for the entire hike card */
        LinearLayout containerHike;

        /** Default placeholder image (shown when no photos available) */
        ImageView ivHikeImage;

        /** Mini MapView showing the hike route */
        MapView miniMapView;

        /** TextView displaying hike name */
        TextView tvHikeName;

        /** TextView displaying end location */
        TextView tvEndLocation;

        /** TextView displaying difficulty level (with color coding) */
        TextView tvDifficulty;

        /** TextView displaying hike length */
        TextView tvLength;

        /** TextView displaying estimated duration */
        TextView tvDuration;

        /** TextView displaying hike status (with badge styling) */
        TextView tvStatus;

        /** TextView displaying hike date */
        TextView tvDate;

        /** Horizontal scroll view for observation photos */
        HorizontalScrollView observationPhotosScroll;

        /** Container for observation photo ImageViews */
        LinearLayout observationPhotosContainer;

        /** TextView showing total photo count */
        TextView tvPhotoCount;

        /** Current hike being displayed */
        private Hike currentHike;

        /** Google Map instance for this ViewHolder */
        private GoogleMap currentMap;

        /** Helper for fetching walking directions */
        private final OrsDirectionsHelper directionsHelper;

        /**
         * Constructs a new HikeViewHolder.
         * Initializes all view references and sets up the MapView.

         * @param itemView The view for this ViewHolder
         */
        public HikeViewHolder(@NonNull View itemView) {
            super(itemView);

            // Initialize basic info views
            containerHike = itemView.findViewById(R.id.cardHike);
            ivHikeImage = itemView.findViewById(R.id.ivHikeImage);
            miniMapView = itemView.findViewById(R.id.miniMapView);
            tvHikeName = itemView.findViewById(R.id.tvHikeName);
            tvEndLocation = itemView.findViewById(R.id.tvEndLocation);
            tvDifficulty = itemView.findViewById(R.id.tvDifficulty);
            tvLength = itemView.findViewById(R.id.tvLength);
            tvDuration = itemView.findViewById(R.id.tvDuration);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvDate = itemView.findViewById(R.id.tvDate);

            // Initialize observation photos views
            observationPhotosScroll = itemView.findViewById(R.id.observationPhotosScroll);
            observationPhotosContainer = itemView.findViewById(R.id.observationPhotosContainer);
            tvPhotoCount = itemView.findViewById(R.id.tvPhotoCount);

            // Initialize directions helper
            directionsHelper = new OrsDirectionsHelper(ORS_API_KEY);

            // Initialize MapView
            miniMapView.onCreate(null);
            miniMapView.getMapAsync(this);
        }

        /**
         * Binds hike data to the views.
         * Sets up all text fields with proper formatting, applies color coding to difficulty and status, loads observation photos, and refreshes the map.
         * @param hike The Hike object to display
         */
        public void bind(Hike hike) {
            this.currentHike = hike;

            // Set hike name
            tvHikeName.setText(hike.getName());

            // Set end location (or show unknown if empty)
            String endLoc = hike.getEndLocation();
            if (endLoc != null && !endLoc.isEmpty()) {
                tvEndLocation.setText(endLoc);
            } else {
                tvEndLocation.setText(R.string.unknown_location);
            }

            // Set difficulty with color coding (green/orange/red)
            String difficulty = hike.getDifficulty();
            tvDifficulty.setText(difficulty);
            switch (difficulty.toLowerCase()) {
                case "easy":
                    tvDifficulty.setTextColor(Color.parseColor("#4CAF50")); // Green
                    break;
                case "medium":
                    tvDifficulty.setTextColor(Color.parseColor("#FF9800")); // Orange
                    break;
                case "hard":
                    tvDifficulty.setTextColor(Color.parseColor("#F44336")); // Red
                    break;
                default:
                    tvDifficulty.setTextColor(Color.parseColor("#666666")); // Gray
            }

            // Set length with "km" suffix
            tvLength.setText(context.getString(R.string.format_length_km, hike.getLength()));

            // Parse and format duration (HH:mm format)
            String duration = hike.getDuration();
            if (duration != null && duration.contains(":")) {
                String[] parts = duration.split(":");
                try {
                    int hours = Integer.parseInt(parts[0]);
                    int minutes = Integer.parseInt(parts[1]);

                    if (hours > 0) {
                        tvDuration.setText(context.getString(R.string.format_duration_hours_minutes, hours, minutes));
                    } else {
                        tvDuration.setText(context.getString(R.string.format_duration_minutes, minutes));
                    }
                } catch (NumberFormatException e) {
                    tvDuration.setText(context.getString(R.string.duration_unknown));
                }
            } else {
                tvDuration.setText(context.getString(R.string.duration_unknown));
            }

            // Set status with color-coded badge
            String status = hike.getStatus();
            tvStatus.setText(status);
            switch (status) {
                case "Not Started":
                    tvStatus.setTextColor(Color.parseColor("#FF9800")); // Orange
                    tvStatus.setBackground(DrawableUtils.createStatusBadge("#FFF3E0"));
                    break;
                case "In Progress":
                    tvStatus.setTextColor(Color.parseColor("#2196F3")); // Blue
                    tvStatus.setBackground(DrawableUtils.createStatusBadge("#E3F2FD"));
                    break;
                case "Completed":
                    tvStatus.setTextColor(Color.parseColor("#4CAF50")); // Green
                    tvStatus.setBackground(DrawableUtils.createStatusBadge("#E8F5E9"));
                    break;
                default:
                    tvStatus.setTextColor(Color.parseColor("#999999")); // Gray
                    tvStatus.setBackground(DrawableUtils.createStatusBadge("#F5F5F5"));
            }

            // Set date
            tvDate.setText(hike.getDate());

            // Set default placeholder image
            ivHikeImage.setImageResource(R.drawable.placeholder_hike);

            // Set up click listener for the entire card
            containerHike.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onHikeClick(hike);
                }
            });

            // Load observation photos
            loadObservationPhotos(hike.getId());

            // Refresh map display
            miniMapView.onResume();
            if (currentMap != null) {
                updateMap();
            }
        }

        /**
         * Loads and displays photos from all observations associated with this hike.
         * If photos exist, displays them in a horizontal scrollable gallery with a photo count indicator. Each photo fills the screen width for full-width scrolling.
         * If no photos exist, shows the default placeholder image instead.
         * @param hikeId The ID of the hike
         */
        private void loadObservationPhotos(long hikeId) {
            // Get all observations for this hike
            List<Observation> observations = observationDAO.getObservationsByHikeId(hikeId);

            // Collect all photo paths from all observations
            List<String> allPhotoPaths = new ArrayList<>();
            for (Observation obs : observations) {
                List<String> photoPaths = obs.getPhotoPaths();
                if (photoPaths != null && !photoPaths.isEmpty()) {
                    allPhotoPaths.addAll(photoPaths);
                }
            }

            if (!allPhotoPaths.isEmpty()) {
                // Show photo gallery
                observationPhotosScroll.setVisibility(View.VISIBLE);
                ivHikeImage.setVisibility(View.GONE);
                tvPhotoCount.setVisibility(View.VISIBLE);
                tvPhotoCount.setText(context.getString(R.string.photo_count, allPhotoPaths.size()));

                // Clear any existing photos
                observationPhotosContainer.removeAllViews();

                // Add each photo to the horizontal container
                for (String photoPath : allPhotoPaths) {
                    ImageView imageView = new ImageView(context);

                    // Set width to screen width for full-width horizontal scrolling
                    int screenWidth = context.getResources().getDisplayMetrics().widthPixels;
                    LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                            screenWidth,
                            LinearLayout.LayoutParams.MATCH_PARENT);
                    imageView.setLayoutParams(params);

                    // Use CENTER_CROP to fill without distortion
                    imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);

                    // Load bitmap from storage
                    Bitmap bitmap = imageStorageHelper.loadBitmap(photoPath);
                    if (bitmap != null) {
                        imageView.setImageBitmap(bitmap);
                    } else {
                        // Use placeholder if loading fails
                        imageView.setImageResource(R.drawable.placeholder_hike);
                    }

                    observationPhotosContainer.addView(imageView);
                }

            } else {
                // No photos - show default placeholder image
                observationPhotosScroll.setVisibility(View.GONE);
                ivHikeImage.setVisibility(View.VISIBLE);
                tvPhotoCount.setVisibility(View.GONE);
            }

            // Note: Mini map is always visible (positioned at bottom-right in XML)
        }

        /**
         * Callback invoked when the Google Map is ready to use.
         * Configures map settings and displays the route if hike data is available.

         * @param googleMap The GoogleMap instance
         */
        @Override
        public void onMapReady(@NonNull GoogleMap googleMap) {
            this.currentMap = googleMap;

            // Disable user interaction (map is for display only)
            googleMap.getUiSettings().setAllGesturesEnabled(false);
            googleMap.getUiSettings().setMapToolbarEnabled(false);

            // Display route if hike data is already loaded
            if (currentHike != null) {
                updateMap();
            }
        }

        /**
         * Updates the map to display the hike route.
         * Places markers at start and end points, then attempts to fetch walking directions from OpenRouteService. If successful, displays the walking path
         as a blue polyline. If it fails, displays a straight red line between points.
         * The camera is adjusted to show the entire route with padding.
         */
        private void updateMap() {
            if (currentMap == null || currentHike == null) return;

            // Clear previous markers and polylines
            currentMap.clear();

            // Create start and end location coordinates
            LatLng startLocation = new LatLng(currentHike.getStartLat(), currentHike.getStartLng());
            LatLng endLocation = new LatLng(currentHike.getEndLat(), currentHike.getEndLng());

            // Add markers for start and end points
            currentMap.addMarker(new MarkerOptions().position(startLocation).title("Start"));
            currentMap.addMarker(new MarkerOptions().position(endLocation).title("End"));

            // Fetch walking directions from ORS API
            directionsHelper.getWalkingRoute(startLocation, endLocation, new OrsDirectionsHelper.DirectionsCallback() {
                @Override
                public void onSuccess(List<LatLng> path, double distanceInKm) {
                    // Draw blue polyline along the walking path
                    PolylineOptions polylineOptions = new PolylineOptions()
                            .addAll(path)
                            .color(Color.parseColor("#4285F4")) // Google Maps blue
                            .width(5);

                    currentMap.addPolyline(polylineOptions);

                    // Adjust camera to show entire route
                    LatLngBounds.Builder boundsBuilder = new LatLngBounds.Builder();
                    for (LatLng point : path) {
                        boundsBuilder.include(point);
                    }
                    LatLngBounds bounds = boundsBuilder.build();

                    try {
                        currentMap.moveCamera(CameraUpdateFactory.newLatLngBounds(bounds, 10));
                    } catch (Exception e) {
                        // Fallback if bounds calculation fails
                        currentMap.moveCamera(CameraUpdateFactory.newLatLngZoom(startLocation, 13));
                    }
                }

                @Override
                public void onError(String error) {
                    // Fallback: draw straight red line if API fails
                    PolylineOptions polylineOptions = new PolylineOptions()
                            .add(startLocation, endLocation)
                            .color(Color.parseColor("#F44336")) // Red to indicate error
                            .width(5);

                    currentMap.addPolyline(polylineOptions);

                    // Adjust camera to show both points
                    LatLngBounds.Builder boundsBuilder = new LatLngBounds.Builder();
                    boundsBuilder.include(startLocation);
                    boundsBuilder.include(endLocation);
                    LatLngBounds bounds = boundsBuilder.build();

                    try {
                        currentMap.moveCamera(CameraUpdateFactory.newLatLngBounds(bounds, 10));
                    } catch (Exception e) {
                        // Fallback zoom level
                        currentMap.moveCamera(CameraUpdateFactory.newLatLngZoom(startLocation, 13));
                    }
                }
            });
        }

        /**
         * Converts density-independent pixels (dp) to actual pixels (px).
         * Uses the device's display density for accurate conversion.

         * @param dp The value in dp to convert
         * @return The equivalent value in pixels
         */
        @SuppressWarnings("unused")
        private int dpToPx(int dp) {
            float density = context.getResources().getDisplayMetrics().density;
            return Math.round(dp * density);
        }
    }
}