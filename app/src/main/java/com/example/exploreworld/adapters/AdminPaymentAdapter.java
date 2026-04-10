package com.example.exploreworld.adapters;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CenterCrop;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.example.exploreworld.R;
import com.example.exploreworld.databinding.ViewholderAdminPaymentBinding;
import com.example.exploreworld.domain.BookingModel;
import java.util.ArrayList;

public class AdminPaymentAdapter extends RecyclerView.Adapter<AdminPaymentAdapter.ViewHolder> {
    private ArrayList<BookingModel> list;
    private OnPaymentClickListener listener;

    public interface OnPaymentClickListener { void onPaymentClick(BookingModel booking); }

    public AdminPaymentAdapter(ArrayList<BookingModel> list, OnPaymentClickListener listener) {
        this.list = list;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ViewholderAdminPaymentBinding binding = ViewholderAdminPaymentBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        BookingModel model = list.get(position);

        if (model == null || model.getTitle() == null) {
            holder.itemView.setVisibility(View.GONE);
            return;
        }

        holder.binding.titleTxt.setText(model.getTitle());

        if (holder.binding.amountTxt != null) {
            holder.binding.amountTxt.setText("₹" + String.format("%.0f", model.getTotalAmount()));
        }

        if (holder.binding.bookingIdTxt != null) {
            String shortId = model.getId().length() > 8 ? model.getId().substring(0, 8) : model.getId();
            holder.binding.bookingIdTxt.setText("#" + shortId.toUpperCase());
        }

        // ✅ फक्त userNameTxt वापरा (userEmailTxt मुळे येणारा एरर सॉल्व्ह होईल)
        if (holder.binding.userNameTxt != null) {
            holder.binding.userNameTxt.setText("👤 User: " + model.getUserName());
        }

        // ✅ तारीख दाखवणे
        if (holder.binding.dateTxt != null) {
            holder.binding.dateTxt.setText("📅 " + model.getDate());
        }

        Glide.with(holder.itemView.getContext())
                .load(model.getPicPath())
                .transform(new CenterCrop(), new RoundedCorners(24))
                .placeholder(R.drawable.app_logo)
                .into(holder.binding.pic);

        String status = model.getStatus() != null ? model.getStatus() : "Pending";
        holder.binding.statusTxt.setText(status.toUpperCase());

        // ✅ स्टेटस बॅज लॉजिक (bg_blue_status एरर जाण्यासाठी drawable फाईल तयार असणे आवश्यक आहे)
        if ("Confirmed".equalsIgnoreCase(status)) {
            holder.binding.statusTxt.setTextColor(Color.WHITE);
            holder.binding.statusTxt.setBackgroundResource(R.drawable.bg_green_status);
        } else if ("Refunded".equalsIgnoreCase(status)) {
            holder.binding.statusTxt.setTextColor(Color.WHITE);
            holder.binding.statusTxt.setBackgroundResource(R.drawable.bg_blue_status);
        } else {
            holder.binding.statusTxt.setTextColor(Color.WHITE);
            holder.binding.statusTxt.setBackgroundResource(R.drawable.bg_red_status);
        }

        holder.itemView.setOnClickListener(v -> listener.onPaymentClick(model));
    }

    @Override public int getItemCount() { return list.size(); }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ViewholderAdminPaymentBinding binding;
        public ViewHolder(ViewholderAdminPaymentBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }

    public void updateList(ArrayList<BookingModel> newList) {
        this.list = newList;
        notifyDataSetChanged();
    }
}