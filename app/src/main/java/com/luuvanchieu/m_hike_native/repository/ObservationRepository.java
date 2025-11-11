package com.luuvanchieu.m_hike_native.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.luuvanchieu.m_hike_native.database.ObservationDAO;
import com.luuvanchieu.m_hike_native.models.Observation;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Repository layer for managing Observation data operations.
 * This repository acts as a mediator between the ViewModel and DAO layers, implementing the Repository pattern to provide a clean API for observation
 data access. All database operations are executed asynchronously on a background thread to prevent blocking the UI thread, with results posted
 back to the main thread via callbacks.

 * Key responsibilities:
 - Managing CRUD operations for observations
 - Handling photo attachments for observations
 - Managing asynchronous database operations
 - Thread management for database operations
 - Providing a single source of truth for Observation data

 * @author Luu Van Chieu
 * @version 1.0
 * @since 2025-10-30
 */
public class ObservationRepository {

    /** Data Access Object for Observation database operations */
    private final ObservationDAO observationDAO;

    /** Single-threaded executor for sequential database operations */
    private final ExecutorService executorService;

    /** Handler for posting results back to the main UI thread */
    private final Handler mainHandler;

    /**
     * Callback interface for handling asynchronous data operations.
     * This interface provides two methods to handle the success and failure cases of asynchronous operations. All callbacks are executed on the
     main thread to safely update UI components.
     * @param <T> The type of data returned on success
     */
    public interface DataCallback<T> {
        /**
         * Called when the operation completes successfully.

         * @param data The result data (can be null for void operations)
         */
        void onSuccess(T data);

        /**
         * Called when the operation fails.

         * @param error Error message describing what went wrong
         */
        void onError(String error);
    }

    /**
     * Constructs a new ObservationRepository.
     * Initializes the DAO, executor service for background operations, and main thread handler for callback delivery.
     * @param context The application context for database access
     */
    public ObservationRepository(Context context) {
        observationDAO = new ObservationDAO(context);
        executorService = Executors.newSingleThreadExecutor();
        mainHandler = new Handler(Looper.getMainLooper());
    }

    /**
     * Retrieves a specific observation by its ID asynchronously.
     * Fetches the complete observation record with the specified ID, including all associated photo paths. Useful for displaying
     detailed observation information or loading data for editing.

     * @param id The ID of the observation to retrieve
     * @param callback Callback to receive the Observation object or error message
     */
    public void getObservationById(long id, DataCallback<Observation> callback) {
        executorService.execute(() -> {
            try {
                Observation observation = observationDAO.getObservationById(id);
                mainHandler.post(() -> callback.onSuccess(observation));
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(e.getMessage()));
            }
        });
    }

    /**
     * Inserts a new observation into the database asynchronously.
     * Adds a new observation record to the database and returns the generated ID of the newly created observation. This ID can be used to reference
     the observation in related operations. The observation must be associated with a valid hike ID (foreign key).
     * Photo paths should be included in the Observation object if available.
     * @param observation The Observation object to insert (must have valid hikeId)
     * @param callback Callback to receive the generated observation ID or error message
     */
    public void insertObservation(Observation observation, DataCallback<Long> callback) {
        executorService.execute(() -> {
            try {
                long id = observationDAO.insertObservation(observation);
                // Post the generated ID back to the main thread
                mainHandler.post(() -> callback.onSuccess(id));
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(e.getMessage()));
            }
        });
    }

    /**
     * Updates an existing observation in the database asynchronously.
     * Modifies an existing observation record identified by the observation's ID.
     * Returns the number of rows affected (should be 1 for successful update).
     * All fields of the observation will be updated, including name, time, comments, and photo paths. Ensure the Observation object contains
     the complete updated data.

     * @param observation The Observation object with updated values (must have valid ID)
     * @param callback Callback to receive the number of affected rows or error message
     */
    public void updateObservation(Observation observation, DataCallback<Integer> callback) {
        executorService.execute(() -> {
            try {
                int rows = observationDAO.updateObservation(observation);
                mainHandler.post(() -> callback.onSuccess(rows));
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(e.getMessage()));
            }
        });
    }

    /**
     * Adds a photo to an existing observation asynchronously.
     * Appends a new photo path to the observation's photo list in the database. The photo path should be the file path where the image is stored in the device's internal storage.
     * This method updates the observation's photo_paths column by adding the new path to the existing comma-separated list.
     * @param observationId The ID of the observation to add the photo to
     * @param photoPath The file path of the photo to add
     * @param callback Callback to receive success confirmation or error message
     */
    public void addPhoto(long observationId, String photoPath, DataCallback<Void> callback) {
        executorService.execute(() -> {
            try {
                observationDAO.addPhoto(observationId, photoPath);
                mainHandler.post(() -> callback.onSuccess(null));
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(e.getMessage()));
            }
        });
    }
}