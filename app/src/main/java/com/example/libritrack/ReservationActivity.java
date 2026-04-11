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
    private DatabaseReference reservationsRef, librariesRef;
    private FirebaseAuth auth;
    private Calendar selectedDate = Calendar.getInstance();
    private String startTime;
    private int duration;
    private int closingHour;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reservation);

        deskId = getIntent().getStringExtra("deskId");
        libraryId = getIntent().getStringExtra("libraryId");

        auth = FirebaseAuth.getInstance();
        reservationsRef = FirebaseHelper.getReservationsRef();
        librariesRef = FirebaseHelper.getLibrariesRef();

        TextView dateText = findViewById(R.id.dateText);
        Button selectDateBtn = findViewById(R.id.selectDateBtn);
        Spinner durationSpinner = findViewById(R.id.durationSpinner);
        Button selectTimeBtn = findViewById(R.id.selectTimeBtn);
        TextView timeText = findViewById(R.id.timeText);
        Button confirmBtn = findViewById(R.id.confirmBtn);

        // Setup duration spinner
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(this,
                R.array.duration_array, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        durationSpinner.setAdapter(adapter);

        // Load closing hour
        librariesRef.child(libraryId).child("closingHour").get().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                closingHour = task.getResult().getValue(Integer.class);
            }
        });

        selectDateBtn.setOnClickListener(v -> showDatePicker(dateText));

        selectTimeBtn.setOnClickListener(v -> showTimePicker(timeText));

        confirmBtn.setOnClickListener(v -> {
            duration = Integer.parseInt(durationSpinner.getSelectedItem().toString());
            if (startTime == null) {
                Toast.makeText(this, "Select start time", Toast.LENGTH_SHORT).show();
                return;
            }

            String[] parts = startTime.split(":");
            int startHour = Integer.parseInt(parts[0]);

            if (startHour + duration > closingHour) {
                Toast.makeText(this, "Invalid time: exceeds closing hour", Toast.LENGTH_SHORT).show();
                return;
            }

            // Check if user has active reservation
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
                    } else {
                        createReservation();
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    Toast.makeText(ReservationActivity.this, "Error checking reservations", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void showDatePicker(TextView dateText) {
        Calendar today = Calendar.getInstance();
        DatePickerDialog datePicker = new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            selectedDate.set(year, month, dayOfMonth);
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

    private void createReservation() {
        String userId = auth.getCurrentUser().getUid();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        String date = sdf.format(selectedDate.getTime());

        String reservationId = reservationsRef.push().getKey();
        Reservation reservation = new Reservation(reservationId, userId, deskId, date, startTime, duration, "active", false);

        reservationsRef.child(reservationId).setValue(reservation)
            .addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    Toast.makeText(this, "Reservation created", Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    Toast.makeText(this, "Failed to create reservation", Toast.LENGTH_SHORT).show();
                }
            });
    }
}
