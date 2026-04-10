package com.example.exploreworld.domain;

public class ReviewModel {
    private String userName;
    private String userId;
    private String comment;
    private float rating;
    private long timestamp;

    public ReviewModel() {} // Firebase साठी

    public ReviewModel(String userName, String userId, String comment, float rating, long timestamp) {
        this.userName = userName;
        this.userId = userId;
        this.comment = comment;
        this.rating = rating;
        this.timestamp = timestamp;
    }

    // Getters and Setters
    public String getUserName() { return userName; }
    public String getComment() { return comment; }
    public float getRating() { return rating; }
    public long getTimestamp() { return timestamp; }
}