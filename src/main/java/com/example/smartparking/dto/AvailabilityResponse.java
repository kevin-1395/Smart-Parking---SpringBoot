package com.example.smartparking.dto;

public record AvailabilityResponse(
        String spotType,
        int totalSpots,
        int occupiedSpots,
        int availableSpots
) {
}