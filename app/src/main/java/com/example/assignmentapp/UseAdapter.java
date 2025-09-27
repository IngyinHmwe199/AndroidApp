package com.example.assignmentapp;

import android.app.Activity;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.telephony.SmsManager;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;
import android.Manifest;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.cardview.widget.CardView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.internal.MaterialCheckable;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

public class UseAdapter extends RecyclerView.Adapter<UseAdapter.ToDoHolder> {
    private static final int SEND_SMS = 1;
    private List<dataClass> dataList;
    private Context context;

    public UseAdapter(List<dataClass> dataList, Context context) {
        this.dataList = dataList;
        this.context = context;
    }

    @NonNull
    @Override
    public ToDoHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.each_datalist, parent, false);
        return new ToDoHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ToDoHolder holder, int position) {

        dataClass data = dataList.get(position);

        // Use Glide to load the image URL into the ImageView
        Glide.with(context)
                .load(data.getImageURL())  // Load image from the URL
                .into(holder.recImage);    // Set it to the ImageView

        holder.Title.setText(data.getTitle());
        holder.Description.setText(data.getDescription());
        holder.Price.setText(data.getPrice());

        holder.Sendsms.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
                    ActivityCompat.requestPermissions((Activity) context, new String[]{Manifest.permission.SEND_SMS}, SEND_SMS);
                } else {
                    // Permission is granted, proceed with sending SMS
                    showSendSMSDialog(data);
                }
            }
        });



    }

    private void showSendSMSDialog(dataClass data) {
        androidx.appcompat.app.AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("Sending SMS");

        // Add an EditText to the dialog for input
        final EditText phInput = new EditText(context);
        phInput.setHint("Enter phone number");
        builder.setView(phInput);
        builder.setPositiveButton("Send", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {
                String message = "Title: " + data.getTitle() + "\nDescription: " + data.getDescription() +  "\nPrice: " + data.getPrice();
                String phoneNumber = phInput.getText().toString().trim();
                if (!phoneNumber.isEmpty()) {
                    sendSMS(phoneNumber, message);
                } else {
                    Toast.makeText(context, "Phone number cannot be empty", Toast.LENGTH_LONG).show();
                }
            }
        });
        builder.setNegativeButton("Cancel", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {
                dialogInterface.cancel();
            }
        });
        builder.show();
    }
    private void sendSMS(String phoneNumber, String message) {
        try {
            SmsManager smsManager = SmsManager.getDefault();
            smsManager.sendTextMessage(phoneNumber, null, message, null, null);
            Toast.makeText(context, "SMS Sent", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(context, "SMS Failed to Send", Toast.LENGTH_SHORT).show();
            e.printStackTrace();
        }
    }


    @Override
    public int getItemCount() {
        return dataList.size();
    }

    class ToDoHolder extends RecyclerView.ViewHolder {
        ImageView recImage;
        TextView Title ;
        TextView Description;
        TextView Price;
        CardView recCard;
        Button Sendsms;


        public ToDoHolder(@NonNull View itemView) {
            super(itemView);

            recImage= itemView.findViewById(R.id.recImage);
            Title = itemView.findViewById(R.id.mcheckbox);
            Description = itemView.findViewById(R.id.recDesc);
            Price = itemView.findViewById(R.id.recPrice);
            recCard = itemView.findViewById(R.id.recCard);
            Sendsms = itemView.findViewById(R.id.smsBtn);

            CheckBox checkBox = itemView.findViewById(R.id.mcheckbox);

            checkBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(CompoundButton compoundButton, boolean isChecked) {

                    int position = getAdapterPosition();
                    dataClass data = dataList.get(position);
                    if (isChecked) {
                        // Show a dialog asking the user if they want to mark this item as purchased
                        new AlertDialog.Builder(context)
                                .setTitle("Mark as Purchased")
                                .setMessage("Do you want to mark " + data.getTitle() + " as purchased?")
                                .setPositiveButton("Yes", (dialog, which) -> {
                                    // User confirmed, proceed with the action
                                    Toast.makeText(context, "Item marked as purchased.", Toast.LENGTH_SHORT).show();
                                })
                                .setNegativeButton("No", (dialog, which) -> {
                                    // User canceled, uncheck the checkbox
                                    checkBox.setOnCheckedChangeListener(null); // Temporarily remove the listener
                                    checkBox.setChecked(false); // Uncheck the checkbox
                                    checkBox.setOnCheckedChangeListener(this);
                                })
                                .show();
                    } else if (isChecked == false) {
                        new AlertDialog.Builder(context)
                                .setTitle("Mark as UnPurchased")
                                .setMessage("Do you want to remove the purchased mark of " + data.getTitle() + "?")
                                .setPositiveButton("Yes", (dialog, which) -> {
                                    // User confirmed, proceed with the action
                                    Toast.makeText(context, data.getTitle()+ " is removed mark as purchased.", Toast.LENGTH_SHORT).show();
                                })
                                .setNegativeButton("No", (dialog, which) -> {
                                    checkBox.setOnCheckedChangeListener(null); // Temporarily remove the listener
                                    checkBox.setChecked(true); // Recheck the checkbox
                                    checkBox.setOnCheckedChangeListener(this); // Reattach the listener
                                })
                                .show();
                    }
                }
            });
        }

    }
}
