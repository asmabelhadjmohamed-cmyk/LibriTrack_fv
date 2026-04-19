package com.example.libritrack;

import android.app.AlertDialog;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import androidx.cardview.widget.CardView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.libritrack.adapters.HistoryAdapter;
import com.example.libritrack.helpers.FirebaseHelper;
import com.example.libritrack.models.Desk;
import com.example.libritrack.models.Reservation;
import com.example.libritrack.models.User;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DashboardActivity extends AppCompatActivity {

    // IOT Constants (Simulated: 20s/30s instead of 20m/30m)
    private static final long WARNING_THRESHOLD_MS = 20000; // 20 seconds
    private static final long CANCEL_THRESHOLD_MS  = 30000; // 30 seconds
    
    // Real time would be:
    // private static final long WARNING_THRESHOLD_MS = 20 * 60 * 1000;
    // private static final long CANCEL_THRESHOLD_MS  = 30 * 60 * 1000;

    private FirebaseAuth auth;
    private DatabaseReference usersRef, reservationsRef, historyRef, monitoredDeskRef;
    private ValueEventListener deskAbsenceListener;
    private AlertDialog absenceDialog;
    private boolean isWarningShown = false;
    
    private Handler absenceHandler = new Handler(Looper.getMainLooper());
    private Runnable absenceWarningRunnable;
    private Runnable absenceCancelRunnable;
    private Runnable absenceUiRunnable;
    private long absenceStartTimeMs;
    private boolean isAbsenceTimerRunning = false;

    private Handler expirationHandler = new Handler(Looper.getMainLooper());
    private Runnable expirationRunnable;
    private Runnable expirationUiRunnable;

    private TextView tvWelcome, tvUserLevel, tvCurrentReservation, tvTimerCounter;
    private CardView cardReserver, cardMesReservations, cardHistorique;
    private RecyclerView rvHistory;

    private HistoryAdapter historyAdapter;
    private List<Reservation> historyList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        auth = FirebaseAuth.getInstance();
        usersRef = FirebaseHelper.getUsersRef();
        reservationsRef = FirebaseHelper.getReservationsRef();
        historyRef = FirebaseHelper.getHistoryRef();

        // Check for Notification permission on Android 13+ (API 33+)
        if (Build.VERSION.SDK_INT >= 33) { // Build.VERSION_CODES.TIRAMISU
            if (androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                androidx.core.app.ActivityCompat.requestPermissions(this, new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }

        // Vues
        tvWelcome = findViewById(R.id.tvWelcome);
        tvUserLevel = findViewById(R.id.tvUserLevel);
        tvCurrentReservation = findViewById(R.id.tvCurrentReservation);
        tvTimerCounter = findViewById(R.id.tvTimerCounter);
        cardReserver = findViewById(R.id.cardReserver);
        cardMesReservations = findViewById(R.id.cardMesReservations);
        cardHistorique = findViewById(R.id.cardHistorique);
        rvHistory = findViewById(R.id.rvHistory);

        // RecyclerView historique
        historyAdapter = new HistoryAdapter(historyList);
        rvHistory.setLayoutManager(new LinearLayoutManager(this));
        rvHistory.setAdapter(historyAdapter);

        if (auth.getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        String userId = auth.getCurrentUser().getUid();

        // Charger les infos de l'utilisateur
        usersRef.child(userId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                User user = snapshot.getValue(User.class);
                if (user != null) {
                    String displayName = "Utilisateur";
                    if (user.getEmail() != null && user.getEmail().contains("@")) {
                        displayName = user.getEmail().split("@")[0];
                        // Capitalize first letter
                        displayName = displayName.substring(0, 1).toUpperCase() + displayName.substring(1);
                    }
                    tvWelcome.setText("Hello, " + displayName + " 👋");
                    tvUserLevel.setText("Level: " + (user.getLevel() != null ? user.getLevel() : "—"));

                    if ("admin".equals(user.getRole())) {
                        // Admins should not be on this dashboard
                        startActivity(new Intent(DashboardActivity.this, AdminActivity.class));
                        finish();
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(DashboardActivity.this, "Error loading User: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });

        // Charger la réservation active
        reservationsRef.orderByChild("userId").equalTo(userId)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        boolean found = false;
                        for (DataSnapshot ds : snapshot.getChildren()) {
                            Reservation res = ds.getValue(Reservation.class);
                            if (res != null && "active".equals(res.getStatus())) {
                                tvCurrentReservation.setText(
                                        "📍 " + res.getDeskId() +
                                                "  •  📅 " + res.getDate() +
                                                "  •  🕒 " + res.getStartTime());
                                found = true;

                                MaterialButton btnCheckIn = findViewById(R.id.btnCheckIn);
                                MaterialButton btnCheckOut = findViewById(R.id.btnCheckOut);
                                btnCheckIn.setVisibility(android.view.View.VISIBLE);
                                btnCheckOut.setVisibility(android.view.View.GONE);

                                String currentResId = ds.getKey();
                                stopDeskMonitoring(); // LOCK 1: Kill any background monitoring for reserved desks
                                startExpirationTimer(res, currentResId); // Start Check-in expiration timer (1 hour limit)

                                btnCheckIn.setOnClickListener(v -> {
                                    stopExpirationTimer();
                                    Log.i("IoT_Trace", "✅ [ACTION] L'utilisateur clique sur Check-in pour " + res.getDeskId());
                                    // Make check-in
                                    FirebaseHelper.getDesksRef().child(res.getDeskId()).child("status").setValue("occupied")
                                            .addOnCompleteListener(deskTask -> {
                                                if (!deskTask.isSuccessful()) {
                                                    String err = deskTask.getException() != null ? deskTask.getException().getMessage() : "Unknown Error";
                                                    Log.e("IoT_Trace", "❌ [ERREUR] Check-in: Mise à jour du bureau échouée: " + err);
                                                    Toast.makeText(DashboardActivity.this, "Check-in: Desk update failed: " + err, Toast.LENGTH_LONG).show();
                                                } else {
                                                    Log.i("IoT_Trace", "✅ [SUCCÈS] Check-in validé dans Firebase. L'IoT doit maintenant prendre le relais !");
                                                    Toast.makeText(DashboardActivity.this, "Check-in successful!", Toast.LENGTH_SHORT).show();
                                                }
                                            });
                                    reservationsRef.child(ds.getKey()).child("status").setValue("checked-in");
                                    reservationsRef.child(ds.getKey()).child("checkIn").setValue(true);
                                });
                                break;
                            } else if (res != null && "checked-in".equals(res.getStatus())) {
                                tvCurrentReservation.setText(
                                        "✅ Occupying " + (res.getDeskId()) + " (In progress)");
                                found = true;

                                MaterialButton btnCheckIn = findViewById(R.id.btnCheckIn);
                                MaterialButton btnCheckOut = findViewById(R.id.btnCheckOut);
                                    btnCheckIn.setVisibility(android.view.View.GONE);
                                    btnCheckOut.setVisibility(android.view.View.VISIBLE);

                                 String currentResId = ds.getKey();
                                    stopExpirationTimer(); // Ensure expiration is stopped
                                    startDeskMonitoring(res.getDeskId(), res, currentResId);

                                btnCheckOut.setOnClickListener(v -> {
                                    Log.i("IoT_Trace", "👋 [ACTION] L'utilisateur clique sur Check-out manuel");
                                    stopDeskMonitoring();
                                    // Check-out logic
                                    FirebaseHelper.getDesksRef().child(res.getDeskId()).child("status").setValue("free")
                                            .addOnCompleteListener(deskTask -> {
                                                if (!deskTask.isSuccessful()) {
                                                    String err = deskTask.getException() != null ? deskTask.getException().getMessage() : "Unknown Error";
                                                    Log.e("IoT_Trace", "❌ [ERREUR] Check-out: Mise à jour du bureau échouée: " + err);
                                                    Toast.makeText(DashboardActivity.this, "Check-out: Desk update failed: " + err, Toast.LENGTH_LONG).show();
                                                } else {
                                                    Log.i("IoT_Trace", "✅ [SUCCÈS] Check-out terminé, bureau libéré.");
                                                    Toast.makeText(DashboardActivity.this, "Check-out successful!", Toast.LENGTH_SHORT).show();
                                                }
                                            });
                                    reservationsRef.child(currentResId).child("status").setValue("completed");
                                    // Move to history
                                    FirebaseHelper.getHistoryRef().child(currentResId).setValue(res);
                                    reservationsRef.child(currentResId).removeValue();
                                });
                                break;
                            }
                        }
                        if (!found) {
                            stopDeskMonitoring();
                            stopExpirationTimer();
                            tvCurrentReservation.setText("No active reservation");
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(DashboardActivity.this, "Error loading reservations: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });

        // Charger l'historique de l'étudiant connecté
        historyRef.orderByChild("userId").equalTo(userId)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        historyList.clear();
                        for (DataSnapshot ds : snapshot.getChildren()) {
                            Reservation res = ds.getValue(Reservation.class);
                            if (res != null) {
                                // Add to beginning for newest first
                                historyList.add(0, res);
                            }
                        }
                        historyAdapter.notifyDataSetChanged();
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(DashboardActivity.this, "Error loading history: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });

        // Navigation Panneaux
        cardReserver.setOnClickListener(v -> startActivity(new Intent(this, LibraryActivity.class)));

        cardMesReservations.setOnClickListener(v -> startActivity(new Intent(this, MyReservationActivity.class)));

        cardHistorique.setOnClickListener(v -> {
            // Le RecyclerView est déjà visible en bas, on scroll vers lui
            rvHistory.smoothScrollToPosition(0);
            Toast.makeText(this, "Check your history below", Toast.LENGTH_SHORT).show();
        });

        // Bouton déconnexion dans la toolbar
        findViewById(R.id.btnLogout).setOnClickListener(v -> {
            stopDeskMonitoring();
            stopExpirationTimer();
            auth.signOut();
            startActivity(new Intent(this, LoginActivity.class));
            finishAffinity();
        });
    }

    private void startExpirationTimer(Reservation res, String resId) {
        stopExpirationTimer(); // clear previous
        
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
            Date resDate = sdf.parse(res.getDate() + " " + res.getStartTime());
            if (resDate == null) return;
            
            long startTimeMs = resDate.getTime();
            // --- TEST RAPIDE --- 
            // On donne 30 secondes à partir de MAINTENANT pour cliquer sur Check-in
            long expireTimeMs = System.currentTimeMillis() + (30 * 1000); 
            long now = System.currentTimeMillis();
            
            if (now >= expireTimeMs) {
                expireReservation(res, resId);
            } else {
                long delay = expireTimeMs - now;
                expirationRunnable = () -> expireReservation(res, resId);
                expirationHandler.postDelayed(expirationRunnable, delay);
                updateExpirationUi(expireTimeMs);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    private void updateExpirationUi(long expireTimeMs) {
        long now = System.currentTimeMillis();
        long remaining = expireTimeMs - now;
        if (remaining > 0) {
            long sec = remaining / 1000;
            tvTimerCounter.setVisibility(android.view.View.VISIBLE);
            tvTimerCounter.setTextColor(android.graphics.Color.parseColor("#F59E0B"));
            tvTimerCounter.setText("⏳ Expiration Check-in : " + sec + "s");
            
            expirationUiRunnable = () -> updateExpirationUi(expireTimeMs);
            expirationHandler.postDelayed(expirationUiRunnable, 1000);
        } else {
            tvTimerCounter.setVisibility(android.view.View.GONE);
        }
    }
    
    private void stopExpirationTimer() {
        if (expirationRunnable != null) {
            expirationHandler.removeCallbacks(expirationRunnable);
            expirationRunnable = null;
        }
        if (expirationUiRunnable != null) {
            expirationHandler.removeCallbacks(expirationUiRunnable);
            expirationUiRunnable = null;
        }
        if (tvTimerCounter != null) {
            tvTimerCounter.setVisibility(android.view.View.GONE);
        }
    }

    private void expireReservation(Reservation res, String resId) {
        if (!"active".equals(res.getStatus())) return;
        
        FirebaseHelper.getDesksRef().child(res.getDeskId()).child("status").setValue("free");
        res.setStatus("expired");
        FirebaseHelper.getHistoryRef().child(resId).setValue(res);
        reservationsRef.child(resId).removeValue();
        
        Toast.makeText(this, "Reservation expiree (Pas de check-in dans les 1h).", Toast.LENGTH_LONG).show();
    }

    private void handleAbsence(long duration, Reservation res, String resId) {
        // Obsolete function - keeping empty signature just in case it's called elsewhere, 
        // though logic is now entirely inside startAbsenceTimers directly.
    }
    
    private void startAbsenceTimers(Reservation currentRes, String resId) {
        if (isAbsenceTimerRunning) return;
        Log.d("IoT_Trace", "⚠️ Démarrage des chronomètres locaux d'absence !");
        isAbsenceTimerRunning = true;
        absenceStartTimeMs = System.currentTimeMillis();
        
        long WARNING_DELAY_MS = 20 * 1000; // 20 secondes pour le déclenchement de la notification
        long CANCEL_DELAY_MS = 30 * 1000;  // 30 secondes au total (donc 10s après la notification) pour l'annulation
        
        absenceWarningRunnable = () -> {
            Log.d("IoT_Trace", "🕒 20 secondes ont passé : Déclenchement de l'alarme sonore !");
            if (!isWarningShown && "checked-in".equals(currentRes.getStatus())) {
                showAbsenceWarningDialog();
                showPushNotificationPro("⚠️ Alerte d'Absence", "Retournez à votre bureau sous 10 s (Démo), sinon votre réservation sera annulée.");
            }
        };
        
        absenceCancelRunnable = () -> {
            Log.d("IoT_Trace", "🕒 30 secondes ont passé : Annulation de la réservation !");
            autoCancelReservation(currentRes, resId);
        };
        
        absenceHandler.postDelayed(absenceWarningRunnable, WARNING_DELAY_MS);
        absenceHandler.postDelayed(absenceCancelRunnable, CANCEL_DELAY_MS);
        
        updateAbsenceUi();
    }
    
    private void updateAbsenceUi() {
        if (!isAbsenceTimerRunning) return;
        
        long now = System.currentTimeMillis();
        long elapsed = now - absenceStartTimeMs;
        long sec = elapsed / 1000;
        
        tvTimerCounter.setVisibility(android.view.View.VISIBLE);
        tvTimerCounter.setTextColor(android.graphics.Color.parseColor("#EF4444"));
        tvTimerCounter.setText("🚨 Absent depuis : " + sec + "s");
        
        absenceUiRunnable = () -> updateAbsenceUi();
        absenceHandler.postDelayed(absenceUiRunnable, 1000);
    }
    
    private void stopAbsenceTimers() {
        if (!isAbsenceTimerRunning) return;
        Log.d("IoT_Trace", "✅ Arrêt des chronomètres d'absence (Retour au bureau ou fin).");
        if (absenceWarningRunnable != null) {
            absenceHandler.removeCallbacks(absenceWarningRunnable);
        }
        if (absenceCancelRunnable != null) {
            absenceHandler.removeCallbacks(absenceCancelRunnable);
        }
        if (absenceUiRunnable != null) {
            absenceHandler.removeCallbacks(absenceUiRunnable);
            absenceUiRunnable = null;
        }
        if (tvTimerCounter != null) {
            tvTimerCounter.setVisibility(android.view.View.GONE);
        }
        isAbsenceTimerRunning = false;
        resetAbsenceStatus();
    }

    private void startDeskMonitoring(String deskId, Reservation currentRes, String resId) {
        if (monitoredDeskRef != null) return; // Already monitoring
        Log.d("IoT_Trace", "🔗 Connexion au capteur IoT pour le bureau: " + deskId);

        monitoredDeskRef = FirebaseHelper.getDesksRef().child(deskId);
        deskAbsenceListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Desk desk = snapshot.getValue(Desk.class);
                if (desk != null) {
                    Log.d("IoT_Trace", "📡 Mise à jour Firebase reçue -> isAbsent: " + desk.isAbsent());
                    if (desk.isAbsent()) {
                        startAbsenceTimers(currentRes, resId);
                    } else {
                        stopAbsenceTimers();
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("IoT_Trace", "❌ Erreur de lecture Firebase: " + error.getMessage());
            }
        };
        monitoredDeskRef.addValueEventListener(deskAbsenceListener);
    }

    private void showAbsenceWarningDialog() {
        if (isFinishing()) return;
        isWarningShown = true;
        
        try {
            Uri notification = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            Ringtone r = RingtoneManager.getRingtone(getApplicationContext(), notification);
            if (r != null) r.play();
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("⚠️ Alerte d'Absence")
               .setMessage("Retournez à votre bureau sous 10 s (Démo), sinon votre réservation sera annulée.")
               .setPositiveButton("Je suis de retour", (dialog, which) -> {
                   isWarningShown = false;
                   // The IOT sensor should detect return and set isAbsent to false
               })
               .setCancelable(false);
        
        absenceDialog = builder.show();
    }

    private void autoCancelReservation(Reservation res, String resId) {
        // LOCK 3: Only cancel if already checked-in
        if (!"checked-in".equals(res.getStatus())) {
            stopDeskMonitoring();
            return;
        }

        Log.i("IoT_Trace", "🛑 [IoT TIMEOUT] L'étudiant est resté absent trop longtemps. Annulation de la réservation " + resId);

        if (absenceDialog != null && absenceDialog.isShowing()) {
            absenceDialog.dismiss();
        }
        
        // Update Desk
        FirebaseHelper.getDesksRef().child(res.getDeskId()).child("status").setValue("free");
        FirebaseHelper.getDesksRef().child(res.getDeskId()).child("isAbsent").setValue(false);
        
        // Update History
        res.setStatus("auto-cancelled");
        FirebaseHelper.getHistoryRef().child(resId).setValue(res);
        
        // Remove active reservation
        reservationsRef.child(resId).removeValue();
        
        stopDeskMonitoring();
        
        Toast.makeText(this, "Reservation cancelled automatically due to absence.", Toast.LENGTH_LONG).show();
    }

    private void resetAbsenceStatus() {
        if (absenceDialog != null && absenceDialog.isShowing()) {
            absenceDialog.dismiss();
        }
        isWarningShown = false;
    }

    private void stopDeskMonitoring() {
        if (monitoredDeskRef != null && deskAbsenceListener != null) {
            monitoredDeskRef.removeEventListener(deskAbsenceListener);
        }
        monitoredDeskRef = null;
        deskAbsenceListener = null;
        stopAbsenceTimers();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopDeskMonitoring();
        stopExpirationTimer();
    }

    private void showPushNotificationPro(String title, String message) {
        NotificationManager notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        String channelId = "LIBRITRACK_PRO_NOTIF";
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = "LibriTrack Alerts";
            String description = "Alertes de réservation et d'absence";
            int importance = NotificationManager.IMPORTANCE_HIGH;
            NotificationChannel channel = new NotificationChannel(channelId, name, importance);
            channel.setDescription(description);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }

        Intent intent = new Intent(this, DashboardActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent pendingIntent;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            pendingIntent = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE);
        } else {
            pendingIntent = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT);
        }

        Uri soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, channelId)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle(title)
                .setContentText(message)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setSound(soundUri)
                .setVibrate(new long[]{0, 500, 200, 500})
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        if (notificationManager != null) {
            notificationManager.notify((int) System.currentTimeMillis(), builder.build());
        }
    }
}
