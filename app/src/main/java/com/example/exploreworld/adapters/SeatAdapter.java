package com.example.exploreworld.adapters;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.exploreworld.R;
import com.example.exploreworld.domain.SeatModel;
import java.util.ArrayList;

public class SeatAdapter extends RecyclerView.Adapter<SeatAdapter.ViewHolder> {
    private ArrayList<SeatModel> list;
    private OnSeatSelectedListener listener;
    private int maxSelection;
    private int currentSelected = 0;

    public interface OnSeatSelectedListener {
        void onSeatClick(SeatModel seat, boolean isSelected);
    }

    public SeatAdapter(ArrayList<SeatModel> list, int maxSelection, OnSeatSelectedListener listener) {
        this.list = list;
        this.maxSelection = maxSelection;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.viewholder_seat, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        SeatModel seat = list.get(position);

        // १. रस्ता (Aisle) फिक्स: जर नाव 'aisle' असेल तर गायब करा, नसेल तर १००% दिसेलच
        if (seat.getName().equalsIgnoreCase("aisle")) {
            holder.seatImg.setVisibility(View.INVISIBLE);
            holder.itemView.setClickable(false);
            return;
        } else {
            holder.seatImg.setVisibility(View.VISIBLE); // सीट दिसायलाच हवी
            holder.itemView.setClickable(true);
        }

        // २. कलर लॉजिक (Force Color Update)
        // इमेज आयकॉन सेट करणे
        holder.seatImg.setImageResource(R.drawable.ic_seat_available);

        if (seat.getStatus() == 1) {
            // निवडलेली सीट (Selected) -> पिवळा रंग (Yellow)
            holder.seatImg.setColorFilter(Color.parseColor("#FFC107"));
        } else if (seat.getStatus() == 2) {
            // बुक झालेली सीट (Booked) -> लाल रंग (Red)
            holder.seatImg.setColorFilter(Color.parseColor("#F44336"));
        } else {
            // उपलब्ध सीट (Available) -> कोणताही रंग नको (Default Grey/White)
            holder.seatImg.setColorFilter(null);
        }

        // ३. क्लिक इव्हेंट
        holder.itemView.setOnClickListener(v -> {
            if (seat.getStatus() == 2) return; // आधीच लाल असेल तर क्लिक होणार नाही

            if (seat.getStatus() == 1) {
                // अन-सिलेक्ट करणे
                seat.setStatus(0);
                currentSelected--;
                listener.onSeatClick(seat, false);
            } else if (currentSelected < maxSelection) {
                // सिलेक्ट करणे
                seat.setStatus(1);
                currentSelected++;
                listener.onSeatClick(seat, true);
            } else {
                // जर युजर जास्त सीट्स निवडत असेल
                android.widget.Toast.makeText(v.getContext(), "Limit: " + maxSelection + " seats only", android.widget.Toast.LENGTH_SHORT).show();
            }

            // हा बदल लगेच स्क्रीनवर दिसायला हवा म्हणून:
            notifyItemChanged(position);
        });
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView seatImg;
        public ViewHolder(View v) {
            super(v);
            seatImg = v.findViewById(R.id.seatImg);
        }
    }
}