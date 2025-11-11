package com.luuvanchieu.m_hike_native;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.PolylineOptions;
import com.google.android.material.appbar.CollapsingToolbarLayout;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.luuvanchieu.m_hike_native.adapters.ObservationAdapter;
import com.luuvanchieu.m_hike_native.database.HikeDAO;
import com.luuvanchieu.m_hike_native.database.ObservationDAO;
import com.luuvanchieu.m_hike_native.models.Hike;
import com.luuvanchieu.m_hike_native.models.Observation;
import com.luuvanchieu.m_hike_native.utils.ImageStorageHelper;
import com.luuvanchieu.m_hike_native.utils.OrsDirectionsHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Activity displaying detailed information about a specific hike
 */
public class HikeDetailActivity extends AppCompatActivity implements
        OnMapReadyCallback,
        ObservationAdapter.OnObservationActionListener {
    private static final String ORS_API_KEY = "eyJvcmciOiI1YjNjZTM1OTc4NTExMTAwMDFjZjYyNDgiLCJpZCI6ImYyMWQwZGZkOWZmNTQ4ZjNhZDkxMDFhOTI5MTQ0NDg5IiwiaCI6Im11cm11cjY0In0=";

    // UI component (Header)
    private CollapsingToolbarLayout collapsingToolbar;
    private Toolbar toolbar;
    private ImageView ivDetailImage;

    // UI components (Hike Details)
    private TextView tvDetailName;
    private TextView tvDetailEndLocation;
    private TextView tvDetailLength;
    private TextView tvDetailDuration;
    private TextView tvDetailDifficulty;
    private TextView tvDetailDate;
    private TextView tvDetailParking;
    private ImageView ivParkingIcon;
    private TextView tvDetailStatus;
    private TextView tvDetailDescription;

    private Button btnEdit;
    private Button btnDelete;

    // UI component (photo gallery)
    private HorizontalScrollView headerPhotosScroll;
    private LinearLayout headerPhotosContainer;

    // UI components (Observations)
    private TextView tvObservationsTitle;
    private FloatingActionButton fabAddObservation;
    private RecyclerView recyclerViewObservations;
    private LinearLayout emptyStateObservations;

    // Map
    private GoogleMap mMap;

    // Data component
    private HikeDAO hikeDAO;
    private ObservationDAO observationDAO;
    private ImageStorageHelper imageStorageHelper;
    private Hike currentHike;
    private long hikeId;
    private ObservationAdapter observationAdapter;
    private OrsDirectionsHelper directionsHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_hike_detail);

        // Get hike ID from intent
        hikeId = getIntent().getLongExtra("HIKE_ID", -1);
        if (hikeId == -1) {
            Toast.makeText(this, "Error: Hike not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Initialize data access objects and helpers
        hikeDAO = new HikeDAO(this);
        observationDAO = new ObservationDAO(this);
        imageStorageHelper = new ImageStorageHelper(this);
        directionsHelper = new OrsDirectionsHelper(ORS_API_KEY);

        // Setup UI components and data
        initViews();
        setupToolbar();
        setupMap();
        setupObservations();
        setupListeners();
        loadHikeData();
        loadHeaderPhotos();
        loadObservations();
    }

    private void initViews() {
        collapsingToolbar = findViewById(R.id.collapsingToolbar);
        toolbar = findViewById(R.id.toolbar);
        ivDetailImage = findViewById(R.id.ivDetailImage);
        tvDetailName = findViewById(R.id.tvDetailName);
        tvDetailEndLocation = findViewById(R.id.tvDetailEndLocation);
        tvDetailLength = findViewById(R.id.tvDetailLength);
        tvDetailDuration = findViewById(R.id.tvDetailDuration);
        tvDetailDifficulty = findViewById(R.id.tvDetailDifficulty);
        tvDetailDate = findViewById(R.id.tvDetailDate);
        tvDetailParking = findViewById(R.id.tvDetailParking);
        ivParkingIcon = findViewById(R.id.ivParkingIcon);
        tvDetailStatus = findViewById(R.id.tvDetailStatus);
        tvDetailDescription = findViewById(R.id.tvDetailDescription);
        btnEdit = findViewById(R.id.btnEdit);
        btnDelete = findViewById(R.id.btnDelete);

        // Header photo gallery
        headerPhotosScroll = findViewById(R.id.headerPhotosScroll);
        headerPhotosContainer = findViewById(R.id.headerPhotosContainer);

        // Observations section
        tvObservationsTitle = findViewById(R.id.tvObservationsTitle);
        fabAddObservation = findViewById(R.id.fabAddObservation);
        recyclerViewObservations = findViewById(R.id.recyclerViewObservations);
        emptyStateObservations = findViewById(R.id.emptyStateObservations);
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }
    }

    private void setupMap() {
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.mapDetail);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    private void setupObservations() {
        List<Observation> observationsList = new ArrayList<>();
        observationAdapter = new ObservationAdapter(this, observationsList, this);

        recyclerViewObservations.setLayoutManager(new LinearLayoutManager(this));
        recyclerViewObservations.setAdapter(observationAdapter);
        recyclerViewObservations.setNestedScrollingEnabled(false);
    }

    private void loadHeaderPhotos() {
        List<Observation> observations = observationDAO.getObservationsByHikeId(hikeId);
        List<String> allPhotoPaths = new ArrayList<>();
        for (Observation obs : observations) {
            List<String> photoPaths = obs.getPhotoPaths();
            if (photoPaths != null && !photoPaths.isEmpty()) {
                allPhotoPaths.addAll(photoPaths);
            }
        }

        if (!allPhotoPaths.isEmpty()) {
            headerPhotosScroll.setVisibility(View.VISIBLE);
            ivDetailImage.setVisibility(View.GONE);
            headerPhotosContainer.removeAllViews();

            for (String photoPath : allPhotoPaths) {
                ImageView imageView = new ImageView(this);
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        getResources().getDisplayMetrics().widthPixels,
                        LinearLayout.LayoutParams.MATCH_PARENT);
                imageView.setLayoutParams(params);
                imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);

                Bitmap bitmap = imageStorageHelper.loadBitmap(photoPath);
                if (bitmap != null) {
                    imageView.setImageBitmap(bitmap);
                } else {
                    imageView.setImageResource(R.drawable.placeholder_hike);
                }
                headerPhotosContainer.addView(imageView);
            }
        } else {
            headerPhotosScroll.setVisibility(View.GONE);
            ivDetailImage.setVisibility(View.VISIBLE);
        }
    }

    private void loadHikeData() {
        currentHike = hikeDAO.getHikeById(hikeId);

        if (currentHike == null) {
            Toast.makeText(this, "Hike not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        collapsingToolbar.setTitle(currentHike.getName());
        tvDetailName.setText(currentHike.getName());
        tvDetailEndLocation.setText(currentHike.getEndLocation());
        tvDetailLength.setText(String.format(Locale.US, "%.2f km", currentHike.getLength()));

        // Duration
        String duration = currentHike.getDuration();
        if (duration != null && duration.contains(":")) {
            String[] parts = duration.split(":");
            try {
                int hours = Integer.parseInt(parts[0]);
                int minutes = Integer.parseInt(parts[1]);
                if (hours > 0) {
                    tvDetailDuration.setText(getString(R.string.duration_hours_minutes, hours, minutes));
                } else {
                    tvDetailDuration.setText(getString(R.string.duration_minutes_only, minutes));
                }
            } catch (NumberFormatException e) {
                tvDetailDuration.setText(duration);
            }
        } else {
            tvDetailDuration.setText(duration);
        }

        // Date
        String date = currentHike.getDate();
        if (date != null && date.length() >= 10) {
            String[] parts = date.split("/");
            if (parts.length == 3) {
                String shortYear = parts[2].substring(2);
                tvDetailDate.setText(getString(R.string.date_short_format, parts[0], parts[1], shortYear));
            } else {
                tvDetailDate.setText(date);
            }
        } else {
            tvDetailDate.setText(date);
        }

        // Difficulty
        String difficulty = currentHike.getDifficulty();
        tvDetailDifficulty.setText(difficulty);
        switch (difficulty.toLowerCase()) {
            case "easy":
                tvDetailDifficulty.setTextColor(Color.parseColor("#4CAF50"));
                break;
            case "medium":
                tvDetailDifficulty.setTextColor(Color.parseColor("#FF9800"));
                break;
            case "hard":
                tvDetailDifficulty.setTextColor(Color.parseColor("#F44336"));
                break;
        }

        // Parking
        if (currentHike.isParking()) {
            tvDetailParking.setText(R.string.parking_available);
            ivParkingIcon.setColorFilter(Color.parseColor("#4CAF50")); // Green
        } else {
            tvDetailParking.setText(R.string.parking_not_available);
            ivParkingIcon.setColorFilter(Color.parseColor("#F44336")); // Red
        }

        // Status - NEW
        String status = currentHike.getStatus();
        tvDetailStatus.setText(status);
        GradientDrawable statusBackground = new GradientDrawable();
        statusBackground.setCornerRadius(20);

        switch (status) {
            case "Not Started":
                tvDetailStatus.setTextColor(Color.parseColor("#FF9800")); // Orange
                statusBackground.setColor(Color.parseColor("#FFF3E0")); // Light orange bg
                break;
            case "In Progress":
                tvDetailStatus.setTextColor(Color.parseColor("#2196F3")); // Blue
                statusBackground.setColor(Color.parseColor("#E3F2FD")); // Light blue bg
                break;
            case "Completed":
                tvDetailStatus.setTextColor(Color.parseColor("#4CAF50")); // Green
                statusBackground.setColor(Color.parseColor("#E8F5E9")); // Light green bg
                break;
            default:
                tvDetailStatus.setTextColor(Color.parseColor("#999999")); // Gray
                statusBackground.setColor(Color.parseColor("#F5F5F5")); // Light gray bg
        }
        tvDetailStatus.setBackground(statusBackground);

        // Description
        String description = currentHike.getDescription();
        if (description != null && !description.isEmpty()) {
            tvDetailDescription.setText(description);
        } else {
            tvDetailDescription.setText(getString(R.string.no_description));
        }

        updateAddObservationButton();
    }

    private void updateAddObservationButton() {
        String status = currentHike.getStatus();
        if ("In Progress".equals(status)) {
            fabAddObservation.setVisibility(View.VISIBLE);
        } else {
            fabAddObservation.setVisibility(View.GONE);
        }
    }

    private void loadObservations() {
        List<Observation> observations = observationDAO.getObservationsByHikeId(hikeId);

        if (observations.isEmpty()) {
            recyclerViewObservations.setVisibility(View.GONE);
            emptyStateObservations.setVisibility(View.VISIBLE);
        } else {
            recyclerViewObservations.setVisibility(View.VISIBLE);
            emptyStateObservations.setVisibility(View.GONE);
            observationAdapter.updateData(observations);
            tvObservationsTitle.setText(getString(R.string.observations_count, observations.size()));
        }

        if (mMap != null) {
            addObservationMarkersToMap(observations);
        }
    }

    private void setupListeners() {
        btnEdit.setOnClickListener(v -> {
            Intent intent = new Intent(HikeDetailActivity.this, AddHikeActivity.class);
            intent.putExtra("HIKE_ID", hikeId);
            intent.putExtra("MODE", "EDIT");
            startActivity(intent);
        });

        btnDelete.setOnClickListener(v -> showDeleteConfirmation());

        fabAddObservation.setOnClickListener(v -> {
            Intent intent = new Intent(HikeDetailActivity.this, AddObservationActivity.class);
            intent.putExtra("HIKE_ID", hikeId);
            intent.putExtra("MODE", "ADD");
            startActivity(intent);
        });
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;
        mMap.getUiSettings().setZoomControlsEnabled(true);
        mMap.getUiSettings().setAllGesturesEnabled(false);

        if (currentHike == null) return;

        LatLng startLocation = new LatLng(currentHike.getStartLat(), currentHike.getStartLng());
        mMap.addMarker(new MarkerOptions()
                .position(startLocation)
                .title("Start Point")
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN)));

        LatLng endLocation = new LatLng(currentHike.getEndLat(), currentHike.getEndLng());
        mMap.addMarker(new MarkerOptions()
                .position(endLocation)
                .title("End Point")
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)));

        drawRoute(startLocation, endLocation);
    }

    private void drawRoute(LatLng start, LatLng end) {
        directionsHelper.getWalkingRoute(start, end, new OrsDirectionsHelper.DirectionsCallback() {
            @Override
            public void onSuccess(List<LatLng> path, double distanceInKm) {
                PolylineOptions polylineOptions = new PolylineOptions()
                        .addAll(path)
                        .width(10)
                        .color(Color.BLUE)
                        .geodesic(true);
                mMap.addPolyline(polylineOptions);
                zoomToShowAllMarkers(path);
            }

            @Override
            public void onError(String error) {
                PolylineOptions polylineOptions = new PolylineOptions()
                        .add(start)
                        .add(end)
                        .width(10)
                        .color(Color.RED)
                        .geodesic(true);
                mMap.addPolyline(polylineOptions);

                List<LatLng> points = new ArrayList<>();
                points.add(start);
                points.add(end);
                zoomToShowAllMarkers(points);
            }
        });
    }

    private void addObservationMarkersToMap(List<Observation> observations) {
        if (mMap == null) return;

        for (Observation obs : observations) {
            LatLng location = new LatLng(obs.getLatitude(), obs.getLongitude());
            mMap.addMarker(new MarkerOptions()
                    .position(location)
                    .title("Observation")
                    .snippet(obs.getObservationText())
                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ORANGE)));
        }
    }

    private void zoomToShowAllMarkers(List<LatLng> points) {
        LatLngBounds.Builder boundsBuilder = new LatLngBounds.Builder();
        for (LatLng point : points) {
            boundsBuilder.include(point);
        }
        LatLngBounds bounds = boundsBuilder.build();

        try {
            mMap.moveCamera(CameraUpdateFactory.newLatLngBounds(bounds, 50));
        } catch (Exception e) {
            if (!points.isEmpty()) {
                mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(points.get(0), 13));
            }
        }
    }

    @Override
    public void onEditObservation(Observation observation) {
        Intent intent = new Intent(this, AddObservationActivity.class);
        intent.putExtra("HIKE_ID", hikeId);
        intent.putExtra("OBSERVATION_ID", observation.getId());
        intent.putExtra("MODE", "EDIT");
        startActivity(intent);
    }

    @Override
    public void onDeleteObservation(Observation observation, int position) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Observation")
                .setMessage("Are you sure you want to delete this observation?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    List<String> photoPaths = observation.getPhotoPaths();
                    if (photoPaths != null) {
                        for (String path : photoPaths) {
                            imageStorageHelper.deleteImage(path);
                        }
                    }

                    int rowsDeleted = observationDAO.deleteObservation(observation.getId());
                    if (rowsDeleted > 0) {
                        observationAdapter.removeObservation(position);
                        loadObservations();
                        loadHeaderPhotos();
                        Toast.makeText(this, "Observation deleted", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Error deleting observation", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public void onObservationClick(Observation observation) {
        Toast.makeText(this, "Observation: " + observation.getObservationText(),
                Toast.LENGTH_SHORT).show();
    }

    private void showDeleteConfirmation() {
        new AlertDialog.Builder(this)
                .setTitle("Delete Hike")
                .setMessage("Are you sure you want to delete \"" + currentHike.getName() +
                        "\"? This will also delete all observations and photos.")
                .setPositiveButton("Delete", (dialog, which) -> {
                    List<Observation> observations = observationDAO.getObservationsByHikeId(hikeId);
                    for (Observation obs : observations) {
                        List<String> photoPaths = obs.getPhotoPaths();
                        if (photoPaths != null) {
                            for (String path : photoPaths) {
                                imageStorageHelper.deleteImage(path);
                            }
                        }
                    }

                    int rowsDeleted = hikeDAO.deleteHike(hikeId);
                    if (rowsDeleted > 0) {
                        Toast.makeText(this, "Hike deleted successfully", Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        Toast.makeText(this, "Error deleting hike", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .setIcon(android.R.drawable.ic_dialog_alert)
                .show();
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadHikeData();
        loadHeaderPhotos();
        loadObservations();
    }
}