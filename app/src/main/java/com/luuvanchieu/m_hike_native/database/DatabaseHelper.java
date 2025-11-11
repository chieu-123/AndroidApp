package com.luuvanchieu.m_hike_native.database;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * DatabaseHelper class manages SQLite database for M-Hike application

 * This class extends SQLiteOpenHelper and provides functionality for:
 - Creating and managing database
 - Defining table structures (Hikes, Observations, Observation Photos)
 - Handling version upgrades
 - Ensuring foreign key constraints

 * @author Luu Van Chieu
 * @version 2.0
 * @since 2025-10-30
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    // Database Configuration
    private static final String DATABASE_NAME = "m_hike.db"; // Data base file name
    private static final int DATABASE_VERSION = 2; // Version 2

    // Hikes table constants
    public static final String TABLE_HIKES = "hikes"; //Table name for storing hiking information

    // Columns
    public static final String COLUMN_ID = "id"; // Primary key , auto-increment
    public static final String COLUMN_NAME = "name"; // Hike name column
    public static final String COLUMN_START_LOCATION = "start_location"; // start location column
    public static final String COLUMN_END_LOCATION = "end_location"; // end location column
    public static final String COLUMN_START_LAT = "start_lat"; // start point latitude column
    public static final String COLUMN_START_LNG = "start_lng"; // starting point longitude column
    public static final String COLUMN_END_LAT = "end_lat"; // end point latitude column
    public static final String COLUMN_END_LNG = "end_lng"; // end point longitude column
    public static final String COLUMN_LENGTH = "length"; // distance length column (kms
    public static final String COLUMN_DATE = "date"; // hike date column
    public static final String COLUMN_PARKING = "parking"; // parking column (0 = no, 1 = yes)
    public static final String COLUMN_PARKING_FEE = "parking_fee"; // parking fee column (dollar)
    public static final String COLUMN_DIFFICULTY = "difficulty"; // difficulty column (easy, medium, hard)
    public static final String COLUMN_DURATION = "duration"; // estimated duration column
    public static final String COLUMN_STATUS = "status"; // Hike status column (not start / started /completed)
    public static final String COLUMN_DESCRIPTION = "description"; // description column
    public static final String COLUMN_CREATED_AT = "created_at"; // record creation timestamp column

    /**
     * SQL statement to create the Hikes table
     * This table stores general information about hiking trips
     */
    private static final String CREATE_TABLE_HIKES =
            "CREATE TABLE " + TABLE_HIKES + " (" +
                    COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COLUMN_NAME + " TEXT NOT NULL, " +
                    COLUMN_START_LOCATION + " TEXT, " +
                    COLUMN_END_LOCATION + " TEXT, " +
                    COLUMN_START_LAT + " REAL, " +
                    COLUMN_START_LNG + " REAL, " +
                    COLUMN_END_LAT + " REAL, " +
                    COLUMN_END_LNG + " REAL, " +
                    COLUMN_LENGTH + " REAL, " +
                    COLUMN_DATE + " TEXT, " +
                    COLUMN_PARKING + " INTEGER, " +
                    COLUMN_PARKING_FEE + " REAL, " +
                    COLUMN_DIFFICULTY + " TEXT, " +
                    COLUMN_DURATION + " TEXT, " +
                    COLUMN_STATUS + " TEXT, " +
                    COLUMN_DESCRIPTION + " TEXT, " +
                    COLUMN_CREATED_AT + " DATETIME DEFAULT CURRENT_TIMESTAMP" +
                    ")";

    // Observation table constants
    public static final String TABLE_OBSERVATIONS = "observations";

    // Observation Table Columns
    public static final String OBS_COLUMN_ID = "id"; // primary key column for observations table
    public static final String OBS_COLUMN_HIKE_ID = "hike_id"; // Foreign key referencing hikes table
    public static final String OBS_COLUMN_OBSERVATION_TEXT = "observation_text"; // observation content column (required)
    public static final String OBS_COLUMN_DESCRIPTION = "description"; // description column for observation
    public static final String OBS_COLUMN_TIME = "time"; // observation timestamp column (required)
    public static final String OBS_COLUMN_LATITUDE = "latitude"; // observation location latitude column (required)
    public static final String OBS_COLUMN_LONGITUDE = "longitude"; // observation location longitude column (required)
    public static final String OBS_COLUMN_CREATED_AT = "created_at"; // record creation timestamp column

    /**
     * SQL statement to create the Observations table
     * This table stores observations and notes made during hiking trips
     * Has many-to-one relationship with Hikes table (one hike has many observations)
     */
    private static final String CREATE_TABLE_OBSERVATIONS =
            "CREATE TABLE " + TABLE_OBSERVATIONS + " (" +
                    OBS_COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    OBS_COLUMN_HIKE_ID + " INTEGER NOT NULL, " +
                    OBS_COLUMN_OBSERVATION_TEXT + " TEXT NOT NULL, " +
                    OBS_COLUMN_DESCRIPTION + " TEXT, " +
                    OBS_COLUMN_TIME + " TEXT NOT NULL, " +
                    OBS_COLUMN_LATITUDE + " REAL NOT NULL, " +
                    OBS_COLUMN_LONGITUDE + " REAL NOT NULL, " +
                    OBS_COLUMN_CREATED_AT + " DATETIME DEFAULT CURRENT_TIMESTAMP, " +
                    "FOREIGN KEY(" + OBS_COLUMN_HIKE_ID + ") REFERENCES " +
                    TABLE_HIKES + "(" + COLUMN_ID + ") ON DELETE CASCADE" +
                    ")";

    // Observation photos table constants
    public static final String TABLE_OBSERVATION_PHOTOS = "observation_photos";

    // // Photo Table Columns
    public static final String PHOTO_COLUMN_ID = "id"; // primary key column for observation_photos table
    public static final String PHOTO_COLUMN_OBSERVATION_ID = "observation_id"; // foreign key referencing observations table
    public static final String PHOTO_COLUMN_PHOTO_PATH = "photo_path"; // photo file path column (required)
    public static final String PHOTO_COLUMN_CREATED_AT = "created_at"; // record creation timestamp column

    /**
     * SQL statement to create the Observation Photos table
     * This table stores file paths of photos attached to each observation
     * Has many-to-one relationship with Observations table (one observation has many photos)
     */
    private static final String CREATE_TABLE_OBSERVATION_PHOTOS =
            "CREATE TABLE " + TABLE_OBSERVATION_PHOTOS + " (" +
                    PHOTO_COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    PHOTO_COLUMN_OBSERVATION_ID + " INTEGER NOT NULL, " +
                    PHOTO_COLUMN_PHOTO_PATH + " TEXT NOT NULL, " +
                    PHOTO_COLUMN_CREATED_AT + " DATETIME DEFAULT CURRENT_TIMESTAMP, " +
                    "FOREIGN KEY(" + PHOTO_COLUMN_OBSERVATION_ID + ") REFERENCES " +
                    TABLE_OBSERVATIONS + "(" + OBS_COLUMN_ID + ") ON DELETE CASCADE" +
                    ")";

    // Singleton instance
    private static DatabaseHelper instance;

    /**
     * Returns the singleton instance of DatabaseHelper
     * This thread-safe method ensures only one instance is created
     */
    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }
    // Private constructor to implement Singleton pattern
    // Prevents direct instantiation from outside the class
    private DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    /**
     * Called when the database is created for the first time
     * Creates all necessary tables for the application
     */
    @Override
    public void onCreate(SQLiteDatabase db) {
        // Create all tables
        db.execSQL(CREATE_TABLE_HIKES);
        db.execSQL(CREATE_TABLE_OBSERVATIONS);
        db.execSQL(CREATE_TABLE_OBSERVATION_PHOTOS);
    }

    /**
     * Called when the database needs to be upgraded to a new version
     * Handles migration from old version to new version
     */
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            // Add new tables for version 2
            db.execSQL(CREATE_TABLE_OBSERVATIONS);
            db.execSQL(CREATE_TABLE_OBSERVATION_PHOTOS);
        }
    }

    /**
     * Called when the database is opened
     * Enables foreign key constraints to ensure data integrity
     */
    @Override
    public void onOpen(SQLiteDatabase db) {
        super.onOpen(db);
        // Enable foreign key constraints
        if (!db.isReadOnly()) {
            db.execSQL("PRAGMA foreign_keys=ON;");
        }
    }

    /**
     * Clears all data from the database (Reset database)
     * Note: This method deletes all records but preserves table structures
     * Deletion order is from child tables to parent tables to avoid foreign key constraint errors
     */
    public void clearAllData() {
        SQLiteDatabase db = this.getWritableDatabase();
        db.execSQL("DELETE FROM " + TABLE_OBSERVATION_PHOTOS);
        db.execSQL("DELETE FROM " + TABLE_OBSERVATIONS);
        db.execSQL("DELETE FROM " + TABLE_HIKES);
        db.close();
    }
}