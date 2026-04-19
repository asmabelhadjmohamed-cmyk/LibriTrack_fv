package com.example.libritrack;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.libritrack.helpers.FirebaseHelper;
import com.example.libritrack.models.Reservation;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;

public class MyReservationActivity extends AppCompatActivity {
    private FirebaseAuth auth;
    private DatabaseReference reservationsRef, historyRef, desksRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_reservation);
        findViewById(R.id.backArrow).setOnClickListener(v -> finish());

        auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        String userId = auth.getCurrentUser().getUid();
        reservationsRef = FirebaseHelper.getReservationsRef();
        historyRef = FirebaseHelper.getHistoryRef();
        desksRef = FirebaseHelper.getDesksRef();

        TextView currentReservationText = findViewById(R.id.currentReservationText);
        Button cancelBtn = findViewById(R.id.cancelBtn);
        Button checkInBtn = findViewById(R.id.checkInBtn);
        Button checkOutBtn = findViewById(R.id.checkOutBtn);
        Button historyBtn = findViewById(R.id.historyBtn);



        // Load current active reservation
        reservationsRef.orderByChild("userId").equalTo(userId).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                for (DataSnapshot ds : snapshot.getChildren()) {
                    Reservation res = ds.getValue(Reservation.class);
                    if (res != null && ("active".equals(res.getStatus()) || "checked-in".equals(res.getStatus()))) {
                        currentReservationText.setText("Desk: " + res.getDeskId() + "\nDate: " + res.getDate() + "\nTime: " + res.getStartTime());
                        cancelBtn.setEnabled("active".equals(res.getStatus()));
                        checkInBtn.setEnabled("active".equals(res.getStatus()));
                        checkOutBtn.setEnabled("checked-in".equals(res.getStatus()));
                        return;
                    }
                }
                currentReservationText.setText("No active reservation");
                cancelBtn.setEnabled(false);
                checkInBtn.setEnabled(false);
                checkOutBtn.setEnabled(false);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(MyReservationActivity.this, "Failed to load reservation", Toast.LENGTH_SHORT).show();
            }
        });

        cancelBtn.setOnClickListener(v -> {
            // Find and cancel active reservation
            reservationsRef.orderByChild("userId").equalTo(userId).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    for (DataSnapshot ds : snapshot.getChildren()) {
                        Reservation res = ds.getValue(Reservation.class);
                        if (res != null && "active".equals(res.getStatus())) {
                            res.setStatus("cancelled");
                            FirebaseHelper.getHistoryRef().child(ds.getKey()).setValue(res);

                            // Release the desk
                            desksRef.child(res.getDeskId()).child("status").setValue("free");

                            ds.getRef().removeValue();
                            Toast.makeText(MyReservationActivity.this, "Reservation cancelled & archived", Toast.LENGTH_SHORT).show();
                            return;
                        }
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {}
            });
        });

        checkInBtn.setOnClickListener(v -> {
            // Set checkIn to true
            reservationsRef.orderByChild("userId").equalTo(userId).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    for (DataSnapshot ds : snapshot.getChildren()) {
                        Reservation res = ds.getValue(Reservation.class);
                        if (res != null && "active".equals(res.getStatus())) {
                            FirebaseHelper.getDesksRef().child(res.getDeskId()).child("status").setValue("occupied");
                            ds.getRef().child("status").setValue("checked-in");
                            ds.getRef().child("checkIn").setValue(true);
                            Toast.makeText(MyReservationActivity.this, "Checked in", Toast.LENGTH_SHORT).show();
                            return;
                        }
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {}
            });
        });

        checkOutBtn.setOnClickListener(v -> {
            // Complete reservation
            reservationsRef.orderByChild("userId").equalTo(userId).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    for (DataSnapshot ds : snapshot.getChildren()) {
                        Reservation res = ds.getValue(Reservation.class);
                        if (res != null && "checked-in".equals(res.getStatus())) {
                            res.setStatus("completed");
                            FirebaseHelper.getHistoryRef().child(ds.getKey()).setValue(res);

                            // Release the desk
                            FirebaseHelper.getDesksRef().child(res.getDeskId()).child("status").setValue("free");

                            ds.getRef().removeValue();
                            Toast.makeText(MyReservationActivity.this, "Checked out & archived", Toast.LENGTH_SHORT).show();
                            return;
                        }
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {}
            });
        });

        historyBtn.setOnClickListener(v -> {
            // Open history activity
            // For now, just toast
            Toast.makeText(this, "History not implemented yet", Toast.LENGTH_SHORT).show();
        });
    }
}
