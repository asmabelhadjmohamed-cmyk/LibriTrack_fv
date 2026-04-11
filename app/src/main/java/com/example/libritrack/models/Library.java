package com.example.libritrack.models;

public class Library {
    private String libraryId;
    private String name;
    private String level; // Licence, Mastere, etc.
    private int closingHour; // e.g., 18 for 6 PM

    public Library() {}

    public Library(String libraryId, String name, String level, int closingHour) {
        this.libraryId = libraryId;
        this.name = name;
        this.level = level;
        this.closingHour = closingHour;
    }

    // Getters and setters
    public String getLibraryId() { return libraryId; }
    public void setLibraryId(String libraryId) { this.libraryId = libraryId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }

    public int getClosingHour() { return closingHour; }
    public void setClosingHour(int closingHour) { this.closingHour = closingHour; }
}
