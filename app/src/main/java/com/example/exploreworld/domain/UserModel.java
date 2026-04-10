package com.example.exploreworld.domain;

import java.io.Serializable;

public class UserModel implements Serializable {
    // मूळ फील्ड्स
    private String uid, name, email, phone, profileImg, joiningDate;

    // प्रोफाइलसाठी नवीन आवश्यक फील्ड्स
    private String dob, gender, nationality, contactEmail;

    // ✅ ब्लॉक स्टेटससाठी नवीन स्ट्रिंग फील्ड (UserAdapter साठी आवश्यक)
    private String status = "active";

    private boolean isBlocked = false; // जुने boolean फील्ड (काढून टाकले तरी चालेल पण सुसंगततेसाठी ठेवले आहे)
    private int totalTrips = 0;
    private long walletBalance = 0;

    public UserModel() {} // Firebase साठी आवश्यक

    // ✅ Getters and Setters
    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    // ✅ प्रोफाइल पेजसाठी आवश्यक मेथड्स
    public String getDob() { return dob; }
    public void setDob(String dob) { this.dob = dob; }

    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }

    public String getNationality() { return nationality; }
    public void setNationality(String nationality) { this.nationality = nationality; }

    public String getContactEmail() { return contactEmail; }
    public void setContactEmail(String contactEmail) { this.contactEmail = contactEmail; }

    // ✅ नवीन status फील्डच्या मेथड्स (ह्याने UserAdapter मधील एरर सुटेल)
    public String getStatus() {
        return status != null ? status : "active";
    }
    public void setStatus(String status) { this.status = status; }

    // ✅ इतर मेथड्स
    public boolean isBlocked() { return isBlocked; }
    public void setBlocked(boolean blocked) { isBlocked = blocked; }

    public int getTotalTrips() { return totalTrips; }
    public void setTotalTrips(int totalTrips) { this.totalTrips = totalTrips; }

    public String getJoiningDate() { return joiningDate; }
    public void setJoiningDate(String joiningDate) { this.joiningDate = joiningDate; }

    public long getWalletBalance() { return walletBalance; }
    public void setWalletBalance(long walletBalance) { this.walletBalance = walletBalance; }

    public String getProfileImg() { return profileImg; }
    public void setProfileImg(String profileImg) { this.profileImg = profileImg; }
}