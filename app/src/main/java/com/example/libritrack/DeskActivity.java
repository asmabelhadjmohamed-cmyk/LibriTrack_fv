package com.example.libritrack;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.libritrack.adapters.DeskAdapter;
import com.example.libritrack.helpers.FirebaseHelper;
import com.example.libritrack.models.Desk;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class DeskActivity extends AppCompatActivity {
    private DatabaseReference desksRef;
    private List<Desk> desks = new ArrayList<>();
    private DeskAdapter adapter;
    private String libraryId, libraryName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_desk);
        findViewById(R.id.backArrow).setOnClickListener(v -> finish());

        libraryId = getIntent().getStringExtra("libraryId");
        libraryName = getIntent().getStringExtra("libraryName");

        TextView title = findViewById(R.id.title);
        title.setText(libraryName);

        RecyclerView recyclerView = findViewById(R.id.deskRecyclerView);
        Button backBtn = findViewById(R.id.backBtn);
        Button myReservationBtn = findViewById(R.id.myReservationBtn);

        recyclerView.setLayoutManager(new GridLayoutManager(this, 4)); // 4 columns
        adapter = new DeskAdapter(desks, this::onDeskClick);
        recyclerView.setAdapter(adapter);

        desksRef = FirebaseHelper.getDesksRef();

        loadDesks();

        backBtn.setOnClickListener(v -> finish());

        myReservationBtn.setOnClickListener(v -> {
            startActivity(new Intent(this, MyReservationActivity.class));
        });
    }

    private void loadDesks() {
        desksRef.orderByChild("libraryId").equalTo(libraryId).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                desks.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    Desk desk = ds.getValue(Desk.class);
                    if (desk != null) {
                        desk.setDeskId(ds.getKey());
                        desks.add(desk);
                    }
                }
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(DeskActivity.this, "Failed to load desks", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void onDeskClick(Desk desk) {
        if ("free".equals(desk.getStatus())) {
            Intent intent = new Intent(this, ReservationActivity.class);
            intent.putExtra("deskId", desk.getDeskId());
            intent.putExtra("libraryId", libraryId);
            startActivity(intent);
        } else {
            Toast.makeText(this, "Desk is currently occupied", Toast.LENGTH_SHORT).show();
        }
    }
}
