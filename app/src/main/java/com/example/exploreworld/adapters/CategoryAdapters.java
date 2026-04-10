package com.example.exploreworld.adapters;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.example.exploreworld.R;
import com.example.exploreworld.activities.HotelsListActivity;
import com.example.exploreworld.databinding.ViewholderCategoryBinding;
import com.example.exploreworld.domain.CategoryModel;
import java.util.List;

public class CategoryAdapters extends RecyclerView.Adapter<CategoryAdapters.Viewholder> {
    private final List<CategoryModel> items;
    private Context context;

    public CategoryAdapters(List<CategoryModel> items) {
        this.items = items;
    }

    @NonNull
    @Override
    public Viewholder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        context = parent.getContext();
        ViewholderCategoryBinding binding = ViewholderCategoryBinding.inflate(LayoutInflater.from(context), parent, false);
        return new Viewholder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull Viewholder holder, int position) {
        CategoryModel item = items.get(position);
        holder.binding.title.setText(item.getName());

        // ✅ बरोबर पद्धत: तुमच्या Firebase मधील Image URL थेट लोड करा
        Glide.with(context)
                .load(item.getImagePath()) // तुमच्या JSON मधील "ImagePath" (URL)
                .placeholder(R.drawable.back) // लोड होईपर्यंत दाखवण्यासाठी इमेज
                .error(R.drawable.back) // URL लोड न झाल्यास दाखवण्यासाठी इमेज
                .into(holder.binding.pic);

        // ✅ हॉटेल कॅटेगरीवर क्लिक केल्यावर HotelsListActivity उघडेल
        holder.itemView.setOnClickListener(v -> {
            if (item.getName().equalsIgnoreCase("Hotel")) {
                Intent intent = new Intent(context, HotelsListActivity.class);
                context.startActivity(intent);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public class Viewholder extends RecyclerView.ViewHolder {
        ViewholderCategoryBinding binding;
        public Viewholder(ViewholderCategoryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}