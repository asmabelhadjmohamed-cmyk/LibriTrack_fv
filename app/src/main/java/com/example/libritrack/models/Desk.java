package com.example.libritrack.models;

public class Desk {
    private String deskId;
    private String libraryId;
    private String status; // free, occupied, reserved

    public Desk() {}

    public Desk(String deskId, String libraryId, String status) {
        this.deskId = deskId;
        this.libraryId = libraryId;
        this.status = status;
    }

    // Getters and setters
    public String getDeskId() { return deskId; }
    public void setDeskId(String deskId) { this.deskId = deskId; }

    public String getLibraryId() { return libraryId; }
    public void setLibraryId(String libraryId) { this.libraryId = libraryId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
