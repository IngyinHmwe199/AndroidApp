package com.example.assignmentapp;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;

import java.util.HashMap;
import java.util.Map;


public class UploadDataActivity extends AppCompatActivity {
    ImageView uploadImage;
    Button saveButton, cancel;
    EditText uploadTopic, uploadDesc,uploadPrice;
    FirebaseFirestore db;
    Uri uri;
    String imageURL;

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_upload_data);

        db = FirebaseFirestore.getInstance();
        uploadTopic = findViewById(R.id.uploadTopic);
        uploadDesc = findViewById(R.id.uploadDesc);
        saveButton = findViewById(R.id.saveBtn);
        uploadImage = findViewById(R.id.uploadImage);
        uploadPrice = findViewById(R.id.uploadPrice);
        cancel= findViewById(R.id.uploadcancelBtn);

        cancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
//                // Clear the text fields
                uploadTopic.setText("");
                uploadDesc.setText("");
                uploadPrice.setText("");

                // Optional: Clear the image view if you want
                uploadImage.setImageURI(null);
//
//                // Navigate back to MainActivity
                Intent intent=new Intent(UploadDataActivity.this, MainActivity.class);
                startActivity(intent); // Close the current activity so it’s not in the back stack
            }
        });

        ActivityResultLauncher<Intent> activityResultLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                new ActivityResultCallback<ActivityResult>() {
                    @Override
                    public void onActivityResult(ActivityResult result) {
                        if (result.getResultCode() == Activity.RESULT_OK) {
                            Intent data = result.getData();
                            uri = data.getData();
                            uploadImage.setImageURI(uri);
                        } else {
                            Toast.makeText(UploadDataActivity.this, "No Image Selected", Toast.LENGTH_SHORT).show();
                        }
                    }
                }
        );

        uploadImage.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent photoPicker = new Intent(Intent.ACTION_PICK);
                photoPicker.setType("image/*");
                activityResultLauncher.launch(photoPicker);
            }
        });

        saveButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                saveData();
            }

            private void saveData() {
                StorageReference storageReference = FirebaseStorage.getInstance().getReference().child("Android Images")
                        .child(uri.getLastPathSegment());

                AlertDialog.Builder progressbuilder = new AlertDialog.Builder(UploadDataActivity.this);
                progressbuilder.setCancelable(false);
                progressbuilder.setView(R.layout.loading_layout);
                AlertDialog dialog = progressbuilder.create();
                dialog.show();

                storageReference.putFile(uri).addOnSuccessListener(new OnSuccessListener<UploadTask.TaskSnapshot>() {
                    @Override
                    public void onSuccess(UploadTask.TaskSnapshot taskSnapshot) {
                        Task<Uri> uriTask = taskSnapshot.getStorage().getDownloadUrl();
                        while (!uriTask.isComplete()) ;
                        Uri urlImage = uriTask.getResult();
                        imageURL = urlImage.toString();
                        uploadData();
                        dialog.dismiss();
                    }


                }).addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        dialog.dismiss();
                    }
                });
            }

            private void uploadData() {

                String title = uploadTopic.getText().toString();
                String desc = uploadDesc.getText().toString();
                String price = uploadPrice.getText().toString();

                Map<String, Object> tasks = new HashMap<>();
                tasks.put("Title", title);
                tasks.put("Description", desc);
                tasks.put("Price", price);
                tasks.put("imageURL", imageURL); // Image URL being saved

                db.collection("Datalists")
                        .add(tasks)
                        .addOnSuccessListener(new OnSuccessListener<DocumentReference>() {
                            @Override
                            public void onSuccess(DocumentReference documentReference) {
                                Toast saveTxt = Toast.makeText(UploadDataActivity.this, "Saved Successfully", Toast.LENGTH_LONG);
                                saveTxt.show();
                                Intent intent = new Intent(UploadDataActivity.this, MainActivity.class);
                                startActivity(intent);
                            }
                        }).addOnFailureListener(new OnFailureListener() {
                            @Override
                            public void onFailure(@NonNull Exception e) {
                                Toast.makeText(UploadDataActivity.this, "Failed to save data", Toast.LENGTH_LONG).show();
                            }
                        });

            }

        });

    }

}