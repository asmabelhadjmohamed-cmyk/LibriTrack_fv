package com.example.libritrack;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.libritrack.helpers.FirebaseHelper;
import com.example.libritrack.models.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;

public class RegisterActivity extends AppCompatActivity {
    private FirebaseAuth auth;
    private DatabaseReference usersRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        findViewById(R.id.backArrow).setOnClickListener(v -> finish());

        auth = FirebaseAuth.getInstance();
        // Skip app verification to bypass SHA-1 requirements during testing
        auth.getFirebaseAuthSettings().setAppVerificationDisabledForTesting(true);
        usersRef = FirebaseHelper.getUsersRef();

        EditText email = findViewById(R.id.email);
        EditText password = findViewById(R.id.password);
        Spinner levelSpinner = findViewById(R.id.levelSpinner);
        Spinner roleSpinner = findViewById(R.id.roleSpinner);
        Button registerBtn = findViewById(R.id.registerBtn);

        // Setup level spinner
        ArrayAdapter<CharSequence> levelAdapter = ArrayAdapter.createFromResource(this,
                R.array.levels_array, android.R.layout.simple_spinner_item);
        levelAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        levelSpinner.setAdapter(levelAdapter);

        // Setup role spinner
        ArrayAdapter<CharSequence> roleAdapter = ArrayAdapter.createFromResource(this,
                R.array.roles_array, android.R.layout.simple_spinner_item);
        roleAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        roleSpinner.setAdapter(roleAdapter);

        // Toggle levelSpinner visibility based on role selection
        roleSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selectedRole = parent.getItemAtPosition(position).toString();
                if (selectedRole.equals("Administrator")) {
                    levelSpinner.setVisibility(View.GONE);
                } else {
                    levelSpinner.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        registerBtn.setOnClickListener(v -> {
            String e = email.getText().toString().trim();
            String p = password.getText().toString().trim();
            String level = levelSpinner.getSelectedItem().toString();
            String roleSelection = roleSpinner.getSelectedItem().toString();

            if (e.isEmpty() || p.isEmpty() || roleSelection.equals("Select a role")) {
                Toast.makeText(this, "Please fill in email and password and choose a role", Toast.LENGTH_SHORT).show();
                return;
            }

            boolean isAdmin = roleSelection.equals("Administrator");
            if (!isAdmin && level.equals("Select Level")) {
                Toast.makeText(this, "Please select a level for the student", Toast.LENGTH_SHORT).show();
                return;
            }

            String role = isAdmin ? "admin" : "student";
            String finalLevel = isAdmin ? "Admin" : level;

            if (p.length() < 6) {
                Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(e).matches()) {
                Toast.makeText(this, "Invalid email format", Toast.LENGTH_SHORT).show();
                return;
            }

            auth.createUserWithEmailAndPassword(e, p)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            String userId = auth.getCurrentUser().getUid();
                            User user = new User(userId, e, finalLevel, role);
                                    usersRef.child(userId).setValue(user)
                                            .addOnCompleteListener(dbTask -> {
                                                if (dbTask.isSuccessful()) {
                                                    Toast.makeText(this, "Registration successful! Please login.", Toast.LENGTH_SHORT).show();
                                                    auth.signOut(); // logout to force login
                                                    startActivity(new Intent(this, LoginActivity.class));
                                                    finish();
                                                } else {
                                                    Toast.makeText(this, "Failed to save user data", Toast.LENGTH_SHORT).show();
                                                }
                                            })
                                            .addOnFailureListener(e1 -> {
                                                Toast.makeText(this, "Database Error: " + e1.getMessage(), Toast.LENGTH_LONG).show();
                                            });
                        } else {
                            String errorMessage = "Registration Failed";
                            if (task.getException() instanceof com.google.firebase.auth.FirebaseAuthUserCollisionException) {
                                errorMessage = "This email is already registered";
                            } else if (task.getException() instanceof com.google.firebase.auth.FirebaseAuthWeakPasswordException) {
                                errorMessage = "Password is too weak";
                            } else if (task.getException() instanceof com.google.firebase.auth.FirebaseAuthInvalidCredentialsException) {
                                errorMessage = "Invalid email format";
                            } else if (task.getException() != null) {
                                errorMessage = task.getException().getMessage();
                            }
                            Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show();
                        }
                    });
        });
    }
}
