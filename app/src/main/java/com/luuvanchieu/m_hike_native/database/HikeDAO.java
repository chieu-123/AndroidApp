package com.luuvanchieu.m_hike_native.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.luuvanchieu.m_hike_native.models.Hike;

import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object (DAO) for Hike entity

 * This class provides CRUD operations and query methods for managing hiking trip data in the SQLite database. It follows the DAO pattern to separate database access logic from business logic.

 * @author Luu Van Chieu
 * @version 1.0
 * @since 2025-10-30
 */
public class HikeDAO {
    // database helper instance for database operations
    private final DatabaseHelper dbHelper;
    
    /**
     * Constructs a new HikeDAO instance.
     * Initializes the database helper using singleton pattern.

     * @param context Application context
     */
    public HikeDAO(Context context) {
        dbHelper = DatabaseHelper.getInstance(context);
    }

    /** CREATE
     * Inserts a new hike record into the database.

     * @param hike The Hike object to be inserted
     * @return The row ID of the newly inserted hike, or -1 if an error occurred
     */

    public long insertHike(Hike hike) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        // prepare values for insertion
        ContentValues values = new ContentValues();
        values.put(DatabaseHelper.COLUMN_NAME, hike.getName());
        values.put(DatabaseHelper.COLUMN_START_LOCATION, hike.getStartLocation());
        values.put(DatabaseHelper.COLUMN_END_LOCATION, hike.getEndLocation());
        values.put(DatabaseHelper.COLUMN_START_LAT, hike.getStartLat());
        values.put(DatabaseHelper.COLUMN_START_LNG, hike.getStartLng());
        values.put(DatabaseHelper.COLUMN_END_LAT, hike.getEndLat());
        values.put(DatabaseHelper.COLUMN_END_LNG, hike.getEndLng());
        values.put(DatabaseHelper.COLUMN_LENGTH, hike.getLength());
        values.put(DatabaseHelper.COLUMN_DATE, hike.getDate());
        values.put(DatabaseHelper.COLUMN_PARKING, hike.isParking() ? 1 : 0);
        values.put(DatabaseHelper.COLUMN_PARKING_FEE, hike.getParkingFee());
        values.put(DatabaseHelper.COLUMN_DIFFICULTY, hike.getDifficulty());
        values.put(DatabaseHelper.COLUMN_DURATION, hike.getDuration());
        values.put(DatabaseHelper.COLUMN_STATUS, hike.getStatus());
        values.put(DatabaseHelper.COLUMN_DESCRIPTION, hike.getDescription());

        long id = db.insert(DatabaseHelper.TABLE_HIKES, null, values);
        db.close();

        return id;
    }

    /** READ
     * Retrieves all hikes from the database.
     * Results are ordered by creation date in descending order (newest first).

     * @return List of all Hike objects, or empty list if no hikes exist
     */

    public List<Hike> getAllHikes() {
        List<Hike> hikes = new ArrayList<>();

        // query to get all hikes sorted by creation date (newest first)
        String query = "SELECT * FROM " + DatabaseHelper.TABLE_HIKES +
                " ORDER BY " + DatabaseHelper.COLUMN_CREATED_AT + " DESC";

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery(query, null);
        // iterate through all rows and convert to Hike objects
        if (cursor.moveToFirst()) {
            do {
                Hike hike = cursorToHike(cursor);
                hikes.add(hike);
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();

        return hikes;
    }

    /** READ
     * Retrieves a specific hike by its ID.
     * @param id The ID of the hike to retrieve
     * @return The Hike object if found, null otherwise
     */
    public Hike getHikeById(long id) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.query(
                DatabaseHelper.TABLE_HIKES,
                null,
                DatabaseHelper.COLUMN_ID + " = ?",
                new String[]{String.valueOf(id)},
                null, null, null
        );

        Hike hike = null;
        if (cursor.moveToFirst()) {
            hike = cursorToHike(cursor);
        }

        db.close();
        return hike;
    }

    /** Update
     * Updates an existing hike in the database.
     * The hike to update is identified by its ID.

     * @param hike The Hike object containing updated information
     * @return The number of rows affected (1 if successful, 0 if hike not found)
     */
    public int updateHike(Hike hike) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(DatabaseHelper.COLUMN_NAME, hike.getName());
        values.put(DatabaseHelper.COLUMN_START_LOCATION, hike.getStartLocation());
        values.put(DatabaseHelper.COLUMN_END_LOCATION, hike.getEndLocation());
        values.put(DatabaseHelper.COLUMN_START_LAT, hike.getStartLat());
        values.put(DatabaseHelper.COLUMN_START_LNG, hike.getStartLng());
        values.put(DatabaseHelper.COLUMN_END_LAT, hike.getEndLat());
        values.put(DatabaseHelper.COLUMN_END_LNG, hike.getEndLng());
        values.put(DatabaseHelper.COLUMN_LENGTH, hike.getLength());
        values.put(DatabaseHelper.COLUMN_DATE, hike.getDate());
        values.put(DatabaseHelper.COLUMN_PARKING, hike.isParking() ? 1 : 0);
        values.put(DatabaseHelper.COLUMN_PARKING_FEE, hike.getParkingFee());
        values.put(DatabaseHelper.COLUMN_DIFFICULTY, hike.getDifficulty());
        values.put(DatabaseHelper.COLUMN_DURATION, hike.getDuration());
        values.put(DatabaseHelper.COLUMN_STATUS, hike.getStatus());
        values.put(DatabaseHelper.COLUMN_DESCRIPTION, hike.getDescription());

        int rowsAffected = db.update(
                DatabaseHelper.TABLE_HIKES,
                values,
                DatabaseHelper.COLUMN_ID + " = ?",
                new String[]{String.valueOf(hike.getId())}
        );

        db.close();
        return rowsAffected;
    }

    /**
     * Deletes a hike from the database.
     * Due to CASCADE constraint, all related observations and photos will also be deleted.

     * @param id The ID of the hike to delete
     * @return The number of rows deleted (1 if successful, 0 if hike not found)
     */
    public int deleteHike(long id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        int rowsDeleted = db.delete(
                DatabaseHelper.TABLE_HIKES,
                DatabaseHelper.COLUMN_ID + " = ?",
                new String[]{String.valueOf(id)}
        );

        db.close();
        return rowsDeleted;
    }

    /**
     * SEARCH by name
     * @param query The search query string
     * @return List of matching Hike objects ordered by creation date (newest first)
     */
    public List<Hike> searchByName(String query) {
        List<Hike> hikes = new ArrayList<>();

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String selection = DatabaseHelper.COLUMN_NAME + " LIKE ?";
        String[] selectionArgs = {"%" + query + "%"};

        Cursor cursor = db.query(
                DatabaseHelper.TABLE_HIKES,
                null,
                selection,
                selectionArgs,
                null, null,
                DatabaseHelper.COLUMN_CREATED_AT + " DESC"
        );

        if (cursor.moveToFirst()) {
            do {
                Hike hike = cursorToHike(cursor);
                hikes.add(hike);
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();

        return hikes;
    }

    /**
     * SEARCH by location (start or end location)
     * @param query The location search query string
     * @return List of matching Hike objects ordered by creation date (newest first)
     */
    public List<Hike> searchByLocation(String query) {
        List<Hike> hikes = new ArrayList<>();

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String selection = DatabaseHelper.COLUMN_START_LOCATION + " LIKE ? OR " +
                DatabaseHelper.COLUMN_END_LOCATION + " LIKE ?";
        String[] selectionArgs = {"%" + query + "%", "%" + query + "%"};

        Cursor cursor = db.query(
                DatabaseHelper.TABLE_HIKES,
                null,
                selection,
                selectionArgs,
                null, null,
                DatabaseHelper.COLUMN_CREATED_AT + " DESC"
        );

        if (cursor.moveToFirst()) {
            do {
                Hike hike = cursorToHike(cursor);
                hikes.add(hike);
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();

        return hikes;
    }

    /**
     * FILTER - Filter theo date range
     * @param startDate The start date of the range (format: yyyy-MM-dd)
     * @param endDate The end date of the range (format: yyyy-MM-dd)
     * @return List of Hike objects within the date range, ordered by date (newest first)
     */
    public List<Hike> filterByDateRange(String startDate, String endDate) {
        List<Hike> hikes = new ArrayList<>();

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String selection = DatabaseHelper.COLUMN_DATE + " BETWEEN ? AND ?";
        String[] selectionArgs = {startDate, endDate};

        Cursor cursor = db.query(
                DatabaseHelper.TABLE_HIKES,
                null,
                selection,
                selectionArgs,
                null, null,
                DatabaseHelper.COLUMN_DATE + " DESC"
        );

        if (cursor.moveToFirst()) {
            do {
                Hike hike = cursorToHike(cursor);
                hikes.add(hike);
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();

        return hikes;
    }

    /**
     * FILTER - Filter theo length range
     * @param minLength Minimum hike length in kilometers
     * @param maxLength Maximum hike length in kilometers
     * @return List of Hike objects within the length range, ordered by length (shortest first)
     */
    public List<Hike> filterByLengthRange(double minLength, double maxLength) {
        List<Hike> hikes = new ArrayList<>();

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String selection = DatabaseHelper.COLUMN_LENGTH + " BETWEEN ? AND ?";
        String[] selectionArgs = {String.valueOf(minLength), String.valueOf(maxLength)};

        Cursor cursor = db.query(
                DatabaseHelper.TABLE_HIKES,
                null,
                selection,
                selectionArgs,
                null, null,
                DatabaseHelper.COLUMN_LENGTH + " ASC"
        );

        if (cursor.moveToFirst()) {
            do {
                Hike hike = cursorToHike(cursor);
                hikes.add(hike);
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();

        return hikes;
    }

    /**
     *  Deletes all data from the database
     * @see DatabaseHelper#clearAllData()
     */
    public void clearAllData() {
        dbHelper.clearAllData();
    }

    /**
     * Helper: Convert Cursor to Hike object
     */
    private Hike cursorToHike(Cursor cursor) {
        return new Hike(
                cursor.getLong(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_ID)),
                cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_NAME)),
                cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_START_LOCATION)),
                cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_END_LOCATION)),
                cursor.getDouble(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_START_LAT)),
                cursor.getDouble(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_START_LNG)),
                cursor.getDouble(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_END_LAT)),
                cursor.getDouble(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_END_LNG)),
                cursor.getDouble(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_LENGTH)),
                cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_DATE)),
                cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_PARKING)) == 1,
                cursor.getDouble(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_PARKING_FEE)),
                cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_DIFFICULTY)),
                cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_DURATION)),
                cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_STATUS)),
                cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_DESCRIPTION)),
                cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_CREATED_AT))
        );
    }
}