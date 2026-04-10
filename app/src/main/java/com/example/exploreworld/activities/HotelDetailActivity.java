package com.example.exploreworld.activities;

import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.bumptech.glide.Glide;
import com.example.exploreworld.R;
import com.example.exploreworld.adapters.PicListAdapter;
import com.example.exploreworld.databinding.ActivityHotelDetailBinding;
import com.example.exploreworld.domain.ItemModel;
import java.util.ArrayList;

public class HotelDetailActivity extends AppCompatActivity {
    private ActivityHotelDetailBinding binding;
    private ItemModel object;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityHotelDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // डेटा रिसीव्ह करणे
        object = (ItemModel) getIntent().getSerializableExtra("object");

        if (object != null) {
            setVariable();
            initList();
        }
    }

    private void setVariable() {
        binding.titleTxt.setText(object.getTitle());
        binding.priceTxt.setText("$" + object.getPrice() + " / Night");
        binding.addressTxt.setText(object.getAddress());
        binding.descriptionTxt.setText(object.getDescription());
        binding.ratingTxt.setText(object.getScore() + " Rating");
        binding.ratingBar.setRating((float) object.getScore());

        binding.backBtn.setOnClickListener(v -> finish());

        // Book Now बटण लॉजिक
        binding.bookNowBtn.setOnClickListener(v -> {
            Toast.makeText(this, "Booking Successful for " + object.getTitle(), Toast.LENGTH_LONG).show();
        });
    }

    private void initList() {
        if (object.getPic() != null && !object.getPic().isEmpty()) {
            ArrayList<String> picList = new ArrayList<>(object.getPic());
            Glide.with(this)
                    .load(picList.get(0))
                    .into(binding.picMain);

            binding.picList.setAdapter(new PicListAdapter(picList, binding.picMain));
            binding.picList.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        }
    }
}