package com.example.exploreworld.adapters;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.exploreworld.R;
import com.example.exploreworld.activities.MyBookingsActivity;
import com.example.exploreworld.activities.TicketActivity;
import com.example.exploreworld.databinding.ViewholderBookingBinding;
import com.example.exploreworld.domain.BookingModel;

import java.util.ArrayList;

public class BookingAdapter extends RecyclerView.Adapter<BookingAdapter.ViewHolder> {
    private ArrayList<BookingModel> list;
    private boolean isAdmin;
    private Context context;

    public BookingAdapter(ArrayList<BookingModel> list, boolean isAdmin) {
        this.list = list;
        this.isAdmin = isAdmin;
    }

    public void updateList(ArrayList<BookingModel> newList) {
        this.list = newList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        context = parent.getContext();
        ViewholderBookingBinding binding = ViewholderBookingBinding.inflate(
                LayoutInflater.from(context),
                parent,
                false
        );
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        BookingModel item = list.get(position);

        // ✅ बेसिक डेटा सेट करणे
        holder.binding.titleTxt.setText(item.getTitle());
        holder.binding.dateTxt.setText(item.getDate());
        holder.binding.priceTxt.setText("₹" + item.getTotalAmount());

        String status = item.getStatus() != null ? item.getStatus() : "Pending";

        // ✅ १. इमेज लोड करणे
        Glide.with(context)
                .load(item.getPicPath())
                .placeholder(R.drawable.app_logo)
                .error(R.drawable.app_logo)
                .into(holder.binding.pic);

        // ✅ २. प्रोफेशनली विझिबिलिटी आणि कलर कंट्रोल
        if (isAdmin) {
            // --- अ‍ॅडमिन मोड लॉजिक ---
            holder.binding.userNameTxt.setVisibility(View.VISIBLE);
            holder.binding.userNameTxt.setText("User: " + (item.getUserName() != null ? item.getUserName() : "Guest"));

            holder.binding.callBtn.setVisibility(View.VISIBLE);
            holder.binding.whatsappBtn.setVisibility(View.VISIBLE);
            holder.binding.cancelBtn.setVisibility(View.GONE);

            // फायनान्स स्टेटस कलर्स (Admin साठी)
            if ("Pending".equalsIgnoreCase(status)) {
                holder.binding.statusTxt.setText("UNPAID / PENDING ⏳");
                holder.binding.statusTxt.setTextColor(Color.parseColor("#FF8F00")); // गडद नारंगी
            } else if ("Confirmed".equalsIgnoreCase(status)) {
                holder.binding.statusTxt.setText("PAID / CONFIRMED ✅");
                holder.binding.statusTxt.setTextColor(Color.parseColor("#2E7D32")); // प्रोफेशनल हिरवा
            } else if ("Refunded".equalsIgnoreCase(status)) {
                holder.binding.statusTxt.setText("REFUNDED ✅");
                holder.binding.statusTxt.setTextColor(Color.parseColor("#1976D2")); // निळा
            } else {
                holder.binding.statusTxt.setText(status.toUpperCase());
                holder.binding.statusTxt.setTextColor(Color.RED);
            }
        } else {
            // --- युजर मोड लॉजिक ---
            holder.binding.userNameTxt.setVisibility(View.GONE);
            holder.binding.callBtn.setVisibility(View.GONE);
            holder.binding.whatsappBtn.setVisibility(View.GONE);

            if ("Refunded".equalsIgnoreCase(status)) {
                holder.binding.statusTxt.setText("REFUNDED ✅");
                holder.binding.statusTxt.setTextColor(Color.parseColor("#1976D2")); // निळा रंग
                holder.binding.cancelBtn.setVisibility(View.GONE); // रिफंड झाल्यावर कॅन्सल बटण लपवा
            }
            else if ("Cancelled".equalsIgnoreCase(status)) {
                holder.binding.statusTxt.setText("CANCELLED");
                holder.binding.statusTxt.setTextColor(Color.RED);
                holder.binding.cancelBtn.setVisibility(View.GONE);
            }
            else {
                holder.binding.statusTxt.setText(status.toUpperCase());
                holder.binding.statusTxt.setTextColor(Color.BLACK);
                holder.binding.cancelBtn.setVisibility(View.VISIBLE);
            }
        }

        // ✅ ३. क्लिक लिसनर्स
        holder.binding.callBtn.setOnClickListener(v -> {
            if (item.getUserPhone() != null) {
                Intent intent = new Intent(Intent.ACTION_DIAL);
                intent.setData(Uri.parse("tel:" + item.getUserPhone()));
                context.startActivity(intent);
            }
        });

        holder.binding.whatsappBtn.setOnClickListener(v -> {
            if (item.getUserPhone() != null) {
                String url = "https://api.whatsapp.com/send?phone=+91" + item.getUserPhone();
                Intent intent = new Intent(Intent.ACTION_VIEW);
                intent.setData(Uri.parse(url));
                context.startActivity(intent);
            }
        });

        holder.binding.cancelBtn.setOnClickListener(v -> {
            if (context instanceof MyBookingsActivity) {
                ((MyBookingsActivity) context).cancelBooking(item);
            }
        });

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, TicketActivity.class);
            intent.putExtra("booking", item);
            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return list != null ? list.size() : 0;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        public ViewholderBookingBinding binding;

        public ViewHolder(ViewholderBookingBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}