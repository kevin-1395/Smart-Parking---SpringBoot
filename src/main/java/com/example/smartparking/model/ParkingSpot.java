package com.example.smartparking.model;

public class ParkingSpot {

    private Long id;
    private String spotNumber;
    private SpotType spotType;
    private boolean occupied;

    public ParkingSpot() {
    }

    public ParkingSpot(Long id, String spotNumber,
                       SpotType spotType, boolean occupied) {
        this.id = id;
        this.spotNumber = spotNumber;
        this.spotType = spotType;
        this.occupied = occupied;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getSpotNumber() {
        return spotNumber;
    }

    public void setSpotNumber(String spotNumber) {
        this.spotNumber = spotNumber;
    }

    public SpotType getSpotType() {
        return spotType;
    }

    public void setSpotType(SpotType spotType) {
        this.spotType = spotType;
    }

    public boolean isOccupied() {
        return occupied;
    }

    public void setOccupied(boolean occupied) {
        this.occupied = occupied;
    }
}