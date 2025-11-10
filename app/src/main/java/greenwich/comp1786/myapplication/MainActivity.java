package greenwich.comp1786.myapplication;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    // UI Components
    private ImageView imageView;
    private TextView imageCounter;
    private TextView imageLocation;
    private Button btnPrevious;
    private Button btnNext;
    private Button btnUpload;

    // Image data storage
    private List<ImageItem> imageItems;

    // Current image index
    private int currentImageIndex = 0;

    // Constants for better maintainability
    private static final float DISABLED_BUTTON_ALPHA = 0.5f;
    private static final float ENABLED_BUTTON_ALPHA = 1.0f;
    private static final int INITIAL_IMAGE_INDEX = 0;
    private static final String UPLOADED_IMAGES_DIR = "app_images";

    // Activity result launcher for image selection
    private ActivityResultLauncher<Intent> imagePickerLauncher;

    // Inner class to represent image items (both drawable resources and uploaded files)
    private static class ImageItem {
        final String location;
        final boolean isDrawableResource;
        final int drawableId; // For drawable resources
        final String filePath; // For uploaded images

        // Constructor for drawable resources
        ImageItem(String location, int drawableId) {
            this.location = location;
            this.isDrawableResource = true;
            this.drawableId = drawableId;
            this.filePath = null;
        }

        // Constructor for uploaded files
        ImageItem(String location, String filePath) {
            this.location = location;
            this.isDrawableResource = false;
            this.drawableId = 0;
            this.filePath = filePath;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Initialize image picker launcher
        initializeImagePickerLauncher();

        // Initialize image data
        initializeImageData();

        // Initialize UI components
        initializeViews();

        // Set up button click listeners
        setupButtonListeners();

        // Update the initial display
        updateImageDisplay();
    }

    /**
     * Initialize the image picker launcher
     */
    private void initializeImagePickerLauncher() {
        imagePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Uri selectedImageUri = result.getData().getData();
                    if (selectedImageUri != null) {
                        handleImageUpload(selectedImageUri);
                    }
                }
            }
        );
    }

    /**
     * Initialize image and location data arrays
     * This method can be easily modified to load data dynamically
     */
    private void initializeImageData() {
        imageItems = new ArrayList<>();

        // Load default drawable resources
        loadDefaultImages();

        // Load any previously uploaded images
        loadUploadedImages();
    }

    /**
     * Load default drawable image resources
     */
    private void loadDefaultImages() {
        imageItems.add(new ImageItem("res/drawable/sample1", R.drawable.sample1));
        imageItems.add(new ImageItem("res/drawable/sample2", R.drawable.sample2));
        // imageItems.add(new ImageItem("res/drawable/sample3", R.drawable.sample3));
    }

    /**
     * Load previously uploaded images from internal storage
     */
    private void loadUploadedImages() {
        File uploadDir = new File(getFilesDir(), UPLOADED_IMAGES_DIR);
        if (uploadDir.exists() && uploadDir.isDirectory()) {
            File[] uploadedFiles = uploadDir.listFiles((dir, name) ->
                name.toLowerCase().endsWith(".jpg") ||
                name.toLowerCase().endsWith(".png") ||
                name.toLowerCase().endsWith(".jpeg")
            );

            if (uploadedFiles != null) {
                for (File file : uploadedFiles) {
                    String location = "internal://" + UPLOADED_IMAGES_DIR + "/" + file.getName();
                    imageItems.add(new ImageItem(location, file.getAbsolutePath()));
                }
            }
        }
    }

    /**
     * Initialize all UI components
     */
    private void initializeViews() {
        imageView = findViewById(R.id.imageView);
        imageCounter = findViewById(R.id.imageCounter);
        imageLocation = findViewById(R.id.imageLocation);
        btnPrevious = findViewById(R.id.btnPrevious);
        btnNext = findViewById(R.id.btnNext);
        btnUpload = findViewById(R.id.btnUpload);
    }

    /**
     * Set up click listeners for navigation buttons
     */
    private void setupButtonListeners() {
        btnPrevious.setOnClickListener(v -> navigateToPreviousImage());
        btnNext.setOnClickListener(v -> navigateToNextImage());
        btnUpload.setOnClickListener(v -> openImagePicker());
    }

    /**
     * Open image picker to select an image from gallery
     */
    private void openImagePicker() {
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*");
        imagePickerLauncher.launch(intent);
    }

    /**
     * Handle the selected image upload
     * @param imageUri URI of the selected image
     */
    private void handleImageUpload(Uri imageUri) {
        try {
            // Create upload directory if it doesn't exist
            File uploadDir = new File(getFilesDir(), UPLOADED_IMAGES_DIR);
            if (!uploadDir.exists()) {
                boolean dirCreated = uploadDir.mkdirs();
                if (!dirCreated) {
                    Toast.makeText(this, "Failed to create upload directory", Toast.LENGTH_SHORT).show();
                    return;
                }
            }

            // Generate unique filename
            String fileName = "uploaded_" + System.currentTimeMillis() + ".jpg";
            File destinationFile = new File(uploadDir, fileName);

            // Copy image to internal storage
            try (InputStream inputStream = getContentResolver().openInputStream(imageUri);
                 FileOutputStream outputStream = new FileOutputStream(destinationFile)) {

                if (inputStream != null) {
                    byte[] buffer = new byte[4096];
                    int bytesRead;
                    while ((bytesRead = inputStream.read(buffer)) != -1) {
                        outputStream.write(buffer, 0, bytesRead);
                    }
                }
            }

            // Add to image items list
            String location = "internal://" + UPLOADED_IMAGES_DIR + "/" + fileName;
            imageItems.add(new ImageItem(location, destinationFile.getAbsolutePath()));

            // Navigate to the newly uploaded image
            currentImageIndex = imageItems.size() - 1;
            updateImageDisplay();

            Toast.makeText(this, "Image uploaded successfully!", Toast.LENGTH_SHORT).show();

        } catch (IOException e) {
            Toast.makeText(this, "Failed to upload image: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    /**
     * Navigate to the previous image if possible
     */
    private void navigateToPreviousImage() {
        if (canNavigateToPrevious()) {
            currentImageIndex--;
            updateImageDisplay();
        }
    }

    /**
     * Navigate to the next image if possible
     */
    private void navigateToNextImage() {
        if (canNavigateToNext()) {
            currentImageIndex++;
            updateImageDisplay();
        }
    }

    /**
     * Check if navigation to previous image is possible
     * @return true if can navigate to previous image
     */
    private boolean canNavigateToPrevious() {
        return currentImageIndex > INITIAL_IMAGE_INDEX;
    }

    /**
     * Check if navigation to next image is possible
     * @return true if can navigate to next image
     */
    private boolean canNavigateToNext() {
        return currentImageIndex < getMaxImageIndex();
    }

    /**
     * Get the maximum valid image index
     * @return maximum image index
     */
    private int getMaxImageIndex() {
        return imageItems.size() - 1;
    }

    /**
     * Get the total number of images
     * @return total image count
     */
    private int getTotalImageCount() {
        return imageItems.size();
    }

    /**
     * Get the current image number (1-based for display)
     * @return current image number for display
     */
    private int getCurrentImageNumber() {
        return currentImageIndex + 1;
    }

    /**
     * Update the image display and counter text
     */
    private void updateImageDisplay() {
        // Validate current index
        if (!isValidImageIndex(currentImageIndex)) {
            throw new IllegalStateException("Invalid image index: " + currentImageIndex);
        }

        ImageItem currentItem = imageItems.get(currentImageIndex);

        // Set the current image
        if (currentItem.isDrawableResource) {
            imageView.setImageResource(currentItem.drawableId);
        } else {
            // Load from file
            Bitmap bitmap = BitmapFactory.decodeFile(currentItem.filePath);
            imageView.setImageBitmap(bitmap);
        }

        // Update the counter text
        updateImageCounter();

        // Update the location text
        updateImageLocation();

        // Update button states
        updateButtonStates();
    }

    /**
     * Update the image counter display
     */
    private void updateImageCounter() {
        String counterText = getString(R.string.image_counter,
                getCurrentImageNumber(), getTotalImageCount());
        imageCounter.setText(counterText);
    }

    /**
     * Update the image location display
     */
    private void updateImageLocation() {
        ImageItem currentItem = imageItems.get(currentImageIndex);
        String locationText = getString(R.string.location_label, currentItem.location);
        imageLocation.setText(locationText);
    }

    /**
     * Check if the given index is valid for the image arrays
     * @param index the index to validate
     * @return true if index is valid
     */
    private boolean isValidImageIndex(int index) {
        return index >= INITIAL_IMAGE_INDEX && index < imageItems.size();
    }

    /**
     * Update button enabled/disabled states based on current position
     */
    private void updateButtonStates() {
        // Update previous button
        updatePreviousButton();

        // Update next button
        updateNextButton();
    }

    /**
     * Update the previous button state and appearance
     */
    private void updatePreviousButton() {
        boolean canNavigatePrevious = canNavigateToPrevious();
        btnPrevious.setEnabled(canNavigatePrevious);
        btnPrevious.setAlpha(canNavigatePrevious ? ENABLED_BUTTON_ALPHA : DISABLED_BUTTON_ALPHA);
    }

    /**
     * Update the next button state and appearance
     */
    private void updateNextButton() {
        boolean canNavigateNext = canNavigateToNext();
        btnNext.setEnabled(canNavigateNext);
        btnNext.setAlpha(canNavigateNext ? ENABLED_BUTTON_ALPHA : DISABLED_BUTTON_ALPHA);
    }
}
