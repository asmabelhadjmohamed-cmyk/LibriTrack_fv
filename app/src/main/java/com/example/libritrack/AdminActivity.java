package com.example.libritrack;

import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.libritrack.helpers.FirebaseHelper;
import com.example.libritrack.models.Desk;
import com.example.libritrack.models.Library;
import com.example.libritrack.models.Reservation;
import com.example.libritrack.models.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class AdminActivity extends AppCompatActivity {
    private DatabaseReference desksRef, librariesRef, usersRef, reservationsRef;
    private FirebaseAuth auth;
    private Spinner librarySpinner, deskDeleteSpinner;
    private List<Library> libraries = new ArrayList<>();
    private List<Desk> desksInSelectedLib = new ArrayList<>();
    private String selectedLevels = "";
    private boolean[] checkedLevels;
    private String[] levelOptions = {"Licence", "Cycle préparatoire", "Cycle ingénieur", "Master", "Doctorat"};
    private Button addLibBtn, btnSelectLevels, addDeskBtn, removeDeskBtn, viewAllReservationsBtn;
    private EditText libNameInput, libClosingHourInput, deskQuantityInput;
    private TextView tvSelectedLevels, allReservationsText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin);
        findViewById(R.id.backArrow).setOnClickListener(v -> finish());

        auth = FirebaseAuth.getInstance();
        desksRef = FirebaseHelper.getDesksRef();
        librariesRef = FirebaseHelper.getLibrariesRef();
        usersRef = FirebaseHelper.getUsersRef();
        reservationsRef = FirebaseHelper.getReservationsRef();

        if (auth.getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        findViewById(R.id.btnLogoutAdmin).setOnClickListener(v -> {
            auth.signOut();
            startActivity(new Intent(this, LoginActivity.class));
            finishAffinity();
        });

        String userId = auth.getCurrentUser().getUid();
        usersRef.child(userId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                User user = snapshot.getValue(User.class);
                if (user == null || !"admin".equals(user.getRole())) {
                    Toast.makeText(AdminActivity.this, "Access denied. Admin only.", Toast.LENGTH_SHORT).show();
                    startActivity(new Intent(AdminActivity.this, DashboardActivity.class));
                    finish();
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });

        deskQuantityInput = findViewById(R.id.deskQuantityInput);
        librarySpinner = findViewById(R.id.librarySpinner);
        deskDeleteSpinner = findViewById(R.id.deskDeleteSpinner);
        addDeskBtn = findViewById(R.id.addDeskBtn);
        removeDeskBtn = findViewById(R.id.removeDeskBtn);
        viewAllReservationsBtn = findViewById(R.id.viewAllReservationsBtn);
        allReservationsText = findViewById(R.id.allReservationsText);
        libNameInput = findViewById(R.id.libNameInput);
        tvSelectedLevels = findViewById(R.id.tvSelectedLevels);
        btnSelectLevels = findViewById(R.id.btnSelectLevels);
        libClosingHourInput = findViewById(R.id.libClosingHourInput);
        addLibBtn = findViewById(R.id.addLibBtn);

        checkedLevels = new boolean[levelOptions.length];

        btnSelectLevels.setOnClickListener(v -> {
            AlertDialog.Builder builder = new AlertDialog.Builder(AdminActivity.this);
            builder.setTitle("Select Levels");
            builder.setMultiChoiceItems(levelOptions, checkedLevels, (dialog, which, isChecked) -> {
                checkedLevels[which] = isChecked;
            });
            builder.setPositiveButton("OK", (dialog, which) -> {
                StringBuilder sb = new StringBuilder();
                selectedLevels = "";
                for (int i = 0; i < checkedLevels.length; i++) {
                    if (checkedLevels[i]) {
                        if (sb.length() > 0) sb.append(", ");
                        sb.append(levelOptions[i]);
                    }
                }
                selectedLevels = sb.toString();
                tvSelectedLevels.setText(selectedLevels.isEmpty() ? "No levels selected" : selectedLevels);
            });
            builder.setNegativeButton("Cancel", null);
            builder.show();
        });

        addLibBtn.setOnClickListener(v -> {
            String name = libNameInput.getText().toString().trim();
            String hourStr = libClosingHourInput.getText().toString().trim();
            if (name.isEmpty() || selectedLevels.isEmpty() || hourStr.isEmpty()) {
                Toast.makeText(AdminActivity.this, "Please fill all library fields", Toast.LENGTH_SHORT).show();
                return;
            }
            int closingHour = Integer.parseInt(hourStr);
            String primaryLevel = selectedLevels.split(",")[0].trim();
            String prefix = getPrefix(primaryLevel);
            String unique = String.valueOf(System.currentTimeMillis()).substring(8);
            String libraryId = "lib_" + prefix + "_" + unique;
            Library library = new Library(libraryId, name, selectedLevels, closingHour);
            librariesRef.child(libraryId).setValue(library)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            Toast.makeText(AdminActivity.this, "Library created successfully!", Toast.LENGTH_SHORT).show();
                            libNameInput.setText("");
                            libClosingHourInput.setText("");
                            selectedLevels = "";
                            tvSelectedLevels.setText("No levels selected");
                            for (int i = 0; i < checkedLevels.length; i++) checkedLevels[i] = false;
                        } else {
                            Toast.makeText(AdminActivity.this, "Failed to create library", Toast.LENGTH_SHORT).show();
                        }
                    });
        });

        librariesRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                libraries.clear();
                List<String> libraryNames = new ArrayList<>();
                libraryNames.add("Select Library");
                for (DataSnapshot ds : snapshot.getChildren()) {
                    Library lib = ds.getValue(Library.class);
                    if (lib != null) {
                        lib.setLibraryId(ds.getKey());
                        libraries.add(lib);
                        libraryNames.add(lib.getName());
                    }
                }
                ArrayAdapter<String> libAdapter = new ArrayAdapter<>(AdminActivity.this, android.R.layout.simple_spinner_item, libraryNames);
                libAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                librarySpinner.setAdapter(libAdapter);
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });

        librarySpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position > 0) {
                    loadDesksForDeletion(libraries.get(position - 1).getLibraryId());
                } else {
                    updateDeskDeleteSpinner(new ArrayList<>());
                }
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        addDeskBtn.setOnClickListener(v -> {
            String quantityStr = deskQuantityInput.getText().toString().trim();
            int selected = librarySpinner.getSelectedItemPosition();
            if (quantityStr.isEmpty() || selected == 0) {
                Toast.makeText(AdminActivity.this, "Enter quantity and select library", Toast.LENGTH_SHORT).show();
                return;
            }
            int count = Integer.parseInt(quantityStr);
            Library lib = libraries.get(selected - 1);
            desksRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    int maxIndex = 0;
                    String idRef = lib.getLibraryId() + "_desk_";
                    for (DataSnapshot ds : snapshot.getChildren()) {
                        String id = ds.getKey();
                        if (id != null && id.startsWith(idRef)) {
                            try {
                                int idx = Integer.parseInt(id.replace(idRef, ""));
                                if (idx > maxIndex) maxIndex = idx;
                            } catch (Exception e) {}
                        }
                    }
                    for (int i = 1; i <= count; i++) {
                        int nextIdx = maxIndex + i;
                        String deskName = "Desk " + nextIdx;
                        String deskId = lib.getLibraryId() + "_desk_" + nextIdx;
                        Desk desk = new Desk(deskId, deskName, lib.getLibraryId(), "free");
                        desksRef.child(deskId).setValue(desk);
                    }
                    Toast.makeText(AdminActivity.this, count + " tables added to " + lib.getName(), Toast.LENGTH_SHORT).show();
                    deskQuantityInput.setText("");
                }
                @Override
                public void onCancelled(@NonNull DatabaseError error) {}
            });
        });

        removeDeskBtn.setOnClickListener(v -> {
            int selectedPos = deskDeleteSpinner.getSelectedItemPosition();
            if (desksInSelectedLib.isEmpty() || selectedPos < 0) {
                Toast.makeText(AdminActivity.this, "No desk selected to remove", Toast.LENGTH_SHORT).show();
                return;
            }
            Desk deskToRemove = desksInSelectedLib.get(selectedPos);
            desksRef.child(deskToRemove.getDeskId()).removeValue()
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            Toast.makeText(AdminActivity.this, deskToRemove.getName() + " removed", Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(AdminActivity.this, "Failed to remove desk", Toast.LENGTH_SHORT).show();
                        }
                    });
        });

        viewAllReservationsBtn.setOnClickListener(v -> {
            reservationsRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    StringBuilder sb = new StringBuilder("--- Active Reservations ---\n\n");
                    boolean found = false;
                    for (DataSnapshot ds : snapshot.getChildren()) {
                        Reservation res = ds.getValue(Reservation.class);
                        if (res != null) {
                            sb.append("👤 User ID: ").append(res.getUserId()).append("\n")
                              .append("📍 Desk: ").append(res.getDeskId()).append("\n")
                              .append("📅 Date: ").append(res.getDate()).append(" ").append(res.getStartTime()).append("\n")
                              .append("⏳ Status: ").append(res.getStatus()).append("\n")
                              .append("-----------------------------\n");
                            found = true;
                        }
                    }
                    if (!found) sb.append("No reservations found.");
                    allReservationsText.setText(sb.toString());
                }
                @Override
                public void onCancelled(@NonNull DatabaseError error) {}
            });
        });
    }

    private String getPrefix(String level) {
        if (level == null || level.isEmpty()) return "gen";
        String primaryLevel = level.split(",")[0].trim();
        switch (primaryLevel) {
            case "Licence": return "lic";
            case "Cycle préparatoire": return "prep";
            case "Cycle ingénieur": return "cyc";
            case "Master": return "mas";
            case "Doctorat": return "doc";
            default: return "gen";
        }
    }

    private void loadDesksForDeletion(String libraryId) {
        desksRef.orderByChild("libraryId").equalTo(libraryId).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                desksInSelectedLib.clear();
                List<String> deskNames = new ArrayList<>();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    Desk d = ds.getValue(Desk.class);
                    if (d != null) {
                        d.setDeskId(ds.getKey());
                        desksInSelectedLib.add(d);
                        deskNames.add(d.getName() != null ? d.getName() : d.getDeskId());
                    }
                }
                updateDeskDeleteSpinner(deskNames);
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void updateDeskDeleteSpinner(List<String> names) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, names);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        deskDeleteSpinner.setAdapter(adapter);
    }
}
