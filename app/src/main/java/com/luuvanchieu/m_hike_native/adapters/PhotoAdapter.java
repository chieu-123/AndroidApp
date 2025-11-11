package com.luuvanchieu.m_hike_native.adapters;

import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.luuvanchieu.m_hike_native.R;
import com.luuvanchieu.m_hike_native.utils.ImageStorageHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView Adapter for displaying and managing photos in observation screens
 - Displaying photos in a grid layout
 - Adding new photos (up to maximum limit)
 - Removing individual photos
 - Handling both temporary URIs (new photos) and saved file paths (existing photos)
 - Interactive photo viewing

 * The adapter uses two view types: an "Add Photo" button and photo items
 * The "Add Photo" button appears as the first item when the maximum number
 * of photos hasn't been reached

 * @author Luu Van Chieu
 * @version 1.0
 * @since 2025-10-30
 */
public class PhotoAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int VIEW_TYPE_ADD = 0;
    private static final int VIEW_TYPE_PHOTO = 1;
    private static final int MAX_PHOTOS = 10;
    private final Context context;
    private final List<PhotoItem> photoItems;
    private final OnPhotoActionListener listener;
    private final ImageStorageHelper imageStorageHelper;

    /**
     * Interface for handling photo-related user actions
     * Implement this interface to respond to add, remove, and click events
     */
    public interface OnPhotoActionListener {
        /**
         * Called when the "Add Photo" button is clicked
         */
        void onAddPhotoClick();

        /**
         * Called when the remove button on a photo is clicked

         * @param position The position of the photo to remove
         */
        void onRemovePhoto(int position);

        /**
         * Called when a photo is clicked (for viewing full-size)

         * @param item The PhotoItem that was clicked
         * @param position The position of the clicked photo
         */
        void onPhotoClick(PhotoItem item, int position);
    }

    /**
     * Constructs a new PhotoAdapter

     * @param context The application context
     * @param listener The listener for photo action callbacks
     */
    public PhotoAdapter(Context context, OnPhotoActionListener listener) {
        this.context = context;
        this.photoItems = new ArrayList<>();
        this.listener = listener;
        this.imageStorageHelper = new ImageStorageHelper(context);
    }

    /**
     * Determines the view type for the item at the given position
     * The first position shows the "Add Photo" button if the maximum
     * number of photos hasn't been reached

     * @param position The position of the item
     * @return VIEW_TYPE_ADD for the add button, VIEW_TYPE_PHOTO for photo items
     */
    @Override
    public int getItemViewType(int position) {
        // First item is always "Add Photo" button if not at max capacity
        if (position == 0 && photoItems.size() < MAX_PHOTOS) {
            return VIEW_TYPE_ADD;
        }
        return VIEW_TYPE_PHOTO;
    }

    /**
     * Creates a new ViewHolder for the specified view type

     * @param parent The parent ViewGroup
     * @param viewType The type of view (ADD or PHOTO)
     * @return A new ViewHolder instance
     */
    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == VIEW_TYPE_ADD) {
            View view = LayoutInflater.from(context).inflate(R.layout.item_photo_add, parent, false);
            return new AddPhotoViewHolder(view);
        } else {
            View view = LayoutInflater.from(context).inflate(R.layout.item_photo, parent, false);
            return new PhotoViewHolder(view);
        }
    }

    /**
     * Binds data to the ViewHolder at the specified position
     * Adjusts position index to account for the "Add Photo" button when present

     * @param holder The ViewHolder to bind data to
     * @param position The position in the adapter
     */
    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder instanceof AddPhotoViewHolder) {
            ((AddPhotoViewHolder) holder).bind();
        } else if (holder instanceof PhotoViewHolder) {
            // Adjust position for photo items (skip "Add" button if present)
            int photoPosition = (photoItems.size() < MAX_PHOTOS) ? position - 1 : position;
            if (photoPosition >= 0 && photoPosition < photoItems.size()) {
                ((PhotoViewHolder) holder).bind(photoItems.get(photoPosition), photoPosition);
            }
        }
    }

    /**
     * Returns the total number of items in the adapter
     * Includes the "Add Photo" button if the maximum hasn't been reached.

     * @return The total item count
     */
    @Override
    public int getItemCount() {
        // +1 for "Add Photo" button if not at max capacity
        return (photoItems.size() < MAX_PHOTOS) ? photoItems.size() + 1 : photoItems.size();
    }

    /**
     * Adds a new photo item to the adapter
     * Only adds if the maximum number of photos hasn't been reached.

     * @param item The PhotoItem to add
     */
    public void addPhoto(PhotoItem item) {
        if (photoItems.size() < MAX_PHOTOS) {
            photoItems.add(item);
            notifyItemInserted(photoItems.size());
        }
    }

    /**
     * Removes a photo at the specified position
     * Updates the adapter to reflect the removal

     * @param position The position of the photo to remove
     */
    public void removePhoto(int position) {
        if (position >= 0 && position < photoItems.size()) {
            photoItems.remove(position);
            // Account for "Add Photo" button offset
            int adapterPosition = (photoItems.size() < MAX_PHOTOS - 1) ? position + 1 : position;
            notifyItemRemoved(adapterPosition);
            notifyItemRangeChanged(adapterPosition, photoItems.size() - position);
        }
    }

    /**
     * Returns a copy of all photo items

     * @return A new ArrayList containing all PhotoItem objects
     */
    public List<PhotoItem> getPhotoItems() {
        return new ArrayList<>(photoItems);
    }

    /**
     * Removes all photos from the adapter
     */
    @SuppressWarnings("unused")
    public void clearPhotos() {
        int size = photoItems.size();
        photoItems.clear();
        notifyItemRangeRemoved(0, size);
    }

    /**
     * Loads photos from file paths (typically when editing an existing observation)
     * Clears existing photos before adding new ones.

     * @param paths List of file paths to load
     */
    public void setPhotosFromPaths(List<String> paths) {
        photoItems.clear();
        for (String path : paths) {
            photoItems.add(new PhotoItem(path, PhotoItem.Type.FILE_PATH));
        }
        notifyItemRangeInserted(0, photoItems.size());
    }


    /**
     * ViewHolder for the "Add Photo" button
     * Displays a button that allows users to add new photos
     */
    class AddPhotoViewHolder extends RecyclerView.ViewHolder {
        /** ImageView displaying the add photo icon */
        ImageView ivAdd;

        /**
         * Constructs a new AddPhotoViewHolder
         *
         * @param itemView The view for this ViewHolder
         */
        AddPhotoViewHolder(@NonNull View itemView) {
            super(itemView);
            ivAdd = itemView.findViewById(R.id.ivAddPhoto);
        }

        /**
         * Binds the click listener to the add photo button
         */
        void bind() {
            ivAdd.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onAddPhotoClick();
                }
            });
        }
    }

    /**
     * ViewHolder for displaying individual photo items
     * Shows the photo image and a remove button
     */
    class PhotoViewHolder extends RecyclerView.ViewHolder {
        ImageView ivPhoto;
        ImageButton btnRemove;

        /**
         * Constructs a new PhotoViewHolder
         *
         * @param itemView The view for this ViewHolder
         */
        PhotoViewHolder(@NonNull View itemView) {
            super(itemView);
            ivPhoto = itemView.findViewById(R.id.ivPhoto);
            btnRemove = itemView.findViewById(R.id.btnRemovePhoto);
        }

        /**
         * Binds photo data to the views
         * Loads the image based on whether it's a URI or file path,
         * and sets up click listeners for viewing and removing

         * @param item The PhotoItem to display
         * @param position The position of this photo in the list
         */
        void bind(PhotoItem item, int position) {
            // Load image based on type
            if (item.getType() == PhotoItem.Type.URI) {
                // Load from URI (newly selected photo not yet saved)
                ivPhoto.setImageURI(item.getUri());
            } else if (item.getType() == PhotoItem.Type.FILE_PATH) {
                // Load from saved file path
                Bitmap bitmap = imageStorageHelper.loadBitmap(item.getFilePath());
                if (bitmap != null) {
                    ivPhoto.setImageBitmap(bitmap);
                } else {
                    // Use placeholder if image can't be loaded
                    ivPhoto.setImageResource(R.drawable.placeholder_hike);
                }
            }

            // Click to view full image
            ivPhoto.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onPhotoClick(item, position);
                }
            });

            // Remove button
            btnRemove.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onRemovePhoto(position);
                }
            });
        }
    }

    /**
     * Represents a photo item in the adapter

     * A PhotoItem can be in one of two states:
     * - URI: A newly selected photo that hasn't been saved to storage yet
     * - FILE_PATH: An existing photo that has been saved to storage

     * This dual-state design allows the adapter to handle both new and
     * existing photos seamlessly
     */
    public static class PhotoItem {
        /**
         * Enum representing the type of photo source
         */
        public enum Type {
            URI,
            FILE_PATH
        }
        private Uri uri;
        private String filePath;
        private Type type;

        /**
         * Constructs a PhotoItem from a URI (for new photos)
         *
         * @param uri The URI of the photo
         */
        public PhotoItem(Uri uri) {
            this.uri = uri;
            this.type = Type.URI;
        }

        /**
         * Constructs a PhotoItem from a file path (for existing photos)
         *
         * @param filePath The file path of the photo
         * @param type The type of the photo (should be FILE_PATH)
         */
        public PhotoItem(String filePath, Type type) {
            this.filePath = filePath;
            this.type = type;
        }

        /**
         * Gets the URI of the photo

         * @return The URI, or null if this is a FILE_PATH type
         */
        public Uri getUri() {
            return uri;
        }

        /**
         * Gets the file path of the photo

         * @return The file path, or null if this is a URI type
         */
        public String getFilePath() {
            return filePath;
        }

        /**
         * Gets the type of this photo item

         * @return The Type (URI or FILE_PATH)
         */
        public Type getType() {
            return type;
        }

        /**
         * Updates this photo item to use a file path
         * Used when a URI-based photo is saved to storage

         * @param filePath The new file path
         */
        @SuppressWarnings("unused")
        public void setFilePath(String filePath) {
            this.filePath = filePath;
            this.type = Type.FILE_PATH;
        }
    }
}