package com.example.libritrack.adapters;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.libritrack.R;
import com.example.libritrack.models.Desk;

import java.util.List;

public class DeskAdapter extends RecyclerView.Adapter<DeskAdapter.DeskViewHolder> {
    private List<Desk> desks;
    private OnDeskClickListener listener;

    public interface OnDeskClickListener {
        void onDeskClick(Desk desk);
    }

    public DeskAdapter(List<Desk> desks, OnDeskClickListener listener) {
        this.desks = desks;
        this.listener = listener;
    }

    @NonNull
    @Override
    public DeskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_desk, parent, false);
        return new DeskViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DeskViewHolder holder, int position) {
        Desk desk = desks.get(position);
        holder.deskIdText.setText(desk.getDeskId());

        switch (desk.getStatus()) {
            case "free":
                holder.itemView.setBackgroundColor(Color.GREEN);
                break;
            case "occupied":
                holder.itemView.setBackgroundColor(Color.RED);
                break;
            case "reserved":
                holder.itemView.setBackgroundColor(Color.YELLOW);
                break;
        }

        holder.itemView.setOnClickListener(v -> listener.onDeskClick(desk));
    }

    @Override
    public int getItemCount() {
        return desks.size();
    }

    static class DeskViewHolder extends RecyclerView.ViewHolder {
        TextView deskIdText;

        public DeskViewHolder(@NonNull View itemView) {
            super(itemView);
            deskIdText = itemView.findViewById(R.id.deskIdText);
        }
    }
}
