package com.luuvanchieu.m_hike_native;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.FileProvider;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.maps.model.LatLng;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.luuvanchieu.m_hike_native.adapters.PhotoAdapter;
import com.luuvanchieu.m_hike_native.models.Observation;
import com.luuvanchieu.m_hike_native.utils.ImageStorageHelper;
import com.luuvanchieu.m_hike_native.utils.LocationHelper;
import com.luuvanchieu.m_hike_native.viewmodel.AddObservationViewModel;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Activity for adding new observations or editing existing ones with MVVM architecture
 * This activity allows users to:
 - Create new observations with GPS location and timestamp
 - Edit existing observations
 - Attach photos from camera or gallery
 - Manage photo collections for observations
 * @author Luu Van Chieu
 * @version 2.0 (Refactored to MVVM)
 * @since 2025-10-30
 */
public class AddObservationActivity extends AppCompatActivity implements PhotoAdapter.OnPhotoActionListener {

    // Constants
    private static final int CAMERA_PERMISSION_REQUEST_CODE = 1003;
    private static final int STORAGE_PERMISSION_REQUEST_CODE = 1004;

    // More and Ids
    private String mode = "ADD";
    /** ID of the parent hike */
    private long hikeId = -1;
    private long observationId = -1;
    private Observation editingObservation = null;

    // MVVM architect
    private AddObservationViewModel viewModel;

    // UI components
    private TextView tvPhotoCount;
    private TextView tvLatitude;
    private TextView tvLongitude;
    private TextView tvTime;
    private TextInputLayout tilObservationText;
    private TextInputEditText etObservationText;
    private TextInputEditText etDescription;
    private Button btnRefreshLocation;
    private Button btnCancel;
    private Button btnSave;
    private RecyclerView recyclerViewPhotos;

    // Adapter and helper
    private PhotoAdapter photoAdapter;
    private ImageStorageHelper imageStorageHelper;
    private LocationHelper locationHelper;

    // GPS data
    private LatLng currentLocation;
    private String currentTime;

    // Camera data
    private Uri tempPhotoUri;

    // Activity results launchers
    private ActivityResultLauncher<Intent> cameraLauncher;
    private ActivityResultLauncher<Intent> galleryLauncher;

    /**
     * Called when the activity is first created
     * Initializes all components and sets up the UI
     * @param savedInstanceState Previously saved state (not used)
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_observation);

        // Initialize ViewModel
        viewModel = new ViewModelProvider(this).get(AddObservationViewModel.class);

        // Get intent data to determine mode and IDs
        Intent intent = getIntent();
        hikeId = intent.getLongExtra("HIKE_ID", -1);
        mode = intent.getStringExtra("MODE");
        if (mode == null) mode = "ADD";

        // Get observation ID if in EDIT mode
        if (mode.equals("EDIT")) {
            observationId = intent.getLongExtra("OBSERVATION_ID", -1);
        }

        // Validate that hike ID is valid
        if (hikeId == -1) {
            Toast.makeText(this, "Error: Invalid hike", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Initialize utility helpers
        imageStorageHelper = new ImageStorageHelper(this);
        locationHelper = new LocationHelper(this);

        // Setup all UI components and listeners
        initViews();
        setupPhotoAdapter();
        registerActivityResultLaunchers();
        setupListeners();

        // Start observing LiveData from ViewModel
        observeViewModel();

        // Get initial GPS location and timestamp
        getCurrentLocationAndTime();

        // Load existing observation data if in EDIT mode
        if (mode.equals("EDIT") && observationId != -1) {
            viewModel.loadObservationForEdit(observationId);
        }
    }

    /**
     * Observes LiveData from ViewModel and updates UI accordingly
     * Handles observation loading, saving success, errors, and loading states
     */
    private void observeViewModel() {
        // Observe observation data loaded for editing
        viewModel.getObservationLoadedLiveData().observe(this, observation -> {
            if (observation != null) {
                editingObservation = observation;
                populateFormFields(observation);
            }
        });

        // Observe observation ID after successful INSERT (ADD mode only)
        // This is triggered when a new observation is created
        viewModel.getObservationIdLiveData().observe(this, observationId -> {
            if (observationId != null && observationId > 0) {
                // Save photos with the newly generated observation ID
                savePhotos(observationId);

                // Show success message and close activity
                Toast.makeText(this, "Observation saved!", Toast.LENGTH_SHORT).show();
                finish();
            }
        });

        // Observe save success (EDIT mode only)
        // Photos are already saved before update in EDIT mode
        viewModel.getSaveSuccessLiveData().observe(this, success -> {
            if (success != null && success && mode.equals("EDIT")) {
                Toast.makeText(this, "Observation updated!", Toast.LENGTH_SHORT).show();
                finish();
            }
        });

        // Observe errors from ViewModel operations
        viewModel.getErrorLiveData().observe(this, error -> {
            if (error != null && !error.isEmpty()) {
                Toast.makeText(this, error, Toast.LENGTH_SHORT).show();
                viewModel.clearError();
            }
        });

        // Observe saving state to disable/enable save button
        viewModel.getIsSavingLiveData().observe(this, isSaving -> btnSave.setEnabled(!isSaving));
    }

    /**
     * Populates form fields with data from existing observation (EDIT mode)
     * @param observation The observation object to display
     */
    private void populateFormFields(Observation observation) {
        // Set text fields
        etObservationText.setText(observation.getObservationText());
        etDescription.setText(observation.getDescription());

        // Set location data
        currentLocation = new LatLng(observation.getLatitude(), observation.getLongitude());
        tvLatitude.setText(String.format(Locale.US, "%.6f", currentLocation.latitude));
        tvLongitude.setText(String.format(Locale.US, "%.6f", currentLocation.longitude));

        // Set timestamp
        currentTime = observation.getTime();
        tvTime.setText(currentTime);

        // Load existing photos
        List<String> photoPaths = observation.getPhotoPaths();
        if (photoPaths != null && !photoPaths.isEmpty()) {
            photoAdapter.setPhotosFromPaths(photoPaths);
            updatePhotoCount();
        }
    }

    /**
     * Initializes all UI components from layout
     * Sets appropriate title and button text based on mode
     */
    private void initViews() {
        TextView tvTitle = findViewById(R.id.tvTitle);
        tvPhotoCount = findViewById(R.id.tvPhotoCount);
        tvLatitude = findViewById(R.id.tvLatitude);
        tvLongitude = findViewById(R.id.tvLongitude);
        tvTime = findViewById(R.id.tvTime);

        tilObservationText = findViewById(R.id.tilObservationText);

        etObservationText = findViewById(R.id.etObservationText);
        etDescription = findViewById(R.id.etDescription);

        btnRefreshLocation = findViewById(R.id.btnRefreshLocation);
        btnCancel = findViewById(R.id.btnCancel);
        btnSave = findViewById(R.id.btnSave);

        recyclerViewPhotos = findViewById(R.id.recyclerViewPhotos);

        // Update UI based on mode
        if (mode.equals("EDIT")) {
            tvTitle.setText(R.string.title_edit_observation);
            btnSave.setText(R.string.btn_update);
        }
    }

    /**
     * Sets up the photo adapter and RecyclerView
     * Configures horizontal scrolling layout
     */
    private void setupPhotoAdapter() {
        photoAdapter = new PhotoAdapter(this, this);
        recyclerViewPhotos.setLayoutManager(
                new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        recyclerViewPhotos.setAdapter(photoAdapter);

        updatePhotoCount();
    }

    /**
     * Registers ActivityResultLaunchers for camera and gallery intents
     * Uses modern Activity Result API instead of deprecated startActivityForResult
     */
    private void registerActivityResultLaunchers() {
        // Camera launcher - handles photo capture result
        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK) {
                        if (tempPhotoUri != null) {
                            photoAdapter.addPhoto(new PhotoAdapter.PhotoItem(tempPhotoUri));
                            updatePhotoCount();
                            Toast.makeText(this, R.string.toast_photo_added, Toast.LENGTH_SHORT).show();
                        }
                    }
                });

        // Gallery launcher - handles image selection result
        galleryLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        Uri selectedImage = result.getData().getData();
                        if (selectedImage != null) {
                            photoAdapter.addPhoto(new PhotoAdapter.PhotoItem(selectedImage));
                            updatePhotoCount();
                            Toast.makeText(this, "Photo added", Toast.LENGTH_SHORT).show();
                        }
                    }
                });
    }

    /**
     * Sets up click listeners for all interactive UI components
     */
    private void setupListeners() {
        btnRefreshLocation.setOnClickListener(v -> getCurrentLocationAndTime());
        btnCancel.setOnClickListener(v -> finish());
        btnSave.setOnClickListener(v -> validateAndSaveObservation());
    }

    /**
     * Gets current GPS location and timestamp
     * Requests location permission if not granted
     * Updates UI with location data and current time
     */
    private void getCurrentLocationAndTime() {
        // Check location permission
        if (!locationHelper.hasLocationPermission()) {
            locationHelper.requestLocationPermission(this);
            return;
        }

        // Get GPS location asynchronously
        locationHelper.getCurrentLocation(new LocationHelper.LocationCallback() {
            @Override
            public void onSuccess(LatLng location) {
                currentLocation = location;
                tvLatitude.setText(String.format(Locale.US, "%.6f", location.latitude));
                tvLongitude.setText(String.format(Locale.US, "%.6f", location.longitude));
            }

            @Override
            public void onError(String error) {
                Toast.makeText(AddObservationActivity.this,
                        "Location error: " + error, Toast.LENGTH_SHORT).show();
            }
        });

        // Get current timestamp
        currentTime = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.US).format(new Date());
        tvTime.setText(currentTime);
    }

    /**
     * Updates the photo count display
     * Shows number of photos currently attached
     */
    private void updatePhotoCount() {
        int count = photoAdapter.getPhotoItems().size();
        tvPhotoCount.setText(getString(R.string.photo_count_format, count));
    }

    /**
     * PhotoAdapter callback - called when "Add Photo" button is clicked
     * Shows dialog to choose between camera and gallery
     */
    @Override
    public void onAddPhotoClick() {
        showPhotoSourceDialog();
    }

    /**
     * PhotoAdapter callback - called when user wants to remove a photo
     * Shows confirmation dialog before removing
     * @param position Position of the photo to remove
     */
    @Override
    public void onRemovePhoto(int position) {
        new AlertDialog.Builder(this)
                .setTitle("Remove Photo")
                .setMessage("Are you sure you want to remove this photo?")
                .setPositiveButton("Remove", (dialog, which) -> {
                    photoAdapter.removePhoto(position);
                    updatePhotoCount();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    /**
     * PhotoAdapter callback - called when user clicks on a photo
     * Currently shows toast message (can be extended for full-screen view)
     * @param item The photo item that was clicked
     * @param position Position of the clicked photo
     */
    @Override
    public void onPhotoClick(PhotoAdapter.PhotoItem item, int position) {
        Toast.makeText(this, "Photo clicked: " + position, Toast.LENGTH_SHORT).show();
    }

    /**
     * Shows dialog for choosing photo source (camera or gallery)
     */
    private void showPhotoSourceDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Add Photo")
                .setItems(new CharSequence[]{"Take Photo", "Choose from Gallery"}, (dialog, which) -> {
                    if (which == 0) {
                        openCamera();
                    } else {
                        openGallery();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    /**
     * Opens camera to capture a photo
     * Requests camera permission if not granted
     * Creates temporary file to store captured image
     */
    private void openCamera() {
        // Check camera permission
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CAMERA},
                    CAMERA_PERMISSION_REQUEST_CODE);
            return;
        }

        try {
            // Create temporary file for photo
            File photoFile = createTempImageFile();
            tempPhotoUri = FileProvider.getUriForFile(this,
                    "com.luuvanchieu.m_hike_native.fileprovider",
                    photoFile);

            // Launch camera intent
            Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            intent.putExtra(MediaStore.EXTRA_OUTPUT, tempPhotoUri);
            cameraLauncher.launch(intent);

        } catch (Exception e) {
            Toast.makeText(this, "Error opening camera: " + e.getMessage(),
                    Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Opens gallery to pick an existing photo
     * Requests storage permission if not granted
     * Handles different permission requirements for Android 13+
     */
    private void openGallery() {
        // Check storage permission (different for Android 13+)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.READ_MEDIA_IMAGES},
                        STORAGE_PERMISSION_REQUEST_CODE);
                return;
            }
        } else {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.READ_EXTERNAL_STORAGE},
                        STORAGE_PERMISSION_REQUEST_CODE);
                return;
            }
        }

        // Launch gallery picker
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        galleryLauncher.launch(intent);
    }

    /**
     * Creates a temporary image file in cache directory
     * File will be used to store photo captured from camera
     * @return Temporary image file
     * @throws Exception if directory creation or file creation fails
     */
    private File createTempImageFile() throws Exception {
        // Generate unique filename with timestamp
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        String imageFileName = "TEMP_" + timeStamp;

        // Create camera subdirectory in cache
        File storageDir = new File(getCacheDir(), "camera");
        if (!storageDir.exists()) {
            if (!storageDir.mkdirs()) {
                throw new IOException("Failed to create directory: " + storageDir.getAbsolutePath());
            }
        }

        return File.createTempFile(imageFileName, ".jpg", storageDir);
    }

    /**
     * Validates form inputs and saves observation
     * Checks for required fields and valid GPS location
     */
    @SuppressWarnings("ConstantConditions")
    private void validateAndSaveObservation() {
        // Clear previous errors
        tilObservationText.setError(null);

        // Get form data
        String observationText = etObservationText.getText().toString().trim();
        String description = etDescription.getText().toString().trim();

        boolean isValid = true;

        // Validate observation text (required)
        if (TextUtils.isEmpty(observationText)) {
            tilObservationText.setError("Observation text is required");
            isValid = false;
        }

        // Validate GPS location
        if (currentLocation == null) {
            Toast.makeText(this, "GPS location not available. Please refresh location.",
                    Toast.LENGTH_LONG).show();
            isValid = false;
        }

        // Validate timestamp
        if (TextUtils.isEmpty(currentTime)) {
            Toast.makeText(this, "Time not set", Toast.LENGTH_SHORT).show();
            isValid = false;
        }

        // Save if all validations pass
        if (!isValid) {
            return;
        }

        saveObservation(observationText, description);
    }

    /**
     * Saves or updates observation via ViewModel
     * Handles both ADD and EDIT modes differently:
     - ADD mode: Inserts new observation, then saves photos after ID is received
     - EDIT mode: Saves photos first, then updates observation

     * @param observationText Main observation text (required)
     * @param description Additional description (optional)
     */
    private void saveObservation(String observationText, String description) {
        if (mode.equals("EDIT")) {
            // ========== EDIT MODE ==========
            // Update existing observation object
            editingObservation.setObservationText(observationText);
            editingObservation.setDescription(description);
            editingObservation.setLatitude(currentLocation.latitude);
            editingObservation.setLongitude(currentLocation.longitude);
            editingObservation.setTime(currentTime);

            // Save photos BEFORE updating observation
            // This ensures photo paths are available when observation is updated
            savePhotos(editingObservation.getId());

            // Update observation in database
            viewModel.updateObservation(editingObservation);

        } else {
            // ========== ADD MODE ==========
            // Create new observation object
            Observation newObservation = new Observation(
                    hikeId,
                    observationText,
                    description,
                    currentTime,
                    currentLocation.latitude,
                    currentLocation.longitude
            );

            // Insert observation - ID will be returned via observationIdLiveData
            // Photos will be saved in the observer after ID is received
            viewModel.insertObservation(newObservation);
        }
    }

    /**
     * Saves all new photos to internal storage and database
     * Only processes URI type photos (new photos from camera/gallery)
     * Skips FILE_PATH type photos (already saved photos from EDIT mode)
     * @param observationId ID of the observation to associate photos with
     */
    private void savePhotos(long observationId) {
        List<PhotoAdapter.PhotoItem> photoItems = photoAdapter.getPhotoItems();

        for (PhotoAdapter.PhotoItem item : photoItems) {
            if (item.getType() == PhotoAdapter.PhotoItem.Type.URI) {
                // New photo - save to internal storage
                String savedPath = imageStorageHelper.saveImage(item.getUri(), hikeId, observationId);
                if (savedPath != null) {
                    // Add photo path to database
                    viewModel.addPhoto(observationId, savedPath);
                }
            }
            // FILE_PATH type photos are already saved, skip them
        }
    }

    /**
     * Handles permission request results
     * Processes results for camera, storage, and location permissions
     * @param requestCode Request code identifying which permission was requested
     * @param permissions Array of requested permissions
     * @param grantResults Array of grant results for requested permissions
     */
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == CAMERA_PERMISSION_REQUEST_CODE) {
            // Camera permission result
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openCamera();
            } else {
                Toast.makeText(this, "Camera permission denied", Toast.LENGTH_SHORT).show();
            }
        } else if (requestCode == STORAGE_PERMISSION_REQUEST_CODE) {
            // Storage permission result
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openGallery();
            } else {
                Toast.makeText(this, "Storage permission denied", Toast.LENGTH_SHORT).show();
            }
        } else if (requestCode == LocationHelper.LOCATION_PERMISSION_REQUEST_CODE) {
            // Location permission result
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                getCurrentLocationAndTime();
            } else {
                Toast.makeText(this, "Location permission denied", Toast.LENGTH_SHORT).show();
            }
        }
    }
}