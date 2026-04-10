package com.example.exploreworld.activities;

import android.content.ContentValues;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.exploreworld.databinding.ActivityTicketBinding;
import com.example.exploreworld.domain.BookingModel;
import com.example.exploreworld.helpers.QRGenerator;

import java.io.OutputStream;

public class TicketActivity extends AppCompatActivity {
    private ActivityTicketBinding binding;
    private BookingModel booking;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityTicketBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        booking = (BookingModel) getIntent().getSerializableExtra("booking");

        if (booking != null) {
            setVariable();
        }

        binding.backBtn.setOnClickListener(v -> finish());

        // ✅ डाउनलोड बटन क्लिक लिसनर
        binding.downloadBtn.setOnClickListener(v -> {
            generateTicketPDF();
        });
    }

    private void setVariable() {
        binding.titleTxt.setText(booking.getTitle());
        binding.bookingIdTxt.setText("Booking ID: #" + booking.getId());
        binding.dateTxt.setText(booking.getDate());
        binding.priceTxt.setText("₹" + booking.getTotalAmount());
        binding.statusTxt.setText(booking.getStatus());
        // TicketActivity.java मध्ये setVariable() च्या आत
        if (booking.getUserName() != null && !booking.getUserName().isEmpty()) {
            binding.userNameTxt.setText("Booked by: " + booking.getUserName());
        }

        if (booking.getUserPhone() != null && !booking.getUserPhone().isEmpty()) {
            binding.phoneTxt.setText("Contact: " + booking.getUserPhone());
        }


        Bitmap qrBitmap = QRGenerator.generateQRCode(booking.getId());
        if (qrBitmap != null) {
            binding.qrCodeImg.setImageBitmap(qrBitmap);
        }
    }

    // ✅ सर्व मोबाईलमध्ये काम करणारे PDF जनरेशन फंक्शन
    private void generateTicketPDF() {
        // १. ज्या भागाचा फोटो घ्यायचा आहे तो निवडा (उदा. तिकीट कार्ड)
        View view = binding.ticketCard;

        PdfDocument pdfDocument = new PdfDocument();
        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(view.getWidth(), view.getHeight(), 1).create();
        PdfDocument.Page page = pdfDocument.startPage(pageInfo);

        Canvas canvas = page.getCanvas();
        view.draw(canvas);
        pdfDocument.finishPage(page);

        // २. फाईलचे नाव
        String fileName = "ExploreWorld_Ticket_" + booking.getId() + ".pdf";

        try {
            OutputStream fos;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                // ✅ Android 10 आणि त्यावरील फोनसाठी MediaStore API
                ContentValues contentValues = new ContentValues();
                contentValues.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
                contentValues.put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf");
                contentValues.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);

                Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues);
                fos = getContentResolver().openOutputStream(uri);
            } else {
                // ✅ जुन्या Android फोन्ससाठी जुनी पद्धत
                java.io.File downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                java.io.File file = new java.io.File(downloadsDir, fileName);
                fos = new java.io.FileOutputStream(file);
            }

            if (fos != null) {
                pdfDocument.writeTo(fos);
                fos.close();
                Toast.makeText(this, "Ticket saved in Downloads folder!", Toast.LENGTH_LONG).show();
            }
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Failed to download: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }

        pdfDocument.close();
    }
}
