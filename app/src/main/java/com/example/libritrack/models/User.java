package com.example.libritrack.models;

public class User {
    private String userId;
    private String email;
    private String level; // Licence, Prepa, Cycle, Mastere, Doctorat
    private String role; // student, admin

    public User() {}

    public User(String userId, String email, String level, String role) {
        this.userId = userId;
        this.email = email;
        this.level = level;
        this.role = role;
    }

    // Getters and setters
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
}
