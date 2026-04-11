package com.example.libritrack;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.libritrack.helpers.FirebaseHelper;
import com.example.libritrack.models.Desk;
import com.example.libritrack.models.Library;
import com.example.libritrack.models.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class AdminActivity extends AppCompatActivity {
    private DatabaseReference desksRef, librariesRef, usersRef;
    private FirebaseAuth auth;
    private List<Library> libraries = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin);

        auth = FirebaseAuth.getInstance();
        desksRef = FirebaseHelper.getDesksRef();
        librariesRef = FirebaseHelper.getLibrariesRef();
        usersRef = FirebaseHelper.getUsersRef();

        // Check if admin
        String userId = auth.getCurrentUser().getUid();
        usersRef.child(userId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                User user = snapshot.getValue(User.class);
                if (user == null || !"admin".equals(user.getRole())) {
                    Toast.makeText(AdminActivity.this, "Access denied", Toast.LENGTH_SHORT).show();
                    finish();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });

        EditText deskIdInput = findViewById(R.id.deskIdInput);
        Spinner librarySpinner = findViewById(R.id.librarySpinner);
        Button addDeskBtn = findViewById(R.id.addDeskBtn);
        Button removeDeskBtn = findViewById(R.id.removeDeskBtn);
        Button viewStatsBtn = findViewById(R.id.viewStatsBtn);

        // Load libraries for spinner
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
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(AdminActivity.this, "Failed to load libraries", Toast.LENGTH_SHORT).show();
            }
        });

        addDeskBtn.setOnClickListener(v -> {
            String deskId = deskIdInput.getText().toString().trim();
            int selected = librarySpinner.getSelectedItemPosition();
            if (deskId.isEmpty() || selected == 0) {
                Toast.makeText(this, "Enter desk ID and select library", Toast.LENGTH_SHORT).show();
                return;
            }
            String libraryId = libraries.get(selected - 1).getLibraryId();
            Desk desk = new Desk(deskId, libraryId, "free");
            desksRef.child(deskId).setValue(desk)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(this, "Desk added", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Failed to add desk", Toast.LENGTH_SHORT).show();
                    }
                });
        });

        removeDeskBtn.setOnClickListener(v -> {
            String deskId = deskIdInput.getText().toString().trim();
            if (deskId.isEmpty()) {
                Toast.makeText(this, "Enter desk ID", Toast.LENGTH_SHORT).show();
                return;
            }
            desksRef.child(deskId).removeValue()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(this, "Desk removed", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Failed to remove desk", Toast.LENGTH_SHORT).show();
                    }
                });
        });

        viewStatsBtn.setOnClickListener(v -> {
            // Show stats, for now toast
            Toast.makeText(this, "Stats: Not implemented", Toast.LENGTH_SHORT).show();
        });
    }
}
