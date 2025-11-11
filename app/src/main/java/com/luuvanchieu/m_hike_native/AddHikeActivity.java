package com.luuvanchieu.m_hike_native;

import android.Manifest;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Address;
import android.location.Geocoder;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.Polyline;
import com.google.android.gms.maps.model.PolylineOptions;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.luuvanchieu.m_hike_native.models.Hike;
import com.luuvanchieu.m_hike_native.utils.OrsDirectionsHelper;
import com.luuvanchieu.m_hike_native.utils.OrsGeocodingHelper;
import com.luuvanchieu.m_hike_native.viewmodel.AddHikeViewModel;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Activity for adding new hikes or editing existing ones with MVVM architecture

 * Features:
 - Interactive Google Maps integration for location selection
 - Real-time geocoding and location search using OpenRouteService API
 - Automatic walking route calculation with distance measurement
 - Current location detection
 - Form validation with visual error indicators
 - Dual mode operation (ADD/EDIT)

 * Architecture:
 - Uses MVVM pattern with ViewModel for data operations
 - Activity only handles UI logic and user interactions
 - ViewModel manages save/update operations asynchronously

 * @author Luu Van Chieu
 * @version 2.0
 * @since 2025-11-8
 */
public class AddHikeActivity extends AppCompatActivity implements OnMapReadyCallback {

    // Constants
    private static final int LOCATION_PERMISSION_REQUEST_CODE = 1001;
    private static final String ORS_API_KEY = "eyJvcmciOiI1YjNjZTM1OTc4NTExMTAwMDFjZjYyNDgiLCJpZCI6ImYyMWQwZGZkOWZmNTQ4ZjNhZDkxMDFhOTI5MTQ0NDg5IiwiaCI6Im11cm11cjY0In0=";

    // Mode and state
    private String mode = "ADD";
    private long editHikeId = -1;
    private Hike editingHike = null;

    // ViewModel
    private AddHikeViewModel viewModel;

    // UI components
    private TextInputLayout tilHikeName, tilDate, tilParkingFee, tilDifficulty, tilDuration, tilStatus;
    private TextInputEditText etHikeName, etLength, etDate, etParkingFee, etDuration, etDescription;
    private AutoCompleteTextView actvStartLocation, actvEndLocation, actvDifficulty, actvStatus;
    private CheckBox cbParking;
    private Button btnUseCurrentLocation, btnCancel, btnSave;

    // Google Map and location
    private GoogleMap mMap;
    private FusedLocationProviderClient fusedLocationClient;
    private Geocoder geocoder;
    private OrsDirectionsHelper directionsHelper;
    private OrsGeocodingHelper geocodingHelper;

    // Search handler
    private final Handler searchHandler = new Handler(Looper.getMainLooper());
    private Runnable searchRunnable;

    // Map markers and route
    private Marker startMarker;
    private Marker endMarker;
    private LatLng startLocation;
    private LatLng endLocation;
    private Polyline currentPolyline;

    // Date calendar
    private final Calendar calendar = Calendar.getInstance();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_hike);

        // Initialize ViewModel
        viewModel = new ViewModelProvider(this).get(AddHikeViewModel.class);

        // Determine operating mode (ADD or EDIT)
        Intent intent = getIntent();
        mode = intent.getStringExtra("MODE");
        if (mode == null) mode = "ADD";

        if (mode.equals("EDIT")) {
            editHikeId = intent.getLongExtra("HIKE_ID", -1);
        }

        // Update activity title based on mode
        if (mode.equals("EDIT")) {
            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle("Edit Hike");
            }
        }

        // Initialize location services and API helpers
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        geocoder = new Geocoder(this, Locale.getDefault());
        directionsHelper = new OrsDirectionsHelper(ORS_API_KEY);
        geocodingHelper = new OrsGeocodingHelper(ORS_API_KEY);

        // Initialize UI components
        initViews();
        setupMap();
        setupDropdowns();
        setupLocationSearch();
        setupEventListeners();

        // Observe ViewModel
        observeViewModel();

        // Load existing hike data if in EDIT mode
        if (mode.equals("EDIT") && editHikeId != -1) {
            viewModel.loadHikeForEdit(editHikeId);
        }
    }

    /**
     * Observe LiveData from ViewModel
     */
    private void observeViewModel() {
        // Observe hike loaded for editing
        viewModel.getHikeLoadedLiveData().observe(this, hike -> {
            if (hike != null) {
                editingHike = hike;
                populateFormFields(hike);
            }
        });

        // Observe save success
        viewModel.getSaveSuccessLiveData().observe(this, success -> {
            if (success != null && success) {
                String message = mode.equals("EDIT") ?
                        "Hike updated successfully!" : "Hike saved successfully!";
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
                finish();
            }
        });

        // Observe errors
        viewModel.getErrorLiveData().observe(this, error -> {
            if (error != null && !error.isEmpty()) {
                Toast.makeText(this, error, Toast.LENGTH_SHORT).show();
                viewModel.clearError();
            }
        });

        // Observe saving state
        viewModel.getIsSavingLiveData().observe(this, isSaving -> {
            btnSave.setEnabled(!isSaving);
            // TODO: Show/hide progress bar if needed
        });
    }

    /**
     * Populate form fields with hike data (for EDIT mode)
     */
    private void populateFormFields(Hike hike) {
        etHikeName.setText(hike.getName());
        actvStartLocation.setText(hike.getStartLocation());
        actvEndLocation.setText(hike.getEndLocation());
        etLength.setText(String.format(Locale.US, "%.2f", hike.getLength()));
        etDate.setText(hike.getDate());
        etDuration.setText(hike.getDuration());
        actvDifficulty.setText(hike.getDifficulty(), false);
        actvStatus.setText(hike.getStatus(), false);
        etDescription.setText(hike.getDescription());

        // Set parking information
        if (hike.isParking()) {
            cbParking.setChecked(true);
            etParkingFee.setText(String.format(Locale.US, "%.2f", hike.getParkingFee()));
        }

        // Store location coordinates (markers will be set when map is ready)
        startLocation = new LatLng(hike.getStartLat(), hike.getStartLng());
        endLocation = new LatLng(hike.getEndLat(), hike.getEndLng());

        // Update map if ready
        if (mMap != null) {
            setStartMarker(startLocation);
            setEndMarker(endLocation);
            getWalkingRoute();
        }
    }

    private void initViews() {
        // Text input layouts
        tilHikeName = findViewById(R.id.tilHikeName);
        tilDate = findViewById(R.id.tilDate);
        tilParkingFee = findViewById(R.id.tilParkingFee);
        tilDifficulty = findViewById(R.id.tilDifficulty);
        tilDuration = findViewById(R.id.tilDuration);
        tilStatus = findViewById(R.id.tilStatus);

        // Text input fields
        etHikeName = findViewById(R.id.etHikeName);
        etLength = findViewById(R.id.etLength);
        etDate = findViewById(R.id.etDate);
        etParkingFee = findViewById(R.id.etParkingFee);
        etDuration = findViewById(R.id.etDuration);
        etDescription = findViewById(R.id.etDescription);

        // AutoComplete fields
        actvStartLocation = findViewById(R.id.actvStartLocation);
        actvEndLocation = findViewById(R.id.actvEndLocation);
        actvDifficulty = findViewById(R.id.actvDifficulty);
        actvStatus = findViewById(R.id.actvStatus);

        // Checkbox
        cbParking = findViewById(R.id.cbParking);

        // Buttons
        btnUseCurrentLocation = findViewById(R.id.btnUseCurrentLocation);
        btnCancel = findViewById(R.id.btnCancel);
        btnSave = findViewById(R.id.btnSave);
    }

    private void setupMap() {
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.mapFragment);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    private void setupDropdowns() {
        // Difficulty dropdown
        String[] difficulties = {"Easy", "Medium", "Hard"};
        ArrayAdapter<String> difficultyAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_dropdown_item_1line, difficulties);
        actvDifficulty.setAdapter(difficultyAdapter);

        // Status dropdown
        String[] statuses = {"Not Started", "In Progress", "Completed"};
        ArrayAdapter<String> statusAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_dropdown_item_1line, statuses);
        actvStatus.setAdapter(statusAdapter);

        // Set default status for new hikes
        if (mode.equals("ADD")) {
            actvStatus.setText(getString(R.string.status_not_started), false);
        }
    }

    private void setupLocationSearch() {
        // Start Location AutoCompleteTextView setup
        actvStartLocation.setThreshold(3);

        actvStartLocation.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (searchRunnable != null) {
                    searchHandler.removeCallbacks(searchRunnable);
                }

                searchRunnable = () -> {
                    String query = s.toString();
                    if (query.length() >= 3) {
                        searchLocationsORS(query, true);
                    }
                };
                searchHandler.postDelayed(searchRunnable, 500);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        actvStartLocation.setOnItemClickListener((parent, view, position, id) -> {
            OrsGeocodingHelper.LocationResult result =
                    (OrsGeocodingHelper.LocationResult) parent.getItemAtPosition(position);

            setStartMarker(result.latLng);
            mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(result.latLng, 15));

            if (endLocation != null) {
                getWalkingRoute();
            }
        });

        // End Location AutoCompleteTextView setup
        actvEndLocation.setThreshold(3);

        actvEndLocation.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (searchRunnable != null) {
                    searchHandler.removeCallbacks(searchRunnable);
                }

                searchRunnable = () -> {
                    String query = s.toString();
                    if (query.length() >= 3) {
                        searchLocationsORS(query, false);
                    }
                };
                searchHandler.postDelayed(searchRunnable, 500);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        actvEndLocation.setOnItemClickListener((parent, view, position, id) -> {
            OrsGeocodingHelper.LocationResult result =
                    (OrsGeocodingHelper.LocationResult) parent.getItemAtPosition(position);

            setEndMarker(result.latLng);
            mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(result.latLng, 15));

            if (startLocation != null) {
                getWalkingRoute();
            }
        });
    }

    private void searchLocationsORS(String query, boolean isStartLocation) {
        geocodingHelper.searchLocations(query, new OrsGeocodingHelper.SearchCallback() {
            @Override
            public void onSuccess(List<OrsGeocodingHelper.LocationResult> results) {
                ArrayAdapter<OrsGeocodingHelper.LocationResult> adapter =
                        new ArrayAdapter<>(AddHikeActivity.this,
                                android.R.layout.simple_dropdown_item_1line, results);

                if (isStartLocation) {
                    actvStartLocation.setAdapter(adapter);
                    actvStartLocation.showDropDown();
                } else {
                    actvEndLocation.setAdapter(adapter);
                    actvEndLocation.showDropDown();
                }
            }

            @Override
            public void onError(String error) {
                Toast.makeText(AddHikeActivity.this,
                        "Search error: " + error,
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupEventListeners() {
        cbParking.setOnCheckedChangeListener((buttonView, isChecked) -> {
            tilParkingFee.setVisibility(isChecked ? View.VISIBLE : View.GONE);
            if (!isChecked) {
                etParkingFee.setText("0");
            }
        });

        etDate.setOnClickListener(v -> showDatePicker());
        etDuration.setOnClickListener(v -> showTimePicker());

        btnUseCurrentLocation.setOnClickListener(v -> getCurrentLocation());
        btnCancel.setOnClickListener(v -> finish());
        btnSave.setOnClickListener(v -> validateAndSaveHike());
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;

        mMap.getUiSettings().setZoomControlsEnabled(true);
        mMap.getUiSettings().setMyLocationButtonEnabled(true);

        if (ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            mMap.setMyLocationEnabled(true);

            LatLng vietnam = new LatLng(21.0285, 105.8542);
            mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(vietnam, 12));
        } else {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    LOCATION_PERMISSION_REQUEST_CODE);
        }

        mMap.setOnMapClickListener(latLng ->
                new AlertDialog.Builder(this)
                        .setTitle("Set Location")
                        .setMessage("What would you like to set this location as?")
                        .setPositiveButton("Start Point", (dialog, which) -> {
                            setStartMarker(latLng);
                            updateLocationText(latLng, true);
                            if (endLocation != null) {
                                getWalkingRoute();
                            }
                        })
                        .setNegativeButton("End Point", (dialog, which) -> {
                            setEndMarker(latLng);
                            updateLocationText(latLng, false);
                            if (startLocation != null) {
                                getWalkingRoute();
                            }
                        })
                        .setNeutralButton("Cancel", null)
                        .show()
        );

        // If in EDIT mode, display existing markers and route
        if (mode.equals("EDIT") && startLocation != null && endLocation != null) {
            setStartMarker(startLocation);
            setEndMarker(endLocation);
            getWalkingRoute();
        }
    }

    private void updateLocationText(LatLng latLng, boolean isStartLocation) {
        new Thread(() -> {
            try {
                List<Address> addresses = geocoder.getFromLocation(
                        latLng.latitude, latLng.longitude, 1);

                if (addresses != null && !addresses.isEmpty()) {
                    Address address = addresses.get(0);
                    String locationText = address.getAddressLine(0);

                    runOnUiThread(() -> {
                        if (isStartLocation) {
                            actvStartLocation.setText(locationText);
                        } else {
                            actvEndLocation.setText(locationText);
                        }
                    });
                }
            } catch (IOException e) {
                Log.e("AddHikeActivity", "Error getting address from location", e);
            }
        }).start();
    }

    private void getCurrentLocation() {
        if (ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    LOCATION_PERMISSION_REQUEST_CODE);
            return;
        }

        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(this, location -> {
                    if (location != null) {
                        LatLng currentLatLng = new LatLng(location.getLatitude(), location.getLongitude());

                        setStartMarker(currentLatLng);
                        updateLocationText(currentLatLng, true);

                        mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(currentLatLng, 15));

                        Toast.makeText(this, "Current location set as start point",
                                Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Cannot get current location",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void setStartMarker(LatLng latLng) {
        if (startMarker != null) {
            startMarker.remove();
        }

        startMarker = mMap.addMarker(new MarkerOptions()
                .position(latLng)
                .title("Start Point")
                .snippet("Lat: " + String.format(Locale.US,"%.6f", latLng.latitude) +
                        ", Lng: " + String.format(Locale.US,"%.6f", latLng.longitude)));

        startLocation = latLng;
    }

    private void setEndMarker(LatLng latLng) {
        if (endMarker != null) {
            endMarker.remove();
        }

        endMarker = mMap.addMarker(new MarkerOptions()
                .position(latLng)
                .title("End Point")
                .snippet("Lat: " + String.format(Locale.US,"%.6f", latLng.latitude) +
                        ", Lng: " + String.format(Locale.US,"%.6f", latLng.longitude)));

        endLocation = latLng;
    }

    private void getWalkingRoute() {
        if (startLocation == null || endLocation == null) {
            return;
        }

        Toast.makeText(this, "Calculating walking route...", Toast.LENGTH_SHORT).show();

        directionsHelper.getWalkingRoute(startLocation, endLocation, new OrsDirectionsHelper.DirectionsCallback() {
            @Override
            public void onSuccess(List<LatLng> path, double distanceInKm) {
                if (currentPolyline != null) {
                    currentPolyline.remove();
                }

                PolylineOptions polylineOptions = new PolylineOptions()
                        .addAll(path)
                        .width(10)
                        .color(Color.BLUE)
                        .geodesic(true);

                currentPolyline = mMap.addPolyline(polylineOptions);
                etLength.setText(String.format(Locale.US, "%.2f", distanceInKm));

                LatLngBounds.Builder boundsBuilder = new LatLngBounds.Builder();
                for (LatLng point : path) {
                    boundsBuilder.include(point);
                }
                LatLngBounds bounds = boundsBuilder.build();
                mMap.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, 100));

                Toast.makeText(AddHikeActivity.this,
                        "Walking route: " + String.format(Locale.US,"%.2f", distanceInKm) + " km",
                        Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(String error) {
                Toast.makeText(AddHikeActivity.this, "⚠️ " + error, Toast.LENGTH_LONG).show();
                drawStraightLine();
            }
        });
    }

    private void drawStraightLine() {
        if (startLocation == null || endLocation == null) {
            return;
        }

        if (currentPolyline != null) {
            currentPolyline.remove();
        }

        PolylineOptions polylineOptions = new PolylineOptions()
                .add(startLocation)
                .add(endLocation)
                .width(10)
                .color(Color.RED)
                .geodesic(true);

        currentPolyline = mMap.addPolyline(polylineOptions);

        android.location.Location startLoc = new android.location.Location("");
        startLoc.setLatitude(startLocation.latitude);
        startLoc.setLongitude(startLocation.longitude);

        android.location.Location endLoc = new android.location.Location("");
        endLoc.setLatitude(endLocation.latitude);
        endLoc.setLongitude(endLocation.longitude);

        float distanceInMeters = startLoc.distanceTo(endLoc);
        double distanceInKm = distanceInMeters / 1000.0;

        etLength.setText(String.format(Locale.US, "%.2f", distanceInKm));

        Toast.makeText(this, "⚠️ Using straight line distance", Toast.LENGTH_SHORT).show();
    }

    private void showDatePicker() {
        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    calendar.set(Calendar.YEAR, year);
                    calendar.set(Calendar.MONTH, month);
                    calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);

                    SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.US);
                    etDate.setText(sdf.format(calendar.getTime()));
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );

        datePickerDialog.show();
    }

    private void showTimePicker() {
        TimePickerDialog timePickerDialog = new TimePickerDialog(
                this,
                (view, hourOfDay, minute) -> {
                    String time = String.format(Locale.US, "%02d:%02d", hourOfDay, minute);
                    etDuration.setText(time);
                },
                0, 0, true
        );

        timePickerDialog.show();
    }

    @SuppressWarnings("ConstantConditions")
    private void validateAndSaveHike() {
        // Clear previous errors
        tilHikeName.setError(null);
        tilDate.setError(null);
        tilDifficulty.setError(null);
        tilDuration.setError(null);
        tilStatus.setError(null);

        // Get form values
        String name = etHikeName.getText().toString().trim();
        String date = etDate.getText().toString().trim();
        String difficulty = actvDifficulty.getText().toString().trim();
        String duration = etDuration.getText().toString().trim();
        String status = actvStatus.getText().toString().trim();
        String description = etDescription.getText().toString().trim();

        boolean isValid = true;

        // Validate required fields
        if (TextUtils.isEmpty(name)) {
            tilHikeName.setError("Name is required");
            isValid = false;
        }

        if (startLocation == null || endLocation == null) {
            Toast.makeText(this, "Please set both start and end locations",
                    Toast.LENGTH_LONG).show();
            isValid = false;
        }

        if (TextUtils.isEmpty(date)) {
            tilDate.setError("Date is required");
            isValid = false;
        }

        if (TextUtils.isEmpty(difficulty)) {
            tilDifficulty.setError("Difficulty is required");
            isValid = false;
        }

        if (TextUtils.isEmpty(duration)) {
            tilDuration.setError("Duration is required");
            isValid = false;
        }

        if (TextUtils.isEmpty(status)) {
            tilStatus.setError("Status is required");
            isValid = false;
        }

        if (!isValid) {
            return;
        }

        // Parse numeric values
        double parkingFee = 0;
        if (cbParking.isChecked()) {
            try {
                parkingFee = Double.parseDouble(etParkingFee.getText().toString().trim());
            } catch (NumberFormatException e) {
                parkingFee = 0;
            }
        }

        double length;
        try {
            length = Double.parseDouble(etLength.getText().toString().trim());
        } catch (NumberFormatException e) {
            length = 0;
        }

        // Show confirmation dialog
        showConfirmationDialog(name, date, difficulty, duration, status,
                description, parkingFee, length);
    }

    private void showConfirmationDialog(String name, String date, String difficulty,
                                        String duration, String status, String description,
                                        double parkingFee, double length) {
        StringBuilder summary = new StringBuilder();
        summary.append("Name: ").append(name).append("\n");
        summary.append("Date: ").append(date).append("\n");
        summary.append("Length: ").append(length).append(" km\n");
        summary.append("Difficulty: ").append(difficulty).append("\n");
        summary.append("Duration: ").append(duration).append("\n");
        summary.append("Status: ").append(status).append("\n");
        summary.append("Parking: ").append(cbParking.isChecked() ? "Yes ($" + parkingFee + ")" : "No").append("\n");
        if (!TextUtils.isEmpty(description)) {
            summary.append("Description: ").append(description);
        }

        new AlertDialog.Builder(this)
                .setTitle("Confirm Save")
                .setMessage(summary.toString())
                .setPositiveButton("Save", (dialog, which) -> {
                    // Call ViewModel to save/update
                    if (mode.equals("EDIT")) {
                        // UPDATE existing hike
                        editingHike.setName(name);
                        editingHike.setStartLocation(actvStartLocation.getText().toString());
                        editingHike.setEndLocation(actvEndLocation.getText().toString());
                        editingHike.setStartLat(startLocation.latitude);
                        editingHike.setStartLng(startLocation.longitude);
                        editingHike.setEndLat(endLocation.latitude);
                        editingHike.setEndLng(endLocation.longitude);
                        editingHike.setLength(length);
                        editingHike.setDate(date);
                        editingHike.setParking(cbParking.isChecked());
                        editingHike.setParkingFee(parkingFee);
                        editingHike.setDifficulty(difficulty);
                        editingHike.setDuration(duration);
                        editingHike.setStatus(status);
                        editingHike.setDescription(description);

                        viewModel.updateHike(editingHike);
                    } else {
                        // INSERT new hike
                        Hike newHike = new Hike(
                                name,
                                actvStartLocation.getText().toString(),
                                actvEndLocation.getText().toString(),
                                startLocation.latitude,
                                startLocation.longitude,
                                endLocation.latitude,
                                endLocation.longitude,
                                length,
                                date,
                                cbParking.isChecked(),
                                parkingFee,
                                difficulty,
                                duration,
                                status,
                                description
                        );

                        viewModel.insertHike(newHike);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                if (mMap != null) {
                    if (ActivityCompat.checkSelfPermission(this,
                            Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                        mMap.setMyLocationEnabled(true);
                        LatLng vietnam = new LatLng(21.0285, 105.8542);
                        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(vietnam, 12));
                    }
                }
            } else {
                Toast.makeText(this, "Location permission denied",
                        Toast.LENGTH_SHORT).show();
            }
        }
    }
}