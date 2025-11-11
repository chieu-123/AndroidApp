package com.luuvanchieu.m_hike_native.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.luuvanchieu.m_hike_native.database.HikeDAO;
import com.luuvanchieu.m_hike_native.models.Hike;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Repository layer for managing Hike data operations.
 * This repository acts as a mediator between the ViewModel and DAO layers,
 * implementing the Repository pattern to provide a clean API for data access.
 * All database operations are executed asynchronously on a background thread
 * to prevent blocking the UI thread, with results posted back to the main thread
 * via callbacks.

 * Key responsibilities:
 - Abstracting data source details from the ViewModel
 - Managing asynchronous database operations
 - Providing a single source of truth for Hike data
 - Thread management for database operations

 * @author Luu Van Chieu
 * @version 1.0
 * @since 2025-10-30
 */
public class HikeRepository {

    // Data Access Object for Hike database operations
    private final HikeDAO hikeDAO;

    // Single-threaded executor for sequential database operations
    private final ExecutorService executorService;

    // Handler for posting results back to the main UI thread
    private final Handler mainHandler;

    /**
     * Callback interface for handling asynchronous data operations

     * This interface provides two methods to handle the success and failure
     * cases of asynchronous operations. All callbacks are executed on the
     * main thread to safely update UI components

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
     * Constructs a new HikeRepository.
     * Initializes the DAO, executor service for background operations,
     * and main thread handler for callback delivery.
     * @param context The application context for database access
     */
    public HikeRepository(Context context) {
        hikeDAO = new HikeDAO(context);
        executorService = Executors.newSingleThreadExecutor();
        mainHandler = new Handler(Looper.getMainLooper());
    }

    /**
     * Retrieves all hikes from the database asynchronously.
     * Fetches the complete list of hikes in the background and delivers
     * the result to the main thread via callback. Useful for displaying
     * all hikes in the main list view.
     * @param callback Callback to receive the list of hikes or error message
     */
    public void getAllHikes(DataCallback<List<Hike>> callback) {
        executorService.execute(() -> {
            try {
                List<Hike> hikes = hikeDAO.getAllHikes();

                // Post result to main thread for UI updates
                mainHandler.post(() -> callback.onSuccess(hikes));

            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(e.getMessage()));
            }
        });
    }

    /**
     * Searches for hikes by name asynchronously
     * Performs a case-insensitive search for hikes whose names contain
     * the given query string. Results are returned in the background thread
     * and posted to the main thread via callback
     * @param query The search query (partial name match supported)
     * @param callback Callback to receive matching hikes or error message
     */
    public void searchByName(String query, DataCallback<List<Hike>> callback) {
        executorService.execute(() -> {
            try {
                List<Hike> hikes = hikeDAO.searchByName(query);
                mainHandler.post(() -> callback.onSuccess(hikes));
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(e.getMessage()));
            }
        });
    }

    /**
     * Searches for hikes by location asynchronously
     * Performs a case-insensitive search for hikes whose end location
     * contains the given query string. Useful for finding hikes in a
     * specific area or destination
     * @param query The location search query (partial match supported)
     * @param callback Callback to receive matching hikes or error message
     */
    public void searchByLocation(String query, DataCallback<List<Hike>> callback) {
        executorService.execute(() -> {
            try {
                List<Hike> hikes = hikeDAO.searchByLocation(query);
                mainHandler.post(() -> callback.onSuccess(hikes));
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(e.getMessage()));
            }
        });
    }

    /**
     * Filters hikes by date range asynchronously
     * Returns all hikes that fall within the specified date range (inclusive)
     * Dates should be provided in dd/MM/yyyy format to match the database storage format
     * @param startDate Start date of the range (inclusive, format: dd/MM/yyyy)
     * @param endDate End date of the range (inclusive, format: dd/MM/yyyy)
     * @param callback Callback to receive filtered hikes or error message
     */
    public void filterByDateRange(String startDate, String endDate, DataCallback<List<Hike>> callback) {
        executorService.execute(() -> {
            try {
                List<Hike> hikes = hikeDAO.filterByDateRange(startDate, endDate);
                mainHandler.post(() -> callback.onSuccess(hikes));
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(e.getMessage()));
            }
        });
    }

    /**
     * Filters hikes by length range asynchronously.
     * Returns all hikes whose length falls within the specified range (inclusive). Length is measured in kilometers
     * @param minLength Minimum length in kilometers (inclusive)
     * @param maxLength Maximum length in kilometers (inclusive)
     * @param callback Callback to receive filtered hikes or error message
     */
    public void filterByLengthRange(double minLength, double maxLength, DataCallback<List<Hike>> callback) {
        executorService.execute(() -> {
            try {
                List<Hike> hikes = hikeDAO.filterByLengthRange(minLength, maxLength);
                mainHandler.post(() -> callback.onSuccess(hikes));
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(e.getMessage()));
            }
        });
    }

    /**
     * Inserts a new hike into the database asynchronously
     * Adds a new hike record to the database and returns the generated
     * ID of the newly created hike. This ID can be used to reference the hike in related operations (e.g., adding observations)
     * @param hike The Hike object to insert
     * @param callback Callback to receive the generated hike ID or error message
     */
    public void insertHike(Hike hike, DataCallback<Long> callback) {
        executorService.execute(() -> {
            try {
                long id = hikeDAO.insertHike(hike);
                mainHandler.post(() -> callback.onSuccess(id));
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(e.getMessage()));
            }
        });
    }

    /**
     * Updates an existing hike in the database asynchronously
     * Modifies an existing hike record identified by the hike's ID.
     * Returns the number of rows affected (should be 1 for successful update)
     * @param hike The Hike object with updated values (must have valid ID)
     * @param callback Callback to receive the number of affected rows or error message
     */
    public void updateHike(Hike hike, DataCallback<Integer> callback) {
        executorService.execute(() -> {
            try {
                int rows = hikeDAO.updateHike(hike);
                mainHandler.post(() -> callback.onSuccess(rows));
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(e.getMessage()));
            }
        });
    }

    /**
     * Retrieves a specific hike by its ID asynchronously
     * Fetches the complete hike record with the specified ID.
     * Useful for displaying detailed hike information or loading data for editing
     * @param id The ID of the hike to retrieve
     * @param callback Callback to receive the Hike object or error message
     */
    public void getHikeById(long id, DataCallback<Hike> callback) {
        executorService.execute(() -> {
            try {
                Hike hike = hikeDAO.getHikeById(id);
                mainHandler.post(() -> callback.onSuccess(hike));
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(e.getMessage()));
            }
        });
    }

    /**
     * Clears all hike data from the database asynchronously
     * Deletes all hike records from the database. This is typically used for testing purposes or when the user explicitly requests to reset
     * all data. Use with caution as this operation cannot be undone
     * @param callback Callback to receive success confirmation or error message
     */
    public void clearAllData(DataCallback<Void> callback) {
        executorService.execute(() -> {
            try {
                hikeDAO.clearAllData();
                mainHandler.post(() -> callback.onSuccess(null));
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(e.getMessage()));
            }
        });
    }
}