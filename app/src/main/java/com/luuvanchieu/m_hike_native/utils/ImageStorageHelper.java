package com.luuvanchieu.m_hike_native.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.net.Uri;
import android.util.Log;

import androidx.exifinterface.media.ExifInterface;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * ImageStorageHelper - Utility class for managing image storage in Internal Storage

 * This helper provides methods for saving, loading, and deleting images associated
 * with observations. Images are stored in the app's internal storage directory for
 * privacy and automatic cleanup when app is uninstalled.

 * Key features:
 * - EXIF rotation handling (fixes camera orientation issues)
 * - Image compression and resizing to save storage space
 * - Unique filename generation to prevent conflicts
 * - Internal storage for security (not accessible by other apps)

 * Storage structure:
 * /data/data/com.luuvanchieu.m_hike_native/files/observations/
 *   └── obs_{hikeId}_{observationId}_{timestamp}.jpg
 *
 * @author Luu Van Chieu
 * @version 2.0 (Fixed EXIF rotation issue)
 * @since 2025-10-28
 */
public class ImageStorageHelper {

    // Constants

    private static final String TAG = "ImageStorageHelper";
    private static final String OBSERVATIONS_DIR = "observations"; //Directory name for observation images
    private static final int MAX_IMAGE_SIZE = 1024; // Max width or height (pixels)
    private static final int JPEG_QUALITY = 85; // JPEG compression quality tu 0 den 100

    // Fields

    private final Context context;

    // Constructor
    public ImageStorageHelper(Context context) {
        this.context = context;
    }

    // Public method save
    public String saveImage(Uri uri, long hikeId, long observationId) {
        try {
            // Load bitmap from Uri
            Bitmap bitmap = loadBitmapFromUri(uri);
            if (bitmap == null) {
                Log.e(TAG, "Failed to load bitmap from Uri");
                return null;
            }

            // Rotate bitmap based on EXIF orientation (fixes camera rotation bug)
            Bitmap rotatedBitmap = rotateImageIfRequired(bitmap, uri);

            // Compress and resize to save storage space
            Bitmap compressed = compressAndResize(rotatedBitmap);

            // Generate unique filename
            String fileName = generateFileName(hikeId, observationId);
            File file = new File(getObservationsDir(), fileName);

            // Save to file
            FileOutputStream fos = new FileOutputStream(file);
            compressed.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, fos);
            fos.flush();
            fos.close();

            // Recycle bitmaps to free memory
            bitmap.recycle();
            if (rotatedBitmap != bitmap) {
                rotatedBitmap.recycle();
            }
            compressed.recycle();

            Log.d(TAG, "Image saved: " + file.getAbsolutePath());

            // Return relative path (stored in database)
            return OBSERVATIONS_DIR + "/" + fileName;

        } catch (Exception e) {
            Log.e(TAG, "Error saving image", e);
            return null;
        }
    }

    // Public method load
    @SuppressWarnings("unused")
    public Bitmap loadBitmap(String relativePath) {
        try {
            File file = getImageFile(relativePath);
            if (!file.exists()) {
                Log.e(TAG, "Image file not found: " + relativePath);
                return null;
            }
            return BitmapFactory.decodeFile(file.getAbsolutePath());
        } catch (Exception e) {
            Log.e(TAG, "Error loading bitmap", e);
            return null;
        }
    }

    // Public method delete

    public boolean deleteImage(String relativePath) {
        try {
            File file = new File(context.getFilesDir(), relativePath);
            if (file.exists()) {
                boolean deleted = file.delete();
                Log.d(TAG, "Image deleted: " + deleted + " - " + relativePath);
                return deleted;
            }
            return false;
        } catch (Exception e) {
            Log.e(TAG, "Error deleting image", e);
            return false;
        }
    }

    // Public method file info
    public File getImageFile(String relativePath) {
        return new File(context.getFilesDir(), relativePath);
    }

    @SuppressWarnings("unused")
    public boolean imageExists(String relativePath) {
        File file = getImageFile(relativePath);
        return file.exists();
    }

    // Private method exif rotation
    private Bitmap rotateImageIfRequired(Bitmap bitmap, Uri imageUri) {
        try (InputStream inputStream = context.getContentResolver().openInputStream(imageUri)) {
            if (inputStream == null) {
                return bitmap;
            }

            ExifInterface exif = new ExifInterface(inputStream);
            int orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL);

            // Calculate rotation angle based on EXIF orientation
            int rotationAngle;
            switch (orientation) {
                case ExifInterface.ORIENTATION_ROTATE_90:
                    rotationAngle = 90;
                    break;
                case ExifInterface.ORIENTATION_ROTATE_180:
                    rotationAngle = 180;
                    break;
                case ExifInterface.ORIENTATION_ROTATE_270:
                    rotationAngle = 270;
                    break;
                case ExifInterface.ORIENTATION_NORMAL:
                default:
                    return bitmap; // No rotation needed
            }

            // Apply rotation using Matrix
            Log.d(TAG, "Rotating image by " + rotationAngle + " degrees");
            Matrix matrix = new Matrix();
            matrix.postRotate(rotationAngle);

            return Bitmap.createBitmap(
                    bitmap, 0, 0,
                    bitmap.getWidth(), bitmap.getHeight(),
                    matrix, true);

        } catch (IOException e) {
            Log.e(TAG, "Error reading EXIF data", e);
            return bitmap;
        }
    }

    // Private method images process
    private Bitmap loadBitmapFromUri(Uri uri) {
        try (InputStream inputStream = context.getContentResolver().openInputStream(uri)) {
            if (inputStream == null) {
                return null;
            }
            return BitmapFactory.decodeStream(inputStream);
        } catch (IOException e) {
            Log.e(TAG, "Error loading bitmap from Uri", e);
            return null;
        }
    }

    private Bitmap compressAndResize(Bitmap original) {
        int width = original.getWidth();
        int height = original.getHeight();

        // Check if resize needed
        if (width <= MAX_IMAGE_SIZE && height <= MAX_IMAGE_SIZE) {
            return original;
        }

        // Calculate scale factor to maintain aspect ratio
        float scale;
        if (width > height) {
            scale = (float) MAX_IMAGE_SIZE / width;
        } else {
            scale = (float) MAX_IMAGE_SIZE / height;
        }

        int newWidth = Math.round(width * scale);
        int newHeight = Math.round(height * scale);

        return Bitmap.createScaledBitmap(original, newWidth, newHeight, true);
    }

    // Private method file management
    private File getObservationsDir() {
        File dir = new File(context.getFilesDir(), OBSERVATIONS_DIR);
        if (!dir.exists()) {
            if (!dir.mkdirs()) {
                Log.e(TAG, "Failed to create observations directory");
            } else {
                Log.d(TAG, "Observations directory created successfully");
            }
        }
        return dir;
    }

    /**
     * Generate unique filename for observation image

     * Format: obs_{hikeId}_{observationId}_{timestamp}.jpg
     * This ensures uniqueness and allows easy identification
     *
     * @param hikeId Parent hike ID
     * @param observationId Parent observation ID
     * @return Generated filename
     */
    private String generateFileName(long hikeId, long observationId) {
        long timestamp = System.currentTimeMillis();
        return "obs_" + hikeId + "_" + observationId + "_" + timestamp + ".jpg";
    }
}