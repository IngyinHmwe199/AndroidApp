package com.example.assignmentapp;


import android.app.Activity;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorListener;
import android.hardware.SensorManager;
import android.media.Image;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.orhanobut.dialogplus.DialogPlus;
import com.orhanobut.dialogplus.OnDismissListener;
import com.orhanobut.dialogplus.ViewHolder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import it.xabaras.android.recyclerview.swipedecorator.RecyclerViewSwipeDecorator;

public class MainActivity extends AppCompatActivity implements SensorEventListener{
    private static final int SEND_SMS = 1;
    private static final int SHAKE_SLOP_TIME_MS = 500;
    private long mShakeTimestamp;
    private SensorManager sensorManager;
    private Sensor accelerometer;
    private AlertDialog shakeDialog;

    private static final String TAG = "MainActivity";


    FirebaseAuth auth = FirebaseAuth.getInstance();
    private FloatingActionButton fab;
    private FirebaseFirestore db = FirebaseFirestore.getInstance();
    private CollectionReference tasksRef = db.collection("Datalists");
    private RecyclerView recyclerView;
    private UseAdapter adapter;
    private List<dataClass> dataList;
    private ActivityResultLauncher<Intent> imagePickerLauncher;
    private ImageView currentImageView;
    private Uri newImageUri;

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == SEND_SMS) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // Permission granted
                Toast.makeText(this, "Permission Granted! You can now send SMS.", Toast.LENGTH_SHORT).show();
            } else {
                // Permission denied
                Toast.makeText(this, "Permission Denied. You cannot send SMS.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);


        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);


        fab = findViewById(R.id.floatbtn);
        recyclerView = findViewById(R.id.recyclerView);
        recyclerView.setHasFixedSize(true);
        recyclerView.setLayoutManager(new GridLayoutManager(this, 1));

        dataList = new ArrayList<>();
        adapter = new UseAdapter(dataList, this); // Pass the list to the adapter
        recyclerView.setAdapter(adapter);

        fab.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, UploadDataActivity.class);
                startActivity(intent);
            }
        });

        showData(); // Fetch and display data
        ItemTouchHelper itemTouchHelper = new ItemTouchHelper(simpleCallback);
        itemTouchHelper.attachToRecyclerView(recyclerView);

        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                new ActivityResultCallback<ActivityResult>() {
                    @Override
                    public void onActivityResult(ActivityResult result) {
                        if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                            newImageUri = result.getData().getData();
                            // Assuming there's a way to get the current ImageView
                            if (currentImageView != null) {
                                currentImageView.setImageURI(newImageUri); // Set new image in ImageView
                            }
                        } else {
                            Toast.makeText(MainActivity.this, "No Image Selected", Toast.LENGTH_LONG).show();
                        }
                    }
                }
        );
        // Initialize sensor manager and accelerometer sensor
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);

        if (accelerometer == null) {
            Toast.makeText(this, "No accelerometer detected in device", Toast.LENGTH_SHORT).show();
        } else {
            sensorManager.registerListener(this,accelerometer,SensorManager.SENSOR_DELAY_NORMAL);
        }
    }

    ItemTouchHelper.SimpleCallback simpleCallback = new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
        @Override
        public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
            return false;
        }

        @Override
        public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
            int position = viewHolder.getAdapterPosition();

            switch (direction) {
                case ItemTouchHelper.LEFT:
                    AlertDialog.Builder builder = new AlertDialog.Builder(MainActivity.this);
                    builder.setTitle("Delete Item")
                            .setMessage("Are you sure you want to delete?")
                            .setPositiveButton("Yes", (dialogInterface, i) -> {
                                dataClass deletedData = dataList.get(position);
                                String documentId = deletedData.getId(); // Retrieve ID

                                // Remove item from list and notify adapter
                                dataList.remove(position);
                                adapter.notifyItemRemoved(position);

                                // Delete the document from Firestore
                                tasksRef.document(documentId)
                                        .delete()
                                        .addOnSuccessListener(aVoid -> {
                                            Snackbar.make(recyclerView, "Item deleted", Snackbar.LENGTH_LONG).show();
                                        })
                                        .addOnFailureListener(e -> {
                                            Log.w(TAG, "Error deleting document", e);
                                            // Re-add the item to the list if deletion fails
                                            dataList.add(position, deletedData);
                                            adapter.notifyItemInserted(position);
                                        });
                            })
                            .setNegativeButton("No", (dialogInterface, i) -> {
                                adapter.notifyItemChanged(position);
                            })
                            .setCancelable(false)
                            .show();

                    break;

                case ItemTouchHelper.RIGHT:

                    String Image = dataList.get(position).getImageURL();
                    String Id = dataList.get(position).getId();
                    String Title = dataList.get(position).getTitle();
                    String Description = dataList.get(position).getDescription();
                    String Price = dataList.get(position).getPrice();

                    final DialogPlus dialog = DialogPlus.newDialog(MainActivity.this)
                            .setContentHolder(new ViewHolder(R.layout.update_popup))
                            .setOnDismissListener(new OnDismissListener() {
                                @Override
                                public void onDismiss(DialogPlus dialog) {
                                    adapter.notifyItemChanged(position);
                                }
                            })
                            .setCancelable(true)
                            .create();

                    View dialogView = dialog.getHolderView();
                    currentImageView = dialogView.findViewById(R.id.updateImage);
                    // Load current image using Glide with error handling
                    Glide.with(dialogView).load(Image).into(currentImageView);
                    EditText titleEditText = dialogView.findViewById(R.id.txtItem);
                    titleEditText.setText(Title);
                    EditText descEditText = dialogView.findViewById(R.id.txtDesc);
                    descEditText.setText(Description);
                    EditText priceEditText = dialogView.findViewById(R.id.txtPrice);
                    priceEditText.setText(Price);

                    // Set onClickListener for image picking
                    currentImageView.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Intent imagepathPicker = new Intent(Intent.ACTION_PICK);
                            imagepathPicker.setType("image/*");
                            imagePickerLauncher.launch(imagepathPicker);
                        }
                    });

                    dialog.show();

                    dialogView.findViewById(R.id.btnUpdate).setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            // Handle the save operation here
                            if (newImageUri != null) {
                                // If a new image was selected, upload it and then update Firestore
                                StorageReference storageReference = FirebaseStorage.getInstance().getReference().child("images/" + Id + ".jpg");
                                storageReference.putFile(newImageUri)
                                        .addOnSuccessListener(taskSnapshot -> {
                                            storageReference.getDownloadUrl().addOnSuccessListener(uri -> {
                                                String newImageUrl = uri.toString();
                                                updateFirestoreDocument(Id, newImageUrl, titleEditText.getText().toString(),
                                                        descEditText.getText().toString(), priceEditText.getText().toString());

                                            });
                                        })
                                        .addOnFailureListener(e -> {
                                            Toast.makeText(MainActivity.this, "Image upload failed", Toast.LENGTH_SHORT).show();
                                        });
                            } else {
                                updateFirestoreDocument(Id, Image, titleEditText.getText().toString(),
                                        descEditText.getText().toString(), priceEditText.getText().toString());
                                // If no new image was selected, update Firestore with the other data
                            }

                            dialog.dismiss();
                        }
                    });

                    dialogView.findViewById(R.id.updatecancel).setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View view) {
                            dialog.dismiss();
                        }
                    });

                    break;
            }
        }

        @Override
        public void onChildDraw(@NonNull Canvas c, @NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder,
                                float dX, float dY, int actionState, boolean isCurrentlyActive) {
            new RecyclerViewSwipeDecorator.Builder(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive)
                    .addSwipeLeftBackgroundColor(ContextCompat.getColor(MainActivity.this, R.color.red))
                    .addSwipeLeftActionIcon(R.drawable.baseline_delete_sweep_24)

                    .addSwipeRightBackgroundColor(ContextCompat.getColor(MainActivity.this, R.color.teal_2))
                    .addSwipeRightActionIcon(R.drawable.baseline_edit_square_24)
                    .create()
                    .decorate();

            super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive);
        }
    };

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.toolbar_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.logout) {
            auth.signOut();
            Intent intent = new Intent(this, LoginActivity.class);
            startActivity(intent);
            finish(); // Close the current activity
            return true;
        } else if (id == R.id.deleteAll) {
            AlertDialog.Builder builder = new AlertDialog.Builder(MainActivity.this);
            builder.setTitle("Delete All")
                    .setMessage("Are you sure you want to delete all data?")
                    .setPositiveButton("Yes", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialogInterface, int i) {
                            AlertDialog.Builder shake = new AlertDialog.Builder(MainActivity.this);
                            shake.setTitle("Delete all data");
                            shake.setMessage("Shake the device to cofirm to delete all data");
                            shakeDialog=shake.show();
                            //deleteAllData(); // Call method to delete all data
                        }
                    })
                    .setNegativeButton("No", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialogInterface, int i) {
                            // Do nothing if user cancels the deletion
                            dialogInterface.dismiss();
                        }
                    })
                    .setCancelable(false)
                    .show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void showData() {
        tasksRef.addSnapshotListener(new EventListener<QuerySnapshot>() {
            @Override
            public void onEvent(QuerySnapshot queryDocumentSnapshots, FirebaseFirestoreException e) {
                if (e != null) {
                    Log.w(TAG, "Listen failed.", e);
                    return;
                }

                dataList.clear(); // Clear the list before adding new data
                for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                    if (document.exists()) {
                        dataClass data = document.toObject(dataClass.class);
                        data.setId(document.getId()); // Set document ID

                        // Add this line to ensure image URL is being retrieved
                        data.setImageURL(document.getString("imageURL"));

                        dataList.add(data);
                    } else {
                        Log.d(TAG, "No such document");
                    }
                }

                if (dataList.isEmpty()) {
                    Toast.makeText(MainActivity.this, "No Data Available", Toast.LENGTH_SHORT).show();
                } else {
                    Log.d(TAG, "Data loaded: " + dataList.size() + " items");
                }

                adapter.notifyDataSetChanged(); // Notify adapter of data changes
            }
        });

    }

    private void deleteAllData(AlertDialog shakeDialog) {
        // Dismiss the shake confirmation dialog
        if (shakeDialog != null) {
            shakeDialog.dismiss();
        }


        // Fetch all documents in the "Datalists" collection
        db.collection("Datalists").get().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                for (QueryDocumentSnapshot document : task.getResult()) {
                    // Delete each document
                    document.getReference().delete()
                            .addOnSuccessListener(aVoid -> {
                                Log.d(TAG, "Document successfully deleted: " + document.getId());

                            })
                            .addOnFailureListener(e -> {
                                Log.w(TAG, "Error deleting document", e);
                            });
                }

                Toast.makeText(MainActivity.this, "All data deleted successfully", Toast.LENGTH_SHORT).show();
            } else {
                Log.w(TAG, "Error getting documents.", task.getException());
                Toast.makeText(MainActivity.this, "Failed to delete all data", Toast.LENGTH_SHORT).show();
            }


        });

    }

    private void updateFirestoreDocument(String documentId, String imageUrl, String title, String description, String price) {
        AlertDialog.Builder progress = new AlertDialog.Builder(MainActivity.this);
        progress.setCancelable(false);
        progress.setView(R.layout.loading_layout);
        AlertDialog progresslayout = progress.create();
        progresslayout.show();

        // Create a map to hold the updated data
        Map<String, Object> updatedData = new HashMap<>();
        updatedData.put("Image", imageUrl);
        updatedData.put("Title", title);
        updatedData.put("Description", description);
        updatedData.put("Price", price);

        // Update the document in Firestore
        tasksRef.document(documentId)
                .update(updatedData)
                .addOnSuccessListener(aVoid -> {
                    progresslayout.dismiss();
                    Toast.makeText(MainActivity.this, "Data updated successfully", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Error updating document", e);
                    Toast.makeText(MainActivity.this, "Failed to update data", Toast.LENGTH_SHORT).show();
                });
    }

    @Override
    public void onSensorChanged(SensorEvent sensorEvent) {
        if (sensorEvent.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            float x = sensorEvent.values[0];
            float y = sensorEvent.values[1];
            float z = sensorEvent.values[2];

            float gX = x / SensorManager.GRAVITY_EARTH;
            float gY = y / SensorManager.GRAVITY_EARTH;
            float gZ = z / SensorManager.GRAVITY_EARTH;

            float gForce = (float) Math.sqrt(gX * gX + gY * gY + gZ * gZ);

            if (gForce >= 1.5F) {
                final long now = System.currentTimeMillis();
                if (mShakeTimestamp + SHAKE_SLOP_TIME_MS > now) {
                    return;
                }
                mShakeTimestamp = now;
                deleteAllData(shakeDialog);
            }
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int i) {

    }

    @Override
    protected void onStop() {
        super.onStop();
        sensorManager.unregisterListener(this);
    }


}