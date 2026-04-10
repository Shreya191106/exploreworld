package com.example.exploreworld.domain;

public class SeatModel {
    private String name;
    private int status; // 0: Available, 1: Selected, 2: Booked
    private boolean isWindow;

    public SeatModel(String name, int status, boolean isWindow) {
        this.name = name;
        this.status = status;
        this.isWindow = isWindow;
    }

    public String getName() { return name; }
    public int getStatus() { return status; }
    public void setStatus(int status) { this.status = status; }
    public boolean isWindow() { return isWindow; }
}