package com.example.libritrack;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.libritrack.helpers.FirebaseHelper;
import com.example.libritrack.models.Reservation;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class TestReservationActivity extends AppCompatActivity {

    private TextView tvLog;
    private Button btnCreateTest, btnVerify, btnClean;
    private ProgressBar progressBar;
    private DatabaseReference reservationsRef;
    private FirebaseAuth auth;
    private String testReservationId = null;

    // ─── Données statiques de test ───────────────────────────────────────────
    private static final String TEST_DESK_ID    = "lib_lic_92780_desk_2";
    private static final String TEST_DATE       = getTomorrowDate();
    private static final String TEST_START_TIME = "09:00";
    private static final int    TEST_DURATION   = 2;  // heures
    private static final String TEST_STATUS     = "active";
    // ─────────────────────────────────────────────────────────────────────────

    private static String getTomorrowDate() {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, 1);
        return new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.getTime());
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        auth = FirebaseAuth.getInstance();
        reservationsRef = FirebaseHelper.getReservationsRef();

        buildUI();
        log("✅ TestReservationActivity démarré");
        log("👤 User connecté : " + (auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : "AUCUN — non connecté !"));
        log("─────────────────────────────────");
        log("📋 Données du test statique :");
        log("   • Desk ID    : " + TEST_DESK_ID);
        log("   • Date       : " + TEST_DATE);
        log("   • Heure      : " + TEST_START_TIME);
        log("   • Durée      : " + TEST_DURATION + "h");
        log("   • Statut     : " + TEST_STATUS);
        log("─────────────────────────────────");
        log("→ Appuyez sur [CRÉER RÉSERVATION TEST] pour injecter dans Firebase");
    }

    // ─── CRÉER RÉSERVATION STATIQUE ──────────────────────────────────────────
    private void createStaticReservation() {
        if (auth.getCurrentUser() == null) {
            log("❌ ERREUR : Aucun utilisateur connecté. Connectez-vous d'abord.");
            return;
        }

        if (auth.getCurrentUser() == null) {
            log("❌ ERREUR : Aucun utilisateur connecté.");
            return;
        }
        String userId = auth.getCurrentUser().getUid();
        testReservationId = reservationsRef.push().getKey();

        if (testReservationId == null) {
            log("❌ ERREUR : Impossible de générer un ID Firebase.");
            return;
        }

        log("\n⏳ Création de la réservation en cours...");
        log("   ID généré : " + testReservationId);
        progressBar.setVisibility(View.VISIBLE);
        btnCreateTest.setEnabled(false);

        Reservation reservation = new Reservation(
                testReservationId,
                userId,
                TEST_DESK_ID,
                TEST_DATE,
                TEST_START_TIME,
                TEST_DURATION,
                TEST_STATUS,
                false
        );

        reservationsRef.child(testReservationId).setValue(reservation)
                .addOnCompleteListener(task -> {
                    progressBar.setVisibility(View.GONE);
                    btnCreateTest.setEnabled(true);
                    if (task.isSuccessful()) {
                        log("✅ SUCCÈS : Réservation créée dans Firebase !");
                        log("   → Chemin : reservations/" + testReservationId);
                        log("\n→ Appuyez sur [VÉRIFIER] pour lire depuis Firebase");
                        btnVerify.setEnabled(true);
                        btnClean.setEnabled(true);
                    } else {
                        String err = task.getException() != null ? task.getException().getMessage() : "Erreur inconnue";
                        log("❌ ÉCHEC création : " + err);
                    }
                });
    }

    // ─── VÉRIFIER DEPUIS FIREBASE ────────────────────────────────────────────
    private void verifyReservation() {
        if (testReservationId == null) {
            log("⚠️  Aucune réservation test créée. Créez-en une d'abord.");
            return;
        }

        log("\n⏳ Lecture depuis Firebase...");
        progressBar.setVisibility(View.VISIBLE);

        reservationsRef.child(testReservationId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                progressBar.setVisibility(View.GONE);
                if (snapshot.exists()) {
                    Reservation res = snapshot.getValue(Reservation.class);
                    if (res != null) {
                        log("✅ VÉRIFIÉ — Réservation trouvée dans Firebase :");
                        log("   • ID          : " + res.getReservationId());
                        log("   • userId       : " + res.getUserId());
                        log("   • deskId       : " + res.getDeskId());
                        log("   • date         : " + res.getDate());
                        log("   • startTime    : " + res.getStartTime());
                        log("   • duration     : " + res.getDuration() + "h");
                        log("   • status       : " + res.getStatus());
                        log("   • checkIn      : " + res.isCheckIn());

                        // Vérifications assertions
                        log("\n🔎 Assertions de vérification :");
                        assertField("deskId",    res.getDeskId(),                  TEST_DESK_ID);
                        assertField("date",      res.getDate(),                    TEST_DATE);
                        assertField("startTime", res.getStartTime(),               TEST_START_TIME);
                        assertField("duration",  String.valueOf(res.getDuration()), String.valueOf(TEST_DURATION));
                        assertField("status",    res.getStatus(),                  TEST_STATUS);
                        assertField("checkIn",   String.valueOf(res.isCheckIn()),  "false");
                    } else {
                        log("❌ Snapshot existe mais la désérialisation a échoué (champs incorrects ?)");
                    }
                } else {
                    log("❌ Réservation introuvable dans Firebase — vérifiez les règles Realtime DB.");
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                progressBar.setVisibility(View.GONE);
                log("❌ Lecture annulée : " + error.getMessage());
            }
        });
    }

    private void assertField(String field, String actual, String expected) {
        if (expected.equals(actual)) {
            log("   ✅ " + field + " = \"" + actual + "\"");
        } else {
            log("   ❌ " + field + " attendu=\"" + expected + "\" reçu=\"" + actual + "\"");
        }
    }

    // ─── NETTOYER LA RÉSERVATION TEST ────────────────────────────────────────
    private void cleanTestReservation() {
        if (testReservationId == null) {
            log("⚠️  Rien à nettoyer.");
            return;
        }

        log("\n⏳ Suppression de la réservation test...");
        progressBar.setVisibility(View.VISIBLE);

        reservationsRef.child(testReservationId).removeValue()
                .addOnCompleteListener(task -> {
                    progressBar.setVisibility(View.GONE);
                    if (task.isSuccessful()) {
                        log("🗑️  Réservation test supprimée de Firebase.");
                        log("   ID supprimé : " + testReservationId);
                        testReservationId = null;
                        btnVerify.setEnabled(false);
                        btnClean.setEnabled(false);
                    } else {
                        String err = task.getException() != null ? task.getException().getMessage() : "Erreur";
                        log("❌ Échec suppression : " + err);
                    }
                });
    }

    // ─── LOG HELPER ──────────────────────────────────────────────────────────
    private void log(String msg) {
        tvLog.append(msg + "\n");
    }

    // ─── CONSTRUCTION UI PROGRAMMATIQUE ──────────────────────────────────────
    private void buildUI() {
        int BG       = 0xFF0F172A;
        int CARD     = 0xFF1E293B;
        int ACCENT   = 0xFF06B6D4;
        int WHITE    = 0xFFFFFFFF;
        int RED      = 0xFFEF4444;
        int GREEN    = 0xFF22C55E;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(40, 60, 40, 40);

        // Titre
        TextView title = new TextView(this);
        title.setText("🧪 Test Réservation");
        title.setTextSize(22f);
        title.setTextColor(ACCENT);
        title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        title.setPadding(0, 0, 0, 24);
        root.addView(title);

        // Boutons
        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);

        btnCreateTest = makeBtn("📝 CRÉER TEST", GREEN);
        btnVerify     = makeBtn("🔍 VÉRIFIER", ACCENT);
        btnClean      = makeBtn("🗑️ NETTOYER", RED);

        btnVerify.setEnabled(false);
        btnClean.setEnabled(false);

        btnCreateTest.setOnClickListener(v -> createStaticReservation());
        btnVerify.setOnClickListener(v -> verifyReservation());
        btnClean.setOnClickListener(v -> cleanTestReservation());

        LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        btnParams.setMargins(4, 0, 4, 16);
        btnRow.addView(btnCreateTest, btnParams);
        btnRow.addView(btnVerify, btnParams);
        btnRow.addView(btnClean, btnParams);
        root.addView(btnRow);

        // ProgressBar
        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setIndeterminate(true);
        progressBar.setVisibility(View.GONE);
        progressBar.setPadding(0, 0, 0, 12);
        root.addView(progressBar);

        // Zone de log avec scroll
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(CARD);

        tvLog = new TextView(this);
        tvLog.setTextColor(WHITE);
        tvLog.setTextSize(12f);
        tvLog.setTypeface(android.graphics.Typeface.MONOSPACE);
        tvLog.setPadding(24, 20, 24, 20);
        tvLog.setLineSpacing(4f, 1f);

        scrollView.addView(tvLog);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        root.addView(scrollView, scrollParams);

        setContentView(root);
    }

    private Button makeBtn(String text, int color) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextColor(0xFF0F172A);
        btn.setBackgroundColor(color);
        btn.setTextSize(11f);
        btn.setPadding(8, 8, 8, 8);
        return btn;
    }
}
