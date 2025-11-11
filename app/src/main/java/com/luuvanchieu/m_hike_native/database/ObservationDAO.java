package com.luuvanchieu.m_hike_native.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.luuvanchieu.m_hike_native.models.Observation;

import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object (DAO) for Observation entity

 * This class provides CRUD operations for managing observation data and
 * associated photos in the SQLite database. Each observation belongs to a hike
 * and can have multiple photos attached.


 * @author Luu Van Chieu
 * @version 1.0
 * @since 2025-10-30
 */
public class ObservationDAO {

    // Database helper instance for database operations
    private final DatabaseHelper dbHelper;

    /**
     * Constructs a new ObservationDAO instance
     * Initializes the database helper using singleton pattern.

     * @param context Application context
     */
    public ObservationDAO(Context context) {
        dbHelper = DatabaseHelper.getInstance(context);
    }

    /**
     * Inserts a new observation record into the database

     * @param observation The Observation object to be inserted
     * @return The row ID of the newly inserted observation, or -1 if an error occurred
     */
    public long insertObservation(Observation observation) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(DatabaseHelper.OBS_COLUMN_HIKE_ID, observation.getHikeId());
        values.put(DatabaseHelper.OBS_COLUMN_OBSERVATION_TEXT, observation.getObservationText());
        values.put(DatabaseHelper.OBS_COLUMN_DESCRIPTION, observation.getDescription());
        values.put(DatabaseHelper.OBS_COLUMN_TIME, observation.getTime());
        values.put(DatabaseHelper.OBS_COLUMN_LATITUDE, observation.getLatitude());
        values.put(DatabaseHelper.OBS_COLUMN_LONGITUDE, observation.getLongitude());

        long id = db.insert(DatabaseHelper.TABLE_OBSERVATIONS, null, values);
        db.close();

        return id;
    }

    /**
     * Retrieves all observations for a specific hike
     * Automatically loads associated photos for each observation
     * Results are ordered by time in descending order (newest first)

     * @param hikeId The ID of the hike
     * @return List of Observation objects with photos loaded, or empty list if no observations exist
     */
    public List<Observation> getObservationsByHikeId(long hikeId) {
        List<Observation> observations = new ArrayList<>();

        String query = "SELECT * FROM " + DatabaseHelper.TABLE_OBSERVATIONS +
                " WHERE " + DatabaseHelper.OBS_COLUMN_HIKE_ID + " = ?" +
                " ORDER BY " + DatabaseHelper.OBS_COLUMN_TIME + " DESC";

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(hikeId)});

        if (cursor.moveToFirst()) {
            do {
                Observation observation = cursorToObservation(cursor);

                // Load associated photos for this observation
                List<String> photoPaths = getPhotosByObservationId(observation.getId());
                observation.setPhotoPaths(photoPaths);

                observations.add(observation);
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();

        return observations;
    }

    /**
     * Retrieves a specific observation by its ID
     * Automatically loads associated photos for the observation

     * @param id The ID of the observation to retrieve
     * @return The Observation object with photos loaded if found, null otherwise
     */
    public Observation getObservationById(long id) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.query(
                DatabaseHelper.TABLE_OBSERVATIONS,
                null,
                DatabaseHelper.OBS_COLUMN_ID + " = ?",
                new String[]{String.valueOf(id)},
                null, null, null
        );

        Observation observation = null;
        if (cursor.moveToFirst()) {
            observation = cursorToObservation(cursor);

            // Load associated photos
            List<String> photoPaths = getPhotosByObservationId(observation.getId());
            observation.setPhotoPaths(photoPaths);
        }

        cursor.close();
        db.close();

        return observation;
    }

    /**
     * Updates an existing observation in the database
     * The observation to update is identified by its ID
     * Note: This does not update associated photos. Use photo management methods separately

     * @param observation The Observation object containing updated information
     * @return The number of rows affected (1 if successful, 0 if observation not found)
     */
    public int updateObservation(Observation observation) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(DatabaseHelper.OBS_COLUMN_OBSERVATION_TEXT, observation.getObservationText());
        values.put(DatabaseHelper.OBS_COLUMN_DESCRIPTION, observation.getDescription());
        values.put(DatabaseHelper.OBS_COLUMN_TIME, observation.getTime());
        values.put(DatabaseHelper.OBS_COLUMN_LATITUDE, observation.getLatitude());
        values.put(DatabaseHelper.OBS_COLUMN_LONGITUDE, observation.getLongitude());

        int rowsAffected = db.update(
                DatabaseHelper.TABLE_OBSERVATIONS,
                values,
                DatabaseHelper.OBS_COLUMN_ID + " = ?",
                new String[]{String.valueOf(observation.getId())}
        );

        db.close();
        return rowsAffected;
    }

    /**
     * Deletes an observation from the database
     * Due to CASCADE constraint, all associated photos will also be deleted automatically

     * @param id The ID of the observation to delete
     * @return The number of rows deleted (1 if successful, 0 if observation not found)
     */
    public int deleteObservation(long id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        // Photos will be deleted automatically by CASCADE constraint
        int rowsDeleted = db.delete(
                DatabaseHelper.TABLE_OBSERVATIONS,
                DatabaseHelper.OBS_COLUMN_ID + " = ?",
                new String[]{String.valueOf(id)}
        );

        db.close();
        return rowsDeleted;
    }

    // Photo management

    /**
     * Adds a photo to an observation

     * @param observationId The ID of the observation to attach the photo to
     * @param photoPath The file path of the photo
     */
    public void addPhoto(long observationId, String photoPath) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(DatabaseHelper.PHOTO_COLUMN_OBSERVATION_ID, observationId);
        values.put(DatabaseHelper.PHOTO_COLUMN_PHOTO_PATH, photoPath);

        db.insert(DatabaseHelper.TABLE_OBSERVATION_PHOTOS, null, values);
        db.close();
    }

    /**
     * Retrieves all photo paths for a specific observation
     * Results are ordered by creation time in ascending order (oldest first)

     * @param observationId The ID of the observation
     * @return List of photo file paths, or empty list if no photos exist
     */
    public List<String> getPhotosByObservationId(long observationId) {
        List<String> photoPaths = new ArrayList<>();

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.query(
                DatabaseHelper.TABLE_OBSERVATION_PHOTOS,
                new String[]{DatabaseHelper.PHOTO_COLUMN_PHOTO_PATH},
                DatabaseHelper.PHOTO_COLUMN_OBSERVATION_ID + " = ?",
                new String[]{String.valueOf(observationId)},
                null, null,
                DatabaseHelper.PHOTO_COLUMN_CREATED_AT + " ASC"
        );

        if (cursor.moveToFirst()) {
            do {
                String path = cursor.getString(cursor.getColumnIndexOrThrow(
                        DatabaseHelper.PHOTO_COLUMN_PHOTO_PATH));
                photoPaths.add(path);
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();

        return photoPaths;
    }

    /**
     * Deletes a specific photo from an observation
     * Both observationId and photoPath must match for deletion

     * @param observationId The ID of the observation
     * @param photoPath The file path of the photo to delete
     * @return The number of rows deleted (1 if successful, 0 if photo not found)
     */
    @SuppressWarnings("unused")
    public int deletePhoto(long observationId, String photoPath) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        int rowsDeleted = db.delete(
                DatabaseHelper.TABLE_OBSERVATION_PHOTOS,
                DatabaseHelper.PHOTO_COLUMN_OBSERVATION_ID + " = ? AND " +
                        DatabaseHelper.PHOTO_COLUMN_PHOTO_PATH + " = ?",
                new String[]{String.valueOf(observationId), photoPath}
        );

        db.close();
        return rowsDeleted;
    }

    /**
     * Deletes all photos associated with an observation

     * @param observationId The ID of the observation
     * @return The number of photos deleted
     */
    @SuppressWarnings("unused")
    public int deleteAllPhotos(long observationId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        int rowsDeleted = db.delete(
                DatabaseHelper.TABLE_OBSERVATION_PHOTOS,
                DatabaseHelper.PHOTO_COLUMN_OBSERVATION_ID + " = ?",
                new String[]{String.valueOf(observationId)}
        );

        db.close();
        return rowsDeleted;
    }

    /**
     * Counts the number of photos associated with an observation

     * @param observationId The ID of the observation
     * @return The number of photos
     */
    @SuppressWarnings("unused")
    public int getPhotoCount(long observationId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT COUNT(*) FROM " + DatabaseHelper.TABLE_OBSERVATION_PHOTOS +
                        " WHERE " + DatabaseHelper.PHOTO_COLUMN_OBSERVATION_ID + " = ?",
                new String[]{String.valueOf(observationId)}
        );

        int count = 0;
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }

        cursor.close();
        db.close();

        return count;
    }

    /**
     * Helper method to convert a database Cursor to an Observation object
     * Maps all columns from the cursor to the corresponding Observation fields
     * Note: Photos are not loaded by this method; use getPhotosByObservationId() separately

     * @param cursor The Cursor positioned at a valid row
     * @return A new Observation object populated with data from the cursor
     * @throws IllegalArgumentException if a column is not found in the cursor
     */
    private Observation cursorToObservation(Cursor cursor) {
        return new Observation(
                cursor.getLong(cursor.getColumnIndexOrThrow(DatabaseHelper.OBS_COLUMN_ID)),
                cursor.getLong(cursor.getColumnIndexOrThrow(DatabaseHelper.OBS_COLUMN_HIKE_ID)),
                cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.OBS_COLUMN_OBSERVATION_TEXT)),
                cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.OBS_COLUMN_DESCRIPTION)),
                cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.OBS_COLUMN_TIME)),
                cursor.getDouble(cursor.getColumnIndexOrThrow(DatabaseHelper.OBS_COLUMN_LATITUDE)),
                cursor.getDouble(cursor.getColumnIndexOrThrow(DatabaseHelper.OBS_COLUMN_LONGITUDE)),
                cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.OBS_COLUMN_CREATED_AT))
        );
    }
}