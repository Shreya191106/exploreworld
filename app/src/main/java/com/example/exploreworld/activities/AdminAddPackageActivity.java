package com.example.exploreworld.activities;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.exploreworld.databinding.ActivityAdminAddPackageBinding;
import com.example.exploreworld.domain.ItemModel;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import java.util.ArrayList;
import java.util.Calendar;

public class AdminAddPackageActivity extends AppCompatActivity {
    private ActivityAdminAddPackageBinding binding;
    private DatabaseReference databaseReference;
    private boolean isEditMode = false;
    private ItemModel editItem;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminAddPackageBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        databaseReference = FirebaseDatabase.getInstance().getReference("Popular");

        // ✅ १. Edit Mode चेक करा
        isEditMode = getIntent().getBooleanExtra("isEdit", false);
        if (isEditMode) {
            editItem = (ItemModel) getIntent().getSerializableExtra("packageData");
            if (editItem != null) {
                fillDataForEdit();
                binding.addBtn.setText("Update Package Details");
            }
        }

        // ✅ २. तारखा निवडण्यासाठी क्लिक लिसनर (Date Picker)
        binding.fromDateEdit.setOnClickListener(v -> showDatePicker(binding.fromDateEdit));
        binding.toDateEdit.setOnClickListener(v -> showDatePicker(binding.toDateEdit));

        binding.backBtn.setOnClickListener(v -> finish());

        binding.addBtn.setOnClickListener(v -> {
            processSave();
        });
    }

    // ✅ डेट पिकर डायलॉग हेल्पर फंक्शन
    private void showDatePicker(EditText editText) {
        Calendar c = Calendar.getInstance();
        new DatePickerDialog(this, (view, year, month, day) -> {
            editText.setText(day + "/" + (month + 1) + "/" + year);
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void fillDataForEdit() {
        binding.titleEdit.setText(editItem.getTitle());
        binding.priceEdit.setText(String.valueOf(editItem.getPrice()));
        binding.locationEdit.setText(editItem.getAddress());
        binding.descEdit.setText(editItem.getDescription());

        // ✅ पॅकेज व्हॅलिडिटी तारखा सेट करणे
        binding.fromDateEdit.setText(editItem.getFromDate());
        binding.toDateEdit.setText(editItem.getToDate());

        // ✅ हॉटेल डिटेल्स अपडेट करा
        binding.hotelNameEdit.setText(editItem.getHotelName());
        binding.hotelDescEdit.setText(editItem.getHotelDesc());
        binding.hotelPicEdit.setText(editItem.getHotelPic());
        binding.hotelStarEdit.setText(editItem.getHotelStar());
        binding.wifiCheck.setChecked(editItem.isHasWifi());
        binding.poolCheck.setChecked(editItem.isHasPool());
        binding.breakfastCheck.setChecked(editItem.isHasBreakfast());

        // ✅ उपलब्ध बॅच तारखा दाखवणे
        if (editItem.getAvailableDates() != null && !editItem.getAvailableDates().isEmpty()) {
            StringBuilder dateStr = new StringBuilder();
            for (int i = 0; i < editItem.getAvailableDates().size(); i++) {
                dateStr.append(editItem.getAvailableDates().get(i));
                if (i < editItem.getAvailableDates().size() - 1) dateStr.append(", ");
            }
            binding.datesEdit.setText(dateStr.toString());
        }

        // ✅ इमेज लिंक्स दाखवणे
        if (editItem.getPic() != null && !editItem.getPic().isEmpty()) {
            StringBuilder urls = new StringBuilder();
            for (int i = 0; i < editItem.getPic().size(); i++) {
                urls.append(editItem.getPic().get(i));
                if (i < editItem.getPic().size() - 1) urls.append(", ");
            }
            binding.picUrlEdit.setText(urls.toString());
        }
    }

    private void processSave() {
        String title = binding.titleEdit.getText().toString().trim();
        String priceStr = binding.priceEdit.getText().toString().trim();
        String location = binding.locationEdit.getText().toString().trim();
        String description = binding.descEdit.getText().toString().trim();
        String picUrlsRaw = binding.picUrlEdit.getText().toString().trim();
        String datesRaw = binding.datesEdit.getText().toString().trim();

        // नवीन वैधता तारखा
        String fromDate = binding.fromDateEdit.getText().toString().trim();
        String toDate = binding.toDateEdit.getText().toString().trim();

        // हॉटेल इनपुट्स
        String hName = binding.hotelNameEdit.getText().toString().trim();
        String hDesc = binding.hotelDescEdit.getText().toString().trim();
        String hPic = binding.hotelPicEdit.getText().toString().trim();
        String hStar = binding.hotelStarEdit.getText().toString().trim();

        if (title.isEmpty() || priceStr.isEmpty() || location.isEmpty() || description.isEmpty() || fromDate.isEmpty() || toDate.isEmpty()) {
            Toast.makeText(this, "Please fill all required fields, including Validity Dates", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            int price = Integer.parseInt(priceStr);
            binding.progressBar.setVisibility(View.VISIBLE);
            binding.addBtn.setEnabled(false);

            String finalId;
            ItemModel item;

            if (isEditMode && editItem != null) {
                finalId = editItem.getKey();
                item = editItem;
            } else {
                finalId = databaseReference.push().getKey();
                item = new ItemModel();
                item.setKey(finalId);
                item.setScore(4.5);
                item.setSumStars(4.5);
                item.setTotalRatings(1);
                item.setSlots(20);
                item.setStatus("Available");
            }

            // ✅ वैधता तारखा सेट करणे
            item.setFromDate(fromDate);
            item.setToDate(toDate);

            // उपलब्ध बॅच तारखा (Array parsing)
            ArrayList<String> dateList = new ArrayList<>();
            if (!datesRaw.isEmpty()) {
                String[] parts = datesRaw.split(",");
                for (String d : parts) {
                    if (!d.trim().isEmpty()) dateList.add(d.trim());
                }
            }
            item.setAvailableDates(dateList);

            // हॉटेल डेटा सेट करणे
            item.setHotelName(hName.isEmpty() ? "Standard Stay" : hName);
            item.setHotelDesc(hDesc);
            item.setHotelPic(hPic);
            item.setHotelStar(hStar);
            item.setHasWifi(binding.wifiCheck.isChecked());
            item.setHasPool(binding.poolCheck.isChecked());
            item.setHasBreakfast(binding.breakfastCheck.isChecked());

            // Smart Category Tagging
            String type = "nature";
            String lowerTitle = title.toLowerCase();
            if (lowerTitle.contains("beach")) type = "beach";
            else if (lowerTitle.contains("mountain") || lowerTitle.contains("hill")) type = "mountain";
            else if (lowerTitle.contains("hotel") || lowerTitle.contains("resort")) type = "hotel";
            else if (lowerTitle.contains("history") || lowerTitle.contains("temple")) type = "history";
            item.setType(type);

            // Multi-Image Parsing
            ArrayList<String> picsList = new ArrayList<>();
            if (picUrlsRaw.contains(",")) {
                String[] parts = picUrlsRaw.split(",");
                for (String p : parts) {
                    if (!p.trim().isEmpty()) picsList.add(p.trim());
                }
            } else {
                picsList.add(picUrlsRaw.isEmpty() ? "https://images.unsplash.com/photo-1506748686214-e9df14d4d9d0" : picUrlsRaw);
            }
            item.setPic(picsList);

            item.setTitle(title);
            item.setAddress(location);
            item.setDescription(description);
            item.setPrice(price);

            // Firebase मध्ये सेव्ह करा
            databaseReference.child(finalId).setValue(item)
                    .addOnSuccessListener(aVoid -> {
                        binding.progressBar.setVisibility(View.GONE);
                        Toast.makeText(this, isEditMode ? "Database Updated! 🔄" : "Package Published! 🚀", Toast.LENGTH_LONG).show();
                        finish();
                    })
                    .addOnFailureListener(e -> {
                        binding.progressBar.setVisibility(View.GONE);
                        binding.addBtn.setEnabled(true);
                        Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });

        } catch (NumberFormatException e) {
            Toast.makeText(this, "Invalid Price Format", Toast.LENGTH_SHORT).show();
        }
    }
}