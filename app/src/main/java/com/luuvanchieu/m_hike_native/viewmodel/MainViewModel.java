package com.luuvanchieu.m_hike_native.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.luuvanchieu.m_hike_native.models.Hike;
import com.luuvanchieu.m_hike_native.repository.HikeRepository;

import java.util.List;

/**
 * ViewModel class for MainActivity that manages UI state and business logic.
 * This class follows the MVVM architecture pattern and is lifecycle-aware, surviving configuration changes like screen rotations.

 * Key responsibilities:
 - Managing UI-related data using LiveData
 - Coordinating with Repository layer for data operations
 - Handling business logic independently of Activity lifecycle

 * @author luuvanchieu
 * @version 1.0
 * @since 2025/10/30
 */
public class MainViewModel extends AndroidViewModel {

    /**
     * Repository instance for data operations.
     * Handles database access and business logic.
     */
    private final HikeRepository repository;

    /**
     * LiveData containing the list of hikes to be displayed in the UI.
     * Observers will be notified whenever the hike list changes.
     */
    private final MutableLiveData<List<Hike>> hikesLiveData;

    /**
     * LiveData for loading state indicator.
     * True when an operation is in progress, false otherwise.
     */
    private final MutableLiveData<Boolean> isLoadingLiveData;

    /**
     * LiveData for error messages.
     * Contains error message string when an error occurs, null otherwise.
     */
    private final MutableLiveData<String> errorLiveData;

    /**
     * LiveData for success messages.
     * Contains success message string after successful operations, null otherwise.
     */
    private final MutableLiveData<String> successMessageLiveData;

    /**
     * Constructor for MainViewModel.
     * Initializes the repository and all LiveData objects.

     * @param application Application context provided by AndroidViewModel
     */
    public MainViewModel(@NonNull Application application) {
        super(application);

        // Initialize Repository with application context
        repository = new HikeRepository(application);

        // Initialize all LiveData objects
        hikesLiveData = new MutableLiveData<>();
        isLoadingLiveData = new MutableLiveData<>();
        errorLiveData = new MutableLiveData<>();
        successMessageLiveData = new MutableLiveData<>();
    }

    // Getters
    // Activities/Fragments observe these LiveData objects for UI updates

    /**
     * Returns LiveData containing the list of hikes.
     * Observers will receive updates when the hike list changes.

     * @return LiveData of list of Hike objects
     */
    public LiveData<List<Hike>> getHikesLiveData() {
        return hikesLiveData;
    }

    /**
     * Returns LiveData for loading state.
     * Observers can show/hide loading indicators based on this value.

     * @return LiveData of Boolean indicating loading state
     */
    public LiveData<Boolean> getIsLoadingLiveData() {
        return isLoadingLiveData;
    }

    /**
     * Returns LiveData for error messages.
     * Observers can display error messages to users.

     * @return LiveData of String containing error message
     */
    public LiveData<String> getErrorLiveData() {
        return errorLiveData;
    }

    /**
     * Returns LiveData for success messages.
     * Observers can display success notifications to users.
     *
     * @return LiveData of String containing success message
     */
    public LiveData<String> getSuccessMessageLiveData() {
        return successMessageLiveData;
    }

    // Methods

    /**
     * Loads all hikes from the database.
     * Sets loading state to true during the operation and updates
     * hikesLiveData with the result or errorLiveData if an error occurs.
     */
    public void loadHikes() {
        // Show loading indicator
        isLoadingLiveData.setValue(true);

        repository.getAllHikes(new HikeRepository.DataCallback<>() {
            /**
             * Called when hikes are successfully loaded.
             * @param data List of Hike objects retrieved from database
             */
            @Override
            public void onSuccess(List<Hike> data) {
                // Update LiveData - UI will automatically receive updates
                hikesLiveData.setValue(data);
                isLoadingLiveData.setValue(false);
            }

            /**
             * Called when an error occurs during loading.
             * @param error Error message describing what went wrong
             */
            @Override
            public void onError(String error) {
                errorLiveData.setValue(error);
                isLoadingLiveData.setValue(false);
            }
        });
    }

    /**
     * Searches for hikes by name.
     * If the query is empty or null, loads all hikes instead.
     * @param query Search query string to match against hike names
     */
    public void searchByName(String query) {
        // If query is empty, reload all hikes
        if (query == null || query.trim().isEmpty()) {
            loadHikes();
            return;
        }

        isLoadingLiveData.setValue(true);

        repository.searchByName(query, new HikeRepository.DataCallback<>() {
            /**
             * Called when search completes successfully.
             * @param data List of Hike objects matching the search query
             */
            @Override
            public void onSuccess(List<Hike> data) {
                hikesLiveData.setValue(data);
                isLoadingLiveData.setValue(false);
            }

            /**
             * Called when search operation fails.
             * @param error Error message describing the failure
             */
            @Override
            public void onError(String error) {
                errorLiveData.setValue(error);
                isLoadingLiveData.setValue(false);
            }
        });
    }

    /**
     * Searches for hikes by location.
     * If the query is empty or null, loads all hikes instead.
     * @param query Search query string to match against hike locations
     */
    public void searchByLocation(String query) {
        // If query is empty, reload all hikes
        if (query == null || query.trim().isEmpty()) {
            loadHikes();
            return;
        }

        isLoadingLiveData.setValue(true);

        repository.searchByLocation(query, new HikeRepository.DataCallback<>() {
            /**
             * Called when location search completes successfully.
             * @param data List of Hike objects matching the location query
             */
            @Override
            public void onSuccess(List<Hike> data) {
                hikesLiveData.setValue(data);
                isLoadingLiveData.setValue(false);
            }

            /**
             * Called when location search fails.
             * @param error Error message describing the failure
             */
            @Override
            public void onError(String error) {
                errorLiveData.setValue(error);
                isLoadingLiveData.setValue(false);
            }
        });
    }

    /**
     * Filters hikes by date range.
     * Returns hikes that fall within the specified start and end dates.
     * @param startDate Start date of the range (format: yyyy-MM-dd)
     * @param endDate   End date of the range (format: yyyy-MM-dd)
     */
    public void filterByDateRange(String startDate, String endDate) {
        isLoadingLiveData.setValue(true);

        repository.filterByDateRange(startDate, endDate, new HikeRepository.DataCallback<>() {
            /**
             * Called when date range filter completes successfully.
             * Also displays a success message with the number of results found.
             * @param data List of Hike objects within the specified date range
             */
            @Override
            public void onSuccess(List<Hike> data) {
                hikesLiveData.setValue(data);
                isLoadingLiveData.setValue(false);

                // Notify user of the number of results found
                String message = data.size() + " hike(s) found in date range";
                successMessageLiveData.setValue(message);
            }

            /**
             * Called when date range filtering fails.
             * @param error Error message describing the failure
             */
            @Override
            public void onError(String error) {
                errorLiveData.setValue(error);
                isLoadingLiveData.setValue(false);
            }
        });
    }

    /**
     * Filters hikes by length range.
     * Returns hikes with length between the specified minimum and maximum values.
     * @param minLength Minimum length in kilometers
     * @param maxLength Maximum length in kilometers
     */
    public void filterByLengthRange(double minLength, double maxLength) {
        isLoadingLiveData.setValue(true);

        repository.filterByLengthRange(minLength, maxLength, new HikeRepository.DataCallback<>() {
            /**
             * Called when length range filter completes successfully.
             * Also displays a success message with the number of results found.
             * @param data List of Hike objects within the specified length range
             */
            @Override
            public void onSuccess(List<Hike> data) {
                hikesLiveData.setValue(data);
                isLoadingLiveData.setValue(false);

                // Notify user of the number of results found
                String message = data.size() + " hike(s) found in length range";
                successMessageLiveData.setValue(message);
            }

            /**
             * Called when length range filtering fails.
             * @param error Error message describing the failure
             */
            @Override
            public void onError(String error) {
                errorLiveData.setValue(error);
                isLoadingLiveData.setValue(false);
            }
        });
    }

    /**
     * Clears all hike data from the database.
     * After successful deletion, reloads the hike list (which will be empty) and displays a success message.
     */
    public void clearAllData() {
        isLoadingLiveData.setValue(true);

        repository.clearAllData(new HikeRepository.DataCallback<>() {
            /**
             * Called when all data is successfully cleared.
             * Reloads the hike list and shows success message.
             * @param data Void parameter (not used)
             */
            @Override
            public void onSuccess(Void data) {
                // Reload hikes after clearing (list will be empty)
                loadHikes();
                successMessageLiveData.setValue("All data cleared successfully");
            }

            /**
             * Called when data clearing operation fails.
             * @param error Error message describing the failure
             */
            @Override
            public void onError(String error) {
                errorLiveData.setValue("Failed to clear data: " + error);
                isLoadingLiveData.setValue(false);
            }
        });
    }

    /**
     * Clears the current error message.
     * Should be called after the error has been displayed to the user
     * to prevent the same error from being shown again.
     */
    public void clearError() {
        errorLiveData.setValue(null);
    }

    /**
     * Clears the current success message.
     * Should be called after the success message has been displayed to the user to prevent the same message from being shown again.
     */
    public void clearSuccessMessage() {
        successMessageLiveData.setValue(null);
    }
}