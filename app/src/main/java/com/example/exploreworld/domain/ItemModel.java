package com.example.exploreworld.domain;

import java.io.Serializable;
import java.util.ArrayList;

public class ItemModel implements Serializable {
    private String title;
    private String address;
    private String description;
    private String duration;
    private String timeTour;
    private String dateTour;
    private int price;
    private int bed;
    private String distance;
    private double score; // सरासरी रेटिंग (Average Value)
    private ArrayList<String> pic;
    private boolean wifi;
    private boolean guide;
    private String type; // beach, mountain, nature, history इ.

    // ✅ प्रोफेशनल फीचर्ससाठी फील्ड्स
    private String key;    // Firebase ID
    private String status; // Available किंवा Sold Out
    private int slots = 20;

    // ✅ पॅकेजची वैधता (Validity: From - To)
    private String fromDate;
    private String toDate;

    // ✅ प्रोफेशनल डेट सिलेक्शन (Batch Dates)
    private ArrayList<String> availableDates;

    // ⭐ रेटिंग सिस्टिमसाठी फील्ड्स
    private double sumStars;
    private int totalRatings;

    // 🏨 प्रोफेशनल हॉटेल (Stay) फीचर्ससाठी नवीन फील्ड्स
    private String hotelName;
    private String hotelPic;
    private String hotelStar;   // उदा. "5" किंवा "4.5"
    private String hotelDesc;   // हॉटेलचे थोडक्यात वर्णन
    private boolean hasWifi;    // हॉटेलमध्ये वायफाय आहे का?
    private boolean hasPool;    // हॉटेलमध्ये पूल आहे का?
    private boolean hasBreakfast; // ब्रेकफास्ट इंक्लुडेड आहे का?

    public ItemModel() {
        // Firebase साठी आवश्यक
    }

    // --- [Getters and Setters] ---

    // ✅ पॅकेज Validity साठी Getters आणि Setters
    public String getFromDate() { return fromDate; }
    public void setFromDate(String fromDate) { this.fromDate = fromDate; }

    public String getToDate() { return toDate; }
    public void setToDate(String toDate) { this.toDate = toDate; }

    // ✅ उपलब्ध तारखांसाठी (Professional Trip Dates)
    public ArrayList<String> getAvailableDates() {
        return availableDates;
    }

    public void setAvailableDates(ArrayList<String> availableDates) {
        this.availableDates = availableDates;
    }

    // 🏨 हॉटेल संबंधित Getters/Setters
    public String getHotelName() { return hotelName; }
    public void setHotelName(String hotelName) { this.hotelName = hotelName; }

    public String getHotelPic() { return hotelPic; }
    public void setHotelPic(String hotelPic) { this.hotelPic = hotelPic; }

    public String getHotelStar() { return hotelStar; }
    public void setHotelStar(String hotelStar) { this.hotelStar = hotelStar; }

    public String getHotelDesc() { return hotelDesc; }
    public void setHotelDesc(String hotelDesc) { this.hotelDesc = hotelDesc; }

    public boolean isHasWifi() { return hasWifi; }
    public void setHasWifi(boolean hasWifi) { this.hasWifi = hasWifi; }

    public boolean isHasPool() { return hasPool; }
    public void setHasPool(boolean hasPool) { this.hasPool = hasPool; }

    public boolean isHasBreakfast() { return hasBreakfast; }
    public void setHasBreakfast(boolean hasBreakfast) { this.hasBreakfast = hasBreakfast; }

    // रेटिंग सिस्टिम
    public double getSumStars() { return sumStars; }
    public void setSumStars(double sumStars) { this.sumStars = sumStars; }

    public int getTotalRatings() { return totalRatings; }
    public void setTotalRatings(int totalRatings) { this.totalRatings = totalRatings; }

    // इतर फील्ड्स
    public String getKey() { return key; }
    public void setKey(String key) { this.key = key; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public int getSlots() { return slots; }
    public void setSlots(int slots) { this.slots = slots; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getDuration() { return duration; }
    public void setDuration(String duration) { this.duration = duration; }

    public String getTimeTour() { return timeTour; }
    public void setTimeTour(String timeTour) { this.timeTour = timeTour; }

    public String getDateTour() { return dateTour; }
    public void setDateTour(String dateTour) { this.dateTour = dateTour; }

    public int getPrice() { return price; }
    public void setPrice(int price) { this.price = price; }

    public int getBed() { return bed; }
    public void setBed(int bed) { this.bed = bed; }

    public String getDistance() { return distance; }
    public void setDistance(String distance) { this.distance = distance; }

    public double getScore() { return score; }
    public void setScore(double score) { this.score = score; }

    public ArrayList<String> getPic() { return pic; }
    public void setPic(ArrayList<String> pic) { this.pic = pic; }

    public boolean isWifi() { return wifi; }
    public void setWifi(boolean wifi) { this.wifi = wifi; }

    public boolean isGuide() { return guide; }
    public void setGuide(boolean guide) { this.guide = guide; }
}