package com.example.libritrack;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.libritrack.helpers.FirebaseHelper;
import com.example.libritrack.models.Reservation;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class ReservationActivity extends AppCompatActivity {
    private String deskId, libraryId;
    private DatabaseReference reservationsRef, librariesRef, desksRef;
    private FirebaseAuth auth;
    private Calendar selectedDate = Calendar.getInstance();
    private String startTime;
    private boolean dateSelected = false;
    private int duration;
    private int closingHour = 22;
    private boolean closingHourLoaded = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reservation);
        findViewById(R.id.backArrow).setOnClickListener(v -> finish());

        deskId = getIntent().getStringExtra("deskId");
        libraryId = getIntent().getStringExtra("libraryId");
        String libraryName = getIntent().getStringExtra("libraryName");

        auth = FirebaseAuth.getInstance();
        reservationsRef = FirebaseHelper.getReservationsRef();
        librariesRef = FirebaseHelper.getLibrariesRef();
        desksRef = FirebaseHelper.getDesksRef();

        TextView dateText = findViewById(R.id.dateText);
        Button selectDateBtn = findViewById(R.id.selectDateBtn);
        Spinner durationSpinner = findViewById(R.id.durationSpinner);
        Button selectTimeBtn = findViewById(R.id.selectTimeBtn);
        TextView timeText = findViewById(R.id.timeText);
        Button confirmBtn = findViewById(R.id.confirmBtn);
        TextView tvLibraryName = findViewById(R.id.tvLibraryName);
        TextView tvDeskId = findViewById(R.id.tvDeskId);

        // Display details
        tvLibraryName.setText(libraryName != null ? libraryName : "Library");
        tvDeskId.setText("Desk: " + deskId);

        // Setup duration spinner
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(this,
                R.array.duration_array, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        durationSpinner.setAdapter(adapter);

        // Load closing hour with safe unboxing and default
        confirmBtn.setEnabled(false); // Disable until loaded
        librariesRef.child(libraryId).child("closingHour").get().addOnCompleteListener(task -> {
            if (task.isSuccessful() && task.getResult().exists()) {
                Object val = task.getResult().getValue();
                if (val instanceof Long) {
                    closingHour = ((Long) val).intValue();
                } else if (val instanceof Integer) {
                    closingHour = (Integer) val;
                }
                closingHourLoaded = true;
                confirmBtn.setEnabled(true);
            } else {
                // If fails, use default but enable button
                closingHour = 22;
                closingHourLoaded = true;
                confirmBtn.setEnabled(true);
            }
        });

        selectDateBtn.setOnClickListener(v -> showDatePicker(dateText));

        selectTimeBtn.setOnClickListener(v -> showTimePicker(timeText));

        confirmBtn.setOnClickListener(v -> {
            duration = Integer.parseInt(durationSpinner.getSelectedItem().toString());
            if (!dateSelected) {
                Toast.makeText(this, "Please select a date", Toast.LENGTH_SHORT).show();
                return;
            }

            if (startTime == null) {
                Toast.makeText(this, "Select start time", Toast.LENGTH_SHORT).show();
                return;
            }

            String[] parts = startTime.split(":");
            int startHour = Integer.parseInt(parts[0]);

            if (startHour + duration > closingHour) {
                Toast.makeText(this, "Invalid time: " + (startHour + duration) + " exceeds closing hour (" + closingHour + ")", Toast.LENGTH_LONG).show();
                return;
            }

            // Check if user has active reservation
            if (auth.getCurrentUser() == null) {
                Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
                return;
            }

            confirmBtn.setEnabled(false); // Prevent multiple clicks

            String userId = auth.getCurrentUser().getUid();
            reservationsRef.orderByChild("userId").equalTo(userId).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    boolean hasActive = false;
                    for (DataSnapshot ds : snapshot.getChildren()) {
                        Reservation res = ds.getValue(Reservation.class);
                        if (res != null && "active".equals(res.getStatus())) {
                            hasActive = true;
                            break;
                        }
                    }
                    if (hasActive) {
                        Toast.makeText(ReservationActivity.this, "You already have an active reservation", Toast.LENGTH_SHORT).show();
                        confirmBtn.setEnabled(true);
                    } else {
                        createReservation(confirmBtn);
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    confirmBtn.setEnabled(true);
                    Toast.makeText(ReservationActivity.this, "Error checking reservations: " + error.getMessage(), Toast.LENGTH_LONG).show();
                }
            });
        });
    }

    private void showDatePicker(TextView dateText) {
        Calendar today = Calendar.getInstance();
        DatePickerDialog datePicker = new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            selectedDate.set(year, month, dayOfMonth);
            dateSelected = true;
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            dateText.setText(sdf.format(selectedDate.getTime()));
        }, today.get(Calendar.YEAR), today.get(Calendar.MONTH), today.get(Calendar.DAY_OF_MONTH));

        // Allow today and tomorrow, skip Sunday if today Friday
        Calendar minDate = (Calendar) today.clone();
        Calendar maxDate = (Calendar) today.clone();
        maxDate.add(Calendar.DAY_OF_MONTH, 1);

        if (today.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY) {
            maxDate.add(Calendar.DAY_OF_MONTH, 2); // Skip Sunday
        }

        datePicker.getDatePicker().setMinDate(minDate.getTimeInMillis());
        datePicker.getDatePicker().setMaxDate(maxDate.getTimeInMillis());
        datePicker.show();
    }

    private void showTimePicker(TextView timeText) {
        Calendar currentTime = Calendar.getInstance();
        TimePickerDialog timePicker = new TimePickerDialog(this, (view, hourOfDay, minute) -> {
            startTime = String.format("%02d:%02d", hourOfDay, minute);
            timeText.setText(startTime);
        }, currentTime.get(Calendar.HOUR_OF_DAY), currentTime.get(Calendar.MINUTE), true);
        timePicker.show();
    }

    private void createReservation(Button confirmBtn) {
        String userId = auth.getCurrentUser().getUid();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        String date = sdf.format(selectedDate.getTime());

        String reservationId = reservationsRef.push().getKey();
        if (reservationId == null) {
            Toast.makeText(this, "Failed to generate reservation ID", Toast.LENGTH_SHORT).show();
            confirmBtn.setEnabled(true);
            return;
        }

        Reservation reservation = new Reservation(reservationId, userId, deskId, date, startTime, duration, "active", false);

        reservationsRef.child(reservationId).setValue(reservation)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        // Update desk status to reserved
                        if (deskId != null) {
                            desksRef.child(deskId).child("status").setValue("reserved")
                                    .addOnCompleteListener(deskTask -> {
                                        if (deskTask.isSuccessful()) {
                                            Toast.makeText(ReservationActivity.this, "Reservation created successfully", Toast.LENGTH_SHORT).show();
                                        } else {
                                            String err = deskTask.getException() != null ? deskTask.getException().getMessage() : "Unknown Error";
                                            Toast.makeText(ReservationActivity.this, "Reservation created but Desk update failed: " + err + "\n(Check Firebase Rules)", Toast.LENGTH_LONG).show();
                                        }
                                        finish();
                                    });
                        } else {
                            Toast.makeText(this, "Reservation created successfully", Toast.LENGTH_SHORT).show();
                            finish();
                        }
                    } else {
                        confirmBtn.setEnabled(true);
                        String error = task.getException() != null ? task.getException().getMessage() : "Unknown error";
                        Toast.makeText(this, "Failed to create reservation: " + error, Toast.LENGTH_LONG).show();
                    }
                });
    }
}
