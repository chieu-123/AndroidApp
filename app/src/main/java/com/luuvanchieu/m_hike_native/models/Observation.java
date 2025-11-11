package com.luuvanchieu.m_hike_native.models;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Observation Model Class

 * Represents a single observation made during a hike, including details such as
 * text description, GPS coordinates, time, and associated photos.

 * Observations are linked to specific hikes and can include multiple photos.
 * They are used to document interesting findings, weather conditions, trail
 * conditions, wildlife sightings, etc. during a hike.

 * Features:
 * - GPS coordinates auto-captured at observation time
 * - Multiple photo support (stored in internal storage)
 * - Timestamp tracking
 * - Optional detailed description

 * @author Luu Van Chieu
 * @version 1.0
 * @since 2025-10-30
 */
public class Observation {

    //FIELDS
    private long id; //primary key
    private long hikeId; // Foreign key
    private String observationText; // what was observed (required)
    private String description; // note (optional)
    private String time; //format: dd/MM/yyyy HH:mm:ss
    private double latitude;
    private double longitude;
    private String createdAt;
    private List<String> photoPaths;

    //CONSTRUCTORS

    /**
     * Full constructor with ID
     * Used when loading existing observations from database

     * @param id Unique observation identifier
     * @param hikeId Parent hike ID (foreign key)
     * @param observationText Main observation text (required)
     * @param description Optional additional description
     * @param time Observation timestamp (dd/MM/yyyy HH:mm:ss)
     * @param latitude GPS latitude
     * @param longitude GPS longitude
     * @param createdAt Record creation timestamp
     */
    public Observation(long id, long hikeId, String observationText, String description,
                       String time, double latitude, double longitude, String createdAt) {
        this.id = id;
        this.hikeId = hikeId;
        this.observationText = observationText;
        this.description = description;
        this.time = time;
        this.latitude = latitude;
        this.longitude = longitude;
        this.createdAt = createdAt;
        this.photoPaths = new ArrayList<>();
    }

    public Observation(long hikeId, String observationText, String description,
                       String time, double latitude, double longitude) {
        this.hikeId = hikeId;
        this.observationText = observationText;
        this.description = description;
        this.time = time;
        this.latitude = latitude;
        this.longitude = longitude;
        this.photoPaths = new ArrayList<>();
    }

    // getter and setter

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getHikeId() {
        return hikeId;
    }

    @SuppressWarnings("unused")
    public void setHikeId(long hikeId) {
        this.hikeId = hikeId;
    }

    public String getObservationText() {
        return observationText;
    }

    public void setObservationText(String observationText) {
        this.observationText = observationText;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getTime() {
        return time;
    }

    public void setTime(String time) {
        this.time = time;
    }

    public double getLatitude() {
        return latitude;
    }

    public void setLatitude(double latitude) {
        this.latitude = latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public void setLongitude(double longitude) {
        this.longitude = longitude;
    }

    @SuppressWarnings("unused")
    public String getCreatedAt() {
        return createdAt;
    }

    @SuppressWarnings("unused")
    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public List<String> getPhotoPaths() {
        return photoPaths;
    }

    public void setPhotoPaths(List<String> photoPaths) {
        this.photoPaths = photoPaths;
    }

    // Photo manages
    @SuppressWarnings("unused")
    public void addPhotoPath(String photoPath) {
        if (this.photoPaths == null) {
            this.photoPaths = new ArrayList<>();
        }
        this.photoPaths.add(photoPath);
    }

    public int getPhotoCount() {
        return photoPaths != null ? photoPaths.size() : 0;
    }

    // utility methods
    @Override
    @NonNull
    public String toString() {
        return "Observation{" +
                "id=" + id +
                ", hikeId=" + hikeId +
                ", observationText='" + observationText + '\'' +
                ", time='" + time + '\'' +
                ", photoCount=" + getPhotoCount() +
                '}';
    }
}