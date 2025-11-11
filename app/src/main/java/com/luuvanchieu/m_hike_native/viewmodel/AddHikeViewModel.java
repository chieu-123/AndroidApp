package com.luuvanchieu.m_hike_native.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.luuvanchieu.m_hike_native.models.Hike;
import com.luuvanchieu.m_hike_native.repository.HikeRepository;

/**
 * ViewModel for AddHikeActivity to manage hike creation and editing logic.
 * This ViewModel follows the MVVM architecture pattern, separating UI logic from business logic. It manages the state of add/edit operations and
 * communicates with the Repository layer for data operations. All data is exposed through LiveData for reactive UI updates.

 * Key responsibilities:
 - Managing hike creation and update operations
 - Loading existing hike data for editing
 - Tracking save operation state (loading, success, error)
 - Providing LiveData observables for UI updates
 - Handling data validation and error states

 * @author Luu Van Chieu
 * @version 1.0
 * @since 2025-10-30
 */
public class AddHikeViewModel extends AndroidViewModel {

    // Repository for hike data operations
    private final HikeRepository repository;

    // LiveData indicating if a save operation is in progress
    private final MutableLiveData<Boolean> isSavingLiveData;

    // LiveData for error messages
    private final MutableLiveData<String> errorLiveData;

    // LiveData indicating successful save operation
    private final MutableLiveData<Boolean> saveSuccessLiveData;

    // LiveData containing loaded hike data for editing
    private final MutableLiveData<Hike> hikeLoadedLiveData;

    /**
     * Constructs a new AddHikeViewModel.
     * Initializes the repository and all LiveData objects for managing
     * the state of hike add/edit operations.
     * @param application The application context
     */
    public AddHikeViewModel(@NonNull Application application) {
        super(application);
        repository = new HikeRepository(application);

        isSavingLiveData = new MutableLiveData<>();
        errorLiveData = new MutableLiveData<>();
        saveSuccessLiveData = new MutableLiveData<>();
        hikeLoadedLiveData = new MutableLiveData<>();
    }

    /**
     * Returns LiveData indicating if a save operation is in progress.
     * UI can observe this to show/hide loading indicators during save operations.
     * @return LiveData containing boolean save state
     */
    public LiveData<Boolean> getIsSavingLiveData() {
        return isSavingLiveData;
    }

    /**
     * Returns LiveData containing error messages.
     * UI can observe this to display error messages to the user when operations fail.
     * @return LiveData containing error message strings
     */
    public LiveData<String> getErrorLiveData() {
        return errorLiveData;
    }

    /**
     * Returns LiveData indicating successful save operations.
     * UI can observe this to navigate away or show success messages after a hike is successfully saved.
     * @return LiveData containing boolean success state
     */
    public LiveData<Boolean> getSaveSuccessLiveData() {
        return saveSuccessLiveData;
    }

    /**
     * Returns LiveData containing loaded hike data for editing.
     * UI can observe this to populate form fields when editing an existing hike.
     * @return LiveData containing the loaded Hike object
     */
    public LiveData<Hike> getHikeLoadedLiveData() {
        return hikeLoadedLiveData;
    }

    /**
     * Loads an existing hike for editing by its ID.

     * Fetches the hike data from the repository asynchronously and updates the hikeLoadedLiveData when successful. If the hike
     is not found or an error occurs, updates the errorLiveData.
     * @param hikeId The ID of the hike to load
     */
    public void loadHikeForEdit(long hikeId) {
        repository.getHikeById(hikeId, new HikeRepository.DataCallback<>() {
            @Override
            public void onSuccess(Hike data) {
                if (data != null) {
                    hikeLoadedLiveData.setValue(data);
                } else {
                    errorLiveData.setValue("Hike not found");
                }
            }

            @Override
            public void onError(String error) {
                errorLiveData.setValue("Error loading hike: " + error);
            }
        });
    }

    /**
     * Inserts a new hike into the database.
     * Sets the saving state to true, then attempts to insert the hike through the repository. On success, sets saveSuccessLiveData to true.
     * On failure, updates errorLiveData with the error message.
     * The saving state is set to false when the operation completes.
     * @param hike The Hike object to insert
     */
    public void insertHike(Hike hike) {
        // Indicate save operation has started
        isSavingLiveData.setValue(true);

        repository.insertHike(hike, new HikeRepository.DataCallback<>() {
            @Override
            public void onSuccess(Long id) {
                // Save operation completed
                isSavingLiveData.setValue(false);

                if (id > 0) {
                    // Successfully inserted with valid ID
                    saveSuccessLiveData.setValue(true);
                } else {
                    // Invalid ID returned
                    errorLiveData.setValue("Failed to save hike");
                }
            }

            @Override
            public void onError(String error) {
                // Save operation failed
                isSavingLiveData.setValue(false);
                errorLiveData.setValue("Error saving hike: " + error);
            }
        });
    }

    /**
     * Updates an existing hike in the database.
     * Sets the saving state to true, then attempts to update the hike through the repository. On success (rows affected > 0), sets
     saveSuccessLiveData to true. On failure, updates errorLiveData with the error message. The saving state is set to false when the operation completes.
     * @param hike The Hike object with updated values (must have valid ID)
     */
    public void updateHike(Hike hike) {
        // Indicate save operation has started
        isSavingLiveData.setValue(true);

        repository.updateHike(hike, new HikeRepository.DataCallback<>() {
            @Override
            public void onSuccess(Integer rows) {
                // Save operation completed
                isSavingLiveData.setValue(false);

                if (rows > 0) {
                    // Successfully updated at least one row
                    saveSuccessLiveData.setValue(true);
                } else {
                    // No rows affected
                    errorLiveData.setValue("Failed to update hike");
                }
            }

            @Override
            public void onError(String error) {
                // Save operation failed
                isSavingLiveData.setValue(false);
                errorLiveData.setValue("Error updating hike: " + error);
            }
        });
    }

    /**
     * Clears the current error message.
     * Sets the errorLiveData to null, allowing the UI to dismiss error displays after the user acknowledges them.
     */
    public void clearError() {
        errorLiveData.setValue(null);
    }
}