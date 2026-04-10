package com.example.exploreworld.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions; // ✅ Transition साठी
import com.example.exploreworld.R;
import com.example.exploreworld.databinding.ViewholderPicListBinding;

import java.util.List;

public class PicListAdapter extends RecyclerView.Adapter<PicListAdapter.ViewHolder> {
    private List<String> items;
    private ImageView picMain;
    private Context context;

    public PicListAdapter(List<String> items, ImageView picMain) {
        this.items = items;
        this.picMain = picMain;
    }

    @NonNull
    @Override
    public PicListAdapter.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        context = parent.getContext();
        ViewholderPicListBinding binding = ViewholderPicListBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull PicListAdapter.ViewHolder holder, int position) {
        String imageUrl = items.get(position);

        if (imageUrl != null && !imageUrl.isEmpty()) {
            Glide.with(context)
                    .load(imageUrl)
                    .transition(DrawableTransitionOptions.withCrossFade(400)) // ✅ ४००ms स्मूथ ट्रांझिशन
                    .placeholder(R.drawable.shimmer_placeholder)             // ✅ प्रोफेशनल श्मिमर (ग्रे) लूक
                    .error(R.drawable.shimmer_placeholder)                   // ✅ एरर आल्यासही श्मिमर
                    .centerCrop()                                            // ✅ इमेज व्यवस्थित बसवण्यासाठी
                    .into(holder.binding.picList);
        }

        holder.binding.getRoot().setOnClickListener(v -> {
            if (imageUrl != null && !imageUrl.isEmpty()) {
                // ✅ मेन इमेज लोड होताना सुद्धा प्रोफेशनल ट्रांझिशन वापरा
                Glide.with(context)
                        .load(imageUrl)
                        .transition(DrawableTransitionOptions.withCrossFade(500))
                        .placeholder(R.drawable.shimmer_placeholder)
                        .into(picMain);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public class ViewHolder extends RecyclerView.ViewHolder {
        ViewholderPicListBinding binding;

        public ViewHolder(ViewholderPicListBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}