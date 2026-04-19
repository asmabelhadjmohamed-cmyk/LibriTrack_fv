package com.example.libritrack;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.libritrack.helpers.FirebaseHelper;
import com.example.libritrack.models.Library;
import com.example.libritrack.models.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class LibraryActivity extends AppCompatActivity {
    private FirebaseAuth auth;
    private DatabaseReference librariesRef, usersRef;
    private List<Library> libraries = new ArrayList<>();
    private ArrayAdapter<String> adapter;
    private String userLevel;
    private ListView libraryList;
    private Button logoutBtn, adminBtn;
    private TextView emptyStateText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_library);
        findViewById(R.id.backArrow).setOnClickListener(v -> finish());

        auth = FirebaseAuth.getInstance();
        librariesRef = FirebaseHelper.getLibrariesRef();
        usersRef = FirebaseHelper.getUsersRef();

        libraryList = findViewById(R.id.libraryList);
        logoutBtn = findViewById(R.id.logoutBtn);
        adminBtn = findViewById(R.id.adminBtn); 
        emptyStateText = findViewById(R.id.emptyStateText);

        adapter = new ArrayAdapter<>(this, R.layout.item_library, R.id.libraryName, new ArrayList<>());
        libraryList.setAdapter(adapter);

        // Get user level
        if (auth.getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        String userId = auth.getCurrentUser().getUid();
        usersRef.child(userId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                User user = snapshot.getValue(User.class);
                if (user != null) {
                    userLevel = (user.getLevel() != null ? user.getLevel() : "Licence");
                    // Fallback mapping for old English data
                    if ("Bachelor".equalsIgnoreCase(userLevel)) userLevel = "Licence";
                    if ("Prepa".equalsIgnoreCase(userLevel)) userLevel = "Cycle préparatoire";
                    if ("Cycle".equalsIgnoreCase(userLevel)) userLevel = "Cycle ingénieur";
                    if ("Mastere".equalsIgnoreCase(userLevel)) userLevel = "Master";
                    
                    loadLibraries();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(LibraryActivity.this, "Failed to load user info", Toast.LENGTH_SHORT).show();
            }
        });

        libraryList.setOnItemClickListener((parent, view, position, id) -> {
            Library selected = libraries.get(position);
            Intent intent = new Intent(this, DeskActivity.class);
            intent.putExtra("libraryId", selected.getLibraryId());
            intent.putExtra("libraryName", selected.getName());
            startActivity(intent);
        });

        logoutBtn.setOnClickListener(v -> {
            auth.signOut();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });

        // Check if admin and show admin button
        usersRef.child(userId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                User user = snapshot.getValue(User.class);
                if (user != null && "admin".equals(user.getRole())) {
                    adminBtn.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });

        adminBtn.setOnClickListener(v -> {
            startActivity(new Intent(this, AdminActivity.class));
        });
    }

    private void loadLibraries() {
        librariesRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                libraries.clear();
                List<String> names = new ArrayList<>();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    Library lib = ds.getValue(Library.class);
                    if (lib != null && lib.getLevel() != null) {
                        String studentLevel = userLevel.trim().toLowerCase();
                        String roomLevels = lib.getLevel().trim().toLowerCase();
                        
                        if (roomLevels.contains(studentLevel)) {
                            lib.setLibraryId(ds.getKey());
                            libraries.add(lib);
                            names.add(lib.getName());
                        }
                    }
                }
                adapter.clear();
                adapter.addAll(names);
                adapter.notifyDataSetChanged();

                if (libraries.isEmpty()) {
                    emptyStateText.setVisibility(View.VISIBLE);
                    libraryList.setVisibility(View.GONE);
                } else {
                    emptyStateText.setVisibility(View.GONE);
                    libraryList.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(LibraryActivity.this, "Database Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                android.util.Log.e("LibraryActivity", "Database Error: " + error.getMessage());
            }
        });
    }
}
