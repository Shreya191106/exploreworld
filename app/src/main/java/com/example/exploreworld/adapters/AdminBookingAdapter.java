package com.example.exploreworld.adapters;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CenterCrop;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.example.exploreworld.R;
import com.example.exploreworld.databinding.ViewholderAdminBookingBinding;
import com.example.exploreworld.domain.BookingModel;

import java.util.ArrayList;

public class AdminBookingAdapter extends RecyclerView.Adapter<AdminBookingAdapter.ViewHolder> {
    private ArrayList<BookingModel> list;
    private Context context;
    private OnBookingClickListener listener; // ✅ १. लिसनर व्हेरिएबल

    // ✅ २. लिसनर इंटरफेस (जो ॲक्टिव्हिटीमधून मेथड कॉल करेल)
    public interface OnBookingClickListener {
        void onBookingClick(BookingModel booking);
    }

    // ✅ ३. कन्स्ट्रक्टर अपडेट (आता हा २ ऑर्ग्युमेंट्स घेईल)
    public AdminBookingAdapter(ArrayList<BookingModel> list, OnBookingClickListener listener) {
        this.list = list;
        this.listener = listener;
    }

    public void updateList(ArrayList<BookingModel> newList) {
        this.list = newList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        context = parent.getContext();
        ViewholderAdminBookingBinding binding = ViewholderAdminBookingBinding.inflate(LayoutInflater.from(context), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        BookingModel item = list.get(position);

        holder.binding.titleTxt.setText(item.getTitle());
        holder.binding.userNameTxt.setText("User: " + (item.getUserName() != null ? item.getUserName() : "Guest"));
        holder.binding.dateTxt.setText("📅 " + item.getDate());
        holder.binding.priceTxt.setText("₹" + String.format("%,.0f", item.getTotalAmount()));

        // पॅकेज इमेज लोडिंग
        Glide.with(context)
                .load(item.getPicPath())
                .transform(new CenterCrop(), new RoundedCorners(24))
                .placeholder(R.drawable.app_logo)
                .into(holder.binding.pic);

        // स्टेटस बॅज कलर कोडिंग
        String status = item.getStatus() != null ? item.getStatus() : "Pending";
        holder.binding.statusTxt.setText(status.toUpperCase());

        if ("Confirmed".equalsIgnoreCase(status)) {
            holder.binding.statusTxt.setTextColor(Color.parseColor("#2E7D32"));
            holder.binding.statusTxt.setBackgroundResource(R.drawable.bg_green_status);
        } else if ("Cancelled".equalsIgnoreCase(status)) {
            holder.binding.statusTxt.setTextColor(Color.parseColor("#C62828"));
            holder.binding.statusTxt.setBackgroundResource(R.drawable.bg_red_status);
        } else {
            holder.binding.statusTxt.setTextColor(Color.parseColor("#EF6C00"));
            holder.binding.statusTxt.setBackgroundResource(R.drawable.bg_yellow_status);
        }

        // कॉल बटन
        holder.binding.callBtn.setOnClickListener(v -> {
            if (item.getUserPhone() != null) {
                Intent intent = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + item.getUserPhone()));
                context.startActivity(intent);
            }
        });

        // व्हाट्सॲप बटन
        holder.binding.whatsappBtn.setOnClickListener(v -> {
            if (item.getUserPhone() != null) {
                String wpUrl = "https://api.whatsapp.com/send?phone=91" + item.getUserPhone() +
                        "&text=Hello " + item.getUserName() + ", regarding your booking for " + item.getTitle();
                context.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(wpUrl)));
            }
        });

        // ✅ ४. कार्डवर क्लिक केल्यावर ॲक्टिव्हिटीमधील डायलॉग उघडणे
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onBookingClick(item);
            }
        });
    }

    @Override
    public int getItemCount() { return list.size(); }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ViewholderAdminBookingBinding binding;
        public ViewHolder(ViewholderAdminBookingBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}