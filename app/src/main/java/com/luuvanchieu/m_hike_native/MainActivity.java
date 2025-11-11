package com.luuvanchieu.m_hike_native;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Toast;
import android.widget.HorizontalScrollView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.core.splashscreen.SplashScreen;

import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.luuvanchieu.m_hike_native.adapters.HikeAdapter;
import com.luuvanchieu.m_hike_native.models.Hike;
import com.luuvanchieu.m_hike_native.viewmodel.MainViewModel;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Main screen of the M-Hike application with MVVM architecture.

 * This activity displays a list of all hikes with advanced search and filter capabilities.
 * Users can search hikes by name, location, date range, or length range.
 * The screen also provides options to add new hikes, view hike details, and clear all data.
 * Features:
 - Display all hikes in a scrollable RecyclerView
 - Real-time search functionality
 - Multiple filter options (name, location, date, length)
 - Empty state when no hikes exist
 - Floating Action Button to add new hikes
 - Delete All button to clear all data
 - Splash screen on app launch

 * @author Luu Van Chieu
 * @version 2.0 (Refactored to MVVM)
 * @since 2025-10-25
 * @see AddHikeActivity
 * @see HikeDetailActivity
 * @see HikeAdapter
 * @see MainViewModel
 */
public class MainActivity extends AppCompatActivity implements HikeAdapter.OnHikeClickListener {

    // UI components
    private EditText etSearch;
    private ImageButton btnFilter;
    private ImageButton btnDeleteAll;
    private HorizontalScrollView filterChipsContainer;
    private ChipGroup chipGroupFilters;
    private RecyclerView recyclerViewHikes;
    private LinearLayout emptyStateLayout;
    private FloatingActionButton fabAddHike;

    // ViewModel and Adapter
    private MainViewModel viewModel;
    private HikeAdapter adapter;

    // Search state
    private String currentFilterType = "name";
    private String startDate = ""; // start date (format: dd/MM/yyyy)
    private String endDate = ""; // end date (format: dd/MM/yyyy)
    private final Calendar calendar = Calendar.getInstance();

    /**
     * Called when the activity is first created.
     * Initializes the splash screen, ViewModel, UI components, and loads the initial list of hikes.
     * @param savedInstanceState If the activity is being re-initialized after previously being shut down,
     *                           this contains the data it most recently supplied. Otherwise it is null.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Show splash screen
        SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize ViewModel
        viewModel = new ViewModelProvider(this).get(MainViewModel.class);

        // Initialize all UI views
        initViews();

        // Configure RecyclerView with layout manager
        setupRecyclerView();

        // Observe ViewModel LiveData
        observeViewModel();

        // Setup click listeners and text watchers
        setupListeners();

        // Load initial data
        viewModel.loadHikes();
    }

    /**
     * Initializes all view references from the layout.
     * Finds and assigns all UI components by their IDs to prepare them for use throughout the activity lifecycle.
     */
    private void initViews() {
        etSearch = findViewById(R.id.etSearch);
        btnFilter = findViewById(R.id.btnFilter);
        btnDeleteAll = findViewById(R.id.btnDeleteAll);
        filterChipsContainer = findViewById(R.id.filterChipsContainer);
        chipGroupFilters = findViewById(R.id.chipGroupFilters);
        recyclerViewHikes = findViewById(R.id.recyclerViewHikes);
        emptyStateLayout = findViewById(R.id.emptyStateLayout);
        fabAddHike = findViewById(R.id.fabAddHike);
    }

    /**
     * Configures the RecyclerView with a LinearLayoutManager.
     * Sets up vertical scrolling and enables optimization for fixed-size items to improve performance.
     */
    private void setupRecyclerView() {
        recyclerViewHikes.setLayoutManager(new LinearLayoutManager(this));
        recyclerViewHikes.setHasFixedSize(true);
    }

    /**
     * Observes LiveData from ViewModel and updates UI accordingly.
     * This is the core of MVVM pattern - Activity reacts to data changes.
     */
    private void observeViewModel() {
        // Observe list of hikes
        viewModel.getHikesLiveData().observe(this, this::updateUI);

        // Observe loading state (optional - can show progress bar)
        viewModel.getIsLoadingLiveData().observe(this, isLoading -> {
            // TODO: Show/hide loading indicator if needed
            // progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        });

        // Observe errors
        viewModel.getErrorLiveData().observe(this, error -> {
            if (error != null && !error.isEmpty()) {
                Toast.makeText(this, "Error: " + error, Toast.LENGTH_SHORT).show();
                viewModel.clearError(); // Clear after showing
            }
        });

        // Observe success messages
        viewModel.getSuccessMessageLiveData().observe(this, message -> {
            if (message != null && !message.isEmpty()) {
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
                viewModel.clearSuccessMessage(); // Clear after showing
            }
        });
    }

    /**
     * Updates the UI based on the list of hikes.
     * Shows empty state if no hikes exist, otherwise displays the RecyclerView.
     * @param hikes The list of hikes to display
     */
    private void updateUI(List<Hike> hikes) {
        if (hikes == null || hikes.isEmpty()) {
            // No hikes - show empty state
            recyclerViewHikes.setVisibility(View.GONE);
            emptyStateLayout.setVisibility(View.VISIBLE);

            // Update adapter with empty list
            if (adapter != null) {
                adapter.updateData(new ArrayList<>());
            }
        } else {
            // Hikes exist - show list
            recyclerViewHikes.setVisibility(View.VISIBLE);
            emptyStateLayout.setVisibility(View.GONE);

            if (adapter == null) {
                // First time: create new adapter
                adapter = new HikeAdapter(this, hikes, this);
                recyclerViewHikes.setAdapter(adapter);
            } else {
                // Already initialized: update existing adapter
                adapter.updateData(hikes);
            }
        }
    }

    /**
     * Sets up all click listeners and text watchers for interactive components.
     */
    private void setupListeners() {
        // FAB - Navigate to Add Hike screen
        fabAddHike.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, AddHikeActivity.class))
        );

        // Filter button - Toggle visibility of filter chips
        btnFilter.setOnClickListener(v -> {
            if (filterChipsContainer.getVisibility() == View.GONE) {
                filterChipsContainer.setVisibility(View.VISIBLE);
            } else {
                filterChipsContainer.setVisibility(View.GONE);
            }
        });

        // Delete All button - Show confirmation dialog
        btnDeleteAll.setOnClickListener(v -> showClearAllConfirmation());

        // Chip selection - Handle filter type changes
        chipGroupFilters.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) {
                int checkedId = checkedIds.get(0);

                if (checkedId == R.id.chipName) {
                    currentFilterType = "name";
                    etSearch.setHint("Search by name");
                } else if (checkedId == R.id.chipLocation) {
                    currentFilterType = "location";
                    etSearch.setHint("Search by location");
                } else if (checkedId == R.id.chipDate) {
                    currentFilterType = "date";
                    etSearch.setHint("Select date range");
                    showDateRangePicker();
                } else if (checkedId == R.id.chipLength) {
                    currentFilterType = "length";
                    etSearch.setHint("Enter length range");
                    showLengthRangePicker();
                }

                // Clear search field and reset filter
                etSearch.setText("");
            }
        });

        // Search text watcher - Real-time search as user types
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // Not needed
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // Perform search as user types
                performSearch(s.toString().trim());
            }

            @Override
            public void afterTextChanged(Editable s) {
                // Not needed
            }
        });
    }

    /**
     * Performs search/filter based on the current filter type and query.
     * Delegates to ViewModel instead of calling DAO directly.
     * @param query The search query string entered by the user
     */
    private void performSearch(String query) {
        if (query.isEmpty()) {
            // No query - load all hikes
            viewModel.loadHikes();
            return;
        }

        // Search based on filter type
        switch (currentFilterType) {
            case "name":
                viewModel.searchByName(query);
                break;

            case "location":
                viewModel.searchByLocation(query);
                break;

            case "date":
            case "length":
                // These filters are handled by their respective dialogs
                // The dialog calls ViewModel methods directly
                break;

            default:
                // Fallback to show all hikes
                viewModel.loadHikes();
                break;
        }
    }

    /**
     * Shows a date picker dialog to select the start date for date range filtering.
     * After selecting the start date, automatically shows the end date picker.
     * The date is formatted as dd/MM/yyyy.
     * @see #showEndDatePicker()
     */
    private void showDateRangePicker() {
        DatePickerDialog startDatePicker = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    // User selected start date
                    calendar.set(Calendar.YEAR, year);
                    calendar.set(Calendar.MONTH, month);
                    calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);

                    // Format date as dd/MM/yyyy
                    SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.US);
                    startDate = sdf.format(calendar.getTime());

                    // Show end date picker next
                    showEndDatePicker();
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );

        startDatePicker.setTitle("Select start date");
        startDatePicker.show();
    }

    /**
     * Shows a date picker dialog to select the end date for date range filtering.
     * After both dates are selected, filters the hike list to show only hikes
     * within the selected date range. Updates the search field to display the selected range.
     * @see #showDateRangePicker()
     */
    private void showEndDatePicker() {
        DatePickerDialog endDatePicker = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    // User selected end date
                    calendar.set(Calendar.YEAR, year);
                    calendar.set(Calendar.MONTH, month);
                    calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);

                    // Format date as dd/MM/yyyy
                    SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.US);
                    endDate = sdf.format(calendar.getTime());

                    // Call ViewModel to filter by date range
                    viewModel.filterByDateRange(startDate, endDate);

                    // Display selected range in search field
                    String dateRange = getString(R.string.date_range_format, startDate, endDate);
                    etSearch.setText(dateRange);
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );

        endDatePicker.setTitle("Select end date");
        endDatePicker.show();
    }

    /**
     * Shows a dialog to enter minimum and maximum length values for filtering.
     * Users enter two values in kilometers. The dialog validates that:
     - Both values are provided
     - Values are valid numbers
     - Minimum is less than maximum
     * After validation, filters the hike list to show only hikes within the specified length range.
     */
    private void showLengthRangePicker() {
        // Inflate custom dialog layout
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_length_range, null);
        EditText etMinLength = dialogView.findViewById(R.id.etMinLength);
        EditText etMaxLength = dialogView.findViewById(R.id.etMaxLength);

        // Create and show dialog
        new AlertDialog.Builder(this)
                .setTitle("Enter Length Range (km)")
                .setView(dialogView)
                .setPositiveButton("Filter", (dialog, which) -> {
                    String minStr = etMinLength.getText().toString().trim();
                    String maxStr = etMaxLength.getText().toString().trim();

                    // Validate inputs
                    if (minStr.isEmpty() || maxStr.isEmpty()) {
                        Toast.makeText(this, "Please enter both min and max values",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    try {
                        double minLength = Double.parseDouble(minStr);
                        double maxLength = Double.parseDouble(maxStr);

                        // Check if min < max
                        if (minLength > maxLength) {
                            Toast.makeText(this, "Min must be less than max",
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }

                        // Call ViewModel to filter by length range
                        viewModel.filterByLengthRange(minLength, maxLength);

                        // Display selected range in search field
                        String lengthRange = getString(R.string.length_range_format, minLength, maxLength);
                        etSearch.setText(lengthRange);

                    } catch (NumberFormatException e) {
                        // Invalid number format
                        Toast.makeText(this, "Invalid number format",
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    /**
     * Handles hike item clicks in the RecyclerView.
     * Navigates to the HikeDetailActivity to display full details of the selected hike.
     * @param hike The hike that was clicked by the user
     */
    @Override
    public void onHikeClick(Hike hike) {
        Intent intent = new Intent(this, HikeDetailActivity.class);
        intent.putExtra("HIKE_ID", hike.getId());
        startActivity(intent);
    }

    /**
     * Inflates the options menu for this activity.
     * Note: The Delete All functionality is now handled by the btnDeleteAll button in the top bar.
     * @param menu The options menu in which items are placed
     * @return true to display the menu, false to hide it
     */
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        // Menu is kept for potential future options
        // Delete All is now handled by btnDeleteAll button
        return true;
    }

    /**
     * Handles options menu item selections.
     * @param item The menu item that was selected
     * @return true if the item selection was handled, false otherwise
     */
    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        return super.onOptionsItemSelected(item);
    }

    /**
     * Shows a confirmation dialog before clearing all hike data.
     * Warns the user that this action cannot be undone.
     * If confirmed, delegates to ViewModel to delete all hikes.
     */
    private void showClearAllConfirmation() {
        new AlertDialog.Builder(this)
                .setTitle("Clear All Data")
                .setMessage("Are you sure you want to delete all hikes? This action cannot be undone.")
                .setIcon(android.R.drawable.ic_dialog_alert)
                .setPositiveButton("Delete All", (dialog, which) -> {
                    // Call ViewModel to clear all data
                    viewModel.clearAllData();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    /**
     * Called when the activity is resumed.
     * Reloads hikes to ensure UI is up-to-date with any changes made in other activities.
     */
    @Override
    protected void onResume() {
        super.onResume();
        // Reload data when returning to this activity
        viewModel.loadHikes();
    }
}