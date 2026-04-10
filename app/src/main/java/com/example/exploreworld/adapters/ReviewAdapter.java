package com.example.exploreworld.adapters;

import android.content.Context; // ✅ हा इम्पॉर्ट ॲड केला आहे
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.format.DateFormat;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;

import com.example.exploreworld.R;
import com.example.exploreworld.domain.ReviewModel;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;
import java.util.Random;

public class ReviewAdapter extends RecyclerView.Adapter<ReviewAdapter.ViewHolder> {

    private ArrayList<ReviewModel> list;
    private final String ADMIN_EMAIL = "exploreworld708@gmail.com";

    public ReviewAdapter(ArrayList<ReviewModel> list) {
        this.list = list;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.viewholder_review, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ReviewModel model = list.get(position);

        holder.userName.setText(model.getUserName());
        if (model.getUserName() != null && !model.getUserName().isEmpty()) {
            String firstLetter = String.valueOf(model.getUserName().charAt(0)).toUpperCase();
            holder.profileLetter.setText(firstLetter);
            setRandomColorBackground(holder.profileLetter);
        }

        if (model.getComment() == null || model.getComment().isEmpty()) {
            holder.description.setText("Verified Rating - No comment provided");
            holder.description.setAlpha(0.6f);
        } else {
            holder.description.setText(model.getComment());
            holder.description.setAlpha(1.0f);
        }

        holder.ratingBar.setRating(model.getRating());

        Calendar cal = Calendar.getInstance(Locale.ENGLISH);
        cal.setTimeInMillis(model.getTimestamp());
        String date = DateFormat.format("MMM dd, yyyy", cal).toString();
        holder.dateTxt.setText(date);

        // ४. ॲडमिन कंट्रोल: रिव्ह्यू डिलीट करणे (Long Press)
        holder.itemView.setOnLongClickListener(v -> {
            FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
            if (currentUser != null && currentUser.getEmail() != null) {
                if (ADMIN_EMAIL.equalsIgnoreCase(currentUser.getEmail())) {
                    // ✅ बदल: इथून context पास करा
                    showDeleteDialog(v.getContext(), position);
                }
            }
            return true;
        });
    }

    // ✅ बदल: context हा पॅरामीटर म्हणून घेतला आहे
    private void showDeleteDialog(Context context, int position) {
        new AlertDialog.Builder(context)
                .setTitle("Delete Review?")
                .setMessage("As an admin, do you want to remove this review permanently?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    if (position < list.size()) {
                        list.remove(position);
                        notifyItemRemoved(position);
                        notifyItemRangeChanged(position, list.size());
                        Toast.makeText(context, "Review removed from view", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void setRandomColorBackground(TextView textView) {
        int[] colors = {Color.parseColor("#1976D2"), Color.parseColor("#E64A19"),
                Color.parseColor("#388E3C"), Color.parseColor("#F57C00"),
                Color.parseColor("#7B1FA2")};
        int randomColor = colors[new Random().nextInt(colors.length)];

        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.OVAL);
        drawable.setColor(randomColor);
        textView.setBackground(drawable);
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView userName, description, dateTxt, profileLetter;
        RatingBar ratingBar;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            userName = itemView.findViewById(R.id.userNameTxt);
            description = itemView.findViewById(R.id.commentTxt);
            ratingBar = itemView.findViewById(R.id.ratingBar);
            dateTxt = itemView.findViewById(R.id.dateTxt);
            profileLetter = itemView.findViewById(R.id.profileLetterTxt);
        }
    }
}