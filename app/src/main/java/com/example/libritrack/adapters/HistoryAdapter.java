package com.example.libritrack.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.libritrack.R;
import com.example.libritrack.models.Reservation;

import java.util.List;

public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.ViewHolder> {

    private final List<Reservation> reservations;

    public HistoryAdapter(List<Reservation> reservations) {
        this.reservations = reservations;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_history, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Reservation res = reservations.get(position);

        holder.tvDesk.setText("📍 " + (res.getDeskId() != null ? res.getDeskId() : "—"));
        holder.tvDate.setText("📅 " + (res.getDate() != null ? res.getDate() : "—"));
        holder.tvTime.setText("🕒 " + (res.getStartTime() != null ? res.getStartTime() : "—")
                + "  •  ⏱ " + res.getDuration() + "h");

        String status = res.getStatus() != null ? res.getStatus() : "inconnu";
        holder.tvStatus.setText(getStatusLabel(status));
        holder.tvStatus.setTextColor(getStatusColor(status, holder));
    }

    @Override
    public int getItemCount() {
        return reservations.size();
    }

    private String getStatusLabel(String status) {
        switch (status) {
            case "completed": return "✅ Terminée";
            case "cancelled": return "❌ Annulée";
            case "active":    return "🟢 Active";
            default:          return "• " + status;
        }
    }

    private int getStatusColor(String status, ViewHolder holder) {
        switch (status) {
            case "completed": return 0xFF2E7D32;  // vert
            case "cancelled": return 0xFFB71C1C;  // rouge
            case "active":    return 0xFF1565C0;  // bleu
            default:          return 0xFF888888;
        }
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvDesk, tvDate, tvTime, tvStatus;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDesk   = itemView.findViewById(R.id.tvHistDesk);
            tvDate   = itemView.findViewById(R.id.tvHistDate);
            tvTime   = itemView.findViewById(R.id.tvHistTime);
            tvStatus = itemView.findViewById(R.id.tvHistStatus);
        }
    }
}
