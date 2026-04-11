package com.example.libritrack.helpers;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class FirebaseHelper {
    private static FirebaseDatabase database = FirebaseDatabase.getInstance();
    private static DatabaseReference usersRef = database.getReference("users");
    private static DatabaseReference librariesRef = database.getReference("libraries");
    private static DatabaseReference desksRef = database.getReference("desks");
    private static DatabaseReference reservationsRef = database.getReference("reservations");
    private static DatabaseReference historyRef = database.getReference("history");

    public static DatabaseReference getUsersRef() { return usersRef; }
    public static DatabaseReference getLibrariesRef() { return librariesRef; }
    public static DatabaseReference getDesksRef() { return desksRef; }
    public static DatabaseReference getReservationsRef() { return reservationsRef; }
    public static DatabaseReference getHistoryRef() { return historyRef; }
}
