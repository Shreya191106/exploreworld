package com.example.exploreworld.domain;

import java.io.Serializable;

public class BookingModel implements Serializable {
    private String id;
    private String userId;
    private String userName;
    private String userPhone;
    private String title;
    private String date;
    private String personCount;
    private Object totalAmount; // String किंवा Double दोन्हीसाठी
    private String status; // ट्रिप स्टेटस: "Pending", "Confirmed", "Cancelled", "Completed"
    private String picPath;

    // ✅ नवीन ट्रॅव्हल डिटेल्स
    private String travelMode;
    private String pickupPoint;
    private String selectedSeats;

    // ✅ प्रोफेशनल ॲपसाठी आवश्यक नवीन फील्ड्स
    private String packageKey;    // सीट्स रिकाम्या करण्यासाठी पॅकेजचा ID
    private String paymentStatus; // "Paid", "Unpaid", "Refunded"
    private long timestamp;       // बुकिंग कधी झाले ते मोजण्यासाठी

    public BookingModel() {
        // Firebase साठी आवश्यक
    }

    // --- Getters आणि Setters ---

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public String getUserPhone() { return userPhone; }
    public void setUserPhone(String userPhone) { this.userPhone = userPhone; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }

    public String getPersonCount() { return personCount; }
    public void setPersonCount(String personCount) { this.personCount = personCount; }

    // सेफ गेटर (Safe Getter)
    public double getTotalAmount() {
        if (totalAmount instanceof String) {
            try { return Double.parseDouble((String) totalAmount); } catch (Exception e) { return 0.0; }
        } else if (totalAmount instanceof Number) {
            return ((Number) totalAmount).doubleValue();
        }
        return 0.0;
    }

    public void setTotalAmount(Object totalAmount) { this.totalAmount = totalAmount; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getPicPath() { return picPath; }
    public void setPicPath(String picPath) { this.picPath = picPath; }

    public String getTravelMode() { return travelMode; }
    public void setTravelMode(String travelMode) { this.travelMode = travelMode; }

    public String getPickupPoint() { return pickupPoint; }
    public void setPickupPoint(String pickupPoint) { this.pickupPoint = pickupPoint; }

    public String getSelectedSeats() { return selectedSeats; }
    public void setSelectedSeats(String selectedSeats) { this.selectedSeats = selectedSeats; }

    // ✅ नवीन Getters आणि Setters
    public String getPackageKey() { return packageKey; }
    public void setPackageKey(String packageKey) { this.packageKey = packageKey; }

    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
}