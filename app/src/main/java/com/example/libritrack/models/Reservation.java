package com.example.libritrack.models;

public class Reservation {
    private String reservationId;
    private String userId;
    private String deskId;
    private String date; // YYYY-MM-DD
    private String startTime; // HH:MM
    private int duration; // hours
    private String status; // active, completed, cancelled
    private boolean checkIn;

    public Reservation() {}

    public Reservation(String reservationId, String userId, String deskId, String date, String startTime, int duration, String status, boolean checkIn) {
        this.reservationId = reservationId;
        this.userId = userId;
        this.deskId = deskId;
        this.date = date;
        this.startTime = startTime;
        this.duration = duration;
        this.status = status;
        this.checkIn = checkIn;
    }

    // Getters and setters
    public String getReservationId() { return reservationId; }
    public void setReservationId(String reservationId) { this.reservationId = reservationId; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getDeskId() { return deskId; }
    public void setDeskId(String deskId) { this.deskId = deskId; }

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }

    public int getDuration() { return duration; }
    public void setDuration(int duration) { this.duration = duration; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public boolean isCheckIn() { return checkIn; }
    public void setCheckIn(boolean checkIn) { this.checkIn = checkIn; }
}
