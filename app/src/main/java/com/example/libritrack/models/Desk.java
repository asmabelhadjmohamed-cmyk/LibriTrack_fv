package com.example.libritrack.models;

public class Desk {
    private String deskId;
    private String name; // Display name like "Desk 1"
    private String libraryId;
    private String status; // free, occupied, reserved
    private boolean isAbsent;
    private long absenceStartTime;

    public Desk() {}

    public Desk(String deskId, String name, String libraryId, String status) {
        this.deskId = deskId;
        this.name = name;
        this.libraryId = libraryId;
        this.status = status;
        this.isAbsent = false;
        this.absenceStartTime = 0;
    }

    // Getters and setters
    public String getDeskId() { return deskId; }
    public void setDeskId(String deskId) { this.deskId = deskId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getLibraryId() { return libraryId; }
    public void setLibraryId(String libraryId) { this.libraryId = libraryId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public boolean isAbsent() { return isAbsent; }
    public void setAbsent(boolean absent) { isAbsent = absent; }

    public long getAbsenceStartTime() { return absenceStartTime; }
    public void setAbsenceStartTime(long absenceStartTime) { this.absenceStartTime = absenceStartTime; }
}
