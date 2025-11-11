package com.luuvanchieu.m_hike_native.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.luuvanchieu.m_hike_native.models.Observation;
import com.luuvanchieu.m_hike_native.repository.ObservationRepository;

/**
 * ViewModel for AddObservationActivity to manage observation creation and editing logic.

 * This ViewModel follows the MVVM architecture pattern, handling the business logic for creating, updating, and loading observation data. It manages photo attachment
 * operations and provides LiveData observables for reactive UI updates.

 * Key responsibilities:
 - Managing observation creation and update operations
 - Loading existing observation data for editing
 - Handling photo attachment to observations
 - Tracking save operation state (loading, success, error)
 - Providing observation ID after successful insertion
 - Providing LiveData observables for UI updates

 * @author Luu Van Chieu
 * @version 1.0
 * @since 2025-10-30
 */
public class AddObservationViewModel extends AndroidViewModel {

    // Repository for observation data operations
    private final ObservationRepository repository;

    // LiveData indicating if a save operation is in progress
    private final MutableLiveData<Boolean> isSavingLiveData;

    // LiveData for error messages
    private final MutableLiveData<String> errorLiveData;

    // LiveData indicating successful save operation
    private final MutableLiveData<Boolean> saveSuccessLiveData;

    // LiveData containing loaded observation data for editing
    private final MutableLiveData<Observation> observationLoadedLiveData;

    // LiveData containing the ID of newly inserted observation
    private final MutableLiveData<Long> observationIdLiveData;

    /**
     * Constructs a new AddObservationViewModel.
     * Initializes the repository and all LiveData objects for managing the state of observation add/edit operations.
     * @param application The application context
     */
    public AddObservationViewModel(@NonNull Application application) {
        super(application);
        repository = new ObservationRepository(application);

        isSavingLiveData = new MutableLiveData<>();
        errorLiveData = new MutableLiveData<>();
        saveSuccessLiveData = new MutableLiveData<>();
        observationLoadedLiveData = new MutableLiveData<>();
        observationIdLiveData = new MutableLiveData<>();
    }

    // Getters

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
     * UI can observe this to navigate away or show success messages after an observation is successfully saved.
     * @return LiveData containing boolean success state
     */
    public LiveData<Boolean> getSaveSuccessLiveData() {
        return saveSuccessLiveData;
    }

    /**
     * Returns LiveData containing loaded observation data for editing.
     * UI can observe this to populate form fields when editing an existing observation.
     * @return LiveData containing the loaded Observation object
     */
    public LiveData<Observation> getObservationLoadedLiveData() {
        return observationLoadedLiveData;
    }

    /**
     * Returns LiveData containing the ID of newly inserted observation.
     * UI can observe this to perform follow-up operations after observation insertion, such as saving associated photos.
     * The ID is emitted immediately after successful insertion.
     * @return LiveData containing the generated observation ID
     */
    public LiveData<Long> getObservationIdLiveData() {
        return observationIdLiveData;
    }

    // Methods

    /**
     * Loads an existing observation for editing by its ID.
     * Fetches the observation data from the repository asynchronously and updates the observationLoadedLiveData when successful. If the observation
     * is not found or an error occurs, updates the errorLiveData.
     * @param observationId The ID of the observation to load
     */
    public void loadObservationForEdit(long observationId) {
        repository.getObservationById(observationId, new ObservationRepository.DataCallback<>() {
            @Override
            public void onSuccess(Observation data) {
                observationLoadedLiveData.setValue(data);
            }

            @Override
            public void onError(String error) {
                errorLiveData.setValue("Error loading observation: " + error);
            }
        });
    }

    /**
     * Inserts a new observation into the database.
     * Sets the saving state to true, then attempts to insert the observation through the repository. On success, emits the generated observation ID via observationIdLiveData (instead of setting saveSuccessLiveData).
     * This allows the Activity to save associated photos using the returned ID.
     * On failure, updates errorLiveData with the error message.
     * The saving state is set to false when the operation completes.
     * @param observation The Observation object to insert
     */
    public void insertObservation(Observation observation) {
        // Indicate save operation has started
        isSavingLiveData.setValue(true);

        repository.insertObservation(observation, new ObservationRepository.DataCallback<>() {
            @Override
            public void onSuccess(Long id) {
                // Save operation completed
                isSavingLiveData.setValue(false);

                if (id > 0) {
                    // Emit the generated ID for photo saving operations
                    // Activity will observe this to save photos with the correct observation ID
                    observationIdLiveData.setValue(id);
                } else {
                    // Invalid ID returned
                    errorLiveData.setValue("Failed to save observation");
                }
            }

            @Override
            public void onError(String error) {
                // Save operation failed
                isSavingLiveData.setValue(false);
                errorLiveData.setValue("Error saving observation: " + error);
            }
        });
    }

    /**
     * Updates an existing observation in the database.
     * Sets the saving state to true, then attempts to update the observation through the repository. On success (rows affected > 0), sets
     saveSuccessLiveData to true. On failure, updates errorLiveData with the error message. The saving state is set to false when
     the operation completes.
     * @param observation The Observation object with updated values (must have valid ID)
     */
    public void updateObservation(Observation observation) {
        // Indicate save operation has started
        isSavingLiveData.setValue(true);

        repository.updateObservation(observation, new ObservationRepository.DataCallback<>() {
            @Override
            public void onSuccess(Integer rows) {
                // Save operation completed
                isSavingLiveData.setValue(false);

                if (rows > 0) {
                    // Successfully updated at least one row
                    saveSuccessLiveData.setValue(true);
                } else {
                    // No rows affected
                    errorLiveData.setValue("Failed to update observation");
                }
            }

            @Override
            public void onError(String error) {
                // Save operation failed
                isSavingLiveData.setValue(false);
                errorLiveData.setValue("Error updating observation: " + error);
            }
        });
    }

    /**
     * Adds a photo to an existing observation.
     * Appends the photo path to the observation's photo list in the database.
     * This method is typically called after an observation has been inserted to attach photos captured or selected by the user.
     * Errors are reported via errorLiveData.
     * @param observationId The ID of the observation to add the photo to
     * @param photoPath The file path of the photo to add
     */
    public void addPhoto(long observationId, String photoPath) {
        repository.addPhoto(observationId, photoPath, new ObservationRepository.DataCallback<>() {
            @Override
            public void onSuccess(Void data) {
                // Photo added successfully - no action needed
            }

            @Override
            public void onError(String error) {
                errorLiveData.setValue("Error saving photo: " + error);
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