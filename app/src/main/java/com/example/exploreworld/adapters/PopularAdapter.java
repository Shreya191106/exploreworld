package com.example.exploreworld.adapters;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.example.exploreworld.R;
import com.example.exploreworld.activities.AdminAddPackageActivity;
import com.example.exploreworld.activities.AdminReviewActivity; // ✅ नवीन ॲक्टिव्हिटी इम्पॉर्ट
import com.example.exploreworld.activities.DetailActivity;
import com.example.exploreworld.activities.HotelDetailActivity;
import com.example.exploreworld.databinding.ViewholderPopularBinding;
import com.example.exploreworld.domain.ItemModel;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.ArrayList;

public class PopularAdapter extends RecyclerView.Adapter<PopularAdapter.Viewholder> {
    ArrayList<ItemModel> items;
    Context context;

    // ✅ तुमची ॲडमिन ईमेल आयडी
    private final String ADMIN_EMAIL = "exploreworld708@gmail.com";

    public PopularAdapter(ArrayList<ItemModel> items) {
        this.items = items;
    }

    @NonNull
    @Override
    public PopularAdapter.Viewholder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        context = parent.getContext();
        ViewholderPopularBinding binding = ViewholderPopularBinding.inflate(LayoutInflater.from(context), parent, false);
        return new Viewholder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull PopularAdapter.Viewholder holder, int position) {
        ItemModel item = items.get(position);

        holder.binding.titleTxt.setText(item.getTitle());
        holder.binding.addressTxt.setText(item.getAddress());

        // ✅ १. प्रोफेशनल रेटिंग बॅज लॉजिक
        double score = item.getScore();
        holder.binding.scoreTxt.setText(score + " ⭐");

        if (score >= 4.5) {
            holder.binding.scoreTxt.setTextColor(Color.parseColor("#2E7D32"));
        } else if (score >= 4.0) {
            holder.binding.scoreTxt.setTextColor(Color.parseColor("#1976D2"));
        } else {
            holder.binding.scoreTxt.setTextColor(Color.parseColor("#FBC02D"));
        }

        // ✅ २. "Sold Out" स्टेटस मॅनेजमेंट
        if ("Sold Out".equalsIgnoreCase(item.getStatus())) {
            holder.binding.priceTxt.setText("SOLD OUT");
            holder.binding.priceTxt.setTextColor(Color.RED);
            holder.itemView.setAlpha(0.5f);
        } else {
            holder.binding.priceTxt.setText("₹" + String.format("%,d", (int) item.getPrice()));
            holder.binding.priceTxt.setTextColor(Color.parseColor("#1976D2"));
            holder.itemView.setAlpha(1.0f);
        }

        // ✅ ३. ॲडमिनसाठी रिव्ह्यू बटन मॅनेजमेंट
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null && ADMIN_EMAIL.equalsIgnoreCase(currentUser.getEmail())) {
            // जर ॲडमिन असेल तर बटन दाखवा (तुमच्या XML मध्ये हे बटन असणे आवश्यक आहे)
            holder.binding.viewReviewsBtn.setVisibility(View.VISIBLE);
            holder.binding.viewReviewsBtn.setOnClickListener(v -> {
                Intent intent = new Intent(context, AdminReviewActivity.class);
                intent.putExtra("packageKey", item.getKey());
                intent.putExtra("packageName", item.getTitle());
                context.startActivity(intent);
            });
        } else {
            // युजरला बटन दिसणार नाही
            holder.binding.viewReviewsBtn.setVisibility(View.GONE);
        }

        // इमेज लोडिंग
        if (item.getPic() != null && !item.getPic().isEmpty()) {
            Glide.with(context)
                    .load(item.getPic().get(0))
                    .transition(DrawableTransitionOptions.withCrossFade(600))
                    .placeholder(R.drawable.shimmer_placeholder)
                    .into(holder.binding.pic);
        }

        // युजर क्लिक इव्हेंट
        holder.itemView.setOnClickListener(v -> {
            if ("Sold Out".equalsIgnoreCase(item.getStatus())) {
                Toast.makeText(context, "This package is currently Sold Out!", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent intent = new Intent(context, ("hotel".equalsIgnoreCase(item.getType())) ? HotelDetailActivity.class : DetailActivity.class);
            intent.putExtra("object", item);
            context.startActivity(intent);
        });

        // सुरक्षित ॲडमिन मॅनेजमेंट (लॉंग क्लिक)
        holder.itemView.setOnLongClickListener(v -> {
            if (currentUser != null && ADMIN_EMAIL.equalsIgnoreCase(currentUser.getEmail())) {
                showAdminDialog(item);
            }
            return true;
        });
    }

    // ... [showAdminDialog आणि इतर फंक्शन्स तशीच राहतील] ...

    private void showAdminDialog(ItemModel item) {
        String[] options = {"📝 Edit Package", "🚫 Mark Sold Out", "✅ Mark Available", "🗑️ Delete Package"};
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("Manage: " + item.getTitle());
        builder.setItems(options, (dialog, which) -> {
            DatabaseReference ref = FirebaseDatabase.getInstance().getReference("Popular").child(item.getKey());
            if (which == 0) {
                Intent intent = new Intent(context, AdminAddPackageActivity.class);
                intent.putExtra("isEdit", true);
                intent.putExtra("packageData", item);
                context.startActivity(intent);
            } else if (which == 1) {
                ref.child("status").setValue("Sold Out");
            } else if (which == 2) {
                ref.child("status").setValue("Available");
            } else if (which == 3) {
                ref.removeValue();
            }
        });
        builder.show();
    }

    @Override
    public int getItemCount() { return items.size(); }

    public void updateList(ArrayList<ItemModel> newList) {
        this.items = newList;
        notifyDataSetChanged();
    }

    public class Viewholder extends RecyclerView.ViewHolder {
        ViewholderPopularBinding binding;
        public Viewholder(ViewholderPopularBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}