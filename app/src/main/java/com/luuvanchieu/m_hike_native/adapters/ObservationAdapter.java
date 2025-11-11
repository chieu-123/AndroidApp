package com.luuvanchieu.m_hike_native.adapters;

import android.content.Context;
import android.graphics.Bitmap;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.luuvanchieu.m_hike_native.R;
import com.luuvanchieu.m_hike_native.models.Observation;
import com.luuvanchieu.m_hike_native.utils.ImageStorageHelper;

import java.util.List;
import java.util.Locale;

/**
 * RecyclerView Adapter for displaying observations in a list

 - Time and location information
 - Observation text and optional description
 - Associated photos in a horizontally scrollable view
 - Edit and delete action buttons

 * Each observation item is clickable for viewing details, and includes
 * inline editing and deletion capabilities through action buttons

 * @author Luu Van Chieu
 * @version 1.0
 * @since 2025-10-30
 */
public class ObservationAdapter extends RecyclerView.Adapter<ObservationAdapter.ObservationViewHolder> {
    private final Context context;
    private final List<Observation> observations;
    private final OnObservationActionListener listener;
    private final ImageStorageHelper imageStorageHelper;

    /**
     * Interface for handling observation-related user actions.
     * Implement this interface to respond to edit, delete, and click events.
     */
    public interface OnObservationActionListener {
        /**
         * Call when the edit button is click
         * @param observation The observation to edit
         */
        void onEditObservation(Observation observation);

        /**
         * Call when the delete button is click
         * @param observation The observation to delete
         * @param position The position of the observation in the list
         */
        void onDeleteObservation(Observation observation, int position);
        /**
         * Call when an observation item is click
         * @param observation The clicked observation
         */
        void onObservationClick(Observation observation);
    }

    /**
     * Constructs a new ObservationAdapter.

     * @param context The application context
     * @param observations The list of observations to display
     * @param listener The listener for observation action callbacks
     */
    public ObservationAdapter(Context context, List<Observation> observations, OnObservationActionListener listener) {
        this.context = context;
        this.observations = observations;
        this.listener = listener;
        this.imageStorageHelper = new ImageStorageHelper(context);
    }

    /**
     * Creates a new ViewHolder for observation items

     * @param parent The parent ViewGroup
     * @param viewType The type of view (unused in this adapter)
     * @return A new ObservationViewHolder instance
     */
    @NonNull
    @Override
    public ObservationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_observation, parent, false);
        return new ObservationViewHolder(view);
    }

    /**
     * Binds observation data to the ViewHolder at the specified position

     * @param holder The ViewHolder to bind data to
     * @param position The position in the adapter
     */
    @Override
    public void onBindViewHolder(@NonNull ObservationViewHolder holder, int position) {
        Observation observation = observations.get(position);
        holder.bind(observation);
    }

    /**
     * Returns the total number of observations in the adapter

     * @return The observation count
     */
    @Override
    public int getItemCount() {
        return observations.size();
    }

    /**
     * Updates the adapter with a new list of observations
     * Efficiently notifies the adapter of range changes for smooth animations

     * @param newObservations The new list of observations
     */
    public void updateData(List<Observation> newObservations) {
        int oldSize = observations.size();
        observations.clear();
        notifyItemRangeRemoved(0, oldSize);

        observations.addAll(newObservations);
        notifyItemRangeInserted(0, newObservations.size());
    }

    /**
     * Removes an observation at the specified position.

     * @param position The position of the observation to remove
     */
    public void removeObservation(int position) {
        if (position >= 0 && position < observations.size()) {
            observations.remove(position);
            notifyItemRemoved(position);
        }
    }

    /**
     * ViewHolder for displaying individual observation items.
     * Handles the display of observation details including time, text, description,
     * location coordinates, and associated photos. Also manages edit and delete actions.
     */
    public class ObservationViewHolder extends RecyclerView.ViewHolder {
        TextView tvObservationTime;
        TextView tvObservationText;
        TextView tvObservationDescription;
        TextView tvObservationLocation;
        ImageButton btnEditObservation;
        ImageButton btnDeleteObservation;
        HorizontalScrollView photoScrollView;
        LinearLayout photoContainer;

        /**
         * Constructs a new ObservationViewHolder
         * Initializes all view references from the item layout

         * @param itemView The view for this ViewHolder
         */
        ObservationViewHolder(@NonNull View itemView) {
            super(itemView);

            tvObservationTime = itemView.findViewById(R.id.tvObservationTime);
            tvObservationText = itemView.findViewById(R.id.tvObservationText);
            tvObservationDescription = itemView.findViewById(R.id.tvObservationDescription);
            tvObservationLocation = itemView.findViewById(R.id.tvObservationLocation);
            btnEditObservation = itemView.findViewById(R.id.btnEditObservation);
            btnDeleteObservation = itemView.findViewById(R.id.btnDeleteObservation);
            photoScrollView = itemView.findViewById(R.id.photoScrollView);
            photoContainer = itemView.findViewById(R.id.photoContainer);
        }

        /**
         * Binds observation data to the views
         * Sets up all text fields, loads photos if available, and configures
         * click listeners for the item and action buttons
         * @param observation The Observation object to display
         */
        void bind(Observation observation) {
            // Set time
            tvObservationTime.setText(observation.getTime());

            // Set observation text
            tvObservationText.setText(observation.getObservationText());

            // Set description
            String description = observation.getDescription();
            if (description != null && !description.trim().isEmpty()) {
                tvObservationDescription.setText(description);
                tvObservationDescription.setVisibility(View.VISIBLE);
            } else {
                tvObservationDescription.setVisibility(View.GONE);
            }

            // Set location (format: latitude, longitude with 6 decimal places)
            String location = String.format(Locale.getDefault(), "%.6f, %.6f",
                    observation.getLatitude(), observation.getLongitude());
            tvObservationLocation.setText(location);

            // Load photos if available
            List<String> photoPaths = observation.getPhotoPaths();
            if (photoPaths != null && !photoPaths.isEmpty()) {
                photoScrollView.setVisibility(View.VISIBLE);
                loadPhotos(photoPaths);
            } else {
                photoScrollView.setVisibility(View.GONE);
            }

            // Set up click listener for the entire item
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onObservationClick(observation);
                }
            });

            // Set up edit button click listener
            btnEditObservation.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onEditObservation(observation);
                }
            });

            // Set up delete button click listener
            btnDeleteObservation.setOnClickListener(v -> {
                if (listener != null) {
                    int pos = getBindingAdapterPosition();
                    // Check for valid position to avoid crashes during animations
                    if (pos != RecyclerView.NO_POSITION) {
                        listener.onDeleteObservation(observation, pos);
                    }
                }
            });
        }

        /**
         * Loads and displays photos in a horizontal scrollable container.

         * Creates ImageView instances for each photo path, loads the bitmap,
         * and adds them to the photo container. Each photo is displayed as a
         * 100dp x 100dp thumbnail with center-crop scaling.
         * @param photoPaths List of file paths to the photos
         */
        private void loadPhotos(List<String> photoPaths) {
            // Clear any existing views
            photoContainer.removeAllViews();

            for (String path : photoPaths) {
                ImageView imageView = new ImageView(context);

                // Set layout params: 100dp x 100dp with 8dp right margin
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        dpToPx(100), dpToPx(100));
                params.setMargins(0, 0, dpToPx(8), 0);
                imageView.setLayoutParams(params);

                // Use CENTER_CROP to fill the ImageView without distortion
                imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);

                // Load bitmap from file path
                Bitmap bitmap = imageStorageHelper.loadBitmap(path);
                if (bitmap != null) {
                    imageView.setImageBitmap(bitmap);
                } else {
                    // Use placeholder if image loading fails
                    imageView.setImageResource(R.drawable.placeholder_hike);
                }
                photoContainer.addView(imageView);
            }
        }

        /**
         * Converts density-independent pixels (dp) to actual pixels (px)
         * Uses the device's display density for accurate conversion.

         * @param dp The value in dp to convert
         * @return The equivalent value in pixels
         */
        private int dpToPx(int dp) {
            float density = context.getResources().getDisplayMetrics().density;
            return Math.round(dp * density);
        }
    }
}